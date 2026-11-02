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
    janelaSemSaldoInicial = dados.saldoInicial == null,
    janelaRecebidaAntigo = antigo,
    janelaRecebidaRecente = recente,
    isLoading = false,
    erroCarga = null
)

/** Estado depois de uma falha de carga: guarda a mensagem (tela de erro e snackbar) e encerra o carregando. */
internal fun HistoryUiState.comErroDeCarga(mensagem: String): HistoryUiState = copy(
    errorMessage = mensagem,
    erroCarga = mensagem,
    isLoading = false
)

/**
 * A rolagem não pede mais meses sozinha: há uma carga em voo ou uma falha pendente (só o usuário,
 * com "Tentar de novo" ou "Carregar mais", retoma os pedidos).
 */
internal val HistoryUiState.pedidosAutomaticosPausados: Boolean
    get() = carregandoJanela || erroCarga != null

/**
 * Falha ao carregar a janela pedida: desfaz a ampliação, voltando à última janela cujos dados
 * chegaram (respeitando o limite da admissão), para não exibir meses sem dados como se estivessem
 * vazios. Com a janela de volta ao que foi recebido a rolagem não fica esperando a carga que falhou;
 * o [erroCarga] permanece e bloqueia novos pedidos automáticos até o usuário agir.
 */
internal fun HistoryUiState.comErroDaJanela(mensagem: String): HistoryUiState {
    val antigo = maxOf(janelaRecebidaAntigo, mesMaisAntigoPermitido)
    val recente = maxOf(janelaRecebidaRecente, antigo)
    return comErroDeCarga(mensagem).copy(
        mesMaisAntigoCarregado = antigo,
        mesMaisRecenteCarregado = recente,
        janelaRecebidaAntigo = antigo,
        janelaRecebidaRecente = recente
    )
}

/**
 * Aplica ao estado a admissão do [emprego] ativo: recalcula o limite da rolagem para trás e, se a
 * janela já estiver além dele (admissão recente ou troca de emprego), traz a ponta antiga de volta.
 */
internal fun HistoryUiState.comLimiteDoEmprego(emprego: Emprego, hoje: LocalDate): HistoryUiState {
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
internal fun HistoryUiState.diaDentroDoLimite(dia: LocalDate, hoje: LocalDate): LocalDate =
    if (YearMonth.from(dia) < mesMaisAntigoPermitido) diaRepresentativo(mesMaisAntigoPermitido, hoje) else dia

/**
 * Estado ao trocar o emprego ativo: descarta tudo o que pertencia ao emprego anterior (dias, saldos,
 * resumo, painel do dia, erro), volta a janela para a inicial e marca carregando. O limite de admissão
 * do novo emprego é aplicado em seguida por [comLimiteDoEmprego]. Preferências do usuário ficam.
 */
internal fun HistoryUiState.paraNovoEmprego(hoje: LocalDate): HistoryUiState {
    val inicial = estadoInicial(hoje)
    return copy(
        diasHistorico = emptyList(),
        saldosAcumuladosPorDia = emptyMap(),
        todasAusencias = emptyList(),
        todosFeriados = emptyList(),
        saldoInicialPeriodo = 0,
        janelaSemSaldoInicial = false,
        resumoSemSaldoInicial = false,
        resumoPeriodo = ResumoPeriodo(),
        periodoDoResumo = null,
        erroResumo = false,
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

/** Estado inicial do Histórico em torno de [hoje]: janela inicial, limite sem admissão e dia visível. */
internal fun estadoInicial(hoje: LocalDate): HistoryUiState {
    val atual = YearMonth.from(hoje)
    val antigo = atual.minusMonths(MESES_ANTERIORES_INICIAIS)
    return HistoryUiState(
        mesMaisAntigoCarregado = antigo,
        mesMaisRecenteCarregado = atual,
        janelaRecebidaAntigo = antigo,
        janelaRecebidaRecente = atual,
        mesMaisAntigoPermitido = mesMaisAntigoPermitido(null, hoje),
        diaVisivel = hoje
    )
}
