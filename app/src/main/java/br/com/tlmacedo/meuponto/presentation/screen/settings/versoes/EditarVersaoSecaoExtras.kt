package br.com.tlmacedo.meuponto.presentation.screen.settings.versoes

import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.components.SecaoFormulario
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
    SecaoFormulario(
        titulo = "Horas extras e noturno",
        icone = IconesApp.Noturno,
        subtitulo = resumoHorasExtrasNoturno(uiState),
        expandida = uiState.secaoExpandida == SecaoVersao.HORAS_EXTRAS_NOTURNO,
        onAlternar = { onAction(EditarVersaoAction.ToggleSecao(SecaoVersao.HORAS_EXTRAS_NOTURNO)) },
        mostrarSalvar = uiState.temMudancasExtras && uiState.extrasValidos,
        onSalvar = { onAction(EditarVersaoAction.SalvarExtras) },
        salvando = uiState.isSaving
    ) {
        LegendaDeGrupo("Limite de horas extras")
        Spacer(modifier = Modifier.height(8.dp))
        SeletorNeutro(
            opcoes = listOf(ModoLimiteExcedente.GLOBAL, ModoLimiteExcedente.POR_CATEGORIA),
            selecionada = uiState.modoLimiteExcedente,
            rotuloDaOpcao = {
                if (it == ModoLimiteExcedente.GLOBAL) "Único por dia" else "Por categoria"
            },
            onSelecionar = { onAction(EditarVersaoAction.AlterarModoLimiteExcedente(it)) }
        )
        Text(
            text = "A regra por categoria é uma hipótese. Ative só se o extrato da empresa confirmar.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp, bottom = 16.dp)
        )

        GrupoDeCampos("Noturno") {
            CampoHora(
                hora = horaDoDia(uiState.noturnoInicioMin),
                onHoraChange = { onAction(EditarVersaoAction.AlterarNoturnoInicio(minutosDoDia(it))) },
                rotulo = "Início do período noturno",
                erro = uiState.erroNoturnoInicio,
                modifier = Modifier.fillMaxWidth()
            )
            CampoHora(
                hora = horaDoDia(uiState.noturnoFimMin),
                onHoraChange = { onAction(EditarVersaoAction.AlterarNoturnoFim(minutosDoDia(it))) },
                rotulo = "Fim do período noturno",
                erro = uiState.erroNoturnoFim,
                modifier = Modifier.fillMaxWidth()
            )
            CampoDuracaoSegundos(
                segundos = uiState.horaNoturnaSegundos,
                onSegundosChange = { onAction(EditarVersaoAction.AlterarHoraNoturnaSegundos(it)) },
                rotulo = "Duração da hora noturna",
                erro = uiState.erroHoraNoturna,
                modifier = Modifier.fillMaxWidth()
            )
        }
        CamposSimulacaoPagamento(uiState, onAction)
    }
}

/** Minutos do dia (0..1439) como hora; valores fora da faixa são ajustados. */
private fun horaDoDia(minutosDoDia: Int): LocalTime =
    LocalTime.of((minutosDoDia / 60).coerceIn(0, 23), (minutosDoDia % 60).coerceIn(0, 59))

private fun minutosDoDia(hora: LocalTime): Int = hora.hour * 60 + hora.minute

/** Formata minutos do dia como HH:mm (ex.: 1320 vira 22:00). */
internal fun formatarHorarioDoDia(minutosDoDia: Int): String =
    String.format(java.util.Locale("pt", "BR"), "%02d:%02d", minutosDoDia / 60, minutosDoDia % 60)

/** Formata a duração da hora noturna (ex.: 3150 vira "52 min 30 s"). */
internal fun formatarDuracaoHoraNoturna(segundos: Int): String =
    "${segundos / 60} min ${segundos % 60} s"

internal fun resumoHorasExtrasNoturno(uiState: EditarVersaoUiState): String {
    val modo = if (uiState.modoLimiteExcedente == ModoLimiteExcedente.GLOBAL) {
        "Limite único"
    } else {
        "Por categoria"
    }
    return "$modo | Noturno ${formatarHorarioDoDia(uiState.noturnoInicioMin)} " +
        "às ${formatarHorarioDoDia(uiState.noturnoFimMin)}"
}
