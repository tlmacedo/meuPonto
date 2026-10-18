// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/ausencias/form/AusenciaFormScreen.kt
package br.com.tlmacedo.meuponto.presentation.screen.ausencias.form

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WorkHistory
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoFolga
import br.com.tlmacedo.meuponto.presentation.components.AusenciaBanner
import br.com.tlmacedo.meuponto.presentation.components.CleanOutlinedTextField
import br.com.tlmacedo.meuponto.presentation.components.DurationInputField
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.TimePickerDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedDatePickerDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedIconTile
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedSectionSurface
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.components.TipoAusenciaChip
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.components.TipoAusenciaSelector
import br.com.tlmacedo.meuponto.domain.usecase.ferias.CicloComSaldo
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.list.AusenciaFormUiEvent
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.list.AusenciaFormUiState
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.list.ModoPeriodo
import br.com.tlmacedo.meuponto.util.helper.toDatePickerMillis
import br.com.tlmacedo.meuponto.util.helper.toLocalDateFromDatePicker
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.flow.collectLatest
import java.io.File
import java.time.LocalDate
import java.time.LocalTime

/**
 * Tela de formulário para criar/editar ausência.
 *
 * @author Thiago
 * @since 4.0.0
 * @updated 7.0.0 - Modernização visual + toggle "completar carga horária"
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AusenciaFormScreen(
    onVoltar: () -> Unit,
    onSalvo: () -> Unit,
    viewModel: AusenciaFormViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollState = rememberScrollState()
    val context = LocalContext.current

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        viewModel.onAction(AusenciaFormAction.OnCameraCaptureResult(success))
    }

    val galeriaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            viewModel.onAction(AusenciaFormAction.SelecionarImagem(it.toString(), null))
        }
    }

    LaunchedEffect(Unit) {
        viewModel.uiEvent.collectLatest { event ->
            when (event) {
                is AusenciaFormUiEvent.Voltar -> onVoltar()
                is AusenciaFormUiEvent.SalvoComSucesso -> onSalvo()
                is AusenciaFormUiEvent.MostrarMensagem -> snackbarHostState.showSnackbar(event.mensagem)
                is AusenciaFormUiEvent.MostrarErro -> snackbarHostState.showSnackbar(event.mensagem)
                is AusenciaFormUiEvent.AbrirCamera -> cameraLauncher.launch(event.uri)
                is AusenciaFormUiEvent.AbrirGaleria -> galeriaLauncher.launch("image/*")
            }
        }
    }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = uiState.tituloTela,
                subtitle = uiState.empregoApelido?.uppercase(),
                logo = uiState.empregoLogo,
                showBackButton = true,
                onBackClick = { viewModel.onAction(AusenciaFormAction.Cancelar) }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(scrollState)
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // ============================================================
                // TIPO DE AUSÊNCIA
                // ============================================================
                SectionTitle(stringResource(R.string.ausencia_tipo))
                TipoAusenciaChip(
                    tipo = uiState.tipo,
                    onClick = { viewModel.onAction(AusenciaFormAction.AbrirTipoSelector) }
                )

                AnimatedVisibility(
                    visible = uiState.tipo == TipoAusencia.Ferias && uiState.metadataFerias != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionTitle("Resumo do Ciclo de Férias")
                        AusenciaBanner(
                            ausencia = uiState.toAusencia(),
                            metadataFerias = uiState.metadataFerias,
                            verificarDiaEspecialUseCase = viewModel.verificarDiaEspecialUseCase,
                            ausenciaRepository = viewModel.ausenciaRepository,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                AnimatedVisibility(
                    visible = uiState.tipo != TipoAusencia.Ferias,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    ImpactoCard(
                        titulo = uiState.tipo.impactoResumido,
                        descricao = uiState.tipo.explicacaoImpacto
                    )
                }

                // ============================================================
                // TIPO DE FOLGA
                // ============================================================
                AnimatedVisibility(
                    visible = uiState.mostrarTipoFolga,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    FormSectionCard(
                        title = stringResource(R.string.ausencia_tipo_folga),
                        icon = Icons.Default.WorkHistory
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TipoFolga.entries.forEach { tipoFolga ->
                                FilterChip(
                                    selected = uiState.tipoFolga == tipoFolga,
                                    onClick = {
                                        viewModel.onAction(AusenciaFormAction.SelecionarTipoFolga(tipoFolga))
                                    },
                                    label = { Text(tipoFolga.descricao) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        ThemedSectionSurface(
                            selected = true,
                            accentColor = MaterialTheme.colorScheme.secondary
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.Info, null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = uiState.tipoFolga.explicacao,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }

                // ============================================================
                // PERÍODO (tipos com período)
                // ============================================================
                AnimatedVisibility(
                    visible = uiState.usaPeriodo,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    FormSectionCard(
                        title = stringResource(R.string.ausencia_periodo),
                        icon = Icons.Default.CalendarMonth
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = uiState.modoPeriodo == ModoPeriodo.DATA_FINAL,
                                onClick = {
                                    viewModel.onAction(AusenciaFormAction.SelecionarModoPeriodo(ModoPeriodo.DATA_FINAL))
                                },
                                label = { Text(stringResource(R.string.ausencia_data_fim_curto)) },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = uiState.modoPeriodo == ModoPeriodo.QUANTIDADE_DIAS,
                                onClick = {
                                    viewModel.onAction(AusenciaFormAction.SelecionarModoPeriodo(ModoPeriodo.QUANTIDADE_DIAS))
                                },
                                label = { Text(stringResource(R.string.ausencia_qtd_dias_curto)) },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.ausencia_data_inicio),
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                DateTimeButton(
                                    icon = Icons.Default.CalendarMonth,
                                    text = uiState.dataInicioFormatada,
                                    onClick = { viewModel.onAction(AusenciaFormAction.AbrirDatePickerInicio) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                if (uiState.modoPeriodo == ModoPeriodo.DATA_FINAL) {
                                    Text(
                                        text = stringResource(R.string.ausencia_data_fim_curto),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    DateTimeButton(
                                        icon = Icons.Default.CalendarMonth,
                                        text = uiState.dataFimFormatada,
                                        onClick = { viewModel.onAction(AusenciaFormAction.AbrirDatePickerFim) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                } else {
                                    Text(
                                        text = stringResource(R.string.ausencia_quantidade_dias),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    QuantidadeDiasSelector(
                                        quantidade = uiState.quantidadeDias,
                                        onQuantidadeChange = {
                                            viewModel.onAction(AusenciaFormAction.AtualizarQuantidadeDias(it))
                                        }
                                    )
                                }
                            }
                        }

                        ThemedSectionSurface(
                            selected = true
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.ausencia_total),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "${uiState.totalDias} ${if (uiState.totalDias == 1) "dia" else "dias"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.semantics {
                                        contentDescription =
                                            "Total de ${uiState.totalDias} ${if (uiState.totalDias == 1) "dia" else "dias"}"
                                    }
                                )
                            }
                        }
                    }
                }

                // ============================================================
                // INTERVALO DE HORAS (DECLARAÇÃO)
                // ============================================================
                AnimatedVisibility(
                    visible = uiState.usaIntervaloHoras,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {

                        // Card: Data e Horário
                        FormSectionCard(
                            title = stringResource(R.string.ausencia_data_horario),
                            icon = Icons.Default.CalendarMonth
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.ausencia_data_label),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    DateTimeButton(
                                        icon = Icons.Default.CalendarMonth,
                                        text = uiState.dataInicioFormatada,
                                        onClick = { viewModel.onAction(AusenciaFormAction.AbrirDatePickerInicio) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.ausencia_hora_inicio_label),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    DateTimeButton(
                                        icon = Icons.Default.AccessTime,
                                        text = uiState.horaInicioFormatada,
                                        onClick = { viewModel.onAction(AusenciaFormAction.AbrirTimePickerInicio) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        // Card: Tempo da declaração
                        FormSectionCard(
                            title = if (uiState.tipo == TipoAusencia.Abono) {
                                "Tempo do abono"
                            } else {
                                stringResource(R.string.ausencia_tempo_declaracao)
                            },
                            icon = Icons.Default.HourglassEmpty
                        ) {
                            DurationInputField(
                                totalMinutos = uiState.duracaoDeclaracaoHoras * 60 + uiState.duracaoDeclaracaoMinutos,
                                onValueChange = { totalMinutos ->
                                    viewModel.onAction(
                                        AusenciaFormAction.AtualizarDuracaoDeclaracao(
                                            totalMinutos / 60,
                                            totalMinutos % 60
                                        )
                                    )
                                },
                                minValue = 1,
                                maxValue = 720,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Card: Tempo que será abonado
                        FormSectionCard(
                            title = stringResource(R.string.ausencia_tempo_abonado),
                            icon = Icons.Default.Timer
                        ) {
                            // Toggle "completar carga horária"
                            AnimatedVisibility(
                                visible = uiState.abonoAutoDisponivel,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                AbonoAutoToggle(
                                    checked = uiState.abonoAutoCompletar,
                                    onToggle = { viewModel.onAction(AusenciaFormAction.ToggleAbonoAutoCompletar) },
                                    jornadaMinutos = uiState.jornadaPrevistaMinutos,
                                    trabalhadosMinutos = uiState.horasTrabalhadasMinutos
                                )
                            }

                            val maxAbono = uiState.duracaoDeclaracaoHoras * 60 + uiState.duracaoDeclaracaoMinutos
                            DurationInputField(
                                totalMinutos = uiState.duracaoAbonoHoras * 60 + uiState.duracaoAbonoMinutos,
                                onValueChange = { totalMinutos ->
                                    viewModel.onAction(
                                        AusenciaFormAction.AtualizarDuracaoAbono(
                                            totalMinutos / 60,
                                            totalMinutos % 60
                                        )
                                    )
                                },
                                minValue = 0,
                                maxValue = maxAbono,
                                enabled = !uiState.abonoAutoCompletar,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Card de resumo (intervalo / duração / abono)
                        DeclaracaoResumoCard(
                            horaInicio = uiState.horaInicioFormatada,
                            horaFim = uiState.horaFimFormatada,
                            duracaoDeclaracao = uiState.duracaoDeclaracaoFormatada,
                            duracaoAbono = uiState.duracaoAbonoFormatada,
                            abonoAuto = uiState.abonoAutoCompletar
                        )
                    }
                }

                // ============================================================
                // CICLO / PERÍODO AQUISITIVO (FÉRIAS)
                // ============================================================
                AnimatedVisibility(
                    visible = uiState.tipo == TipoAusencia.Ferias,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    FormSectionCard(
                        title = "${stringResource(R.string.ausencia_periodo_aquisitivo)} *",
                        icon = Icons.Default.CalendarMonth
                    ) {
                        CicloFeriasFormSection(
                            uiState = uiState,
                            onSelecionarCiclo = { viewModel.onAction(AusenciaFormAction.SelecionarCicloFerias(it)) },
                            onVincular = { viewModel.onAction(AusenciaFormAction.VincularAoCiclo(it)) },
                            onAbrirInicioPA = { viewModel.onAction(AusenciaFormAction.AbrirDatePickerInicioPeriodoAquisitivo) },
                            onAbrirFimPA = { viewModel.onAction(AusenciaFormAction.AbrirDatePickerFimPeriodoAquisitivo) }
                        )
                    }
                }

                // ============================================================
                // CONTADOR DE DIAS PARA FÉRIAS
                // ============================================================
                AnimatedVisibility(
                    visible = uiState.tipo == TipoAusencia.Ferias,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    FormSectionCard(
                        title = "Contador de dias",
                        icon = Icons.Default.HourglassEmpty
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Mostrar contador de dias",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = uiState.contadorFeriasDescricao,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Switch(
                                checked = uiState.exibirContadorFerias && uiState.contadorFeriasDisponivel,
                                enabled = uiState.contadorFeriasDisponivel,
                                onCheckedChange = {
                                    viewModel.onAction(AusenciaFormAction.ToggleContadorFerias(it))
                                }
                            )
                        }
                    }
                }

                // ============================================================
                // OBSERVAÇÃO / MOTIVO
                // ============================================================
                Column {
                    CleanOutlinedTextField(
                        value = uiState.observacao,
                        onValueChange = { viewModel.onAction(AusenciaFormAction.AtualizarObservacao(it)) },
                        label = uiState.labelObservacao,
                        placeholder = uiState.placeholderObservacao,
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 4
                    )
                }

                // ============================================================
                // ANEXO DE IMAGEM
                // ============================================================
                AnimatedVisibility(
                    visible = uiState.permiteAnexo,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    val imagemModel = remember(uiState.imagemUri) {
                        uiState.imagemUri?.let { uri ->
                            when {
                                uri.startsWith("content://") || uri.startsWith("file://") -> uri
                                uri.startsWith("/") -> File(uri)
                                else -> File(context.filesDir, "comprovantes/$uri")
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionTitle(stringResource(R.string.ausencia_anexo_opcional))

                        if (imagemModel != null) {
                            ThemedSectionSurface(modifier = Modifier.fillMaxWidth()) {
                                Box {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(imagemModel)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = "Anexo",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(200.dp)
                                            .clickable(role = Role.Button) {
                                                viewModel.onAction(AusenciaFormAction.AbrirImagemFullScreen)
                                            },
                                        contentScale = ContentScale.Crop
                                    )
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        IconButton(
                                            onClick = { viewModel.onAction(AusenciaFormAction.AbrirImagemFullScreen) },
                                            modifier = Modifier
                                                .background(
                                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                                                    CircleShape
                                                )
                                        ) {
                                            Icon(
                                                Icons.Default.Visibility,
                                                contentDescription = "Ver imagem em tela cheia"
                                            )
                                        }
                                        IconButton(
                                            onClick = { viewModel.onAction(AusenciaFormAction.AbrirImagePicker) },
                                            modifier = Modifier
                                                .background(
                                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                                                    CircleShape
                                                )
                                        ) {
                                            Icon(
                                                Icons.Default.Edit,
                                                contentDescription = stringResource(R.string.btn_editar)
                                            )
                                        }
                                        IconButton(
                                            onClick = { viewModel.onAction(AusenciaFormAction.AbrirDeleteImagemDialog) },
                                            modifier = Modifier
                                                .background(
                                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                                                    CircleShape
                                                )
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = stringResource(R.string.foto_excluir),
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { viewModel.onAction(AusenciaFormAction.AbrirCamera) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Icon(Icons.Default.CameraAlt, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.ausencia_camera))
                                }
                                OutlinedButton(
                                    onClick = { viewModel.onAction(AusenciaFormAction.AbrirGaleria) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Icon(Icons.Default.Image, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.ausencia_galeria))
                                }
                            }
                        }
                    }
                }

                // ============================================================
                // ERRO
                // ============================================================
                uiState.erro?.let { erro ->
                    ThemedSectionSurface(
                        selected = true,
                        accentColor = MaterialTheme.colorScheme.error
                    ) {
                        Text(
                            text = erro,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // ============================================================
                // BOTÃO SALVAR
                // ============================================================
                Button(
                    onClick = { viewModel.onAction(AusenciaFormAction.Salvar) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    enabled = uiState.isFormValido && !uiState.isSalvando,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary
                    )
                ) {
                    if (uiState.isSalvando) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onSecondary,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        uiState.textoBotaoSalvar,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // ========================================================================
    // DIALOGS E BOTTOM SHEETS
    // ========================================================================

    if (uiState.showTipoSelector) {
        TipoAusenciaSelector(
            tipoSelecionado = uiState.tipo,
            onTipoSelecionado = { viewModel.onAction(AusenciaFormAction.SelecionarTipo(it)) },
            onDismiss = { viewModel.onAction(AusenciaFormAction.FecharTipoSelector) }
        )
    }

    if (uiState.showDatePickerInicio) {
        DatePickerDialogWrapper(
            initialDate = uiState.dataInicio,
            onDateSelected = { viewModel.onAction(AusenciaFormAction.SelecionarDataInicio(it)) },
            onDismiss = { viewModel.onAction(AusenciaFormAction.FecharDatePickerInicio) }
        )
    }

    if (uiState.showDatePickerFim) {
        DatePickerDialogWrapper(
            initialDate = uiState.dataFim,
            onDateSelected = { viewModel.onAction(AusenciaFormAction.SelecionarDataFim(it)) },
            onDismiss = { viewModel.onAction(AusenciaFormAction.FecharDatePickerFim) }
        )
    }

    if (uiState.showTimePickerInicio) {
        TimePickerDialogWrapper(
            initialTime = uiState.horaInicio,
            onTimeSelected = { viewModel.onAction(AusenciaFormAction.SelecionarHoraInicio(it)) },
            onDismiss = { viewModel.onAction(AusenciaFormAction.FecharTimePickerInicio) }
        )
    }

    if (uiState.showDatePickerInicioPeriodoAquisitivo) {
        DatePickerDialogWrapper(
            initialDate = uiState.dataInicioPeriodoAquisitivo ?: LocalDate.now(),
            onDateSelected = { viewModel.onAction(AusenciaFormAction.SelecionarDataInicioPeriodoAquisitivo(it)) },
            onDismiss = { viewModel.onAction(AusenciaFormAction.FecharDatePickerInicioPeriodoAquisitivo) }
        )
    }

    if (uiState.showDatePickerFimPeriodoAquisitivo) {
        DatePickerDialogWrapper(
            initialDate = uiState.dataFimPeriodoAquisitivo ?: LocalDate.now(),
            onDateSelected = { viewModel.onAction(AusenciaFormAction.SelecionarDataFimPeriodoAquisitivo(it)) },
            onDismiss = { viewModel.onAction(AusenciaFormAction.FecharDatePickerFimPeriodoAquisitivo) }
        )
    }

    if (uiState.showImagePicker && uiState.imagemUri != null) {
        ThemedAlertDialog(
            onDismissRequest = { viewModel.onAction(AusenciaFormAction.FecharImagePicker) },
            title = { Text("Atualizar comprovante") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Selecione de onde virá a nova imagem do comprovante:")
                    OutlinedButton(
                        onClick = {
                            viewModel.onAction(AusenciaFormAction.FecharImagePicker)
                            viewModel.onAction(AusenciaFormAction.AbrirCamera)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Default.CameraAlt, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.ausencia_camera))
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.onAction(AusenciaFormAction.FecharImagePicker)
                            viewModel.onAction(AusenciaFormAction.AbrirGaleria)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Default.Image, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.ausencia_galeria))
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { viewModel.onAction(AusenciaFormAction.FecharImagePicker) }) {
                    Text(stringResource(R.string.btn_cancelar))
                }
            }
        )
    }

    // Aviso do art. 134 §3º: as férias só são gravadas se o usuário confirmar.
    uiState.confirmacaoInicioProximoDescanso?.let { pergunta ->
        ThemedAlertDialog(
            onDismissRequest = { viewModel.onAction(AusenciaFormAction.CancelarConfirmacaoInicio) },
            title = { Text("Início perto de descanso ou feriado") },
            text = { Text(pergunta) },
            confirmButton = {
                TextButton(onClick = { viewModel.onAction(AusenciaFormAction.ConfirmarInicioProximoDescanso) }) {
                    Text("Registrar mesmo assim")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.onAction(AusenciaFormAction.CancelarConfirmacaoInicio) }) {
                    Text(stringResource(R.string.btn_cancelar))
                }
            }
        )
    }

    if (uiState.showDeleteImagemDialog) {
        ThemedAlertDialog(
            onDismissRequest = { viewModel.onAction(AusenciaFormAction.FecharDeleteImagemDialog) },
            title = { Text("Remover imagem do comprovante") },
            text = { Text("A imagem será removida desta ausência. Você pode anexar outra depois.") },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.onAction(AusenciaFormAction.ConfirmarDeleteImagem) }
                ) {
                    Text(
                        "Remover imagem",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.onAction(AusenciaFormAction.FecharDeleteImagemDialog) }) {
                    Text(stringResource(R.string.btn_cancelar))
                }
            }
        )
    }

    uiState.imagemUri?.let { uri ->
        if (uiState.showImagemFullScreen) {
            val fullScreenModel = when {
                uri.startsWith("content://") || uri.startsWith("file://") -> uri
                uri.startsWith("/") -> File(uri)
                else -> File(context.filesDir, "comprovantes/$uri")
            }
            ThemedAlertDialog(
                onDismissRequest = { viewModel.onAction(AusenciaFormAction.FecharImagemFullScreen) },
                title = { Text("Comprovante") },
                text = {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(fullScreenModel)
                            .crossfade(true)
                            .build(),
                        contentDescription = "Comprovante em tela cheia",
                        modifier = Modifier.fillMaxWidth(),
                        contentScale = ContentScale.Fit
                    )
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { viewModel.onAction(AusenciaFormAction.FecharImagemFullScreen) }) {
                        Text(stringResource(R.string.btn_cancelar))
                    }
                }
            )
        }
    }
}

// ============================================================================
// MODELOS E FORMATADORES INTERNOS DA TELA
// ============================================================================

/**
 * Texto renderizado no card "No banco" do Período Aquisitivo.
 *
 * A tela exibe as datas em linhas separadas para evitar quebra vertical em telas
 * estreitas ou cards com pouca largura disponível.
 */
