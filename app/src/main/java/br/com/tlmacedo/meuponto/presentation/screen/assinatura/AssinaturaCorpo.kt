package br.com.tlmacedo.meuponto.presentation.screen.assinatura

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.assinatura.EstadoCompraAssinatura
import br.com.tlmacedo.meuponto.domain.model.assinatura.ProdutoAssinatura
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPrincipal
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

/** Cartão neutro padrão da tela; [destaque] troca a borda fina pela borda de acento do plano em destaque. */
@Composable
private fun CartaoNeutro(
    modifier: Modifier = Modifier,
    destaque: Boolean = false,
    conteudo: @Composable () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = if (destaque) {
            BorderStroke(2.dp, acentoSecundario())
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        },
        modifier = modifier.fillMaxWidth(),
        content = conteudo
    )
}

/**
 * Corpo sem Hilt nem Activity (testável por captura). Ordem: hero, Premium ativo, recursos, progresso/erro,
 * planos (um único [BotaoPrincipal]), restaurar compra e nota da Play.
 */
@Composable
internal fun AssinaturaCorpo(
    uiState: AssinaturaUiState,
    comprarHabilitado: Boolean,
    onComprar: (ProdutoAssinatura) -> Unit,
    onRestaurar: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Plano principal: o primeiro com destaque; sem nenhum destaque, o primeiro da lista (decisão do RESUMO).
    val principal = uiState.produtos.firstOrNull { it.destaque } ?: uiState.produtos.firstOrNull()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        PremiumHero()

        if (uiState.isPremiumAtivo) PremiumAtivoCard()

        BeneficiosPremium()

        when (val estado = uiState.estadoCompra) {
            EstadoCompraAssinatura.Carregando,
            EstadoCompraAssinatura.Comprando,
            EstadoCompraAssinatura.Restaurando -> {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    CircularProgressIndicator()
                }
            }

            is EstadoCompraAssinatura.Erro -> ErroCompraCard(estado.mensagem)
            else -> Unit
        }

        uiState.produtos.forEach { produto ->
            PlanoCard(
                produto = produto,
                principal = produto == principal,
                enabled = comprarHabilitado,
                onComprar = { onComprar(produto) }
            )
        }

        BotaoSecundario(
            texto = stringResource(R.string.assinatura_restaurar_compra),
            icone = IconesApp.Restaurar,
            onClick = onRestaurar,
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = stringResource(R.string.assinatura_nota_play),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun IconeAcento(icone: ImageVector, tamanho: Int = 24) {
    Icon(
        imageVector = icone,
        contentDescription = null,
        tint = acentoSecundario(),
        modifier = Modifier.size(tamanho.dp)
    )
}

@Composable
private fun PremiumHero() {
    CartaoNeutro {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconeAcento(IconesApp.Sugestao, 32)
            Text(
                text = stringResource(R.string.assinatura_desbloqueie),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.assinatura_chamada),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PremiumAtivoCard() {
    CartaoNeutro {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconeAcento(IconesApp.UsarItem)
            Column {
                Text(text = stringResource(R.string.assinatura_premium_ativo), fontWeight = FontWeight.Bold)
                Text(
                    text = stringResource(R.string.assinatura_ja_liberados),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Recursos inclusos: um só cartão, uma linha por benefício separada por divisor fino. */
@Composable
private fun BeneficiosPremium() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(R.string.assinatura_recursos_inclusos),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        CartaoNeutro {
            Column {
                BeneficioItem(stringResource(R.string.assinatura_ocr), stringResource(R.string.assinatura_ocr_desc), IconesApp.Imagem)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                BeneficioItem(stringResource(R.string.assinatura_backup), stringResource(R.string.assinatura_backup_desc), IconesApp.BackupNuvem)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                BeneficioItem(stringResource(R.string.assinatura_relatorios), stringResource(R.string.assinatura_relatorios_desc), IconesApp.Documento)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                BeneficioItem(stringResource(R.string.assinatura_auditoria), stringResource(R.string.assinatura_auditoria_desc), IconesApp.Seguranca)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                BeneficioItem(stringResource(R.string.assinatura_temas), stringResource(R.string.assinatura_temas_desc), IconesApp.Sugestao)
            }
        }
    }
}

@Composable
private fun BeneficioItem(titulo: String, descricao: String, icone: ImageVector) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        IconeAcento(icone)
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

/** Erro de compra em cartão neutro: só o ícone usa a cor de erro; o texto segue legível em `onSurface`. */
@Composable
private fun ErroCompraCard(mensagem: String) {
    CartaoNeutro {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = IconesApp.Erro,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(24.dp)
            )
            Text(text = mensagem, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/**
 * Cartão de plano com os dados reais do Play. O plano [principal] ganha borda de acento e o único botão
 * preenchido; os demais usam o botão secundário neutro.
 */
@Composable
private fun PlanoCard(
    produto: ProdutoAssinatura,
    principal: Boolean,
    enabled: Boolean,
    onComprar: () -> Unit
) {
    CartaoNeutro(destaque = produto.destaque) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(produto.periodo.rotuloRes()),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = produto.descricao.ifBlank { produto.titulo },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (produto.destaque) SeloMelhorValor()
            }

            Text(
                text = produto.precoFormatado,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            val periodo = stringResource(produto.periodo.rotuloRes())
            val texto = stringResource(R.string.assinatura_assinar, periodo.lowercase())
            if (principal) {
                BotaoPrincipal(
                    texto = texto,
                    icone = IconesApp.Desbloqueado,
                    enabled = enabled,
                    onClick = onComprar,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                BotaoSecundario(
                    texto = texto,
                    icone = IconesApp.Desbloqueado,
                    enabled = enabled,
                    onClick = onComprar,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/** Selo neutro "Melhor valor" (borda fina, ícone em acento secundário). */
@Composable
private fun SeloMelhorValor() {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconeAcento(IconesApp.Sugestao, 14)
            Text(stringResource(R.string.assinatura_melhor_valor), style = MaterialTheme.typography.labelSmall)
        }
    }
}
