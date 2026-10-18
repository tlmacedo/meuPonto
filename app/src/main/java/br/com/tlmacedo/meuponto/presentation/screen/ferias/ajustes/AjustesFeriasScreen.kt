package br.com.tlmacedo.meuponto.presentation.screen.ferias.ajustes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.selection.toggleable
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.domain.usecase.ferias.CicloComSaldo
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.TelaAdaptativa
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTokens
import br.com.tlmacedo.meuponto.presentation.theme.TipoConteudo
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val FORMATO_DATA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

private const val ROTULO_TODOS = "Controlar todos os ciclos"

private const val TEXTO_CORTE =
    "Ciclos anteriores ao escolhido ficam fora dos alertas e do saldo. Você pode mudar isso depois."

private fun CicloComSaldo.rotulo(): String =
    "Ciclo ${ciclo.numero} · início ${ciclo.inicioAquisitivo.format(FORMATO_DATA)}"

/** Tela de ajustes de férias: carrega o estado via ViewModel e delega a [AjustesFeriasContent]. */
@Composable
fun AjustesFeriasScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AjustesFeriasViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                is AjustesFeriasEvento.Mensagem -> snackbarHostState.showSnackbar(evento.texto)
            }
        }
    }

    AjustesFeriasContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onDefinirCorte = viewModel::definirCorte,
        onIgnorar = viewModel::ignorar,
        onReativar = viewModel::reativar,
        onTentarNovamente = viewModel::recarregar,
        modifier = modifier
    )
}

