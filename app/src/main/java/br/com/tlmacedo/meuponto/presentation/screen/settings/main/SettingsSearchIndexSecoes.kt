// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/main/SettingsSearchIndexSecoes.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.main

import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.SettingsSearchDestination
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.SettingsSearchTargets
import android.content.res.Resources
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.util.lista

internal fun MutableList<SettingsSearchResult>.adicionarConfiguracoesGerais(
    res: Resources,
    onNavigateToAparencia: () -> Unit,
    onNavigateToNotificacoes: () -> Unit,
    onNavigateToPrivacidade: () -> Unit,
    onNavigateToJornada: () -> Unit,
    onNavigateToSearchTarget: (SettingsSearchDestination, String) -> Unit,
) {
    add(
        SettingsSearchResult(
            title = res.getString(R.string.config_aparencia),
            subtitle = res.getString(R.string.config_tema_cores_e_densidade_visual),
            group = res.getString(R.string.config_configuracoes_gerais),
            icon = IconesApp.Aparencia,
            keywords = res.lista(R.array.config_busca_tema_cores_e_densidade_visual),
            onClick = onNavigateToAparencia
        )
    )
    listOf(
        Triple(
            SettingsSearchTargets.APARENCIA_PERSONALIZACAO,
            res.getString(R.string.config_personalizacao),
            res.lista(R.array.config_busca_personalizacao)
        ),
        Triple(
            SettingsSearchTargets.APARENCIA_SPLASH,
            res.getString(R.string.config_telas_splash),
            res.lista(R.array.config_busca_telas_splash)
        ),
        Triple(
            SettingsSearchTargets.APARENCIA_TEMA,
            res.getString(R.string.config_tema_do_aplicativo),
            res.lista(R.array.config_busca_tema_do_aplicativo)
        ),
        Triple(
            SettingsSearchTargets.APARENCIA_VISUALIZACAO_TURNO,
            res.getString(R.string.config_visualizacao_de_turnos),
            res.lista(R.array.config_busca_visualizacao_de_turnos)
        ),
        Triple(
            SettingsSearchTargets.APARENCIA_MATERIAL_YOU,
            res.getString(R.string.config_material_you),
            res.lista(R.array.config_busca_material_you)
        ),
        Triple(
            SettingsSearchTargets.APARENCIA_ACESSIBILIDADE,
            res.getString(R.string.config_acessibilidade),
            res.lista(R.array.config_busca_acessibilidade)
        ),
    ).forEach { (target, title, keywords) ->
        add(
            SettingsSearchResult(
                id = target,
                title = title,
                subtitle = res.getString(R.string.config_abrir_diretamente_esta_secao_de_aparencia),
                group = res.getString(R.string.config_configuracoes_gerais),
                screen = res.getString(R.string.config_aparencia),
                section = title,
                icon = IconesApp.Aparencia,
                keywords = keywords,
                onClick = { onNavigateToSearchTarget(SettingsSearchDestination.APARENCIA, target) },
            )
        )
    }
    add(
        SettingsSearchResult(
            title = res.getString(R.string.config_notificacoes),
            subtitle = res.getString(R.string.config_lembretes_e_alertas_de_ponto),
            group = res.getString(R.string.config_configuracoes_gerais),
            icon = IconesApp.Notificacoes,
            keywords = res.lista(R.array.config_busca_lembretes_e_alertas_de_ponto),
            onClick = onNavigateToNotificacoes
        )
    )
    listOf(
        Triple(
            SettingsSearchTargets.NOTIFICACOES_GERAL,
            res.getString(R.string.config_ativacao_geral),
            res.lista(R.array.config_busca_ativacao_geral)
        ),
        Triple(
            SettingsSearchTargets.NOTIFICACOES_PERMISSOES,
            res.getString(R.string.config_permissoes_e_comportamento),
            res.lista(R.array.config_busca_permissoes_e_comportamento)
        ),
        Triple(
            SettingsSearchTargets.NOTIFICACOES_PONTO,
            res.getString(R.string.config_lembretes_de_ponto),
            res.lista(R.array.config_busca_lembretes_de_ponto)
        ),
        Triple(
            SettingsSearchTargets.NOTIFICACOES_BANCO,
            res.getString(R.string.config_alertas_de_jornada_e_banco),
            res.lista(R.array.config_busca_alertas_de_jornada_e_banco)
        ),
        Triple(
            SettingsSearchTargets.NOTIFICACOES_MENSAGENS,
            res.getString(R.string.config_estilo_das_mensagens),
            res.lista(R.array.config_busca_estilo_das_mensagens)
        ),
    ).forEach { (target, title, keywords) ->
        add(
            SettingsSearchResult(
                id = target,
                title = title,
                subtitle = res.getString(R.string.config_abrir_diretamente_esta_secao_de_notificacoes),
                group = res.getString(R.string.config_configuracoes_gerais),
                screen = res.getString(R.string.config_notificacoes),
                section = title,
                icon = IconesApp.Notificacoes,
                keywords = keywords,
                onClick = {
                    onNavigateToSearchTarget(
                        SettingsSearchDestination.NOTIFICACOES,
                        target
                    )
                },
            )
        )
    }
    add(
        SettingsSearchResult(
            title = res.getString(R.string.config_privacidade),
            subtitle = res.getString(R.string.config_protecao_do_app_e_biometria),
            group = res.getString(R.string.config_configuracoes_gerais),
            icon = IconesApp.Privacidade,
            keywords = res.lista(R.array.config_busca_protecao_do_app_e_biometria),
            onClick = onNavigateToPrivacidade
        )
    )
    listOf(
        Triple(
            SettingsSearchTargets.PRIVACIDADE_PROTECAO,
            res.getString(R.string.config_protecao_do_aplicativo),
            res.lista(R.array.config_busca_protecao_do_aplicativo)
        ),
        Triple(
            SettingsSearchTargets.PRIVACIDADE_CONTEUDO,
            res.getString(R.string.config_conteudo_sensivel),
            res.lista(R.array.config_busca_conteudo_sensivel)
        ),
        Triple(
            SettingsSearchTargets.PRIVACIDADE_DADOS,
            res.getString(R.string.config_meus_dados),
            res.lista(R.array.config_busca_meus_dados)
        ),
    ).forEach { (target, title, keywords) ->
        add(
            SettingsSearchResult(
                id = target,
                title = title,
                subtitle = res.getString(R.string.config_abrir_diretamente_esta_secao_de_privacidade),
                group = res.getString(R.string.config_configuracoes_gerais),
                screen = res.getString(R.string.config_privacidade),
                section = title,
                icon = IconesApp.Privacidade,
                keywords = keywords,
                onClick = {
                    onNavigateToSearchTarget(
                        SettingsSearchDestination.PRIVACIDADE,
                        target
                    )
                },
            )
        )
    }
    // Leva à seção "Proteção do App", onde a linha fica; o id próprio não repete o da seção.
    add(
        SettingsSearchResult(
            id = "privacidade_bloquear_depois",
            title = res.getString(R.string.privacidade_bloquear_depois_de),
            subtitle = res.getString(R.string.privacidade_bloquear_depois_descricao),
            group = res.getString(R.string.config_configuracoes_gerais),
            screen = res.getString(R.string.config_privacidade),
            section = res.getString(R.string.config_protecao_do_aplicativo),
            icon = IconesApp.Temporizador,
            keywords = res.lista(R.array.privacidade_busca_bloquear_depois),
            onClick = {
                onNavigateToSearchTarget(
                    SettingsSearchDestination.PRIVACIDADE,
                    SettingsSearchTargets.PRIVACIDADE_PROTECAO
                )
            },
        )
    )
    add(
        SettingsSearchResult(
            title = res.getString(R.string.config_configuracao_de_jornada),
            subtitle = res.getString(R.string.config_padroes_de_carga_horaria_e_tolerancias),
            group = res.getString(R.string.config_configuracoes_gerais),
            icon = IconesApp.Jornada,
            keywords = res.lista(R.array.config_busca_padroes_de_carga_horaria_e),
            onClick = onNavigateToJornada
        )
    )
    listOf(
        Triple(
            SettingsSearchTargets.JORNADA_CARGA,
            res.getString(R.string.config_carga_horaria_diaria),
            res.lista(R.array.config_busca_carga_horaria_diaria)
        ),
        Triple(
            SettingsSearchTargets.JORNADA_INTERVALO,
            res.getString(R.string.config_intervalo_minimo),
            res.lista(R.array.config_busca_intervalo_minimo)
        ),
        Triple(
            SettingsSearchTargets.JORNADA_TOLERANCIA,
            res.getString(R.string.config_tolerancia_geral),
            res.lista(R.array.config_busca_tolerancia_geral)
        ),
    ).forEach { (target, title, keywords) ->
        add(
            SettingsSearchResult(
                id = target,
                title = title,
                subtitle = res.getString(R.string.config_abrir_diretamente_este_ajuste_de_jornada),
                group = res.getString(R.string.config_configuracoes_gerais),
                screen = res.getString(R.string.config_configuracao_de_jornada),
                section = title,
                icon = IconesApp.Jornada,
                keywords = keywords,
                onClick = { onNavigateToSearchTarget(SettingsSearchDestination.JORNADA, target) },
            )
        )
    }
}