internal data class PeriodoAquisitivoNoBancoUiText(
    val dataInicio: String,
    val separador: String,
    val dataFim: String
)

/**
 * Monta os textos do card "No banco" preservando as datas completas.
 *
 * O separador textual "até" deixa a leitura natural quando as datas são exibidas
 * em coluna, evitando o layout anterior no formato "início - fim", que podia
 * quebrar caractere por caractere em alguns aparelhos.
 */
internal fun montarPeriodoAquisitivoNoBancoUiText(
    dataInicioFormatada: String,
    dataFimFormatada: String
): PeriodoAquisitivoNoBancoUiText {
    return PeriodoAquisitivoNoBancoUiText(
        dataInicio = dataInicioFormatada.trim(),
        separador = "até",
        dataFim = dataFimFormatada.trim()
    )
}


/**
 * Compacta o texto exibido em botões de data/hora.
 *
 * Datas no formato dd/MM/yyyy são preservadas sem alteração. A função existe
 * para centralizar a regra visual e facilitar testes contra regressões de layout.
 */
internal fun montarTextoCompactoBotaoDataHora(texto: String): String {
    return texto.trim()
}

/**
 * Compacta o ciclo exibido no campo fechado do seletor de Período Aquisitivo.
 *
 * O valor original continua sendo usado no callback de seleção. Apenas o texto
 * visível no campo fechado é reduzido para evitar quebra como "2021/2022"
 * em uma linha e "utilizado" em outra.
 */
