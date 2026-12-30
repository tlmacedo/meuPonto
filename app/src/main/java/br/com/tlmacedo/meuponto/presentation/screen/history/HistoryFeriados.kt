// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryFeriados.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.ui.res.stringResource
import android.content.res.Resources
import br.com.tlmacedo.meuponto.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.usecase.feriado.ImportarFeriadosNacionaisUseCase
import br.com.tlmacedo.meuponto.presentation.screen.settings.feriados.components.FeriadoCard
import br.com.tlmacedo.meuponto.presentation.screen.settings.feriados.components.ImportarFeriadosDialog
import kotlinx.coroutines.CancellationException
import timber.log.Timber
import java.time.LocalDate

/**
 * Importação de feriados nacionais e ativar/desativar feriado do Histórico.
 * Cada função devolve o texto para o snackbar (nulo = sem aviso).
 */
internal class HistoryFeriadosGestor(
    private val feriadoRepository: FeriadoRepository,
    private val importarFeriadosNacionaisUseCase: ImportarFeriadosNacionaisUseCase,
    private val res: Resources
) {

    /**
     * Importa os feriados nacionais (Brasil API) — mesmo comportamento da antiga
     * tela de Feriados (força reimportação; duplicatas são ignoradas pelo use case).
     */
    suspend fun importarNacionais(): String =
        when (val resultado = importarFeriadosNacionaisUseCase(forcarReimportacao = true)) {
            is ImportarFeriadosNacionaisUseCase.Resultado.Sucesso ->
                if (resultado.feriadosImportados > 0) {
                    res.getString(R.string.historico_feriados_importados, resultado.feriadosImportados)
                } else {
                    res.getString(R.string.historico_nenhum_feriado_novo)
                }

            is ImportarFeriadosNacionaisUseCase.Resultado.Erro -> res.getString(R.string.historico_erro_importar_feriados)
            ImportarFeriadosNacionaisUseCase.Resultado.SemConexao -> res.getString(R.string.historico_sem_conexao)
        }

    /** Ativa/desativa um feriado (mesmo padrão do antigo FeriadosListViewModel.toggleAtivo). */
    suspend fun alternarAtivo(feriado: Feriado): String? =
        try {
            feriadoRepository.atualizar(feriado.copy(ativo = !feriado.ativo))
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Erro ao atualizar feriado")
            res.getString(R.string.historico_erro_feriado)
        }
}

/** Diálogo de importação: aparece ao pedir a importação e permanece enquanto ela roda. */
@Composable
internal fun HistoryImportacaoFeriadosHost(
    uiState: HistoryUiState,
    onConfirmar: () -> Unit,
    onFechar: () -> Unit
) {
    if (uiState.mostrarDialogoImportacao || uiState.importacaoEmAndamento) {
        ImportarFeriadosDialog(
            isLoading = uiState.importacaoEmAndamento,
            onConfirmar = onConfirmar,
            onDismiss = onFechar
        )
    }
}

/** Cartão do dia na lista; quando o dia tem feriado, acrescenta o controle de ativar/desativar. */
@Composable
internal fun DiaListaComFeriado(
    infoDia: InfoDiaHistorico,
    onAbrirDia: () -> Unit,
    onAlternarFeriado: (Feriado) -> Unit,
    // Mesmo período do calendário (resumo do cabeçalho); null = sem barra em nenhum dia.
    periodoDestacado: PeriodoHistorico? = null
) {
    val feriado = infoDia.resumoCompleto.feriado
    val marcaPeriodo = marcaDoDiaNoPeriodo(infoDia.data, periodoDestacado)
    // O ThemedScaffold já dá a margem lateral; aqui só o respiro entre cartões.
    val margem = Modifier.padding(vertical = 4.dp)
    if (feriado == null) {
        DiaCard(infoDia = infoDia, onAbrirDia = onAbrirDia, modifier = margem, marcaPeriodo = marcaPeriodo)
    } else {
        Column(modifier = margem) {
            DiaCard(infoDia = infoDia, onAbrirDia = onAbrirDia, marcaPeriodo = marcaPeriodo)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.historico_contar_como_feriado),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Switch(
                    checked = feriado.ativo,
                    onCheckedChange = { onAlternarFeriado(feriado) }
                )
            }
        }
    }
}

