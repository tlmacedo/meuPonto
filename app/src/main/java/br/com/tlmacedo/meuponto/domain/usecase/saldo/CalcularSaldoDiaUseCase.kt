// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/saldo/CalcularSaldoDiaUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.saldo

import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.util.helper.minutosParaHoraMinuto
import br.com.tlmacedo.meuponto.util.helper.minutosParaSaldoFormatado
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import javax.inject.Inject

/**
 * Caso de uso responsável pelo cálculo de saldo de um dia específico.
 *
 * Esta classe é o motor de cálculo diário. Ela:
 * 1. Identifica os registros de ponto do dia;
 * 2. Determina a carga horária aplicável (considerando versionamento e dia da semana);
 * 3. Calcula o tempo trabalhado real e considerado (pós-tolerância);
 * 4. Calcula os intervalos reais e considerados;
 * 5. Determina o saldo positivo ou negativo final do dia.
 *
 * @author Thiago
 * @since 1.0.0
 * @updated 11.0.0 - Integração total com VersaoJornada e HorarioDiaSemana
 */
class CalcularSaldoDiaUseCase @Inject constructor(
    private val pontoRepository: PontoRepository,
    private val versaoJornadaRepository: VersaoJornadaRepository,
    private val horarioDiaSemanaRepository: HorarioDiaSemanaRepository
) {
    data class SaldoDia(
        val data: LocalDate,
        val trabalhadoMinutos: Long,
        val esperadoMinutos: Long,
        val saldoMinutos: Long,
        val intervaloRealMinutos: Long,
        val intervaloConsideradoMinutos: Long,
        val isDiaUtil: Boolean,
        val temAjusteTolerancia: Boolean
    ) {
        /** Saldo: "+00h 00min" ou "-00h 00min" */
        val saldoFormatado: String
            get() = saldoMinutos.minutosParaSaldoFormatado()

        /** Trabalhado: "00h 00min" */
        val trabalhadoFormatado: String
            get() = trabalhadoMinutos.minutosParaHoraMinuto()

        /** Intervalo real: "00h 00min" */
        val intervaloRealFormatado: String
            get() = intervaloRealMinutos.minutosParaHoraMinuto()

        /** Intervalo considerado: "00h 00min" */
        val intervaloConsideradoFormatado: String
            get() = intervaloConsideradoMinutos.minutosParaHoraMinuto()

        // Retrocompatibilidade
        val intervaloMinutos: Long get() = intervaloRealMinutos
    }

    suspend operator fun invoke(
        empregoId: Long,
        data: LocalDate
    ): SaldoDia {
        val pontos = pontoRepository.buscarPorEmpregoEData(empregoId, data)
        val versao = versaoJornadaRepository.buscarPorEmpregoEData(empregoId, data)
        val diaSemana = DiaSemana.fromJavaDayOfWeek(data.dayOfWeek)
        val horarioDia = versao?.let {
            horarioDiaSemanaRepository.buscarPorVersaoEDia(it.id, diaSemana)
        } ?: horarioDiaSemanaRepository.buscarPorEmpregoEDia(empregoId, diaSemana)

        val cargaBase = horarioDia?.cargaHorariaMinutos
            ?: versao?.cargaHorariaDiariaMinutos
            ?: 480
        val acrescimo = versao?.acrescimoMinutosDiasPontes ?: 0
        val cargaEfetiva = if (cargaBase > 0) (cargaBase + acrescimo).toLong() else 0L

        /*
         * Só capa o saldo pela jornada máxima diária quando o usuário
         * habilitou excedenteJornadaNaoContabilizaBanco; caso contrário,
         * preserva o comportamento histórico (sem cap).
         */
        val jornadaMaximaDiariaMinutos = if (versao?.excedenteJornadaNaoContabilizaBanco == true) {
            (versao.jornadaMaximaDiariaMinutos).toLong()
        } else {
            Long.MAX_VALUE
        }

        return calcular(pontos, data, cargaEfetiva, jornadaMaximaDiariaMinutos)
    }

    @Deprecated("Use invoke(empregoId, data) que busca a carga correta automaticamente")
    suspend fun invokeLegacy(
        empregoId: Long,
        data: LocalDate,
        cargaHorariaDiariaMinutos: Long = 480L
    ): SaldoDia {
        val pontos = pontoRepository.buscarPorEmpregoEData(empregoId, data)
        return calcular(pontos, data, cargaHorariaDiariaMinutos)
    }

    fun calcularComPontos(
        pontos: List<Ponto>,
        cargaHorariaDiariaMinutos: Long = 480L
    ): SaldoDia {
        val data = pontos.firstOrNull()?.dataHora?.toLocalDate() ?: LocalDate.now()
        return calcular(pontos, data, cargaHorariaDiariaMinutos)
    }

    private fun calcular(
        pontos: List<Ponto>,
        data: LocalDate,
        cargaHorariaDiariaMinutos: Long,
        jornadaMaximaDiariaMinutos: Long = Long.MAX_VALUE
    ): SaldoDia {
        val trabalhado = calcularTempoTrabalhado(pontos)
        val intervaloReal = calcularIntervaloReal(pontos)
        val intervaloConsiderado = calcularIntervaloConsiderado(pontos)
        val isDiaUtil = isDiaUtil(data)
        val isHojeSemPontoRegistrado = data == LocalDate.now() && pontos.isEmpty()
        // Não aplica a regra de produto "dia sem registro = 0" a dias passados (saldo semanal
        // esperado × trabalhado); ver `ResumoDiaCompleto.saldoDiaMinutos`. Divergência conhecida (issue #104).
        val esperado = when {
            /*
             * Antes da primeira batida do dia atual, não existe jornada iniciada
             * para fins de saldo/alerta. Isso evita notificação e UI negativa
             * enquanto o usuário ainda não registrou entrada.
             */
            isHojeSemPontoRegistrado -> 0L
            isDiaUtil -> cargaHorariaDiariaMinutos
            else -> 0L
        }
        val temAjuste = pontos.any { it.temAjusteTolerancia }

        /*
         * Documentação técnica: o saldo do dia usa a jornada máxima como teto
         * de tempo bancável. O tempo real trabalhado continua em
         * trabalhadoMinutos para exibição/auditoria, mas somente
         * trabalhadoParaSaldo entra na diferença contra o esperado.
         *
         * Essa distinção evita que jornada excedente, a ser tratada pelo RH em
         * folha/contracheque, aumente indevidamente o banco de horas.
         */
        val trabalhadoParaSaldo = trabalhado.coerceAtMost(jornadaMaximaDiariaMinutos)

        return SaldoDia(
            data = data,
            trabalhadoMinutos = trabalhado,
            esperadoMinutos = esperado,
            saldoMinutos = trabalhadoParaSaldo - esperado,
            intervaloRealMinutos = intervaloReal,
            intervaloConsideradoMinutos = intervaloConsiderado,
            isDiaUtil = isDiaUtil,
            temAjusteTolerancia = temAjuste
        )
    }

    private fun isDiaUtil(data: LocalDate): Boolean {
        return data.dayOfWeek !in listOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
    }

    private fun calcularTempoTrabalhado(pontos: List<Ponto>): Long {
        if (pontos.size < 2) return 0L

        val ordenados = pontos.sortedBy { it.dataHora }
        var totalMinutos = 0L
        var i = 0

        while (i < ordenados.size - 1) {
            val entrada = ordenados[i]
            val saida = ordenados[i + 1]
            totalMinutos += Duration.between(entrada.horaEfetiva, saida.horaEfetiva).toMinutes()
            i += 2
        }

        return totalMinutos
    }

    private fun calcularIntervaloReal(pontos: List<Ponto>): Long {
        if (pontos.size < 4) return 0L

        val ordenados = pontos.sortedBy { it.dataHora }
        var totalIntervalo = 0L
        var i = 1

        while (i < ordenados.size - 1) {
            val saida = ordenados[i]
            val entrada = ordenados[i + 1]
            totalIntervalo += Duration.between(saida.hora, entrada.hora).toMinutes()
            i += 2
        }

        return totalIntervalo
    }

    private fun calcularIntervaloConsiderado(pontos: List<Ponto>): Long {
        if (pontos.size < 4) return 0L

        val ordenados = pontos.sortedBy { it.dataHora }
        var totalIntervalo = 0L
        var i = 1

        while (i < ordenados.size - 1) {
            val saida = ordenados[i]
            val entrada = ordenados[i + 1]
            totalIntervalo += Duration.between(saida.horaEfetiva, entrada.horaEfetiva).toMinutes()
            i += 2
        }

        return totalIntervalo
    }
}
