package br.com.tlmacedo.meuponto.presentation.screen.settings.design

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.LinhaSwitch
import br.com.tlmacedo.meuponto.presentation.components.RECUO_OPCAO_DEPENDENTE
import br.com.tlmacedo.meuponto.presentation.components.SwitchPadrao
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoSelecao
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext

/** Opções (em minutos) de "Notificar antes/depois" dos lembretes. 0 = desativado. */
internal val opcoesLembrete = listOf(0, 5, 10, 15, 20, 25, 30)

/** Início dos itens que dependem de um switch ligado: a margem da linha mais o degrau de opção dependente. */
private val RECUO_DO_DEPENDENTE = 16.dp + RECUO_OPCAO_DEPENDENTE

/** Cartão mestre "Notificações": cartão neutro com chave padrão (liga/desliga tudo). */
@Composable
internal fun CartaoMestreNotificacoes(
    habilitado: Boolean,
    onAlternar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CartaoNeutroPrivacidade(modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Icon(
                imageVector = IconesApp.Notificacoes,
                contentDescription = null,
                tint = acentoSecundario(),
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(text = stringResource(R.string.config_notificacoes), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = if (habilitado) stringResource(R.string.config_ativadas) else stringResource(R.string.config_desativadas),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            SwitchPadrao(checked = habilitado, onCheckedChange = { onAlternar() })
        }
    }
}

/**
 * Aviso de que o Android bloqueou as notificações do app. É só um aviso: cartão neutro com filete e ícone na
 * cor de warning do tema (nada de fundo vermelho); a ação é secundária (texto sublinhado).
 */
@Composable
internal fun AvisoNotificacoesDoSistema(
    titulo: String,
    mensagem: String,
    rotuloAcao: String,
    onAcao: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cor = MaterialTheme.appColors.warning
    CartaoNeutroPrivacidade(modifier) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(3.dp).fillMaxHeight().background(cor))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(16.dp),
            ) {
                Icon(
                    imageVector = IconesApp.Alerta,
                    contentDescription = null,
                    tint = cor,
                    modifier = Modifier.size(22.dp),
                )
                Column {
                    Text(text = titulo, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(text = mensagem, style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = rotuloAcao,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable(onClick = onAcao, role = Role.Button)
                            .padding(top = 12.dp),
                    )
                }
            }
        }
    }
}

/**
 * Linha de permissão/atalho: título e descrição à esquerda, valor em texto neutro e seta à direita.
 * [subitem] recua a linha sob o item pai (sem filete: a linha guia da seção já marca o grupo).
 */
@Composable
internal fun LinhaPermissaoNotificacoes(
    titulo: String,
    subtitulo: String,
    valor: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subitem: Boolean = false,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = if (subitem) RECUO_DO_DEPENDENTE else 16.dp, end = 16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 56.dp)
                .padding(vertical = 8.dp),
        ) {
            // Fonte grande: o valor desce para baixo do texto em vez de espremer o título palavra por palavra.
            val empilhar = LocalDensity.current.fontScale > 1.3f
            Column(modifier = Modifier.weight(1f)) {
                Text(text = titulo, style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = subtitulo,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (empilhar) {
                    Text(
                        text = valor,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (!empilhar) {
                Text(
                    text = valor,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = IconesApp.Avancar,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** Linha de switch com padding horizontal padrão do cartão. */
@Composable
internal fun LinhaSwitchNotificacoes(
    titulo: String,
    subtitulo: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    LinhaSwitch(
        titulo = titulo,
        subtitulo = subtitulo,
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

/** Animação padrão de abrir/fechar os campos que dependem de um item ligado. */
@Composable
internal fun SubitensAnimados(visivel: Boolean, conteudo: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visivel,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
    ) { conteudo() }
}

/** Seletor de minutos no padrão da família de campos: [CampoSelecao] que abre um menu de opções. */
@Composable
internal fun SeletorMinutosNotificacoes(
    rotulo: String,
    valor: Int,
    opcoes: List<Int>,
    rotuloDoValor: (Int) -> String,
    onAlterar: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var aberto by remember { mutableStateOf(false) }
    Box(modifier = modifier.fillMaxWidth()) {
        CampoSelecao(
            valorExibido = rotuloDoValor(valor),
            onClick = { aberto = true },
            rotulo = rotulo,
            modifier = Modifier.fillMaxWidth(),
        )
        DropdownMenu(expanded = aberto, onDismissRequest = { aberto = false }) {
            opcoes.forEach { opcao ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = rotuloDoValor(opcao),
                            fontWeight = if (opcao == valor) FontWeight.Bold else FontWeight.Normal,
                        )
                    },
                    onClick = {
                        aberto = false
                        onAlterar(opcao)
                    },
                )
            }
        }
    }
}

/** Lembrete: chave e, só com ela ligada, "Notificar antes/depois" empilhados e recuados sob o item. */
@Composable
internal fun LinhaLembreteNotificacoes(
    titulo: String,
    subtitulo: String,
    ativo: Boolean,
    minutosAntes: Int,
    minutosDepois: Int,
    onAtivoChange: (Boolean) -> Unit,
    onAntesChange: (Int) -> Unit,
    onDepoisChange: (Int) -> Unit,
) {
    // Os rótulos dos minutos são montados em lambdas não composable.
    val resources = LocalContext.current.resources
    Column {
        LinhaSwitchNotificacoes(titulo, subtitulo, ativo, onAtivoChange)
        SubitensAnimados(ativo) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(start = RECUO_DO_DEPENDENTE, end = 16.dp, bottom = 12.dp),
            ) {
                SeletorMinutosNotificacoes(
                    rotulo = stringResource(R.string.config_notificar_antes),
                    valor = minutosAntes,
                    opcoes = opcoesLembrete,
                    rotuloDoValor = { if (it == 0) resources.getString(R.string.config_desativado) else resources.getString(R.string.config_min_antes, it) },
                    onAlterar = onAntesChange,
                )
                SeletorMinutosNotificacoes(
                    rotulo = stringResource(R.string.config_notificar_depois),
                    valor = minutosDepois,
                    opcoes = opcoesLembrete,
                    rotuloDoValor = { if (it == 0) resources.getString(R.string.config_desativado) else resources.getString(R.string.config_min_depois, it) },
                    onAlterar = onDepoisChange,
                )
            }
        }
    }
}

/** Alerta de limite: chave e, só com ela ligada, "Alertar em" recuado sob o item. [opcoes] vêm de AntecedenciaNotificacao. */
@Composable
internal fun LinhaAlertaNotificacoes(
    titulo: String,
    subtitulo: String,
    ativo: Boolean,
    minutos: Int,
    opcoes: List<Pair<Int, String>>,
    onAtivoChange: (Boolean) -> Unit,
    onMinutosChange: (Int) -> Unit,
) {
    val resources = LocalContext.current.resources
    Column {
        LinhaSwitchNotificacoes(titulo, subtitulo, ativo, onAtivoChange)
        SubitensAnimados(ativo) {
            SeletorMinutosNotificacoes(
                rotulo = stringResource(R.string.config_alertar_em),
                valor = minutos,
                opcoes = opcoes.map { it.first },
                rotuloDoValor = { v -> opcoes.firstOrNull { it.first == v }?.second ?: resources.getString(R.string.config_no_horario) },
                onAlterar = onMinutosChange,
                modifier = Modifier.padding(start = RECUO_DO_DEPENDENTE, end = 16.dp, bottom = 12.dp),
            )
        }
    }
}