internal fun MutableList<SettingsSearchResult>.adicionarBackupsEDados(
    res: Resources,
    onNavigateToBackup: () -> Unit,
    onNavigateToLixeira: () -> Unit,
    onNavigateToComprovantes: () -> Unit,
    onNavigateToAuditoria: () -> Unit,
    onNavigateToSearchTarget: (SettingsSearchDestination, String) -> Unit,
) {
    add(
        SettingsSearchResult(
            title = res.getString(R.string.config_gerenciar_dados),
            subtitle = res.getString(R.string.config_exporte_importe_e_organize_seus_dados),
            group = res.getString(R.string.config_backups_e_dados),
            icon = IconesApp.Dados,
            keywords = res.lista(R.array.config_busca_exporte_importe_e_organize_seus),
            onClick = onNavigateToBackup
        )
    )
    listOf(
        Triple(
            SettingsSearchTargets.BACKUP_NUVEM,
            res.getString(R.string.config_nuvem),
            res.lista(R.array.config_busca_nuvem)
        ),
        Triple(
            SettingsSearchTargets.BACKUP_AGENDAMENTO,
            res.getString(R.string.config_agendamento_do_backup_automatico),
            res.lista(R.array.config_busca_agendamento_do_backup_automatico)
        ),
        Triple(
            SettingsSearchTargets.BACKUP_LOCAL,
            res.getString(R.string.config_neste_aparelho),
            res.lista(R.array.config_busca_neste_aparelho)
        ),
        Triple(
            SettingsSearchTargets.BACKUP_EXPORTAR,
            res.getString(R.string.config_exportar_pacote_completo),
            res.lista(R.array.config_busca_exportar_pacote_completo)
        ),
        Triple(
            SettingsSearchTargets.BACKUP_MIGRACAO,
            res.getString(R.string.config_restaurar_ou_importar),
            res.lista(R.array.config_busca_restaurar_ou_importar)
        ),
        Triple(
            SettingsSearchTargets.BACKUP_MANUTENCAO,
            res.getString(R.string.config_manutencao),
            res.lista(R.array.config_busca_manutencao)
        ),
    ).forEach { (target, title, keywords) ->
        add(
            SettingsSearchResult(
                id = target,
                title = title,
                subtitle = res.getString(R.string.config_abrir_diretamente_esta_secao_de_dados),
                group = res.getString(R.string.config_backups_e_dados),
                screen = res.getString(R.string.config_gerenciar_dados),
                section = title,
                icon = IconesApp.Dados,
                keywords = keywords,
                onClick = { onNavigateToSearchTarget(SettingsSearchDestination.BACKUP, target) },
            )
        )
    }
    add(
        SettingsSearchResult(
            title = res.getString(R.string.config_lixeira),
            subtitle = res.getString(R.string.config_itens_excluidos_recentemente),
            group = res.getString(R.string.config_backups_e_dados),
            icon = IconesApp.Lixeira,
            keywords = res.lista(R.array.config_busca_itens_excluidos_recentemente),
            onClick = onNavigateToLixeira
        )
    )
    add(
        SettingsSearchResult(
            title = res.getString(R.string.config_comprovantes),
            subtitle = res.getString(R.string.config_fotos_anexos_e_comprovantes_salvos),
            group = res.getString(R.string.config_backups_e_dados),
            icon = IconesApp.Comprovante,
            keywords = res.lista(R.array.config_busca_fotos_anexos_e_comprovantes_salvos),
            onClick = onNavigateToComprovantes
        )
    )
    add(
        SettingsSearchResult(
            title = res.getString(R.string.config_auditoria),
            subtitle = res.getString(R.string.config_logs_e_rastreio_de_acoes_importantes),
            group = res.getString(R.string.config_backups_e_dados),
            icon = IconesApp.Auditoria,
            keywords = res.lista(R.array.config_busca_logs_e_rastreio_de_acoes),
            onClick = onNavigateToAuditoria
        )
    )
}

