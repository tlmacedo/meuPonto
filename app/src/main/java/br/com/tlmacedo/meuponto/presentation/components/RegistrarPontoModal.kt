// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/RegistrarPontoModal.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.Info
import androidx.compose.ui.semantics.Role
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import br.com.tlmacedo.meuponto.presentation.components.ocr.VarreduraOcr
import br.com.tlmacedo.meuponto.presentation.components.painel.PainelBox
import br.com.tlmacedo.meuponto.presentation.components.painel.SplitFlapRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import br.com.tlmacedo.meuponto.domain.model.TipoNsr
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ProximoPonto
import br.com.tlmacedo.meuponto.presentation.components.theme.AdaptiveModalContainer
import br.com.tlmacedo.meuponto.presentation.screen.home.RegistrarPontoModalState
import br.com.tlmacedo.meuponto.presentation.theme.AdaptiveActionRow
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import coil.compose.AsyncImage
import coil.request.ImageRequest
import java.time.LocalTime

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

    val gap = if (adaptive.isShortHeight) 8.dp else 12.dp

    val podeConfirmar = !state.isSaving && !state.isProcessingOcr &&
            (!fotoObrigatoria || state.fotoUri != null) &&
            (!nsrHabilitado || state.nsr.isNotBlank()) &&
            (!comentarioObrigatorio || state.observacao.isNotBlank())

    if (state.showTimePicker) {
        TimePickerDialog(
            titulo = "Ajustar horário",
            horaInicial = state.dataHora.toLocalTime(),
            onConfirm = onHoraSelecionada,
            onDismiss = onFecharTimePicker
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !state.isSaving,
            dismissOnClickOutside = !state.isSaving
        )
    ) {
        AdaptiveModalContainer(
            header = {
                RegistrarModalHeader(
                    title = "Registrar ${proximoTipo.descricao}",
                    date = state.dataFormatada,
                    accentColor = corPrincipal,
                    iconContainerColor = corContainer,
                    iconContentColor = corOnContainer,
                    showClose = !state.isSaving,
                    onDismiss = onDismiss
                )
            },
            footer = {
                RegistrarModalActions(
                    enabled = !state.isSaving,
                    confirmEnabled = podeConfirmar,
                    isSaving = state.isSaving,
                    accentColor = corPrincipal,
                    confirmContentColor = if (proximoTipo.isEntrada) {
                        MaterialTheme.colorScheme.onSecondary
                    } else {
                        MaterialTheme.colorScheme.onError
                    },
                    onDismiss = onDismiss,
                    onConfirmar = onConfirmar
                )
            },
            accentColor = corPrincipal
        ) {
            RegistrarTimeHeroCard(
                hora = state.horaFormatada,
                enabled = !state.isSaving,
                horaAutoFilled = state.horaAutoFilled,
                ocrSucesso = state.ocrSucesso,
                confianca = state.confianca,
                accentColor = corPrincipal,
                containerColor = corContainer,
                contentColor = corOnContainer,
                onClick = onAbrirTimePicker
            )

            Spacer(modifier = Modifier.height(gap))

            DiaSeguinteRegistroCard(
                checked = state.isDiaSeguinte,
                enabled = !state.isSaving,
                accentColor = corPrincipal,
                onCheckedChange = onDiaSeguinteChange
            )

            Spacer(modifier = Modifier.height(gap))

            if (fotoHabilitada) {
//                RegistrarModalSectionHeader(
//                    text = "Foto do comprovante" + if (fotoObrigatoria) " *" else "",
//                    icon = Icons.Default.AddAPhoto,
//                    color = corPrincipal
//                )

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
                CleanOutlinedTextField(
                    value = state.nsr,
                    onValueChange = onNsrChange,
                    label = "NSR",
                    required = true,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (tipoNsr == TipoNsr.NUMERICO) KeyboardType.Number else KeyboardType.Text
                    ),
                    leadingIcon = {
                        Icon(
                            Icons.Default.Numbers,
                            contentDescription = "Campo NSR"
                        )
                    },
                    trailingIcon = if (state.nsrAutoFilled) {
                        {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "Extraído do comprovante",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else null
                )
                Spacer(modifier = Modifier.height(gap))
            }

            if (comentarioHabilitado) {
                CleanOutlinedTextField(
                    value = state.observacao,
                    onValueChange = onObservacaoChange,
                    label = "Observação",
                    required = comentarioObrigatorio,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp),
                    minLines = 2,
                    maxLines = 6,
                    leadingIcon = {
                        Icon(
                            Icons.AutoMirrored.Filled.Comment,
                            contentDescription = "Campo Observação"
                        )
                    }
                )
                Spacer(modifier = Modifier.height(gap))
            }

            if (configLocalizacaoHabilitada || temDadosLocalizacao) {
//                RegistrarModalSectionHeader(
//                    text = "Localização",
//                    icon = if (state.erroLocalizacao != null) Icons.Default.LocationOff else Icons.Default.LocationOn,
//                    color = if (state.erroLocalizacao != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
//                )
//                Spacer(modifier = Modifier.height(10.dp))

                RegistrarLocationCard(
                    state = state,
                    accentColor = corPrincipal,
                    containerColor = corContainer,
                    contentColor = corOnContainer,
                    onCapturarLocalizacao = onCapturarLocalizacao
                )
            }
        }
    }
}