internal fun montarTextoCompactoCicloPeriodoAquisitivo(ciclo: String): String {
    val texto = ciclo.trim()
    val periodo = Regex("""\d{4}/\d{4}""").find(texto)?.value
    return periodo ?: texto
}

// ============================================================================
// COMPONENTES AUXILIARES
// ============================================================================

/**
 * Card moderno para agrupar seções do formulário com ícone e borda sutil.
 */
@Composable
private fun FormSectionCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    content: @Composable () -> Unit
) {
    ThemedSectionSurface(
        modifier = modifier.fillMaxWidth(),
        accentColor = accentColor
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ThemedIconTile(
                    icon = icon,
                    tint = accentColor,
                    size = 38.dp,
                    iconSize = 19.dp
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = accentColor,
                    modifier = Modifier.semantics { heading() }
                )
            }

            content()
        }
    }
}

/**
 * Botão moderno para selecionar data ou hora.
 */
@Composable
private fun DateTimeButton(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val textoVisual = montarTextoCompactoBotaoDataHora(text)

    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = 56.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(icon, null, Modifier.size(17.dp))
            Text(
                text = textoVisual,
                fontWeight = FontWeight.Medium,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                maxLines = 2,
                softWrap = true,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Toggle para ativar o cálculo automático de abono.
 */
@Composable
private fun AbonoAutoToggle(
    checked: Boolean,
    onToggle: () -> Unit,
    jornadaMinutos: Int,
    trabalhadosMinutos: Int
) {
    val restanteMinutos = (jornadaMinutos - trabalhadosMinutos).coerceAtLeast(0)
    val restanteH = restanteMinutos / 60
    val restanteM = restanteMinutos % 60
    val restanteTexto = when {
        restanteH == 0 -> "${restanteM}min"
        restanteM == 0 -> "${restanteH}h"
        else -> "${restanteH}h ${restanteM}min"
    }

    val containerColor = if (checked)
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
    else
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    val borderColor = if (checked)
        MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
    else
        MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(containerColor)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.AutoAwesome,
                null,
                tint = if (checked) MaterialTheme.colorScheme.secondary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = "Completar carga horária do dia",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (checked) MaterialTheme.colorScheme.onSecondaryContainer
                    else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (restanteMinutos > 0) "Faltam $restanteTexto para zerar o saldo"
                    else "Saldo já zerado para este dia",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() }
        )
    }
}

