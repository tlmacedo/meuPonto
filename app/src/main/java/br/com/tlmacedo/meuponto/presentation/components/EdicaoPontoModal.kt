// app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/EdicaoPontoModal.kt

package br.com.tlmacedo.meuponto.presentation.components

import br.com.tlmacedo.meuponto.presentation.theme.corSaida
import br.com.tlmacedo.meuponto.presentation.theme.corEntrada
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import br.com.tlmacedo.meuponto.presentation.components.ocr.VarreduraOcr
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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPrincipal
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.components.botoes.DialogoSairSemSalvar
import androidx.compose.ui.window.DialogProperties
import br.com.tlmacedo.meuponto.domain.model.MotivoEdicao
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.TipoNsr
import br.com.tlmacedo.meuponto.domain.model.TipoPonto
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedIconTile
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.presentation.components.theme.safeDialogBounds
import coil.compose.AsyncImage
import coil.request.ImageRequest
import java.io.File
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * Modal/Popup para edição de um registro de ponto.
 *
 * Exibe um dialog sobreposto à tela ativa, permitindo:
 * - Alterar a hora do ponto
 * - Informar/alterar o NSR
 * - Selecionar o motivo da alteração (obrigatório)
 * - Detalhar o motivo (quando exigido)
 *
 * @param ponto Ponto a ser editado
 * @param tipo Entrada ou saída, calculado pelo índice do ponto no dia; define o título e a cor
 * @param onDismiss Callback ao fechar o dialog
 * @param onConfirmar Callback ao confirmar a edição
 * @param isSaving Se está processando a gravação
 * @param mostrarNsr Se deve exibir o campo NSR
 *
 * @author Thiago
 * @since 7.1.0
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EdicaoModal(
    ponto: Ponto,
    tipo: TipoPonto,
    onDismiss: () -> Unit,
    onConfirmar: (hora: LocalTime, nsr: String?, motivo: MotivoEdicao, detalhes: String?, observacao: String?) -> Unit,
    isSaving: Boolean = false,
    mostrarNsr: Boolean = false,
    nsrHabilitado: Boolean = false,
    tipoNsr: TipoNsr = TipoNsr.NUMERICO,
    fotoHabilitada: Boolean = false,
    fotoUri: android.net.Uri? = null,
    fotoPathAbsoluto: String? = null,
    fotoRemovida: Boolean = false,
    isProcessingOcr: Boolean = false,
    comentarioHabilitado: Boolean = true,
    onCapturarFoto: () -> Unit = {},
    onRemoverFoto: () -> Unit = {},
    onReprocessarOcr: () -> Unit = {}
) {
    var hora by remember { mutableStateOf(ponto.hora) }
    var nsr by remember { mutableStateOf(ponto.nsr ?: "") }
    var observacao by remember { mutableStateOf(ponto.observacao ?: "") }
    var motivoSelecionado by remember { mutableStateOf(MotivoEdicao.NENHUM) }
    var detalhes by remember { mutableStateOf("") }
    var mostrarTimePicker by remember { mutableStateOf(false) }
    var expandedDropdown by remember { mutableStateOf(false) }
    var motivoTocado by remember { mutableStateOf(false) }
    LaunchedEffect(expandedDropdown) { if (expandedDropdown) motivoTocado = true }

    var nsrAutoFilled by remember { mutableStateOf(ponto.nsrAutoFilled) }
    var horaAutoFilled by remember { mutableStateOf(ponto.horaAutoFilled) }
    var dataAutoFilled by remember { mutableStateOf(ponto.dataAutoFilled) }

    val corPrincipal = if (tipo == TipoPonto.ENTRADA) corEntrada() else corSaida()
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }

    // Validações
    val motivoValido = when {
        motivoSelecionado == MotivoEdicao.NENHUM -> false
        motivoSelecionado == MotivoEdicao.OUTRO -> detalhes.trim().length >= 5
        motivoSelecionado.requerDetalhes -> detalhes.trim().length >= 5
        else -> true
    }
    val podeSalvar = motivoValido && !isSaving && (!nsrHabilitado || nsr.isNotBlank())

    // Dialog do TimePicker
    if (mostrarTimePicker) {
        TimePickerDialog(
            titulo = stringResource(R.string.comp_alterar_horario),
            horaInicial = hora,
            onConfirm = { novaHora ->
                if (novaHora != hora) {
                    hora = novaHora
                    horaAutoFilled = false
                }
                mostrarTimePicker = false
            },
            onDismiss = {
                mostrarTimePicker = false
            }
        )
    }

    // Alterações não salvas: Cancelar, o X e o voltar perguntam antes de descartar (padrão de salvar, C-92).
    val totalAlteracoes = contarAlteracoesEdicaoPonto(
        horaOriginal = ponto.hora, horaAtual = hora, nsrOriginal = ponto.nsr, nsrAtual = nsr,
        observacaoOriginal = ponto.observacao, observacaoAtual = observacao,
        motivo = motivoSelecionado, detalhes = detalhes, fotoAlterada = fotoUri != null || fotoRemovida
    )
    var pedindoSaida by remember { mutableStateOf(false) }
    fun pedirParaFechar() { if (totalAlteracoes > 0) pedindoSaida = true else onDismiss() }
    fun salvar() {
        onConfirmar(
            hora, nsr.ifBlank { null }, motivoSelecionado,
            if (detalhes.isBlank()) null else detalhes.trim(), observacao.ifBlank { null }
        )
    }
    if (pedindoSaida) {
        DialogoSairSemSalvar(
            quantidade = totalAlteracoes,
            podeSalvar = podeSalvar,
            onSalvarESair = { pedindoSaida = false; salvar() },
            onContinuar = { pedindoSaida = false },
            onDescartar = { pedindoSaida = false; onDismiss() }
        )
    }

    Dialog(
        onDismissRequest = { if (!isSaving) pedirParaFechar() },
        properties = DialogProperties(
            dismissOnBackPress = !isSaving,
            dismissOnClickOutside = !isSaving,
            usePlatformDefaultWidth = false
        )
    ) {
        ThemedOutlinedSurface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .wrapContentHeight()
                .safeDialogBounds(horizontal = 16.dp, vertical = 16.dp),
            shape = RoundedCornerShape(28.dp),
            accentColor = corPrincipal
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
            ) {
                // HEADER
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ThemedIconTile(
                            icon = IconesApp.Editar,
                            tint = corPrincipal,
                            size = 48.dp,
                            iconSize = 23.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.comp_editar, stringResource(tipo.rotuloRes())),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = ponto.dataHora.format(dateFormatter),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (dataAutoFilled) {
                                Icon(
                                    imageVector = IconesApp.Sugestao,
                                    contentDescription = stringResource(R.string.comp_extraido_do_comprovante),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    if (!isSaving) {
                        IconButton(onClick = ::pedirParaFechar) {
                            Icon(IconesApp.Fechar, contentDescription = stringResource(R.string.comp_fechar))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // HORA (Igual ao RegistrarPontoModal)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !isSaving, role = Role.Button) { mostrarTimePicker = true }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = hora.format(timeFormatter),
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            IconesApp.Editar,
                            contentDescription = stringResource(R.string.comp_editar_horario),
                            tint = corPrincipal.copy(alpha = 0.6f),
                            modifier = Modifier.size(24.dp)
                        )
                        if (horaAutoFilled) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = IconesApp.Sugestao,
                                contentDescription = stringResource(R.string.comp_extraido_do_comprovante),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.comp_toque_para_ajustar_o_horario),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // FOTO (Igual ao RegistrarPontoModal)
                if (fotoHabilitada) {
                    Text(
                        text = stringResource(R.string.comp_foto_do_comprovante),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    val temNovaFoto = fotoUri != null
                    val temFotoExistente =
                        !fotoRemovida && !fotoPathAbsoluto.isNullOrBlank() && File(fotoPathAbsoluto).exists()

                    if (temNovaFoto || temFotoExistente) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(12.dp))
                        ) {
                            AsyncImage(
                                model = if (temNovaFoto) {
                                    ImageRequest.Builder(LocalContext.current)
                                        .data(fotoUri)
                                        .allowHardware(true)
                                        .build()
                                } else {
                                    val f = File(fotoPathAbsoluto!!)
                                    ImageRequest.Builder(LocalContext.current)
                                        .data(f)
                                        .diskCacheKey("${f.absolutePath}_${f.lastModified()}")
                                        .memoryCacheKey("${f.absolutePath}_${f.lastModified()}")
                                        .allowHardware(true)
                                        .build()
                                },
                                contentDescription = stringResource(R.string.comp_comprovante),
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(role = Role.Button) { onRemoverFoto() },
                            ) {
                                Icon(
                                    IconesApp.Lixeira,
                                    contentDescription = stringResource(R.string.comp_remover_foto),
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(6.dp)
                                )
                            }

                            // Botão Tirar Outra Foto (Câmera) - Adicionado
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 8.dp, end = 88.dp)
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(enabled = !isProcessingOcr, role = Role.Button) { onCapturarFoto() },
                            ) {
                                Icon(
                                    IconesApp.AdicionarFoto,
                                    contentDescription = stringResource(R.string.comp_substituir_foto),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(6.dp)
                                )
                            }

                            // Botão Reprocessar OCR - Adicionado
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 8.dp, end = 48.dp)
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(enabled = !isProcessingOcr, role = Role.Button) { onReprocessarOcr() },
                            ) {
                                Icon(
                                    IconesApp.Reiniciar,
                                    contentDescription = stringResource(R.string.comp_reprocessar_ocr),
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(6.dp)
                                )
                            }

                            if (isProcessingOcr) {
                                VarreduraOcr(accentColor = corPrincipal, modifier = Modifier.fillMaxSize())
                            }
                        }
                    } else {
                        OutlinedCard(
                            onClick = onCapturarFoto,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.outlinedCardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    IconesApp.AdicionarFoto,
                                    contentDescription = null,
                                    tint = corPrincipal
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.comp_tirar_ou_selecionar_foto),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = corPrincipal
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }

                // NSR
                if (nsrHabilitado) {
                    CleanOutlinedTextField(
                        value = nsr,
                        onValueChange = {
                            nsr = it
                            nsrAutoFilled = false
                        },
                        label = stringResource(R.string.comp_nsr),
                        placeholder = stringResource(R.string.comp_numero_sequencial_de_registro),
                        required = true,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (tipoNsr == TipoNsr.NUMERICO) KeyboardType.Number else KeyboardType.Text
                        ),
                        leadingIcon = { Icon(IconesApp.Numero, contentDescription = null) },
                        trailingIcon = if (nsrAutoFilled) {
                            {
                                Icon(
                                    imageVector = IconesApp.Sugestao,
                                    contentDescription = stringResource(R.string.comp_extraido_do_comprovante),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else null,
                        enabled = !isSaving
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                }

                // OBSERVAÇÃO (se habilitada)
                if (comentarioHabilitado) {
                    CleanOutlinedTextField(
                        value = observacao,
                        onValueChange = { observacao = it },
                        label = stringResource(R.string.comp_observacao),
                        placeholder = stringResource(R.string.comp_adicione_um_comentario_opcional),
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 4,
                        leadingIcon = {
                            Icon(
                                IconesApp.Observacao,
                                contentDescription = stringResource(R.string.comp_campo_observacao)
                            )
                        },
                        enabled = !isSaving
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                }

                // MOTIVO (Essencial para edição)
                Text(
                    text = stringResource(R.string.comp_motivo_da_alteracao),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                ExposedDropdownMenuBox(
                    expanded = expandedDropdown,
                    onExpandedChange = { expandedDropdown = it }
                ) {
                    OutlinedTextField(
                        value = if (motivoSelecionado == MotivoEdicao.NENHUM) "" else stringResource(motivoSelecionado.rotuloRes()),
                        onValueChange = {},
                        readOnly = true,
                        singleLine = true,
                        label = if (expandedDropdown || motivoSelecionado != MotivoEdicao.NENHUM) {
                            { Text(stringResource(R.string.comp_motivo), maxLines = 1) }
                        } else {
                            null
                        },
                        placeholder = if (!expandedDropdown && motivoSelecionado == MotivoEdicao.NENHUM) {
                            { Text(stringResource(R.string.comp_motivo), maxLines = 1) }
                        } else {
                            null
                        },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedDropdown)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                        isError = motivoTocado && !expandedDropdown && motivoSelecionado == MotivoEdicao.NENHUM,
                        enabled = !isSaving
                    )

                    ExposedDropdownMenu(
                        expanded = expandedDropdown,
                        onDismissRequest = { expandedDropdown = false }
                    ) {
                        MotivoEdicao.entries
                            .filter { it != MotivoEdicao.NENHUM }
                            .forEach { motivo ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = stringResource(motivo.rotuloRes()),
                                                style = MaterialTheme.typography.bodyLarge
                                            )
                                            if (motivo.requerDetalhes) {
                                                Text(
                                                    text = stringResource(R.string.comp_requer_detalhamento),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        motivoSelecionado = motivo
                                        expandedDropdown = false
                                    }
                                )
                            }
                    }
                }

                if (motivoSelecionado.requerDetalhes || motivoSelecionado == MotivoEdicao.OUTRO) {
                    Spacer(modifier = Modifier.height(20.dp))

                    CleanOutlinedTextField(
                        value = detalhes,
                        onValueChange = { detalhes = it },
                        label = stringResource(R.string.comp_detalhes),
                        placeholder = stringResource(R.string.comp_descreva_o_motivo_min_5_caracteres),
                        required = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 100.dp),
                        maxLines = 4,
                        isError = detalhes.isNotEmpty() && detalhes.trim().length < 5,
                        supportingText = {
                            Text(stringResource(R.string.comp_minimo_de_5_caracteres_5, detalhes.length))
                        },
                        enabled = !isSaving
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))

                // AÇÕES (padrão: "Cancelar" em texto + "Salvar" principal verde, sem cor por tipo de ponto)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    BotaoTexto(texto = stringResource(R.string.comp_cancelar), onClick = ::pedirParaFechar, enabled = !isSaving)
                    BotaoPrincipal(
                        texto = if (isSaving) stringResource(R.string.comp_salvando) else stringResource(R.string.comp_salvar),
                        onClick = ::salvar,
                        enabled = podeSalvar
                    )
                }
            }
        }
    }
}