/**
 * Feriados desativados do período carregado: não geram dia na lista, então são mesclados
 * a ela (ver [mesclarListaComFeriadosInativos]), esmaecidos, para poderem ser reativados.
 */
internal fun feriadosInativosNoPeriodo(uiState: HistoryUiState): List<Pair<Feriado, LocalDate>> {
    val inicio = uiState.janelaPedida.maisAntigo.atDay(1)
    val fim = uiState.janelaPedida.maisRecente.atEndOfMonth()
    return uiState.todosFeriados
        .filter { !it.ativo }
        .flatMap { feriado ->
            (inicio.year..fim.year).mapNotNull { ano ->
                feriado.getDataParaAno(ano)?.takeIf { it in inicio..fim }?.let { feriado to it }
            }
        }
        .sortedByDescending { it.second }
}

/** Item da Lista do Histórico: um dia ou um feriado desativado no seu dia. */
internal sealed interface ItemLista {
    val data: LocalDate
    val chave: String

    data class Dia(val info: InfoDiaHistorico) : ItemLista {
        override val data: LocalDate get() = info.data
        override val chave: String get() = info.data.toString()
    }

    data class FeriadoInativo(val feriado: Feriado, override val data: LocalDate) : ItemLista {
        override val chave: String get() = "feriado-inativo-${feriado.id}-$data"
    }
}

/**
 * Junta dias e feriados desativados em data decrescente (a ordem da Lista). Na mesma data
 * o dia vem antes do feriado desativado. Os dois lados já chegam em ordem decrescente.
 */
internal fun mesclarListaComFeriadosInativos(
    dias: List<InfoDiaHistorico>,
    inativos: List<Pair<Feriado, LocalDate>>
): List<ItemLista> {
    val resultado = ArrayList<ItemLista>(dias.size + inativos.size)
    var d = 0
    var f = 0
    while (d < dias.size || f < inativos.size) {
        val pegaDia = f >= inativos.size ||
            (d < dias.size && !dias[d].data.isBefore(inativos[f].second))
        if (pegaDia) {
            resultado += ItemLista.Dia(dias[d++])
        } else {
            resultado += ItemLista.FeriadoInativo(inativos[f].first, inativos[f].second)
            f++
        }
    }
    return resultado
}

/**
 * Chaves das pontas da Lista (mais antiga, mais recente) para a rolagem contínua. Vêm da lista
 * mesclada: se um feriado desativado é a ponta, o gatilho de carga dispara nele (o primeiro item
 * visível no topo), e não no dia que ficou abaixo dele.
 */
internal fun chavesDasPontasDaLista(itens: List<ItemLista>): Pair<String?, String?> =
    itens.lastOrNull()?.chave to itens.firstOrNull()?.chave

/** Posição do primeiro item que não é posterior a [data] (lista decrescente); -1 se não houver. */
internal fun indiceDaDataNaLista(itens: List<ItemLista>, data: LocalDate): Int =
    itens.indexOfFirst { !it.data.isAfter(data) }

/** Cartão de um feriado desativado, com o selo "Desativado" e o controle para reativá-lo. */
@Composable
internal fun FeriadoInativoItem(
    feriado: Feriado,
    onEditarFeriado: (Long) -> Unit,
    onAlternarFeriado: (Feriado) -> Unit
) {
    // Selo e cartão formam um só item para o TalkBack (o selo não é lido solto).
    Column(modifier = Modifier.padding(vertical = 4.dp).semantics(mergeDescendants = true) {}) {
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            shape = MaterialTheme.shapes.small
        ) {
            Text(
                text = stringResource(R.string.historico_desativado),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        FeriadoCard(
            feriado = feriado,
            onEditar = { onEditarFeriado(feriado.id) },
            onToggleAtivo = { onAlternarFeriado(feriado) },
            onClick = { onEditarFeriado(feriado.id) }
        )
    }
}
