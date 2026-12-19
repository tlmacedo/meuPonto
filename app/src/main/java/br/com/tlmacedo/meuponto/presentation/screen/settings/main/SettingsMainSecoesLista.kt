// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/main/SettingsMainSecoesLista.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.main

import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

/**
 * As seis seções da tela principal de Configurações, com os itens na mesma ordem e com os mesmos
 * textos de antes da Proposta A. As chaves são as gravadas em `secoesExpandidas`: não mudar, senão
 * o estado salvo de seção aberta se perde. "Trocar Emprego Ativo" só aparece com mais de um emprego.
 */
@Suppress("LongParameterList")
internal fun configSecoes(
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
        titulo = "Gestão de Empregos",
        icone = IconesApp.Emprego,
        itens = listOfNotNull(
            ConfigItem("Meus Empregos", "Cadastre, edite e organize seus empregos", IconesApp.Empresa, onGerenciarEmpregos),
            if (possuiMaisDeUmEmprego) {
                ConfigItem("Trocar Emprego Ativo", "Selecione qual emprego estará ativo agora", IconesApp.TrocarEmprego, onTrocarEmprego)
            } else null,
            ConfigItem("Calculadora de Salário", "Valor da hora, da hora extra e do banco de horas em R$", IconesApp.Calculadora, onCalculadoraSalario),
        ),
    ),
    ConfigSecao(
        chave = "Calendario",
        titulo = "Calendário",
        icone = IconesApp.Calendario,
        itens = listOf(
            ConfigItem("Histórico", "Resumo do período, filtros e dias registrados", IconesApp.Historico, onHistorico),
            ConfigItem("Eventos de saldo", "Veja saldos iniciais, ajustes e reinícios do banco", IconesApp.EventosSaldo, onEventosSaldo),
        ),
    ),
    ConfigSecao(
        chave = "Relatorios",
        titulo = "Relatórios",
        icone = IconesApp.Relatorios,
        itens = listOf(
            ConfigItem("Espelho de Ponto", "Gerar PDF ou CSV mensal", IconesApp.EspelhoPonto, onRelatorios),
            ConfigItem("Gráficos do Ponto", "Visualizar mês RH, ciclo do banco, saldo e horários", IconesApp.Graficos, onGraficos),
            ConfigItem("Painel de Pendências", "Saúde e inconsistências do ponto", IconesApp.Pendencias, onPendencias),
            ConfigItem("Horas Extras", "Dias com hora extra e justificativas por período", IconesApp.HorasExtras, onHorasExtras),
            ConfigItem("Como o saldo foi calculado", "Dia a dia de como o saldo do banco de horas foi formado", IconesApp.ExplicacaoSaldo, onExplicacaoSaldo),
            ConfigItem("Conciliação", "Compare o app com o extrato da empresa", IconesApp.Conciliacao, onConciliacao),
        ),
    ),
    ConfigSecao(
        chave = "ConfiguracoesGerais",
        titulo = "Configurações Gerais",
        icone = IconesApp.Ajustes,
        itens = listOf(
            ConfigItem("Aparência", "Tema, cores e densidade visual", IconesApp.Aparencia, onAparencia),
            ConfigItem("Notificações", "Lembretes e alertas de ponto", IconesApp.Notificacoes, onNotificacoes),
            ConfigItem("Privacidade", "Proteção do app e biometria", IconesApp.Privacidade, onPrivacidade),
            ConfigItem("Configuração de Jornada", "Padrões de carga horária e tolerâncias", IconesApp.Jornada, onJornada),
        ),
    ),
    ConfigSecao(
        chave = "Dados",
        titulo = "Backups e Dados",
        icone = IconesApp.BackupNuvem,
        itens = listOf(
            ConfigItem("Gerenciar Dados", "Exporte, importe e organize seus dados", IconesApp.Dados, onBackup),
            ConfigItem("Lixeira", "Itens excluídos recentemente", IconesApp.Lixeira, onLixeira),
            ConfigItem("Auditoria", "Histórico de alterações no sistema", IconesApp.Auditoria, onAuditoria),
            ConfigItem("Gerenciador de Comprovantes", "Galeria de fotos e recibos", IconesApp.Comprovante, onComprovantes),
        ),
    ),
    ConfigSecao(
        chave = "Sobre",
        titulo = "Sobre",
        icone = IconesApp.Informacao,
        itens = listOf(
            ConfigItem("Suporte e Chamados", "Envie dúvidas, sugestões ou problemas", IconesApp.Chamados, onChamados),
            ConfigItem("Ajuda", "Perguntas frequentes, guia de recursos e contato", IconesApp.Ajuda, onAjuda),
            ConfigItem("Atualização de software", "Confira se há nova versão disponível", IconesApp.Atualizacao, onAtualizacaoSoftware),
            ConfigItem("Informações do App", "Versão, desenvolvedor e contato", IconesApp.App, onSobre),
            ConfigItem("Histórico de alterações", "Novidades e correções por versão", IconesApp.Novidades, onHistoricoAlteracoes),
        ),
    ),
)
