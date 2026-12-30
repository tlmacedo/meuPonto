// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/ObterResumoDiaCompletoUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.extensions.calcularDebitoIntegralMinutos
import br.com.tlmacedo.meuponto.domain.extensions.calcularJornadaConsideradaMinutos
import br.com.tlmacedo.meuponto.domain.extensions.calcularTempoAbonadoMinutos
import br.com.tlmacedo.meuponto.domain.extensions.entraComoTipoPrincipalDoDia
import br.com.tlmacedo.meuponto.domain.extensions.isAtestadoOrFalse
import br.com.tlmacedo.meuponto.domain.extensions.isDayOffOrFalse
import br.com.tlmacedo.meuponto.domain.extensions.isDescansoOrFalse
import br.com.tlmacedo.meuponto.domain.extensions.isDiminuirBancoOrFalse
import br.com.tlmacedo.meuponto.domain.extensions.isFaltaInjustificadaOrFalse
import br.com.tlmacedo.meuponto.domain.extensions.isFaltaJustificadaOrFalse
import br.com.tlmacedo.meuponto.domain.extensions.isFeriasOrFalse
import br.com.tlmacedo.meuponto.domain.extensions.prioridade
import br.com.tlmacedo.meuponto.domain.extensions.regraNegocio
import br.com.tlmacedo.meuponto.domain.extensions.zeraJornadaOrFalse
import br.com.tlmacedo.meuponto.domain.mapper.toIntervalosPonto
import br.com.tlmacedo.meuponto.domain.model.ContextoJornadaDia
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.IntervaloPonto
import br.com.tlmacedo.meuponto.domain.model.ModoLimiteExcedente
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.model.feriado.toTipoAusencia
import br.com.tlmacedo.meuponto.domain.model.inconsistencia.StatusDiaResumo
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.ferias.CalcularMetadataFeriasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.ferias.MetadataFerias
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import br.com.tlmacedo.meuponto.domain.usecase.jornada.ObterContextoJornadaDiaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.saldo.ClassificarHorasDiaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.saldo.ParametrosClassificacao
import br.com.tlmacedo.meuponto.domain.usecase.saldo.TrechoTrabalhado
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import timber.log.Timber
import java.time.Duration
import java.time.LocalDate
import javax.inject.Inject

/**
 * Resumo completo de um dia (pontos, ausências, feriado, jornada e saldo).
 *
 * Campos do teto diário / retenção (CHM-20261130-3F748AF8):
 * - [horasTrabalhadasMinutos] é sempre o BRUTO (só pontos); [horasTrabalhadasParaSaldoMinutos] é o
 *   que entra no saldo/banco depois do teto; [retidoMinutos] é o que ficou "aguardando conciliação".
 * - A igualdade `horasTrabalhadasParaSaldoMinutos + retidoMinutos = bruto` só vale em GLOBAL com
 *   teto >= carga considerada. Fora disso ela NÃO deve ser usada para reconstruir o bruto.
 * - GLOBAL com teto < carga: o saldo segue a aritmética legada (min(bruto, teto), RF14) e a jornada
 *   obrigatória perdida pelo teto não aparece em nenhum campo; o retido só conta o que passa da carga.
 * - POR_CATEGORIA: há conversão da hora noturna reduzida, então trabalhado-para-saldo e retido são
 *   medidos em minutos já convertidos e a relação com o bruto não vale.
 * - Turno aberto: o turno em andamento não entra no consolidado; o retido é o do último cálculo
 *   (turnos fechados) e pode divergir do saldo visual da Home até o turno ser fechado.
 * - Ausência que neutraliza o banco ou debita integral zera o retido (o saldo ignora o trabalhado).
 */
