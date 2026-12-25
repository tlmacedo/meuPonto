// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/main/SettingsSearchIndex.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.main

import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.SettingsSearchDestination
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.SettingsSearchTargets
import android.content.res.Resources
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.util.lista

/**
 * Índice local da busca da tela Configurações.
 *
 * Mantém a feature sem alterar rotas, ViewModel ou componentes globais nesta fase.
 * Cada resultado navega diretamente para a configuração correspondente.
 */
internal fun buildSettingsSearchResults(
    res: Resources,
    empregoAtualId: Long?,
    possuiMaisDeUmEmprego: Boolean,
    onNavigateToGerenciarEmpregos: () -> Unit,
    onNavigateToTrocarEmprego: () -> Unit,
    onNavigateToEmpregoSettings: () -> Unit,
    onNavigateToEmpregoSearchTarget: (String) -> Unit,
    onNavigateToOpcoesRegistro: (Long) -> Unit,
    onNavigateToOpcoesRegistroSearchTarget: (String) -> Unit,
    onNavigateToIniciosCiclo: (Long) -> Unit,
    onNavigateToRelatorios: () -> Unit,
    onNavigateToGraficos: () -> Unit,
    onNavigateToPendencias: () -> Unit,
    onNavigateToHorasExtras: () -> Unit,
    onNavigateToExplicacaoSaldo: () -> Unit,
    onNavigateToConciliacao: () -> Unit,
    onNavigateToHistorico: () -> Unit,
    onNavigateToCalculadoraSalario: () -> Unit,
    onNavigateToAparencia: () -> Unit,
    onNavigateToNotificacoes: () -> Unit,
    onNavigateToPrivacidade: () -> Unit,
    onNavigateToJornada: () -> Unit,
    onNavigateToBackup: () -> Unit,
    onNavigateToLixeira: () -> Unit,
    onNavigateToComprovantes: () -> Unit,
    onNavigateToAuditoria: () -> Unit,
    onNavigateToChamados: () -> Unit,
    onNavigateToAtualizacaoSoftware: () -> Unit,
    onNavigateToAjuda: () -> Unit,
    onNavigateToSobre: () -> Unit,
    onNavigateToHistoricoAlteracoes: () -> Unit,
    onNavigateToSearchTarget: (SettingsSearchDestination, String) -> Unit,
): List<SettingsSearchResult> = buildList {
    // A ordem das chamadas define a ordem do índice: não reorganizar por grupo.
    empregoAtualId?.let { id ->
        adicionarEmpregoAtual(
            res = res,
            id = id,
            onNavigateToEmpregoSettings = onNavigateToEmpregoSettings,
            onNavigateToEmpregoSearchTarget = onNavigateToEmpregoSearchTarget,
            onNavigateToOpcoesRegistro = onNavigateToOpcoesRegistro,
            onNavigateToOpcoesRegistroSearchTarget = onNavigateToOpcoesRegistroSearchTarget,
            onNavigateToIniciosCiclo = onNavigateToIniciosCiclo,
        )
    }

    adicionarAtalhosGerais(
        res = res,
        possuiMaisDeUmEmprego = possuiMaisDeUmEmprego,
        onNavigateToGerenciarEmpregos = onNavigateToGerenciarEmpregos,
        onNavigateToTrocarEmprego = onNavigateToTrocarEmprego,
        onNavigateToRelatorios = onNavigateToRelatorios,
        onNavigateToGraficos = onNavigateToGraficos,
        onNavigateToPendencias = onNavigateToPendencias,
        onNavigateToHorasExtras = onNavigateToHorasExtras,
        onNavigateToExplicacaoSaldo = onNavigateToExplicacaoSaldo,
        onNavigateToConciliacao = onNavigateToConciliacao,
        onNavigateToHistorico = onNavigateToHistorico,
        onNavigateToCalculadoraSalario = onNavigateToCalculadoraSalario,
    )
    adicionarConfiguracoesGerais(
        res = res,
        onNavigateToAparencia = onNavigateToAparencia,
        onNavigateToNotificacoes = onNavigateToNotificacoes,
        onNavigateToPrivacidade = onNavigateToPrivacidade,
        onNavigateToJornada = onNavigateToJornada,
        onNavigateToSearchTarget = onNavigateToSearchTarget,
    )
    adicionarBackupsEDados(
        res = res,
        onNavigateToBackup = onNavigateToBackup,
        onNavigateToLixeira = onNavigateToLixeira,
        onNavigateToComprovantes = onNavigateToComprovantes,
        onNavigateToAuditoria = onNavigateToAuditoria,
        onNavigateToSearchTarget = onNavigateToSearchTarget,
    )
    adicionarSobre(
        res = res,
        onNavigateToChamados = onNavigateToChamados,
        onNavigateToAtualizacaoSoftware = onNavigateToAtualizacaoSoftware,
        onNavigateToAjuda = onNavigateToAjuda,
        onNavigateToSobre = onNavigateToSobre,
        onNavigateToHistoricoAlteracoes = onNavigateToHistoricoAlteracoes,
    )
}

