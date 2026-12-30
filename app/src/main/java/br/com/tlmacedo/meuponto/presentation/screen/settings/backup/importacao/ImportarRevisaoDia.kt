package br.com.tlmacedo.meuponto.presentation.screen.settings.backup.importacao

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.importacao.DiaImportacaoAssistidaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.PendenciaImportacaoAssistidaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.StatusPendenciaImportacaoAssistida
import br.com.tlmacedo.meuponto.domain.model.importacao.TipoPendenciaImportacaoAssistida
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import java.time.format.DateTimeFormatter

@Composable
internal fun DiaRevisaoCard(
    dia: DiaImportacaoAssistidaPontoFacil,
    onAbrirPendencia: (java.time.LocalDate, String) -> Unit,
    destaquePendencia: Boolean,
) {
    val recursos = LocalContext.current.resources
    val fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy", PT_BR_LOCALE)
    val abertas = dia.pendencias.count { it.status == StatusPendenciaImportacaoAssistida.ABERTA }
    CartaoNeutroColuna(faixaAviso = destaquePendencia) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        dia.data.format(fmt),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    StatusChipImportacao(
                        texto = descreverStatusDia(dia),
                        destaque = destaquePendencia,
                    )
                }
                if (abertas > 0) {
                    // Contador neutro (sem cor de erro): só texto.
                    Text(
                        pluralStringResource(R.plurals.importar_abertas, formaPlural(abertas), abertas),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (dia.batidasArquivo.isNotEmpty()) {
                Text(
                    stringResource(R.string.importar_batidas_do_arquivo, dia.batidasArquivo.joinToString(" • ")),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (
                dia.pontosExistentesApp.isNotEmpty() ||
                dia.ausenciasExistentesApp.isNotEmpty()
            ) {
                DadosAtuaisAppCard(
                    pontos = dia.pontosExistentesApp,
                    ausencias = dia.ausenciasExistentesApp,
                )
            }
            if (dia.pendencias.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                dia.pendenciasOrdenadas.forEach { pendencia ->
                    LinhaPendencia(
                        pendencia = pendencia,
                        onAbrir = { onAbrirPendencia(dia.data, pendencia.id) },
                    )
                }
            }
            if (dia.previa.batidasParaImportar.isNotEmpty() || dia.previa.ausenciasParaCriar.isNotEmpty() || dia.previa.eventosBancoParaCriar.isNotEmpty() || dia.previa.anotacoesParaCriar.isNotEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            stringResource(R.string.importar_previa_do_que_sera_aplicado),
                            style = MaterialTheme.typography.labelLarge
                        )
                        if (dia.previa.batidasParaImportar.isNotEmpty()) {
                            Text(
                                stringResource(
                                    R.string.importar_batidas,
                                    dia.previa.batidasParaImportar.joinToString(" • "),
                                ),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (dia.previa.ausenciasParaCriar.isNotEmpty()) {
                            Text(
                                stringResource(
                                    R.string.importar_ausencias,
                                    dia.previa.ausenciasParaCriar.joinToString(" | ") {
                                        formatarPreviaAusencia(it, recursos)
                                    },
                                ),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        if (dia.previa.eventosBancoParaCriar.isNotEmpty()) {
                            Text(
                                stringResource(
                                    R.string.importar_eventos_de_banco_2,
                                    dia.previa.eventosBancoParaCriar.joinToString(" | ") {
                                        formatarPreviaEventoBanco(it)
                                    },
                                ),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        if (dia.previa.anotacoesParaCriar.isNotEmpty()) {
                            Text(
                                stringResource(
                                    R.string.importar_anotacoes_2,
                                    dia.previa.anotacoesParaCriar.joinToString(" | ") { it.titulo.ifBlank { it.descricao } },
                                ),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
    }
}

/**
 * Exibe os dados já cadastrados no aplicativo para apoiar a decisão do
 * usuário durante a revisão da importação.
 *
 * A seção é apenas informativa: não altera as regras de conflito nem os
 * objetos que serão persistidos.
 */
@Composable
internal fun DadosAtuaisAppCard(
    pontos: List<Ponto>,
    ausencias: List<Ausencia>,
) {
    val recursos = LocalContext.current.resources
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.importar_dados_atuais_no_app),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )

            if (pontos.isNotEmpty()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = pluralStringResource(R.plurals.importar_registros_de_ponto, formaPlural(pontos.size), pontos.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    pontos
                        .sortedBy { it.dataHora }
                        .forEach { ponto ->
                            Text(
                                text = formatarPontoExistente(ponto, recursos),
                                style = MaterialTheme.typography.bodySmall,
                                color =
                                    MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                }
            }

            if (pontos.isNotEmpty() && ausencias.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            if (ausencias.isNotEmpty()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = pluralStringResource(R.plurals.importar_ausencias_cadastradas, formaPlural(ausencias.size), ausencias.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    ausencias
                        .sortedWith(
                            compareBy<Ausencia> { it.dataInicio }
                                .thenBy { it.tipo.descricao }
                        )
                        .forEach { ausencia ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement =
                                        Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(
                                        text = stringResource(ausencia.tipo.rotuloRes()),
                                        style =
                                            MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )

                                    formatarPeriodoAusencia(
                                        ausencia, recursos
                                    ).forEach { linha ->
                                        Text(
                                            text = linha,
                                            style =
                                                MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme
                                                .colorScheme
                                                .onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                }
            }
        }
    }
}

@Composable
internal fun descreverStatusDia(dia: DiaImportacaoAssistidaPontoFacil): String =
    when {
        dia.temPendenciaAberta -> stringResource(R.string.importar_aguardando_decisao)
        dia.decisoes.isNotEmpty() -> stringResource(R.string.importar_revisado_e_pronto)
        else -> stringResource(R.string.importar_pronto_automaticamente)
    }

@Composable
internal fun descreverStatusPendencia(status: StatusPendenciaImportacaoAssistida): String =
    when (status) {
        StatusPendenciaImportacaoAssistida.ABERTA -> stringResource(R.string.importar_aguardando_decisao)
        StatusPendenciaImportacaoAssistida.RESOLVIDA -> stringResource(R.string.importar_resolvida)
        StatusPendenciaImportacaoAssistida.IGNORADA -> stringResource(R.string.importar_ignorada)
        StatusPendenciaImportacaoAssistida.APROVADA_COM_ANOTACAO -> stringResource(R.string.importar_aprovada_com_anotacao)
        StatusPendenciaImportacaoAssistida.CONVERTIDA_EM_AUSENCIA -> stringResource(R.string.importar_convertida_em_ausencia)
        StatusPendenciaImportacaoAssistida.AJUSTADA_COM_BATIDA_MANUAL -> stringResource(R.string.importar_corrigida_manualmente)
        StatusPendenciaImportacaoAssistida.DESCARTADA -> stringResource(R.string.importar_descartada)
    }

@Composable
internal fun descreverTipoPendencia(tipo: TipoPendenciaImportacaoAssistida): String =
    when (tipo) {
        TipoPendenciaImportacaoAssistida.BANCO_ZERADO -> stringResource(R.string.importar_banco_zerado)
        TipoPendenciaImportacaoAssistida.AJUSTE_MANUAL -> stringResource(R.string.importar_ajuste_manual)
        TipoPendenciaImportacaoAssistida.BATIDA_IMPAR -> stringResource(R.string.importar_batida_impar)
        TipoPendenciaImportacaoAssistida.DUPLICATA_PROVAVEL -> stringResource(R.string.importar_duplicata_provavel)
        TipoPendenciaImportacaoAssistida.CONFLITO_AUSENCIA_EXISTENTE -> stringResource(R.string.importar_conflito_com_ausencia)
        TipoPendenciaImportacaoAssistida.EVENTO_DESCONHECIDO -> stringResource(R.string.importar_evento_desconhecido)
    }

/** Status por ícone + texto, sem cor por status: pendente usa o âmbar de aviso, o resto o neutro. */
@Composable
internal fun StatusChipImportacao(
    texto: String,
    destaque: Boolean,
) {
    val cor = if (destaque) MaterialTheme.appColors.warning else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (destaque) IconesApp.Alerta else IconesApp.Verificado,
            contentDescription = null,
            tint = cor,
            modifier = Modifier.size(16.dp),
        )
        Text(texto, style = MaterialTheme.typography.labelLarge, color = cor)
    }
}

/** Linha de uma pendência do dia: ícone, descrição, tipo/status e botão secundário (empilhado com fonte grande). */
@Composable
private fun LinhaPendencia(
    pendencia: PendenciaImportacaoAssistidaPontoFacil,
    onAbrir: () -> Unit,
) {
    val fonteGrande = LocalDensity.current.fontScale > 1.3f
    val icone = when (pendencia.tipo) {
        TipoPendenciaImportacaoAssistida.AJUSTE_MANUAL -> IconesApp.Editar
        TipoPendenciaImportacaoAssistida.BANCO_ZERADO -> IconesApp.BancoHoras
        TipoPendenciaImportacaoAssistida.BATIDA_IMPAR -> IconesApp.BancoHoras
        else -> IconesApp.Alerta
    }
    val temBotao = pendencia.status == StatusPendenciaImportacaoAssistida.ABERTA || pendencia.status.isFinalizada
    val textoBotao = if (pendencia.status == StatusPendenciaImportacaoAssistida.ABERTA) stringResource(R.string.importar_resolver) else stringResource(R.string.importar_revisar)
    val textos: @Composable ColumnScope.() -> Unit = {
        Text(pendencia.descricao, style = MaterialTheme.typography.bodyMedium)
        Text(
            "${descreverTipoPendencia(pendencia.tipo)} • ${descreverStatusPendencia(pendencia.status)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = icone,
                contentDescription = null,
                tint = acentoSecundario(),
                modifier = Modifier.size(20.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                content = textos,
            )
            if (temBotao && !fonteGrande) {
                BotaoSecundario(texto = textoBotao, onClick = onAbrir)
            }
        }
        if (temBotao && fonteGrande) {
            BotaoSecundario(texto = textoBotao, onClick = onAbrir, modifier = Modifier.fillMaxWidth())
        }
    }
}