/**
 * Card de resumo com o intervalo e durações da declaração.
 */
@Composable
private fun DeclaracaoResumoCard(
    horaInicio: String,
    horaFim: String,
    duracaoDeclaracao: String,
    duracaoAbono: String,
    abonoAuto: Boolean
) {
    ThemedSectionSurface(
        selected = true,
        accentColor = MaterialTheme.colorScheme.primary
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                Icons.Default.Info,
                null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Intervalo: $horaInicio – $horaFim",
                    style = MaterialTheme.typography.bodySmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Duração: $duracaoDeclaracao",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Abono: $duracaoAbono${if (abonoAuto) " ✓" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = if (abonoAuto) MaterialTheme.colorScheme.secondary
                        else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

/**
 * Card de impacto do tipo de ausência selecionado.
 */
@Composable
private fun ImpactoCard(titulo: String, descricao: String) {
    ThemedSectionSurface(
        accentColor = MaterialTheme.colorScheme.primary
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                Icons.Default.Info, null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = descricao,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.semantics { heading() }
    )
}

@Composable
private fun QuantidadeDiasSelector(
    quantidade: Int,
    onQuantidadeChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(
            onClick = { if (quantidade > 1) onQuantidadeChange(quantidade - 1) },
            enabled = quantidade > 1
        ) {
            Icon(Icons.Default.Remove, stringResource(R.string.btn_remover))
        }

        Text(
            text = quantidade.toString(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics {
                contentDescription = "$quantidade ${if (quantidade == 1) "dia" else "dias"}"
            }
        )

        IconButton(
            onClick = { if (quantidade < 365) onQuantidadeChange(quantidade + 1) },
            enabled = quantidade < 365
        ) {
            Icon(Icons.Default.Add, stringResource(R.string.btn_adicionar))
        }
    }
}

/**
 * Seção de férias do formulário: seletor de ciclos reais (com admissão), saldo do ciclo escolhido,
 * regra da CLT em tempo real, "Vincular a um ciclo" para férias antigas e, como fallback (sem
 * admissão ou sem ciclos), as datas manuais de período aquisitivo.
 */
@Composable
private fun CicloFeriasFormSection(
    uiState: AusenciaFormUiState,
    onSelecionarCiclo: (CicloComSaldo) -> Unit,
    onVincular: (CicloComSaldo) -> Unit,
    onAbrirInicioPA: () -> Unit,
    onAbrirFimPA: () -> Unit
) {
    val vinculada = uiState.feriasVinculadaAoCiclo
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (uiState.ciclosDisponiveis.isNotEmpty()) {
            Text("Ciclo", style = MaterialTheme.typography.labelMedium)
            CicloFeriasSelector(
                ciclos = uiState.ciclosDisponiveis,
                selecionado = uiState.cicloSelecionado,
                habilitado = !vinculada && !uiState.isVinculando && !uiState.isSalvando,
                onSelecionar = onSelecionarCiclo
            )
            uiState.cicloSelecionado?.let { SaldoCicloResumo(it) }
            if (vinculada) {
                Text(
                    text = "Estas férias já estão ligadas ao ciclo; o vínculo é mantido ao salvar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (uiState.podeVincular) {
            Text(
                text = "Estas férias ainda não estão ligadas a um ciclo. Escolha o ciclo acima e vincule.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val alvo = uiState.cicloSelecionado
            OutlinedButton(
                onClick = { alvo?.let(onVincular) },
                enabled = alvo != null && !uiState.isVinculando && !uiState.isSalvando,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                if (uiState.isVinculando) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Text("Vincular a um ciclo")
            }
        }

        if (uiState.mostrarDicaAdmissao) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Info, null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Informe a data de admissão para usar os ciclos",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (uiState.mostrarDatasManuaisPA) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Início do aquisitivo", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    DateTimeButton(
                        icon = Icons.Default.CalendarMonth,
                        text = uiState.dataInicioPeriodoAquisitivoFormatada.ifBlank { "Selecionar" },
                        onClick = onAbrirInicioPA,
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = "Escolher o início do período aquisitivo" }
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Fim do aquisitivo", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    DateTimeButton(
                        icon = Icons.Default.CalendarMonth,
                        text = uiState.dataFimPeriodoAquisitivoFormatada.ifBlank { "Selecionar" },
                        onClick = onAbrirFimPA,
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = "Escolher o fim do período aquisitivo" }
                    )
                }
            }
        } else if (uiState.cicloSelecionado == null && uiState.dataInicioPeriodoAquisitivo != null) {
            // Vínculo com ciclo que não está na lista (ex.: ignorado): mostra o que está gravado.
            val periodoNoBanco = montarPeriodoAquisitivoNoBancoUiText(
                dataInicioFormatada = uiState.dataInicioPeriodoAquisitivoFormatada,
                dataFimFormatada = uiState.dataFimPeriodoAquisitivoFormatada
            )
            Text(
                text = "No banco: ${periodoNoBanco.dataInicio} ${periodoNoBanco.separador} ${periodoNoBanco.dataFim}",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        uiState.validacaoCiclo?.let { mensagem ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            ) {
                Icon(
                    Icons.Default.Info, null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = mensagem,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

/** Saldo do ciclo escolhido, abaixo do seletor (estimativa informativa). */
@Composable
private fun SaldoCicloResumo(ciclo: CicloComSaldo) {
    val saldo = ciclo.saldo
    val texto = "Direito ${saldo.diasDeDireito} · já usados ${saldo.gozados + saldo.marcados} · " +
        "vendidos ${saldo.vendidos} · restam ${saldo.restante}"
    ThemedSectionSurface(
        modifier = Modifier.fillMaxWidth(),
        accentColor = MaterialTheme.colorScheme.outlineVariant
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .semantics {
                    contentDescription = "Saldo do ciclo ${ciclo.ciclo.numero}: direito de ${saldo.diasDeDireito} dias, " +
                        "${saldo.gozados + saldo.marcados} já usados, ${saldo.vendidos} vendidos, restam ${saldo.restante} dias"
                }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CicloFeriasSelector(
    ciclos: List<CicloComSaldo>,
    selecionado: CicloComSaldo?,
    habilitado: Boolean,
    onSelecionar: (CicloComSaldo) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded && habilitado,
        onExpandedChange = { if (habilitado) expanded = it },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selecionado?.let { rotuloCicloFerias(it) } ?: "Selecione um ciclo",
            onValueChange = {},
            readOnly = true,
            enabled = habilitado,
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded && habilitado) },
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, habilitado)
                .fillMaxWidth()
                .semantics { contentDescription = "Ciclo de férias" }
        )

        ExposedDropdownMenu(
            expanded = expanded && habilitado,
            onDismissRequest = { expanded = false }
        ) {
            ciclos.forEach { ciclo ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = rotuloCicloFerias(ciclo),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    onClick = {
                        onSelecionar(ciclo)
                        expanded = false
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatePickerDialogWrapper(
    initialDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialDate.toDatePickerMillis()
    )

    ThemedDatePickerDialog(
        state = datePickerState,
        onConfirm = {
            datePickerState.selectedDateMillis
                ?.toLocalDateFromDatePicker()
                ?.let(onDateSelected)

            onDismiss()
        },
        onDismiss = onDismiss
    )
}

@Composable
private fun TimePickerDialogWrapper(
    initialTime: LocalTime,
    onTimeSelected: (LocalTime) -> Unit,
    onDismiss: () -> Unit
) {
    TimePickerDialog(
        titulo = stringResource(R.string.ausencia_selecione_horario),
        horaInicial = initialTime,
        onConfirm = onTimeSelected,
        onDismiss = onDismiss
    )
}