data class ResumoDiaCompleto(
    val data: LocalDate,
    val resumoDia: ResumoDia,
    val pontos: List<Ponto> = emptyList(),
    val ausencias: List<Ausencia> = emptyList(),
    val feriado: Feriado? = null,
    val feriadosDoDia: List<Feriado> = listOfNotNull(feriado),
    val horarioDiaSemana: HorarioDiaSemana? = null,
    val tipoAusencia: TipoAusencia? = resumoDia.tipoAusencia,
    val descricaoDiaEspecial: String? = null,
    val contextoJornadaDia: ContextoJornadaDia? = null,
    val metadataFerias: MetadataFerias? = null,

    /**
     * Valores finais calculados pela regra de negócio de ausência.
     *
     * Importante:
     * - horasTrabalhadasMinutos continua sendo só ponto/turnos.
     * - tempoAbonadoMinutos é tempo computável, mas não trabalhado.
     * - saldoDiaMinutos usa a política da ausência.
     */
    val jornadaConsideradaMinutosCalculada: Int? = null,
    val tempoAbonadoMinutosCalculado: Int = 0,
    val saldoDiaMinutosCalculado: Int? = null,

    /**
     * Teto diário (CHM-20261130-3F748AF8, C-07): trabalhado que entra no saldo/banco,
     * já limitado por ClassificarHorasDiaUseCase; null = sem teto (usa o bruto).
     */
    val horasTrabalhadasParaSaldoMinutosCalculado: Int? = null,
    val retidoMinutosCalculado: Int = 0,
    /** Teto diário vigente quando a regra está ativa; null quando desligada. */
    val limiteParaSaldoMinutos: Int? = null
) {
    val intervalos: List<IntervaloPonto>
        get() = pontos.toIntervalosPonto(
            intervaloMinimoMinutos = resumoDia.intervaloPrevistoMinutos,
            toleranciaVoltaIntervaloMinutos = resumoDia.toleranciaIntervaloMinutos,
            saidaIntervaloIdeal = contextoJornadaDia?.saidaIntervaloIdeal
                ?: horarioDiaSemana?.saidaIntervaloIdeal,
            toleranciaAplicadaPrimeiroIntervalo =
                contextoJornadaDia?.toleranciaAplicadaPrimeiroIntervalo ?: true
        )
    val declaracoesDoDia: List<Ausencia>
        get() = ausencias.filter {
            it.tipo == TipoAusencia.Declaracao || it.tipo == TipoAusencia.Abono
        }

    val temDeclaracao: Boolean
        get() = declaracoesDoDia.isNotEmpty()

    val totalComputadoMinutos: Int
        get() = horasTrabalhadasMinutos + tempoAbonadoMinutos

    val totalComputadoFormatado: String
        get() = formatarMinutos(totalComputadoMinutos)

    val tempoAbonadoFormatado: String
        get() = formatarMinutos(tempoAbonadoMinutos)

    val saldoDiaFormatado: String
        get() = formatarSaldo(saldoDiaMinutos)

    val temIntervalo: Boolean
        get() = intervalos.any { it.temPausaAntes }

    val horasTrabalhadasMinutos: Int
        get() = intervalos.sumOf { it.duracaoTurnoMinutos }

    /** Trabalhado que compõe saldo/banco e o card da Home (após o teto diário). */
    val horasTrabalhadasParaSaldoMinutos: Int
        get() = horasTrabalhadasParaSaldoMinutosCalculado ?: horasTrabalhadasMinutos

    /** Minutos retidos acima do teto diário; 0 quando a regra está desligada. */
    val retidoMinutos: Int
        get() = retidoMinutosCalculado

    val horasTrabalhadas: Duration
        get() = Duration.ofMinutes(horasTrabalhadasMinutos.toLong())

    val tempoAbonadoMinutos: Int
        get() = tempoAbonadoMinutosCalculado

    val cargaHorariaEfetivaMinutos: Int
        get() = jornadaConsideradaMinutosCalculada
            ?: resumoDia.jornadaConsideradaMinutos

    val minutosComputaveisJornada: Int
        get() = horasTrabalhadasMinutos + tempoAbonadoMinutos

    val saldoDiaMinutos: Int
        get() {
            /*
             * Dia sem ponto e sem ausência não gera horas nem falta automática: o saldo
             * do dia é 0, não débito. Continua contando como incompleto (`isIncompleto`)
             * e como pendência operacional no banco. Vale também para hoje antes da
             * primeira batida e para dias futuros.
             */
            if (isSemRegistro) return 0

            return saldoDiaMinutosCalculado
                ?: (minutosComputaveisJornada - cargaHorariaEfetivaMinutos)
        }

    val cargaHorariaEfetiva: Duration
        get() = Duration.ofMinutes(cargaHorariaEfetivaMinutos.toLong())

    val saldoDia: Duration
        get() = Duration.ofMinutes(saldoDiaMinutos.toLong())

    val isDiaEspecial: Boolean
        get() = tipoAusencia != null || temFeriado

    val zeraJornada: Boolean
        get() = tipoAusencia.zeraJornadaOrFalse

    val temPontos: Boolean
        get() = pontos.isNotEmpty()

    val isHojeSemPontoRegistrado: Boolean
        get() = isHoje && pontos.isEmpty() && !isDiaEspecial

    /** Dia sem ponto e sem nenhuma ausência ativa. Qualquer ausência, inclusive declaração/abono, tira o dia desta condição. */
    val isSemRegistro: Boolean
        get() = pontos.isEmpty() && ausencias.isEmpty()

    /** Dia sem registro que deveria ter jornada (útil: sem feriado, férias e com carga prevista). */
    val isSemRegistroEmDiaUtil: Boolean
        get() = isSemRegistro && isDiaUtil

    /**
     * Dia útil sem ponto e sem ausência que já passou: a pendência só nasce no dia seguinte.
     * Hoje sem ponto é neutro e dia futuro não é "sem registro". Predicado único usado pelo
     * painel do histórico, pelo CSV e pelo espelho de ponto (PDF).
     */
    val isSemRegistroPassadoEmDiaUtil: Boolean
        get() = isSemRegistroEmDiaUtil && !isFuturo && !isHoje

    val jornadaCompleta: Boolean
        get() = pontos.size >= 4

    val temFeriado: Boolean
        get() = feriadosDoDia.isNotEmpty()

    val ausenciaPrincipal: Ausencia?
        get() = ausencias
            .filter { it.entraComoTipoPrincipalDoDia }
            .maxByOrNull { it.tipo.prioridade }

    val declaracoes: List<Ausencia>
        get() = declaracoesDoDia

    val totalMinutosDeclaracoes: Int
        get() = declaracoes.sumOf { it.duracaoAbonoMinutos ?: 0 }

    val isFuturo: Boolean
        get() = data.isAfter(LocalDate.now())

    val isHoje: Boolean
        get() = data == LocalDate.now()

    val temProblemas: Boolean
        get() = resumoDia.status in setOf(
            StatusDiaResumo.NEGATIVO,
            StatusDiaResumo.FALTA
        )

    val isDescanso: Boolean
        get() = tipoAusencia.isDescansoOrFalse

    val isFerias: Boolean
        get() = tipoAusencia.isFeriasOrFalse

    val isAtestado: Boolean
        get() = tipoAusencia.isAtestadoOrFalse

    /** Dia sem jornada na escala, que não seja feriado nem férias. */
    val isFolgaSemanal: Boolean
        get() = !temFeriado && !isFerias && (horarioDiaSemana?.cargaHorariaMinutos ?: 0) == 0

    /** Folga semanal ou DayOff abonado. */
    val isFolga: Boolean
        get() = isFolgaSemanal || isDayOff

    val isDayOff: Boolean
        get() = tipoAusencia.isDayOffOrFalse

    val isFaltaJustificada: Boolean
        get() = tipoAusencia.isFaltaJustificadaOrFalse

    val isFaltaInjustificada: Boolean
        get() = tipoAusencia.isFaltaInjustificadaOrFalse

    /** Qualquer tipo de falta (justificada ou não). */
    val isFalta: Boolean
        get() = isFaltaJustificada || isFaltaInjustificada

    val isDiminuirBanco: Boolean
        get() = tipoAusencia.isDiminuirBancoOrFalse

    /**
     * Motivo pelo qual os lembretes de jornada do dia não devem ser
     * agendados/disparados, ou null se o dia é elegível para lembretes.
     *
     * Único ponto de verdade dessa regra: usado tanto pelo agendamento
     * (OrquestrarLembretesDiaUseCase) quanto pela re-checagem no disparo
     * do alarme (LembreteAlarmReceiver), evitando que as duas cópias
     * divirjam silenciosamente.
     */
    val motivoBloqueioNotificacaoJornada: String?
        get() = when {
            isFerias -> "Lembretes bloqueados: período de férias"
            isAtestado -> "Lembretes bloqueados: ausência por atestado"
            isDayOff -> "Lembretes bloqueados: day off"
            isFaltaJustificada -> "Lembretes bloqueados: falta justificada"
            isFaltaInjustificada -> "Lembretes bloqueados: falta injustificada"
            isDiminuirBanco -> "Lembretes bloqueados: compensação de banco de horas"
            isDescanso -> "Lembretes bloqueados: descanso"
            isFolga -> "Lembretes bloqueados: folga"
            temFeriado && cargaHorariaEfetivaMinutos <= 0 ->
                "Lembretes bloqueados: feriado sem jornada"

            zeraJornada -> "Lembretes bloqueados: ausência sem jornada obrigatória"
            !isDiaUtil -> "Lembretes bloqueados: dia sem jornada útil"
            cargaHorariaEfetivaMinutos <= 0 ->
                "Lembretes bloqueados: carga horária efetiva zerada"

            else -> null
        }

    /** Dia com jornada prevista > 0, que não seja feriado nem férias. */
    val isDiaUtil: Boolean
        get() = !temFeriado && !isFerias && (horarioDiaSemana?.cargaHorariaMinutos ?: 0) > 0

    /** Dia com jornada completa (pelo menos 2 turnos (4 pontos) e sem inconsistências). */
    val isCompleto: Boolean
        get() = pontos.size >= 4 && !temProblemas

    /** Dia útil sem registro ou com jornada incompleta (< 6h). Não pode ser dia futuro. */
    val isIncompleto: Boolean
        get() = isDiaUtil && !isFuturo && (pontos.isEmpty() || horasTrabalhadasMinutos < 360)

    val isAutoFilled: Boolean
        get() = pontos.any { it.dataAutoFilled }

    val temToleranciaIntervaloAplicada: Boolean
        get() = intervalos.any { it.toleranciaAplicada }

    /**
     * Minutos do abono de declarações que excederam o necessário para completar a jornada.
     *
     * Exemplo: trabalhado=7h25, declaração=1h25, jornada=8h12 → faltante=0h47,
     * abono=1h25, excesso=0h38 (+38min Além da jornada).
     *
     * Retorna 0 quando não há declarações ou o abono não alcança a jornada.
     */
    val minutosAbonadoAlemJornada: Int
        get() {
            if (declaracoes.isEmpty()) return 0
            val faltante = (cargaHorariaEfetivaMinutos - horasTrabalhadasMinutos).coerceAtLeast(0)
            return (tempoAbonadoMinutos - faltante).coerceAtLeast(0)
        }

    val minutosToleranciaIntervalo: Int
        get() = intervalos.sumOf { intervalo ->
            if (intervalo.toleranciaAplicada) {
                ((intervalo.pausaAntesMinutosReal ?: 0) -
                        (intervalo.pausaAntesMinutosConsiderada ?: 0))
                    .coerceAtLeast(0)
            } else {
                0
            }
        }
}