/** Conteúdo puro dos ajustes de férias (sem Hilt), usado pela tela e por capturas de tela. */
@Composable
fun AjustesFeriasContent(
    uiState: AjustesFeriasUiState,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onDefinirCorte: (LocalDate?) -> Unit,
    onIgnorar: (CicloComSaldo, String?) -> Unit,
    onReativar: (CicloComSaldo) -> Unit,
    onTentarNovamente: () -> Unit,
    modifier: Modifier = Modifier
) {
    val adaptive = LocalAdaptiveInfo.current

    TelaAdaptativa(
        modifier = modifier,
        tipo = TipoConteudo.Lista,
        topBar = {
            MeuPontoTopBar(title = "Ajustes de férias", showBackButton = true, onBackClick = onNavigateBack)
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) {
        when {
            uiState.carregando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            uiState.erro != null -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(adaptive.screenHorizontalPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(uiState.erro, style = MaterialTheme.typography.bodyMedium)
                Button(onClick = onTentarNovamente, modifier = Modifier.heightIn(min = 48.dp)) { Text("Tentar de novo") }
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = adaptive.screenHorizontalPadding, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "corte") {
                    SecaoCorte(
                        ciclos = uiState.ciclos,
                        controlarAPartirDe = uiState.controlarAPartirDe,
                        habilitado = !uiState.salvando,
                        mensagem = uiState.mensagem.takeIf { uiState.origemMensagem == OrigemMensagemAjustes.CORTE },
                        onDefinirCorte = onDefinirCorte
                    )
                }

                item(key = "ignorar_titulo") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Ignorar um ciclo específico",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Um ciclo ignorado não entra nos alertas nem no saldo. Você pode reativá-lo quando quiser.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        MensagemFalha(uiState.mensagem.takeIf { uiState.origemMensagem == OrigemMensagemAjustes.CICLOS })
                    }
                }

                if (uiState.ciclos.isEmpty()) {
                    item(key = "ciclos_vazio") {
                        Text(
                            text = "Nenhum ciclo ainda. Informe a data de admissão no emprego para o app calcular os ciclos.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(uiState.ciclos, key = { "ciclo_${it.ciclo.id ?: it.ciclo.inicioAquisitivo}" }) { ciclo ->
                    LinhaCiclo(
                        ciclo = ciclo,
                        habilitado = !uiState.salvando,
                        onIgnorar = onIgnorar,
                        onReativar = onReativar
                    )
                }

                item(key = "avisos") { SecaoAvisosEmBreve() }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SecaoCorte(
    ciclos: List<CicloComSaldo>,
    controlarAPartirDe: LocalDate?,
    habilitado: Boolean,
    mensagem: String?,
    onDefinirCorte: (LocalDate?) -> Unit
) {
    var expandido by rememberSaveable { mutableStateOf(false) }
    val atual = when {
        controlarAPartirDe == null -> ROTULO_TODOS
        else -> ciclos.firstOrNull { it.ciclo.inicioAquisitivo == controlarAPartirDe }?.rotulo()
            ?: "A partir de ${controlarAPartirDe.format(FORMATO_DATA)}"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(MeuPontoTokens.Raio.Card),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Controlar a partir de",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            ExposedDropdownMenuBox(
                expanded = expandido && habilitado,
                onExpandedChange = { if (habilitado) expandido = it }
            ) {
                OutlinedTextField(
                    value = atual,
                    onValueChange = {},
                    readOnly = true,
                    enabled = habilitado,
                    label = { Text("Início do controle") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandido) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(expanded = expandido && habilitado, onDismissRequest = { expandido = false }) {
                    DropdownMenuItem(
                        text = { Text(ROTULO_TODOS) },
                        onClick = { expandido = false; onDefinirCorte(null) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    ciclos.forEach { c ->
                        DropdownMenuItem(
                            text = { Text(c.rotulo()) },
                            onClick = { expandido = false; onDefinirCorte(c.ciclo.inicioAquisitivo) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
            Text(
                text = TEXTO_CORTE,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            MensagemFalha(mensagem)
        }
    }
}

@Composable
private fun LinhaCiclo(
    ciclo: CicloComSaldo,
    habilitado: Boolean,
    onIgnorar: (CicloComSaldo, String?) -> Unit,
    onReativar: (CicloComSaldo) -> Unit
) {
    var pedindoMotivo by rememberSaveable { mutableStateOf(false) }
    val porCorte = ciclo.ignoradoPorCorte
    val ligado = ciclo.ciclo.estaIgnorado
    val rotulo = ciclo.rotulo()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(MeuPontoTokens.Raio.Medio),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .toggleable(
                    value = ligado,
                    enabled = habilitado && !porCorte,
                    role = Role.Switch,
                    onValueChange = { novo -> if (novo) pedindoMotivo = true else onReativar(ciclo) }
                )
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(rotulo, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                val apoio = when {
                    porCorte -> "Ignorado pelo ponto de corte"
                    ciclo.ciclo.ignorado -> ciclo.ciclo.motivoIgnorado?.let { "Ignorado: $it" } ?: "Ignorado"
                    else -> "Ignorar"
                }
                Text(
                    text = apoio,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            // O toque é tratado pela linha inteira (toggleable); o Switch só mostra o estado.
            Switch(checked = ligado, onCheckedChange = null, enabled = habilitado && !porCorte)
        }
    }

    if (pedindoMotivo) {
        DialogoMotivo(
            rotuloCiclo = rotulo,
            onConfirmar = { motivo -> pedindoMotivo = false; onIgnorar(ciclo, motivo) },
            onDismiss = { pedindoMotivo = false }
        )
    }
}

@Composable
private fun DialogoMotivo(rotuloCiclo: String, onConfirmar: (String?) -> Unit, onDismiss: () -> Unit) {
    var motivo by rememberSaveable { mutableStateOf("") }
    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ignorar ciclo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "$rotuloCiclo deixa de entrar nos alertas e no saldo. Informar um motivo é opcional.",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = motivo,
                    onValueChange = { if (it.length <= 120) motivo = it },
                    label = { Text("Motivo (opcional)") },
                    placeholder = { Text("Ex.: quitado fora do app") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirmar(motivo.trim().ifEmpty { null }) },
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Ignorar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancelar") }
        }
    )
}

@Composable
private fun SecaoAvisosEmBreve() {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "Avisos de férias",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "Em breve",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MensagemFalha(texto: String?) {
    if (texto == null) return
    Text(
        text = texto,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    )
}
