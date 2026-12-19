package br.com.tlmacedo.meuponto.presentation.screen.settings.versoes

import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.components.SecaoFormulario
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.domain.model.ModoLimiteExcedente
import br.com.tlmacedo.meuponto.presentation.components.NumberPicker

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
        OpcaoModoLimite(
            texto = "Limite único por dia (padrão)",
            selecionado = uiState.modoLimiteExcedente == ModoLimiteExcedente.GLOBAL,
            onSelecionar = {
                onAction(EditarVersaoAction.AlterarModoLimiteExcedente(ModoLimiteExcedente.GLOBAL))
            }
        )
        OpcaoModoLimite(
            texto = "Limite por categoria (diurno e noturno)",
            selecionado = uiState.modoLimiteExcedente == ModoLimiteExcedente.POR_CATEGORIA,
            onSelecionar = {
                onAction(
                    EditarVersaoAction.AlterarModoLimiteExcedente(ModoLimiteExcedente.POR_CATEGORIA)
                )
            }
        )
        Text(
            text = "A regra por categoria é uma hipótese. Ative só se o extrato da empresa confirmar.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
        )

        SeletorHorarioDoDia(
            rotulo = "Início do período noturno",
            minutosDoDia = uiState.noturnoInicioMin,
            erro = uiState.erroNoturnoInicio,
            onChange = { onAction(EditarVersaoAction.AlterarNoturnoInicio(it)) }
        )
        Spacer(modifier = Modifier.height(12.dp))
        SeletorHorarioDoDia(
            rotulo = "Fim do período noturno",
            minutosDoDia = uiState.noturnoFimMin,
            erro = uiState.erroNoturnoFim,
            onChange = { onAction(EditarVersaoAction.AlterarNoturnoFim(it)) }
        )
        Spacer(modifier = Modifier.height(12.dp))
        SeletorDuracaoHoraNoturna(
            segundos = uiState.horaNoturnaSegundos,
            erro = uiState.erroHoraNoturna,
            onChange = { onAction(EditarVersaoAction.AlterarHoraNoturnaSegundos(it)) }
        )
        CamposSimulacaoPagamento(uiState, onAction)
    }
}

@Composable
private fun OpcaoModoLimite(texto: String, selecionado: Boolean, onSelecionar: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selecionado, role = Role.RadioButton, onClick = onSelecionar)
    ) {
        RadioButton(selected = selecionado, onClick = null)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = texto,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 8.dp)
        )
    }
}

@Composable
private fun SeletorHorarioDoDia(
    rotulo: String,
    minutosDoDia: Int,
    erro: String?,
    onChange: (Int) -> Unit
) {
    val horas = (minutosDoDia / 60).coerceIn(0, 23)
    val minutos = (minutosDoDia % 60).coerceIn(0, 59)
    CampoComPickers(
        rotulo = rotulo,
        valorFormatado = formatarHorarioDoDia(minutosDoDia),
        erro = erro
    ) {
        NumberPicker(
            value = horas,
            onValueChange = { onChange(it * 60 + minutos) },
            range = 0..23,
            suffix = "h"
        )
        Spacer(modifier = Modifier.width(8.dp))
        NumberPicker(
            value = minutos,
            onValueChange = { onChange(horas * 60 + it) },
            range = 0..59,
            suffix = "m"
        )
    }
}

@Composable
private fun SeletorDuracaoHoraNoturna(
    segundos: Int,
    erro: String?,
    onChange: (Int) -> Unit
) {
    val minutosPart = (segundos / 60).coerceIn(0, 60)
    // com 60 min os segundos ficam em 0 (evita 60 min 59 s)
    val segundosPart = if (minutosPart == 60) 0 else (segundos % 60).coerceIn(0, 59)
    CampoComPickers(
        rotulo = "Duração da hora noturna",
        valorFormatado = formatarDuracaoHoraNoturna(segundos),
        erro = erro
    ) {
        NumberPicker(
            value = minutosPart,
            onValueChange = { onChange(it * 60 + (if (it == 60) 0 else segundosPart)) },
            range = 0..60,
            suffix = "min"
        )
        Spacer(modifier = Modifier.width(8.dp))
        NumberPicker(
            value = segundosPart,
            onValueChange = { onChange(minutosPart * 60 + it) },
            range = 0..(if (minutosPart == 60) 0 else 59),
            suffix = "s"
        )
    }
}

/** Rótulo, valor formatado e erro empilhados, com os seletores abaixo (cabe em 360dp e fonte 2.0). */
@Composable
private fun CampoComPickers(
    rotulo: String,
    valorFormatado: String,
    erro: String?,
    pickers: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(rotulo, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
        Text(
            text = valorFormatado,
            style = MaterialTheme.typography.bodySmall,
            color = acentoSecundario()
        )
        if (erro != null) {
            Text(
                text = erro,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
            modifier = Modifier.padding(top = 4.dp)
        ) {
            pickers()
        }
    }
}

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
