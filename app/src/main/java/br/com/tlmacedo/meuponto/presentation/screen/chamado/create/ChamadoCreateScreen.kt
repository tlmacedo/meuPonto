package br.com.tlmacedo.meuponto.presentation.screen.chamado.create

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPrincipal
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoSelecao
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoTexto
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.components.topbar.rememberEmpregoTopBarState
import br.com.tlmacedo.meuponto.presentation.screen.chamado.ChamadoUiState
import br.com.tlmacedo.meuponto.presentation.screen.chamado.ChamadoViewModel
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.theme.warningContainerColor
import br.com.tlmacedo.meuponto.presentation.util.compartilharPacoteChamado
import br.com.tlmacedo.meuponto.presentation.util.compartilharPacoteChamadoPorEmail
import br.com.tlmacedo.meuponto.presentation.util.compartilharPacoteChamadoPorWhatsApp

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
        onResult = { uris -> anexos = (anexos + uris).distinct().take(MAX_ANEXOS) }
    )

    val topBarState = rememberEmpregoTopBarState()

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = stringResource(R.string.chamado_criar_titulo),
                subtitle = topBarState.subtitle,
                logo = topBarState.logo,
                showBackButton = true,
                onBackClick = onBackClick
            )
        }
    ) { paddingValues ->
        ChamadoCreateCorpo(
            uiState = uiState,
            titulo = titulo, onTituloChange = { titulo = it },
            descricao = descricao, onDescricaoChange = { descricao = it },
            passos = passos, onPassosChange = { passos = it },
            categoria = categoria, onCategoriaChange = { categoria = it },
            prioridade = prioridade, onPrioridadeChange = { prioridade = it },
            anexos = anexos,
            onAnexar = {
                launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
            },
            onRemoverAnexo = { anexos = anexos - it },
            onNavigateToChamados = onNavigateToChamados,
            onNavigateToDetail = onNavigateToDetail,
            onSubmit = { onSubmit(titulo, descricao, passos, categoria, prioridade, anexos) },
            onCompartilhar = {
                uiState.pacote?.let { compartilharPacoteChamado(context, it.uri, it.fileName) }
            },
            onEmail = {
                uiState.pacote?.let { compartilharPacoteChamadoPorEmail(context, it.uri, it.fileName) }
            },
            onWhatsApp = {
                uiState.pacote?.let { pacote ->
                    runCatching {
                        compartilharPacoteChamadoPorWhatsApp(context, pacote.uri, pacote.fileName)
                    }.onSuccess {
                        uiState.chamadoCriadoId?.let(onWhatsAppCompartilhado)
                    }
                }
            },
            modifier = Modifier.padding(paddingValues),
        )
    }
}

/**
 * Corpo sem estado da tela (formulário rolável + barra fixa no rodapé), sem Hilt: usado pela tela e pelas capturas.
 * Os valores dos campos vêm de fora; a regra de habilitar o botão é a mesma de antes.
 */
