package br.com.tlmacedo.meuponto.presentation.screen.settings.main.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.presentation.components.CartaoNeutro
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedModalBottomSheet
import br.com.tlmacedo.meuponto.presentation.screen.conciliacao.EtiquetaAviso
import br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.LogoEmprego
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * BottomSheet para troca rápida de emprego ativo, sem entrar na tela de gerenciamento completo.
 * Tocar no ativo só fecha; tocar em outro chama [onEmpregoSelecionado] e fecha.
 *
 * @param empregos Lista de empregos disponíveis (não arquivados)
 * @param empregoAtivoId ID do emprego atualmente ativo
 * @param sheetState Estado do BottomSheet
 * @param onEmpregoSelecionado Callback quando um emprego é selecionado
 * @param onGerenciarEmpregos Callback para navegar à tela de gerenciamento
 * @param onDismiss Callback para fechar o BottomSheet
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrocarEmpregoBottomSheet(
    empregos: List<Emprego>,
    empregoAtivoId: Long?,
    sheetState: SheetState,
    onEmpregoSelecionado: (Emprego) -> Unit,
    onGerenciarEmpregos: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    ThemedModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier
    ) {
        TrocarEmpregoConteudo(
            empregos = empregos,
            empregoAtivoId = empregoAtivoId,
            onEmpregoSelecionado = onEmpregoSelecionado,
            onGerenciarEmpregos = onGerenciarEmpregos,
            onDismiss = onDismiss
        )
    }
}

/** Conteúdo da folha (separado do ModalBottomSheet para as capturas de tela). */
@Composable
internal fun TrocarEmpregoConteudo(
    empregos: List<Emprego>,
    empregoAtivoId: Long?,
    onEmpregoSelecionado: (Emprego) -> Unit,
    onGerenciarEmpregos: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.config_trocar_emprego_ativo_2),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.config_toque_em_um_emprego_para_ativa),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (empregos.isEmpty()) {
            EstadoVazioEmpregos()
        } else {
            CartaoNeutro {
                Column(modifier = Modifier.fillMaxWidth()) {
                    empregos.forEachIndexed { indice, emprego ->
                        if (indice > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        val isAtivo = emprego.id == empregoAtivoId
                        EmpregoSelectionItem(
                            emprego = emprego,
                            isAtivo = isAtivo,
                            onClick = {
                                if (!isAtivo) onEmpregoSelecionado(emprego)
                                onDismiss()
                            }
                        )
                    }
                }
            }
        }

        BotaoSecundario(
            texto = stringResource(R.string.config_gerenciar_empregos),
            icone = IconesApp.Ajustes,
            onClick = {
                onDismiss()
                onGerenciarEmpregos()
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Estado vazio neutro: ícone e frase em tons de apoio, sem cor de marca. */
@Composable
private fun EstadoVazioEmpregos() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp)
    ) {
        Icon(
            imageVector = IconesApp.Empresa,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(40.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.config_nenhum_emprego_disponivel),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Linha de um emprego: logo, nome, subtítulo (razão social) e, no ativo, a pílula "Ativo". */
@Composable
private fun EmpregoSelectionItem(
    emprego: Emprego,
    isAtivo: Boolean,
    onClick: () -> Unit
) {
    val subtitulo = emprego.razaoSocial?.takeIf { it.isNotBlank() && it != emprego.nome }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick, role = Role.Button)
            .padding(horizontal = 12.dp, vertical = 14.dp)
    ) {
        LogoEmprego(emprego, atenuado = false)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = emprego.nome,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitulo != null) {
                Text(
                    text = subtitulo,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (isAtivo) EtiquetaAviso(stringResource(R.string.config_ativo))
    }
}
