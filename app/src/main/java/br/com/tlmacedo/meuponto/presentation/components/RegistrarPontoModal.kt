// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/RegistrarPontoModal.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.SheetValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoNumero
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoTexto
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.TipoNsr
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ProximoPonto
import br.com.tlmacedo.meuponto.presentation.components.theme.FolhaInferiorContainer
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedModalBottomSheet
import br.com.tlmacedo.meuponto.presentation.screen.home.RegistrarPontoModalState
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import java.time.LocalTime
import br.com.tlmacedo.meuponto.presentation.components.relogio.CartaoHorarioPonto
import br.com.tlmacedo.meuponto.presentation.screen.home.AjusteHora
import br.com.tlmacedo.meuponto.presentation.components.relogio.FaixaOutroDia
import br.com.tlmacedo.meuponto.presentation.components.relogio.dataReal
import br.com.tlmacedo.meuponto.presentation.components.relogio.diaPorExtenso
import br.com.tlmacedo.meuponto.presentation.components.relogio.marcadorOutroDia
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.presentation.components.relogio.rotuloConfirmar
import java.time.LocalDate
import androidx.compose.ui.text.style.TextAlign
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext

/**
 * Modal unificado para registro de ponto.
 * Centraliza Hora, NSR, Foto e Localização em uma única interface.
 *
 * @author Thiago
 * @since 12.0.0
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistrarPontoModal(
    state: RegistrarPontoModalState,
    proximoTipo: ProximoPonto,
    nsrHabilitado: Boolean,
    tipoNsr: TipoNsr,
    fotoHabilitada: Boolean,
    fotoObrigatoria: Boolean,
    ocrHabilitado: Boolean,
    configLocalizacaoHabilitada: Boolean,
    comentarioHabilitado: Boolean,
    comentarioObrigatorio: Boolean,
    onNsrChange: (String) -> Unit,
    onObservacaoChange: (String) -> Unit,
    onCapturarFoto: () -> Unit,
    onRemoverFoto: () -> Unit,
    onReprocessarOcr: () -> Unit,
    onCapturarLocalizacao: () -> Unit,
    onAbrirTimePicker: () -> Unit,
    onFecharTimePicker: () -> Unit,
    onHoraSelecionada: (LocalTime) -> Unit,
    onAjustarHora: (AjusteHora) -> Unit,
    hoje: LocalDate,
    onDiaSeguinteChange: (Boolean) -> Unit,
    onConfirmar: () -> Unit,
    onDismiss: () -> Unit
) {
    val adaptive = LocalAdaptiveInfo.current
    val corPrincipal =
        if (proximoTipo.isEntrada) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
    val corContainer =
        if (proximoTipo.isEntrada) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer
    val corOnContainer =
        if (proximoTipo.isEntrada) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer
    val temDadosLocalizacao =
        state.latitude != null || state.longitude != null || state.isCapturingLocation || state.erroLocalizacao != null

    val recursos = LocalContext.current.resources
    val marcador = marcadorOutroDia(recursos, state.dataCompetencia, hoje)

    val gap = if (adaptive.isShortHeight) 8.dp else 12.dp

    val podeConfirmar = !state.isSaving && !state.isProcessingOcr &&
            (!fotoObrigatoria || state.fotoUri != null) &&
            (!nsrHabilitado || state.nsr.isNotBlank()) &&
            (!comentarioObrigatorio || state.observacao.isNotBlank())

    if (state.showTimePicker) {
        TimePickerDialog(
            titulo = stringResource(R.string.comp_ajustar_horario),
            horaInicial = state.dataHora.toLocalTime(),
            onConfirm = onHoraSelecionada,
            onDismiss = onFecharTimePicker
        )
    }

    // Folha inferior (alcançável com o polegar; fecha deslizando). Enquanto salva, nada fecha a folha:
    // nem o gesto, nem o toque fora, nem o voltar.
    val salvando by rememberUpdatedState(state.isSaving)
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { !salvando || it != SheetValue.Hidden }
    )
    ThemedModalBottomSheet(
        onDismissRequest = { if (!state.isSaving) onDismiss() },
        sheetState = sheetState
    ) {
        FolhaInferiorContainer(
            header = {
                RegistrarModalHeader(
                    title = stringResource(R.string.comp_registrar, stringResource(proximoTipo.tipo.rotuloRes())),
                    date = diaPorExtenso(recursos, state.dataCompetencia, hoje),
                    accentColor = corPrincipal,
                    iconContainerColor = corContainer,
                    iconContentColor = corOnContainer,
                    showClose = !state.isSaving,
                    onDismiss = onDismiss
                )
            },
            footer = {
                BotaoConfirmarRegistro(
                    rotulo = rotuloConfirmar(recursos, recursos.getString(proximoTipo.tipo.rotuloRes()), marcador),
                    confirmEnabled = podeConfirmar,
                    isSaving = state.isSaving,
                    accentColor = corPrincipal,
                    confirmContentColor = if (proximoTipo.isEntrada) {
                        MaterialTheme.colorScheme.onSecondary
                    } else {
                        MaterialTheme.colorScheme.onError
                    },
                    onConfirmar = onConfirmar
                )
            }
        ) {
            if (marcador != null) {
                FaixaOutroDia(marcador)
                Spacer(modifier = Modifier.height(gap))
            }

            CartaoHorarioPonto(
                hora = state.horaFormatada,
                agoraDisponivel = state.dataHora.toLocalDate() == hoje,
                // Durante a leitura o ajuste seria desfeito pelo resultado do OCR.
                enabled = !state.isSaving && !state.isProcessingOcr,
                horaAutoFilled = state.horaAutoFilled,
                ocrSucesso = state.ocrSucesso,
                confianca = state.confianca,
                onDigitar = onAbrirTimePicker,
                onAjustar = onAjustarHora
            )

            Spacer(modifier = Modifier.height(gap))

            DiaSeguinteRegistroCard(
                checked = state.isDiaSeguinte,
                detalheMarcado = dataReal(recursos, state.dataHora, hoje),
                enabled = !state.isSaving,
                onCheckedChange = onDiaSeguinteChange
            )

            Spacer(modifier = Modifier.height(gap))

            if (fotoHabilitada) {
                RegistrarPhotoPickerCard(
                    fotoUri = state.fotoUri,
                    isProcessingOcr = state.isProcessingOcr,
                    ocrFalhou = state.ocrFalhou,
                    ocrHabilitado = ocrHabilitado,
                    nsrHabilitado = nsrHabilitado,
                    accentColor = corPrincipal,
                    onCapturarFoto = onCapturarFoto,
                    onReprocessarOcr = onReprocessarOcr,
                    onRemoverFoto = onRemoverFoto
                )

                Spacer(modifier = Modifier.height(gap))
            }

            if (nsrHabilitado) {
                // NSR numérico usa o campo de dígitos (preserva zeros à esquerda); alfanumérico, o de texto.
                val ajudaNsr = if (state.nsrAutoFilled) stringResource(R.string.comp_extraido_do_comprovante_confira_antes_de) else null
                if (tipoNsr == TipoNsr.NUMERICO) {
                    CampoNumero(
                        valor = state.nsr,
                        onValorChange = onNsrChange,
                        rotulo = stringResource(R.string.comp_nsr),
                        dica = stringResource(R.string.comp_obrigatorio_so_numeros),
                        ajuda = ajudaNsr,
                        habilitado = !state.isSaving,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    CampoTexto(
                        valor = state.nsr,
                        onValorChange = onNsrChange,
                        rotulo = stringResource(R.string.comp_nsr),
                        dica = stringResource(R.string.comp_obrigatorio),
                        ajuda = ajudaNsr,
                        habilitado = !state.isSaving,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(modifier = Modifier.height(gap))
            }

            if (comentarioHabilitado) {
                CampoTexto(
                    valor = state.observacao,
                    onValorChange = onObservacaoChange,
                    rotulo = stringResource(R.string.comp_observacao),
                    dica = if (comentarioObrigatorio) stringResource(R.string.comp_obrigatoria) else stringResource(R.string.comp_opcional),
                    habilitado = !state.isSaving,
                    maxLinhas = 6,
                    // Campo de várias linhas: o Enter quebra a linha (como antes), não avança o foco.
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Default
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(gap))
            }

            if (configLocalizacaoHabilitada || temDadosLocalizacao) {
                RegistrarLocationCard(
                    state = state,
                    onCapturarLocalizacao = onCapturarLocalizacao
                )
            }
        }
    }
}


@Composable
private fun RegistrarModalHeader(
    title: String,
    date: String,
    accentColor: Color,
    iconContainerColor: Color,
    iconContentColor: Color,
    showClose: Boolean,
    onDismiss: () -> Unit
) {
    val adaptive = LocalAdaptiveInfo.current
    val iconSize = if (adaptive.isVeryLargeFont) 52.dp else 64.dp
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RegistrarCircleIcon(
                icon = IconesApp.Verificado,
                color = accentColor,
                containerColor = iconContainerColor,
                contentColor = iconContentColor,
                size = iconSize,
                iconSize = if (adaptive.isVeryLargeFont) 28.dp else 34.dp
            )
            Spacer(modifier = Modifier.width(if (adaptive.isLargeFont) 10.dp else 14.dp))
            Column {
                Text(
                    text = title,
                    style = if (adaptive.isLargeFont) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2
                )
                Text(
                    text = date,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (showClose) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
                )
            ) {
                IconButton(onClick = onDismiss, modifier = Modifier.size(54.dp)) {
                    Icon(
                        IconesApp.Fechar,
                        contentDescription = stringResource(R.string.comp_fechar),
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }
    }
}

/** Botão único de largura total: o rótulo diz o tipo e, fora de hoje, o dia. Fechar é pelo X. */
@Composable
private fun BotaoConfirmarRegistro(
    rotulo: String,
    confirmEnabled: Boolean,
    isSaving: Boolean,
    accentColor: Color,
    confirmContentColor: Color,
    onConfirmar: () -> Unit
) {
    Button(
        onClick = onConfirmar,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        enabled = confirmEnabled,
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(
            containerColor = accentColor,
            contentColor = confirmContentColor,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    ) {
        if (isSaving) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = confirmContentColor,
                strokeWidth = 2.dp
            )
        } else {
            Icon(IconesApp.Salvar, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(rotulo, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun RegistrarCircleIcon(
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    containerColor: Color = color.copy(alpha = 0.18f),
    contentColor: Color = color,
    size: androidx.compose.ui.unit.Dp = 42.dp,
    iconSize: androidx.compose.ui.unit.Dp = 22.dp
) {
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}
