// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/pendencias/ValidarIntegridadeDiaUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.pendencias

import br.com.tlmacedo.meuponto.core.util.LocationUtils
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.Inconsistencia
import br.com.tlmacedo.meuponto.domain.model.InconsistenciaDetectada
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.pendencias.ContextoDiaSemRegistro
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.JustificativaDiaRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularPrevisaoPontosUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import br.com.tlmacedo.meuponto.domain.usecase.ponto.SelecionarIntervaloPrincipal
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject

/**
 * Valida a integridade de um dia de trabalho seguindo as regras oficiais de produto.
 *
 * @author Thiago
 * @since 14.0.0
 */
class ValidarIntegridadeDiaUseCase @Inject constructor(
    private val obterResumoDia: ObterResumoDiaCompletoUseCase,
    private val configuracaoEmpregoRepository: ConfiguracaoEmpregoRepository,
    private val pontoRepository: PontoRepository,
    private val calcularPrevisaoPontosUseCase: CalcularPrevisaoPontosUseCase,
    private val justificativaDiaRepository: JustificativaDiaRepository
) {
    /** Valida buscando todos os dados do banco (uso padrão pelo PendenciasViewModel). */
    suspend operator fun invoke(empregoId: Long, data: LocalDate): PendenciaDia? {
        val contexto = ContextoDiaSemRegistro(
            primeiraBatida = pontoRepository.buscarPrimeiraData(empregoId),
            justificativa = justificativaDiaRepository.buscar(empregoId, data)
        )
        return invokeComContexto(empregoId, data, contexto)
    }

    /**
     * Valida um dia buscando o resumo no banco, mas com o contexto de "dia sem registro" já
     * carregado pelo chamador (evita buscar a 1ª batida e as justificativas a cada dia do laço).
     */
    suspend fun invokeComContexto(
        empregoId: Long,
        data: LocalDate,
        contextoSemRegistro: ContextoDiaSemRegistro?
    ): PendenciaDia? {
        val resumo = obterResumoDia(empregoId, data)
        val config = configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId)
        val pontosAnteriores = if (resumo.pontos.isNotEmpty()) {
            pontoRepository.buscarPorEmpregoEData(empregoId, data.minusDays(1))
        } else emptyList()
        return validar(resumo, config, pontosAnteriores, contextoSemRegistro)
    }

    /**
     * Valida usando dados já carregados — evita re-busca ao banco.
     * Uso pelo HistoryViewModel e HomeViewModel, que pré-carregam tudo em batch.
     */
    suspend operator fun invoke(
        resumo: ResumoDiaCompleto,
        configuracaoEmprego: ConfiguracaoEmprego?,
        pontosAnteriores: List<Ponto>,
        contextoSemRegistro: ContextoDiaSemRegistro? = null
    ): PendenciaDia? = validar(resumo, configuracaoEmprego, pontosAnteriores, contextoSemRegistro)

    private fun validar(
        resumo: ResumoDiaCompleto,
        config: ConfiguracaoEmprego?,
        pontosAnteriores: List<Ponto>,
        contextoSemRegistro: ContextoDiaSemRegistro?
    ): PendenciaDia? {
        if (resumo.isFuturo) return null

        // Dia útil passado sem ponto, depois da 1ª batida do emprego: pendente de justificativa.
        if (contextoSemRegistro != null && resumo.isSemRegistroPassadoEmDiaUtil) {
            val primeiraBatida = contextoSemRegistro.primeiraBatida
            if (primeiraBatida == null || !resumo.data.isAfter(primeiraBatida)) return null
            val justificativa = contextoSemRegistro.justificativa
            return PendenciaDia(
                data = resumo.data,
                inconsistencias = listOf(
                    InconsistenciaDetectada(Inconsistencia.FALTA_SEM_JUSTIFICATIVA)
                ),
                quantidadePontos = 0,
                temJustificativa = justificativa != null,
                justificativa = justificativa?.motivo,
                isHoje = false
            )
        }

        /**
         * REGRA DE OURO:
         * Dias sem jornada planejada (Folga, Férias, Feriado, Pontes)
         * não geram inconsistências, mas pontos registrados continuam válidos.
         */
        val temJornadaPlanejada =
            (resumo.horarioDiaSemana?.ativo == true && resumo.cargaHorariaEfetivaMinutos > 0)
        if (!temJornadaPlanejada && !resumo.isDiaEspecial) {
            // Se não tem jornada e não é dia especial (feriado/ausencia), pode ser fim de semana sem contrato.
            if (resumo.pontos.isEmpty()) return null
        }

        val inconsistencias = mutableListOf<InconsistenciaDetectada>()
        val pontos = resumo.pontos
        val isHoje = resumo.isHoje

        // Regras vigentes na data, vindas da versão de jornada.
        // Fallbacks preservam compatibilidade caso o contexto não seja encontrado.
        val contextoJornada = resumo.contextoJornadaDia
        val intervaloMinimoDiaMinutos = resumo.resumoDia.intervaloPrevistoMinutos
        val turnoMaximoMinutos = contextoJornada?.turnoMaximoMinutos ?: 360
        val jornadaMaximaDiariaMinutos = contextoJornada?.jornadaMaximaDiariaMinutos ?: 600
        val intervaloMinimoInterjornadaMinutos =
            contextoJornada?.intervaloMinimoInterjornadaMinutos ?: 660

        // Jornada em andamento no dia atual não deve ser tratada como problema.
        // Ex.: usuário bateu entrada e ainda não bateu saída.
        val jornadaEmAndamentoHoje = isHoje && pontos.size % 2 != 0

        if (jornadaEmAndamentoHoje) {
            // Regra de produto:
            // quantidade ímpar no dia atual significa jornada em andamento.
            // Não gera BLOQUEANTE, PENDENTE_JUSTIFICATIVA, ALERTA nem INFO.
            return null
        }

        // Regra de produto:
        // - Jornada planejada >= 8h: usa intervalo mínimo configurado na versão.
        // - Jornada planejada < 8h: usa pausa mínima de 15min, desde que nenhum turno passe de 6h.
        //
        // A regra de turno máximo continua separada logo abaixo.
        val intervaloMinimoAplicavelMinutos =
            if (resumo.cargaHorariaEfetivaMinutos >= 480) {
                intervaloMinimoDiaMinutos
            } else {
                15
            }

        // 1. Bloqueantes (Somente dias passados)
        if (!isHoje && pontos.isNotEmpty()) {
            // Entrada sem saída ou quantidade ímpar em dia anterior
            if (pontos.size % 2 != 0) {
                inconsistencias.add(InconsistenciaDetectada(Inconsistencia.REGISTROS_IMPARES_PASSADO))
            }
        }

        // 2. Pendentes de Justificativa (Apenas se houver jornada planejada)
        if (temJornadaPlanejada) {
            // Intervalo menor que o mínimo
            validarIntervaloMinimo(
                resumo = resumo,
                pontos = pontos,
                intervaloMinimoAplicavelMinutos =
                    intervaloMinimoAplicavelMinutos
            )?.let(inconsistencias::add)

            // Turno maior que 6h
            resumo.intervalos.forEach { intervalo ->
                if (intervalo.duracaoTurnoMinutos > turnoMaximoMinutos) {
                    inconsistencias.add(
                        InconsistenciaDetectada(
                            Inconsistencia.TURNO_EXCEDIDO_6H,
                            detalhes = "Turno de ${intervalo.duracaoTurnoMinutos / 60}h ${intervalo.duracaoTurnoMinutos % 60}min | Máximo: ${turnoMaximoMinutos / 60}h ${turnoMaximoMinutos % 60}min"
                        )
                    )
                }
            }

            /*
             * Documentação técnica: esta validação cria o registro explicativo
             * para o usuário quando o tempo real trabalhado passa do limite
             * diário. A pendência é gerada sempre (regra separada, sobre
             * exigir justificativa em jornadas longas); o texto só menciona o
             * excedente não contabilizado no banco quando o usuário habilitou
             * excedenteJornadaNaoContabilizaBanco — caso contrário, o
             * excedente ESTÁ sendo contabilizado normalmente e mencionar isso
             * seria enganoso.
             */
            // Jornada acima de 10h
            if (resumo.horasTrabalhadasMinutos > jornadaMaximaDiariaMinutos) {
                val detalhesBase =
                    "Total: ${resumo.horasTrabalhadasMinutos / 60}h ${resumo.horasTrabalhadasMinutos % 60}min | Máximo: ${jornadaMaximaDiariaMinutos / 60}h ${jornadaMaximaDiariaMinutos % 60}min"
                val excedenteNaoContabiliza =
                    contextoJornada?.excedenteJornadaNaoContabilizaBanco == true
                val detalhes = if (excedenteNaoContabiliza) {
                    val excedenteMinutos =
                        resumo.horasTrabalhadasMinutos - jornadaMaximaDiariaMinutos
                    "$detalhesBase | Excedente não contabilizado no banco de horas: ${excedenteMinutos / 60}h ${excedenteMinutos % 60}min (a pagar em folha)"
                } else {
                    detalhesBase
                }
                inconsistencias.add(
                    InconsistenciaDetectada(
                        Inconsistencia.JORNADA_EXCEDIDA_10H,
                        detalhes = detalhes
                    )
                )
            }

            // Descanso entre jornadas menor que 11h
            val primeiroPontoDia = pontos.firstOrNull()
            if (primeiroPontoDia != null) {
                val ultimoPontoAnterior = pontosAnteriores.sortedBy { it.dataHora }.lastOrNull()
                if (ultimoPontoAnterior != null) {
                    val descansoMinutos =
                        Duration.between(ultimoPontoAnterior.dataHora, primeiroPontoDia.dataHora)
                            .toMinutes()
                    if (descansoMinutos < intervaloMinimoInterjornadaMinutos) {
                        inconsistencias.add(
                            InconsistenciaDetectada(
                                Inconsistencia.DESCANSO_INTERJORNADA_INSUFICIENTE,
                                detalhes = "Intervalo de ${descansoMinutos / 60}h ${descansoMinutos % 60}min entre dias | Mínimo: ${intervaloMinimoInterjornadaMinutos / 60}h ${intervaloMinimoInterjornadaMinutos % 60}min"
                            )
                        )
                    }
                }
            }
        }

        // 3. Informativas
        if (resumo.isDiaEspecial && resumo.temPontos) {
            inconsistencias.add(InconsistenciaDetectada(Inconsistencia.TRABALHO_EM_DIA_ESPECIAL))
        }

        /*
         * "Débito de horas" é uma pendência puramente informativa (severidade
         * INFO — não bloqueia nada, só aparece na aba "Informativo" do Painel
         * de Pendências e é resolvida com uma justificativa). Só é exibida
         * quando:
         * - a regra "Comentário em Hora Extra" está ativa e o débito do dia é
         *   significativo (>= 3x o limite tolerado sem justificativa — com
         *   limite = 0, qualquer débito é considerado significativo);
         * - E, se for hoje, já passou do horário previsto de saída do dia (ou
         *   o app não prevê mais nenhum turno/retorno hoje). Isso evita que a
         *   pendência apareça no meio da jornada ou durante uma saída
         *   temporária (almoço, um compromisso pessoal) em que o usuário ainda
         *   vai voltar e pode reverter o débito. Dias passados não têm essa
         *   restrição de horário — já estão encerrados.
         */
        val previsaoHoraSaidaFinal: LocalTime? = if (isHoje) {
            contextoJornada
                ?.let { calcularPrevisaoPontosUseCase(pontos, it) }
                ?.let { it.proximosShifts.lastOrNull()?.horaSaida ?: it.saidaShiftAtual }
        } else {
            null
        }
        val aindaNaoChegouNaSaidaPrevista =
            previsaoHoraSaidaFinal != null && LocalTime.now() < previsaoHoraSaidaFinal

        if (
            resumo.saldoDiaMinutos < 0 &&
            config != null &&
            config.comentarioObrigatorioHoraExtra &&
            kotlin.math.abs(resumo.saldoDiaMinutos) >= 3 * config.limiteHoraExtraSemComentario &&
            !aindaNaoChegouNaSaidaPrevista
        ) {
            inconsistencias.add(InconsistenciaDetectada(Inconsistencia.SALDO_NEGATIVO))
        }

        if (
            !jornadaEmAndamentoHoje &&
            temJornadaPlanejada &&
            resumo.cargaHorariaEfetivaMinutos in 1 until 480
        ) {
            // Jornada planejada menor que 8h é apenas informativa.
            // Não representa inconsistência bloqueante nem pendente.
            inconsistencias.add(InconsistenciaDetectada(Inconsistencia.JORNADA_REDUZIDA))
        }

        // 4. Segurança e Localização (Configurações do Emprego)
        if (config != null) {
            if (config.fotoObrigatoria) {
                pontos.filter { !it.temFotoComprovante }.forEach { ponto ->
                    inconsistencias.add(
                        InconsistenciaDetectada(
                            Inconsistencia.COMPROVANTE_AUSENTE,
                            pontoRelacionadoId = ponto.id
                        )
                    )
                }
            }

            if (config.habilitarLocalizacao && config.latitude != null && config.longitude != null) {
                /*
                 * Registro rápido (widget 1x1 / relógio Wear OS) roda em segundo plano,
                 * sem tempo hábil para obter um fix de GPS confiável — por isso não deve
                 * gerar pendência de geofencing, mesmo sem coordenada capturada.
                 */
                pontos.filterNot { it.origemRegistro.isRegistroRapido }.forEach { ponto ->
                    if (ponto.latitude == null || ponto.longitude == null) {
                        inconsistencias.add(
                            InconsistenciaDetectada(
                                Inconsistencia.FORA_DO_GEOFENCING,
                                pontoRelacionadoId = ponto.id
                            )
                        )
                    } else {
                        val dist = LocationUtils.calcularDistancia(
                            config.latitude,
                            config.longitude,
                            ponto.latitude,
                            ponto.longitude
                        )
                        if (dist > config.raioGeofencing) {
                            inconsistencias.add(
                                InconsistenciaDetectada(
                                    Inconsistencia.FORA_DO_GEOFENCING,
                                    detalhes = "${dist.toInt()}m do local",
                                    pontoRelacionadoId = ponto.id
                                )
                            )
                        }
                    }
                }
            }
        }

        if (inconsistencias.isEmpty()) return null

        val justificativaInconsistencia =
            pontos.firstNotNullOfOrNull { ponto ->
                ponto.justificativaInconsistencia
                    ?.trim()
                    ?.takeIf { it.isNotBlank() }
            }

        return PendenciaDia(
            data = resumo.data,
            inconsistencias = inconsistencias.distinctBy { it.inconsistencia },
            quantidadePontos = pontos.size,
            temJustificativa = justificativaInconsistencia != null,
            justificativa = justificativaInconsistencia,
            isHoje = isHoje
        )
    }

    private data class PausaValidacaoIntervalo(
        val indiceRetorno: Int,
        val saida: Ponto,
        val retorno: Ponto,
        val minutosReais: Int,
        val minutosConsiderados: Int
    )

    private fun validarIntervaloMinimo(
        resumo: ResumoDiaCompleto,
        pontos: List<Ponto>,
        intervaloMinimoAplicavelMinutos: Int
    ): InconsistenciaDetectada? {
        if (intervaloMinimoAplicavelMinutos <= 0) return null
        if (pontos.size < 3) return null

        val pausas = calcularPausasValidacaoIntervalo(pontos)
        if (pausas.isEmpty()) return null

        /*
         * Jornada de 8h ou mais:
         * o intervalo mínimo é a pausa principal de almoço. Café e saída
         * rápida não devem gerar INTERVALO_MINIMO_INSUFICIENTE.
         */
        if (resumo.cargaHorariaEfetivaMinutos >= 480) {
            val saidaIntervaloIdeal =
                resumo.contextoJornadaDia?.saidaIntervaloIdeal
                    ?: resumo.horarioDiaSemana?.saidaIntervaloIdeal

            val almocoPrincipal =
                SelecionarIntervaloPrincipal.selecionar(
                    pontos = pontos,
                    intervaloMinimoMinutos =
                        intervaloMinimoAplicavelMinutos,
                    saidaIntervaloIdeal =
                        saidaIntervaloIdeal
                )

            if (almocoPrincipal != null) {
                val intervaloConsiderado =
                    Duration.between(
                        almocoPrincipal.saida.dataHoraEfetiva,
                        almocoPrincipal.retorno.dataHoraEfetiva
                    )
                        .toMinutes()
                        .toInt()
                        .coerceAtLeast(0)

                if (intervaloConsiderado >= intervaloMinimoAplicavelMinutos) {
                    return null
                }

                return inconsistenciaIntervaloMinimo(
                    realizadoMinutos = intervaloConsiderado,
                    minimoMinutos = intervaloMinimoAplicavelMinutos
                )
            }

            /*
             * Sem almoço principal válido, geramos no máximo uma pendência
             * usando a pausa mais provável de almoço, sem somar pausas.
             */
            val pausaReferencia =
                selecionarPausaReferenciaParaIntervaloInsuficiente(
                    pausas = pausas,
                    saidaIntervaloIdeal = saidaIntervaloIdeal
                )

            /*
             * Basta existir UMA pausa que cumpra o mínimo considerado (já com a
             * tolerância abatida), mesmo fora da janela do almoço ideal; nesse
             * caso não há o que justificar. Antes só a pausa de referência (a mais
             * próxima do almoço ideal) era conferida, e uma pausa curta perto de
             * 12:00 gerava o aviso mesmo havendo outra pausa longa (C-26,
             * CHM-20261113-3FC85987). É a mesma regra do ramo de menos de 8h.
             */
            if (pausas.any { it.minutosConsiderados >= intervaloMinimoAplicavelMinutos }) {
                return null
            }

            return inconsistenciaIntervaloMinimo(
                realizadoMinutos =
                    pausaReferencia.minutosConsiderados,
                minimoMinutos =
                    intervaloMinimoAplicavelMinutos
            )
        }

        /*
         * Jornada menor que 8h:
         * basta existir uma pausa contínua considerada de pelo menos 15min.
         * Não avaliamos toda pausa isoladamente.
         */
        val existePausaSuficiente =
            pausas.any {
                it.minutosConsiderados >= intervaloMinimoAplicavelMinutos
            }

        if (existePausaSuficiente) return null

        val pausaReferencia =
            pausas.maxByOrNull { it.minutosConsiderados }
                ?: return null

        return inconsistenciaIntervaloMinimo(
            realizadoMinutos =
                pausaReferencia.minutosConsiderados,
            minimoMinutos =
                intervaloMinimoAplicavelMinutos
        )
    }

    private fun calcularPausasValidacaoIntervalo(
        pontos: List<Ponto>
    ): List<PausaValidacaoIntervalo> {
        val ordenados = pontos.sortedWith(
            // Competência primeiro, instante real depois: o ponto após a meia-noite
            // continua sendo o último do dia do turno (CHM-20261114-6DC1A4B5).
            compareBy<Ponto> { it.data }
                .thenBy { it.dataHora }
                .thenBy { it.id }
        )

        val pausas = mutableListOf<PausaValidacaoIntervalo>()

        var indiceRetorno = 2
        while (indiceRetorno < ordenados.size) {
            val saida = ordenados[indiceRetorno - 1]
            val retorno = ordenados[indiceRetorno]

            val minutosReais =
                Duration.between(
                    saida.dataHoraReal(),
                    retorno.dataHoraReal()
                )
                    .toMinutes()
                    .toInt()
                    .coerceAtLeast(0)

            val minutosConsiderados =
                Duration.between(
                    saida.dataHoraEfetiva,
                    retorno.dataHoraEfetiva
                )
                    .toMinutes()
                    .toInt()
                    .coerceAtLeast(0)

            pausas += PausaValidacaoIntervalo(
                indiceRetorno = indiceRetorno,
                saida = saida,
                retorno = retorno,
                minutosReais = minutosReais,
                minutosConsiderados = minutosConsiderados
            )

            indiceRetorno += 2
        }

        return pausas
    }

    private fun selecionarPausaReferenciaParaIntervaloInsuficiente(
        pausas: List<PausaValidacaoIntervalo>,
        saidaIntervaloIdeal: LocalTime?
    ): PausaValidacaoIntervalo {
        if (saidaIntervaloIdeal == null) {
            return pausas.maxWithOrNull(
                compareBy<PausaValidacaoIntervalo> {
                    it.minutosConsiderados
                }
                    .thenByDescending { it.indiceRetorno }
            )
                ?: pausas.first()
        }

        return pausas.minWithOrNull(
            compareBy<PausaValidacaoIntervalo> {
                distanciaCircularMinutos(
                    primeiro = it.saida.hora,
                    segundo = saidaIntervaloIdeal
                )
            }
                .thenBy { it.saida.dataHoraReal() }
                .thenBy { it.indiceRetorno }
        )
            ?: pausas.first()
    }

    private fun inconsistenciaIntervaloMinimo(
        realizadoMinutos: Int,
        minimoMinutos: Int
    ): InconsistenciaDetectada {
        return InconsistenciaDetectada(
            Inconsistencia.INTERVALO_MINIMO_INSUFICIENTE,
            detalhes =
                "Realizado: ${realizadoMinutos}min | Mínimo: ${minimoMinutos}min"
        )
    }

    private fun distanciaCircularMinutos(
        primeiro: LocalTime,
        segundo: LocalTime
    ): Int {
        val direta =
            kotlin.math.abs(
                Duration.between(primeiro, segundo)
                    .toMinutes()
                    .toInt()
            )

        return minOf(
            direta,
            24 * 60 - direta
        )
    }

    private fun Ponto.dataHoraReal(): LocalDateTime {
        return LocalDateTime.of(data, hora)
    }


}
