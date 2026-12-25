package br.com.tlmacedo.meuponto.presentation.screen.settings.update

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.components.CartaoNeutro
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPrincipal
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.startup.ManualUpdateCheckUiState
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Acima desta escala de fonte as linhas rótulo/valor empilham em coluna (360dp). */
private const val LIMITE_FONTE = 1.3f

/**
 * Conteúdo da tela de atualização de software, sem Hilt nem ViewModel (capturável pelo Roborazzi).
 *
 * [verificacao] traz o que será mostrado em "Última verificação" (sessão atual ou valor persistido); o estado
 * "verificando" vem de [procurando]. Regra preservada: há atualização quando o build detectado é maior que o
 * [buildInstalado]; nesse caso o cartão inteiro é clicável e o verde passa a ser "Atualizar agora" (o botão de
 * procurar vira secundário). Sem atualização, "Procurar atualizações" é o botão principal.
 */
@Composable
internal fun AtualizacaoSoftwareConteudo(
    versaoInstalada: String,
    buildInstalado: Int,
    verificacao: ManualUpdateCheckUiState,
    procurando: Boolean,
    onProcurar: () -> Unit,
    onAbrirLoja: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val houveVerificacao = !verificacao.sourceLabel.isNullOrBlank() ||
        verificacao.checkedVersionCode != null || verificacao.checkedAtMillis != null
    val codigo = verificacao.checkedVersionCode
    val atualizacaoDisponivel = codigo != null && codigo > buildInstalado

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CartaoVersaoInstalada(versaoInstalada, buildInstalado)
            if (houveVerificacao) {
                CartaoUltimaVerificacao(
                    verificacao = verificacao,
                    atualizacaoDisponivel = atualizacaoDisponivel,
                    onAbrirLoja = onAbrirLoja,
                )
            }
        }
        BarraProcurar(
            atualizacaoDisponivel = atualizacaoDisponivel,
            procurando = procurando,
            onProcurar = onProcurar,
        )
    }
}

/** Versão instalada em cartão neutro, com o ícone do app em Pergaminho. */
@Composable
private fun CartaoVersaoInstalada(versao: String, build: Int) {
    CartaoNeutro {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(IconesApp.App, contentDescription = null, tint = acentoSecundario(), modifier = Modifier.size(32.dp))
            Text(stringResource(R.string.config_meu_ponto), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = stringResource(R.string.config_versao, versao),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.config_build, build),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** "Última verificação": linhas finas rótulo/valor; com atualização, o cartão todo abre a loja. */
@Composable
private fun CartaoUltimaVerificacao(
    verificacao: ManualUpdateCheckUiState,
    atualizacaoDisponivel: Boolean,
    onAbrirLoja: () -> Unit,
) {
    val codigo = verificacao.checkedVersionCode
    val versaoDetectada = if (codigo != null) {
        val nome = verificacao.checkedVersionName?.takeIf { it.isNotBlank() }
            ?: stringResource(R.string.config_versao_codigo, codigo)
        stringResource(R.string.config_nome_e_build, nome, codigo)
    } else stringResource(R.string.config_nao_informada)
    val verificadoEm = verificacao.checkedAtMillis?.let {
        SimpleDateFormat("dd/MM/yyyy 'às' HH:mm", Locale.getDefault()).format(Date(it))
    } ?: stringResource(R.string.config_nao_informado)

    CartaoNeutro(onClick = if (atualizacaoDisponivel) onAbrirLoja else null) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(IconesApp.Historico, contentDescription = null, tint = acentoSecundario(), modifier = Modifier.size(22.dp))
                Text(
                    text = stringResource(R.string.config_ultima_verificacao),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LinhaFina(stringResource(R.string.config_data), verificadoEm)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LinhaFina(stringResource(R.string.config_fonte), verificacao.sourceLabel ?: stringResource(R.string.config_nao_informada))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            // Status por ícone + texto (sem cor): seta de atualização ao lado da versão detectada.
            LinhaFina(stringResource(R.string.config_versao_detectada), versaoDetectada, icone = if (atualizacaoDisponivel) IconesApp.Atualizacao else null)
            if (atualizacaoDisponivel) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(IconesApp.Informacao, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    Text(
                        text = stringResource(R.string.config_toque_para_abrir_a_loja),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                BotaoPrincipal(
                    texto = stringResource(R.string.config_atualizar_agora),
                    onClick = onAbrirLoja,
                    icone = IconesApp.AbrirExterno,
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                )
            }
        }
    }
}

/** Linha fina rótulo/valor; com fonte grande o valor desce para baixo do rótulo (nunca letra por letra). */
@Composable
private fun LinhaFina(rotulo: String, valor: String, icone: androidx.compose.ui.graphics.vector.ImageVector? = null) {
    val corRotulo = MaterialTheme.colorScheme.onSurfaceVariant
    val valorUi: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (icone != null) Icon(icone, contentDescription = null, tint = acentoSecundario(), modifier = Modifier.size(16.dp))
            Text(valor, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
        }
    }
    if (LocalDensity.current.fontScale > LIMITE_FONTE) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(rotulo, style = MaterialTheme.typography.bodyMedium, color = corRotulo)
            valorUi()
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(rotulo, style = MaterialTheme.typography.bodyMedium, color = corRotulo)
            valorUi()
        }
    }
}

/**
 * Barra de ação do rodapé (mesmo visual da barra de salvar): sem atualização, "Procurar atualizações" é o
 * principal; com atualização ele vira secundário. Verificando: secundário desabilitado com indicador de progresso.
 */
@Composable
private fun BarraProcurar(atualizacaoDisponivel: Boolean, procurando: Boolean, onProcurar: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        val modificador = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
        when {
            procurando -> FilledTonalButton(
                onClick = {},
                enabled = false,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = modificador.defaultMinSize(minHeight = 48.dp),
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 3.dp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            atualizacaoDisponivel -> BotaoSecundario(
                texto = stringResource(R.string.config_procurar_atualizacoes), onClick = onProcurar,
                icone = IconesApp.GirarDireita, modifier = modificador,
            )
            else -> BotaoPrincipal(
                texto = stringResource(R.string.config_procurar_atualizacoes), onClick = onProcurar,
                icone = IconesApp.GirarDireita, modifier = modificador,
            )
        }
    }
}
