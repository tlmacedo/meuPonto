package br.com.tlmacedo.meuponto.presentation.screen.chamado.create

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.presentation.components.CleanOutlinedTextField
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.components.topbar.rememberEmpregoTopBarState
import br.com.tlmacedo.meuponto.presentation.screen.chamado.ChamadoUiState
import br.com.tlmacedo.meuponto.presentation.screen.chamado.ChamadoViewModel
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import br.com.tlmacedo.meuponto.presentation.util.compartilharPacoteChamado
import br.com.tlmacedo.meuponto.presentation.util.compartilharPacoteChamadoPorEmail
import br.com.tlmacedo.meuponto.presentation.util.compartilharPacoteChamadoPorWhatsApp
import coil.compose.AsyncImage
import coil.request.ImageRequest

@Composable
fun ChamadoCreateScreen(
    onNavigateBack: () -> Unit,
    onNavigateToChamados: () -> Unit = {},
    onNavigateToDetail: (Long) -> Unit = {},
    viewModel: ChamadoViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    ChamadoCreateContent(
        uiState = uiState,
        onBackClick = onNavigateBack,
        onNavigateToChamados = onNavigateToChamados,
        onNavigateToDetail = onNavigateToDetail,
        onSubmit = { titulo, descricao, passos, categoria, prioridade, anexos ->
            viewModel.criarChamado(
                titulo = titulo,
                descricao = descricao,
                passosParaReproduzir = passos,
                categoria = categoria,
                prioridade = prioridade,
                anexos = anexos
            )
        },
        onWhatsAppCompartilhado = { chamadoId ->
            viewModel.onCompartilhamentoWhatsAppIniciado(chamadoId)
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChamadoCreateContent(
    uiState: ChamadoUiState,
    onBackClick: () -> Unit,
    onNavigateToChamados: () -> Unit = {},
    onNavigateToDetail: (Long) -> Unit = {},
    onSubmit: (
        String,
        String,
        String,
        CategoriaChamado,
        PrioridadeChamado,
        List<Uri>
    ) -> Unit,
    onWhatsAppCompartilhado: (Long) -> Unit = {}
) {
    var titulo by remember { mutableStateOf("") }
    var descricao by remember { mutableStateOf("") }
    var passos by remember { mutableStateOf("") }
    var categoria by remember { mutableStateOf(CategoriaChamado.SUPORTE) }
    var prioridade by remember { mutableStateOf(PrioridadeChamado.MEDIA) }
    var anexos by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var chamadoOrigemAplicado by remember { mutableStateOf<Long?>(null) }
    val context = LocalContext.current

    LaunchedEffect(uiState.chamadoOrigemId) {
        val origemId = uiState.chamadoOrigemId
        if (origemId != null && chamadoOrigemAplicado != origemId) {
            titulo = uiState.tituloInicial
            descricao = uiState.descricaoInicial
            categoria = uiState.categoriaInicial
            prioridade = uiState.prioridadeInicial
            chamadoOrigemAplicado = origemId
        }
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(),
        onResult = { uris ->
            anexos = (anexos + uris).distinct().take(5)
        }
    )

    val scrollState = rememberScrollState()

    val topBarState = rememberEmpregoTopBarState()

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = "Novo Chamado",
                subtitle = topBarState.subtitle,
                logo = topBarState.logo,
                showBackButton = true,
                onBackClick = onBackClick
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CleanOutlinedTextField(
                value = titulo,
                onValueChange = { titulo = it },
                label = "Resumo do problema",
                placeholder = "Ex: Não consigo editar um ponto antigo",
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            CleanOutlinedTextField(
                value = descricao,
                onValueChange = { descricao = it },
                label = "O que aconteceu?",
                placeholder = "Descreva detalhadamente o problema...",
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )

            CleanOutlinedTextField(
                value = passos,
                onValueChange = { passos = it },
                label = "Passos para reproduzir",
                placeholder = "1. Abri o histórico\n2. Tentei clicar em...",
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )

            Text("Categoria", style = MaterialTheme.typography.titleSmall)
            CategoryDropdown(
                selected = categoria,
                onSelected = { categoria = it }
            )

            Text("Prioridade", style = MaterialTheme.typography.titleSmall)
            PrioritySegmentedButton(
                selected = prioridade,
                onSelected = { prioridade = it }
            )

            Text("Anexos e Evidências", style = MaterialTheme.typography.titleSmall)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    Card(
                        onClick = {
                            launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        },
                        modifier = Modifier.size(80.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.AttachFile, contentDescription = "Anexar")
                        }
                    }
                }

                items(anexos) { uri ->
                    Box(modifier = Modifier.size(80.dp)) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(uri)
                                .allowHardware(true)
                                .build(),
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(MaterialTheme.shapes.medium),
                            contentScale = ContentScale.Crop
                        )
                        IconButton(
                            onClick = { anexos = anexos - uri },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(20.dp)
                                .background(
                                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f),
                                    CircleShape
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Remover",
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }
            Text(
                text = "${anexos.size}/5 anexos selecionados. Imagens e vídeos são aceitos, até 25 MB por arquivo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (uiState.erro != null) {
                Text(
                    text = uiState.erro!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
                if (uiState.limiteAguardandoValidacaoAtingido) {
                    OutlinedButton(
                        onClick = onNavigateToChamados,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Ver chamados aguardando validação")
                    }
                }
            }

            if (uiState.sucesso != null && uiState.pacote == null && uiState.chamadoCriadoId != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = uiState.sucesso,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        OutlinedButton(
                            onClick = { onNavigateToDetail(uiState.chamadoCriadoId) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Ver chamado")
                        }
                    }
                }
            }

            if (uiState.sucesso != null && uiState.pacote != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = uiState.sucesso,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = uiState.pacote.fileName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    compartilharPacoteChamado(
                                        context,
                                        uiState.pacote.uri,
                                        uiState.pacote.fileName
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Compartilhar")
                            }
                            OutlinedButton(
                                onClick = {
                                    compartilharPacoteChamadoPorEmail(
                                        context,
                                        uiState.pacote.uri,
                                        uiState.pacote.fileName
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Email, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("E-mail")
                            }
                        }
                        Button(
                            onClick = {
                                runCatching {
                                    compartilharPacoteChamadoPorWhatsApp(
                                        context,
                                        uiState.pacote.uri,
                                        uiState.pacote.fileName
                                    )
                                }.onSuccess {
                                    uiState.chamadoCriadoId?.let(
                                        onWhatsAppCompartilhado
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("WhatsApp")
                        }
                        if (uiState.chamadoCriadoId != null) {
                            OutlinedButton(
                                onClick = { onNavigateToDetail(uiState.chamadoCriadoId) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Ver chamado")
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { onSubmit(titulo, descricao, passos, categoria, prioridade, anexos) },
                modifier = Modifier.fillMaxWidth(),
                enabled = titulo.isNotBlank() &&
                        descricao.isNotBlank() &&
                        !uiState.isLoading &&
                        !uiState.limiteAguardandoValidacaoAtingido &&
                        uiState.pacote == null &&
                        uiState.chamadoCriadoId == null
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(if (uiState.envioAutomatico) "Criar chamado" else "Gerar pacote do chamado")
                }
            }

            Text(
                text = if (uiState.envioAutomatico) {
                    "Seu chamado será enviado automaticamente à equipe de suporte. Coletaremos informações do dispositivo para ajudar na análise técnica."
                } else {
                    "Ao enviar, coletaremos automaticamente informações do dispositivo e logs do sistema para ajudar na análise técnica."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun CategoryDropdown(
    selected: CategoriaChamado,
    onSelected: (CategoriaChamado) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(selected.label)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.fillMaxWidth()
        ) {
            CategoriaChamado.entries.forEach { cat ->
                DropdownMenuItem(
                    text = { Text(cat.label) },
                    onClick = {
                        onSelected(cat)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrioritySegmentedButton(
    selected: PrioridadeChamado,
    onSelected: (PrioridadeChamado) -> Unit
) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        PrioridadeChamado.entries.forEachIndexed { index, prioridade ->
            SegmentedButton(
                selected = selected == prioridade,
                onClick = { onSelected(prioridade) },
                shape = SegmentedButtonDefaults.itemShape(
                    index = index,
                    count = PrioridadeChamado.entries.size
                )
            ) {
                Text(prioridade.label)
            }
        }
    }
}

//@Preview(showBackground = true)
@Composable
fun ChamadoCreateContentPreview() {
    MeuPontoTheme {
        ChamadoCreateContent(
            uiState = ChamadoUiState(),
            onBackClick = {},
            onSubmit = { _, _, _, _, _, _ -> }
        )
    }
}
