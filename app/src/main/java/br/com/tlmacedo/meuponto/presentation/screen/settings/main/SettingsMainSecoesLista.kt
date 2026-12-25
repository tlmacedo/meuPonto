// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/main/SettingsMainSecoesLista.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.main

import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import android.content.res.Resources
import br.com.tlmacedo.meuponto.R

/**
 * As seis seções da tela principal de Configurações, com os itens na mesma ordem e com os mesmos
 * textos de antes da Proposta A. As chaves são as gravadas em `secoesExpandidas`: não mudar, senão
 * o estado salvo de seção aberta se perde. "Trocar Emprego Ativo" só aparece com mais de um emprego.
 */
@Suppress("LongParameterList")
internal fun configSecoes(
    res: Resources,
    possuiMaisDeUmEmprego: Boolean,
    onGerenciarEmpregos: () -> Unit,
    onTrocarEmprego: () -> Unit,
    onCalculadoraSalario: () -> Unit,
    onHistorico: () -> Unit,
    onEventosSaldo: () -> Unit,
    onRelatorios: () -> Unit,
    onGraficos: () -> Unit,
    onPendencias: () -> Unit,
    onHorasExtras: () -> Unit,
    onExplicacaoSaldo: () -> Unit,
    onConciliacao: () -> Unit,
    onAparencia: () -> Unit,
    onNotificacoes: () -> Unit,
    onPrivacidade: () -> Unit,
    onJornada: () -> Unit,
    onBackup: () -> Unit,
    onLixeira: () -> Unit,
    onAuditoria: () -> Unit,
    onComprovantes: () -> Unit,
    onChamados: () -> Unit,
    onAjuda: () -> Unit,
    onAtualizacaoSoftware: () -> Unit,
    onSobre: () -> Unit,
    onHistoricoAlteracoes: () -> Unit,
): List<ConfigSecao> = listOf(
    ConfigSecao(
        chave = "Empregos",
        titulo = res.getString(R.string.config_gestao_de_empregos),
        icone = IconesApp.Emprego,
        itens = listOfNotNull(
            ConfigItem(res.getString(R.string.config_meus_empregos), res.getString(R.string.config_cadastre_edite_e_organize_seus_empregos), IconesApp.Empresa, onGerenciarEmpregos),
            if (possuiMaisDeUmEmprego) {
                ConfigItem(res.getString(R.string.config_trocar_emprego_ativo), res.getString(R.string.config_selecione_qual_emprego_estara_ativo_agora), IconesApp.TrocarEmprego, onTrocarEmprego)
            } else null,
            ConfigItem(res.getString(R.string.config_calculadora_de_salario), res.getString(R.string.config_valor_da_hora_da_hora_extra), IconesApp.Calculadora, onCalculadoraSalario),
        ),
    ),
    ConfigSecao(
        chave = "Calendario",
        titulo = res.getString(R.string.config_calendario),
        icone = IconesApp.Calendario,
        itens = listOf(
            ConfigItem(res.getString(R.string.config_historico), res.getString(R.string.config_resumo_do_periodo_filtros_e_dias), IconesApp.Historico, onHistorico),
            ConfigItem(res.getString(R.string.config_eventos_de_saldo), res.getString(R.string.config_veja_saldos_iniciais_ajustes_e_reinicios), IconesApp.EventosSaldo, onEventosSaldo),
        ),
    ),
    ConfigSecao(
        chave = "Relatorios",
        titulo = res.getString(R.string.config_relatorios),
        icone = IconesApp.Relatorios,
        itens = listOf(
            ConfigItem(res.getString(R.string.config_espelho_de_ponto), res.getString(R.string.config_gerar_pdf_ou_csv_mensal), IconesApp.EspelhoPonto, onRelatorios),
            ConfigItem(res.getString(R.string.config_graficos_do_ponto), res.getString(R.string.config_visualizar_mes_rh_ciclo_do_banco), IconesApp.Graficos, onGraficos),
            ConfigItem(res.getString(R.string.config_painel_de_pendencias), res.getString(R.string.config_saude_e_inconsistencias_do_ponto), IconesApp.Pendencias, onPendencias),
            ConfigItem(res.getString(R.string.config_horas_extras), res.getString(R.string.config_dias_com_hora_extra_e_justificativas), IconesApp.HorasExtras, onHorasExtras),
            ConfigItem(res.getString(R.string.config_como_o_saldo_foi_calculado), res.getString(R.string.config_dia_a_dia_de_como_o), IconesApp.ExplicacaoSaldo, onExplicacaoSaldo),
            ConfigItem(res.getString(R.string.config_conciliacao), res.getString(R.string.config_compare_o_app_com_o_extrato), IconesApp.Conciliacao, onConciliacao),
        ),
    ),
    ConfigSecao(
        chave = "ConfiguracoesGerais",
        titulo = res.getString(R.string.config_configuracoes_gerais),
        icone = IconesApp.Ajustes,
        itens = listOf(
            ConfigItem(res.getString(R.string.config_aparencia), res.getString(R.string.config_tema_cores_e_densidade_visual), IconesApp.Aparencia, onAparencia),
            ConfigItem(res.getString(R.string.config_notificacoes), res.getString(R.string.config_lembretes_e_alertas_de_ponto), IconesApp.Notificacoes, onNotificacoes),
            ConfigItem(res.getString(R.string.config_privacidade), res.getString(R.string.config_protecao_do_app_e_biometria), IconesApp.Privacidade, onPrivacidade),
            ConfigItem(res.getString(R.string.config_configuracao_de_jornada), res.getString(R.string.config_padroes_de_carga_horaria_e_tolerancias), IconesApp.Jornada, onJornada),
        ),
    ),
    ConfigSecao(
        chave = "Dados",
        titulo = res.getString(R.string.config_backups_e_dados),
        icone = IconesApp.BackupNuvem,
        itens = listOf(
            ConfigItem(res.getString(R.string.config_gerenciar_dados), res.getString(R.string.config_exporte_importe_e_organize_seus_dados), IconesApp.Dados, onBackup),
            ConfigItem(res.getString(R.string.config_lixeira), res.getString(R.string.config_itens_excluidos_recentemente), IconesApp.Lixeira, onLixeira),
            ConfigItem(res.getString(R.string.config_auditoria), res.getString(R.string.config_historico_de_alteracoes_no_sistema), IconesApp.Auditoria, onAuditoria),
            ConfigItem(res.getString(R.string.config_gerenciador_de_comprovantes), res.getString(R.string.config_galeria_de_fotos_e_recibos), IconesApp.Comprovante, onComprovantes),
        ),
    ),
    ConfigSecao(
        chave = "Sobre",
        titulo = res.getString(R.string.config_sobre),
        icone = IconesApp.Informacao,
        itens = listOf(
            ConfigItem(res.getString(R.string.config_suporte_e_chamados), res.getString(R.string.config_envie_duvidas_sugestoes_ou_problemas), IconesApp.Chamados, onChamados),
            ConfigItem(res.getString(R.string.config_ajuda), res.getString(R.string.config_perguntas_frequentes_guia_de_recursos_e), IconesApp.Ajuda, onAjuda),
            ConfigItem(res.getString(R.string.config_atualizacao_de_software_2), res.getString(R.string.config_confira_se_ha_nova_versao_disponivel), IconesApp.Atualizacao, onAtualizacaoSoftware),
            ConfigItem(res.getString(R.string.config_informacoes_do_app), res.getString(R.string.config_versao_desenvolvedor_e_contato), IconesApp.App, onSobre),
            ConfigItem(res.getString(R.string.config_historico_de_alteracoes), res.getString(R.string.config_novidades_e_correcoes_por_versao), IconesApp.Novidades, onHistoricoAlteracoes),
        ),
    ),
)