@Composable
internal fun ChamadoCreateCorpo(
    uiState: ChamadoUiState,
    titulo: String,
    onTituloChange: (String) -> Unit,
    descricao: String,
    onDescricaoChange: (String) -> Unit,
    passos: String,
    onPassosChange: (String) -> Unit,
    categoria: CategoriaChamado,
    onCategoriaChange: (CategoriaChamado) -> Unit,
    prioridade: PrioridadeChamado,
    onPrioridadeChange: (PrioridadeChamado) -> Unit,
    anexos: List<Uri>,
    onAnexar: () -> Unit,
    onRemoverAnexo: (Uri) -> Unit,
    onNavigateToChamados: () -> Unit,
    onNavigateToDetail: (Long) -> Unit,
    onSubmit: () -> Unit,
    onCompartilhar: () -> Unit,
    onEmail: () -> Unit,
    onWhatsApp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Com fonte grande a nota sai da barra fixa e vai para o fim da rolagem, para a barra não ocupar a tela.
    val fonteGrande = LocalDensity.current.fontScale > 1.3f
    val nota = stringResource(
        if (uiState.envioAutomatico) R.string.chamado_nota_envio_automatico
        else R.string.chamado_nota_envio_pacote
    )
    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CartaoChamado {
                TituloCartaoChamado(IconesApp.Documento, stringResource(R.string.chamado_secao_problema))
                CampoTexto(
                    valor = titulo,
                    onValorChange = onTituloChange,
                    rotulo = stringResource(R.string.chamado_campo_resumo),
                    dica = stringResource(R.string.chamado_dica_resumo),
                )
                CampoTexto(
                    valor = descricao,
                    onValorChange = onDescricaoChange,
                    rotulo = stringResource(R.string.chamado_campo_descricao),
                    dica = stringResource(R.string.chamado_dica_descricao),
                    maxLinhas = 6,
                )
                CampoTexto(
                    valor = passos,
                    onValorChange = onPassosChange,
                    rotulo = stringResource(R.string.chamado_passos),
                    dica = stringResource(R.string.chamado_dica_passos),
                    maxLinhas = 5,
                )
            }

            CartaoChamado {
                TituloCartaoChamado(IconesApp.Pasta, stringResource(R.string.chamado_secao_classificacao))
                CategoriaCampo(selecionada = categoria, onSelecionada = onCategoriaChange)
                Text(stringResource(R.string.chamado_prioridade), style = MaterialTheme.typography.labelLarge)
                SeletorPrioridade(selecionada = prioridade, onSelecionada = onPrioridadeChange)
            }

            AnexosChamadoCard(anexos = anexos, onAnexar = onAnexar, onRemover = onRemoverAnexo)

            if (uiState.erro != null) {
                AvisoErroChamado(
                    mensagem = uiState.erro,
                    onVerAguardando = if (uiState.limiteAguardandoValidacaoAtingido) onNavigateToChamados else null,
                )
            }

            // Sucesso sem pacote (envio automático) ou com pacote (fluxo ZIP): mesmo cartão neutro.
            if (uiState.sucesso != null && (uiState.pacote != null || uiState.chamadoCriadoId != null)) {
                SucessoChamadoCard(
                    mensagem = uiState.sucesso,
                    pacote = uiState.pacote,
                    onCompartilhar = onCompartilhar,
                    onEmail = onEmail,
                    onWhatsApp = onWhatsApp,
                    onVerChamado = uiState.chamadoCriadoId?.let { id -> { onNavigateToDetail(id) } },
                )
            }

            if (fonteGrande) {
                Text(
                    text = nota,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        BarraChamado(
            textoBotao = stringResource(
                if (uiState.envioAutomatico) R.string.chamado_botao_criar else R.string.chamado_botao_gerar_pacote
            ),
            enviando = uiState.isLoading,
            // Regra de habilitar inalterada; em sucesso (pacote ou chamado criado) a barra fica desabilitada.
            habilitado = titulo.isNotBlank() &&
                descricao.isNotBlank() &&
                !uiState.isLoading &&
                !uiState.limiteAguardandoValidacaoAtingido &&
                uiState.pacote == null &&
                uiState.chamadoCriadoId == null,
            nota = if (fonteGrande) null else nota,
            onClick = onSubmit,
        )
    }
}

/** Barra fixa no rodapé: nota de coleta de dados e o único botão verde da tela; acompanha o teclado. */
@Composable
private fun BarraChamado(
    textoBotao: String,
    enviando: Boolean,
    habilitado: Boolean,
    nota: String?,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .imePadding(),
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(
            modifier = Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (nota != null) {
                Text(
                    text = nota,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            // Decisão: sem spinner no botão padrão; durante o envio o texto vira "Enviando…".
            BotaoPrincipal(
                texto = if (enviando) stringResource(R.string.chamado_enviando) else textoBotao,
                onClick = onClick,
                enabled = habilitado,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Erro em aviso âmbar (warning), nunca vermelho; botão secundário quando há limite de chamados em validação. */
@Composable
private fun AvisoErroChamado(mensagem: String, onVerAguardando: (() -> Unit)?) {
    val cor = MaterialTheme.appColors.warning
    Surface(
        shape = MaterialTheme.shapes.large,
        color = warningContainerColor(),
        border = BorderStroke(1.dp, cor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(IconesApp.Alerta, contentDescription = null, tint = cor, modifier = Modifier.size(22.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        stringResource(R.string.chamado_nao_foi_possivel_criar),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        mensagem,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            if (onVerAguardando != null) {
                BotaoSecundario(
                    texto = stringResource(R.string.chamado_ver_aguardando_validacao),
                    onClick = onVerAguardando,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** Categoria: campo da família `campos/` que abre um menu com as opções. */
@Composable
internal fun CategoriaCampo(
    selecionada: CategoriaChamado,
    onSelecionada: (CategoriaChamado) -> Unit,
) {
    var expandido by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth()) {
        CampoSelecao(
            valorExibido = stringResource(selecionada.rotuloRes()),
            onClick = { expandido = true },
            rotulo = stringResource(R.string.chamado_categoria),
        )
        DropdownMenu(expanded = expandido, onDismissRequest = { expandido = false }) {
            CategoriaChamado.entries.forEach { cat ->
                DropdownMenuItem(
                    text = { Text(stringResource(cat.rotuloRes())) },
                    onClick = {
                        onSelecionada(cat)
                        expandido = false
                    }
                )
            }
        }
    }
}

/**
 * Seletor neutro de prioridade: sem cor por prioridade; a selecionada ganha borda e texto em Pergaminho
 * (acento secundário) e leitura de acessibilidade "selecionado". Com fonte grande (> 1.3) vira 2 x 2 para o texto
 * não quebrar letra por letra em 360dp.
 */
@Composable
internal fun SeletorPrioridade(
    selecionada: PrioridadeChamado,
    onSelecionada: (PrioridadeChamado) -> Unit,
) {
    val grande = LocalDensity.current.fontScale > 1.3f
    val linhas = PrioridadeChamado.entries.chunked(if (grande) 2 else PrioridadeChamado.entries.size)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        linhas.forEach { linha ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                linha.forEach { p ->
                    val ativa = p == selecionada
                    Surface(
                        onClick = { onSelecionada(p) },
                        shape = MaterialTheme.shapes.medium,
                        color = if (ativa) MaterialTheme.colorScheme.surfaceContainerHighest
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = if (ativa) BorderStroke(2.dp, acentoSecundario())
                        else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .semantics { role = Role.RadioButton; this.selected = ativa },
                    ) {
                        Text(
                            text = stringResource(p.rotuloRes()),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (ativa) acentoSecundario() else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp),
                        )
                    }
                }
            }
        }
    }
}
