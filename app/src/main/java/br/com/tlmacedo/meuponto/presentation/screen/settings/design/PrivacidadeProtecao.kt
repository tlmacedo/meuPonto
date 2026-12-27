package br.com.tlmacedo.meuponto.presentation.screen.settings.design

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.privacidade.TempoParaBloquear
import br.com.tlmacedo.meuponto.presentation.components.ItemDeChave
import br.com.tlmacedo.meuponto.presentation.components.ItemDeGrupo
import br.com.tlmacedo.meuponto.presentation.components.RECUO_OPCAO_DEPENDENTE
import br.com.tlmacedo.meuponto.presentation.components.SeletorNeutro
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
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
        LinhaBloquearDepoisDe(uiState, onEscolherTempo)
    }
}

/**
 * Item dependente do bloqueio automático: o valor à direita e, ao tocar, as quatro opções em lista de
 * rádio logo abaixo (o mesmo seletor de "Repetir", em Backup).
 */
@Composable
private fun LinhaBloquearDepoisDe(uiState: PrivacidadeUiState, onEscolherTempo: (TempoParaBloquear) -> Unit) {
    var tocada by rememberSaveable { mutableStateOf(false) }
    val habilitada = uiState.tempoHabilitado
    val aberta = tocada && habilitada
    // Fonte grande: o valor desce para baixo do texto em vez de espremer o título.
    val empilhar = LocalAdaptiveInfo.current.isLargeFont
    val rotulos = TempoParaBloquear.entries.associateWith { stringResource(it.rotulo()) }
    val estado = stringResource(if (aberta) R.string.config_expandido else R.string.config_recolhido)
    val valor: @Composable () -> Unit = {
        Text(
            text = rotulos.getValue(uiState.tempoParaBloquear),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (habilitada) 1f else 0.38f),
        )
    }
    ItemDeGrupo(
        titulo = stringResource(R.string.privacidade_bloquear_depois_de),
        modifier = Modifier.semantics { if (habilitada) stateDescription = estado },
        descricao = stringResource(R.string.privacidade_bloquear_depois_descricao),
        icone = IconesApp.Temporizador,
        onClick = if (habilitada) ({ tocada = !tocada }) else null,
        recuo = RECUO_OPCAO_DEPENDENTE,
        enabled = habilitada,
        abaixo = if (empilhar) valor else null,
        fim = if (empilhar) null else ({ valor() }),
    )
    AnimatedVisibility(
        visible = aberta,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
    ) {
        SeletorNeutro(
            opcoes = TempoParaBloquear.entries,
            selecionada = uiState.tempoParaBloquear,
            rotuloDaOpcao = { rotulos.getValue(it) },
            onSelecionar = {
                onEscolherTempo(it)
                tocada = false
            },
            modifier = Modifier.padding(start = 16.dp + RECUO_OPCAO_DEPENDENTE, end = 16.dp, bottom = 12.dp),
            empilhado = true,
        )
    }
}

@StringRes
private fun TempoParaBloquear.rotulo(): Int = when (this) {
    TempoParaBloquear.IMEDIATAMENTE -> R.string.privacidade_tempo_imediatamente
    TempoParaBloquear.UM_MINUTO -> R.string.privacidade_tempo_um_minuto
    TempoParaBloquear.CINCO_MINUTOS -> R.string.privacidade_tempo_cinco_minutos
    TempoParaBloquear.QUINZE_MINUTOS -> R.string.privacidade_tempo_quinze_minutos
}
