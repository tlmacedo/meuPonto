package br.com.tlmacedo.meuponto.presentation.screen.settings.comprovantes

import android.content.Intent
import android.widget.Toast
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.FotoComprovante
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.SelectionTopAppBar
import br.com.tlmacedo.meuponto.presentation.components.campos.CalendarioPadraoPeriodo
import br.com.tlmacedo.meuponto.presentation.components.campos.SelecaoPeriodo
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.util.criarIntentCompartilhamento
import br.com.tlmacedo.meuponto.presentation.util.criarIntentCompartilhamentoMultiplo
import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import br.com.tlmacedo.meuponto.presentation.util.prepararArquivoParaCompartilhar
import br.com.tlmacedo.meuponto.util.foto.ExifDataWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun ComprovantesScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ComprovantesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // Calendário aberto pelo botão "Alterar Período" do vazio (o campo de período tem o seu próprio).
    var mostrarCalendario by rememberSaveable { mutableStateOf(false) }
    val assuntoUnico = stringResource(R.string.config_comprovante_de_ponto)
    val assuntoMultiplo = stringResource(R.string.config_comprovantes_de_ponto)
    val tituloCompartilhamento = stringResource(R.string.config_compartilhar_comprovantes)

    LaunchedEffect(Unit) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                is ComprovantesEvent.ShowError -> {
                    Toast.makeText(context, evento.message, Toast.LENGTH_LONG).show()
                }

                ComprovantesEvent.ComprovanteExcluido -> Unit

                is ComprovantesEvent.CompartilharComprovantes -> {
                    val exifWriter = ExifDataWriter()
                    val files = withContext(Dispatchers.IO) {
                        evento.fotos.map { foto ->
                            val original = File(File(context.filesDir, "comprovantes"), foto.fotoPath)
                            prepararArquivoParaCompartilhar(
                                context,
                                original,
                                exifWriter,
                                metadataDoComprovante(
                                    foto,
                                    uiState.nomeFuncionario,
                                    uiState.empregoAtivo?.nomeExibicao
                                )
                            )
                        }
                    }
                    val intent = if (files.size == 1) {
                        criarIntentCompartilhamento(context, files.first(), assuntoUnico)
                    } else {
                        criarIntentCompartilhamentoMultiplo(context, files, assuntoMultiplo)
                    }
                    context.startActivity(Intent.createChooser(intent, tituloCompartilhamento))
                }
            }
        }
    }

    ComprovantesTela(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onAction = viewModel::onAction,
        onAlterarPeriodoVazio = { mostrarCalendario = true },
        modifier = modifier
    )

    if (mostrarCalendario) {
        CalendarioPadraoPeriodo(
            periodoInicial = SelecaoPeriodo(uiState.dataInicio, uiState.dataFim),
            onConfirmar = { inicio, fim ->
                viewModel.onAction(ComprovantesAction.AlterarPeriodo(inicio, fim))
                mostrarCalendario = false
            },
            onCancelar = { mostrarCalendario = false }
        )
    }

    uiState.selectedItem?.let { selected ->
        ComprovanteDetalhe(
            foto = selected,
            nomeFuncionario = uiState.nomeFuncionario,
            nomeEmpresa = uiState.empregoAtivo?.nomeExibicao,
            onDismiss = { viewModel.onAction(ComprovantesAction.SelecionarComprovante(null)) },
            onDelete = {
                viewModel.onAction(ComprovantesAction.ExcluirComprovante(selected.id))
                viewModel.onAction(ComprovantesAction.SelecionarComprovante(null))
            }
        )
    }
}

/** Tela sem ViewModel (barras + corpo); a Screen cuida de eventos, calendário do vazio e detalhe. */
@Composable
internal fun ComprovantesTela(
    uiState: ComprovantesUiState,
    onNavigateBack: () -> Unit,
    onAction: (ComprovantesAction) -> Unit,
    onAlterarPeriodoVazio: () -> Unit,
    modifier: Modifier = Modifier
) {
    ThemedScaffold(
        topBar = {
            if (uiState.isSelectionMode) {
                SelectionTopAppBar(
                    title = {
                        val total = uiState.selectedIds.size
                        Text(pluralStringResource(R.plurals.config_comprovantes_selecionados, formaPlural(total), total))
                    },
                    navigationIcon = {
                        IconButton(onClick = { onAction(ComprovantesAction.LimparSelecao) }) {
                            Icon(IconesApp.Fechar, contentDescription = stringResource(R.string.config_limpar_selecao))
                        }
                    },
                    actions = {
                        IconButton(onClick = { onAction(ComprovantesAction.CompartilharSelecionados) }) {
                            Icon(
                                IconesApp.Compartilhar,
                                contentDescription = stringResource(R.string.config_compartilhar_selecionados),
                                tint = acentoSecundario()
                            )
                        }
                        IconButton(onClick = { onAction(ComprovantesAction.ExcluirSelecionados) }) {
                            Icon(
                                IconesApp.Lixeira,
                                contentDescription = stringResource(R.string.config_excluir_selecionados),
                                tint = acentoSecundario()
                            )
                        }
                    }
                )
            } else {
                MeuPontoTopBar(
                    title = stringResource(R.string.config_comprovantes),
                    subtitle = uiState.empregoAtivo?.apelido ?: uiState.empregoAtivo?.nome,
                    logo = uiState.empregoAtivo?.logo,
                    showBackButton = true,
                    onBackClick = onNavigateBack,
                    actions = {
                        // Só "Analisar fotos"; período e associação agora são campos na tela.
                        IconButton(onClick = { onAction(ComprovantesAction.AnalisarFotosLocais) }) {
                            Icon(
                                imageVector = IconesApp.Buscar,
                                contentDescription = stringResource(R.string.config_analisar_fotos),
                                tint = acentoSecundario()
                            )
                        }
                    }
                )
            }
        },
        modifier = modifier
    ) { paddingValues ->
        ComprovantesCorpo(
            uiState = uiState,
            onPeriodoChange = { inicio, fim -> onAction(ComprovantesAction.AlterarPeriodo(inicio, fim)) },
            onFiltroChange = { onAction(ComprovantesAction.AlterarFiltroAssociacao(it)) },
            onAlterarPeriodoVazio = onAlterarPeriodoVazio,
            onItemClick = { foto: FotoComprovante ->
                if (uiState.isSelectionMode) {
                    onAction(ComprovantesAction.AlternarSelecao(foto.id))
                } else {
                    onAction(ComprovantesAction.SelecionarComprovante(foto))
                }
            },
            onItemLongClick = { onAction(ComprovantesAction.AlternarSelecao(it.id)) },
            modifier = Modifier.padding(paddingValues)
        )
    }
}
