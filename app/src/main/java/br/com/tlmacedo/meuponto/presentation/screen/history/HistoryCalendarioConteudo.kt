// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryCalendarioConteudo.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.CalendarLegend
import br.com.tlmacedo.meuponto.presentation.components.CalendarView
import br.com.tlmacedo.meuponto.util.DateFormatters
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.YearMonth

/** Largura que o botão flutuante (+) ocupa à direita; a legenda não usa esse espaço. */
private val ESPACO_LATERAL_FAB = 72.dp

/** Pedido de rolagem até [data]; [id] distingue pedidos repetidos para a mesma data. */
data class RolagemSolicitada(val data: LocalDate, val id: Long)

/** Período que o calendário do Histórico destaca: o mesmo do resumo do cabeçalho (ciclo do banco ou mês de RH). */
internal fun periodoDestacadoDoCalendario(uiState: HistoryUiState): PeriodoHistorico? =
    uiState.periodoResumoVisivel

/**
 * Blocos de mês do calendário contínuo, do mais antigo (topo) ao mais recente, com a legenda
 * no fim. A chave de cada bloco é o mês (`2026-10`), usada para achar o mês à vista.
 */
internal fun LazyListScope.itensCalendarioContinuo(
    uiState: HistoryUiState,
    diasPorData: Map<LocalDate, InfoDiaHistorico>,
    mesesComPontos: Set<YearMonth>,
    proporcaoCelula: Float,
    onDateClick: (LocalDate) -> Unit
) {
    // Calculado uma vez por composição do conteúdo (não por célula); o ciclo vem do MemoCicloVisivel.
    val periodoDestacado = periodoDestacadoDoCalendario(uiState)
    // Período do modo em uso de cada dia: o calendário marca o início e o fim de cada mês de RH ou ciclo (C-22).
    val periodoDoDia: (LocalDate) -> PeriodoHistorico? = { uiState.periodoDoDiaNoModo(it, memoPeriodosDoCalendario) }
    items(
        items = uiState.mesesCarregados,
        key = { mes -> mes.toString() }
    ) { mes ->
        // Título do mês neutro: o azul fica para o dia de hoje (acento único).
        Text(
            text = mes.atDay(1).format(DateFormatters.MES_ANO).replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .padding(vertical = 12.dp)
                .semantics { heading() }
        )

        // Mês já começado sem nenhum ponto: aviso no próprio bloco (a grade continua tocável). Com falha
        // de carga pendente "sem pontos" pode ser só ausência de dados: o aviso não vale.
        if (uiState.erroCarga == null && mes <= YearMonth.now() && mes !in mesesComPontos) HistoryAvisoMesSemPontos(mes)

        // Sem períodos ativos: nenhum dia fica esmaecido, a rolagem é contínua entre os meses.
        CalendarView(
            yearMonth = mes,
            diasHistorico = uiState.diasHistorico,
            filtrosAtivos = uiState.filtrosAtivos,
            showLegend = false,
            diasPorData = diasPorData,
            proporcaoCelula = proporcaoCelula,
            periodoDestacado = periodoDestacado,
            periodoDoDia = periodoDoDia,
            bancoHabilitado = uiState.bancoHorasHabilitado,
            bancoAcumuladoDe = { uiState.saldoAcumuladoAte(it) },
            onDateClick = onDateClick,
            modifier = Modifier
                .fillMaxWidth()
                .sangriaGradeCalendario()
        )

        Spacer(Modifier.height(24.dp))
    }

    item {
        Spacer(Modifier.height(16.dp))
        // O fim à direita fica livre para o botão flutuante nunca cobrir a legenda, mesmo sem rolar até o fim.
        CalendarLegend(modifier = Modifier.padding(end = ESPACO_LATERAL_FAB))
    }
}

