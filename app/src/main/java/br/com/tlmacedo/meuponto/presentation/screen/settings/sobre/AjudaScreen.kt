package br.com.tlmacedo.meuponto.presentation.screen.settings.sobre

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

/**
 * Tela de Ajuda e Suporte.
 *
 * Oferece canais de suporte, tutoriais e links para documentação.
 *
 * @author Thiago
 * @since 12.0.0
 */
@Composable
fun AjudaScreen(
    onNavigateBack: () -> Unit,
    onNavigateToGuiaRecursos: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SobreViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val assuntoEmail = stringResource(R.string.config_assunto_suporte)

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = stringResource(R.string.config_ajuda_e_suporte),
                subtitle = (uiState.empregoApelido ?: uiState.empregoNome)?.uppercase(),
                logo = uiState.empregoLogo,
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        modifier = modifier
    ) { padding ->
        AjudaConteudo(
            onEnviarEmail = {
                val intent = Intent(Intent.ACTION_SENDTO).apply {
                    data = "mailto:tl.macedo@hotmail.com".toUri()
                    putExtra(Intent.EXTRA_SUBJECT, assuntoEmail)
                }
                context.startActivity(intent)
            },
            onGuiaRecursos = onNavigateToGuiaRecursos,
            modifier = Modifier.padding(padding)
        )
    }
}

/** Corpo da tela (sem Hilt), usado também pelas capturas de teste. */
@Composable
internal fun AjudaConteudo(
    onEnviarEmail: () -> Unit,
    onGuiaRecursos: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(R.string.config_como_podemos_ajudar),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = stringResource(R.string.config_selecione_opcao_suporte),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Um cartão com duas seções.
        CartaoLinhas {
            CabecalhoSecao(icone = IconesApp.Ajuda, titulo = stringResource(R.string.config_canais_de_atendimento))
            DivisorLinha()
            ItemAjuda(
                icone = IconesApp.Email,
                titulo = stringResource(R.string.config_email_de_suporte),
                subtitulo = stringResource(R.string.config_envie_duvidas),
                indicador = IconesApp.AbrirExterno,
                onClick = onEnviarEmail
            )
            DivisorLinha()
            ItemAjuda(
                icone = IconesApp.Chamados,
                titulo = stringResource(R.string.config_perguntas_frequentes),
                subtitulo = stringResource(R.string.config_respostas_comuns),
                indicador = IconesApp.AbrirExterno,
                onClick = { /* Link para FAQ futuro (decisão do dono: manter sem ação por ora) */ }
            )
            DivisorLinha()
            CabecalhoSecao(icone = IconesApp.Iniciar, titulo = stringResource(R.string.config_recursos_e_aprendizado))
            DivisorLinha()
            // Navega dentro do app: seta de seguir, não o ícone de abrir externo.
            ItemAjuda(
                icone = IconesApp.Iniciar,
                titulo = stringResource(R.string.config_guia_de_recursos),
                subtitulo = stringResource(R.string.config_veja_como_usar),
                indicador = IconesApp.Seguir,
                onClick = onGuiaRecursos
            )
            DivisorLinha()
            ItemAjuda(
                icone = IconesApp.Documento,
                titulo = stringResource(R.string.config_manual_do_usuario),
                subtitulo = stringResource(R.string.config_documentacao_detalhada),
                indicador = IconesApp.AbrirExterno,
                onClick = { /* Link para manual futuro (decisão do dono: manter sem ação por ora) */ }
            )
        }
    }
}

/** Título de seção dentro do cartão: ícone no acento secundário e texto neutro. */
@Composable
private fun CabecalhoSecao(icone: ImageVector, titulo: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Icon(
            imageVector = icone,
            contentDescription = null,
            tint = acentoSecundario(),
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = titulo,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun ItemAjuda(
    icone: ImageVector,
    titulo: String,
    subtitulo: String,
    indicador: ImageVector,
    onClick: () -> Unit
) {
    LinhaCartao(icone = icone, onClick = onClick, indicador = indicador) {
        Text(text = titulo, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
        Text(
            text = subtitulo,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