private fun formatarMinutos(totalMinutos: Int): String {
    val horas = totalMinutos / 60
    val minutos = kotlin.math.abs(totalMinutos % 60)
    return "%02dh %02dmin".format(horas, minutos)
}

private fun formatarSaldo(totalMinutos: Int): String {
    val sinal = if (totalMinutos >= 0) "+" else "-"
    val valorAbs = kotlin.math.abs(totalMinutos)
    val horas = valorAbs / 60
    val minutos = valorAbs % 60
    return "$sinal%02dh %02dmin".format(horas, minutos)
}

class ObterResumoDiaCompletoUseCase @Inject constructor(
    private val pontoRepository: PontoRepository,
    private val ausenciaRepository: AusenciaRepository,
    private val feriadoRepository: FeriadoRepository,
    private val calcularMetadataFeriasUseCase: CalcularMetadataFeriasUseCase,
    private val obterContextoJornadaDiaUseCase: ObterContextoJornadaDiaUseCase
) {
    // Função pura e sem dependências: instanciada aqui para não alterar o construtor injetado.
    private val classificarHorasDiaUseCase = ClassificarHorasDiaUseCase()

    suspend operator fun invoke(
        empregoId: Long,
        data: LocalDate
    ): ResumoDiaCompleto {
        val pontos = pontoRepository.buscarPorEmpregoEData(empregoId, data)
        val ausencias = ausenciaRepository
            .buscarPorData(empregoId, data)
            .filter { it.ativo }

        val feriados = feriadoRepository.buscarPorDataEEmprego(data, empregoId)

        val contexto = obterContextoOuFalhar(
            empregoId = empregoId,
            data = data
        )

        val metadataFerias = ausencias
            .firstOrNull { it.tipo == TipoAusencia.Ferias }
            ?.let { calcularMetadataFeriasUseCase(it, data) }

        return invokeComDados(
            data = data,
            pontos = pontos,
            ausencias = ausencias,
            feriados = feriados,
            contextoJornadaDia = contexto,
            metadataFerias = metadataFerias
        )
    }

    /**
     * Versão otimizada para uso em lote: usa dados já carregados em memória
     * e um ContextoJornadaDia pré-construído, evitando consultas ao banco por dia.
     *
     * Equivale a invoke(empregoId, data), mas sem nenhuma leitura de repositório.
     */
    suspend fun invokeComPrecarregados(
        data: LocalDate,
        pontos: List<Ponto>,
        ausencias: List<Ausencia>,
        feriados: List<Feriado>,
        contextoJornadaDia: ContextoJornadaDia
    ): ResumoDiaCompleto {
        val ausenciasAtivas = ausencias.filter { it.ativo }
        val metadataFerias = ausenciasAtivas.firstOrNull { it.tipo == TipoAusencia.Ferias }
            ?.let { calcularMetadataFeriasUseCase(it, data) }
        return invokeComDados(
            data = data,
            pontos = pontos,
            ausencias = ausenciasAtivas,
            feriados = feriados,
            contextoJornadaDia = contextoJornadaDia,
            metadataFerias = metadataFerias
        )
    }

    fun invokeComDados(
        data: LocalDate,
        pontos: List<Ponto>,
        ausencias: List<Ausencia>,
        feriado: Feriado? = null,
        feriados: List<Feriado> = listOfNotNull(feriado),

        /**
         * Compatibilidade temporária com chamadas antigas.
         *
         * IMPORTANTE:
         * Telas e cálculos principais não devem chamar este caminho manual.
         * A fonte confiável é operator invoke(empregoId, data), pois ela busca
         * ContextoJornadaDia e mantém paridade com Home/Dia.
         */
        horarioDia: HorarioDiaSemana? = null,
        cargaHorariaBasePadrao: Int = 480,
        acrescimoPontes: Int = 0,
        toleranciaIntervaloGlobal: Int = 0,

        /**
         * Caminho novo e preferencial.
         *
         * Quando existir contextoJornadaDia, ele tem prioridade absoluta.
         */
        contextoJornadaDia: ContextoJornadaDia? = null,

        metadataFerias: MetadataFerias? = null
    ): ResumoDiaCompleto {
        val pontosOrdenados = pontos.sortedBy { it.dataHora }
        val ausenciasAtivas = ausencias.filter { it.ativo }
        val feriadosDoDia = feriados.ifEmpty { listOfNotNull(feriado) }

        val resultadoDia = determinarTipoDia(
            ausencias = ausenciasAtivas,
            feriados = feriadosDoDia
        )

        val jornadaDoDiaMinutos = contextoJornadaDia?.jornadaDoDiaMinutos
            ?: run {
                val cargaBase = horarioDia?.cargaHorariaMinutos ?: cargaHorariaBasePadrao

                if (cargaBase > 0) {
                    cargaBase + acrescimoPontes
                } else {
                    0
                }
            }

        val intervaloMinimoMinutos = contextoJornadaDia?.intervaloMinimoMinutos
            ?: horarioDia?.intervaloMinimoMinutos
            ?: 60

        val toleranciaVoltaIntervaloMinutos =
            contextoJornadaDia?.toleranciaVoltaIntervaloMinutos
                ?: toleranciaIntervaloGlobal

        val intervalosCalculados = pontosOrdenados.toIntervalosPonto(
            intervaloMinimoMinutos = intervaloMinimoMinutos,
            toleranciaVoltaIntervaloMinutos = toleranciaVoltaIntervaloMinutos,
            saidaIntervaloIdeal = contextoJornadaDia?.saidaIntervaloIdeal
                ?: horarioDia?.saidaIntervaloIdeal,
            toleranciaAplicadaPrimeiroIntervalo =
                contextoJornadaDia?.toleranciaAplicadaPrimeiroIntervalo ?: true
        )

        val minutosTrabalhadosBruto = intervalosCalculados.sumOf { it.duracaoTurnoMinutos }

        /*
         * O excedente acima da jornada máxima diária é pago em folha pelo RH e
         * não deve compor o banco de horas — mas somente quando o usuário
         * habilitou essa regra em excedenteJornadaNaoContabilizaBanco. Quando
         * desativado, o comportamento histórico é preservado (soma tudo, retido = 0).
         * Ponto único do teto (CHM-20261130-3F748AF8, C-07): ClassificarHorasDiaUseCase
         * decide o trabalhado para saldo e o retido; o modo POR_CATEGORIA é hipótese
         * NÃO confirmada (padrão GLOBAL, idêntico ao comportamento anterior).
         * O valor bruto continua em ResumoDiaCompleto.horasTrabalhadasMinutos.
         */
        val jornadaMaximaDiariaMinutos = contextoJornadaDia?.jornadaMaximaDiariaMinutos ?: 0
        val tetoAtivo = contextoJornadaDia?.excedenteJornadaNaoContabilizaBanco == true &&
            jornadaMaximaDiariaMinutos > 0
        var minutosTrabalhados = minutosTrabalhadosBruto
        var retidoMinutos = 0
        // A carga que vale para o saldo é a CONSIDERADA (feriado/folga = 0, ausência de jornada
        // normal = jornada do dia), não a jornada cheia do dia: o retido e o classificador precisam
        // da mesma carga que o saldo usa, senão o retido fica incoerente com o saldo exibido.
        // A jornada considerada não depende do trabalhado, então o cálculo prévio com o bruto é seguro.
        val calculoPrevio = calcularResultadoAusenciaDia(
            jornadaDoDiaMinutos = jornadaDoDiaMinutos,
            minutosTrabalhados = minutosTrabalhadosBruto,
            ausencias = ausenciasAtivas,
            temFeriado = feriadosDoDia.isNotEmpty()
        )
        val cargaConsideradaMinutos = calculoPrevio.jornadaConsideradaMinutos
        if (tetoAtivo && contextoJornadaDia != null) {
            // Aritmética legada EXATA do teto (min(bruto, teto)), por compatibilidade (RF14):
            // em GLOBAL o classificador nunca é chamado, para o resultado ser idêntico ao
            // anterior mesmo com teto < carga. Também é o fallback se o classificador falhar.
            val legado = minOf(minutosTrabalhadosBruto, jornadaMaximaDiariaMinutos)
            // O retido nunca inclui jornada obrigatória: com teto < carga, o saldo segue o legado (RF14),
            // mas só o que passa da carga pode ficar "aguardando conciliação".
            val retidoLegado = minOf(
                minutosTrabalhadosBruto - legado,
                maxOf(0, minutosTrabalhadosBruto - cargaConsideradaMinutos)
            )
            if (contextoJornadaDia.modoLimiteExcedente == ModoLimiteExcedente.POR_CATEGORIA) {
                // Hipótese NÃO confirmada (CHM-20261130-3F748AF8). Dado corrompido (ex.: backup
                // importado) faz o require de ParametrosClassificacao lançar; a Home não pode quebrar.
                try {
                    val classificadas = classificarHorasDiaUseCase(
                        trechos = intervalosCalculados.map {
                            TrechoTrabalhado(it.entradaParaCalculo, it.saidaParaCalculo)
                        },
                        p = ParametrosClassificacao(
                            cargaMin = cargaConsideradaMinutos,
                            limiteDiarioMin = jornadaMaximaDiariaMinutos,
                            modo = contextoJornadaDia.modoLimiteExcedente,
                            noturnoInicioMin = contextoJornadaDia.noturnoInicioMin,
                            noturnoFimMin = contextoJornadaDia.noturnoFimMin,
                            horaNoturnaSegundos = contextoJornadaDia.horaNoturnaSegundos
                        )
                    )
                    minutosTrabalhados = classificadas.trabalhadoParaSaldoMin
                    retidoMinutos = classificadas.retidoMin
                } catch (e: IllegalArgumentException) {
                    Timber.w(
                        e,
                        "evento=classificacao_invalida_usa_legado data=%s carga=%d teto=%d " +
                            "noturnoInicio=%d noturnoFim=%d horaNoturnaSeg=%d",
                        data, cargaConsideradaMinutos, jornadaMaximaDiariaMinutos,
                        contextoJornadaDia.noturnoInicioMin, contextoJornadaDia.noturnoFimMin,
                        contextoJornadaDia.horaNoturnaSegundos
                    )
                    minutosTrabalhados = legado
                    retidoMinutos = retidoLegado
                }
            } else {
                minutosTrabalhados = legado
                retidoMinutos = retidoLegado
            }
            // Ausência que neutraliza o banco (ou débito integral) fixa o saldo sem olhar o trabalhado:
            // nada foi retido do banco, então não há o que "aguardar conciliação".
            if (calculoPrevio.saldoIndependeDoTrabalhado) retidoMinutos = 0
            if (retidoMinutos > 0) {
                Timber.d(
                    "evento=excedente_retido data=%s esperado_sem_teto=%d bruto=%d teto=%d " +
                        "saldoSemAbono=%d retido=%d modo=%s",
                    data,
                    minutosTrabalhadosBruto - cargaConsideradaMinutos,
                    minutosTrabalhadosBruto,
                    jornadaMaximaDiariaMinutos,
                    minutosTrabalhados - cargaConsideradaMinutos,
                    retidoMinutos,
                    contextoJornadaDia.modoLimiteExcedente
                )
            }
        }

        val calculoAusenciaDia = calcularResultadoAusenciaDia(
            jornadaDoDiaMinutos = jornadaDoDiaMinutos,
            minutosTrabalhados = minutosTrabalhados,
            ausencias = ausenciasAtivas,
            temFeriado = feriadosDoDia.isNotEmpty()
        )

        val resumoDia = ResumoDia(
            data = data,
            entrada = pontosOrdenados.getOrNull(0)?.horaEfetiva,
            saidaAlmoco = pontosOrdenados.getOrNull(1)?.horaEfetiva,
            voltaAlmoco = pontosOrdenados.getOrNull(2)?.horaEfetiva,
            saida = pontosOrdenados.getOrNull(3)?.horaEfetiva,
            jornadaPrevistaMinutos = calculoAusenciaDia.jornadaConsideradaMinutos,
            intervaloPrevistoMinutos = intervaloMinimoMinutos,
            toleranciaIntervaloMinutos = toleranciaVoltaIntervaloMinutos,
            tipoAusencia = resultadoDia.tipoAusencia
        )

        return ResumoDiaCompleto(
            data = data,
            resumoDia = resumoDia,
            pontos = pontosOrdenados,
            ausencias = ausenciasAtivas,
            feriado = feriadosDoDia.firstOrNull(),
            feriadosDoDia = feriadosDoDia,
            horarioDiaSemana = contextoJornadaDia?.horarioDiaSemana ?: horarioDia,
            tipoAusencia = resultadoDia.tipoAusencia,
            descricaoDiaEspecial = resultadoDia.descricao,
            contextoJornadaDia = contextoJornadaDia,
            metadataFerias = metadataFerias,
            jornadaConsideradaMinutosCalculada = calculoAusenciaDia.jornadaConsideradaMinutos,
            tempoAbonadoMinutosCalculado = calculoAusenciaDia.tempoAbonadoMinutos,
            saldoDiaMinutosCalculado = calculoAusenciaDia.saldoDiaMinutos,
            horasTrabalhadasParaSaldoMinutosCalculado = minutosTrabalhados,
            retidoMinutosCalculado = retidoMinutos,
            limiteParaSaldoMinutos = jornadaMaximaDiariaMinutos.takeIf { tetoAtivo }
        )
    }

    fun observar(
        empregoId: Long,
        data: LocalDate
    ): Flow<ResumoDiaCompleto> {
        val pontosFlow = pontoRepository.observarPorEmpregoEData(empregoId, data)
        val ausenciasFlow = ausenciaRepository.observarPorData(empregoId, data)
        val feriadosFlow = feriadoRepository.observarPorDataEEmprego(data, empregoId)

        return combine(
            pontosFlow,
            ausenciasFlow,
            feriadosFlow
        ) { pontos, ausencias, feriados ->
            val ausenciasAtivas = ausencias.filter { it.ativo }

            val contexto = obterContextoOuFalhar(
                empregoId = empregoId,
                data = data
            )

            val metadataFerias = ausenciasAtivas
                .firstOrNull { it.tipo == TipoAusencia.Ferias }
                ?.let { calcularMetadataFeriasUseCase(it, data) }

            invokeComDados(
                data = data,
                pontos = pontos,
                ausencias = ausenciasAtivas,
                feriados = feriados,
                contextoJornadaDia = contexto,
                metadataFerias = metadataFerias
            )
        }
    }


    private fun Throwable.isCancelamentoCoroutine(): Boolean {
        if (this is CancellationException) return true
        return generateSequence(this) { it.cause }
            .any { throwable ->
                throwable is CancellationException ||
                        throwable::class.qualifiedName?.contains("JobCancellationException") == true ||
                        throwable.message?.contains(
                            "StandaloneCoroutine was cancelled",
                            ignoreCase = true
                        ) == true ||
                        throwable.message?.contains(
                            "Job was cancelled",
                            ignoreCase = true
                        ) == true ||
                        throwable.message?.contains("was cancelled", ignoreCase = true) == true
            }
    }

    private fun String.isMensagemCancelamentoCoroutine(): Boolean {
        return contains("StandaloneCoroutine was cancelled", ignoreCase = true) ||
                contains("Job was cancelled", ignoreCase = true) ||
                contains("was cancelled", ignoreCase = true)
    }

    private suspend fun obterContextoOuFalhar(
        empregoId: Long,
        data: LocalDate
    ): ContextoJornadaDia {
        return when (val resultado = obterContextoJornadaDiaUseCase(empregoId, data)) {
            is ObterContextoJornadaDiaUseCase.Resultado.Sucesso -> {
                resultado.contexto
            }

            is ObterContextoJornadaDiaUseCase.Resultado.EmpregoNaoEncontrado -> {
                throw IllegalStateException(
                    textoTecnico("Emprego não encontrado para id=${resultado.empregoId}.")
                )
            }

            is ObterContextoJornadaDiaUseCase.Resultado.ConfiguracaoNaoEncontrada -> {
                throw IllegalStateException(
                    textoTecnico("Configuração não encontrada para empregoId=${resultado.empregoId}.")
                )
            }

            is ObterContextoJornadaDiaUseCase.Resultado.VersaoNaoEncontrada -> {
                throw IllegalStateException(
                    textoTecnico("Versão de jornada não encontrada para empregoId=${resultado.empregoId} em ${resultado.data}.")
                )
            }

            is ObterContextoJornadaDiaUseCase.Resultado.Erro -> {
                if (resultado.mensagem.isMensagemCancelamentoCoroutine()) {
                    throw CancellationException(resultado.mensagem)
                }
                throw IllegalStateException(resultado.mensagem)
            }
        }
    }

    private data class ResultadoCalculoAusenciaDia(
        val jornadaConsideradaMinutos: Int,
        val tempoAbonadoMinutos: Int,
        val saldoDiaMinutos: Int,
        /** True quando o saldo é fixo (neutraliza banco / débito integral) e ignora o trabalhado. */
        val saldoIndependeDoTrabalhado: Boolean = false
    )

    private fun calcularResultadoAusenciaDia(
        jornadaDoDiaMinutos: Int,
        minutosTrabalhados: Int,
        ausencias: List<Ausencia>,
        temFeriado: Boolean
    ): ResultadoCalculoAusenciaDia {
        val ausenciaPrincipal = ausencias
            .filter { it.entraComoTipoPrincipalDoDia }
            .maxByOrNull { it.tipo.prioridade }

        /**
         * Se não houver ausência principal, mas houver feriado/dia ponte/facultativo,
         * a jornada considerada é zero. Se houver ponto, vira saldo positivo.
         */
        if (ausenciaPrincipal == null) {
            val jornadaConsiderada = if (temFeriado) {
                0
            } else {
                jornadaDoDiaMinutos
            }

            val tempoAbonado = ausencias
                .filter {
                    it.tipo == TipoAusencia.Declaracao || it.tipo == TipoAusencia.Abono
                }
                .sumOf { ausencia ->
                    ausencia.calcularTempoAbonadoMinutos(
                        jornadaDoDiaMinutos = jornadaConsiderada,
                        minutosTrabalhados = minutosTrabalhados
                    )
                }

            return ResultadoCalculoAusenciaDia(
                jornadaConsideradaMinutos = jornadaConsiderada,
                tempoAbonadoMinutos = tempoAbonado,
                saldoDiaMinutos = minutosTrabalhados + tempoAbonado - jornadaConsiderada
            )
        }

        val jornadaConsiderada = ausenciaPrincipal.calcularJornadaConsideradaMinutos(
            jornadaDoDiaMinutos = jornadaDoDiaMinutos
        )

        /*
         * Regra de negócio (CHM-20260808-1E59B78A):
         * Ausências com comportamento JORNADA_NORMAL_NEUTRALIZA_BANCO (ex: Treinamento)
         * permitem bater ponto normalmente, mas o tempo trabalhado no dia não deve
         * impactar o banco de horas — nem como saldo positivo, nem negativo.
         * Diferente do fluxo de débito integral (saldo fixo negativo, abaixo) e do
         * fluxo genérico (saldo = trabalhado + abonado - jornada), aqui o saldo é
         * sempre 0, independentemente de minutosTrabalhados.
         */
        if (ausenciaPrincipal.regraNegocio.neutralizaBanco) {
            Timber.d(
                "evento=resumo_dia_ausencia_neutraliza_banco tipo=%s minutosTrabalhados=%d jornadaConsideradaMinutos=%d",
                ausenciaPrincipal.tipo::class.simpleName,
                minutosTrabalhados,
                jornadaConsiderada
            )
            return ResultadoCalculoAusenciaDia(
                jornadaConsideradaMinutos = jornadaConsiderada,
                tempoAbonadoMinutos = 0,
                saldoDiaMinutos = 0,
                saldoIndependeDoTrabalhado = true
            )
        }

        val debitoIntegral = ausenciaPrincipal.calcularDebitoIntegralMinutos(
            jornadaDoDiaMinutos = jornadaDoDiaMinutos
        )

        if (debitoIntegral < 0) {
            return ResultadoCalculoAusenciaDia(
                jornadaConsideradaMinutos = jornadaConsiderada,
                tempoAbonadoMinutos = 0,
                saldoDiaMinutos = debitoIntegral,
                saldoIndependeDoTrabalhado = true
            )
        }

        /**
         * Tempo abonado:
         * - Atestado e similares: limitados pelo faltante da jornada.
         * - Declaração/Abono: abono pleno, sem limite; pode gerar saldo positivo.
         */
        val tempoFaltanteParaJornada = (jornadaConsiderada - minutosTrabalhados).coerceAtLeast(0)

        val abonoNaoDeclaracao = ausencias
            .filter {
                it.tipo != TipoAusencia.Declaracao && it.tipo != TipoAusencia.Abono
            }
            .sumOf { it.calcularTempoAbonadoMinutos(jornadaConsiderada, minutosTrabalhados) }
            .coerceAtMost(tempoFaltanteParaJornada)

        val abonoDeclaracoes = ausencias
            .filter {
                it.tipo == TipoAusencia.Declaracao || it.tipo == TipoAusencia.Abono
            }
            .sumOf { it.calcularTempoAbonadoMinutos(jornadaConsiderada, minutosTrabalhados) }

        val tempoAbonado = abonoNaoDeclaracao + abonoDeclaracoes

        return ResultadoCalculoAusenciaDia(
            jornadaConsideradaMinutos = jornadaConsiderada,
            tempoAbonadoMinutos = tempoAbonado,
            saldoDiaMinutos = minutosTrabalhados + tempoAbonado - jornadaConsiderada
        )
    }

    private fun determinarTipoDia(
        ausencias: List<Ausencia>,
        feriados: List<Feriado>
    ): ResultadoTipoDia {
        val ausenciaPrioritaria = ausencias
            .filter { it.entraComoTipoPrincipalDoDia }
            .maxByOrNull { it.tipo.prioridade }

        if (ausenciaPrioritaria != null) {
            return ResultadoTipoDia(
                tipoAusencia = ausenciaPrioritaria.tipo,
                descricao = montarDescricaoAusencia(ausenciaPrioritaria)
            )
        }

        val feriado = feriados.firstOrNull()

        if (feriado != null) {
            return ResultadoTipoDia(
                tipoAusencia = feriado.tipo.toTipoAusencia(),
                descricao = feriado.nome
            )
        }

        return ResultadoTipoDia(
            tipoAusencia = null,
            descricao = null
        )
    }

    private fun montarDescricaoAusencia(
        ausencia: Ausencia
    ): String {
        return buildString {
            append(ausencia.tipoDescricaoCompleta)

            ausencia.observacao
                ?.takeIf { it.isNotBlank() }
                ?.let { observacao ->
                    append(" - ")
                    append(observacao)
                }
        }
    }

    private data class ResultadoTipoDia(
        val tipoAusencia: TipoAusencia?,
        val descricao: String?
    )
}
