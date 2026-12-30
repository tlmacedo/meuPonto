package br.com.tlmacedo.meuponto.presentation.screen.chamado.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPrincipal
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.screen.chamado.icone
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.theme.warningContainerColor
import java.time.format.DateTimeFormatter

/**
 * Cabeçalho do chamado em cartão neutro: identificador, métrica, título, status (ícone + texto, sem cor)
 * e data de abertura. O rótulo de envio não aparece aqui (já fica em "Envio automático").
 */
@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.itemCabecalhoChamado(
    chamado: Chamado,
    dateFormatter: DateTimeFormatter
) {
    item {
        CartaoLeitura {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = chamado.identificador,
                    style = MaterialTheme.typography.labelMedium,
                    color = acentoSecundario(),
                    fontWeight = FontWeight.Bold
                )
                ChamadoMetricasIndicator(chamado = chamado)
            }

            Text(
                text = chamado.titulo,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = chamado.status.icone(),
                    contentDescription = null,
                    tint = acentoSecundario(),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(chamado.status.rotuloRes()),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = stringResource(R.string.chamado_aberto_em, chamado.criadoEm.format(dateFormatter)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Cartão de validação da correção (status AGUARDANDO_VALIDACAO_USUARIO). "Resolvido" é o único verde;
 * versão bloqueada aparece numa faixa âmbar (warning) e "Aguarde" fica desabilitado. Regras inalteradas.
 */
internal fun LazyListScope.itemValidacaoChamado(
    chamado: Chamado,
    importState: ChamadoImportState,
    fechamentoBloqueadoPorVersao: Boolean,
    descricaoVersaoMinimaSolucao: String?,
    versaoAtualInstalada: Int,
    onFecharChamadoResolvido: () -> Unit,
    onMarcarNaoResolveu: () -> Unit
) {
    if (chamado.status == StatusChamado.AGUARDANDO_VALIDACAO_USUARIO) {
        item {
            CartaoLeitura {
                if (fechamentoBloqueadoPorVersao) {
                    FaixaVersaoBloqueada(descricaoVersaoMinimaSolucao, versaoAtualInstalada)
                } else {
                    TituloCartao(IconesApp.UsarItem, stringResource(R.string.chamado_solucao_instalada))
                    Text(
                        text = stringResource(R.string.chamado_solucao_instrucao),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val resolvido: @Composable (Modifier) -> Unit = { mod ->
                    if (fechamentoBloqueadoPorVersao) {
                        BotaoSecundario(
                            texto = stringResource(R.string.chamado_aguarde),
                            onClick = onFecharChamadoResolvido,
                            enabled = false,
                            icone = IconesApp.UsarItem,
                            modifier = mod
                        )
                    } else {
                        BotaoPrincipal(
                            texto = stringResource(R.string.chamado_resolvido),
                            onClick = onFecharChamadoResolvido,
                            enabled = !importState.processando,
                            icone = IconesApp.UsarItem,
                            modifier = mod
                        )
                    }
                }
                val naoResolveu: @Composable (Modifier) -> Unit = { mod ->
                    BotaoSecundario(
                        texto = stringResource(R.string.chamado_nao_resolveu),
                        onClick = onMarcarNaoResolveu,
                        enabled = !importState.processando,
                        icone = IconesApp.Fechar,
                        modifier = mod
                    )
                }
                // Fonte grande: botões empilhados para o texto não ser cortado a 360dp.
                if (LocalDensity.current.fontScale > 1.3f) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        resolvido(Modifier.fillMaxWidth())
                        naoResolveu(Modifier.fillMaxWidth())
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        resolvido(Modifier.weight(1f))
                        naoResolveu(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/** Faixa âmbar (warning, nunca verde) do aviso de versão que ainda não contém a correção. */
@Composable
private fun FaixaVersaoBloqueada(descricaoVersaoMinimaSolucao: String?, versaoAtualInstalada: Int) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = warningContainerColor(),
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(IconesApp.Alerta, contentDescription = null, tint = MaterialTheme.appColors.warning, modifier = Modifier.size(20.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.chamado_atualizacao_necessaria),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(
                        R.string.chamado_versao_prevista,
                        descricaoVersaoMinimaSolucao ?: stringResource(R.string.chamado_versao_informada),
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = stringResource(R.string.chamado_versao_instalada, versaoAtualInstalada),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}
