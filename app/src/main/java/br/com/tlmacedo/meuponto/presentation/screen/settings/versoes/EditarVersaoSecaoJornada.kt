package br.com.tlmacedo.meuponto.presentation.screen.settings.versoes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.LinhaSwitch
import br.com.tlmacedo.meuponto.presentation.components.SecaoFormulario
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoDuracao
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

/**
 * Seção "Jornada e Carga Horária" da edição de versão: durações em [CampoDuracao] (antes sliders), agrupadas em
 * Jornada, Intervalos e Limites. Os limites (mínimo e máximo) são os mesmos dos sliders antigos.
 */
@Composable
internal fun SecaoJornadaCarga(uiState: EditarVersaoUiState, onAction: (EditarVersaoAction) -> Unit) {
    SecaoFormulario(
        titulo = "Jornada e Carga Horária",
        icone = IconesApp.Jornada,
        subtitulo = montarResumoJornadaCargaHoraria(
            cargaHorariaDiariaFormatada = uiState.cargaHorariaDiariaFormatada,
            acrescimoMinutosDiasPontes = uiState.acrescimoMinutosDiasPontes,
            acrescimoMinutosDiasPontesFormatado = uiState.acrescimoMinutosDiasPontesFormatado,
            intervaloAlmocoFormatado = uiState.intervaloAlmocoFormatado
        ),
        expandida = uiState.secaoExpandida == SecaoVersao.JORNADA_CARGA,
        onAlternar = { onAction(EditarVersaoAction.ToggleSecao(SecaoVersao.JORNADA_CARGA)) },
        alteracoesPendentes = uiState.alteracoesDaSecao(SecaoVersao.JORNADA_CARGA)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            GrupoDeCampos("Jornada") {
                CampoDuracaoMinutos(
                    rotulo = "Carga horária diária",
                    valorAnterior = uiState.anterior(CampoVersao.CARGA_DIARIA),
                    ajuda = "Tempo de trabalho no dia",
                    minutos = uiState.cargaHorariaDiariaMinutos,
                    minimo = 15, maximo = 720,
                    onChange = { onAction(EditarVersaoAction.AlterarCargaHorariaDiaria(it)) }
                )
                CampoDuracaoMinutos(
                    rotulo = "Acréscimo diário (dias ponte)",
                    valorAnterior = uiState.anterior(CampoVersao.ACRESCIMO_DIAS_PONTE),
                    minutos = uiState.acrescimoMinutosDiasPontes,
                    minimo = 0, maximo = 60,
                    onChange = { onAction(EditarVersaoAction.AlterarAcrescimoDiasPontes(it)) }
                )
            }

            GrupoDeCampos("Intervalos") {
                CampoDuracaoMinutos(
                    rotulo = "Intervalo mínimo de almoço",
                    valorAnterior = uiState.anterior(CampoVersao.INTERVALO_ALMOCO),
                    minutos = uiState.intervaloMinimoAlmocoMinutos,
                    minimo = 15, maximo = 120,
                    onChange = { onAction(EditarVersaoAction.AlterarIntervaloAlmoco(it)) }
                )
                CampoDuracaoMinutos(
                    rotulo = "Intervalo mínimo de descanso",
                    valorAnterior = uiState.anterior(CampoVersao.INTERVALO_DESCANSO),
                    minutos = uiState.intervaloMinimoDescansoMinutos,
                    minimo = 0, maximo = 30,
                    onChange = { onAction(EditarVersaoAction.AlterarIntervaloDescanso(it)) }
                )
                CampoDuracaoMinutos(
                    rotulo = "Tolerância no retorno do almoço",
                    valorAnterior = uiState.anterior(CampoVersao.TOLERANCIA_RETORNO),
                    minutos = uiState.toleranciaRetornoIntervaloMinutos,
                    minimo = 0, maximo = 40,
                    onChange = { onAction(EditarVersaoAction.AlterarToleranciaRetornoIntervalo(it)) }
                )
                LinhaSwitch(
                    titulo = "Tolerância só no primeiro intervalo",
                    subtitulo = "Aplicada no primeiro intervalo que for aplicável",
                    checked = uiState.toleranciaAplicadaPrimeiroIntervalo,
                    valorAnterior = uiState.anterior(CampoVersao.TOLERANCIA_SO_PRIMEIRO),
                    onCheckedChange = { onAction(EditarVersaoAction.AlterarToleranciaAplicadaPrimeiroIntervalo(it)) }
                )
            }

            GrupoDeCampos("Limites") {
                CampoDuracaoMinutos(
                    rotulo = "Jornada máxima diária",
                    valorAnterior = uiState.anterior(CampoVersao.JORNADA_MAXIMA),
                    minutos = uiState.jornadaMaximaDiariaMinutos,
                    minimo = 15, maximo = 720,
                    onChange = { onAction(EditarVersaoAction.AlterarJornadaMaxima(it)) }
                )
                LinhaSwitch(
                    titulo = "Excedente pago no contracheque",
                    subtitulo = "Não entra no banco de horas",
                    checked = uiState.excedenteJornadaNaoContabilizaBanco,
                    valorAnterior = uiState.anterior(CampoVersao.EXCEDENTE_PAGO),
                    onCheckedChange = { onAction(EditarVersaoAction.AlterarExcedenteJornadaNaoContabilizaBanco(it)) }
                )
                CampoDuracaoMinutos(
                    rotulo = "Interjornada mínima",
                    valorAnterior = uiState.anterior(CampoVersao.INTERJORNADA),
                    ajuda = "Tempo da saída até a próxima entrada",
                    minutos = uiState.intervaloMinimoInterjornadaMinutos,
                    minimo = 0, maximo = 720,
                    onChange = { onAction(EditarVersaoAction.AlterarIntervaloInterjornada(it)) }
                )
                CampoDuracaoMinutos(
                    rotulo = "Turno máximo (entrada e saída)",
                    valorAnterior = uiState.anterior(CampoVersao.TURNO_MAXIMO),
                    minutos = uiState.turnoMaximoMinutos,
                    minimo = 0, maximo = uiState.cargaHorariaDiariaMinutos,
                    onChange = { onAction(EditarVersaoAction.AlterarTurnoMaximo(it)) }
                )
            }

            Card(
                shape = MaterialTheme.shapes.medium,
                // Neutro com borda: o acento nunca é fundo de cartão (regra 60/30/10)
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                ListItem(
                    headlineContent = { Text("Escala e Horários Padrão", fontWeight = FontWeight.Bold) },
                    supportingContent = { Text("Configure os horários para cada dia da semana") },
                    leadingContent = { Icon(IconesApp.Jornada, contentDescription = null, tint = acentoSecundario()) },
                    trailingContent = {
                        Icon(
                            IconesApp.Avancar,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable(role = Role.Button) { onAction(EditarVersaoAction.ConfigurarHorarios) }
                )
            }
        }
    }
}

/** Grupo de campos com legenda pequena (`labelSmall`, `onSurfaceVariant`) acima. */
@Composable
internal fun GrupoDeCampos(legenda: String, conteudo: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LegendaDeGrupo(legenda)
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) { conteudo() }
    }
}

@Composable
internal fun LegendaDeGrupo(texto: String) {
    Text(
        text = texto,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/**
 * [CampoDuracao] de um valor em minutos inteiros do estado, respeitando o intervalo [minimo, maximo] dos antigos
 * sliders: o seletor só oferece horas até o máximo e o valor escolhido é ajustado para dentro do intervalo.
 */
@Composable
internal fun CampoDuracaoMinutos(
    rotulo: String,
    minutos: Int,
    minimo: Int,
    maximo: Int,
    onChange: (Int) -> Unit,
    ajuda: String? = null,
    valorAnterior: String? = null
) {
    val teto = maxOf(minimo, maximo)
    CampoDuracao(
        minutos = minutos.toLong(),
        onMinutosChange = { onChange(it.toInt().coerceIn(minimo, teto)) },
        rotulo = rotulo,
        ajuda = ajuda,
        valorAnterior = valorAnterior,
        maxHoras = ((teto + 59) / 60).coerceAtLeast(1),
        modifier = Modifier.fillMaxWidth()
    )
}
