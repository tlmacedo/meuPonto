// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/main/SettingsSearchIndexSecoes.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.main

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SystemUpdate
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.SettingsSearchDestination
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.SettingsSearchTargets

internal fun MutableList<SettingsSearchResult>.adicionarConfiguracoesGerais(
    onNavigateToAparencia: () -> Unit,
    onNavigateToNotificacoes: () -> Unit,
    onNavigateToPrivacidade: () -> Unit,
    onNavigateToJornada: () -> Unit,
    onNavigateToSearchTarget: (SettingsSearchDestination, String) -> Unit,
) {
    add(
        SettingsSearchResult(
            title = "Aparência",
            subtitle = "Tema, cores e densidade visual",
            group = "Configurações Gerais",
            icon = Icons.Outlined.DarkMode,
            keywords = listOf("tema", "cor", "modo escuro", "visual"),
            onClick = onNavigateToAparencia
        )
    )
    listOf(
        Triple(
            SettingsSearchTargets.APARENCIA_PERSONALIZACAO,
            "Personalização",
            listOf("apelido", "perfil")
        ),
        Triple(
            SettingsSearchTargets.APARENCIA_SPLASH,
            "Telas splash",
            listOf("abertura", "animação", "animacao")
        ),
        Triple(
            SettingsSearchTargets.APARENCIA_TEMA,
            "Tema do aplicativo",
            listOf("tema", "claro", "escuro", "amoled")
        ),
        Triple(
            SettingsSearchTargets.APARENCIA_VISUALIZACAO_TURNO,
            "Visualização de turnos",
            listOf("turno", "entrada", "saída", "saida", "visualizacao", "exibicao")
        ),
        Triple(
            SettingsSearchTargets.APARENCIA_MATERIAL_YOU,
            "Material You",
            listOf("cores dinâmicas", "cores dinamicas")
        ),
        Triple(
            SettingsSearchTargets.APARENCIA_ACESSIBILIDADE,
            "Acessibilidade",
            listOf("contraste", "fonte", "tamanho")
        ),
    ).forEach { (target, title, keywords) ->
        add(
            SettingsSearchResult(
                id = target,
                title = title,
                subtitle = "Abrir diretamente esta seção de aparência",
                group = "Configurações Gerais",
                screen = "Aparência",
                section = title,
                icon = Icons.Outlined.DarkMode,
                keywords = keywords,
                onClick = { onNavigateToSearchTarget(SettingsSearchDestination.APARENCIA, target) },
            )
        )
    }
    add(
        SettingsSearchResult(
            title = "Notificações",
            subtitle = "Lembretes e alertas de ponto",
            group = "Configurações Gerais",
            icon = Icons.Outlined.Notifications,
            keywords = listOf("alerta", "lembrete", "aviso", "notificação", "notificacao"),
            onClick = onNavigateToNotificacoes
        )
    )
    listOf(
        Triple(
            SettingsSearchTargets.NOTIFICACOES_GERAL,
            "Ativação geral",
            listOf("habilitar", "desativar")
        ),
        Triple(
            SettingsSearchTargets.NOTIFICACOES_PERMISSOES,
            "Permissões e comportamento",
            listOf("vibração", "vibracao", "alarme", "agendada")
        ),
        Triple(
            SettingsSearchTargets.NOTIFICACOES_PONTO,
            "Lembretes de ponto",
            listOf("entrada", "saída", "saida", "intervalo")
        ),
        Triple(
            SettingsSearchTargets.NOTIFICACOES_BANCO,
            "Alertas de jornada e banco",
            listOf("saldo", "banco", "jornada")
        ),
        Triple(
            SettingsSearchTargets.NOTIFICACOES_MENSAGENS,
            "Estilo das mensagens",
            listOf("tom", "sério", "serio", "engraçada", "engracada", "humor", "mensagem", "texto")
        ),
    ).forEach { (target, title, keywords) ->
        add(
            SettingsSearchResult(
                id = target,
                title = title,
                subtitle = "Abrir diretamente esta seção de notificações",
                group = "Configurações Gerais",
                screen = "Notificações",
                section = title,
                icon = Icons.Outlined.Notifications,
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
            title = "Privacidade",
            subtitle = "Proteção do app e biometria",
            group = "Configurações Gerais",
            icon = Icons.Outlined.Security,
            keywords = listOf("biometria", "senha", "segurança", "seguranca", "bloqueio"),
            onClick = onNavigateToPrivacidade
        )
    )
    listOf(
        Triple(
            SettingsSearchTargets.PRIVACIDADE_PROTECAO,
            "Proteção do aplicativo",
            listOf("biometria", "senha", "bloqueio")
        ),
        Triple(
            SettingsSearchTargets.PRIVACIDADE_CONTEUDO,
            "Conteúdo sensível",
            listOf("prévia", "preview", "ocultar")
        ),
        Triple(
            SettingsSearchTargets.PRIVACIDADE_DADOS,
            "Meus Dados",
            listOf("lgpd", "exportar", "excluir dados")
        ),
    ).forEach { (target, title, keywords) ->
        add(
            SettingsSearchResult(
                id = target,
                title = title,
                subtitle = "Abrir diretamente esta seção de privacidade",
                group = "Configurações Gerais",
                screen = "Privacidade",
                section = title,
                icon = Icons.Outlined.Security,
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
    add(
        SettingsSearchResult(
            title = "Configuração de Jornada",
            subtitle = "Padrões de carga horária e tolerâncias",
            group = "Configurações Gerais",
            icon = Icons.Outlined.AccessTime,
            keywords = listOf(
                "jornada",
                "horário",
                "horario",
                "tolerância",
                "tolerancia",
                "almoço",
                "almoco"
            ),
            onClick = onNavigateToJornada
        )
    )
    listOf(
        Triple(
            SettingsSearchTargets.JORNADA_CARGA,
            "Carga Horária Diária",
            listOf("horas", "carga")
        ),
        Triple(
            SettingsSearchTargets.JORNADA_INTERVALO,
            "Intervalo Mínimo",
            listOf("almoço", "almoco", "pausa")
        ),
        Triple(
            SettingsSearchTargets.JORNADA_TOLERANCIA,
            "Tolerância Geral",
            listOf("atraso", "minutos")
        ),
    ).forEach { (target, title, keywords) ->
        add(
            SettingsSearchResult(
                id = target,
                title = title,
                subtitle = "Abrir diretamente este ajuste de jornada",
                group = "Configurações Gerais",
                screen = "Configuração de Jornada",
                section = title,
                icon = Icons.Outlined.AccessTime,
                keywords = keywords,
                onClick = { onNavigateToSearchTarget(SettingsSearchDestination.JORNADA, target) },
            )
        )
    }
}

internal fun MutableList<SettingsSearchResult>.adicionarBackupsEDados(
    onNavigateToBackup: () -> Unit,
    onNavigateToLixeira: () -> Unit,
    onNavigateToComprovantes: () -> Unit,
    onNavigateToAuditoria: () -> Unit,
    onNavigateToSearchTarget: (SettingsSearchDestination, String) -> Unit,
) {
    add(
        SettingsSearchResult(
            title = "Gerenciar Dados",
            subtitle = "Exporte, importe e organize seus dados",
            group = "Backups e Dados",
            icon = Icons.Outlined.Storage,
            keywords = listOf("backup", "dados", "exportar", "importar", "restaurar"),
            onClick = onNavigateToBackup
        )
    )
    listOf(
        Triple(
            SettingsSearchTargets.BACKUP_NUVEM,
            "Backup em Nuvem",
            listOf("google", "dropbox", "onedrive", "backup")
        ),
        Triple(
            SettingsSearchTargets.BACKUP_AGENDAMENTO,
            "Agendamento do Backup Automático",
            listOf(
                "agendamento",
                "automatico",
                "automático",
                "periodo",
                "período",
                "horario",
                "horário"
            )
        ),
        Triple(
            SettingsSearchTargets.BACKUP_LOCAL,
            "Backups internos",
            listOf("local", "pasta", "download", "backup")
        ),
        Triple(
            SettingsSearchTargets.BACKUP_EXPORTAR,
            "Exportar Pacote Completo",
            listOf("zip", "exportar", "backup")
        ),
        Triple(
            SettingsSearchTargets.BACKUP_MIGRACAO,
            "Migração de Dados",
            listOf("importar", "ponto fácil", "ponto facil")
        ),
        Triple(
            SettingsSearchTargets.BACKUP_MANUTENCAO,
            "Manutenção",
            listOf("limpar", "registros antigos")
        ),
    ).forEach { (target, title, keywords) ->
        add(
            SettingsSearchResult(
                id = target,
                title = title,
                subtitle = "Abrir diretamente esta seção de dados",
                group = "Backups e Dados",
                screen = "Gerenciar Dados",
                section = title,
                icon = Icons.Outlined.Storage,
                keywords = keywords,
                onClick = { onNavigateToSearchTarget(SettingsSearchDestination.BACKUP, target) },
            )
        )
    }
    add(
        SettingsSearchResult(
            title = "Lixeira",
            subtitle = "Itens excluídos recentemente",
            group = "Backups e Dados",
            icon = Icons.Outlined.Delete,
            keywords = listOf("excluir", "apagados", "removidos", "restaurar"),
            onClick = onNavigateToLixeira
        )
    )
    add(
        SettingsSearchResult(
            title = "Comprovantes",
            subtitle = "Fotos, anexos e comprovantes salvos",
            group = "Backups e Dados",
            icon = Icons.Outlined.Storage,
            keywords = listOf("foto", "imagem", "anexo", "arquivo"),
            onClick = onNavigateToComprovantes
        )
    )
    add(
        SettingsSearchResult(
            title = "Auditoria",
            subtitle = "Logs e rastreio de ações importantes",
            group = "Backups e Dados",
            icon = Icons.Outlined.Security,
            keywords = listOf("log", "logs", "histórico", "historico", "rastreio"),
            onClick = onNavigateToAuditoria
        )
    )
}

internal fun MutableList<SettingsSearchResult>.adicionarSobre(
    onNavigateToChamados: () -> Unit,
    onNavigateToAtualizacaoSoftware: () -> Unit,
    onNavigateToAjuda: () -> Unit,
    onNavigateToSobre: () -> Unit,
    onNavigateToHistoricoAlteracoes: () -> Unit,
) {
    add(
        SettingsSearchResult(
            title = "Chamados e Suporte",
            subtitle = "Abra chamados e acompanhe solicitações de suporte",
            group = "Sobre",
            icon = Icons.Outlined.Info,
            keywords = listOf("suporte", "chamado", "atendimento", "ajuda", "bug"),
            onClick = onNavigateToChamados
        )
    )
    add(
        SettingsSearchResult(
            title = "Atualização de Software",
            subtitle = "Verifique versão e atualizações disponíveis",
            group = "Sobre",
            icon = Icons.Outlined.SystemUpdate,
            keywords = listOf("atualização", "atualizacao", "versão", "versao", "update"),
            onClick = onNavigateToAtualizacaoSoftware
        )
    )
    listOf(
        Triple(
            "Ajuda",
            "Orientações de uso do aplicativo",
            listOf("manual", "dúvida", "duvida", "orientação", "orientacao")
        ),
        Triple(
            "E-mail de Suporte",
            "Enviar uma mensagem para o suporte por e-mail",
            listOf("email", "e-mail", "contato", "suporte")
        ),
        Triple(
            "Perguntas Frequentes",
            "Respostas para as dúvidas mais comuns",
            listOf("faq", "duvida", "dúvida", "pergunta", "frequente")
        ),
        Triple(
            "Guia de Recursos",
            "Exemplos visuais de como usar cada funcionalidade",
            listOf("tutorial", "guia", "como usar", "exemplo", "passo a passo")
        ),
        Triple(
            "Manual do Usuário",
            "Guia completo de uso do aplicativo",
            listOf("manual", "guia", "documentação", "documentacao")
        ),
    ).forEach { (title, subtitle, keywords) ->
        add(
            SettingsSearchResult(
                title = title,
                subtitle = subtitle,
                group = "Sobre",
                screen = "Ajuda",
                icon = Icons.Outlined.Info,
                keywords = keywords,
                onClick = onNavigateToAjuda
            )
        )
    }
    listOf(
        Triple(
            "Sobre",
            "Informações do app, versão e licenças",
            listOf("app", "aplicativo", "licença", "licenca", "informações", "informacoes")
        ),
        Triple(
            "Versão do aplicativo",
            "Número da versão instalada e build",
            listOf("versao", "versão", "build", "release")
        ),
        Triple(
            "Desenvolvido por",
            "Informações sobre o desenvolvedor do app",
            listOf("desenvolvedor", "autor", "criador")
        ),
    ).forEach { (title, subtitle, keywords) ->
        add(
            SettingsSearchResult(
                title = title,
                subtitle = subtitle,
                group = "Sobre",
                screen = "Sobre",
                icon = Icons.Outlined.Info,
                keywords = keywords,
                onClick = onNavigateToSobre
            )
        )
    }
    listOf(
        Triple(
            "Histórico de alterações",
            "Novidades e correções de cada versão do app",
            listOf(
                "novidades",
                "changelog",
                "versão",
                "versao",
                "atualização",
                "atualizacao",
                "release"
            )
        ),
    ).forEach { (title, subtitle, keywords) ->
        add(
            SettingsSearchResult(
                title = title,
                subtitle = subtitle,
                group = "Sobre",
                screen = "Histórico de alterações",
                icon = Icons.Outlined.History,
                keywords = keywords,
                onClick = onNavigateToHistoricoAlteracoes
            )
        )
    }
}
