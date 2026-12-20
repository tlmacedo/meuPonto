// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/empregos/ajustes/AjusteSaldoListaItens.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.ajustes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.usecase.ajuste.ListarAjustesUseCase
import br.com.tlmacedo.meuponto.presentation.components.BotaoMaisAcoes
import br.com.tlmacedo.meuponto.presentation.components.CartaoNeutro
import br.com.tlmacedo.meuponto.presentation.components.ItemMenuAcao
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.theme.saldoColor

/** Limite de reinícios automáticos exibidos já abertos; acima disso o grupo começa recolhido. */
internal const val LIMITE_GRUPO_ABERTO = 3

/** O ajuste é um zeramento gerado pelo app no fechamento de ciclo (inclui o tipo legado `ZERAR_BANCO`). */
internal fun AjusteSaldo.isReinicioAutomatico(): Boolean =
    tipo == TipoAjusteSaldo.ZERAR_BANCO_AUTOMATICO || tipo == TipoAjusteSaldo.ZERAR_BANCO

/**
 * Separa a lista em (ajustes feitos pelo usuário, reinícios automáticos), mantendo a ordem original de cada grupo.
 * Só muda a apresentação: nenhum ajuste é removido nem alterado.
 */
internal fun List<AjusteSaldo>.separarReiniciosAutomaticos(): Pair<List<AjusteSaldo>, List<AjusteSaldo>> =
    partition { !it.isReinicioAutomatico() }

@Composable
internal fun ResumoAjustesCard(
    resumo: ListarAjustesUseCase.ResumoAjustes,
    modifier: Modifier = Modifier,
) {
    CartaoNeutro(modifier = modifier) {
        Column(modifier = Modifier.weight(1f).padding(16.dp)) {
            Text(
                text = "Resumo",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = resumo.saldoTotal.formatado,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = saldoColor(resumo.saldoTotal.totalMinutos),
                    )
                    Text(
                        text = "saldo líquido",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        // O formatado já traz o sinal "+"; prefixar de novo mostrava "++".
                        text = resumo.totalCreditos.formatado,
                        style = MaterialTheme.typography.bodyMedium,
                        color = saldoColor(resumo.totalCreditos.totalMinutos),
                    )
                    Text(
                        text = resumo.totalDebitos.formatado,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

/** Cartão neutro de um ajuste feito pelo usuário, com o menu ⋮ (editar / excluir). */
@Composable
internal fun AjusteCard(
    ajuste: AjusteSaldo,
    onEditar: () -> Unit,
    onExcluir: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CartaoNeutro(modifier = modifier) {
        LinhaAjuste(ajuste = ajuste, onEditar = onEditar, onExcluir = onExcluir, modifier = Modifier.weight(1f))
    }
}

/**
 * Grupo "Reinícios automáticos": um único cartão com todos os zeramentos gerados pelo app no fechamento de ciclo,
 * em vez de itens soltos misturados aos ajustes do usuário. Recolhível: com mais de [LIMITE_GRUPO_ABERTO] itens
 * começa recolhido, e o cabeçalho mostra a quantidade.
 */
@Composable
internal fun GrupoReiniciosAutomaticos(
    reinicios: List<AjusteSaldo>,
    onEditar: (AjusteSaldo) -> Unit,
    onExcluir: (AjusteSaldo) -> Unit,
    modifier: Modifier = Modifier,
) {
    var aberto by rememberSaveable { mutableStateOf(reinicios.size <= LIMITE_GRUPO_ABERTO) }
    CartaoNeutro(modifier = modifier) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = if (aberto) "Recolher reinícios automáticos" else "Expandir reinícios automáticos",
                    ) { aberto = !aberto }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Icon(
                    imageVector = IconesApp.Reiniciar,
                    contentDescription = null,
                    tint = acentoSecundario(),
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Reinícios automáticos",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = if (reinicios.size == 1) "1 reinício gerado no fechamento de ciclo"
                        else "${reinicios.size} reinícios gerados no fechamento de ciclo",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (aberto) IconesApp.Recolher else IconesApp.Expandir,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
            if (aberto) {
                reinicios.forEach { ajuste ->
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(modifier = Modifier.fillMaxWidth()) {
                        LinhaAjuste(
                            ajuste = ajuste,
                            onEditar = { onEditar(ajuste) },
                            onExcluir = { onExcluir(ajuste) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

/** Conteúdo de um ajuste (título, data, justificativa) com o ⋮ à direita; usado no cartão e no grupo. */
@Composable
private fun LinhaAjuste(
    ajuste: AjusteSaldo,
    onEditar: () -> Unit,
    onExcluir: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuAberto by rememberSaveable(ajuste.id) { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 16.dp, top = 12.dp, bottom = 12.dp),
        ) {
            Text(
                text = ajuste.descricaoResumida,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = saldoColor(ajuste.minutos),
            )
            Text(
                text = ajuste.dataFormatada,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = ajuste.justificativa,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        BotaoMaisAcoes(
            nome = "ajuste de ${ajuste.dataFormatada}",
            aberto = menuAberto,
            onAbrir = { menuAberto = true },
            onFechar = { menuAberto = false },
        ) {
            ItemMenuAcao("Editar ajuste", IconesApp.Editar) {
                menuAberto = false
                onEditar()
            }
            ItemMenuAcao("Excluir ajuste", IconesApp.Lixeira, erro = true) {
                menuAberto = false
                onExcluir()
            }
        }
    }
}
