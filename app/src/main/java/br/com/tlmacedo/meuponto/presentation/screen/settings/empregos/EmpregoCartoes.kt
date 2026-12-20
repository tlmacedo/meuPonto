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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.MenuDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.presentation.components.LocalImage
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import java.time.format.DateTimeFormatter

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
    CartaoBase(modifier = modifier, atenuado = false) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                // O toque (Role.Button) cobre logo e textos; o ⋮ fica fora, com seu próprio alvo de 48dp.
                .clickable(role = Role.Button, onClickLabel = "Editar ${emprego.nome}", onClick = onEditar)
                .semantics { if (emUso) stateDescription = "Em uso" }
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
                ItemMenu("Usar este emprego", IconesApp.UsarItem) { menuAberto = false; onUsar() }
            }
            ItemMenu("Editar", IconesApp.Editar) { menuAberto = false; onEditar() }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ItemMenu("Arquivar", IconesApp.Arquivar) { menuAberto = false; onArquivar() }
        }
    }
}

/**
 * Cartão de um emprego arquivado: mesmo estilo neutro, texto mais apagado, sem toque no corpo.
 * O ⋮ oferece "Restaurar" e "Excluir" (este em cor de erro; a confirmação é do diálogo da tela).
 */
@Composable
internal fun EmpregoArquivadoCartao(
    emprego: Emprego,
    onRestaurar: () -> Unit,
    onExcluir: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuAberto by rememberSaveable { mutableStateOf(false) }
    CartaoBase(modifier = modifier, atenuado = true) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp, top = 14.dp, bottom = 14.dp)
        ) {
            LogoEmprego(emprego, atenuado = true)
            Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                NomeEEmpregoDesde(emprego, atenuado = true)
            }
        }
        BotaoMaisAcoes(nome = emprego.nome, aberto = menuAberto, onAbrir = { menuAberto = true }, onFechar = { menuAberto = false }) {
            ItemMenu("Restaurar", IconesApp.Restaurar) { menuAberto = false; onRestaurar() }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ItemMenu("Excluir", IconesApp.Lixeira, erro = true) { menuAberto = false; onExcluir() }
        }
    }
}

/** Superfície comum: fundo `surfaceContainerHigh`, borda 1dp `outlineVariant`, forma `large`. */
@Composable
private fun CartaoBase(
    modifier: Modifier,
    atenuado: Boolean,
    conteudo: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth().alpha(if (atenuado) 0.85f else 1f)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, content = conteudo)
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
            text = "desde ${inicio.format(FormatoDataCartao)}",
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
                contentDescription = "Logo de ${emprego.nome}",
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

/** Etiqueta "Em uso": texto e borda em `acentoSecundario()`, sem fundo preenchido. */
@Composable
internal fun EtiquetaEmUso() {
    val cor = acentoSecundario()
    Surface(
        shape = CircleShape,
        color = androidx.compose.ui.graphics.Color.Transparent,
        border = BorderStroke(1.dp, cor)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)) {
            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(cor))
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = "Em uso", style = MaterialTheme.typography.labelMedium, color = cor)
        }
    }
}

/** Botão ⋮ (alvo de 48dp) com o menu suspenso do cartão. */
@Composable
private fun BotaoMaisAcoes(
    nome: String,
    aberto: Boolean,
    onAbrir: () -> Unit,
    onFechar: () -> Unit,
    itens: @Composable () -> Unit
) {
    Box {
        IconButton(onClick = onAbrir, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(
                imageVector = IconesApp.MaisAcoes,
                contentDescription = "Mais ações de $nome",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
        DropdownMenu(expanded = aberto, onDismissRequest = onFechar) { itens() }
    }
}

/** Item do menu ⋮: ícone neutro (`onSurfaceVariant`); `erro` usa a cor de erro (ação destrutiva). */
@Composable
private fun ItemMenu(texto: String, icone: ImageVector, erro: Boolean = false, onClick: () -> Unit) {
    val cor = if (erro) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    val corIcone = if (erro) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
    DropdownMenuItem(
        text = { Text(texto, color = cor) },
        leadingIcon = { Icon(icone, contentDescription = null, tint = corIcone, modifier = Modifier.size(20.dp)) },
        onClick = onClick,
        colors = MenuDefaults.itemColors(textColor = cor, leadingIconColor = corIcone)
    )
}
