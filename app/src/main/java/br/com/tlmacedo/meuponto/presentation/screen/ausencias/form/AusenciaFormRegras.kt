package br.com.tlmacedo.meuponto.presentation.screen.ausencias.form

import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ferias.IntervaloFerias
import br.com.tlmacedo.meuponto.domain.usecase.ferias.CicloComSaldo
import br.com.tlmacedo.meuponto.domain.usecase.ferias.RegrasFerias
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.list.AusenciaFormUiState
import java.time.format.DateTimeFormatter

// Regras puras do formulário de ausência, fora do ViewModel (ele está sob a catraca de tamanho).

/** Fracionamento (art. 134) do período do formulário junto das OUTRAS férias do ciclo, com direito e venda do ciclo. */
internal fun validarFracionamentoNoCiclo(state: AusenciaFormUiState, ciclo: CicloComSaldo): String? {
    val outras = ciclo.ferias.filter { it.id != state.id }
    return validarIntervalos(state, outras, ciclo.saldo.diasDeDireito, ciclo.ciclo.diasVendidos)
}

internal fun validarIntervalos(state: AusenciaFormUiState, outras: List<Ausencia>, direito: Int, vendidos: Int): String? {
    val intervalos = outras.map { IntervaloFerias(it.dataInicio, it.dataFim) } +
        IntervaloFerias(state.dataInicio, state.dataFimCalculada)
    val validacao = RegrasFerias.validarFracionamento(intervalos, direito, vendidos)
    return if (validacao.bloqueia) validacao.mensagem ?: "Período de férias inválido" else null
}

/** Mesmo critério do AtualizarAusenciaUseCase: trocar só observação/foto não revalida as regras. */
internal fun mudouAlgoRelevanteParaFerias(antes: Ausencia?, depois: Ausencia): Boolean =
    antes == null || antes.dataInicio != depois.dataInicio || antes.dataFim != depois.dataFim ||
        antes.tipo != depois.tipo ||
        antes.dataInicioPeriodoAquisitivo != depois.dataInicioPeriodoAquisitivo ||
        antes.dataFimPeriodoAquisitivo != depois.dataFimPeriodoAquisitivo

private val formatoDataCiclo: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

/** Rótulo do seletor de ciclos: "Ciclo N · {início} a {fim} · restam X dias" (datas do período aquisitivo). */
internal fun rotuloCicloFerias(ciclo: CicloComSaldo): String {
    val restante = ciclo.saldo.restante
    return "Ciclo ${ciclo.ciclo.numero} · ${ciclo.ciclo.inicioAquisitivo.format(formatoDataCiclo)} a " +
        "${ciclo.ciclo.fimAquisitivo.format(formatoDataCiclo)} · restam $restante ${if (restante == 1) "dia" else "dias"}"
}
