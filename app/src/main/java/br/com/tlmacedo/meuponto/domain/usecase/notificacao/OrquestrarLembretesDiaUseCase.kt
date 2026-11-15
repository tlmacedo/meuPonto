package br.com.tlmacedo.meuponto.domain.usecase.notificacao

import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.notificacao.NotificacaoDia
import br.com.tlmacedo.meuponto.domain.model.notificacao.StatusNotificacaoDia
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoDia
import br.com.tlmacedo.meuponto.domain.model.notificacao.VariaveisMensagemNotificacao
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.NotificacaoDiaRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.service.LembreteAlarmScheduler
import br.com.tlmacedo.meuponto.domain.service.LembreteWorkCanceller
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import br.com.tlmacedo.meuponto.domain.usecase.ponto.SelecionarIntervaloPrincipal
import timber.log.Timber
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

class OrquestrarLembretesDiaUseCase @Inject constructor(
    private val preferenciasRepository: PreferenciasRepository,
    private val empregoRepository: EmpregoRepository,
    private val obterResumoDiaCompleto: ObterResumoDiaCompletoUseCase,
    private val notificacaoDiaRepository: NotificacaoDiaRepository,
    private val pontoRepository: PontoRepository,
    private val alarmScheduler: LembreteAlarmScheduler,
    private val lembreteWorkCanceller: LembreteWorkCanceller,
    private val selecionarMensagem: SelecionarMensagemNotificacaoUseCase,
    private val clock: Clock
) {

    private val formatadorHora = DateTimeFormatter.ofPattern("HH:mm")

    private companion object {
        /** Quantos dias para trás procurar a última saída (ciclos que cruzam a meia-noite). */
        const val JANELA_BUSCA_INTERJORNADA_DIAS = 3L
    }

    suspend operator fun invoke(
        empregoId: Long? = null,
        data: LocalDate = LocalDate.now(clock)
    ) {
        if (data != LocalDate.now(clock)) return

        alarmScheduler.cancelarTodos()
        lembreteWorkCanceller.cancelarWorkersLegados()

        val empId = empregoId
            ?: preferenciasRepository.obterEmpregoAtivoId()
            ?: empregoRepository.buscarAtivos().firstOrNull()?.id

        if (empId == null) {
            salvarIndisponivel(data, "Nenhum emprego ativo")
            return
        }

        val config = preferenciasRepository.obterConfiguracaoNotificacoes(empId)
        if (!preferenciasRepository.isNotificacoesHabilitadas()) {
            salvarIndisponivel(data, "Notificações desativadas")
            return
        }

        val resumo = runCatching { obterResumoDiaCompleto(empId, data) }
            .onFailure { Timber.e(it, "Erro ao montar resumo para notificações do dia") }
            .getOrNull()

        if (resumo == null) {
            salvarIndisponivel(data, "Não foi possível carregar a jornada do dia")
            return
        }

        val contexto = resumo.contextoJornadaDia
        val motivoBloqueio = resumo.motivoBloqueioNotificacaoJornada
        if (motivoBloqueio != null || contexto == null) {
            salvarIndisponivel(
                data = data,
                motivo = motivoBloqueio ?: "Dia sem jornada útil"
            )
            Timber.d(
                "Lembretes de jornada bloqueados em %s: %s",
                data,
                motivoBloqueio ?: "Dia sem jornada útil"
            )
            return
        }

        /*
         * Para notificações, a hora válida é a hora efetiva/considerada.
         * Se houve tolerância no retorno do almoço, a previsão de saída
         * deve partir da hora considerada, e não da hora real.
         */
        val pontos = ordenarPontosParaNotificacao(resumo.pontos)
        val intervaloPrincipal = SelecionarIntervaloPrincipal.selecionar(
            pontos = pontos,
            intervaloMinimoMinutos = contexto.intervaloMinimoMinutos,
            saidaIntervaloIdeal = contexto.saidaIntervaloIdeal
        )
        val saidaAlmocoPendente = selecionarSaidaIntervaloPendente(
            pontos = pontos
        )
        val apelido = preferenciasRepository.obterApelidoUsuario()
            ?.takeIf { it.isNotBlank() }
            ?: "Tudo bem"
        val tom = preferenciasRepository.obterTomMensagensNotificacao()
        val agora = LocalDateTime.now(clock)
        val notificacoes = mutableListOf<NotificacaoDia>()
        val variaveisBase = variaveisBase(apelido, resumo)

        fun registrar(
            tipo: TipoNotificacaoDia,
            horarioBase: LocalDateTime?,
            ativo: Boolean,
            motivoCancelado: String? = null,
            motivoIndisponivel: String? = null,
            offset: Int = 0,
            variaveis: VariaveisMensagemNotificacao = variaveisBase
        ) {
            val horario = horarioBase?.plusMinutes(offset.toLong())
            val tipoMensagem = selecionarMensagem.tipoParaLembrete(tipo, offset)
            val variaveisRender = variaveis.copy(minutos = formatarMinutos(kotlin.math.abs(offset)))
            val mensagem = selecionarMensagem.selecionarEstavel(
                tipo = tipoMensagem,
                variaveis = variaveisRender,
                chave = selecionarMensagem.chaveEstavel(data, tipoMensagem, offset),
                tom = tom
            )
            val status = when {
                !ativo -> StatusNotificacaoDia.INDISPONIVEL
                motivoCancelado != null -> StatusNotificacaoDia.CANCELADA
                motivoIndisponivel != null -> StatusNotificacaoDia.INDISPONIVEL
                horario == null -> StatusNotificacaoDia.INDISPONIVEL
                !horario.isAfter(agora) -> StatusNotificacaoDia.INDISPONIVEL
                !alarmScheduler.podeAgendarExato() -> StatusNotificacaoDia.INDISPONIVEL
                else -> StatusNotificacaoDia.AGENDADA
            }
            val motivo = when {
                !ativo -> "Lembrete desativado"
                motivoCancelado != null -> motivoCancelado
                motivoIndisponivel != null -> motivoIndisponivel
                horario == null -> "Horário não configurado"
                !horario.isAfter(agora) -> "Horário já passou"
                !alarmScheduler.podeAgendarExato() -> "Permissão de alarme exato indisponível"
                else -> null
            }
            val notificacao = NotificacaoDia(
                tipo = tipo,
                data = data,
                horario = horario,
                mensagem = mensagem.corpo,
                status = status,
                motivo = motivo,
                tipoMensagem = tipoMensagem,
                titulo = mensagem.titulo,
                acoes = mensagem.acoes
            )
            notificacoes += notificacao
            if (status == StatusNotificacaoDia.AGENDADA && horario != null) {
                alarmScheduler.agendar(tipo, empId, horario, mensagem, offset)
            }
        }

        val inicio = contexto.entradaIdeal?.let { data.atTime(it) }
        val pontoAntesInicio = inicio != null && pontos.any { !it.dataHoraEfetiva.isAfter(inicio) }

        /*
         * Interjornada: se o dia ainda não tem ponto e a última saída (inclusive uma batida
         * de madrugada do ciclo de ontem) deixa a entrada permitida DEPOIS do início normal,
         * o início normal vira um aviso único de descanso e a série insistente de "hora de
         * começar" passa para o horário permitido (sem os avisos "antes").
         */
        val entradaPermitida = if (
            config.horaComecaAtivo && inicio != null && pontos.isEmpty()
        ) {
            calcularEntradaPermitida(
                empregoId = empId,
                data = data,
                inicio = inicio,
                agora = agora,
                intervaloMinimoInterjornadaMinutos = contexto.intervaloMinimoInterjornadaMinutos
            )
        } else {
            null
        }

        if (entradaPermitida != null && inicio != null) {
            val permitidaFormatada = entradaPermitida.toLocalTime().format(formatadorHora)
            // O aviso toca no início normal: o tempo restante é contado a partir desse instante.
            val restanteMinutos = Duration.between(maxOf(inicio, agora), entradaPermitida)
                .toMinutes().toInt().coerceAtLeast(0)
            registrar(
                tipo = TipoNotificacaoDia.ENTRE_JORNADAS,
                horarioBase = inicio,
                ativo = true,
                offset = 0,
                variaveis = variaveisBase.copy(
                    proximaEntradaPermitida = permitidaFormatada,
                    tempoDescansoEntreJornadas = formatarMinutos(contexto.intervaloMinimoInterjornadaMinutos),
                    tempoRestante = formatarMinutos(restanteMinutos)
                )
            )
        }

        val horarioInicioSerie = entradaPermitida ?: inicio
        val variaveisInicio = if (entradaPermitida != null) {
            variaveisBase.copy(horarioEntrada = entradaPermitida.toLocalTime().format(formatadorHora))
        } else {
            variaveisBase
        }
        offsets(
            config.entradaAntesMinutos,
            config.entradaNoHorarioAtivo,
            config.entradaDepoisMinutos
        )
            .filter { entradaPermitida == null || it >= 0 }
            // Se só havia "antes", mantém ao menos o lembrete no horário permitido.
            .ifEmpty { listOf(0) }
            .forEach { offset ->
                registrar(
                    tipo = TipoNotificacaoDia.INICIO,
                    horarioBase = horarioInicioSerie,
                    ativo = config.horaComecaAtivo,
                    motivoCancelado = when {
                        pontoAntesInicio -> "Já existe registro antes do início da jornada"
                        pontos.isNotEmpty() -> "Jornada já iniciada"
                        else -> null
                    },
                    offset = offset,
                    variaveis = variaveisInicio
                )
            }

        val entradaIdeal = contexto.entradaIdeal
        val saidaIntervaloIdeal = contexto.saidaIntervaloIdeal
        val entradaConsiderada = pontos.getOrNull(0)?.horaEfetiva
        val horarioIntervalo =
            if (
                entradaConsiderada != null &&
                entradaIdeal != null &&
                saidaIntervaloIdeal != null
            ) {
                val offsetEntrada =
                    Duration.between(entradaIdeal, entradaConsiderada)
                        .toMinutes()

                data.atTime(
                    saidaIntervaloIdeal.plusMinutes(offsetEntrada)
                )
            } else {
                null
            }

        offsets(
            config.intervaloAntesMinutos,
            config.intervaloNoHorarioAtivo,
            config.intervaloDepoisMinutos
        )
            .forEach { offset ->
                registrar(
                    tipo = TipoNotificacaoDia.INTERVALO,
                    horarioBase = horarioIntervalo,
                    ativo = config.horaIntervaloAtivo,
                    motivoCancelado = when {
                        pontos.isEmpty() ->
                            "Aguardando registro de entrada"

                        intervaloPrincipal != null ||
                                saidaAlmocoPendente != null ->
                            "Saída para intervalo já registrada"

                        else -> null
                    },
                    offset = offset
                )
            }

        val horarioRetornoBase = saidaAlmocoPendente?.let { saidaAlmoco ->
            /*
             * Retorno é calculado a partir da hora considerada/efetiva da
             * saída de almoço. A tolerância não é recalculada aqui.
             */
            saidaAlmoco.dataHoraEfetiva
                .plusMinutes(contexto.intervaloMinimoMinutos.toLong())
        }

        val retornoOffsets = offsets(
            antesMinutos = config.retornoAntesMinutos,
            noHorario = config.retornoNoHorarioAtivo,
            depoisMinutos = config.retornoDepoisMinutos
        )

        val podeAgendarRetorno = config.horaRetornarAtivo &&
                saidaAlmocoPendente != null &&
                horarioRetornoBase != null

        if (podeAgendarRetorno) {
            retornoOffsets.forEach { offset ->
                registrar(
                    tipo = TipoNotificacaoDia.RETORNO,
                    horarioBase = horarioRetornoBase,
                    ativo = true,
                    offset = offset,
                    variaveis = variaveisBase.copy(
                        horarioVoltaIntervalo = horarioRetornoBase!!.toLocalTime()
                            .format(formatadorHora)
                    )
                )
            }
        } else if (config.horaRetornarAtivo) {
            registrar(
                tipo = TipoNotificacaoDia.RETORNO,
                horarioBase = null,
                ativo = true,
                motivoCancelado = when {
                    intervaloPrincipal != null ->
                        "Retorno do almoço já registrado"

                    pontos.size % 2 == 1 ->
                        "Aguardando saída para almoço"

                    else ->
                        "Não foi possível calcular o horário"
                }
            )
        }

        val horarioSaidaBase = calcularHorarioSaida(
            pontos = pontos,
            jornadaMinutos = contexto.jornadaDoDiaMinutos
        )

        val saidaOffsets = offsets(
            antesMinutos = config.saidaAntesMinutos,
            noHorario = config.saidaNoHorarioAtivo,
            depoisMinutos = config.saidaDepoisMinutos
        )
        val podeAgendarSaida = config.horaIrCasaAtivo &&
            pontos.size >= 3 &&
            pontos.size % 2 == 1 &&
            horarioSaidaBase != null

        if (podeAgendarSaida) {
            saidaOffsets.forEach { offset ->
                registrar(
                    tipo = TipoNotificacaoDia.SAIDA,
                    horarioBase = horarioSaidaBase,
                    ativo = true,
                    offset = offset,
                    variaveis = variaveisBase.copy(
                        horarioSaida = horarioSaidaBase!!.toLocalTime().format(formatadorHora)
                    )
                )
            }
        } else if (config.horaIrCasaAtivo) {
            registrar(
                tipo = TipoNotificacaoDia.SAIDA,
                horarioBase = null,
                ativo = true,
                motivoCancelado = when {
                    pontos.size < 3 -> "Aguardando retorno do almoço"
                    pontos.size >= 4 && pontos.size % 2 == 0 -> "Saída final já registrada"
                    else -> "Não foi possível calcular o horário"
                }
            )
        }

        val alertaTurnoMaximo = calcularAlertaTurnoMaximo(
            pontos = pontos,
            turnoMaximoMinutos = contexto.turnoMaximoMinutos,
            antecedenciaMinutos = config.turnoMaximoAntecedenciaMinutos
        )
        registrar(
            tipo = TipoNotificacaoDia.TURNO_MAXIMO,
            horarioBase = alertaTurnoMaximo.horarioBase,
            ativo = config.turnoMaximoExcedidoAtivo,
            motivoCancelado = alertaTurnoMaximo.motivoCancelado,
            motivoIndisponivel = alertaTurnoMaximo.motivoIndisponivel,
            offset = alertaTurnoMaximo.offsetMinutos,
            variaveis = variaveisBase.copy(
                tempoRestante = formatarMinutos(
                    kotlin.math.abs(alertaTurnoMaximo.offsetMinutos)
                )
            )
        )

        val alertaJornadaMaxima = calcularAlertaJornadaMaxima(
            pontos = pontos,
            jornadaMaximaMinutos = contexto.jornadaMaximaDiariaMinutos,
            antecedenciaMinutos = config.jornadaMaximaAntecedenciaMinutos
        )
        registrar(
            tipo = TipoNotificacaoDia.JORNADA_MAXIMA,
            horarioBase = alertaJornadaMaxima.horarioBase,
            ativo = config.jornadaMaximaExcedidaAtivo,
            motivoCancelado = alertaJornadaMaxima.motivoCancelado,
            motivoIndisponivel = alertaJornadaMaxima.motivoIndisponivel,
            offset = alertaJornadaMaxima.offsetMinutos,
            variaveis = variaveisBase.copy(
                tempoRestante = formatarMinutos(alertaJornadaMaxima.tempoRestanteMinutos)
            )
        )

        notificacaoDiaRepository.salvar(data, notificacoes)
    }

    /**
     * Entrada permitida de hoje quando a interjornada empurra o início para depois do
     * horário normal; null quando não há saída anterior a considerar ou o descanso já
     * está cumprido no início normal.
     */
    private suspend fun calcularEntradaPermitida(
        empregoId: Long,
        data: LocalDate,
        inicio: LocalDateTime,
        agora: LocalDateTime,
        intervaloMinimoInterjornadaMinutos: Int
    ): LocalDateTime? {
        val anteriores = runCatching {
            pontoRepository.buscarPorEmpregoEPeriodo(
                empregoId = empregoId,
                dataInicio = data.minusDays(JANELA_BUSCA_INTERJORNADA_DIAS),
                dataFim = data.minusDays(1)
            )
        }.onFailure { Timber.e(it, "Erro ao buscar pontos anteriores para a interjornada") }
            .getOrNull()
            ?: return null

        val ultimaSaida = CalculoInterjornadaLembrete.ultimaSaidaAntesDe(anteriores, maxOf(inicio, agora))
            ?: return null
        val permitida = CalculoInterjornadaLembrete.entradaPermitida(
            ultimaSaida,
            intervaloMinimoInterjornadaMinutos
        )
        return permitida.takeIf { it.isAfter(inicio) }
    }

    private suspend fun salvarIndisponivel(data: LocalDate, motivo: String) {
        notificacaoDiaRepository.salvar(
            data,
            TipoNotificacaoDia.entries.map { tipo ->
                NotificacaoDia(
                    tipo = tipo,
                    data = data,
                    horario = null,
                    mensagem = "",
                    status = StatusNotificacaoDia.INDISPONIVEL,
                    motivo = motivo
                )
            }
        )
    }

    private fun offsets(antesMinutos: Int, noHorario: Boolean, depoisMinutos: Int): List<Int> =
        buildList {
            if (antesMinutos > 0) add(-antesMinutos)
            if (noHorario) add(0)
            if (depoisMinutos > 0) add(depoisMinutos)
        }.ifEmpty { listOf(0) }

    private fun variaveisBase(
        apelido: String,
        resumo: ResumoDiaCompleto
    ): VariaveisMensagemNotificacao {
        val contexto = resumo.contextoJornadaDia
        return VariaveisMensagemNotificacao(
            nome = apelido,
            horarioEntrada = contexto?.entradaIdeal?.format(formatadorHora) ?: "--:--",
            horarioSaidaIntervalo = contexto?.saidaIntervaloIdeal?.format(formatadorHora)
                ?: "--:--",
            horarioVoltaIntervalo = contexto?.voltaIntervaloIdeal?.format(formatadorHora)
                ?: "--:--",
            horarioSaida = contexto?.saidaIdeal?.format(formatadorHora) ?: "--:--",
            saldoDia = resumo.saldoDiaFormatado,
            tempoTrabalhado = formatarMinutos(resumo.horasTrabalhadasMinutos),
            tempoIntervalo = formatarMinutos(contexto?.intervaloMinimoMinutos ?: 0),
            limiteTurnoSemIntervalo = formatarMinutos(contexto?.turnoMaximoMinutos ?: 0),
            limiteJornadaDia = formatarMinutos(contexto?.jornadaMaximaDiariaMinutos ?: 0),
            empresaApelido = contexto?.emprego?.nomeExibicao ?: "seu trabalho"
        )
    }

    private fun calcularHorarioSaida(
        pontos: List<Ponto>,
        jornadaMinutos: Int
    ): LocalDateTime? {
        val pontosOrdenados = ordenarPontosParaNotificacao(pontos)

        if (
            pontosOrdenados.size < 3 ||
            pontosOrdenados.size % 2 == 0
        ) {
            return null
        }

        val entradaTurnoAtual =
            pontosOrdenados.lastOrNull()
                ?: return null

        val minutosTrabalhadosFechados =
            calcularMinutosTrabalhadosFechadosAntesDoTurnoAtual(
                pontosOrdenados
            )

        val minutosRestantes =
            (jornadaMinutos - minutosTrabalhadosFechados)
                .coerceAtLeast(0)

        /*
         * A saída final parte da hora considerada/efetiva da entrada atual.
         * Assim, um retorno de almoço com tolerância aplicada não adiciona
         * a tolerância ao restante da jornada.
         */
        return entradaTurnoAtual.dataHoraEfetiva
            .plusMinutes(minutosRestantes.toLong())
    }

    private fun calcularMinutosTrabalhadosFechadosAntesDoTurnoAtual(
        pontos: List<Ponto>
    ): Int {
        val limiteExclusivo = pontos.lastIndex
        if (limiteExclusivo <= 0) return 0

        return pontos
            .subList(0, limiteExclusivo)
            .chunked(2)
            .sumOf { par ->
                val entrada = par.getOrNull(0) ?: return@sumOf 0
                val saida = par.getOrNull(1) ?: return@sumOf 0

                Duration.between(
                    entrada.dataHoraEfetiva,
                    saida.dataHoraEfetiva
                )
                    .toMinutes()
                    .toInt()
                    .coerceAtLeast(0)
            }
    }

    private fun ordenarPontosParaNotificacao(
        pontos: List<Ponto>
    ): List<Ponto> {
        return pontos.sortedWith(
            // Competência primeiro, instante efetivo (data real + hora considerada)
            // depois: evita que o ponto após a meia-noite vire o primeiro do dia
            // (CHM-20261114-6DC1A4B5).
            compareBy<Ponto> { it.data }
                .thenBy { it.dataHoraEfetiva }
                .thenBy { it.id }
        )
    }

    private fun selecionarSaidaIntervaloPendente(
        pontos: List<Ponto>
    ): Ponto? {
        if (pontos.size < 2 || pontos.size % 2 != 0) return null

        /*
         * Para a notificação de retorno, qualquer saída aberta precisa gerar
         * um próximo lembrete de volta. A regra de almoço principal continua
         * separada em SelecionarIntervaloPrincipal, usada apenas quando o
         * intervalo já foi fechado e precisa ser classificado para cálculo.
         *
         * Sem isso, uma saída curta fora da janela do almoço ficava sem alerta
         * de retorno e a sequência de próximos lembretes parecia travada.
         */
        return pontos.last()
    }

    private fun distanciaCircularMinutos(
        primeiro: LocalTime,
        segundo: LocalTime
    ): Int {
        val direta = kotlin.math.abs(
            Duration.between(primeiro, segundo)
                .toMinutes()
                .toInt()
        )

        return minOf(direta, 24 * 60 - direta)
    }

    private fun calcularAlertaTurnoMaximo(
        pontos: List<Ponto>,
        turnoMaximoMinutos: Int,
        antecedenciaMinutos: Int
    ): AlertaExatoCalculado {
        if (pontos.isEmpty()) {
            return AlertaExatoCalculado(
                horarioBase = null,
                offsetMinutos = -antecedenciaMinutos,
                motivoIndisponivel = "Aguardando registro de entrada"
            )
        }

        val pontosOrdenados = ordenarPontosParaNotificacao(pontos)
        val entradaTurno = when {
            pontosOrdenados.size % 2 == 1 -> pontosOrdenados.last()
            pontosOrdenados.size >= 2 -> pontosOrdenados[pontosOrdenados.lastIndex - 1]
            else -> null
        } ?: return AlertaExatoCalculado(
            horarioBase = null,
            offsetMinutos = -antecedenciaMinutos,
            motivoIndisponivel = "Não foi possível identificar o turno atual"
        )

        val horarioBase = entradaTurno.dataHoraEfetiva.plusMinutes(turnoMaximoMinutos.toLong())
        val horarioAlerta = horarioBase.minusMinutes(antecedenciaMinutos.toLong())
        val saidaTurno = pontosOrdenados.lastOrNull().takeIf { pontosOrdenados.size % 2 == 0 }
        val motivo = when {
            saidaTurno != null && !saidaTurno.dataHoraEfetiva.isAfter(horarioAlerta) ->
                "Turno já encerrado antes do alerta"

            else -> null
        }
        val motivoIndisponivel = when {
            pontosOrdenados.size % 2 == 0 -> "Nenhum turno aberto no momento"
            else -> null
        }

        return AlertaExatoCalculado(
            horarioBase = horarioBase,
            offsetMinutos = -antecedenciaMinutos,
            motivoCancelado = motivo,
            motivoIndisponivel = motivoIndisponivel,
            tempoRestanteMinutos = turnoMaximoMinutos
        )
    }

    private fun calcularAlertaJornadaMaxima(
        pontos: List<Ponto>,
        jornadaMaximaMinutos: Int,
        antecedenciaMinutos: Int
    ): AlertaExatoCalculado {
        if (pontos.isEmpty()) {
            return AlertaExatoCalculado(
                horarioBase = null,
                offsetMinutos = -antecedenciaMinutos,
                motivoIndisponivel = "Aguardando registro de entrada"
            )
        }

        val pontosOrdenados = ordenarPontosParaNotificacao(pontos)
        val turnoAberto = pontosOrdenados.size % 2 == 1
        val entradaReferencia = when {
            turnoAberto -> pontosOrdenados.last()
            pontosOrdenados.size >= 2 -> pontosOrdenados[pontosOrdenados.lastIndex - 1]
            else -> null
        } ?: return AlertaExatoCalculado(
            horarioBase = null,
            offsetMinutos = -antecedenciaMinutos,
            motivoIndisponivel = "Não foi possível identificar a última entrada"
        )

        val minutosFechadosAntesTurnoAtual =
            calcularMinutosTurnosFechadosAntesDoUltimoTurno(pontosOrdenados)
        val tempoRestante = (jornadaMaximaMinutos - minutosFechadosAntesTurnoAtual).coerceAtLeast(0)
        if (tempoRestante <= 0) {
            return AlertaExatoCalculado(
                horarioBase = null,
                offsetMinutos = -antecedenciaMinutos,
                motivoIndisponivel = "Jornada máxima já alcançada",
                tempoRestanteMinutos = 0
            )
        }

        val horarioBase = entradaReferencia.dataHoraEfetiva.plusMinutes(tempoRestante.toLong())
        val horarioAlerta = horarioBase.minusMinutes(antecedenciaMinutos.toLong())
        val saidaFinal = pontosOrdenados.lastOrNull().takeIf { !turnoAberto }
        val motivo = when {
            saidaFinal != null && !saidaFinal.dataHoraEfetiva.isAfter(horarioAlerta) ->
                "Jornada encerrada antes do alerta"

            else -> null
        }
        val motivoIndisponivel = when {
            !turnoAberto -> "Nenhuma jornada aberta no momento"
            else -> null
        }

        return AlertaExatoCalculado(
            horarioBase = horarioBase,
            offsetMinutos = -antecedenciaMinutos,
            motivoCancelado = motivo,
            motivoIndisponivel = motivoIndisponivel,
            tempoRestanteMinutos = tempoRestante
        )
    }

    private fun calcularMinutosTurnosFechadosAntesDoUltimoTurno(pontos: List<Ponto>): Int {
        val limiteExclusivo = if (pontos.size % 2 == 1) pontos.lastIndex else (pontos.size - 2)
        if (limiteExclusivo <= 0) return 0

        return pontos
            .subList(0, limiteExclusivo)
            .chunked(2)
            .sumOf { par ->
                val entrada = par.getOrNull(0) ?: return@sumOf 0
                val saida = par.getOrNull(1) ?: return@sumOf 0
                Duration.between(entrada.dataHoraEfetiva, saida.dataHoraEfetiva)
                    .toMinutes()
                    .toInt()
                    .coerceAtLeast(0)
            }
    }

    private fun formatarMinutos(minutos: Int): String =
        when {
            minutos <= 0 -> "0 minutos"
            minutos == 1 -> "1 minuto"
            minutos < 60 -> "$minutos minutos"
            minutos % 60 == 0 -> "${minutos / 60}h"
            else -> "${minutos / 60}h ${minutos % 60}min"
        }

    private data class AlertaExatoCalculado(
        val horarioBase: LocalDateTime?,
        val offsetMinutos: Int,
        val motivoCancelado: String? = null,
        val motivoIndisponivel: String? = null,
        val tempoRestanteMinutos: Int = 0
    )
}
