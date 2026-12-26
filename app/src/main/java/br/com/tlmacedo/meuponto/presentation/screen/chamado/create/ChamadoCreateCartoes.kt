package br.com.tlmacedo.meuponto.presentation.screen.chamado.create

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoPackageResult
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import coil.compose.AsyncImage
import coil.request.ImageRequest

/** Limite de anexos por chamado (regra inalterada). */
internal const val MAX_ANEXOS = 5

/** Cartão neutro do formulário: fundo `surfaceContainerHigh`, borda fina, um assunto por cartão. */
@Composable
internal fun CartaoChamado(
    modifier: Modifier = Modifier,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = conteudo,
        )
    }
}

/** Título do cartão: ícone em Pergaminho (acento secundário) e texto em destaque. */
@Composable
internal fun TituloCartaoChamado(icone: ImageVector, texto: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.semantics { heading() },
    ) {
        Icon(icone, contentDescription = null, tint = acentoSecundario(), modifier = Modifier.size(22.dp))
        Text(text = texto, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }
}

/** Cartão "Anexos e Evidências": tiles neutros, remover sem cor de erro; limites (5 anexos, 25 MB) inalterados. */
@Composable
internal fun AnexosChamadoCard(
    anexos: List<Uri>,
    onAnexar: () -> Unit,
    onRemover: (Uri) -> Unit,
) {
    CartaoChamado {
        TituloCartaoChamado(IconesApp.Anexo, stringResource(R.string.chamado_anexos_evidencias))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            item {
                Surface(
                    onClick = onAnexar,
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.size(80.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(IconesApp.Anexo, contentDescription = stringResource(R.string.chamado_anexar), tint = acentoSecundario())
                    }
                }
            }
            items(anexos) { uri ->
                Box(modifier = Modifier.size(80.dp)) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current).data(uri).allowHardware(true).build(),
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(MaterialTheme.shapes.medium)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
                        contentScale = ContentScale.Crop,
                    )
                    // Botão de remover neutro (círculo de superfície com borda), sem errorContainer.
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(22.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button) { onRemover(uri) },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = IconesApp.Fechar,
                                contentDescription = stringResource(R.string.chamado_remover),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                }
            }
        }
        Text(
            text = stringResource(R.string.chamado_anexos_selecionados, anexos.size, MAX_ANEXOS),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Cartão neutro de sucesso. Com [pacote] (fluxo ZIP) mostra o nome do arquivo e as linhas Compartilhar, E-mail e
 * WhatsApp; sem pacote, só a mensagem. "Ver chamado" é secundário (o verde fica só na barra fixa).
 */
@Composable
internal fun SucessoChamadoCard(
    mensagem: String,
    pacote: ChamadoPackageResult?,
    onCompartilhar: () -> Unit,
    onEmail: () -> Unit,
    onWhatsApp: () -> Unit,
    onVerChamado: (() -> Unit)?,
) {
    CartaoChamado {
        TituloCartaoChamado(IconesApp.Verificado, stringResource(if (pacote != null) R.string.chamado_pacote_gerado else R.string.chamado_criado))
        Text(text = mensagem, style = MaterialTheme.typography.bodyMedium)
        if (pacote != null) {
            Text(
                text = pacote.fileName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LinhaAcaoChamado(IconesApp.Compartilhar, stringResource(R.string.chamado_compartilhar), onCompartilhar)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LinhaAcaoChamado(IconesApp.Email, stringResource(R.string.chamado_email), onEmail)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            // Decisão: o catálogo não tem ícone de WhatsApp; mantém o IconesApp.Chamados de antes.
            LinhaAcaoChamado(IconesApp.Chamados, "WhatsApp", onWhatsApp)
        }
        if (onVerChamado != null) {
            BotaoSecundario(texto = stringResource(R.string.chamado_ver), onClick = onVerChamado, modifier = Modifier.fillMaxWidth())
        }
    }
}

/** Linha fina clicável: ícone em Pergaminho, texto e seta à direita. */
@Composable
private fun LinhaAcaoChamado(icone: ImageVector, texto: String, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Icon(icone, contentDescription = null, tint = acentoSecundario(), modifier = Modifier.size(22.dp))
        Text(text = texto, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Icon(
            IconesApp.Avancar,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}
