package br.com.tlmacedo.meuponto.presentation.screen.settings.design

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.AntecedenciaNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.TomMensagensNotificacao
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.SettingsSearchTargets
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.searchTargetHighlight
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import kotlinx.coroutines.delay

/** Opções de "Alertar em": só as antecedências reais (>= 0 minutos). */
private val opcoesAlerta = AntecedenciaNotificacao.entries
    .filter { it.minutos >= 0 }
    .map { it.minutos to it.label }

/**
 * Ações da tela. As que abrem telas do Android ficam na tela (precisam de Context); as demais vêm do ViewModel.
 * Agrupadas aqui para o corpo da tela ser testável sem Hilt.
 */
internal class NotificacoesAcoes(
    val onAlternarNotificacoes: () -> Unit = {},
    val onAbrirConfiguracoesNotificacao: () -> Unit = {},
    val onAbrirAlarmeExato: () -> Unit = {},
    val onAbrirNaoPerturbe: () -> Unit = {},
    val onAbrirNotificacoesDoDia: () -> Unit = {},
    val onPermitirVerAgendadas: (Boolean) -> Unit = {},
    val onVibracao: () -> Unit = {},
    val onSom: () -> Unit = {},
    val onTocarIncessantemente: (Boolean) -> Unit = {},
    val onHoraComecaAtivo: (Boolean) -> Unit = {},
    val onHoraComecaAntes: (Int) -> Unit = {},
    val onHoraComecaDepois: (Int) -> Unit = {},
    val onHoraIntervaloAtivo: (Boolean) -> Unit = {},
    val onHoraIntervaloAntes: (Int) -> Unit = {},
    val onHoraIntervaloDepois: (Int) -> Unit = {},
    val onHoraRetornarAtivo: (Boolean) -> Unit = {},
    val onHoraRetornarAntes: (Int) -> Unit = {},
    val onHoraRetornarDepois: (Int) -> Unit = {},
    val onHoraSaidaAtivo: (Boolean) -> Unit = {},
    val onHoraSaidaAntes: (Int) -> Unit = {},
    val onHoraSaidaDepois: (Int) -> Unit = {},
    val onTurnoMaximoAtivo: (Boolean) -> Unit = {},
    val onTurnoMaximoAntecedencia: (Int) -> Unit = {},
    val onJornadaMaximaAtivo: (Boolean) -> Unit = {},
    val onJornadaMaximaAntecedencia: (Int) -> Unit = {},
    val onSaldoPositivo: (Boolean) -> Unit = {},
    val onTomMensagens: (TomMensagensNotificacao) -> Unit = {},
)

private fun resumoAtivos(ativos: Int, total: Int) = "$ativos de $total ativos"

private fun rotuloTom(tom: TomMensagensNotificacao) = when (tom) {
    TomMensagensNotificacao.SERIAS -> "Sérias"
    TomMensagensNotificacao.MISTURAR -> "Misturar"
    TomMensagensNotificacao.ENGRACADAS -> "Engraçadas"
    TomMensagensNotificacao.SARCASTICAS -> "Sarcásticas"
}