internal fun MutableList<SettingsSearchResult>.adicionarSobre(
    res: Resources,
    onNavigateToChamados: () -> Unit,
    onNavigateToAtualizacaoSoftware: () -> Unit,
    onNavigateToAjuda: () -> Unit,
    onNavigateToSobre: () -> Unit,
    onNavigateToHistoricoAlteracoes: () -> Unit,
) {
    add(
        SettingsSearchResult(
            title = res.getString(R.string.config_chamados_e_suporte),
            subtitle = res.getString(R.string.config_abra_chamados_e_acompanhe_solicitacoes_de),
            group = res.getString(R.string.config_sobre),
            icon = IconesApp.Chamados,
            keywords = res.lista(R.array.config_busca_abra_chamados_e_acompanhe_solicitacoes),
            onClick = onNavigateToChamados
        )
    )
    add(
        SettingsSearchResult(
            title = res.getString(R.string.config_atualizacao_de_software),
            subtitle = res.getString(R.string.config_verifique_versao_e_atualizacoes_disponiveis),
            group = res.getString(R.string.config_sobre),
            icon = IconesApp.Atualizacao,
            keywords = res.lista(R.array.config_busca_verifique_versao_e_atualizacoes_disponiveis),
            onClick = onNavigateToAtualizacaoSoftware
        )
    )
    listOf(
        Triple(
            res.getString(R.string.config_ajuda),
            res.getString(R.string.config_orientacoes_de_uso_do_aplicativo),
            res.lista(R.array.config_busca_ajuda)
        ),
        Triple(
            res.getString(R.string.config_e_mail_de_suporte),
            res.getString(R.string.config_enviar_uma_mensagem_para_o_suporte),
            res.lista(R.array.config_busca_e_mail_de_suporte)
        ),
        Triple(
            res.getString(R.string.config_perguntas_frequentes),
            res.getString(R.string.config_respostas_para_as_duvidas_mais_comuns),
            res.lista(R.array.config_busca_perguntas_frequentes)
        ),
        Triple(
            res.getString(R.string.config_guia_de_recursos),
            res.getString(R.string.config_exemplos_visuais_de_como_usar_cada),
            res.lista(R.array.config_busca_guia_de_recursos)
        ),
        Triple(
            res.getString(R.string.config_manual_do_usuario),
            res.getString(R.string.config_guia_completo_de_uso_do_aplicativo),
            res.lista(R.array.config_busca_manual_do_usuario)
        ),
    ).forEach { (title, subtitle, keywords) ->
        add(
            SettingsSearchResult(
                title = title,
                subtitle = subtitle,
                group = res.getString(R.string.config_sobre),
                screen = res.getString(R.string.config_ajuda),
                icon = IconesApp.Informacao,
                keywords = keywords,
                onClick = onNavigateToAjuda
            )
        )
    }
    listOf(
        Triple(
            res.getString(R.string.config_sobre),
            res.getString(R.string.config_informacoes_do_app_versao_e_licencas),
            res.lista(R.array.config_busca_sobre)
        ),
        Triple(
            res.getString(R.string.config_versao_do_aplicativo),
            res.getString(R.string.config_numero_da_versao_instalada_e_build),
            res.lista(R.array.config_busca_versao_do_aplicativo)
        ),
        Triple(
            res.getString(R.string.config_desenvolvido_por),
            res.getString(R.string.config_informacoes_sobre_o_desenvolvedor_do_app),
            res.lista(R.array.config_busca_desenvolvido_por)
        ),
    ).forEach { (title, subtitle, keywords) ->
        add(
            SettingsSearchResult(
                title = title,
                subtitle = subtitle,
                group = res.getString(R.string.config_sobre),
                screen = res.getString(R.string.config_sobre),
                icon = IconesApp.Informacao,
                keywords = keywords,
                onClick = onNavigateToSobre
            )
        )
    }
    listOf(
        Triple(
            res.getString(R.string.config_historico_de_alteracoes),
            res.getString(R.string.config_novidades_e_correcoes_de_cada_versao),
            res.lista(R.array.config_busca_historico_de_alteracoes)
        ),
    ).forEach { (title, subtitle, keywords) ->
        add(
            SettingsSearchResult(
                title = title,
                subtitle = subtitle,
                group = res.getString(R.string.config_sobre),
                screen = res.getString(R.string.config_historico_de_alteracoes),
                icon = IconesApp.Historico,
                keywords = keywords,
                onClick = onNavigateToHistoricoAlteracoes
            )
        )
    }
}
