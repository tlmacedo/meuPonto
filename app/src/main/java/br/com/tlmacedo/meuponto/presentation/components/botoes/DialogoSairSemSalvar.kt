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
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource
import android.content.res.Resources
import androidx.compose.ui.platform.LocalContext
import br.com.tlmacedo.meuponto.presentation.util.formaPlural

/** Texto do aviso: "Há 1 alteração não salva nesta tela." ou "Há N alterações não salvas nesta tela.". */
fun textoAvisoSairSemSalvar(res: Resources, quantidade: Int): String =
    res.getQuantityString(R.plurals.comp_alteracoes_nao_salvas_nesta_tela, formaPlural(quantidade), quantidade)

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
        title = { Text(stringResource(R.string.comp_sair_sem_salvar)) },
        text = {
            Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = textoAvisoSairSemSalvar(LocalContext.current.resources, quantidade),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                BotaoPrincipal(
                    texto = stringResource(R.string.comp_salvar_e_sair),
                    onClick = onSalvarESair,
                    enabled = podeSalvar,
                    modifier = Modifier.fillMaxWidth(),
                )
                BotaoSecundario(
                    texto = stringResource(R.string.comp_continuar_editando),
                    onClick = onContinuar,
                    modifier = Modifier.fillMaxWidth(),
                )
                BotaoPerigo(
                    texto = stringResource(R.string.comp_descartar_alteracoes),
                    onClick = onDescartar,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    )
}
