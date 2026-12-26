// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/components/CompartilharDiaSheet.kt
package br.com.tlmacedo.meuponto.presentation.screen.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.domain.model.OpcoesCompartilhamentoDia
import br.com.tlmacedo.meuponto.domain.usecase.ponto.GerarTextoCompartilhamentoDiaUseCase
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedModalBottomSheet
import br.com.tlmacedo.meuponto.presentation.screen.home.HomeUiState
import br.com.tlmacedo.meuponto.presentation.screen.home.paraCompartilhamento
import br.com.tlmacedo.meuponto.presentation.screen.home.quantidadeFotosDoDia
import br.com.tlmacedo.meuponto.util.DateFormatters
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource

/**
 * Folha "Compartilhar o dia" (CHM-20261110-DED31C20). Stateful: lembra as caixas escolhidas
 * ([CompartilharDiaViewModel]) e monta a prévia com o MESMO texto que será enviado.
 */
@Composable
internal fun CompartilharDiaSheet(
    uiState: HomeUiState,
    aoCompartilhar: (OpcoesCompartilhamentoDia) -> Unit,
    aoFechar: () -> Unit,
    viewModel: CompartilharDiaViewModel = hiltViewModel()
) {
    val opcoes by viewModel.opcoes.collectAsStateWithLifecycle()
    // Enquanto as preferências não carregam, a folha não abre (evita piscar com as caixas erradas).
    val atuais = opcoes ?: return
    val fotos = uiState.quantidadeFotosDoDia()
    // Sem fotos a caixa fica desligada e o envio não leva comprovantes, mesmo que estivesse marcada.
    val efetivas = if (fotos == 0) atuais.copy(comprovantes = false) else atuais
    val previa = GerarTextoCompartilhamentoDiaUseCase()(uiState.paraCompartilhamento(), efetivas)

    ThemedModalBottomSheet(onDismissRequest = aoFechar) {
        CompartilharDiaContent(
            dataTitulo = uiState.dataSelecionada.format(DateFormatters.DATA_COMPLETA),
            opcoes = efetivas,
            quantidadeFotos = fotos,
            previa = previa,
            aoAlterarOpcoes = viewModel::alterar,
            aoCompartilhar = {
                aoCompartilhar(efetivas)
                aoFechar()
            }
        )
    }
}

/** Conteúdo puro da folha: sem estado próprio, tudo vem de fora (testável e capturável). */
@Composable
internal fun CompartilharDiaContent(
    dataTitulo: String,
    opcoes: OpcoesCompartilhamentoDia,
    quantidadeFotos: Int,
    previa: String,
    aoAlterarOpcoes: (OpcoesCompartilhamentoDia) -> Unit,
    aoCompartilhar: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
        Text(stringResource(R.string.home_compartilhar_o_dia), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(dataTitulo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        // Rolável: com fonte 2.0× / 360dp a lista não pode empurrar o botão para fora da tela.
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .heightIn(max = 480.dp)
                .verticalScroll(rememberScrollState())
                .padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            LinhaOpcao(stringResource(R.string.home_horarios_batidos), opcoes.horarios) { aoAlterarOpcoes(opcoes.copy(horarios = it)) }
            LinhaOpcao(stringResource(R.string.home_trabalhado_2), opcoes.trabalhado) { aoAlterarOpcoes(opcoes.copy(trabalhado = it)) }
            LinhaOpcao(stringResource(R.string.home_saldo_do_dia), opcoes.saldoDia) { aoAlterarOpcoes(opcoes.copy(saldoDia = it)) }
            LinhaOpcao(stringResource(R.string.home_banco_de_horas), opcoes.bancoHoras) { aoAlterarOpcoes(opcoes.copy(bancoHoras = it)) }
            LinhaOpcao(
                rotulo = stringResource(R.string.home_comprovantes, rotuloFotos(quantidadeFotos)),
                marcada = opcoes.comprovantes && quantidadeFotos > 0,
                habilitada = quantidadeFotos > 0
            ) { aoAlterarOpcoes(opcoes.copy(comprovantes = it)) }

            Text(
                stringResource(R.string.home_previa),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
            )
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(previa, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
            }
        }

        Button(
            onClick = aoCompartilhar,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 16.dp)
        ) { Text(stringResource(R.string.home_compartilhar)) }
    }
}

@Composable
private fun rotuloFotos(quantidade: Int) = when (quantidade) {
    0 -> stringResource(R.string.home_sem_fotos)
    else -> pluralStringResource(R.plurals.home_fotos, formaPlural(quantidade), quantidade)
}

@Composable
private fun LinhaOpcao(
    rotulo: String,
    marcada: Boolean,
    habilitada: Boolean = true,
    aoAlterar: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp) // alvo de toque mínimo de 48dp
            .toggleable(value = marcada, enabled = habilitada, role = Role.Checkbox, onValueChange = aoAlterar),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = marcada, onCheckedChange = null, enabled = habilitada)
        Text(
            rotulo,
            style = MaterialTheme.typography.bodyLarge,
            color = if (habilitada) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}
