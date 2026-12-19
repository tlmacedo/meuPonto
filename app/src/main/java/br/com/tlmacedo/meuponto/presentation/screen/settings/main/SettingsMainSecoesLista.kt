// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/main/SettingsMainSecoesLista.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.main

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Work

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
        icone = Icons.Outlined.Work,
        itens = listOfNotNull(
            ConfigItem("Meus Empregos", "Cadastre, edite e organize seus empregos", Icons.Outlined.Business, onGerenciarEmpregos),
            if (possuiMaisDeUmEmprego) {
                ConfigItem("Trocar Emprego Ativo", "Selecione qual emprego estará ativo agora", Icons.Outlined.SwapHoriz, onTrocarEmprego)
            } else null,
            ConfigItem("Calculadora de Salário", "Valor da hora, da hora extra e do banco de horas em R$", Icons.Outlined.Calculate, onCalculadoraSalario),
        ),
    ),
    ConfigSecao(
        chave = "Calendario",
        titulo = "Calendário",
        icone = Icons.Outlined.CalendarMonth,
        itens = listOf(
            ConfigItem("Histórico", "Resumo do período, filtros e dias registrados", Icons.Outlined.History, onHistorico),
            ConfigItem("Eventos de saldo", "Veja saldos iniciais, ajustes e reinícios do banco", Icons.Outlined.RestartAlt, onEventosSaldo),
        ),
    ),
    ConfigSecao(
        chave = "Relatorios",
        titulo = "Relatórios",
        icone = Icons.AutoMirrored.Outlined.EventNote,
        itens = listOf(
            ConfigItem("Espelho de Ponto", "Gerar PDF ou CSV mensal", Icons.Outlined.History, onRelatorios),
            ConfigItem("Gráficos do Ponto", "Visualizar mês RH, ciclo do banco, saldo e horários", Icons.Outlined.Analytics, onGraficos),
            ConfigItem("Painel de Pendências", "Saúde e inconsistências do ponto", Icons.Outlined.Notifications, onPendencias),
            ConfigItem("Horas Extras", "Dias com hora extra e justificativas por período", Icons.Outlined.Schedule, onHorasExtras),
            ConfigItem("Como o saldo foi calculado", "Dia a dia de como o saldo do banco de horas foi formado", Icons.Outlined.Info, onExplicacaoSaldo),
            ConfigItem("Conciliação", "Compare o app com o extrato da empresa", Icons.Outlined.CompareArrows, onConciliacao),
        ),
    ),
    ConfigSecao(
        chave = "ConfiguracoesGerais",
        titulo = "Configurações Gerais",
        icone = Icons.Outlined.Palette,
        itens = listOf(
            ConfigItem("Aparência", "Tema, cores e densidade visual", Icons.Outlined.DarkMode, onAparencia),
            ConfigItem("Notificações", "Lembretes e alertas de ponto", Icons.Outlined.Notifications, onNotificacoes),
            ConfigItem("Privacidade", "Proteção do app e biometria", Icons.Outlined.Security, onPrivacidade),
            ConfigItem("Configuração de Jornada", "Padrões de carga horária e tolerâncias", Icons.Outlined.AccessTime, onJornada),
        ),
    ),
    ConfigSecao(
        chave = "Dados",
        titulo = "Backups e Dados",
        icone = Icons.Outlined.CloudSync,
        itens = listOf(
            ConfigItem("Gerenciar Dados", "Exporte, importe e organize seus dados", Icons.Outlined.Storage, onBackup),
            ConfigItem("Lixeira", "Itens excluídos recentemente", Icons.Outlined.Delete, onLixeira),
            ConfigItem("Auditoria", "Histórico de alterações no sistema", Icons.Outlined.History, onAuditoria),
            ConfigItem("Gerenciador de Comprovantes", "Galeria de fotos e recibos", Icons.AutoMirrored.Outlined.EventNote, onComprovantes),
        ),
    ),
    ConfigSecao(
        chave = "Sobre",
        titulo = "Sobre",
        icone = Icons.Outlined.Info,
        itens = listOf(
            ConfigItem("Suporte e Chamados", "Envie dúvidas, sugestões ou problemas", Icons.AutoMirrored.Outlined.EventNote, onChamados),
            ConfigItem("Ajuda", "Perguntas frequentes, guia de recursos e contato", Icons.AutoMirrored.Outlined.HelpOutline, onAjuda),
            ConfigItem("Atualização de software", "Confira se há nova versão disponível", Icons.Outlined.SystemUpdate, onAtualizacaoSoftware),
            ConfigItem("Informações do App", "Versão, desenvolvedor e contato", Icons.Outlined.Apps, onSobre),
            ConfigItem("Histórico de alterações", "Novidades e correções por versão", Icons.Outlined.NewReleases, onHistoricoAlteracoes),
        ),
    ),
)
