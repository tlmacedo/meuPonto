// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/navigation/MeuPontoNavHost.kt
package br.com.tlmacedo.meuponto.presentation.navigation

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import br.com.tlmacedo.meuponto.presentation.screen.assinatura.AssinaturaScreen
import br.com.tlmacedo.meuponto.presentation.screen.auditoria.AuditoriaScreen
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.form.AusenciaFormScreen
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.list.AusenciasScreen
import br.com.tlmacedo.meuponto.presentation.screen.ferias.ajustes.AjustesFeriasScreen
import br.com.tlmacedo.meuponto.presentation.screen.ferias.ciclo.CicloFeriasScreen
import br.com.tlmacedo.meuponto.presentation.screen.ferias.hub.FeriasHubScreen
import br.com.tlmacedo.meuponto.presentation.screen.bancohoras.ExplicacaoSaldoScreen
import br.com.tlmacedo.meuponto.presentation.screen.calculadora.CalculadoraSalarioScreen
import br.com.tlmacedo.meuponto.presentation.screen.chamado.create.ChamadoCreateScreen
import br.com.tlmacedo.meuponto.presentation.screen.chamado.detail.ChamadoDetailScreen
import br.com.tlmacedo.meuponto.presentation.screen.chamado.list.ChamadoListScreen
import br.com.tlmacedo.meuponto.presentation.screen.editponto.EditPontoScreen
import br.com.tlmacedo.meuponto.presentation.screen.graficos.GraficosRoute
import br.com.tlmacedo.meuponto.presentation.screen.historicociclos.HistoricoCiclosScreen
import br.com.tlmacedo.meuponto.presentation.screen.history.HistoryScreen
import br.com.tlmacedo.meuponto.presentation.screen.home.HomeScreen
import br.com.tlmacedo.meuponto.presentation.screen.horasextras.HorasExtrasScreen
import br.com.tlmacedo.meuponto.presentation.screen.lixeira.LixeiraScreen
import br.com.tlmacedo.meuponto.presentation.screen.pendencias.PendenciasScreen
import br.com.tlmacedo.meuponto.presentation.screen.relatorios.RelatoriosScreen
import br.com.tlmacedo.meuponto.presentation.screen.settings.comprovantes.ComprovantesScreen
import br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.EmpregoSettingsDetailScreen
import br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.GerenciarEmpregosScreen
import br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.ajustes.AjusteSaldoEmpregoScreen
import br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.cargos.CargosScreen
import br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.cargos.EditarCargoScreen
import br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.ciclos.IniciosCicloBancoScreen
import br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.configuracoes.LocalizacaoTrabalhoScreen
import br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.configuracoes.OpcoesRegistroScreen
import br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.editar.EditarEmpregoScreen
import br.com.tlmacedo.meuponto.presentation.screen.settings.feriados.editar.EditarFeriadoScreen
import br.com.tlmacedo.meuponto.presentation.screen.settings.global.GlobalSettingsScreen
import br.com.tlmacedo.meuponto.presentation.screen.settings.horarios.HorariosScreen
import br.com.tlmacedo.meuponto.presentation.screen.settings.jornada.JornadaScreen
import br.com.tlmacedo.meuponto.presentation.screen.settings.main.SettingsMainScreen
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.SettingsSearchDestination
import br.com.tlmacedo.meuponto.presentation.screen.settings.sobre.AjudaScreen
import br.com.tlmacedo.meuponto.presentation.screen.settings.sobre.GuiaRecursosScreen
import br.com.tlmacedo.meuponto.presentation.screen.settings.sobre.HistoricoAlteracoesScreen
import br.com.tlmacedo.meuponto.presentation.screen.settings.sobre.SobreScreen
import br.com.tlmacedo.meuponto.presentation.screen.settings.update.AtualizacaoSoftwareScreen
import br.com.tlmacedo.meuponto.presentation.screen.settings.versoes.EditarVersaoScreen
import br.com.tlmacedo.meuponto.presentation.screen.settings.versoes.VersoesJornadaScreen
import br.com.tlmacedo.meuponto.presentation.screen.settings.versoes.comparar.CompararVersoesScreen

/**
 * Extensão para definir as rotas principais da aplicação MeuPonto.
 *
 * @param navController Controlador de navegação
 */
