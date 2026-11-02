package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.model.InconsistenciaDetectada
import java.time.LocalDate

/**
 * Keys da LazyColumn do dia, na mesma ordem e com as mesmas condições em que os itens
 * são emitidos em [HomeListaDoDia]. Usada para achar o índice do item a destacar após a busca.
 */
internal fun itemKeysDaListaDoDia(
    uiState: HomeUiState,
    resumoBotaoFixos: Boolean,
    inconsistencias: List<Pair<LocalDate, InconsistenciaDetectada>>
): List<String> = buildList {
    if (!resumoBotaoFixos) add("home_resumo_botao_rolavel")
    if (uiState.feriasCountdown != null) add("ferias_countdown")
    if (uiState.feriadosDoDia.isNotEmpty()) add("feriados")
    uiState.ausenciasDoDia.forEach { add("ausencia-${it.id}") }
    if (uiState.erro != null) add("erro_inline")
    if (uiState.diasSemRegistro.isNotEmpty() && !uiState.isFuturo) add("aviso_dias_sem_registro")
    if (inconsistencias.isNotEmpty() && !uiState.isFuturo) {
        inconsistencias.forEach { add("${it.first}_${it.second.inconsistencia.name}") }
    }
    if (uiState.ajustesSaldoDoDia.isNotEmpty()) add("eventos_saldo_dia")
    if (
        uiState.pontosHoje.isEmpty() &&
        uiState.ajustesSaldoDoDia.isEmpty() &&
        uiState.ausenciasDoDia.isEmpty() &&
        uiState.feriadosDoDia.isEmpty() &&
        !uiState.isLoading
    ) add("empty")
    uiState.intervalos.forEach { add("intervalo-${it.entrada.id}") }
    uiState.previsaoPontos?.proximosShifts?.forEach { add("previsao-${it.horaEntrada}") }
}
