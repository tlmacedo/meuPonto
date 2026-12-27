package br.com.tlmacedo.meuponto.presentation.screen.settings.versoes

import br.com.tlmacedo.meuponto.presentation.components.CamposDoGrupo
import br.com.tlmacedo.meuponto.presentation.components.GrupoRecolhivel
import androidx.compose.ui.platform.LocalContext
import android.content.res.Resources
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.presentation.components.SeletorNeutro
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoDuracaoSegundos
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoHora
import java.time.LocalTime
import br.com.tlmacedo.meuponto.domain.model.ModoLimiteExcedente
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * Seção "Horas extras e noturno" da edição de versão de jornada
 * (chamado CHM-20261130-3F748AF8): modo do teto de excedente, período noturno
 * e duração da hora noturna. Os padrões reproduzem o comportamento anterior.
 */
@Composable
internal fun SecaoHorasExtrasNoturno(
    uiState: EditarVersaoUiState,
    onAction: (EditarVersaoAction) -> Unit
) {
    // oculta em release até a fatia 3 ligar o cálculo (CHM-20261130-3F748AF8)
    if (!BuildConfig.DEBUG) return
    GrupoRecolhivel(
        titulo = stringResource(R.string.config_horas_extras_e_noturno),
        icone = IconesApp.Noturno,
        resumo = resumoHorasExtrasNoturno(LocalContext.current.resources, uiState),
        expandido = uiState.secaoExpandida == SecaoVersao.HORAS_EXTRAS_NOTURNO,
        onAlternar = { onAction(EditarVersaoAction.ToggleSecao(SecaoVersao.HORAS_EXTRAS_NOTURNO)) },
        alteracoesPendentes = uiState.alteracoesDaSecao(SecaoVersao.HORAS_EXTRAS_NOTURNO)
    ) {
        CamposDoGrupo {
            LegendaDeGrupo(stringResource(R.string.config_limite_de_horas_extras))
            Spacer(modifier = Modifier.height(8.dp))
            val rotuloGlobal = stringResource(R.string.config_unico_por_dia)
            val rotuloPorCategoria = stringResource(R.string.config_por_categoria)
            SeletorNeutro(
                opcoes = listOf(ModoLimiteExcedente.GLOBAL, ModoLimiteExcedente.POR_CATEGORIA),
                selecionada = uiState.modoLimiteExcedente,
                rotuloDaOpcao = {
                    if (it == ModoLimiteExcedente.GLOBAL) rotuloGlobal else rotuloPorCategoria
                },
                onSelecionar = { onAction(EditarVersaoAction.AlterarModoLimiteExcedente(it)) },
                valorAnterior = uiState.anterior(CampoVersao.MODO_LIMITE)
            )
            Text(
                text = stringResource(R.string.config_a_regra_por_categoria_e_uma_hipotese),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp, bottom = 16.dp)
            )

            GrupoDeCampos(stringResource(R.string.config_noturno)) {
                CampoHora(
                    hora = horaDoDia(uiState.noturnoInicioMin),
                    onHoraChange = { onAction(EditarVersaoAction.AlterarNoturnoInicio(minutosDoDia(it))) },
                    rotulo = stringResource(R.string.config_inicio_do_periodo_noturno),
                    valorAnterior = uiState.anterior(CampoVersao.NOTURNO_INICIO),
                    erro = uiState.erroNoturnoInicio?.let { stringResource(it) },
                    modifier = Modifier.fillMaxWidth()
                )
                CampoHora(
                    hora = horaDoDia(uiState.noturnoFimMin),
                    onHoraChange = { onAction(EditarVersaoAction.AlterarNoturnoFim(minutosDoDia(it))) },
                    rotulo = stringResource(R.string.config_fim_do_periodo_noturno),
                    valorAnterior = uiState.anterior(CampoVersao.NOTURNO_FIM),
                    erro = uiState.erroNoturnoFim?.let { stringResource(it) },
                    modifier = Modifier.fillMaxWidth()
                )
                CampoDuracaoSegundos(
                    segundos = uiState.horaNoturnaSegundos,
                    onSegundosChange = { onAction(EditarVersaoAction.AlterarHoraNoturnaSegundos(it)) },
                    rotulo = stringResource(R.string.config_duracao_da_hora_noturna),
                    valorAnterior = uiState.anterior(CampoVersao.HORA_NOTURNA),
                    erro = uiState.erroHoraNoturna?.let { stringResource(it) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            CamposSimulacaoPagamento(uiState, onAction)
        }
    }
}

private fun minutosDoDia(hora: LocalTime): Int = hora.hour * 60 + hora.minute

/** Formata minutos do dia como HH:mm (ex.: 1320 vira 22:00). */
internal fun formatarHorarioDoDia(minutosDoDia: Int): String =
    String.format(java.util.Locale("pt", "BR"), "%02d:%02d", minutosDoDia / 60, minutosDoDia % 60)

/** Formata a duração da hora noturna (ex.: 3150 vira "52 min 30 s"). */
internal fun formatarDuracaoHoraNoturna(resources: Resources, segundos: Int): String =
    resources.getString(R.string.config_min_s, segundos / 60, segundos % 60)

internal fun resumoHorasExtrasNoturno(resources: Resources, uiState: EditarVersaoUiState): String {
    val modo = if (uiState.modoLimiteExcedente == ModoLimiteExcedente.GLOBAL) {
        resources.getString(R.string.config_limite_unico)
    } else {
        resources.getString(R.string.config_por_categoria)
    }
    return resources.getString(
        R.string.config_noturno_as,
        modo,
        formatarHorarioDoDia(uiState.noturnoInicioMin),
        formatarHorarioDoDia(uiState.noturnoFimMin),
    )
}
