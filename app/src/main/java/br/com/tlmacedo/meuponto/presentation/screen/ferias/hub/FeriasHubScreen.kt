package br.com.tlmacedo.meuponto.presentation.screen.ferias.hub

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ferias.EstadoCiclo
import br.com.tlmacedo.meuponto.domain.usecase.ferias.CicloComSaldo
import br.com.tlmacedo.meuponto.presentation.components.AlertaInlineCard
import br.com.tlmacedo.meuponto.presentation.components.CartaoNeutro
import br.com.tlmacedo.meuponto.presentation.components.TipoAlertaInline
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPrincipal
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.components.rememberEmpregoAtivoBarra
import br.com.tlmacedo.meuponto.presentation.components.TelaAdaptativa
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.TipoConteudo
import br.com.tlmacedo.meuponto.presentation.theme.warningContainerColor
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import br.com.tlmacedo.meuponto.presentation.util.formaPlural

private val FORMATO_DATA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

/** Tela do hub de férias: carrega o estado via ViewModel e delega a [FeriasHubContent]. */
@Composable
fun FeriasHubScreen(
    onNavigateBack: () -> Unit,
    onAbrirCiclo: (Long, LocalDate) -> Unit,
    onAbrirAjustes: (Long) -> Unit,
    onAbrirAusencia: (Long) -> Unit,
    onEditarEmprego: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FeriasHubViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Recarrega ao voltar das telas de detalhe/ajustes/formulário.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.recarregar() }

    FeriasHubContent(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onAbrirCiclo = onAbrirCiclo,
        onAbrirAjustes = onAbrirAjustes,
        onAbrirAusencia = onAbrirAusencia,
        onEditarEmprego = onEditarEmprego,
        onAlternarIgnorados = viewModel::alternarIgnorados,
        onTentarNovamente = viewModel::recarregar,
        // A logo vem da Screen (com Hilt) para o Content continuar renderizável nas capturas.
        logoEmprego = rememberEmpregoAtivoBarra().logo,
        modifier = modifier
    )
}