/**
 * Quanto a grade avança sobre o padding lateral da tela (16dp no telefone): com 12dp de margem real,
 * os 7 slots (alvos de toque) ficam com 48dp de largura a 360dp. A superfície visível de cada dia tem
 * 2dp de recuo, então a borda da grade fica a 14dp da tela.
 */
internal val SANGRIA_GRADE_CALENDARIO = 4.dp

/** Alarga o conteúdo em [SANGRIA_GRADE_CALENDARIO] de cada lado, sobre o padding do pai. */
internal fun Modifier.sangriaGradeCalendario(): Modifier = layout { medivel, restricoes ->
    val extra = SANGRIA_GRADE_CALENDARIO.roundToPx()
    val largura = restricoes.maxWidth + 2 * extra
    val colocavel = medivel.measure(restricoes.copy(minWidth = largura, maxWidth = largura))
    layout(restricoes.maxWidth, colocavel.height) { colocavel.place(-extra, 0) }
}

/** Dia que uma chave de item representa: mês (`2026-10`) vira o dia representativo; dia (`2026-10-05`) é ele mesmo. */
private fun diaDaChave(chave: String): LocalDate? = runCatching {
    when (chave.length) {
        7 -> diaRepresentativo(YearMonth.parse(chave), LocalDate.now())
        10 -> LocalDate.parse(chave)
        else -> null
    }
}.getOrNull()

private data class VisibilidadeDaLista(
    val dia: LocalDate?,
    val tocaMaisAntigo: Boolean,
    val tocaMaisRecente: Boolean
)

/**
 * Quantas cargas seguidas uma ponta pode pedir sem que a chave dela mude (lista filtrada em que os
 * meses novos não trazem dia que passe no filtro) antes de o efeito desistir.
 */
internal const val MAX_CARGAS_SEM_NOVIDADE = 12

/** Distância do topo da lista à linha que decide o dia (mês) à vista. */
internal val DISTANCIA_REFERENCIA_DIA = 96.dp

/**
 * Liga a rolagem à janela contínua: informa o dia à vista e pede mais meses nas pontas.
 *
 * Os itens de dados têm chave de texto (mês ou dia); [chaveMaisAntiga] e [chaveMaisRecente] são as
 * chaves das pontas da lista. Nada é pedido antes de o usuário rolar, para a janela inicial não
 * crescer sozinha (o futuro cresce só pela rolagem).
 *
 * [carregando] é verdadeiro enquanto a janela pedida ainda não chegou: nada novo é pedido até os
 * dados chegarem. Com filtro ativo a chave da ponta pode não mudar quando o mês novo não traz dia
 * que passe no filtro; então, ao chegar, a rolagem continua pedindo, limitada a
 * [MAX_CARGAS_SEM_NOVIDADE] cargas seguidas com a mesma chave na ponta; ao bater o limite na ponta
 * mais antiga avisa [onLimiteAtingido] (a tela mostra o rodapé "Carregar mais"). Mudar [geracao]
 * reinicia os contadores.
 */
