package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import androidx.compose.ui.res.pluralStringResource
import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/** Degrau extra de recuo para a opção que depende de outra (ex.: formato do NSR sob "Habilitar NSR"). */
val RECUO_OPCAO_DEPENDENTE = 12.dp

/**
 * Seção recolhível de formulário (padrão único do app; antes Editar Emprego e Editar Versão tinham cada uma a sua).
 *
 * Segue o DESIGN.md: ícone Phosphor ([IconesApp]) em `acentoSecundario()` (Pergaminho no Escuro 1), sem verde
 * decorativo (regra 60/30/10); seta neutra de 20dp; com a seção fechada mostra o [subtitulo] como resumo. Não há
 * salvar por seção: o salvar é um só por tela (`BarraSalvar`); com [alteracoesPendentes] > 0 o cabeçalho mostra
 * "• N alterações", aberta ou fechada. O conteúdo aberto usa [SubitensComLinhaGuia], o ponto único de recuo e
 * linha guia dos grupos recolhíveis (recuo até o início do título; reduzido com fonte grande, 1,3× ou mais); opção
 * dependente de outra ganha mais [RECUO_OPCAO_DEPENDENTE].
 */
@Composable
fun SecaoFormulario(
    titulo: String,
    icone: ImageVector,
    expandida: Boolean,
    onAlternar: () -> Unit,
    modifier: Modifier = Modifier,
    subtitulo: String? = null,
    alteracoesPendentes: Int = 0,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onAlternar),
            ) {
                Icon(icone, contentDescription = null, tint = acentoSecundario(), modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (!expandida && !subtitulo.isNullOrBlank()) {
                        Text(
                            text = subtitulo,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (alteracoesPendentes > 0) {
                        // Padrão de salvar (C-92): visível com a seção aberta ou fechada; o salvar é um só, na barra.
                        // Fica sob o título (não ao lado) para não espremer o nome da seção com fonte grande.
                        Text(
                            text = pluralStringResource(
                        R.plurals.comp_secao_alteracoes, formaPlural(alteracoesPendentes), alteracoesPendentes
                    ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Icon(
                    imageVector = if (expandida) IconesApp.Recolher else IconesApp.Expandir,
                    contentDescription = if (expandida) stringResource(R.string.comp_recolher) else stringResource(R.string.comp_expandir),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            AnimatedVisibility(
                visible = expandida,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column {
                    Spacer(modifier = Modifier.height(16.dp))
                    SubitensComLinhaGuia(conteudo = conteudo)
                }
            }
        }
    }
}
