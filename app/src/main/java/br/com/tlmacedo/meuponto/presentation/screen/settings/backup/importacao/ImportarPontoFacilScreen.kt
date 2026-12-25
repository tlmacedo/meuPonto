package br.com.tlmacedo.meuponto.presentation.screen.settings.backup.importacao

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportarPontoFacilScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ImportarPontoFacilViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val fileLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { viewModel.onAction(ImportarPontoFacilAction.SelecionarArquivo(it)) }
    }

    val mensagemConcluida = stringResource(R.string.importar_importacao_concluida_2)
    LaunchedEffect(Unit) {
        viewModel.eventos.collectLatest { evento ->
            when (evento) {
                is ImportarPontoFacilEvent.MostrarMensagem -> snackbarHostState.showSnackbar(evento.mensagem)
                ImportarPontoFacilEvent.ImportacaoConcluida -> snackbarHostState.showSnackbar(mensagemConcluida)
            }
        }
    }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = stringResource(R.string.backup_importar_do_ponto_facil), logo = br.com.tlmacedo.meuponto.presentation.components.rememberEmpregoAtivoBarra().logo,
                showBackButton = true,
                onBackClick = onNavigateBack,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier,
    ) { padding ->
        AnimatedContent(
            targetState = uiState.fase,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            label = "fase_importacao",
        ) { fase ->
            when (fase) {
                FaseImportacao.IDLE -> TelaIdle { fileLauncher.launch("application/*") }
                FaseImportacao.PARSEANDO -> TelaCarregando(
                    uiState.mensagemProcessamento
                        ?: stringResource(R.string.importar_processando_arquivo)
                )
                FaseImportacao.PREVIEW -> TelaPreview(
                    uiState = uiState,
                    onAlterarEmprego = { viewModel.onAction(ImportarPontoFacilAction.AlterarEmprego(it)) },
                    onAlterarEstrategia = { viewModel.onAction(ImportarPontoFacilAction.AlterarEstrategia(it)) },
                    onIniciarRevisao = {
                        val empregoId = uiState.empregoSelecionadoId ?: return@TelaPreview
                        viewModel.onAction(
                            ImportarPontoFacilAction.IniciarRevisao(
                                empregoId,
                                uiState.estrategia
                            )
                        )
                    },
                    onCancelar = { viewModel.onAction(ImportarPontoFacilAction.Reiniciar) },
                )

                FaseImportacao.REVISAO -> TelaRevisao(
                    uiState = uiState,
                    pendenciaSelecionada = viewModel.pendenciaSelecionada(),
                    onAbrirPendencia = { data, pendenciaId ->
                        viewModel.onAction(
                            ImportarPontoFacilAction.AbrirPendencia(
                                data,
                                pendenciaId
                            )
                        )
                    },
                    onFecharPendencia = { viewModel.onAction(ImportarPontoFacilAction.FecharPendencia) },
                    onAplicarDecisao = { decisao ->
                        viewModel.onAction(ImportarPontoFacilAction.AplicarDecisao(decisao))
                    },
                    onConcluir = {
                        val empregoId = uiState.empregoSelecionadoId ?: return@TelaRevisao
                        viewModel.onAction(ImportarPontoFacilAction.ConcluirImportacao(empregoId))
                    },
                    onCancelar = { viewModel.onAction(ImportarPontoFacilAction.Reiniciar) },
                )

                FaseImportacao.IMPORTANDO -> TelaCarregando(stringResource(R.string.importar_aplicando_importacao))
                FaseImportacao.CONCLUIDO -> uiState.resultado?.let { resultado ->
                    TelaRelatorio(
                        resultado = resultado,
                        logSalvo = uiState.logSalvo,
                        onConcluir = onNavigateBack,
                        onNovaImportacao = { viewModel.onAction(ImportarPontoFacilAction.Reiniciar) },
                        onCompartilhar = { viewModel.formatarRelatorioTexto(resultado) },
                    )
                } ?: TelaCarregando(stringResource(R.string.importar_finalizando))

                FaseImportacao.ERRO -> TelaErro(
                    mensagemErro = uiState.mensagemErro,
                    onTentarNovamente = { viewModel.onAction(ImportarPontoFacilAction.Reiniciar) },
                    onVoltar = onNavigateBack,
                )
            }
        }
    }
}
