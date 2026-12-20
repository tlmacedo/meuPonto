package br.com.tlmacedo.meuponto.presentation.components.botoes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog

/** Texto do aviso: "Há 1 alteração não salva nesta tela." ou "Há N alterações não salvas nesta tela.". */
fun textoAvisoSairSemSalvar(quantidade: Int): String =
    if (quantidade == 1) "Há 1 alteração não salva nesta tela." else "Há $quantidade alterações não salvas nesta tela."

/**
 * Aviso ao sair de uma tela de edição com alterações não salvas (padrão de salvar, C-92). Disparado pelo voltar do
 * topo e pelo `BackHandler` do sistema quando há mudanças.
 *
 * Três saídas, empilhadas em largura cheia (cabem em 360dp com fonte 2.0×):
 * - [onSalvarESair] (principal): só deve sair se o salvamento der certo; quem chama decide isso.
 *   [podeSalvar] falso (campo inválido) desabilita este botão.
 * - [onContinuar]: fecha o aviso e mantém a edição.
 * - [onDescartar] (perigo): joga fora as alterações e sai.
 * Tocar fora do aviso equivale a "Continuar editando".
 */
@Composable
fun DialogoSairSemSalvar(
    quantidade: Int,
    onSalvarESair: () -> Unit,
    onContinuar: () -> Unit,
    onDescartar: () -> Unit,
    modifier: Modifier = Modifier,
    podeSalvar: Boolean = true,
) {
    ThemedAlertDialog(
        onDismissRequest = onContinuar,
        // Os botões ficam no corpo, empilhados em largura cheia; os slots padrão do diálogo ficam vazios.
        confirmButton = {},
        title = { Text("Sair sem salvar?") },
        text = {
            Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = textoAvisoSairSemSalvar(quantidade),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                BotaoPrincipal(
                    texto = "Salvar e sair",
                    onClick = onSalvarESair,
                    enabled = podeSalvar,
                    modifier = Modifier.fillMaxWidth(),
                )
                BotaoSecundario(
                    texto = "Continuar editando",
                    onClick = onContinuar,
                    modifier = Modifier.fillMaxWidth(),
                )
                BotaoPerigo(
                    texto = "Descartar alterações",
                    onClick = onDescartar,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    )
}
