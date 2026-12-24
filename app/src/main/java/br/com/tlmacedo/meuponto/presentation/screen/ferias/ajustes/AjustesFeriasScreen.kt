package br.com.tlmacedo.meuponto.presentation.screen.ferias.ajustes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.domain.usecase.ferias.CicloComSaldo
import br.com.tlmacedo.meuponto.presentation.components.LinhaSwitch
import br.com.tlmacedo.meuponto.presentation.components.MensagemErroAnunciada
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.rememberEmpregoAtivoBarra
import br.com.tlmacedo.meuponto.presentation.components.TelaAdaptativa
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPrincipal
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoSelecao
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoTexto
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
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
        // A logo vem da Screen (com Hilt) para o Content continuar renderizável nas capturas.
        logoEmprego = rememberEmpregoAtivoBarra().logo,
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
    logoEmprego: String? = null,
    modifier: Modifier = Modifier
) {
    val adaptive = LocalAdaptiveInfo.current

    TelaAdaptativa(
        modifier = modifier,
        tipo = TipoConteudo.Lista,
        topBar = {
            MeuPontoTopBar(logo = logoEmprego, title = "Ajustes de férias", showBackButton = true, onBackClick = onNavigateBack)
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
                BotaoPrincipal(texto = "Tentar de novo", onClick = onTentarNovamente)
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
                        MensagemErroAnunciada(uiState.mensagem.takeIf { uiState.origemMensagem == OrigemMensagemAjustes.CICLOS })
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
                if (uiState.ciclos.isNotEmpty()) {
                    item(key = "ciclos") {
                        // Todas as linhas num único cartão neutro, separadas por divisor fino.
                        CartaoNeutroFerias {
                            uiState.ciclos.forEachIndexed { indice, ciclo ->
                                key(ciclo.ciclo.id ?: ciclo.ciclo.inicioAquisitivo) {
                                    if (indice > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    LinhaCiclo(
                                        ciclo = ciclo,
                                        habilitado = !uiState.salvando,
                                        onIgnorar = onIgnorar,
                                        onReativar = onReativar
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "avisos") { SecaoAvisosEmBreve() }
            }
        }
    }
}

/**
 * Cartão neutro do padrão visual (mesma superfície de CartaoNeutro): `surfaceContainerHigh`, borda de 1dp
 * `outlineVariant`, forma `large`. Sem verde; o verde fica só no botão principal.
 */
@Composable
private fun CartaoNeutroFerias(conteudo: @Composable () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column { conteudo() }
    }
}

@Composable
private fun SecaoCorte(
    ciclos: List<CicloComSaldo>,
    controlarAPartirDe: LocalDate?,
    habilitado: Boolean,
    mensagem: String?,
    onDefinirCorte: (LocalDate?) -> Unit
) {
    val atual = when {
        controlarAPartirDe == null -> ROTULO_TODOS
        else -> ciclos.firstOrNull { it.ciclo.inicioAquisitivo == controlarAPartirDe }?.rotulo()
            ?: "A partir de ${controlarAPartirDe.format(FORMATO_DATA)}"
    }
    // Opções: null = controlar todos os ciclos; senão, o início aquisitivo do ciclo escolhido.
    val opcoes: List<CicloComSaldo?> = listOf<CicloComSaldo?>(null) + ciclos

    CartaoNeutroFerias {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Controlar a partir de",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            CampoSelecao(
                valorExibido = atual,
                opcoes = opcoes,
                rotuloDaOpcao = { it?.rotulo() ?: ROTULO_TODOS },
                onSelecionar = { onDefinirCorte(it?.ciclo?.inicioAquisitivo) },
                rotulo = "Início do controle",
                habilitado = habilitado,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = TEXTO_CORTE,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            MensagemErroAnunciada(mensagem)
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

    val apoio = when {
        porCorte -> "Ignorado pelo ponto de corte"
        ciclo.ciclo.ignorado -> ciclo.ciclo.motivoIgnorado?.let { "Ignorado: $it" } ?: "Ignorado"
        else -> "Ignorar"
    }

    // A linha inteira é o alvo de toque (LinhaSwitch): desabilitada com corte; ligar pede motivo, desligar reativa.
    LinhaSwitch(
        titulo = rotulo,
        subtitulo = apoio,
        checked = ligado,
        enabled = habilitado && !porCorte,
        onCheckedChange = { novo -> if (novo) pedindoMotivo = true else onReativar(ciclo) },
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )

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
                CampoTexto(
                    valor = motivo,
                    onValorChange = { if (it.length <= 120) motivo = it },
                    rotulo = "Motivo (opcional)",
                    dica = "Ex.: quitado fora do app",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            BotaoPrincipal(texto = "Ignorar", onClick = { onConfirmar(motivo.trim().ifEmpty { null }) })
        },
        dismissButton = {
            BotaoTexto(texto = "Cancelar", onClick = onDismiss)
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