private fun MutableList<SettingsSearchResult>.adicionarEmpregoAtual(
    res: Resources,
    id: Long,
    onNavigateToEmpregoSettings: () -> Unit,
    onNavigateToEmpregoSearchTarget: (String) -> Unit,
    onNavigateToOpcoesRegistro: (Long) -> Unit,
    onNavigateToOpcoesRegistroSearchTarget: (String) -> Unit,
    onNavigateToIniciosCiclo: (Long) -> Unit,
) {
    add(
        SettingsSearchResult(
            title = res.getString(R.string.config_emprego_ativo),
            subtitle = res.getString(R.string.config_editar_dados_versao_jornada_e_opcoes),
            group = res.getString(R.string.config_gestao_de_empregos),
            icon = IconesApp.Emprego,
            keywords = res.lista(R.array.config_busca_editar_dados_versao_jornada_e),
            onClick = onNavigateToEmpregoSettings
        )
    )
    listOf(
        SettingsSearchResult(
            id = SettingsSearchTargets.EMPREGO_EMPRESA,
            title = res.getString(R.string.config_empresa_e_cargos),
            subtitle = res.getString(R.string.config_dados_da_empresa_cargos_salarios_e),
            group = res.getString(R.string.config_gestao_de_empregos),
            screen = res.getString(R.string.config_emprego_ativo),
            section = res.getString(R.string.config_empresa_e_cargos),
            icon = IconesApp.Empresa,
            keywords = res.lista(R.array.config_busca_dados_da_empresa_cargos_salarios),
            onClick = {
                onNavigateToEmpregoSearchTarget(SettingsSearchTargets.EMPREGO_EMPRESA)
            },
        ),
        SettingsSearchResult(
            id = SettingsSearchTargets.EMPREGO_GERAL,
            title = res.getString(R.string.config_configuracao_geral),
            subtitle = res.getString(R.string.config_opcoes_de_registro_nsr_localizacao_e),
            group = res.getString(R.string.config_gestao_de_empregos),
            screen = res.getString(R.string.config_emprego_ativo),
            section = res.getString(R.string.config_configuracao_geral),
            icon = IconesApp.Ponto,
            keywords = res.lista(R.array.config_busca_opcoes_de_registro_nsr_localizacao),
            onClick = {
                onNavigateToEmpregoSearchTarget(SettingsSearchTargets.EMPREGO_GERAL)
            },
        ),
        SettingsSearchResult(
            id = SettingsSearchTargets.EMPREGO_JORNADAS,
            title = res.getString(R.string.config_jornadas_e_registros),
            subtitle = res.getString(R.string.config_versoes_de_jornada_ausencias_e_ajustes),
            group = res.getString(R.string.config_gestao_de_empregos),
            screen = res.getString(R.string.config_emprego_ativo),
            section = res.getString(R.string.config_jornadas_e_registros),
            icon = IconesApp.Historico,
            keywords = res.lista(R.array.config_busca_versoes_de_jornada_ausencias_e),
            onClick = {
                onNavigateToEmpregoSearchTarget(SettingsSearchTargets.EMPREGO_JORNADAS)
            },
        ),
    ).forEach(::add)
    add(
        SettingsSearchResult(
            title = res.getString(R.string.config_opcoes_de_registro),
            subtitle = res.getString(R.string.config_ajustar_regras_e_opcoes_usadas_no),
            group = res.getString(R.string.config_gestao_de_empregos),
            icon = IconesApp.Ponto,
            keywords = res.lista(R.array.config_busca_ajustar_regras_e_opcoes_usadas),
            onClick = { onNavigateToOpcoesRegistro(id) }
        )
    )
    listOf(
        SettingsSearchResult(
            id = SettingsSearchTargets.OPCOES_REGISTRO_NSR,
            title = res.getString(R.string.config_numero_sequencial_de_registro_nsr),
            subtitle = res.getString(R.string.config_exigir_e_configurar_o_nsr_do),
            group = res.getString(R.string.config_gestao_de_empregos),
            screen = res.getString(R.string.config_opcoes_de_registro),
            section = res.getString(R.string.config_numero_sequencial_de_registro_nsr),
            icon = IconesApp.Ponto,
            keywords = res.lista(R.array.config_busca_exigir_e_configurar_o_nsr),
            onClick = { onNavigateToOpcoesRegistroSearchTarget(SettingsSearchTargets.OPCOES_REGISTRO_NSR) }
        ),
        SettingsSearchResult(
            id = SettingsSearchTargets.OPCOES_REGISTRO_LOCALIZACAO,
            title = res.getString(R.string.config_localizacao_no_registro),
            subtitle = res.getString(R.string.config_vincular_e_exigir_coordenadas_geograficas_ao),
            group = res.getString(R.string.config_gestao_de_empregos),
            screen = res.getString(R.string.config_opcoes_de_registro),
            section = res.getString(R.string.config_localizacao),
            icon = IconesApp.Ponto,
            keywords = res.lista(R.array.config_busca_vincular_e_exigir_coordenadas_geograficas),
            onClick = { onNavigateToOpcoesRegistroSearchTarget(SettingsSearchTargets.OPCOES_REGISTRO_LOCALIZACAO) }
        ),
        SettingsSearchResult(
            id = SettingsSearchTargets.OPCOES_REGISTRO_FOTO,
            title = res.getString(R.string.config_foto_e_comprovante),
            subtitle = res.getString(R.string.config_exigir_foto_e_validar_comprovante_no),
            group = res.getString(R.string.config_gestao_de_empregos),
            screen = res.getString(R.string.config_opcoes_de_registro),
            section = res.getString(R.string.config_foto_e_comprovante),
            icon = IconesApp.Ponto,
            keywords = res.lista(R.array.config_busca_exigir_foto_e_validar_comprovante),
            onClick = { onNavigateToOpcoesRegistroSearchTarget(SettingsSearchTargets.OPCOES_REGISTRO_FOTO) }
        ),
        SettingsSearchResult(
            id = SettingsSearchTargets.OPCOES_REGISTRO_COMENTARIOS,
            title = res.getString(R.string.config_comentario_em_hora_extra),
            subtitle = res.getString(R.string.config_exigir_justificativa_em_hora_extra_e),
            group = res.getString(R.string.config_gestao_de_empregos),
            screen = res.getString(R.string.config_opcoes_de_registro),
            section = res.getString(R.string.config_comentarios),
            icon = IconesApp.Ponto,
            keywords = res.lista(R.array.config_busca_exigir_justificativa_em_hora_extra),
            onClick = { onNavigateToOpcoesRegistroSearchTarget(SettingsSearchTargets.OPCOES_REGISTRO_COMENTARIOS) }
        ),
        SettingsSearchResult(
            id = SettingsSearchTargets.OPCOES_REGISTRO_EXIBICAO,
            title = res.getString(R.string.config_opcoes_de_exibicao_do_registro),
            subtitle = res.getString(R.string.config_exibir_duracao_do_turno_e_do),
            group = res.getString(R.string.config_gestao_de_empregos),
            screen = res.getString(R.string.config_opcoes_de_registro),
            section = res.getString(R.string.config_opcoes_de_exibicao),
            icon = IconesApp.Ponto,
            keywords = res.lista(R.array.config_busca_exibir_duracao_do_turno_e),
            onClick = { onNavigateToOpcoesRegistroSearchTarget(SettingsSearchTargets.OPCOES_REGISTRO_EXIBICAO) }
        ),
    ).forEach(::add)
    add(
        SettingsSearchResult(
            title = res.getString(R.string.config_eventos_de_saldo),
            subtitle = res.getString(R.string.config_veja_saldos_iniciais_ajustes_e_reinicios),
            group = res.getString(R.string.config_calendario),
            icon = IconesApp.EventosSaldo,
            keywords = res.lista(R.array.config_busca_veja_saldos_iniciais_ajustes_e),
            onClick = { onNavigateToIniciosCiclo(id) }
        )
    )
}

