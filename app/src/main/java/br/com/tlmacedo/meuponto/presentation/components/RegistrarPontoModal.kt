// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/RegistrarPontoModal.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.presentation.screen.home.RegistrarPontoModalState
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
    onConfirmar: () -> Unit,
    onDismiss: () -> Unit
) {
    val corPrincipal =
        if (proximoTipo.isEntrada) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
    val corContainer =
        if (proximoTipo.isEntrada) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer
    val corOnContainer =
        if (proximoTipo.isEntrada) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer
    val temDadosLocalizacao =
        state.latitude != null || state.longitude != null || state.isCapturingLocation || state.erroLocalizacao != null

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
        ThemedOutlinedSurface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .wrapContentHeight()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .shadow(
                    elevation = 18.dp,
                    shape = RoundedCornerShape(28.dp),
                    clip = false
                ),
            shape = RoundedCornerShape(28.dp),
            accentColor = corPrincipal
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier.size(48.dp),
                            shape = CircleShape,
                            color = corContainer,
                            contentColor = corOnContainer
                        ) {
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = null,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Registrar ${proximoTipo.descricao}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = state.dataFormatada,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (!state.isSaving) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                        ) {
                            IconButton(onClick = onDismiss) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Fechar",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(!state.isSaving) { onAbrirTimePicker() },
                    shape = RoundedCornerShape(24.dp),
                    color = corContainer.copy(alpha = 0.58f),
                    contentColor = corOnContainer
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.dp,
                                color = corPrincipal.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(24.dp)
                            )
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccessTime,
                                contentDescription = null,
                                tint = corPrincipal,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Horário do ponto",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = corOnContainer
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = state.horaFormatada,
                                style = MaterialTheme.typography.displayMedium,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.70f),
                                contentColor = corPrincipal
                            ) {
                                Row(
                                    modifier = Modifier.padding(
                                        horizontal = 10.dp,
                                        vertical = 6.dp
                                    ),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = "Editar horário",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    if (state.horaAutoFilled) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = "Extraído do comprovante",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "Toque para ajustar",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (state.ocrSucesso) {
                            val corConfianca = when {
                                state.confianca > 0.8f -> MaterialTheme.appColors.positive
                                state.confianca > 0.5f -> MaterialTheme.appColors.amber
                                else -> MaterialTheme.appColors.negative
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(top = 10.dp)
                            ) {
                                LinearProgressIndicator(
                                    progress = { state.confianca },
                                    modifier = Modifier
                                        .width(72.dp)
                                        .height(5.dp)
                                        .clip(CircleShape),
                                    color = corConfianca,
                                    trackColor = corConfianca.copy(alpha = 0.18f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Confiança: ${(state.confianca * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = corConfianca,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                if (fotoHabilitada) {
                    SectionTitle(
                        text = "Foto do comprovante" + if (fotoObrigatoria) " *" else "",
                        icon = Icons.Default.AddAPhoto,
                        color = corPrincipal
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    if (state.fotoUri != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.26f),
                            border = BorderStroke(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(168.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            MaterialTheme.colorScheme.surfaceVariant.copy(
                                                alpha = 0.28f
                                            )
                                        )
                                ) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(LocalContext.current)
                                            .data(state.fotoUri)
                                            .allowHardware(true)
                                            .build(),
                                        contentDescription = "Comprovante",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Fit
                                    )

                                    if (state.isProcessingOcr) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    MaterialTheme.colorScheme.surface.copy(
                                                        alpha = 0.72f
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(32.dp),
                                                    color = corPrincipal
                                                )
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Text(
                                                    text = "Analisando comprovante...",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = corPrincipal,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(
                                        8.dp,
                                        Alignment.End
                                    )
                                ) {
                                    ModalIconAction(
                                        icon = Icons.Default.AddAPhoto,
                                        contentDescription = "Tirar outra foto",
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        enabled = !state.isProcessingOcr,
                                        onClick = onCapturarFoto
                                    )
                                    ModalIconAction(
                                        icon = Icons.Default.Refresh,
                                        contentDescription = "Reprocessar OCR",
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        enabled = !state.isProcessingOcr,
                                        onClick = onReprocessarOcr
                                    )
                                    ModalIconAction(
                                        icon = Icons.Default.Delete,
                                        contentDescription = "Remover foto",
                                        containerColor = MaterialTheme.colorScheme.errorContainer,
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                        enabled = !state.isProcessingOcr,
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
                                .height(108.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.outlinedCardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.18f)
                            ),
                            border = BorderStroke(
                                width = 1.dp,
                                color = corPrincipal.copy(alpha = 0.32f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    Icons.Default.AddAPhoto,
                                    contentDescription = "Ícone de câmera",
                                    tint = corPrincipal,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Tirar ou selecionar foto",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                }

                if (nsrHabilitado) {
                    SectionTitle(
                        text = "NSR",
                        icon = Icons.Default.Pin,
                        color = corPrincipal
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = state.nsr,
                        onValueChange = onNsrChange,
                        label = { Text("NSR *") },
                        placeholder = { Text("Número Sequencial de Registro") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (tipoNsr == TipoNsr.NUMERICO) KeyboardType.Number else KeyboardType.Text
                        ),
                        leadingIcon = { Icon(Icons.Default.Pin, contentDescription = "Campo NSR") },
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
                    Spacer(modifier = Modifier.height(18.dp))
                }

                if (comentarioHabilitado) {
                    SectionTitle(
                        text = "Observação" + if (comentarioObrigatorio) " *" else "",
                        icon = Icons.AutoMirrored.Filled.Comment,
                        color = corPrincipal
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = state.observacao,
                        onValueChange = onObservacaoChange,
                        label = { Text("Observação" + if (comentarioObrigatorio) " *" else "") },
                        placeholder = { Text("Adicione um comentário opcional") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 4,
                        leadingIcon = {
                            Icon(
                                Icons.AutoMirrored.Filled.Comment,
                                contentDescription = "Campo Observação"
                            )
                        }
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                }

                if (configLocalizacaoHabilitada || temDadosLocalizacao) {
                    SectionTitle(
                        text = "Localização",
                        icon = if (state.erroLocalizacao != null) Icons.Default.LocationOff else Icons.Default.LocationOn,
                        color = if (state.erroLocalizacao != null) MaterialTheme.colorScheme.error else corPrincipal
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.outlinedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.16f)
                        ),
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
                            Surface(
                                modifier = Modifier.size(42.dp),
                                shape = CircleShape,
                                color = if (state.erroLocalizacao != null) {
                                    MaterialTheme.colorScheme.errorContainer
                                } else {
                                    corContainer.copy(alpha = 0.72f)
                                },
                                contentColor = if (state.erroLocalizacao != null) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    corOnContainer
                                }
                            ) {
                                Icon(
                                    imageVector = if (state.erroLocalizacao != null) Icons.Default.LocationOff
                                    else Icons.Default.LocationOn,
                                    contentDescription = if (state.erroLocalizacao != null) "Erro na localização" else "Localização ativa",
                                    modifier = Modifier.padding(9.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                if (state.isCapturingLocation) {
                                    LinearProgressIndicator(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(2.dp),
                                        color = corPrincipal
                                    )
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
                                        style = MaterialTheme.typography.bodySmall,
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
                                        modifier = Modifier.size(20.dp),
                                        tint = corPrincipal
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        enabled = !state.isSaving,
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Text("Cancelar")
                    }

                    Button(
                        onClick = onConfirmar,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        enabled = podeConfirmar,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = corPrincipal,
                            contentColor = if (proximoTipo.isEntrada) {
                                MaterialTheme.colorScheme.onSecondary
                            } else {
                                MaterialTheme.colorScheme.onError
                            },
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                                alpha = 0.45f
                            ),
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                alpha = 0.58f
                            )
                        )
                    ) {
                        if (state.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = if (proximoTipo.isEntrada) {
                                    MaterialTheme.colorScheme.onSecondary
                                } else {
                                    MaterialTheme.colorScheme.onError
                                },
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Confirmar")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(
    text: String,
    icon: ImageVector,
    color: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(28.dp),
            shape = CircleShape,
            color = color.copy(alpha = 0.12f),
            contentColor = color
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.padding(6.dp)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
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
            .size(38.dp)
            .clip(CircleShape)
            .clickable(enabled) { onClick() }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.padding(9.dp)
        )
    }
}