@OptIn(ExperimentalSharedTransitionApi::class)
fun NavGraphBuilder.meuPontoNavGraph(
    navController: NavHostController,
    sharedTransitionScope: SharedTransitionScope
) {
    // ===== TELAS PRINCIPAIS =====

    composable(
        route = MeuPontoDestinations.HOME,
        arguments = listOf(
            navArgument(MeuPontoDestinations.ARG_DATA) {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        val dataString = backStackEntry.arguments?.getString(MeuPontoDestinations.ARG_DATA)

        HomeScreen(
            dataSelecionadaInicial = dataString,
            sharedTransitionScope = sharedTransitionScope,
            animatedVisibilityScope = this@composable,
            onNavigateToHistorico = {
                navController.navigate(MeuPontoDestinations.HISTORY_BASE)
            },
            onNavigateToConfiguracoes = {
                navController.navigate(MeuPontoDestinations.SETTINGS)
            },
            onNavigateToEditarPonto = { pontoId ->
                navController.navigate(MeuPontoDestinations.editPonto(pontoId))
            },
            onNavigateToNovoEmprego = {
                navController.navigate(MeuPontoDestinations.editarEmprego(-1L))
            },
            onNavigateToEditarEmprego = { empregoId ->
                navController.navigate(MeuPontoDestinations.editarEmprego(empregoId))
            },
            onNavigateToHistoricoCiclos = {
                navController.navigate(MeuPontoDestinations.HISTORICO_CICLOS)
            },
            onNavigateToGraficos = { data ->
                navController.navigate(MeuPontoDestinations.graficosComData(data))
            },
            onNavigateToEditarJornada = { empregoId ->
                navController.navigate(MeuPontoDestinations.versoesJornada(empregoId))
            },
            onNavigateToPendencias = {
                navController.navigate(MeuPontoDestinations.PENDENCIAS)
            },
            onNavigateToNovaAusencia = { data ->
                navController.navigate(MeuPontoDestinations.novaAusencia(data = data))
            },
            onNavigateToNovoFeriado = { data ->
                navController.navigate(MeuPontoDestinations.novoFeriado(data = data))
            },
            onNavigateToEditarFeriado = { feriadoId ->
                navController.navigate(MeuPontoDestinations.editarFeriado(feriadoId))
            },
            onNavigateToBackup = {
                navController.navigate(MeuPontoDestinations.BACKUP)
            },
            onNavigateToEditorImagemAusencia = { ausenciaId ->
                navController.navigate(MeuPontoDestinations.editarAusencia(ausenciaId))
            },
            onNavigateToEditarAusencia = { ausenciaId ->
                navController.navigate(MeuPontoDestinations.editarAusencia(ausenciaId))
            },
            onNavigateToFerias = { empregoId ->
                navController.navigate(MeuPontoDestinations.feriasEmprego(empregoId))
            },
            onBack = if (navController.previousBackStackEntry != null) {
                { navController.popBackStack() }
            } else null
        )
    }


    composable(
        route = MeuPontoDestinations.HISTORY,
        arguments = listOf(
            navArgument(MeuPontoDestinations.ARG_FILTRO) {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) {
        HistoryScreen(
            onNavigateBack = { navController.popBackStack() },
            onNavigateToDay = { navController.navigate(MeuPontoDestinations.homeComData(it.toString())) },
            onEditarFeriado = { navController.navigate(MeuPontoDestinations.editarFeriado(it)) },
            onEditarAusencia = { navController.navigate(MeuPontoDestinations.editarAusencia(it)) },
            onNovaAusenciaComData = { navController.navigate(MeuPontoDestinations.novaAusencia(data = it)) },
            onNovoFeriadoComData = { navController.navigate(MeuPontoDestinations.novoFeriado(data = it)) },
            onNavigateToGraficos = { navController.navigate(MeuPontoDestinations.GRAFICOS_BASE) })
    }

    // ===== CHAMADOS =====
    composable(
        route = MeuPontoDestinations.CHAMADOS_LIST_ROUTE,
        arguments = listOf(
            navArgument(MeuPontoDestinations.ARG_AGUARDANDO_VALIDACAO) {
                type = NavType.BoolType
                defaultValue = false
            }
        )
    ) {
        ChamadoListScreen(
            onNavigateBack = { navController.popBackStack() },
            onNavigateToDetail = { chamadoId ->
                navController.navigate(MeuPontoDestinations.chamadoDetail(chamadoId))
            },
            onNavigateToCreate = {
                navController.navigate(MeuPontoDestinations.chamadoCreate())
            })
    }

    composable(
        route = MeuPontoDestinations.CHAMADO_DETAIL,
        arguments = listOf(
            navArgument(MeuPontoDestinations.ARG_CHAMADO_ID) {
                type = NavType.LongType
            },
            navArgument(MeuPontoDestinations.ARG_RESPOSTA_URI) {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) {
        ChamadoDetailScreen(
            onNavigateBack = { navController.popBackStack() },
            onAbrirChamadoRelacionado = { chamadoId ->
                navController.navigate(MeuPontoDestinations.chamadoCreate(chamadoId))
            }
        )
    }

    composable(
        route = MeuPontoDestinations.CHAMADO_CREATE,
        arguments = listOf(
            navArgument(MeuPontoDestinations.ARG_CHAMADO_ORIGEM_ID) {
                type = NavType.LongType
                defaultValue = -1L
            }
        )
    ) {
        ChamadoCreateScreen(
            onNavigateBack = { navController.popBackStack() },
            onNavigateToChamados = {
                navController.navigate(MeuPontoDestinations.chamadosList(aguardandoValidacao = true)) {
                    popUpTo(MeuPontoDestinations.CHAMADOS_LIST_ROUTE) { inclusive = true }
                }
            },
            onNavigateToDetail = { chamadoId ->
                navController.navigate(MeuPontoDestinations.chamadoDetail(chamadoId)) {
                    popUpTo(MeuPontoDestinations.CHAMADO_CREATE) { inclusive = true }
                }
            }
        )
    }

    // ===== HISTÓRICO DE CICLOS =====
    composable(MeuPontoDestinations.HISTORICO_CICLOS) {
        HistoricoCiclosScreen(
            onNavigateBack = { navController.popBackStack() })
    }

    composable(
        route = MeuPontoDestinations.EDIT_PONTO,
        arguments = listOf(
            navArgument(MeuPontoDestinations.ARG_PONTO_ID) {
                type = NavType.LongType
                defaultValue = -1L
            }
        )
    ) {
        EditPontoScreen(
            onNavigateBack = { navController.popBackStack() })
    }

    // ===== AUSÊNCIAS =====

    composable(
        route = MeuPontoDestinations.NOVA_AUSENCIA,
        arguments = listOf(
            navArgument(MeuPontoDestinations.ARG_TIPO) {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            },
            navArgument(MeuPontoDestinations.ARG_DATA) {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) {
        AusenciaFormScreen(
            onVoltar = { navController.popBackStack() },
            onSalvo = { navController.popBackStack() })
    }

    composable(
        route = MeuPontoDestinations.EDITAR_AUSENCIA,
        arguments = listOf(
            navArgument(MeuPontoDestinations.ARG_AUSENCIA_ID) {
                type = NavType.LongType
            }
        )
    ) {
        AusenciaFormScreen(
            onVoltar = { navController.popBackStack() },
            onSalvo = { navController.popBackStack() })
    }


    // ===== ASSINATURA / PAYWALL =====

    composable(MeuPontoDestinations.ASSINATURA) {
        AssinaturaScreen(
            onNavigateBack = { navController.popBackStack() })
    }

    // ===== CONFIGURAÇÕES PRINCIPAIS =====


    // Gerenciador de comprovantes.
    //
    // Correção:
    // havia chamada para navegar até MeuPontoDestinations.COMPROVANTES_MANAGER,
    // mas a rota não estava registrada no grafo ativo, causando crash:
    // "Navigation destination that matches route comprovantes_manager cannot be found".
    composable(MeuPontoDestinations.COMPROVANTES_MANAGER) {
        ComprovantesScreen(
            onNavigateBack = {
                navController.popBackStack()
            }
        )
    }

    composable(MeuPontoDestinations.SETTINGS) {
        SettingsMainScreen(
            onNavigateBack = { navController.popBackStack() },
            onNavigateToEmpregoEdit = { empregoId ->
                navController.navigate(MeuPontoDestinations.editarEmprego(empregoId))
            },
            onNavigateToGerenciarEmpregos = {
                navController.navigate(MeuPontoDestinations.GERENCIAR_EMPREGOS)
            },
            onNavigateToEmpregoSettings = { empregoId ->
                navController.navigate(MeuPontoDestinations.empregoSettings(empregoId))
            },
            onNavigateToEmpregoSearchTarget = { empregoId, target ->
                navController.navigate(MeuPontoDestinations.empregoSettings(empregoId, target))
            },
            onNavigateToIniciosCiclo = { empregoId ->
                navController.navigate(MeuPontoDestinations.iniciosCiclo(empregoId))
            },
            onNavigateToCalendarioGeral = {
                navController.navigate(MeuPontoDestinations.CALENDARIO_BASE)
            },
            onNavigateToAparencia = {
                navController.navigate(MeuPontoDestinations.APARENCIA)
            },
            onNavigateToNotificacoes = {
                navController.navigate(MeuPontoDestinations.NOTIFICACOES)
            },
            onNavigateToPrivacidade = {
                navController.navigate(MeuPontoDestinations.PRIVACIDADE)
            },
            onNavigateToBackup = {
                navController.navigate(MeuPontoDestinations.BACKUP)
            },
            onNavigateToSobre = {
                navController.navigate(MeuPontoDestinations.SOBRE)
            },
            onNavigateToAtualizacaoSoftware = {
                navController.navigate(MeuPontoDestinations.ATUALIZACAO_SOFTWARE)
            },
            onNavigateToAjuda = {
                navController.navigate(MeuPontoDestinations.AJUDA)
            },
            onNavigateToHistoricoAlteracoes = {
                navController.navigate(MeuPontoDestinations.HISTORICO_ALTERACOES)
            },
            onNavigateToLixeira = {
                navController.navigate(MeuPontoDestinations.LIXEIRA)
            },
            onNavigateToAuditoria = {
                navController.navigate(MeuPontoDestinations.AUDITORIA)
            },
            onNavigateToPendencias = {
                navController.navigate(MeuPontoDestinations.PENDENCIAS)
            },
            onNavigateToRelatorios = {
                navController.navigate(MeuPontoDestinations.RELATORIOS)
            },
            onNavigateToGraficos = {
                navController.navigate(MeuPontoDestinations.GRAFICOS_BASE)
            },
            onNavigateToHorasExtras = {
                navController.navigate(MeuPontoDestinations.HORAS_EXTRAS)
            },
            onNavigateToExplicacaoSaldo = {
                navController.navigate(MeuPontoDestinations.EXPLICACAO_SALDO)
            },
            onNavigateToHistorico = {
                navController.navigate(MeuPontoDestinations.HISTORY_BASE)
            },
            onNavigateToCalculadoraSalario = {
                navController.navigate(MeuPontoDestinations.CALCULADORA_SALARIO)
            },
            onNavigateToComprovantes = {
                navController.navigate(MeuPontoDestinations.COMPROVANTES_MANAGER)
            },
            onNavigateToOpcoesRegistro = { empregoId ->
                navController.navigate(MeuPontoDestinations.opcoesRegistro(empregoId))
            },
            onNavigateToJornada = {
                navController.navigate(MeuPontoDestinations.CONFIGURACAO_JORNADA)
            },
            onNavigateToChamados = {
                navController.navigate(MeuPontoDestinations.CHAMADOS_LIST)
            },
            onNavigateToSettingsSearchTarget = { destination, target ->
                val route = when (destination) {
                    SettingsSearchDestination.APARENCIA -> MeuPontoDestinations.aparencia(target)
                    SettingsSearchDestination.NOTIFICACOES -> MeuPontoDestinations.notificacoes(
                        target
                    )

                    SettingsSearchDestination.PRIVACIDADE -> MeuPontoDestinations.privacidade(target)
                    SettingsSearchDestination.JORNADA -> MeuPontoDestinations.jornada(target)
                    SettingsSearchDestination.BACKUP -> MeuPontoDestinations.backup(target)
                }
                navController.navigate(route)
            },
            onNavigateToOpcoesRegistroSearchTarget = { empregoId, target ->
                navController.navigate(MeuPontoDestinations.opcoesRegistro(empregoId, target))
            },
        )
    }

    composable(
        route = MeuPontoDestinations.EMPREGO_SETTINGS,
        arguments = listOf(
            navArgument(MeuPontoDestinations.ARG_EMPREGO_ID) {
                type = NavType.LongType
            },
            navArgument(MeuPontoDestinations.ARG_SEARCH_TARGET) {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        EmpregoSettingsDetailScreen(
            initialSearchTarget = backStackEntry.arguments
                ?.getString(MeuPontoDestinations.ARG_SEARCH_TARGET),
            onNavigateBack = { navController.popBackStack() },
            onNavigateToVersoes = { id ->
                navController.navigate(MeuPontoDestinations.versoesJornada(id))
            },
            onNavigateToEditarEmprego = { id ->
                navController.navigate(MeuPontoDestinations.editarEmprego(id))
            },
            onNavigateToCargos = { id ->
                navController.navigate(MeuPontoDestinations.cargosEmprego(id))
            },
            onNavigateToAusencias = { id ->
                navController.navigate(MeuPontoDestinations.ausenciasEmprego(id))
            },
            onNavigateToAjustesSaldo = { id ->
                navController.navigate(MeuPontoDestinations.ajustesSaldo(id))
            },
            onNavigateToFerias = { id ->
                navController.navigate(MeuPontoDestinations.feriasEmprego(id))
            },
            onNavigateToOpcoesRegistro = { id ->
                navController.navigate(MeuPontoDestinations.opcoesRegistro(id))
            })
    }

    // ===== OPÇÕES DE REGISTRO =====

    composable(
        route = MeuPontoDestinations.OPCOES_REGISTRO_ROUTE,
        arguments = listOf(
            navArgument(MeuPontoDestinations.ARG_EMPREGO_ID) {
                type = NavType.LongType
            },
            navArgument(MeuPontoDestinations.ARG_SEARCH_TARGET) {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        OpcoesRegistroScreen(
            initialSearchTarget = backStackEntry.arguments
                ?.getString(MeuPontoDestinations.ARG_SEARCH_TARGET),
            onNavigateBack = { navController.popBackStack() },
            onNavigateToLocalizacao = { id ->
                navController.navigate(MeuPontoDestinations.localizacaoTrabalho(id))
            })
    }

    composable(
        route = MeuPontoDestinations.LOCALIZACAO_TRABALHO,
        arguments = listOf(
            navArgument(MeuPontoDestinations.ARG_EMPREGO_ID) {
                type = NavType.LongType
            }
        )
    ) {
        LocalizacaoTrabalhoScreen(
            onNavigateBack = { navController.popBackStack() },
            onConfirmSelection = { lat, lng, raio ->
                // Ao confirmar, voltamos para a tela anterior passando os dados (ou salvando direto)
                // Por simplicidade aqui, vamos salvar via ViewModel de OpcoesRegistro se possível
                // ou apenas voltar e deixar a tela anterior recarregar se o ViewModel salvou.
                navController.popBackStack()
            })
    }

    // ===== CARGOS E SALÁRIOS =====

    composable(
        route = MeuPontoDestinations.CARGOS_EMPREGO,
        arguments = listOf(
            navArgument(MeuPontoDestinations.ARG_EMPREGO_ID) {
                type = NavType.LongType
            }
        )
    ) {
        CargosScreen(
            onNavigateBack = { navController.popBackStack() },
            onNavigateToEditarCargo = { empId, cargoId ->
                navController.navigate(MeuPontoDestinations.editarCargoEmprego(empId, cargoId))
            },
            onNavigateToNovoCargo = { empId ->
                navController.navigate(MeuPontoDestinations.novoCargoEmprego(empId))
            })
    }

    composable(
        route = MeuPontoDestinations.NOVO_CARGO_EMPREGO,
        arguments = listOf(
            navArgument(MeuPontoDestinations.ARG_EMPREGO_ID) {
                type = NavType.LongType
            }
        )
    ) {
        EditarCargoScreen(
            onNavigateBack = { navController.popBackStack() })
    }

    composable(
        route = MeuPontoDestinations.EDITAR_CARGO_EMPREGO,
        arguments = listOf(
            navArgument(MeuPontoDestinations.ARG_EMPREGO_ID) {
                type = NavType.LongType
            },
            navArgument(MeuPontoDestinations.ARG_CARGO_ID) {
                type = NavType.LongType
                defaultValue = -1L
            }
        )
    ) {
        EditarCargoScreen(
            onNavigateBack = { navController.popBackStack() })
    }

    // ===== VERSÕES DE JORNADA =====

    // Lista de versões (por emprego)
    composable(
        route = MeuPontoDestinations.VERSOES_JORNADA_EMPREGO,
        arguments = listOf(
            navArgument(MeuPontoDestinations.ARG_EMPREGO_ID) {
                type = NavType.LongType
            }
        )
    ) {
        VersoesJornadaScreen(
            onNavigateBack = { navController.popBackStack() },
            onNavigateToEditar = { empId, versaoId ->
                navController.navigate(MeuPontoDestinations.editarVersaoEmprego(empId, versaoId))
            },
            onNavigateToComparar = { empId, v1, v2 ->
                navController.navigate(MeuPontoDestinations.compararVersoes(empId, v1, v2))
            })
    }

    // Editar versão (com emprego)
    composable(
        route = MeuPontoDestinations.EDITAR_VERSAO_EMPREGO,
        arguments = listOf(
            navArgument(MeuPontoDestinations.ARG_EMPREGO_ID) {
                type = NavType.LongType
            },
            navArgument(MeuPontoDestinations.ARG_VERSAO_ID) {
                type = NavType.LongType
                defaultValue = -1L
            }
        )
    ) { backStackEntry ->
        val empId = backStackEntry.arguments?.getLong(MeuPontoDestinations.ARG_EMPREGO_ID) ?: -1L
        EditarVersaoScreen(
            onNavigateBack = { navController.popBackStack() },
            onNavigateToHorarios = { versaoId ->
                navController.navigate(MeuPontoDestinations.horariosVersao(empId, versaoId))
            })
    }

    // Horários da versão
    composable(
        route = MeuPontoDestinations.HORARIOS_VERSAO,
        arguments = listOf(
            navArgument(MeuPontoDestinations.ARG_EMPREGO_ID) {
                type = NavType.LongType
            },
            navArgument(MeuPontoDestinations.ARG_VERSAO_ID) {
                type = NavType.LongType
            }
        )
    ) {
        HorariosScreen(
            onNavigateBack = { navController.popBackStack() })
    }

    // Comparar versões
    composable(
        route = MeuPontoDestinations.COMPARAR_VERSOES,
        arguments = listOf(
            navArgument(MeuPontoDestinations.ARG_EMPREGO_ID) {
                type = NavType.LongType
            },
            navArgument(MeuPontoDestinations.ARG_VERSAO_ID_1) {
                type = NavType.LongType
            },
            navArgument(MeuPontoDestinations.ARG_VERSAO_ID_2) {
                type = NavType.LongType
            }
        )
    ) {
        CompararVersoesScreen(
            onNavigateBack = { navController.popBackStack() })
    }

    // ===== CONFIGURAÇÕES GLOBAIS =====

    composable(MeuPontoDestinations.CONFIGURACOES_GLOBAIS) {
        GlobalSettingsScreen(
            onNavigateBack = { navController.popBackStack() })
    }

    // ===== APARÊNCIA, NOTIFICAÇÕES, PRIVACIDADE E BACKUP =====

    composable(
        route = MeuPontoDestinations.APARENCIA_ROUTE,
        arguments = listOf(navArgument(MeuPontoDestinations.ARG_SEARCH_TARGET) {
            type = NavType.StringType
            nullable = true
            defaultValue = null
        }),
    ) { backStackEntry ->
        br.com.tlmacedo.meuponto.presentation.screen.settings.design.AparenciaScreen(
            initialSearchTarget = backStackEntry.arguments?.getString(MeuPontoDestinations.ARG_SEARCH_TARGET),
            onNavigateBack = { navController.popBackStack() },
            onNavigateToAssinatura = { navController.navigate(MeuPontoDestinations.assinatura()) }
        )
    }

    composable(
        route = MeuPontoDestinations.NOTIFICACOES_ROUTE,
        arguments = listOf(navArgument(MeuPontoDestinations.ARG_SEARCH_TARGET) {
            type = NavType.StringType
            nullable = true
            defaultValue = null
        }),
    ) { backStackEntry ->
        br.com.tlmacedo.meuponto.presentation.screen.settings.design.NotificacoesScreen(
            initialSearchTarget = backStackEntry.arguments?.getString(MeuPontoDestinations.ARG_SEARCH_TARGET),
            onNavigateBack = { navController.popBackStack() },
            onNavigateToDia = { navController.navigate(MeuPontoDestinations.NOTIFICACOES_DIA) })
    }

    composable(MeuPontoDestinations.CONFIGURACAO_NOTIFICACOES) {
        br.com.tlmacedo.meuponto.presentation.screen.settings.design.NotificacoesScreen(
            onNavigateBack = { navController.popBackStack() })
    }

    composable(MeuPontoDestinations.NOTIFICACOES_DIA) {
        br.com.tlmacedo.meuponto.presentation.screen.notificacoes.NotificacoesDiaScreen(
            onNavigateBack = { navController.popBackStack() })
    }

    composable(
        route = MeuPontoDestinations.PRIVACIDADE_ROUTE,
        arguments = listOf(navArgument(MeuPontoDestinations.ARG_SEARCH_TARGET) {
            type = NavType.StringType
            nullable = true
            defaultValue = null
        }),
    ) { backStackEntry ->
        br.com.tlmacedo.meuponto.presentation.screen.settings.design.PrivacidadeScreen(
            initialSearchTarget = backStackEntry.arguments?.getString(MeuPontoDestinations.ARG_SEARCH_TARGET),
            onNavigateBack = { navController.popBackStack() },
            // Conta excluída = app zerado (banco, preferências e arquivos): volta ao primeiro uso.
            onContaExcluida = {
                navController.navigate(MeuPontoDestinations.ONBOARDING) {
                    popUpTo(0) { inclusive = true }
                }
            }
        )
    }

    composable(
        route = MeuPontoDestinations.BACKUP_ROUTE,
        arguments = listOf(navArgument(MeuPontoDestinations.ARG_SEARCH_TARGET) {
            type = NavType.StringType
            nullable = true
            defaultValue = null
        }),
    ) { backStackEntry ->
        br.com.tlmacedo.meuponto.presentation.screen.settings.backup.BackupScreen(
            initialSearchTarget = backStackEntry.arguments?.getString(MeuPontoDestinations.ARG_SEARCH_TARGET),
            onNavigateBack = { navController.popBackStack() },
            onNavigateToImportarPontoFacil = { navController.navigate(MeuPontoDestinations.IMPORTAR_PONTO_FACIL) },
        )
    }

    composable(MeuPontoDestinations.IMPORTAR_PONTO_FACIL) {
        br.com.tlmacedo.meuponto.presentation.screen.settings.backup.importacao.ImportarPontoFacilScreen(
            onNavigateBack = { navController.popBackStack() },
        )
    }

    // ===== EMPREGOS =====

    composable(MeuPontoDestinations.GERENCIAR_EMPREGOS) {
        GerenciarEmpregosScreen(
            onNavigateBack = { navController.popBackStack() },
            onNavigateToEmpregoSettings = { empregoId ->
                navController.navigate(MeuPontoDestinations.empregoSettings(empregoId))
            },
            onNavigateToNovoEmprego = {
                navController.navigate(MeuPontoDestinations.editarEmprego(-1L))
            })
    }

    composable(
        route = MeuPontoDestinations.EDITAR_EMPREGO,
        arguments = listOf(
            navArgument(MeuPontoDestinations.ARG_EMPREGO_ID) {
                type = NavType.LongType
                defaultValue = -1L
            }
        )
    ) { backStackEntry ->
        val empregoId =
            backStackEntry.arguments?.getLong(MeuPontoDestinations.ARG_EMPREGO_ID) ?: -1L

        EditarEmpregoScreen(
            onNavigateBack = { navController.popBackStack() },
            onNavigateToVersoes = {
                if (empregoId > 0) {
                    navController.navigate(MeuPontoDestinations.versoesJornada(empregoId))
                }
            },
            onNavigateToCargos = {
                if (empregoId > 0) {
                    navController.navigate(MeuPontoDestinations.cargosEmprego(empregoId))
                }
            })
    }

    // ===== AJUSTES DE SALDO =====

    composable(
        route = MeuPontoDestinations.AJUSTES_SALDO_EMPREGO,
        arguments = listOf(
            navArgument(MeuPontoDestinations.ARG_EMPREGO_ID) {
                type = NavType.LongType
            }
        )
    ) {
        AjusteSaldoEmpregoScreen(
            onNavigateBack = { navController.popBackStack() })
    }

    composable(MeuPontoDestinations.AJUSTES_BANCO_HORAS) {
        PlaceholderScreen(
            title = "Ajustes de Saldo",
            onNavigateBack = { navController.popBackStack() })
    }

    // ===== AUSÊNCIAS POR EMPREGO =====

    composable(
        route = MeuPontoDestinations.AUSENCIAS_EMPREGO,
        arguments = listOf(
            navArgument(MeuPontoDestinations.ARG_EMPREGO_ID) {
                type = NavType.LongType
            }
        )
    ) {
        AusenciasScreen(
            onVoltar = { navController.popBackStack() },
            onNovaAusencia = {
                navController.navigate(MeuPontoDestinations.NOVA_AUSENCIA_BASE)
            },
            onNovaAusenciaComData = { data ->
                navController.navigate(MeuPontoDestinations.novaAusencia(data = data))
            },
            onEditarAusencia = { ausenciaId ->
                navController.navigate(
                    MeuPontoDestinations.editarAusencia(ausenciaId)
                )
            },
            onNavigateToDia = { data ->
                navController.navigate(
                    MeuPontoDestinations.homeComData(data.toString())
                ) {
                    launchSingleTop = true
                }
            }
        )
    }

    // ===== FÉRIAS POR EMPREGO =====

    composable(
        route = MeuPontoDestinations.FERIAS_EMPREGO,
        arguments = listOf(
            navArgument(MeuPontoDestinations.ARG_EMPREGO_ID) {
                type = NavType.LongType
            }
        )
    ) {
        FeriasHubScreen(
            onNavigateBack = { navController.popBackStack() },
            onAbrirCiclo = { id, inicio ->
                navController.navigate(MeuPontoDestinations.cicloFerias(id, inicio))
            },
            onAbrirAjustes = { id ->
                navController.navigate(MeuPontoDestinations.ajustesFerias(id))
            },
            onAbrirAusencia = { ausenciaId ->
                navController.navigate(MeuPontoDestinations.editarAusencia(ausenciaId))
            },
            onEditarEmprego = { id ->
                navController.navigate(MeuPontoDestinations.editarEmprego(id))
            }
        )
    }

    composable(
        route = MeuPontoDestinations.CICLO_FERIAS,
        arguments = listOf(
            navArgument(MeuPontoDestinations.ARG_EMPREGO_ID) { type = NavType.LongType },
            navArgument(MeuPontoDestinations.ARG_CICLO_INICIO) { type = NavType.StringType }
        )
    ) {
        CicloFeriasScreen(
            onNavigateBack = { navController.popBackStack() },
            onAbrirAusencia = { id -> navController.navigate(MeuPontoDestinations.editarAusencia(id)) },
            onAbrirDia = { data ->
                navController.navigate(MeuPontoDestinations.homeComData(data.toString())) {
                    launchSingleTop = true
                }
            }
        )
    }

    composable(
        route = MeuPontoDestinations.AJUSTES_FERIAS,
        arguments = listOf(
            navArgument(MeuPontoDestinations.ARG_EMPREGO_ID) { type = NavType.LongType }
        )
    ) {
        AjustesFeriasScreen(onNavigateBack = { navController.popBackStack() })
    }

    // ===== INÍCIOS DE CICLO DO BANCO =====

    composable(
        route = MeuPontoDestinations.INICIOS_CICLO_EMPREGO,
        arguments = listOf(
            navArgument(MeuPontoDestinations.ARG_EMPREGO_ID) {
                type = NavType.LongType
            }
        )
    ) {
        IniciosCicloBancoScreen(
            onNavigateBack = { navController.popBackStack() },
            onAbrirDia = { data ->
                navController.navigate(MeuPontoDestinations.homeComData(data.toString())) {
                    launchSingleTop = true
                }
            }
        )
    }

    // ===== CALENDÁRIO (unificado: feriados + ausências + grade) =====

    composable(MeuPontoDestinations.CALENDARIO_BASE) {
        br.com.tlmacedo.meuponto.presentation.screen.calendario.CalendarioScreen(
            onNavigateBack = { navController.popBackStack() },
            onNavigateToDia = { data ->
                navController.navigate(MeuPontoDestinations.homeComData(data.toString()))
            },
            onNovoFeriado = { data ->
                navController.navigate(MeuPontoDestinations.novoFeriado(data = data.toString()))
            },
            onNovaAusencia = { data ->
                navController.navigate(MeuPontoDestinations.novaAusencia(data = data.toString()))
            },
            onEditarFeriado = { feriadoId ->
                navController.navigate(MeuPontoDestinations.editarFeriado(feriadoId))
            },
            onEditarAusencia = { ausenciaId ->
                navController.navigate(MeuPontoDestinations.editarAusencia(ausenciaId))
            }
        )
    }

    composable(
        route = MeuPontoDestinations.NOVO_FERIADO,
        arguments = listOf(
            navArgument(MeuPontoDestinations.ARG_DATA) {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) {
        EditarFeriadoScreen(
            feriadoId = null,
            onNavigateBack = { navController.popBackStack() },
            onSalvoComSucesso = { navController.popBackStack() })
    }

    composable(
        route = MeuPontoDestinations.EDITAR_FERIADO,
        arguments = listOf(
            navArgument(MeuPontoDestinations.ARG_FERIADO_ID) {
                type = NavType.LongType
            }
        )
    ) { backStackEntry ->
        val feriadoId = backStackEntry.arguments?.getLong(MeuPontoDestinations.ARG_FERIADO_ID)
        EditarFeriadoScreen(
            feriadoId = feriadoId,
            onNavigateBack = { navController.popBackStack() },
            onSalvoComSucesso = { navController.popBackStack() })
    }

    // ===== OUTRAS CONFIGURAÇÕES (Legacy/Placeholder) =====

    composable(
        route = MeuPontoDestinations.CONFIGURACAO_JORNADA_ROUTE,
        arguments = listOf(navArgument(MeuPontoDestinations.ARG_SEARCH_TARGET) {
            type = NavType.StringType
            nullable = true
            defaultValue = null
        }),
    ) { backStackEntry ->
        JornadaScreen(
            initialSearchTarget = backStackEntry.arguments?.getString(MeuPontoDestinations.ARG_SEARCH_TARGET),
            onNavigateBack = { navController.popBackStack() })
    }

    composable(MeuPontoDestinations.HORARIOS_TRABALHO) {
        PlaceholderScreen(
            title = "Horários por Dia",
            onNavigateBack = { navController.popBackStack() })
    }

    composable(MeuPontoDestinations.MARCADORES) {
        PlaceholderScreen(
            title = "Marcadores",
            onNavigateBack = { navController.popBackStack() })
    }

    composable(MeuPontoDestinations.ATUALIZACAO_SOFTWARE) {
        AtualizacaoSoftwareScreen(
            onNavigateBack = { navController.popBackStack() }
        )
    }

    composable(MeuPontoDestinations.SOBRE) {
        SobreScreen(
            onNavigateBack = { navController.popBackStack() },
            onNavigateToAssinatura = {
                navController.navigate(MeuPontoDestinations.assinatura())
            }
        )
    }

    composable(MeuPontoDestinations.AJUDA) {
        AjudaScreen(
            onNavigateBack = { navController.popBackStack() },
            onNavigateToGuiaRecursos = {
                navController.navigate(MeuPontoDestinations.guiaRecursos())
            }
        )
    }

    composable(MeuPontoDestinations.HISTORICO_ALTERACOES) {
        HistoricoAlteracoesScreen(
            onNavigateBack = { navController.popBackStack() },
            onNavigateToGuiaRecurso = { recursoId ->
                navController.navigate(MeuPontoDestinations.guiaRecursos(recursoId))
            }
        )
    }

    composable(
        route = MeuPontoDestinations.GUIA_RECURSOS,
        arguments = listOf(
            navArgument(MeuPontoDestinations.ARG_RECURSO_ID) {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        GuiaRecursosScreen(
            onNavigateBack = { navController.popBackStack() },
            recursoIdParaDestacar = backStackEntry.arguments?.getString(
                MeuPontoDestinations.ARG_RECURSO_ID
            )
        )
    }

    composable(MeuPontoDestinations.LIXEIRA) {
        LixeiraScreen(
            onNavigateBack = { navController.popBackStack() }
        )
    }

    composable(MeuPontoDestinations.PENDENCIAS) {
        PendenciasScreen(
            onNavigateBack = { navController.popBackStack() },
            onNavigateToDia = { data ->
                navController.navigate(MeuPontoDestinations.homeComData(data.toString()))
            }
        )
    }

    // ===== GRÁFICOS =====
    composable(
        route = MeuPontoDestinations.GRAFICOS,
        arguments = listOf(
            navArgument(MeuPontoDestinations.ARG_DATA) {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) {
        GraficosRoute(
            onNavigateBack = { navController.popBackStack() }
        )
    }

    // ===== AUDITORIA =====
    composable(MeuPontoDestinations.AUDITORIA) {
        AuditoriaScreen(
            onNavigateBack = { navController.popBackStack() },
            onNavigateToAssinatura = { navController.navigate(MeuPontoDestinations.assinatura()) }
        )
    }

    // ===== RELATÓRIOS =====
    composable(MeuPontoDestinations.RELATORIOS) {
        RelatoriosScreen(onNavigateBack = { navController.popBackStack() })
    }

    // ===== HORAS EXTRAS =====
    composable(MeuPontoDestinations.HORAS_EXTRAS) {
        HorasExtrasScreen(onNavigateBack = { navController.popBackStack() })
    }

    // ===== BANCO DE HORAS — EXPLICAÇÃO E CALCULADORA =====

    composable(MeuPontoDestinations.EXPLICACAO_SALDO) {
        ExplicacaoSaldoScreen(onNavigateBack = { navController.popBackStack() })
    }

    composable(MeuPontoDestinations.CALCULADORA_SALARIO) {
        CalculadoraSalarioScreen(onNavigateBack = { navController.popBackStack() })
    }
}