private fun MutableList<SettingsSearchResult>.adicionarAtalhosGerais(
    res: Resources,
    possuiMaisDeUmEmprego: Boolean,
    onNavigateToGerenciarEmpregos: () -> Unit,
    onNavigateToTrocarEmprego: () -> Unit,
    onNavigateToRelatorios: () -> Unit,
    onNavigateToGraficos: () -> Unit,
    onNavigateToPendencias: () -> Unit,
    onNavigateToHorasExtras: () -> Unit,
    onNavigateToExplicacaoSaldo: () -> Unit,
    onNavigateToConciliacao: () -> Unit,
    onNavigateToHistorico: () -> Unit,
    onNavigateToCalculadoraSalario: () -> Unit,
) {
    add(
        SettingsSearchResult(
            title = res.getString(R.string.config_meus_empregos),
            subtitle = res.getString(R.string.config_cadastre_edite_e_organize_seus_empregos),
            group = res.getString(R.string.config_gestao_de_empregos),
            icon = IconesApp.Empresa,
            keywords = res.lista(R.array.config_busca_cadastre_edite_e_organize_seus),
            onClick = onNavigateToGerenciarEmpregos
        )
    )

    if (possuiMaisDeUmEmprego) {
        add(
            SettingsSearchResult(
                title = res.getString(R.string.config_trocar_emprego_ativo),
                subtitle = res.getString(R.string.config_selecione_qual_emprego_estara_ativo_agora),
                group = res.getString(R.string.config_gestao_de_empregos),
                icon = IconesApp.TrocarEmprego,
                keywords = res.lista(R.array.config_busca_selecione_qual_emprego_estara_ativo),
                onClick = onNavigateToTrocarEmprego
            )
        )
    }

    add(
        SettingsSearchResult(
            title = res.getString(R.string.config_espelho_de_ponto),
            subtitle = res.getString(R.string.config_gerar_pdf_ou_csv_mensal),
            group = res.getString(R.string.config_relatorios),
            icon = IconesApp.EspelhoPonto,
            keywords = res.lista(R.array.config_busca_gerar_pdf_ou_csv_mensal),
            onClick = onNavigateToRelatorios
        )
    )
    add(
        SettingsSearchResult(
            title = res.getString(R.string.config_graficos_do_ponto),
            subtitle = res.getString(R.string.config_visualizar_mes_rh_ciclo_do_banco),
            group = res.getString(R.string.config_relatorios),
            icon = IconesApp.Graficos,
            keywords = res.lista(R.array.config_busca_visualizar_mes_rh_ciclo_do),
            onClick = onNavigateToGraficos
        )
    )
    add(
        SettingsSearchResult(
            title = res.getString(R.string.config_painel_de_pendencias),
            subtitle = res.getString(R.string.config_saude_e_inconsistencias_do_ponto),
            group = res.getString(R.string.config_relatorios),
            icon = IconesApp.Pendencias,
            keywords = res.lista(R.array.config_busca_saude_e_inconsistencias_do_ponto),
            onClick = onNavigateToPendencias
        )
    )
    add(
        SettingsSearchResult(
            title = res.getString(R.string.config_horas_extras),
            subtitle = res.getString(R.string.config_dias_com_hora_extra_e_justificativas),
            group = res.getString(R.string.config_relatorios),
            icon = IconesApp.HorasExtras,
            keywords = res.lista(R.array.config_busca_dias_com_hora_extra_e),
            onClick = onNavigateToHorasExtras
        )
    )
    add(
        SettingsSearchResult(
            title = res.getString(R.string.config_historico),
            subtitle = res.getString(R.string.config_resumo_do_periodo_filtros_e_dias),
            group = res.getString(R.string.config_calendario),
            icon = IconesApp.Historico,
            keywords = res.lista(R.array.config_busca_resumo_do_periodo_filtros_e),
            onClick = onNavigateToHistorico
        )
    )
    add(
        SettingsSearchResult(
            title = res.getString(R.string.config_como_o_saldo_foi_calculado),
            subtitle = res.getString(R.string.config_dia_a_dia_de_como_o),
            group = res.getString(R.string.config_relatorios),
            icon = IconesApp.ExplicacaoSaldo,
            keywords = res.lista(R.array.config_busca_dia_a_dia_de_como),
            onClick = onNavigateToExplicacaoSaldo
        )
    )
    add(
        SettingsSearchResult(
            title = res.getString(R.string.config_conciliacao),
            subtitle = res.getString(R.string.config_compare_o_app_com_o_extrato),
            group = res.getString(R.string.config_relatorios),
            icon = IconesApp.Conciliacao,
            keywords = res.lista(R.array.config_busca_compare_o_app_com_o),
            onClick = onNavigateToConciliacao
        )
    )
    add(
        SettingsSearchResult(
            title = res.getString(R.string.config_calculadora_de_salario),
            subtitle = res.getString(R.string.config_valor_da_hora_da_hora_extra),
            group = res.getString(R.string.config_gestao_de_empregos),
            icon = IconesApp.Calculadora,
            keywords = res.lista(R.array.config_busca_valor_da_hora_da_hora),
            onClick = onNavigateToCalculadoraSalario
        )
    )
}
