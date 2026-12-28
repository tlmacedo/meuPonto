package br.com.tlmacedo.meuponto.presentation.screen.settings.sobre

import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

/**
 * Tela "Sobre" do aplicativo.
 *
 * Exibe informações sobre o app, versão, desenvolvedor e contato.
 * A busca manual de atualização vive em Atualização de software (não aqui).
 *
 * @author Thiago
 * @since 1.0.0
 */
@Composable
fun SobreScreen(
    onNavigateBack: () -> Unit,
    onNavigateToAssinatura: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SobreViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val assuntoEmail = stringResource(R.string.config_assunto_contato)

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = stringResource(R.string.config_informacoes_do_app),
                subtitle = (uiState.empregoApelido ?: uiState.empregoNome)?.uppercase(),
                logo = uiState.empregoLogo,
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        modifier = modifier
    ) { padding ->
        SobreConteudo(
            versaoNome = BuildConfig.VERSION_NAME,
            versaoCodigo = BuildConfig.VERSION_CODE,
            onEnviarEmail = {
                val intent = Intent(Intent.ACTION_SENDTO).apply {
                    data = "mailto:tl.macedo@hotmail.com".toUri()
                    putExtra(Intent.EXTRA_SUBJECT, assuntoEmail)
                }
                context.startActivity(intent)
            },
            onAssinatura = onNavigateToAssinatura,
            modifier = Modifier.padding(padding)
        )
    }
}

/** Corpo da tela (sem Hilt), usado também pelas capturas de teste. */
@Composable
internal fun SobreConteudo(
    versaoNome: String,
    versaoCodigo: Int,
    onEnviarEmail: () -> Unit,
    onAssinatura: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        CabecalhoApp()

        // Um cartão com linhas finas (versão e build numa só linha, sem pílula duplicada).
        CartaoLinhas {
            LinhaCartao(icone = IconesApp.Codigo) {
                RotuloLinha(stringResource(R.string.config_versao_rotulo))
                ValorLinha(stringResource(R.string.config_versao_e_build, versaoNome, versaoCodigo))
            }
            DivisorLinha()
            DesenvolvidoPorLinha()
            DivisorLinha()
            LinhaCartao(icone = IconesApp.Email, onClick = onEnviarEmail, indicador = IconesApp.AbrirExterno) {
                RotuloLinha(stringResource(R.string.config_contato))
                ValorLinha("tl.macedo@hotmail.com")
                DetalheLinha(stringResource(R.string.config_toque_para_enviar_email))
            }
            DivisorLinha()
            LinhaCartao(icone = IconesApp.Sugestao, onClick = onAssinatura, indicador = IconesApp.Seguir) {
                RotuloLinha(stringResource(R.string.config_meuponto_premium))
                DetalheLinha(stringResource(R.string.config_comprar_assinatura))
            }
        }

        Spacer(Modifier.weight(1f))

        // Copyright
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text(
            text = stringResource(R.string.config_copyright),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = stringResource(R.string.config_direitos_reservados),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Cabeçalho neutro: ícone real do app, nome e frase (sem cartão colorido nem sombra). */
@Composable
private fun CabecalhoApp() {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.icone_meu_ponto),
                contentDescription = stringResource(R.string.config_icone_do_meu_ponto),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(80.dp)
                    .clip(MaterialTheme.shapes.large)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.config_meu_ponto),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.config_controle_e_registro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Linha "Desenvolvido por": nome do desenvolvedor + créditos das IAs que colaboraram. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DesenvolvidoPorLinha() {
    LinhaCartao(icone = IconesApp.Pessoa) {
        RotuloLinha(stringResource(R.string.config_desenvolvido_por))
        ValorLinha(stringResource(R.string.config_nome_desenvolvedor))
        Spacer(Modifier.height(8.dp))
        DetalheLinha(stringResource(R.string.config_com_apoio_de))
        // FlowRow: com fonte grande os créditos descem para a linha de baixo em vez de estourar.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CreditoIa(icone = R.drawable.ic_credit_claude, nome = stringResource(R.string.config_credito_claude))
            CreditoIa(icone = R.drawable.ic_credit_gpt, nome = stringResource(R.string.config_credito_gpt))
            CreditoIa(icone = R.drawable.ic_credit_cline, nome = stringResource(R.string.config_credito_cline))
        }
    }
}

@Composable
private fun CreditoIa(@DrawableRes icone: Int, nome: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            painter = painterResource(icone),
            contentDescription = nome,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = nome,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun RotuloLinha(texto: String) {
    Text(text = texto, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun ValorLinha(texto: String) {
    Text(text = texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun DetalheLinha(texto: String) {
    Text(text = texto, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
