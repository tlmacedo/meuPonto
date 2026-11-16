package br.com.tlmacedo.meuponto.presentation.screen.assinatura

import android.app.Activity
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.tlmacedo.meuponto.domain.model.assinatura.EstadoCompraAssinatura
import br.com.tlmacedo.meuponto.domain.model.assinatura.ProdutoAssinatura
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.rememberEmpregoAtivoBarra
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedIconTile
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedSectionSurface

/**
 * Paywall completo para assinatura premium.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssinaturaScreen(
    onNavigateBack: () -> Unit,
    viewModel: AssinaturaViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val activity = context as? Activity

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                logo = rememberEmpregoAtivoBarra().logo,
                title = "MeuPonto Premium",
                subtitle = "RECURSOS AVANÇADOS",
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            PremiumHero()

            if (uiState.isPremiumAtivo) {
                PremiumAtivoCard()
            }

            BeneficiosPremium()

            when (val estado = uiState.estadoCompra) {
                EstadoCompraAssinatura.Carregando,
                EstadoCompraAssinatura.Comprando,
                EstadoCompraAssinatura.Restaurando -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                is EstadoCompraAssinatura.Erro -> {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = estado.mensagem,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }

                else -> Unit
            }

            uiState.produtos.forEach { produto ->
                PlanoCard(
                    produto = produto,
                    enabled = activity != null && !uiState.isPremiumAtivo,
                    onComprar = {
                        activity?.let {
                            viewModel.onAction(AssinaturaAction.Comprar(it, produto))
                        }
                    }
                )
            }

            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                onClick = { viewModel.onAction(AssinaturaAction.Restaurar) }
            ) {
                Icon(Icons.Default.Restore, contentDescription = null)
                Spacer(modifier = Modifier.padding(4.dp))
                Text("Restaurar compra")
            }

            Text(
                text = "A assinatura será processada pela Google Play. Você pode cancelar ou gerenciar sua assinatura pela sua conta Google.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PremiumHero() {
    ThemedSectionSurface(modifier = Modifier.fillMaxWidth(), selected = true) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ThemedIconTile(icon = Icons.Default.AutoAwesome, size = 56.dp, iconSize = 28.dp)

            Text(
                text = "Desbloqueie o controle completo do seu ponto",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "OCR, relatórios, backup, temas premium, auditoria e recursos avançados para fechar o mês sem susto.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun PremiumAtivoCard() {
    ThemedSectionSurface(
        modifier = Modifier.fillMaxWidth(),
        selected = true,
        accentColor = MaterialTheme.colorScheme.tertiary
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.CheckCircle, contentDescription = null)
            Column {
                Text(
                    text = "Premium ativo",
                    fontWeight = FontWeight.Bold
                )
                Text("Seus recursos premium já estão liberados.")
            }
        }
    }
}

@Composable
private fun BeneficiosPremium() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Recursos inclusos",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        BeneficioItem(
            "OCR de comprovante",
            "Crie e valide pontos a partir da imagem.",
            Icons.Default.Image
        )
        BeneficioItem("Backup em nuvem", "Proteja dados e comprovantes.", Icons.Default.CloudSync)
        BeneficioItem(
            "Relatórios PDF/CSV",
            "Exporte espelho de ponto e banco de horas.",
            Icons.Default.Description
        )
        BeneficioItem(
            "Auditoria avançada",
            "Histórico de alterações e evidências.",
            Icons.Default.Security
        )
        BeneficioItem(
            "Temas premium",
            "Visual moderno, escuro premium e darkula.",
            Icons.Default.AutoAwesome
        )
    }
}

@Composable
private fun BeneficioItem(
    titulo: String,
    descricao: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        ThemedIconTile(icon = icon, size = 42.dp, iconSize = 21.dp)

        Column {
            Text(titulo, fontWeight = FontWeight.SemiBold)
            Text(
                descricao,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PlanoCard(
    produto: ProdutoAssinatura,
    enabled: Boolean,
    onComprar: () -> Unit
) {
    val shape = RoundedCornerShape(28.dp)

    ThemedSectionSurface(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (produto.destaque) {
                    Modifier.border(
                        width = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = shape
                    )
                } else {
                    Modifier
                }
            ),
        selected = produto.destaque
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = produto.periodo.label,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = produto.descricao.ifBlank { produto.titulo },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (produto.destaque) {
                    AssistChip(
                        onClick = {},
                        label = { Text("Melhor valor") },
                        leadingIcon = {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        }
                    )
                }
            }

            Text(
                text = produto.precoFormatado,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            Button(
                modifier = Modifier.fillMaxWidth(),
                enabled = enabled,
                onClick = onComprar
            ) {
                Icon(Icons.Default.LockOpen, contentDescription = null)
                Spacer(modifier = Modifier.padding(4.dp))
                Text("Assinar ${produto.periodo.label.lowercase()}")
            }
        }
    }
}