@Composable
private fun DiaSeguinteRegistroCard(
    checked: Boolean,
    enabled: Boolean,
    accentColor: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    OutlinedCard(
        onClick = {
            if (enabled) {
                onCheckedChange(!checked)
            }
        },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (checked) {
                accentColor.copy(alpha = 0.70f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
            }
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = checked,
                enabled = enabled,
                onCheckedChange = onCheckedChange
            )

            Spacer(modifier = Modifier.width(8.dp))

            Column {
                Text(
                    text = "Do dia seguinte",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Mantém o ponto no ciclo selecionado, mas registra a data real no próximo dia.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                icon = Icons.Default.Verified,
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
                        Icons.Default.Close,
                        contentDescription = "Fechar",
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RegistrarTimeHeroCard(
    hora: String,
    enabled: Boolean,
    horaAutoFilled: Boolean,
    ocrSucesso: Boolean,
    confianca: Float,
    accentColor: Color,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit
) {
    val adaptive = LocalAdaptiveInfo.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .clickable(enabled = enabled, onClick = onClick, role = Role.Button),
        shape = RoundedCornerShape(28.dp),
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.52f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (adaptive.isLargeFont) 14.dp else 18.dp,
                    vertical = if (adaptive.isShortHeight) 14.dp else 20.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.AccessTime,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Horário do ponto",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                PainelBox(modifier = Modifier.weight(1f, fill = false)) {
                    SplitFlapRow(
                        text = hora,
                        charWidth = if (adaptive.isLargeFont) 30.dp else 38.dp,
                        charHeight = if (adaptive.isLargeFont) 46.dp else 60.dp,
                        gap = 4.dp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    contentColor = accentColor,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Editar horário",
                            modifier = Modifier.size(22.dp)
                        )
                        if (horaAutoFilled) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "Extraído do comprovante",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Toque para ajustar",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            AnimatedVisibility(
                visible = ocrSucesso,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                val corConfianca = when {
                    confianca > 0.8f -> MaterialTheme.appColors.positive
                    confianca > 0.5f -> MaterialTheme.appColors.amber
                    else -> MaterialTheme.appColors.negative
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 10.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { confianca },
                        modifier = Modifier
                            .width(72.dp)
                            .height(5.dp)
                            .clip(CircleShape),
                        color = corConfianca,
                        trackColor = corConfianca.copy(alpha = 0.18f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Confiança: ${(confianca * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = corConfianca,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun RegistrarPhotoPickerCard(
    fotoUri: android.net.Uri?,
    isProcessingOcr: Boolean,
    ocrFalhou: Boolean,
    ocrHabilitado: Boolean,
    nsrHabilitado: Boolean,
    accentColor: Color,
    onCapturarFoto: () -> Unit,
    onReprocessarOcr: () -> Unit,
    onRemoverFoto: () -> Unit
) {
    if (fotoUri != null) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
            )
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(168.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(fotoUri)
                            .allowHardware(true)
                            .build(),
                        contentDescription = "Comprovante",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )

                    if (isProcessingOcr) {
                        VarreduraOcr(accentColor = accentColor, modifier = Modifier.fillMaxSize())
                    }
                }

                AnimatedVisibility(
                    visible = ocrFalhou && !isProcessingOcr,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Row(
                        modifier = Modifier
                            .padding(top = 10.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.appColors.warningContainer)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.appColors.onWarningContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Não deu para ler a foto. Confira os campos e digite se precisar, ou tente outra foto mais nítida.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.appColors.onWarningContainer
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    ModalIconAction(
                        icon = Icons.Default.AddAPhoto,
                        contentDescription = "Tirar outra foto",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        enabled = !isProcessingOcr,
                        onClick = onCapturarFoto
                    )
                    ModalIconAction(
                        icon = Icons.Default.Refresh,
                        contentDescription = "Reprocessar OCR",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        enabled = !isProcessingOcr,
                        onClick = onReprocessarOcr
                    )
                    ModalIconAction(
                        icon = Icons.Default.Delete,
                        contentDescription = "Remover foto",
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        enabled = !isProcessingOcr,
                        onClick = onRemoverFoto
                    )
                }
            }
        }
    } else {
        OutlinedCard(
            onClick = onCapturarFoto,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 118.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.outlinedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            border = BorderStroke(width = 1.dp, color = accentColor.copy(alpha = 0.50f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Default.AddAPhoto,
                    contentDescription = "Ícone de câmera",
                    tint = accentColor,
                    modifier = Modifier.size(34.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Tirar ou selecionar foto",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (ocrHabilitado) {
                        "Lemos o horário${if (nsrHabilitado) " e o NSR" else ""} da foto para você"
                    } else {
                        "Toque para adicionar"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun RegistrarLocationCard(
    state: RegistrarPontoModalState,
    accentColor: Color,
    containerColor: Color,
    contentColor: Color,
    onCapturarLocalizacao: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RegistrarCircleIcon(
                icon = if (state.erroLocalizacao != null) Icons.Default.LocationOff else Icons.Default.LocationOn,
                color = if (state.erroLocalizacao != null) MaterialTheme.colorScheme.error else accentColor,
                containerColor = if (state.erroLocalizacao != null) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    containerColor
                },
                contentColor = if (state.erroLocalizacao != null) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    contentColor
                },
                size = 50.dp,
                iconSize = 27.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                if (state.isCapturingLocation) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp),
                        color = accentColor
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Obtendo localização...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (state.erroLocalizacao != null) {
                    Text(
                        text = state.erroLocalizacao,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else if (state.endereco != null) {
                    Text(
                        text = state.endereco,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                } else if (state.latitude != null && state.longitude != null) {
                    Text(
                        text = "%.5f, %.5f".format(state.latitude, state.longitude),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "Localização não capturada",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!state.isCapturingLocation && !state.isSaving) {
                IconButton(onClick = onCapturarLocalizacao) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = "Atualizar localização",
                        modifier = Modifier.size(22.dp),
                        tint = accentColor
                    )
                }
            }
        }
    }
}

@Composable
private fun RegistrarModalActions(
    enabled: Boolean,
    confirmEnabled: Boolean,
    isSaving: Boolean,
    accentColor: Color,
    confirmContentColor: Color,
    onDismiss: () -> Unit,
    onConfirmar: () -> Unit
) {
    AdaptiveActionRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                enabled = enabled,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.72f))
            ) {
                Text("Cancelar", fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = onConfirmar,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                enabled = confirmEnabled,
                shape = RoundedCornerShape(20.dp),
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
                    Text("Confirmar", fontWeight = FontWeight.Bold)
                }
            }
        },
        stackedContent = {
            Button(
                onClick = onConfirmar,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                enabled = confirmEnabled,
                shape = RoundedCornerShape(20.dp),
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
                    Text("Confirmar", fontWeight = FontWeight.Bold)
                }
            }
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                enabled = enabled,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.72f))
            ) {
                Text("Cancelar", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun RegistrarModalSectionHeader(
    text: String,
    icon: ImageVector,
    color: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        RegistrarCircleIcon(icon = icon, color = color, size = 36.dp, iconSize = 20.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
        )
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

@Composable
private fun ModalIconAction(
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color,
    contentColor: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (enabled) containerColor else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (enabled) contentColor else MaterialTheme.colorScheme.onSurfaceVariant,
        shape = CircleShape,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button) { onClick() }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.padding(12.dp)
        )
    }
}