@Composable
internal fun EfeitosRolagemContinua(
    listState: LazyListState,
    chaveMaisAntiga: String?,
    chaveMaisRecente: String?,
    /** `true` quando o mês/dia mais antigo fica no topo da lista (calendário); `false` na lista (mais recente no topo). */
    maisAntigoNoTopo: Boolean = true,
    carregando: Boolean = false,
    geracao: Int = 0,
    onLimiteAtingido: () -> Unit = {},
    onDefinirDiaVisivel: (LocalDate) -> Unit,
    onCarregarMesAnterior: () -> Unit,
    onCarregarProximoMes: () -> Unit
) {
    val antiga by rememberUpdatedState(chaveMaisAntiga)
    val recente by rememberUpdatedState(chaveMaisRecente)
    val emVoo by rememberUpdatedState(carregando)
    val definirDia by rememberUpdatedState(onDefinirDiaVisivel)
    val carregarAnterior by rememberUpdatedState(onCarregarMesAnterior)
    val carregarProximo by rememberUpdatedState(onCarregarProximoMes)
    val limiteAtingido by rememberUpdatedState(onLimiteAtingido)
    var usuarioRolou by remember { mutableStateOf(false) }
    val referenciaPx = with(LocalDensity.current) { DISTANCIA_REFERENCIA_DIA.roundToPx() }

    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }.first { it }
        usuarioRolou = true
    }

    LaunchedEffect(listState, geracao, referenciaPx) {
        val antigaSemNovidade = LimiteSemNovidade()
        val recenteSemNovidade = LimiteSemNovidade()
        snapshotFlow {
            val layout = listState.layoutInfo
            val visiveis = layout.visibleItemsInfo
            val chaves = visiveis.mapNotNull { it.key as? String }
            val primeira = visiveis.firstOrNull()?.key as? String
            // O dia à vista é o do item sob uma linha a distância FIXA do topo da lista, não o que mal
            // aparece no topo (ex.: a última semana do mês anterior). Fixa, e não proporcional à altura
            // da lista: se a área acima da lista mudar de altura com o mês, a linha não anda e o mês à
            // vista não oscila.
            val referencia = layout.viewportStartOffset + referenciaPx
            val chaveDoDia = visiveis.firstOrNull { it.offset + it.size > referencia && it.key is String }?.key as? String
            // Ponta que insere itens ACIMA: só dispara quando ela é o primeiro item visível. Assim
            // a âncora da rolagem é a própria ponta e o item novo entra fora da tela; sem isso o
            // resumo/filtros (sem chave) seriam a âncora e a carga se repetiria em cascata.
            val antigaDisparaNoTopo = if (maisAntigoNoTopo) primeira == antiga else antiga in chaves
            val recenteDisparaNoTopo = if (maisAntigoNoTopo) recente in chaves else primeira == recente
            VisibilidadeDaLista(
                dia = if (usuarioRolou) {
                    chaveDoDia?.let(::diaDaChave) ?: chaves.firstNotNullOfOrNull { diaDaChave(it) }
                } else {
                    null
                },
                tocaMaisAntigo = usuarioRolou && !emVoo && antiga != null && antigaDisparaNoTopo,
                tocaMaisRecente = usuarioRolou && !emVoo && recente != null && recenteDisparaNoTopo
            )
        }
            .distinctUntilChanged()
            .collect { visibilidade ->
                visibilidade.dia?.let(definirDia)
                if (visibilidade.tocaMaisAntigo) {
                    if (antigaSemNovidade.permitir(antiga)) carregarAnterior() else limiteAtingido()
                }
                if (visibilidade.tocaMaisRecente && recenteSemNovidade.permitir(recente)) carregarProximo()
            }
    }
}

/** Conta cargas seguidas pedidas por uma ponta cuja chave não mudou; zera quando a chave muda. */
private class LimiteSemNovidade {
    private var ultimaChave: String? = null
    private var seguidas = 0

    fun permitir(chave: String?): Boolean {
        if (chave != ultimaChave) {
            ultimaChave = chave
            seguidas = 0
            return true
        }
        return ++seguidas <= MAX_CARGAS_SEM_NOVIDADE
    }
}

/**
 * Atende um pedido de rolagem assim que a lista estiver pronta e o índice do dia existir
 * ([indiceDe] devolve -1 enquanto o dia ainda não foi carregado).
 */
@Composable
internal fun EfeitoRolagemSolicitada(
    listState: LazyListState,
    rolagem: RolagemSolicitada?,
    listaPronta: Boolean,
    indiceDe: (LocalDate) -> Int
) {
    var atendida by remember { mutableStateOf<Long?>(null) }
    val indice = if (rolagem != null && listaPronta) indiceDe(rolagem.data) else -1
    LaunchedEffect(rolagem?.id, indice >= 0) {
        if (rolagem != null && indice >= 0 && atendida != rolagem.id) {
            atendida = rolagem.id
            listState.scrollToItem(indice)
        }
    }
}
