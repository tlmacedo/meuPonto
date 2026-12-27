package br.com.tlmacedo.meuponto.presentation.screen.settings.versoes

import br.com.tlmacedo.meuponto.presentation.components.CamposDoGrupo
import br.com.tlmacedo.meuponto.presentation.components.GrupoRecolhivel
import androidx.compose.ui.platform.LocalContext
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
import br.com.tlmacedo.meuponto.presentation.components.ItemDeChave
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoDuracao
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * Seção "Jornada e Carga Horária" da edição de versão: durações em [CampoDuracao] (antes sliders), agrupadas em
 * Jornada, Intervalos e Limites. Os limites (mínimo e máximo) são os mesmos dos sliders antigos.
 */
@Composable
internal fun SecaoJornadaCarga(uiState: EditarVersaoUiState, onAction: (EditarVersaoAction) -> Unit) {
    GrupoRecolhivel(
        titulo = stringResource(R.string.config_jornada_e_carga_horaria),
        icone = IconesApp.Jornada,
        resumo = montarResumoJornadaCargaHoraria(
            resources = LocalContext.current.resources,
            cargaHorariaDiariaFormatada = uiState.cargaHorariaDiariaFormatada,
            acrescimoMinutosDiasPontes = uiState.acrescimoMinutosDiasPontes,
            acrescimoMinutosDiasPontesFormatado = uiState.acrescimoMinutosDiasPontesFormatado,
            intervaloAlmocoFormatado = uiState.intervaloAlmocoFormatado
        ),
        expandido = uiState.secaoExpandida == SecaoVersao.JORNADA_CARGA,
        onAlternar = { onAction(EditarVersaoAction.ToggleSecao(SecaoVersao.JORNADA_CARGA)) },
        alteracoesPendentes = uiState.alteracoesDaSecao(SecaoVersao.JORNADA_CARGA)
    ) {
        CamposDoGrupo {
            Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                GrupoDeCampos(stringResource(R.string.config_jornada)) {
                    CampoDuracaoMinutos(
                        rotulo = stringResource(R.string.config_carga_horaria_diaria_2),
                        valorAnterior = uiState.anterior(CampoVersao.CARGA_DIARIA),
                        ajuda = stringResource(R.string.config_tempo_de_trabalho_no_dia),
                        minutos = uiState.cargaHorariaDiariaMinutos,
                        minimo = 15, maximo = 720,
                        onChange = { onAction(EditarVersaoAction.AlterarCargaHorariaDiaria(it)) }
                    )
                    CampoDuracaoMinutos(
                        rotulo = stringResource(R.string.config_acrescimo_diario_dias_ponte),
                        valorAnterior = uiState.anterior(CampoVersao.ACRESCIMO_DIAS_PONTE),
                        minutos = uiState.acrescimoMinutosDiasPontes,
                        minimo = 0, maximo = 60,
                        onChange = { onAction(EditarVersaoAction.AlterarAcrescimoDiasPontes(it)) }
                    )
                }

                GrupoDeCampos(stringResource(R.string.config_intervalos)) {
                    CampoDuracaoMinutos(
                        rotulo = stringResource(R.string.config_intervalo_minimo_de_almoco),
                        valorAnterior = uiState.anterior(CampoVersao.INTERVALO_ALMOCO),
                        minutos = uiState.intervaloMinimoAlmocoMinutos,
                        minimo = 15, maximo = 120,
                        onChange = { onAction(EditarVersaoAction.AlterarIntervaloAlmoco(it)) }
                    )
                    CampoDuracaoMinutos(
                        rotulo = stringResource(R.string.config_intervalo_minimo_de_descanso),
                        valorAnterior = uiState.anterior(CampoVersao.INTERVALO_DESCANSO),
                        minutos = uiState.intervaloMinimoDescansoMinutos,
                        minimo = 0, maximo = 30,
                        onChange = { onAction(EditarVersaoAction.AlterarIntervaloDescanso(it)) }
                    )
                    CampoDuracaoMinutos(
                        rotulo = stringResource(R.string.config_tolerancia_no_retorno_do_almoco),
                        valorAnterior = uiState.anterior(CampoVersao.TOLERANCIA_RETORNO),
                        minutos = uiState.toleranciaRetornoIntervaloMinutos,
                        minimo = 0, maximo = 40,
                        onChange = { onAction(EditarVersaoAction.AlterarToleranciaRetornoIntervalo(it)) }
                    )
                    ItemDeChave(
                        titulo = stringResource(R.string.config_tolerancia_so_no_primeiro_intervalo),
                        icone = IconesApp.Cafe,
                        descricao = stringResource(R.string.config_aplicada_no_primeiro_intervalo_que_for_aplicavel),
                        checked = uiState.toleranciaAplicadaPrimeiroIntervalo,
                        valorAnterior = uiState.anterior(CampoVersao.TOLERANCIA_SO_PRIMEIRO),
                        onCheckedChange = { onAction(EditarVersaoAction.AlterarToleranciaAplicadaPrimeiroIntervalo(it)) }
                    )
                }

                GrupoDeCampos(stringResource(R.string.config_limites)) {
                    CampoDuracaoMinutos(
                        rotulo = stringResource(R.string.config_jornada_maxima_diaria),
                        valorAnterior = uiState.anterior(CampoVersao.JORNADA_MAXIMA),
                        minutos = uiState.jornadaMaximaDiariaMinutos,
                        minimo = 15, maximo = 720,
                        onChange = { onAction(EditarVersaoAction.AlterarJornadaMaxima(it)) }
                    )
                    ItemDeChave(
                        titulo = stringResource(R.string.config_excedente_pago_no_contracheque),
                        icone = IconesApp.Dinheiro,
                        descricao = stringResource(R.string.config_nao_entra_no_banco_de_horas),
                        checked = uiState.excedenteJornadaNaoContabilizaBanco,
                        valorAnterior = uiState.anterior(CampoVersao.EXCEDENTE_PAGO),
                        onCheckedChange = { onAction(EditarVersaoAction.AlterarExcedenteJornadaNaoContabilizaBanco(it)) }
                    )
                    CampoDuracaoMinutos(
                        rotulo = stringResource(R.string.config_interjornada_minima),
                        valorAnterior = uiState.anterior(CampoVersao.INTERJORNADA),
                        ajuda = stringResource(R.string.config_tempo_da_saida_ate_a_proxima_entrada),
                        minutos = uiState.intervaloMinimoInterjornadaMinutos,
                        minimo = 0, maximo = 720,
                        onChange = { onAction(EditarVersaoAction.AlterarIntervaloInterjornada(it)) }
                    )
                    CampoDuracaoMinutos(
                        rotulo = stringResource(R.string.config_turno_maximo_entrada_e_saida),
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
                        headlineContent = { Text(stringResource(R.string.config_escala_e_horarios_padrao), fontWeight = FontWeight.Bold) },
                        supportingContent = { Text(stringResource(R.string.config_configure_os_horarios_para_cada_dia_da)) },
                        leadingContent = { Icon(IconesApp.Calendario, contentDescription = null, tint = acentoSecundario()) },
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
