// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryEstadoJanela.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.model.Emprego
import java.time.LocalDate
import java.time.YearMonth

/** Estado depois que os dados da janela [antigo]..[recente] chegaram. */
internal fun HistoryUiState.comDadosDaJanela(
    dados: CargaHistorico,
    antigo: YearMonth,
    recente: YearMonth
): HistoryUiState = copy(
    diasHistorico = dados.resultado.diasHistorico,
    saldosAcumuladosPorDia = dados.resultado.saldosAcumulados,
    todasAusencias = dados.resultado.todasAusencias,
    todosFeriados = dados.resultado.todosFeriados,
    janelaRecebidaAntigo = antigo,
    janelaRecebidaRecente = recente,
    isLoading = false,
    erroCarga = null
)

/** Falha encerra a carga em voo: sem marcar a janela como recebida a rolagem ficaria esperando para sempre. */
internal fun HistoryUiState.comErroDaJanela(
    mensagem: String,
    antigo: YearMonth,
    recente: YearMonth
): HistoryUiState = copy(
    errorMessage = mensagem,
    erroCarga = mensagem,
    isLoading = false,
    janelaRecebidaAntigo = antigo,
    janelaRecebidaRecente = recente
)

/**
 * Aplica ao estado a admissão do [emprego] ativo: recalcula o limite da rolagem para trás e, se a
 * janela já estiver além dele (admissão recente ou troca de emprego), traz a ponta antiga de volta.
 */
internal fun HistoryUiState.comLimiteDoEmprego(emprego: Emprego, hoje: LocalDate = LocalDate.now()): HistoryUiState {
    val limite = mesMaisAntigoPermitido(emprego.dataInicioTrabalho, hoje)
    // Janela inteira antes do limite (admissão alterada para depois da janela já saltada para o passado):
    // reposiciona a janela no próprio limite, para nunca ficar invertida (antigo > recente).
    val recente = maxOf(mesMaisRecenteCarregado, limite)
    return copy(
        dataAdmissao = emprego.dataInicioTrabalho,
        mesMaisAntigoPermitido = limite,
        mesMaisAntigoCarregado = maxOf(mesMaisAntigoCarregado, limite),
        mesMaisRecenteCarregado = recente
    )
}

/** Ao ir para [dia], o mês é levado ao limite quando for anterior a ele. */
internal fun HistoryUiState.diaDentroDoLimite(dia: LocalDate): LocalDate =
    if (YearMonth.from(dia) < mesMaisAntigoPermitido) diaRepresentativo(mesMaisAntigoPermitido) else dia

/**
 * Estado ao trocar o emprego ativo: descarta tudo o que pertencia ao emprego anterior (dias, saldos,
 * resumo, painel do dia, erro), volta a janela para a inicial e marca carregando. O limite de admissão
 * do novo emprego é aplicado em seguida por [comLimiteDoEmprego]. Preferências do usuário ficam.
 */
internal fun HistoryUiState.paraNovoEmprego(hoje: LocalDate = LocalDate.now()): HistoryUiState {
    val inicial = HistoryUiState()
    return copy(
        diasHistorico = emptyList(),
        saldosAcumuladosPorDia = emptyMap(),
        todasAusencias = emptyList(),
        todosFeriados = emptyList(),
        saldoInicialPeriodo = 0,
        resumoPeriodo = ResumoPeriodo(),
        periodoDoResumo = null,
        diaAberto = null,
        diaVisivel = hoje,
        mesMaisAntigoCarregado = inicial.mesMaisAntigoCarregado,
        mesMaisRecenteCarregado = inicial.mesMaisRecenteCarregado,
        janelaRecebidaAntigo = inicial.janelaRecebidaAntigo,
        janelaRecebidaRecente = inicial.janelaRecebidaRecente,
        isLoading = true,
        errorMessage = null,
        erroCarga = null
    )
}
