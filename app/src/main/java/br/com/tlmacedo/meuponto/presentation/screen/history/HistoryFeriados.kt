// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryFeriados.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
 * Importação de feriados nacionais e ativar/desativar feriado, trazidos do antigo
 * CalendarioViewModel. Cada função devolve o texto para o snackbar (nulo = sem aviso).
 */
internal class HistoryFeriadosGestor(
    private val feriadoRepository: FeriadoRepository,
    private val importarFeriadosNacionaisUseCase: ImportarFeriadosNacionaisUseCase
) {

    /**
     * Importa os feriados nacionais (Brasil API) — mesmo comportamento da antiga
     * tela de Feriados (força reimportação; duplicatas são ignoradas pelo use case).
     */
    suspend fun importarNacionais(): String =
        when (val resultado = importarFeriadosNacionaisUseCase(forcarReimportacao = true)) {
            is ImportarFeriadosNacionaisUseCase.Resultado.Sucesso ->
                if (resultado.feriadosImportados > 0) {
                    "${resultado.feriadosImportados} feriados importados"
                } else {
                    "Nenhum novo feriado para importar"
                }

            is ImportarFeriadosNacionaisUseCase.Resultado.Erro -> resultado.mensagem
            ImportarFeriadosNacionaisUseCase.Resultado.SemConexao -> "Sem conexão com a internet"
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
            "Erro ao atualizar: ${e.message}"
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
    onAlternarFeriado: (Feriado) -> Unit
) {
    val feriado = infoDia.resumoCompleto.feriado
    // O ThemedScaffold já dá a margem lateral; aqui só o respiro entre cartões.
    val margem = Modifier.padding(vertical = 4.dp)
    if (feriado == null) {
        DiaCard(infoDia = infoDia, onAbrirDia = onAbrirDia, modifier = margem)
    } else {
        Column(modifier = margem) {
            DiaCard(infoDia = infoDia, onAbrirDia = onAbrirDia)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Contar como feriado",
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
 * Feriados desativados do período carregado: não geram dia na lista, então ficam aqui,
 * esmaecidos, para poderem ser reativados (como no modo lista do antigo Calendário).
 */
internal fun feriadosInativosNoPeriodo(uiState: HistoryUiState): List<Pair<Feriado, LocalDate>> {
    val inicio = uiState.mesMaisAntigoCarregado.atDay(1)
    val fim = uiState.mesMaisRecenteCarregado.atEndOfMonth()
    return uiState.todosFeriados
        .filter { !it.ativo }
        .flatMap { feriado ->
            (inicio.year..fim.year).mapNotNull { ano ->
                feriado.getDataParaAno(ano)?.takeIf { it in inicio..fim }?.let { feriado to it }
            }
        }
        .sortedByDescending { it.second }
}

/** Cartão de um feriado desativado, com o controle para reativá-lo. */
@Composable
internal fun FeriadoInativoItem(
    feriado: Feriado,
    onEditarFeriado: (Long) -> Unit,
    onAlternarFeriado: (Feriado) -> Unit
) {
    FeriadoCard(
        feriado = feriado,
        onEditar = { onEditarFeriado(feriado.id) },
        onToggleAtivo = { onAlternarFeriado(feriado) },
        onClick = { onEditarFeriado(feriado.id) },
        modifier = Modifier.padding(vertical = 4.dp)
    )
}
