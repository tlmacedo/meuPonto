// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryCorpo.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.TipoConteudo
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.presentation.components.EmptyState
import br.com.tlmacedo.meuponto.presentation.components.HistoryShimmerItem
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import java.time.LocalDate
import java.time.YearMonth

/**
 * Corpo do Histórico com conteúdo: área fixa (cabeçalho do mês de RH e filtro ativo) e a rolagem contínua (calendário ou lista), com o rodapé "Carregar mais" da lista filtrada.
 * Extraído do HistoryScreen (Task 11b) para mantê-lo só como montagem da tela.
 */
@Composable
internal fun HistoryCorpo(
    uiState: HistoryUiState,
    registrosFiltrados: List<InfoDiaHistorico>,
    diasPorData: Map<LocalDate, InfoDiaHistorico>,
    quantidadeResultadosFiltrados: Int,
    listState: LazyListState,
    rolagemSolicitada: RolagemSolicitada?,
    filtroEsgotado: Boolean,
    onFiltroEsgotado: () -> Unit,
    onAbrirDetalhes: () -> Unit,
    onLimparFiltros: () -> Unit,
    onDefinirDiaVisivel: (LocalDate) -> Unit,
    onCarregarMesAnterior: () -> Unit,
    onCarregarProximoMes: () -> Unit,
    onCarregarMais: () -> Unit,
    onTentarDeNovo: () -> Unit,
    onTentarResumoDeNovo: () -> Unit,
    onDefinirResumoCiclo: (ciclo: Boolean) -> Unit,
    onIrParaDia: (LocalDate) -> Unit,
    onAbrirDia: (LocalDate) -> Unit,
    onAlternarFeriado: (Feriado) -> Unit,
    onEditarFeriado: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val mostrarResumo = uiState.hasRegistros && !uiState.isLoading
    // Meses do calendário com algum ponto: o aviso "Nenhum ponto" vai dentro do bloco de cada mês sem
    // pontos (depende só dos dados, não do mês à vista, para a área acima da lista não mudar de altura).
    val mesesComPontos = remember(uiState.diasHistorico) {
        uiState.diasHistorico.filter { it.pontos.isNotEmpty() }.mapTo(HashSet()) { YearMonth.from(it.data) }
    }
    // Feriados desativados entram na Lista (no dia certo) só sem filtro ativo.
    val itensLista = remember(registrosFiltrados, uiState.todosFeriados, uiState.janelaPedida, uiState.filtrosAtivos) {
        val inativos = if (uiState.filtrosAtivos.isEmpty()) feriadosInativosNoPeriodo(uiState) else emptyList()
        mesclarListaComFeriadosInativos(registrosFiltrados, inativos)
    }
    val chavesPontas = chavesDasPontasDaLista(itensLista)
    // Rodapé só na Lista filtrada, quando a rolagem desistiu de buscar meses sem novidade.
    // No limite da admissão não há mais o que carregar: o aviso de início do histórico toma o lugar do "Carregar mais".
    // Filtro que não casa nenhum dia da janela: sem pontas na lista a rolagem nunca pede carga, então o
    // "Carregar mais" aparece de imediato (só por ação do usuário, sem carga automática em laço).
    val filtroSemDia = uiState.filtroSemDiaNaJanela(registrosFiltrados)
    val mostrarRodape = !uiState.visualizacaoCalendario && uiState.filtrosAtivos.isNotEmpty() &&
        (filtroEsgotado || filtroSemDia) && uiState.podeVoltarMes
    val noInicioDoHistorico = !uiState.podeVoltarMes

    val adaptive = LocalAdaptiveInfo.current
    // Tablet: o conteúdo fica centralizado com a largura de lista (720dp) e as células ficam mais
    // largas que altas, para caber o mês inteiro na altura da tela em paisagem.
    val proporcaoCelula = if (adaptive.isCompactWidth) PROPORCAO_CELULA_TELEFONE else PROPORCAO_CELULA_TABLET
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = adaptive.contentMaxWidth(TipoConteudo.Lista)).fillMaxSize()) {
            // Área fixa (fora da rolagem): resumo do mês de RH do dia à vista e filtro ativo.
            // O aviso de mês sem pontos fica dentro do bloco de cada mês, na rolagem.
            if (mostrarResumo) {
                val rotulos = uiState.rotulosDoResumo(LocalContext.current.resources)
                HistoryResumoSeletor(
                    modoCiclo = uiState.modoResumoEfetivo == ModoResumo.CICLO,
                    visivel = seletorResumoVisivel(uiState),
                    onSelecionar = onDefinirResumoCiclo
                )
                HistoryResumoCabecalho(
                    nomeMes = rotulos.nome,
                    intervalo = rotulos.intervalo,
                    previsao = rotulos.previsao,
                    numerosEmDia = uiState.resumoEmDia,
                    erroResumo = uiState.erroResumo,
                    onTentarResumoDeNovo = onTentarResumoDeNovo,
                    trabalhadoMinutos = uiState.totalMinutosTrabalhados,
                    saldoMinutos = uiState.saldoTotalMinutos,
                    pendencias = uiState.diasComProblemas,
                    metaMinutos = uiState.resumoPeriodo.totalHorasUteisMinutos,
                    diasUteis = uiState.resumoPeriodo.diasUteis,
                    totalDias = uiState.resumoPeriodo.totalDiasPeriodo,
                    onAbrirDetalhes = onAbrirDetalhes,
                    onPeriodoAnterior = { onIrParaDia(uiState.periodoResumoVisivel.dataInicio.minusDays(1)) },
                    onPeriodoSeguinte = { onIrParaDia(uiState.periodoResumoVisivel.dataFim.plusDays(1)) }
                )
            }
            // Falha ao ampliar a janela com dias já na tela: a lista fica como estava e o erro oferece retry.
            if (uiState.erroCarga != null && uiState.hasRegistros) {
                HistoryErroCargaParcial(mensagem = uiState.erroCarga, onTentarDeNovo = onTentarDeNovo)
            }
            if (uiState.filtrosAtivos.isNotEmpty()) {
                FiltroAtivoIndicator(
                    filtros = uiState.filtrosAtivos,
                    quantidadeResultados = quantidadeResultadosFiltrados,
                    onLimparFiltro = onLimparFiltros
                )
            }

            if (uiState.visualizacaoCalendario) {
                EfeitosRolagemContinua(
                    listState = listState,
                    chaveMaisAntiga = uiState.janelaPedida.maisAntigo.toString(),
                    chaveMaisRecente = uiState.janelaPedida.maisRecente.toString(),
                    carregando = uiState.pedidosAutomaticosPausados,
                    onDefinirDiaVisivel = onDefinirDiaVisivel,
                    onCarregarMesAnterior = onCarregarMesAnterior,
                    onCarregarProximoMes = onCarregarProximoMes
                )
            } else {
                // Na lista os dias vão do mais recente (topo) ao mais antigo (fim).
                EfeitosRolagemContinua(
                    listState = listState,
                    chaveMaisAntiga = chavesPontas.first,
                    chaveMaisRecente = chavesPontas.second,
                    maisAntigoNoTopo = false,
                    carregando = uiState.pedidosAutomaticosPausados,
                    geracao = uiState.geracaoCarregarMais,
                    onLimiteAtingido = onFiltroEsgotado,
                    onDefinirDiaVisivel = onDefinirDiaVisivel,
                    onCarregarMesAnterior = onCarregarMesAnterior,
                    onCarregarProximoMes = onCarregarProximoMes
                )
            }

            EfeitoRolagemSolicitada(
                listState = listState,
                rolagem = rolagemSolicitada,
                listaPronta = !uiState.isLoading
            ) { data ->
                // Resumo e filtro ficam fora da lista: o índice do dia/mês é a própria posição.
                if (uiState.visualizacaoCalendario) {
                    // O aviso de início do histórico ocupa o primeiro item do calendário.
                    uiState.mesesCarregados.indexOf(YearMonth.from(data)).let { if (it >= 0 && noInicioDoHistorico) it + 1 else it }
                } else {
                    // Lista em ordem decrescente: o primeiro dia que não é posterior a [data].
                    indiceDaDataNaLista(itensLista, data)
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                // Respiro no fim para o botão flutuante não cobrir a legenda nem o último dia.
                contentPadding = PaddingValues(top = 4.dp, bottom = ESPACO_FIM_COM_FAB)
            ) {
                when {
                    uiState.isLoading -> {
                        items(5) {
                            HistoryShimmerItem()
                        }
                    }

                    uiState.visualizacaoCalendario -> {
                        if (noInicioDoHistorico) item(key = "inicio-historico") { HistoryInicioDoHistorico(uiState.dataAdmissao) }
                        itensCalendarioContinuo(uiState, diasPorData, mesesComPontos, proporcaoCelula, onDateClick = onAbrirDia)
                    }

                    registrosFiltrados.isEmpty() -> {
                        // Com falha de carga o banner de erro (com retry) é o único aviso: "Nenhum resultado" seria falso.
                        if (uiState.erroCarga == null) item {
                            EmptyState(
                                title = stringResource(
                                    if (uiState.filtrosAtivos.isNotEmpty()) R.string.historico_nenhum_resultado else R.string.historico_sem_registros_titulo
                                ),
                                message = stringResource(
                                    if (uiState.filtrosAtivos.isNotEmpty()) R.string.historico_sem_dias_no_filtro else R.string.historico_sem_ponto_no_periodo
                                ),
                                icon = IconesApp.Calendario
                            )
                        }
                        if (uiState.filtrosAtivos.isNotEmpty() && uiState.erroCarga == null) {
                            item(key = "limpar-filtros") {
                                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    TextButton(onClick = onLimparFiltros) { Text(stringResource(R.string.historico_limpar_filtros)) }
                                }
                            }
                        }
                        if (mostrarRodape && uiState.erroCarga == null) {
                            item(key = "rodape-filtro") {
                                HistoryRodapeFiltroEsgotado(uiState.janelaPedida.maisAntigo, onCarregarMais, semNenhumDia = filtroSemDia)
                            }
                        }
                        if (noInicioDoHistorico) item(key = "inicio-historico") { HistoryInicioDoHistorico(uiState.dataAdmissao) }
                    }

                    else -> {
                        items(items = itensLista, key = { it.chave }) { item ->
                            when (item) {
                                is ItemLista.Dia -> DiaListaComFeriado(
                                    infoDia = item.info,
                                    onAbrirDia = { onAbrirDia(item.info.data) },
                                    onAlternarFeriado = onAlternarFeriado,
                                    periodoDestacado = periodoDestacadoDoCalendario(uiState)
                                )

                                is ItemLista.FeriadoInativo ->
                                    FeriadoInativoItem(item.feriado, onEditarFeriado, onAlternarFeriado)
                            }
                        }
                        if (mostrarRodape) item(key = "rodape-filtro") { HistoryRodapeFiltroEsgotado(uiState.janelaPedida.maisAntigo, onCarregarMais) }
                        if (noInicioDoHistorico) item(key = "inicio-historico") { HistoryInicioDoHistorico(uiState.dataAdmissao) }
                    }
                }
            }
        }
    }
}

/** Largura/altura da célula do calendário no telefone e em telas largas. */
private const val PROPORCAO_CELULA_TELEFONE = 0.62f
private const val PROPORCAO_CELULA_TABLET = 1.0f
