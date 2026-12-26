// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/editponto/EditPontoContent.kt
package br.com.tlmacedo.meuponto.presentation.screen.editponto

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.botoes.BarraSalvar
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoData
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoHora
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoTexto
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

/**
 * Desenho da tela Editar ponto, sem ViewModel nem Hilt: é o que a [EditPontoScreen] e as capturas de tela mostram.
 *
 * Campos na ordem Data, Hora, Observação (o emprego não se edita aqui). O comprovante fica num cartão neutro
 * ([ComprovanteEdicao]); o verde fica só na barra de salvar.
 */
@Composable
internal fun EditPontoContent(
    uiState: EditPontoUiState,
    snackbarHostState: SnackbarHostState,
    onVoltar: () -> Unit,
    onExcluir: () -> Unit,
    onAction: (EditPontoAction) -> Unit
) {
    ThemedScaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            MeuPontoTopBar(
                title = stringResource(R.string.editar_ponto_titulo),
                subtitle = (uiState.empregoApelido?.uppercase()
                    ?: (uiState.empregoSelecionado?.apelido
                        ?: uiState.empregoSelecionado?.nome)?.uppercase()),
                logo = uiState.empregoLogo ?: uiState.empregoSelecionado?.logo,
                showBackButton = true,
                onBackClick = onVoltar,
                actions = {
                    IconButton(onClick = onExcluir, enabled = !uiState.isLoading) {
                        Icon(
                            imageVector = IconesApp.Lixeira,
                            contentDescription = stringResource(R.string.btn_excluir),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            )
        },
        bottomBar = {
            if (!uiState.isLoading) {
                BarraSalvar(
                    quantidade = uiState.totalAlteracoes,
                    salvando = uiState.isSalvando,
                    // Sem emprego a mensagem de erro do salvar explica; a barra não fica cinza sem motivo.
                    podeSalvar = true,
                    onDescartar = { onAction(EditPontoAction.Descartar) },
                    onSalvar = { onAction(EditPontoAction.Salvar) },
                )
            }
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }
            return@ThemedScaffold
        }

        val adaptive = LocalAdaptiveInfo.current
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = adaptive.screenHorizontalPadding, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(adaptive.cardSpacing)
        ) {
            CampoData(
                data = uiState.data,
                onDataChange = { onAction(EditPontoAction.AlterarData(it)) },
                rotulo = stringResource(R.string.edit_campo_data),
                habilitado = !uiState.isSalvando,
                valorAnterior = uiState.anterior(CampoPonto.DATA),
                modifier = Modifier.fillMaxWidth()
            )
            CampoHora(
                hora = uiState.hora,
                onHoraChange = { onAction(EditPontoAction.AlterarHora(it)) },
                rotulo = stringResource(R.string.edit_campo_hora),
                habilitado = !uiState.isSalvando,
                valorAnterior = uiState.anterior(CampoPonto.HORA),
                modifier = Modifier.fillMaxWidth()
            )
            CampoTexto(
                valor = uiState.observacao,
                onValorChange = { onAction(EditPontoAction.AlterarObservacao(it)) },
                rotulo = stringResource(R.string.lancamento_observacao),
                habilitado = !uiState.isSalvando,
                valorAnterior = uiState.anterior(CampoPonto.OBSERVACAO),
                maxLinhas = 4,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )
            ComprovanteEdicao(uiState = uiState, onAction = onAction)
        }
    }
}
