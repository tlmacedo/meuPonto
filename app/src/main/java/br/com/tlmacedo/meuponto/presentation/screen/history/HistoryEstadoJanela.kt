// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryEstadoJanela.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.model.Emprego
import java.time.LocalDate
import java.time.YearMonth

/** Salto (ir para hoje/mês) à espera da janela: rola até [dia] quando ela chega; em falha volta a [diaVisivelAnterior]. */
internal data class SaltoPendente(val dia: LocalDate, val diaVisivelAnterior: LocalDate)

/** Os dados do mês de [dia] já chegaram (estão na janela recebida). */
internal fun HistoryUiState.janelaRecebidaCobre(dia: LocalDate): Boolean =
    YearMonth.from(dia) in janelaRecebida.maisAntigo..janelaRecebida.maisRecente

/** Estado depois que os dados da [janela] chegaram. */
internal fun HistoryUiState.comDadosDaJanela(
    dados: CargaHistorico,
    janela: JanelaMeses
): HistoryUiState = copy(
    diasHistorico = dados.resultado.diasHistorico,
    saldosAcumuladosPorDia = dados.resultado.saldosAcumulados,
    todasAusencias = dados.resultado.todasAusencias,
    todosFeriados = dados.resultado.todosFeriados,
    janelaSemSaldoInicial = dados.saldoInicial == null,
    janelaRecebida = janela,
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
    val antigo = maxOf(janelaRecebida.maisAntigo, mesMaisAntigoPermitido)
    val janela = JanelaMeses(antigo, maxOf(janelaRecebida.maisRecente, antigo))
    return comErroDeCarga(mensagem).copy(janelaPedida = janela, janelaRecebida = janela)
}

/**
 * Aplica ao estado a admissão do [emprego] ativo: recalcula o limite da rolagem para trás e, se a
 * janela já estiver além dele (admissão recente ou troca de emprego), traz a ponta antiga de volta.
 */
internal fun HistoryUiState.comLimiteDoEmprego(emprego: Emprego, hoje: LocalDate): HistoryUiState {
    val limite = mesMaisAntigoPermitido(emprego.dataInicioTrabalho, hoje)
    // Janela inteira antes do limite (admissão alterada para depois da janela já saltada para o passado):
    // reposiciona a janela no próprio limite, para nunca ficar invertida (antigo > recente).
    val janela = JanelaMeses(maxOf(janelaPedida.maisAntigo, limite), maxOf(janelaPedida.maisRecente, limite))
    return copy(
        dataAdmissao = emprego.dataInicioTrabalho,
        mesMaisAntigoPermitido = limite,
        janelaPedida = janela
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
        janelaPedida = inicial.janelaPedida,
        janelaRecebida = inicial.janelaRecebida,
        isLoading = true,
        errorMessage = null,
        erroCarga = null
    )
}

/** Estado inicial do Histórico em torno de [hoje]: janela inicial, limite sem admissão e dia visível. */
internal fun estadoInicial(hoje: LocalDate): HistoryUiState {
    val janela = janelaInicial(YearMonth.from(hoje))
    return HistoryUiState(
        janelaPedida = janela,
        janelaRecebida = janela,
        mesMaisAntigoPermitido = mesMaisAntigoPermitido(null, hoje),
        diaVisivel = hoje
    )
}

/** Estado depois que o resumo do [periodo] (mês de RH ou ciclo) chegou (números e o período a que se referem). */
internal fun HistoryUiState.comResumoDoMes(dados: CargaHistorico, periodo: PeriodoHistorico): HistoryUiState = copy(
    saldoInicialPeriodo = dados.saldoInicial ?: 0,
    resumoSemSaldoInicial = dados.saldoInicial == null,
    resumoPeriodo = dados.resultado.resumoPeriodo,
    periodoDoResumo = periodo,
    erroResumo = false
)

/** Falha do resumo: guarda a mensagem e solta o período, para os números do mês anterior não valerem. */
internal fun HistoryUiState.comErroDoResumo(mensagem: String): HistoryUiState = copy(
    errorMessage = mensagem,
    erroResumo = true,
    periodoDoResumo = null
)

/** Nome do arquivo CSV exportado para o [periodo] (mês de RH ou ciclo): o nome reflete o intervalo. */
internal fun nomeArquivoCsv(periodo: PeriodoHistorico): String =
    "meuponto_relatorio_${periodo.descricaoCurta.replace("/", "_")}.csv"

/**
 * Conjunto de filtros depois de tocar em [filtro]. "Todos" é o conjunto vazio; selecionar qualquer chip o
 * desmarca e, ao desmarcar o único chip ativo, o conjunto esvazia e volta a ser "Todos".
 */
internal fun alternarFiltro(ativos: Set<FiltroHistorico>, filtro: FiltroHistorico): Set<FiltroHistorico> = when {
    filtro == FiltroHistorico.TODOS -> emptySet()
    filtro in ativos -> ativos - filtro
    else -> ativos + filtro
}