/** Conteúdo puro do hub (sem Hilt), usado pela tela e por capturas de tela. */
@Composable
fun FeriasHubContent(
    uiState: FeriasHubUiState,
    onNavigateBack: () -> Unit,
    onAbrirCiclo: (Long, LocalDate) -> Unit,
    onAbrirAjustes: (Long) -> Unit,
    onAbrirAusencia: (Long) -> Unit,
    onEditarEmprego: (Long) -> Unit,
    onAlternarIgnorados: () -> Unit,
    onTentarNovamente: () -> Unit,
    logoEmprego: String? = null,
    modifier: Modifier = Modifier
) {
    val adaptive = LocalAdaptiveInfo.current

    TelaAdaptativa(
        modifier = modifier,
        tipo = TipoConteudo.Lista,
        topBar = {
            MeuPontoTopBar(
                logo = logoEmprego,
                title = stringResource(R.string.ferias_titulo),
                showBackButton = true,
                onBackClick = onNavigateBack,
                actions = {
                    IconButton(onClick = { onAbrirAjustes(uiState.empregoId) }) {
                        Icon(IconesApp.Ajustes, contentDescription = stringResource(R.string.ferias_ajustes_titulo))
                    }
                }
            )
        }
    ) {
        when {
            uiState.carregando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            uiState.erro != null -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(adaptive.screenHorizontalPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(uiState.erro, style = MaterialTheme.typography.bodyMedium)
                BotaoPrincipal(texto = stringResource(R.string.ferias_tentar_de_novo), onClick = onTentarNovamente)
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    horizontal = adaptive.screenHorizontalPadding,
                    vertical = 12.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "aviso") {
                    Text(
                        text = stringResource(R.string.ferias_aviso_legal),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (uiState.precisaDeAdmissao) {
                    item(key = "admissao") {
                        CartaoOrientacaoAdmissao(onEditar = { onEditarEmprego(uiState.empregoId) })
                    }
                }

                uiState.primeiroCicloEm?.let { inicio ->
                    item(key = "primeiro_ciclo") {
                        Text(
                            text = stringResource(R.string.ferias_primeiro_ciclo, inicio.format(FORMATO_DATA)),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                if (uiState.mostrarDicaPontoDeCorte) {
                    item(key = "dica_corte") {
                        CartaoDicaPontoDeCorte(onAbrirAjustes = { onAbrirAjustes(uiState.empregoId) })
                    }
                }

                items(uiState.ciclosAtivos, key = { "ciclo_${it.ciclo.id ?: it.ciclo.inicioAquisitivo}" }) { ciclo ->
                    CartaoCiclo(
                        ciclo = ciclo,
                        onClick = { onAbrirCiclo(uiState.empregoId, ciclo.ciclo.inicioAquisitivo) }
                    )
                }

                if (uiState.feriasSemCiclo.isNotEmpty()) {
                    item(key = "sem_ciclo_titulo") {
                        Text(
                            text = stringResource(R.string.ferias_sem_ciclo),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    items(uiState.feriasSemCiclo, key = { "sem_ciclo_${it.id}" }) { ferias ->
                        LinhaFeriasSemCiclo(ferias = ferias, onClick = { onAbrirAusencia(ferias.id) })
                    }
                }

                if (uiState.ciclosIgnorados.isNotEmpty()) {
                    item(key = "ignorados_titulo") {
                        // Cabeçalho recolhível: linha clicável com papel de botão e ícone em acento secundário.
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button, onClick = onAlternarIgnorados)
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.ferias_ciclos_ignorados, uiState.ciclosIgnorados.size),
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (uiState.mostrarIgnorados) IconesApp.Recolher else IconesApp.Expandir,
                                contentDescription = stringResource(
                                    if (uiState.mostrarIgnorados) R.string.ferias_recolher else R.string.ferias_expandir
                                ),
                                tint = acentoSecundario()
                            )
                        }
                    }
                    if (uiState.mostrarIgnorados) {
                        items(uiState.ciclosIgnorados, key = { "ignorado_${it.ciclo.id ?: it.ciclo.inicioAquisitivo}" }) { ciclo ->
                            CartaoCiclo(
                                ciclo = ciclo,
                                onClick = { onAbrirCiclo(uiState.empregoId, ciclo.ciclo.inicioAquisitivo) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CartaoOrientacaoAdmissao(onEditar: () -> Unit) {
    // Aviso de atenção (cor de warning, sem verde) + única ação principal da tela.
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AlertaInlineCard(
            tipo = TipoAlertaInline.ATENCAO,
            mensagem = stringResource(R.string.ferias_informe_admissao)
        )
        BotaoPrincipal(texto = stringResource(R.string.ferias_editar_emprego), onClick = onEditar)
    }
}

/** Ciclo vencido sem nenhum período costuma ser anterior ao uso do app: sugere o ponto de corte. */
@Composable
private fun CartaoDicaPontoDeCorte(onAbrirAjustes: () -> Unit) {
    CartaoNeutro {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.ferias_dica_ponto_de_corte),
                style = MaterialTheme.typography.bodyMedium
            )
            BotaoTexto(texto = stringResource(R.string.ferias_abrir_ajustes), onClick = onAbrirAjustes)
        }
    }
}

@Composable
private fun LinhaFeriasSemCiclo(ferias: Ausencia, onClick: () -> Unit) {
    val dias = java.time.temporal.ChronoUnit.DAYS.between(ferias.dataInicio, ferias.dataFim) + 1
    // CartaoNeutro(onClick): papel de botão e área de toque acessíveis em todo o cartão.
    CartaoNeutro(onClick = onClick) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.ferias_intervalo_datas, ferias.dataInicio.format(FORMATO_DATA), ferias.dataFim.format(FORMATO_DATA)),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            EtiquetaNeutra(pluralStringResource(R.plurals.ferias_dias, formaPlural(dias.toInt()), dias.toInt()))
        }
    }
}

@StringRes
private fun EstadoCiclo.rotulo(): Int = when (this) {
    EstadoCiclo.EM_AQUISICAO -> R.string.ferias_estado_em_aquisicao
    EstadoCiclo.DISPONIVEL -> R.string.ferias_estado_disponivel
    EstadoCiclo.PARCIAL -> R.string.ferias_estado_parcial
    EstadoCiclo.QUITADO -> R.string.ferias_estado_quitado
    EstadoCiclo.VENCIDO -> R.string.ferias_estado_vencido
    EstadoCiclo.SEM_DIREITO -> R.string.ferias_estado_sem_direito
    EstadoCiclo.IGNORADO -> R.string.ferias_estado_ignorado
}

/** Etiqueta neutra (contorno fino, sem fundo), igual à de duração das ausências. */
@Composable
private fun EtiquetaNeutra(texto: String) {
    Surface(
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

/** Cartão de um ciclo de férias: estado, números do saldo, progresso e prazo. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CartaoCiclo(ciclo: CicloComSaldo, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val saldo = ciclo.saldo
    val c = ciclo.ciclo
    val estado = ciclo.estado
    val textoPrazo = if (estado == EstadoCiclo.VENCIDO) {
        stringResource(R.string.ferias_prazo_vencido)
    } else {
        stringResource(R.string.ferias_concessivo_ate, c.fimConcessivo.format(FORMATO_DATA))
    }
    // A descrição substitui os textos internos para o TalkBack: precisa trazer tudo o que o cartão mostra.
    val descricao = stringResource(
        R.string.ferias_cartao_descricao,
        c.numero,
        c.inicioAquisitivo.format(FORMATO_DATA),
        c.fimAquisitivo.format(FORMATO_DATA),
        stringResource(estado.rotulo()),
        saldo.gozados + saldo.marcados,
        saldo.vendidos,
        saldo.restante,
        textoPrazo
    )

    CartaoNeutro(
        onClick = onClick,
        modifier = modifier.semantics { contentDescription = descricao }
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // FlowRow: com fonte grande o selo de estado desce para a linha de baixo em vez de espremer o título.
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(
                        R.string.ferias_cartao_titulo,
                        c.numero,
                        c.inicioAquisitivo.format(FORMATO_DATA),
                        c.fimAquisitivo.format(FORMATO_DATA)
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                SeloEstado(estado)
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NumeroDoSaldo(stringResource(R.string.ferias_gozados), saldo.gozados + saldo.marcados)
                NumeroDoSaldo(stringResource(R.string.ferias_vendidos), saldo.vendidos)
                NumeroDoSaldo(stringResource(R.string.ferias_restante), saldo.restante)
            }

            // Barra em Pergaminho (verde fica só no botão principal); trilho neutro.
            LinearProgressIndicator(
                progress = { (saldo.consumidos.toFloat() / saldo.diasDeDireito.coerceAtLeast(1)).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
                color = acentoSecundario(),
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )

            Text(
                text = textoPrazo,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Selo do estado do ciclo. Neutro na maioria dos estados; Vencido e Sem direito usam a cor de aviso
 * com ícone. Verde/vermelho são reservados a entrada/saída e não indicam estado aqui.
 */
@Composable
private fun SeloEstado(estado: EstadoCiclo) {
    val alerta = estado == EstadoCiclo.VENCIDO || estado == EstadoCiclo.SEM_DIREITO
    val fundo = if (alerta) warningContainerColor() else Color.Transparent
    // Estados neutros: só contorno fino; alertas mantêm o fundo de warning.
    val contorno = if (alerta) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    val conteudo = if (alerta) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(shape = CircleShape, color = fundo, border = contorno) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (alerta) {
                Icon(
                    imageVector = IconesApp.Alerta,
                    contentDescription = null,
                    tint = conteudo,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(text = stringResource(estado.rotulo()), style = MaterialTheme.typography.labelMedium, color = conteudo)
        }
    }
}

@Composable
private fun NumeroDoSaldo(rotulo: String, valor: Int, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(text = valor.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
            text = rotulo,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
