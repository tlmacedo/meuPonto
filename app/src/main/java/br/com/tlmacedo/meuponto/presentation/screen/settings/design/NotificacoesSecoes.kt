package br.com.tlmacedo.meuponto.presentation.screen.settings.design

import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.presentation.components.ESPERA_DA_EXPANSAO_MS
import br.com.tlmacedo.meuponto.presentation.components.GrupoRecolhivel
import br.com.tlmacedo.meuponto.presentation.components.ItemDeChave
import br.com.tlmacedo.meuponto.presentation.components.CartaoDeGrupos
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
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/** Opções de "Alertar em": só as antecedências reais (>= 0 minutos), cada uma com o recurso do rótulo. */
private val opcoesAlerta = AntecedenciaNotificacao.entries
    .filter { it.minutos >= 0 }
    .map { it.minutos to it.rotuloRes() }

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

@Composable
private fun resumoAtivos(ativos: Int, total: Int) = stringResource(R.string.config_de_ativos, ativos, total)

@Composable
private fun rotuloTom(tom: TomMensagensNotificacao) = when (tom) {
    TomMensagensNotificacao.SERIAS -> stringResource(R.string.config_serias)
    TomMensagensNotificacao.MISTURAR -> stringResource(R.string.config_misturar)
    TomMensagensNotificacao.ENGRACADAS -> stringResource(R.string.config_engracadas)
    TomMensagensNotificacao.SARCASTICAS -> stringResource(R.string.config_sarcasticas)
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
        delay(ESPERA_DA_EXPANSAO_MS) // espera a seção expandir antes de rolar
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
                titulo = stringResource(R.string.config_notificacoes_do_android_desativadas),
                mensagem = stringResource(R.string.config_ative_as_notificacoes_do_app_no),
                rotuloAcao = stringResource(R.string.config_abrir_configuracoes),
                onAcao = acoes.onAbrirConfiguracoesNotificacao,
            )
        }

        if (habilitadas) {
            CartaoDeGrupos {
                SecaoPermissoes(
                    uiState, permissoesAberta, { permissoesAberta = !permissoesAberta }, acoes,
                    Modifier
                        .bringIntoViewRequester(rolagemPermissoes)
                        .searchTargetHighlight(
                            alvoDestacado == SettingsSearchTargets.NOTIFICACOES_PERMISSOES,
                            MaterialTheme.colorScheme.primary,
                        ),
                )
                SecaoLembretes(
                    uiState, lembretesAberta, { lembretesAberta = !lembretesAberta }, acoes,
                    Modifier
                        .bringIntoViewRequester(rolagemLembretes)
                        .searchTargetHighlight(
                            alvoDestacado == SettingsSearchTargets.NOTIFICACOES_PONTO,
                            MaterialTheme.colorScheme.primary,
                        ),
                )
                SecaoAlertas(
                    uiState, alertasAberta, { alertasAberta = !alertasAberta }, acoes,
                    Modifier
                        .bringIntoViewRequester(rolagemAlertas)
                        .searchTargetHighlight(
                            alvoDestacado == SettingsSearchTargets.NOTIFICACOES_BANCO,
                            MaterialTheme.colorScheme.primary,
                        ),
                )
                GrupoRecolhivel(
                    titulo = stringResource(R.string.config_estilo_das_mensagens),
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
    GrupoRecolhivel(
        titulo = stringResource(R.string.config_permissoes_e_comportamento),
        icone = IconesApp.Seguranca,
        resumo = resumoAtivos(ativos, 6),
        expandido = expandido,
        onAlternar = onAlternar,
        modifier = modifier,
    ) {
        Column {
            LinhaPermissaoNotificacoes(
                titulo = stringResource(R.string.config_autorizar_alertas_em_horario_exato),
                icone = IconesApp.Alarme,
                subtitulo = if (uiState.podeAgendarExato) {
                    stringResource(R.string.config_permissao_ativa_o_app_pode_disparar)
                } else {
                    stringResource(R.string.config_ative_para_o_app_disparar_alertas)
                },
                valor = if (uiState.podeAgendarExato) stringResource(R.string.config_autorizado) else stringResource(R.string.config_ajustar),
                onClick = acoes.onAbrirAlarmeExato,
            )
            Divisor()
            ItemDeChave(
                titulo = stringResource(R.string.config_permitir_ver_notificacoes_agendadas),
                icone = IconesApp.Calendario,
                descricao = stringResource(R.string.config_veja_e_acompanhe_as_notificacoes_programadas),
                checked = uiState.permitirVerAgendadas,
                onCheckedChange = acoes.onPermitirVerAgendadas,
            )
            SubitensAnimados(uiState.permitirVerAgendadas) {
                LinhaPermissaoNotificacoes(
                    titulo = stringResource(R.string.config_visualizar_notificacoes_do_dia),
                    icone = IconesApp.Lista,
                    subtitulo = stringResource(R.string.config_abra_a_lista_de_notificacoes_programadas),
                    valor = stringResource(R.string.config_abrir),
                    onClick = acoes.onAbrirNotificacoesDoDia,
                    subitem = true,
                )
            }
            Divisor()
            ItemDeChave(
                titulo = stringResource(R.string.config_vibracao),
                icone = IconesApp.Vibracao,
                descricao = stringResource(R.string.config_defina_se_os_alertas_devem_vibrar),
                checked = uiState.vibracaoHabilitada,
                onCheckedChange = { acoes.onVibracao() },
            )
            Divisor()
            ItemDeChave(
                titulo = stringResource(R.string.config_som),
                icone = IconesApp.Som,
                descricao = stringResource(R.string.config_defina_se_os_alertas_devem_tocar),
                checked = uiState.somHabilitado,
                onCheckedChange = { acoes.onSom() },
            )
            SubitensAnimados(uiState.somHabilitado) {
                LinhaPermissaoNotificacoes(
                    titulo = stringResource(R.string.config_som_de_notificacao),
                    icone = IconesApp.SomDeNotificacao,
                    subtitulo = stringResource(R.string.config_escolha_o_som_nas_configuracoes_do),
                    valor = stringResource(R.string.config_abrir),
                    onClick = acoes.onAbrirConfiguracoesNotificacao,
                    subitem = true,
                )
            }
            Divisor()
            ItemDeChave(
                titulo = stringResource(R.string.config_tocar_incessantemente),
                icone = IconesApp.Recorrente,
                descricao = stringResource(R.string.config_mantem_toque_e_vibracao_ate_voce),
                checked = uiState.config.tocarIncessantemente,
                onCheckedChange = acoes.onTocarIncessantemente,
            )
            Divisor()
            LinhaPermissaoNotificacoes(
                titulo = stringResource(R.string.config_ignorar_modo_nao_perturbe),
                icone = IconesApp.NaoPerturbe,
                subtitulo = if (uiState.podeIgnorarNaoPerturbe) {
                    stringResource(R.string.config_permissao_ativa_o_app_pode_alertar)
                } else {
                    stringResource(R.string.config_ative_para_permitir_alertas_mesmo_no)
                },
                valor = if (uiState.podeIgnorarNaoPerturbe) stringResource(R.string.config_autorizado) else stringResource(R.string.config_ajustar),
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
    GrupoRecolhivel(
        titulo = stringResource(R.string.config_lembretes),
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
                titulo = stringResource(R.string.config_hora_de_comecar),
                icone = IconesApp.Entrada,
                subtitulo = stringResource(R.string.config_avise_me_quando_chegar_a_hora),
                ativo = c.horaComecaAtivo,
                minutosAntes = c.entradaAntesMinutos,
                minutosDepois = c.entradaDepoisMinutos,
                onAtivoChange = acoes.onHoraComecaAtivo,
                onAntesChange = acoes.onHoraComecaAntes,
                onDepoisChange = acoes.onHoraComecaDepois,
            )
            Divisor()
            LinhaLembreteNotificacoes(
                titulo = stringResource(R.string.config_hora_do_intervalo),
                icone = IconesApp.Cafe,
                subtitulo = stringResource(R.string.config_avise_me_quando_chegar_a_hora_2),
                ativo = c.horaIntervaloAtivo,
                minutosAntes = c.intervaloAntesMinutos,
                minutosDepois = c.intervaloDepoisMinutos,
                onAtivoChange = acoes.onHoraIntervaloAtivo,
                onAntesChange = acoes.onHoraIntervaloAntes,
                onDepoisChange = acoes.onHoraIntervaloDepois,
            )
            Divisor()
            LinhaLembreteNotificacoes(
                titulo = stringResource(R.string.config_hora_de_retornar),
                icone = IconesApp.Restaurar,
                subtitulo = stringResource(R.string.config_avise_me_quando_o_tempo_de),
                ativo = c.horaRetornarAtivo,
                minutosAntes = c.retornoAntesMinutos,
                minutosDepois = c.retornoDepoisMinutos,
                onAtivoChange = acoes.onHoraRetornarAtivo,
                onAntesChange = acoes.onHoraRetornarAntes,
                onDepoisChange = acoes.onHoraRetornarDepois,
            )
            Divisor()
            LinhaLembreteNotificacoes(
                titulo = stringResource(R.string.config_hora_de_saida),
                icone = IconesApp.Saida,
                subtitulo = stringResource(R.string.config_avise_me_quando_estiver_perto_do),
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
    GrupoRecolhivel(
        titulo = stringResource(R.string.config_alertas),
        icone = IconesApp.Alerta,
        resumo = resumoAtivos(listOf(c.turnoMaximoExcedidoAtivo, c.jornadaMaximaExcedidaAtivo, saldoAtivo).count { it }, 3),
        expandido = expandido,
        onAlternar = onAlternar,
        modifier = modifier,
    ) {
        Column {
            LinhaAlertaNotificacoes(
                titulo = stringResource(R.string.config_turno_maximo_permitido),
                icone = IconesApp.HorasExtras,
                subtitulo = stringResource(R.string.config_avise_me_quando_o_turno_maximo),
                ativo = c.turnoMaximoExcedidoAtivo,
                minutos = c.turnoMaximoAntecedenciaMinutos,
                opcoes = opcoesAlerta,
                onAtivoChange = acoes.onTurnoMaximoAtivo,
                onMinutosChange = acoes.onTurnoMaximoAntecedencia,
            )
            Divisor()
            LinhaAlertaNotificacoes(
                titulo = stringResource(R.string.config_jornada_maxima_permitida),
                icone = IconesApp.CargaHoraria,
                subtitulo = stringResource(R.string.config_avise_me_quando_a_jornada_maxima),
                ativo = c.jornadaMaximaExcedidaAtivo,
                minutos = c.jornadaMaximaAntecedenciaMinutos,
                opcoes = opcoesAlerta,
                onAtivoChange = acoes.onJornadaMaximaAtivo,
                onMinutosChange = acoes.onJornadaMaximaAntecedencia,
            )
            Divisor()
            ItemDeChave(
                titulo = stringResource(R.string.config_saldo_positivo),
                icone = IconesApp.TendenciaAlta,
                descricao = if (uiState.bancoHorasDisponivel) {
                    stringResource(R.string.config_avise_me_quando_o_banco_sair)
                } else {
                    stringResource(R.string.config_disponivel_apenas_quando_o_banco_de)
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
