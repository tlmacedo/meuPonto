package br.com.tlmacedo.meuponto.presentation.screen.settings.design

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.privacidade.TempoParaBloquear
import br.com.tlmacedo.meuponto.presentation.components.ItemDeChave
import br.com.tlmacedo.meuponto.presentation.components.RECUO_OPCAO_DEPENDENTE
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoSelecao
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

/** Resumo do grupo "Proteção do App" fechado: diz se há bloqueio e quando ele volta (C-100). */
@Composable
internal fun resumoDaProtecao(uiState: PrivacidadeUiState): String = when {
    !uiState.biometriaHabilitada -> stringResource(R.string.privacidade_resumo_biometria_desligada)
    !uiState.bloqueioAutomatico -> stringResource(R.string.privacidade_resumo_sem_automatico)
    uiState.tempoParaBloquear == TempoParaBloquear.IMEDIATAMENTE ->
        stringResource(R.string.privacidade_resumo_bloqueia_imediatamente)
    else -> stringResource(
        R.string.privacidade_resumo_bloqueia_depois,
        stringResource(uiState.tempoParaBloquear.rotulo()),
    )
}

/** Linhas do grupo "Proteção do App": biometria, bloqueio automático e o tempo fora do app. */
@Composable
internal fun ProtecaoDoApp(
    uiState: PrivacidadeUiState,
    sdk: Int,
    onBiometria: (Boolean) -> Unit,
    onBloqueioAutomatico: (Boolean) -> Unit,
    onEscolherTempo: (TempoParaBloquear) -> Unit,
) {
    Column {
        ItemDeChave(
            titulo = stringResource(R.string.config_bloqueio_por_biometria),
            icone = IconesApp.Biometria,
            descricao = stringResource(
                when {
                    uiState.semBloqueioDeTela -> R.string.privacidade_sem_bloqueio_de_tela
                    // Sem o Android 13, só a chave de recentes esconde a miniatura.
                    sdk < Build.VERSION_CODES.TIRAMISU -> R.string.privacidade_biometria_e_recentes
                    else -> R.string.config_solicita_biometria_para_abrir_o_aplicativo
                },
            ),
            checked = uiState.biometriaHabilitada,
            onCheckedChange = onBiometria,
            enabled = !uiState.semBloqueioDeTela,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        ItemDeChave(
            titulo = stringResource(R.string.config_bloqueio_automatico),
            icone = IconesApp.Privacidade,
            descricao = stringResource(R.string.config_bloqueia_o_app_quando_ele_vai),
            checked = uiState.bloqueioAutomatico,
            onCheckedChange = onBloqueioAutomatico,
            enabled = uiState.biometriaHabilitada,
        )
        CampoBloquearDepoisDe(uiState, onEscolherTempo)
    }
}

/**
 * Campo dependente do bloqueio automático: o mesmo campo de seleção do app (valor e seta; as quatro
 * opções num menu ao tocar), recuado sob a chave. Decisão do dono em 2026-12-27, no lugar da lista de
 * rádio aberta na tela.
 */
@Composable
private fun CampoBloquearDepoisDe(uiState: PrivacidadeUiState, onEscolherTempo: (TempoParaBloquear) -> Unit) {
    val rotulos = TempoParaBloquear.entries.associateWith { stringResource(it.rotulo()) }
    CampoSelecao(
        valorExibido = rotulos.getValue(uiState.tempoParaBloquear),
        opcoes = TempoParaBloquear.entries,
        rotuloDaOpcao = { rotulos.getValue(it) },
        onSelecionar = onEscolherTempo,
        rotulo = stringResource(R.string.privacidade_bloquear_depois_de),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp + RECUO_OPCAO_DEPENDENTE, end = 16.dp, top = 4.dp, bottom = 12.dp),
        ajuda = stringResource(R.string.privacidade_bloquear_depois_descricao),
        // Sem biometria ou sem bloqueio automático o tempo não vale nada: o campo fica desabilitado.
        habilitado = uiState.tempoHabilitado,
    )
}

@StringRes
private fun TempoParaBloquear.rotulo(): Int = when (this) {
    TempoParaBloquear.IMEDIATAMENTE -> R.string.privacidade_tempo_imediatamente
    TempoParaBloquear.UM_MINUTO -> R.string.privacidade_tempo_um_minuto
    TempoParaBloquear.CINCO_MINUTOS -> R.string.privacidade_tempo_cinco_minutos
    TempoParaBloquear.QUINZE_MINUTOS -> R.string.privacidade_tempo_quinze_minutos
}
