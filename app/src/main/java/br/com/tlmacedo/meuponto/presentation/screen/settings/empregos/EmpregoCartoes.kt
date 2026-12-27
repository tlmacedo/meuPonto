// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/empregos/EmpregoCartoes.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.pluralStringResource
import br.com.tlmacedo.meuponto.presentation.components.CartaoDeGrupos
import br.com.tlmacedo.meuponto.presentation.components.DivisorDeGrupo
import br.com.tlmacedo.meuponto.presentation.components.GrupoRecolhivel
import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.presentation.components.BotaoMaisAcoes
import br.com.tlmacedo.meuponto.presentation.components.EtiquetaAcento
import br.com.tlmacedo.meuponto.presentation.components.CartaoNeutro
import br.com.tlmacedo.meuponto.presentation.components.ItemMenuAcao
import br.com.tlmacedo.meuponto.presentation.components.LocalImage
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import java.time.format.DateTimeFormatter
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/** Formato da data de início exibida na linha secundária do cartão. */
private val FormatoDataCartao: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

/**
 * Cartão neutro de um emprego ativo (sem arrastar): tocar abre a edição; o botão ⋮ abre o menu com
 * "Usar este emprego" (oculto no que já está em uso), "Editar" e "Arquivar".
 *
 * O verde (primary) fica só no botão "Novo emprego"; o emprego em uso é marcado pela etiqueta "Em uso"
 * em `acentoSecundario()` (60/30/10, ver DESIGN.md).
 */
@Composable
internal fun EmpregoCartao(
    emprego: Emprego,
    emUso: Boolean,
    onEditar: () -> Unit,
    onUsar: () -> Unit,
    onArquivar: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuAberto by rememberSaveable { mutableStateOf(false) }
    val rotuloEmUso = stringResource(R.string.config_em_uso)
    CartaoNeutro(modifier = modifier, atenuado = false) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                // O toque (Role.Button) cobre logo e textos; o ⋮ fica fora, com seu próprio alvo de 48dp.
                .clickable(role = Role.Button, onClickLabel = stringResource(R.string.config_editar, emprego.nome), onClick = onEditar)
                .semantics { if (emUso) stateDescription = rotuloEmUso }
                .padding(start = 12.dp, top = 14.dp, bottom = 14.dp)
        ) {
            LogoEmprego(emprego, atenuado = false)
            Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                NomeEEmpregoDesde(emprego, atenuado = false)
                if (emUso) {
                    Spacer(modifier = Modifier.size(6.dp))
                    EtiquetaEmUso()
                }
            }
        }
        BotaoMaisAcoes(nome = emprego.nome, aberto = menuAberto, onAbrir = { menuAberto = true }, onFechar = { menuAberto = false }) {
            if (!emUso) {
                ItemMenuAcao(stringResource(R.string.config_usar_este_emprego), IconesApp.UsarItem) { menuAberto = false; onUsar() }
            }
            ItemMenuAcao(stringResource(R.string.config_editar_2), IconesApp.Editar) { menuAberto = false; onEditar() }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ItemMenuAcao(stringResource(R.string.config_arquivar), IconesApp.Arquivar) { menuAberto = false; onArquivar() }
        }
    }
}

/** Grupo "Arquivados": um cartão neutro, como os dos empregos ativos, com uma linha por emprego. */
@Composable
internal fun GrupoEmpregosArquivados(
    empregos: List<Emprego>,
    expandido: Boolean,
    onAlternar: () -> Unit,
    onRestaurar: (Emprego) -> Unit,
    onExcluir: (Emprego) -> Unit,
    modifier: Modifier = Modifier
) {
    CartaoDeGrupos(modifier = modifier, entreCartoesNeutros = true) {
        GrupoRecolhivel(
            titulo = stringResource(R.string.config_arquivados),
            icone = IconesApp.Arquivar,
            expandido = expandido,
            onAlternar = onAlternar,
            resumo = pluralStringResource(R.plurals.config_empregos_arquivados, formaPlural(empregos.size), empregos.size),
            resumoQuandoAberto = true
        ) {
            empregos.forEachIndexed { indice, emprego ->
                // A chave mantém o estado do menu ⋮ preso ao emprego quando a lista muda.
                key(emprego.id) {
                    if (indice > 0) DivisorDeGrupo()
                    LinhaEmpregoArquivado(
                        emprego = emprego,
                        onRestaurar = { onRestaurar(emprego) },
                        onExcluir = { onExcluir(emprego) }
                    )
                }
            }
        }
    }
}

/**
 * Linha de um emprego arquivado: logo e texto apagados, sem toque no corpo.
 * O ⋮ oferece "Restaurar" e "Excluir" (este em cor de erro; a confirmação é do diálogo da tela).
 */
@Composable
private fun LinhaEmpregoArquivado(
    emprego: Emprego,
    onRestaurar: () -> Unit,
    onExcluir: () -> Unit
) {
    var menuAberto by rememberSaveable { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .padding(start = 16.dp, top = 14.dp, bottom = 14.dp)
        ) {
            LogoEmprego(emprego, atenuado = true)
            Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                NomeEEmpregoDesde(emprego, atenuado = true)
            }
        }
        BotaoMaisAcoes(nome = emprego.nome, aberto = menuAberto, onAbrir = { menuAberto = true }, onFechar = { menuAberto = false }) {
            ItemMenuAcao(stringResource(R.string.config_restaurar), IconesApp.Restaurar) { menuAberto = false; onRestaurar() }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ItemMenuAcao(stringResource(R.string.config_excluir), IconesApp.Lixeira, erro = true) { menuAberto = false; onExcluir() }
        }
    }
}

/** Nome (até 2 linhas) e linha secundária "desde dd/MM/aaaa" (o cargo não vem na lista sem mexer no domínio). */
@Composable
private fun NomeEEmpregoDesde(emprego: Emprego, atenuado: Boolean) {
    Text(
        text = emprego.nome,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = if (atenuado) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
    emprego.dataInicioTrabalho?.let { inicio ->
        Text(
            text = stringResource(R.string.config_desde, inicio.format(FormatoDataCartao)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Logo do emprego em círculo; sem logo, as iniciais do nome num círculo neutro. */
@Composable
internal fun LogoEmprego(emprego: Emprego, atenuado: Boolean) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .alpha(if (atenuado) 0.6f else 1f)
    ) {
        if (emprego.logo != null) {
            LocalImage(
                imagePath = emprego.logo,
                contentDescription = stringResource(R.string.config_logo_de, emprego.nome),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Text(
                text = iniciais(emprego.apelido ?: emprego.nome),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Até duas iniciais (primeira letra das duas primeiras palavras), em maiúsculas. */
internal fun iniciais(nome: String): String =
    nome.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2)
        .joinToString("") { it.first().uppercase() }

/** Etiqueta "Em uso" (ver [EtiquetaAcento]). */
@Composable
internal fun EtiquetaEmUso() = EtiquetaAcento(stringResource(R.string.config_em_uso))