/**
 * Corpo da tela de Notificações: cartão mestre, aviso do Android e um só cartão neutro com 4 seções recolhíveis.
 * Salva na hora (sem barra de salvar). Busca de configurações: ao receber [alvoBusca], expande a seção do alvo e
 * rola até ela; o destaque ([alvoDestacado]) fica na seção. Sem alvo, só "Permissões e comportamento" abre de
 * início, e apenas se houver pendência de permissão. [secoesAbertasInicial] ("permissoes", "lembretes", "alertas",
 * "estilo") força seções abertas (usado nas capturas de teste).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun NotificacoesConteudo(
    uiState: NotificacoesUiState,
    sistemaHabilitado: Boolean,
    alvoBusca: String?,
    alvoDestacado: String?,
    acoes: NotificacoesAcoes,
    modifier: Modifier = Modifier,
    secoesAbertasInicial: Set<String> = emptySet(),
) {
    val pendencia = !sistemaHabilitado || !uiState.podeAgendarExato
    var permissoesAberta by rememberSaveable { mutableStateOf(pendencia || "permissoes" in secoesAbertasInicial) }
    var lembretesAberta by rememberSaveable { mutableStateOf("lembretes" in secoesAbertasInicial) }
    var alertasAberta by rememberSaveable { mutableStateOf("alertas" in secoesAbertasInicial) }
    var estiloAberta by rememberSaveable { mutableStateOf("estilo" in secoesAbertasInicial) }
    val rolagemMestre = remember { BringIntoViewRequester() }
    val rolagemPermissoes = remember { BringIntoViewRequester() }
    val rolagemLembretes = remember { BringIntoViewRequester() }
    val rolagemAlertas = remember { BringIntoViewRequester() }
    val rolagemEstilo = remember { BringIntoViewRequester() }
    val habilitadas = uiState.notificacoesHabilitadas

    // Contrato da busca (antes: índices da lista + warningOffset): abre a seção do alvo e rola até ela.
    // Com as notificações desligadas as seções não existem: o destino é sempre o cartão mestre.
    LaunchedEffect(alvoBusca, habilitadas) {
        if (alvoBusca == null) return@LaunchedEffect
        val (abrir, requisitor) = when {
            alvoBusca == SettingsSearchTargets.NOTIFICACOES_GERAL || !habilitadas -> ({}) to rolagemMestre
            alvoBusca == SettingsSearchTargets.NOTIFICACOES_PERMISSOES -> ({ permissoesAberta = true }) to rolagemPermissoes
            alvoBusca == SettingsSearchTargets.NOTIFICACOES_PONTO -> ({ lembretesAberta = true }) to rolagemLembretes
            alvoBusca == SettingsSearchTargets.NOTIFICACOES_BANCO -> ({ alertasAberta = true }) to rolagemAlertas
            alvoBusca == SettingsSearchTargets.NOTIFICACOES_MENSAGENS -> ({ estiloAberta = true }) to rolagemEstilo
            else -> return@LaunchedEffect
        }
        abrir()
        delay(100) // espera a seção expandir antes de rolar
        requisitor.bringIntoView()
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        CartaoMestreNotificacoes(
            habilitado = habilitadas,
            onAlternar = acoes.onAlternarNotificacoes,
            modifier = Modifier
                .bringIntoViewRequester(rolagemMestre)
                .searchTargetHighlight(
                    alvoDestacado != null &&
                        (alvoDestacado == SettingsSearchTargets.NOTIFICACOES_GERAL || !habilitadas),
                    MaterialTheme.colorScheme.primary,
                ),
        )

        if (habilitadas && !sistemaHabilitado) {
            AvisoNotificacoesDoSistema(
                titulo = "Notificações do Android desativadas",
                mensagem = "Ative as notificações do app no Android para receber lembretes e alertas.",
                rotuloAcao = "Abrir configurações",
                onAcao = acoes.onAbrirConfiguracoesNotificacao,
            )
        }

        if (habilitadas) {
            CartaoNeutroPrivacidade {
                Column {
                    SecaoPermissoes(
                        uiState, permissoesAberta, { permissoesAberta = !permissoesAberta }, acoes,
                        Modifier
                            .bringIntoViewRequester(rolagemPermissoes)
                            .searchTargetHighlight(
                                alvoDestacado == SettingsSearchTargets.NOTIFICACOES_PERMISSOES,
                                MaterialTheme.colorScheme.primary,
                            ),
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SecaoLembretes(
                        uiState, lembretesAberta, { lembretesAberta = !lembretesAberta }, acoes,
                        Modifier
                            .bringIntoViewRequester(rolagemLembretes)
                            .searchTargetHighlight(
                                alvoDestacado == SettingsSearchTargets.NOTIFICACOES_PONTO,
                                MaterialTheme.colorScheme.primary,
                            ),
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SecaoAlertas(
                        uiState, alertasAberta, { alertasAberta = !alertasAberta }, acoes,
                        Modifier
                            .bringIntoViewRequester(rolagemAlertas)
                            .searchTargetHighlight(
                                alvoDestacado == SettingsSearchTargets.NOTIFICACOES_BANCO,
                                MaterialTheme.colorScheme.primary,
                            ),
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SecaoRecolhivelPrivacidade(
                        titulo = "Estilo das mensagens",
                        icone = IconesApp.Notificacoes,
                        resumo = rotuloTom(uiState.tomMensagens),
                        expandido = estiloAberta,
                        onAlternar = { estiloAberta = !estiloAberta },
                        modifier = Modifier
                            .bringIntoViewRequester(rolagemEstilo)
                            .searchTargetHighlight(
                                alvoDestacado == SettingsSearchTargets.NOTIFICACOES_MENSAGENS,
                                MaterialTheme.colorScheme.primary,
                            ),
                    ) {
                        Column {
                            EstiloMensagensConteudo(
                                tomSelecionado = uiState.tomMensagens,
                                onSelecionar = acoes.onTomMensagens,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SecaoPermissoes(
    uiState: NotificacoesUiState,
    expandido: Boolean,
    onAlternar: () -> Unit,
    acoes: NotificacoesAcoes,
    modifier: Modifier,
) {
    val ativos = listOf(
        uiState.podeAgendarExato, uiState.permitirVerAgendadas, uiState.vibracaoHabilitada,
        uiState.somHabilitado, uiState.config.tocarIncessantemente, uiState.podeIgnorarNaoPerturbe,
    ).count { it }
    SecaoRecolhivelPrivacidade(
        titulo = "Permissões e comportamento",
        icone = IconesApp.Seguranca,
        resumo = resumoAtivos(ativos, 6),
        expandido = expandido,
        onAlternar = onAlternar,
        modifier = modifier,
    ) {
        Column {
            LinhaPermissaoNotificacoes(
                titulo = "Autorizar alertas em horário exato",
                subtitulo = if (uiState.podeAgendarExato) {
                    "Permissão ativa. O app pode disparar alertas no horário exato."
                } else {
                    "Ative para o app disparar alertas no horário exato."
                },
                valor = if (uiState.podeAgendarExato) "Autorizado" else "Ajustar",
                onClick = acoes.onAbrirAlarmeExato,
            )
            Divisor()
            LinhaSwitchNotificacoes(
                titulo = "Permitir ver notificações agendadas",
                subtitulo = "Veja e acompanhe as notificações programadas",
                checked = uiState.permitirVerAgendadas,
                onCheckedChange = acoes.onPermitirVerAgendadas,
            )
            SubitensAnimados(uiState.permitirVerAgendadas) {
                LinhaPermissaoNotificacoes(
                    titulo = "Visualizar notificações do dia",
                    subtitulo = "Abra a lista de notificações programadas para hoje",
                    valor = "Abrir",
                    onClick = acoes.onAbrirNotificacoesDoDia,
                    subitem = true,
                )
            }
            Divisor()
            LinhaSwitchNotificacoes(
                titulo = "Vibração",
                subtitulo = "Defina se os alertas devem vibrar",
                checked = uiState.vibracaoHabilitada,
                onCheckedChange = { acoes.onVibracao() },
            )
            Divisor()
            LinhaSwitchNotificacoes(
                titulo = "Som",
                subtitulo = "Defina se os alertas devem tocar som",
                checked = uiState.somHabilitado,
                onCheckedChange = { acoes.onSom() },
            )
            SubitensAnimados(uiState.somHabilitado) {
                LinhaPermissaoNotificacoes(
                    titulo = "Som de notificação",
                    subtitulo = "Escolha o som nas configurações do Android",
                    valor = "Abrir",
                    onClick = acoes.onAbrirConfiguracoesNotificacao,
                    subitem = true,
                )
            }
            Divisor()
            LinhaSwitchNotificacoes(
                titulo = "Tocar incessantemente",
                subtitulo = "Mantém toque e vibração até você visualizar a notificação",
                checked = uiState.config.tocarIncessantemente,
                onCheckedChange = acoes.onTocarIncessantemente,
            )
            Divisor()
            LinhaPermissaoNotificacoes(
                titulo = "Ignorar modo \"Não Perturbe\"",
                subtitulo = if (uiState.podeIgnorarNaoPerturbe) {
                    "Permissão ativa. O app pode alertar mesmo no modo Não Perturbe."
                } else {
                    "Ative para permitir alertas mesmo no modo Não Perturbe."
                },
                valor = if (uiState.podeIgnorarNaoPerturbe) "Autorizado" else "Ajustar",
                onClick = acoes.onAbrirNaoPerturbe,
            )
        }
    }
}

@Composable
private fun SecaoLembretes(
    uiState: NotificacoesUiState,
    expandido: Boolean,
    onAlternar: () -> Unit,
    acoes: NotificacoesAcoes,
    modifier: Modifier,
) {
    val c = uiState.config
    SecaoRecolhivelPrivacidade(
        titulo = "Lembretes",
        icone = IconesApp.Ponto,
        resumo = resumoAtivos(
            listOf(c.horaComecaAtivo, c.horaIntervaloAtivo, c.horaRetornarAtivo, c.horaIrCasaAtivo).count { it },
            4,
        ),
        expandido = expandido,
        onAlternar = onAlternar,
        modifier = modifier,
    ) {
        Column {
            LinhaLembreteNotificacoes(
                titulo = "Hora de começar",
                subtitulo = "Avise-me quando chegar a hora de começar o trabalho",
                ativo = c.horaComecaAtivo,
                minutosAntes = c.entradaAntesMinutos,
                minutosDepois = c.entradaDepoisMinutos,
                onAtivoChange = acoes.onHoraComecaAtivo,
                onAntesChange = acoes.onHoraComecaAntes,
                onDepoisChange = acoes.onHoraComecaDepois,
            )
            Divisor()
            LinhaLembreteNotificacoes(
                titulo = "Hora do intervalo",
                subtitulo = "Avise-me quando chegar a hora do intervalo",
                ativo = c.horaIntervaloAtivo,
                minutosAntes = c.intervaloAntesMinutos,
                minutosDepois = c.intervaloDepoisMinutos,
                onAtivoChange = acoes.onHoraIntervaloAtivo,
                onAntesChange = acoes.onHoraIntervaloAntes,
                onDepoisChange = acoes.onHoraIntervaloDepois,
            )
            Divisor()
            LinhaLembreteNotificacoes(
                titulo = "Hora de retornar",
                subtitulo = "Avise-me quando o tempo de intervalo estiver completo",
                ativo = c.horaRetornarAtivo,
                minutosAntes = c.retornoAntesMinutos,
                minutosDepois = c.retornoDepoisMinutos,
                onAtivoChange = acoes.onHoraRetornarAtivo,
                onAntesChange = acoes.onHoraRetornarAntes,
                onDepoisChange = acoes.onHoraRetornarDepois,
            )
            Divisor()
            LinhaLembreteNotificacoes(
                titulo = "Hora de saída",
                subtitulo = "Avise-me quando estiver perto do horário de saída",
                ativo = c.horaIrCasaAtivo,
                minutosAntes = c.saidaAntesMinutos,
                minutosDepois = c.saidaDepoisMinutos,
                onAtivoChange = acoes.onHoraSaidaAtivo,
                onAntesChange = acoes.onHoraSaidaAntes,
                onDepoisChange = acoes.onHoraSaidaDepois,
            )
        }
    }
}

@Composable
private fun SecaoAlertas(
    uiState: NotificacoesUiState,
    expandido: Boolean,
    onAlternar: () -> Unit,
    acoes: NotificacoesAcoes,
    modifier: Modifier,
) {
    val c = uiState.config
    val saldoAtivo = c.bancoHorasPositivoAtivo && uiState.bancoHorasDisponivel
    SecaoRecolhivelPrivacidade(
        titulo = "Alertas",
        icone = IconesApp.Alerta,
        resumo = resumoAtivos(listOf(c.turnoMaximoExcedidoAtivo, c.jornadaMaximaExcedidaAtivo, saldoAtivo).count { it }, 3),
        expandido = expandido,
        onAlternar = onAlternar,
        modifier = modifier,
    ) {
        Column {
            LinhaAlertaNotificacoes(
                titulo = "Turno máximo permitido",
                subtitulo = "Avise-me quando o turno máximo de trabalho estiver próximo ou for excedido",
                ativo = c.turnoMaximoExcedidoAtivo,
                minutos = c.turnoMaximoAntecedenciaMinutos,
                opcoes = opcoesAlerta,
                onAtivoChange = acoes.onTurnoMaximoAtivo,
                onMinutosChange = acoes.onTurnoMaximoAntecedencia,
            )
            Divisor()
            LinhaAlertaNotificacoes(
                titulo = "Jornada máxima permitida",
                subtitulo = "Avise-me quando a jornada máxima diária estiver próxima ou for excedida",
                ativo = c.jornadaMaximaExcedidaAtivo,
                minutos = c.jornadaMaximaAntecedenciaMinutos,
                opcoes = opcoesAlerta,
                onAtivoChange = acoes.onJornadaMaximaAtivo,
                onMinutosChange = acoes.onJornadaMaximaAntecedencia,
            )
            Divisor()
            LinhaSwitchNotificacoes(
                titulo = "Saldo positivo",
                subtitulo = if (uiState.bancoHorasDisponivel) {
                    "Avise-me quando o banco sair do negativo e ficar zerado ou positivo"
                } else {
                    "Disponível apenas quando o banco de horas estiver ativo"
                },
                checked = saldoAtivo,
                enabled = uiState.bancoHorasDisponivel,
                onCheckedChange = acoes.onSaldoPositivo,
            )
        }
    }
}

@Composable
private fun Divisor() = HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
