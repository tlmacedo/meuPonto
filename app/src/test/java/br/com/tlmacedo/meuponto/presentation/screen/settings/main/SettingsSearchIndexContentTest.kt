package br.com.tlmacedo.meuponto.presentation.screen.settings.main

import br.com.tlmacedo.meuponto.presentation.screen.settings.search.SettingsSearchTargets
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Trava o conteúdo e a ordem do índice de busca das Configurações (grupo | título | subtítulo). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class SettingsSearchIndexContentTest {

    private fun indice(empregoAtualId: Long?, possuiMaisDeUmEmprego: Boolean) =
        resultados(empregoAtualId, possuiMaisDeUmEmprego).map { "${it.group}|${it.title}|${it.subtitle}" }

    private fun resultados(empregoAtualId: Long?, possuiMaisDeUmEmprego: Boolean) = buildSettingsSearchResults(
        res = RuntimeEnvironment.getApplication().resources,
        empregoAtualId = empregoAtualId,
        possuiMaisDeUmEmprego = possuiMaisDeUmEmprego,
        onNavigateToGerenciarEmpregos = {},
        onNavigateToTrocarEmprego = {},
        onNavigateToEmpregoSettings = {},
        onNavigateToEmpregoSearchTarget = { _ -> },
        onNavigateToOpcoesRegistro = { _ -> },
        onNavigateToOpcoesRegistroSearchTarget = { _ -> },
        onNavigateToIniciosCiclo = { _ -> },
        onNavigateToRelatorios = {},
        onNavigateToGraficos = {},
        onNavigateToPendencias = {},
        onNavigateToHorasExtras = {},
        onNavigateToExplicacaoSaldo = {},
        onNavigateToConciliacao = {},
        onNavigateToHistorico = {},
        onNavigateToCalculadoraSalario = {},
        onNavigateToAparencia = {},
        onNavigateToNotificacoes = {},
        onNavigateToPrivacidade = {},
        onNavigateToJornada = {},
        onNavigateToBackup = {},
        onNavigateToLixeira = {},
        onNavigateToComprovantes = {},
        onNavigateToAuditoria = {},
        onNavigateToChamados = {},
        onNavigateToAtualizacaoSoftware = {},
        onNavigateToAjuda = {},
        onNavigateToSobre = {},
        onNavigateToHistoricoAlteracoes = {},
        onNavigateToSearchTarget = { _, _ -> },
    )

    @Test
    fun `captura e print levam ao grupo Visibilidade da Privacidade`() {
        val resultados = resultados(1L, false)
        listOf("captura", "print").forEach { termo ->
            assertEquals(
                termo,
                SettingsSearchTargets.PRIVACIDADE_CONTEUDO,
                rankSettingsSearchResults(resultados, termo).firstOrNull { it.screen == "Privacidade" }?.id
            )
        }
    }

    @Test
    fun `bloquear depois, tempo e minuto acham a linha do bloqueio automatico`() {
        val resultados = resultados(1L, false)
        listOf("bloquear depois", "tempo", "minuto").forEach { termo ->
            assertEquals(
                termo,
                "privacidade_bloquear_depois",
                rankSettingsSearchResults(resultados, termo).firstOrNull { it.screen == "Privacidade" }?.id
            )
        }
    }

    @Test
    fun `indice com um unico emprego`() {
        assertEquals(UM_EMPREGO.trimIndent(), indice(1L, false).joinToString("\n"))
    }

    @Test
    fun `indice com mais de um emprego`() {
        assertEquals(VARIOS_EMPREGOS.trimIndent(), indice(1L, true).joinToString("\n"))
    }

    @Test
    fun `indice sem emprego ativo`() {
        assertEquals(SEM_EMPREGO.trimIndent(), indice(null, false).joinToString("\n"))
    }

    private companion object {
        const val UM_EMPREGO = """
            Gestão de Empregos|Emprego ativo|Editar dados, versão, jornada e opções do emprego atual
            Gestão de Empregos|Empresa e Cargos|Dados da empresa, cargos, salários e histórico profissional
            Gestão de Empregos|Configuração Geral|Opções de registro, NSR, localização e foto
            Gestão de Empregos|Jornadas e Registros|Versões de jornada, ausências e ajustes de saldo
            Gestão de Empregos|Opções de registro|Ajustar regras e opções usadas no registro de ponto
            Gestão de Empregos|Número Sequencial de Registro (NSR)|Exigir e configurar o NSR do comprovante
            Gestão de Empregos|Localização no registro|Vincular e exigir coordenadas geográficas ao registro
            Gestão de Empregos|Foto e Comprovante|Exigir foto e validar comprovante no registro
            Gestão de Empregos|Comentário em Hora Extra|Exigir justificativa em hora extra e sinalizar débito de saldo significativo
            Gestão de Empregos|Opções de Exibição do registro|Exibir duração do turno e do intervalo
            Calendário|Eventos de saldo|Veja saldos iniciais, ajustes e reinícios do banco
            Gestão de Empregos|Meus Empregos|Cadastre, edite e organize seus empregos
            Relatórios|Espelho de Ponto|Gerar PDF ou CSV mensal
            Relatórios|Gráficos do Ponto|Visualizar mês RH, ciclo do banco, saldo e horários
            Relatórios|Painel de Pendências|Saúde e inconsistências do ponto
            Relatórios|Horas Extras|Dias com hora extra e justificativas por período
            Calendário|Histórico|Resumo do período, filtros e dias registrados
            Relatórios|Como o saldo foi calculado|Dia a dia de como o saldo do banco de horas foi formado
            Relatórios|Conciliação|Compare o app com o extrato da empresa
            Gestão de Empregos|Calculadora de Salário|Valor da hora, da hora extra e do banco de horas em R$
            Configurações Gerais|Aparência|Tema, cores e densidade visual
            Configurações Gerais|Personalização|Abrir diretamente esta seção de aparência
            Configurações Gerais|Telas splash|Abrir diretamente esta seção de aparência
            Configurações Gerais|Tema do aplicativo|Abrir diretamente esta seção de aparência
            Configurações Gerais|Visualização de turnos|Abrir diretamente esta seção de aparência
            Configurações Gerais|Material You|Abrir diretamente esta seção de aparência
            Configurações Gerais|Acessibilidade|Abrir diretamente esta seção de aparência
            Configurações Gerais|Notificações|Lembretes e alertas de ponto
            Configurações Gerais|Ativação geral|Abrir diretamente esta seção de notificações
            Configurações Gerais|Permissões e comportamento|Abrir diretamente esta seção de notificações
            Configurações Gerais|Lembretes de ponto|Abrir diretamente esta seção de notificações
            Configurações Gerais|Alertas de jornada e banco|Abrir diretamente esta seção de notificações
            Configurações Gerais|Estilo das mensagens|Abrir diretamente esta seção de notificações
            Configurações Gerais|Privacidade|Proteção do app e biometria
            Configurações Gerais|Proteção do aplicativo|Abrir diretamente esta seção de privacidade
            Configurações Gerais|Conteúdo sensível|Abrir diretamente esta seção de privacidade
            Configurações Gerais|Meus Dados|Abrir diretamente esta seção de privacidade
            Configurações Gerais|Bloquear depois de|Tempo fora do app até pedir de novo
            Configurações Gerais|Configuração de Jornada|Padrões de carga horária e tolerâncias
            Configurações Gerais|Carga Horária Diária|Abrir diretamente este ajuste de jornada
            Configurações Gerais|Intervalo Mínimo|Abrir diretamente este ajuste de jornada
            Configurações Gerais|Tolerância Geral|Abrir diretamente este ajuste de jornada
            Backups e Dados|Gerenciar Dados|Exporte, importe e organize seus dados
            Backups e Dados|Nuvem|Abrir diretamente esta seção de dados
            Backups e Dados|Agendamento do Backup Automático|Abrir diretamente esta seção de dados
            Backups e Dados|Neste aparelho|Abrir diretamente esta seção de dados
            Backups e Dados|Exportar Pacote Completo|Abrir diretamente esta seção de dados
            Backups e Dados|Restaurar ou importar|Abrir diretamente esta seção de dados
            Backups e Dados|Manutenção|Abrir diretamente esta seção de dados
            Backups e Dados|Lixeira|Itens excluídos recentemente
            Backups e Dados|Comprovantes|Fotos, anexos e comprovantes salvos
            Backups e Dados|Auditoria|Logs e rastreio de ações importantes
            Sobre|Chamados e Suporte|Abra chamados e acompanhe solicitações de suporte
            Sobre|Atualização de Software|Verifique versão e atualizações disponíveis
            Sobre|Ajuda|Orientações de uso do aplicativo
            Sobre|E-mail de Suporte|Enviar uma mensagem para o suporte por e-mail
            Sobre|Perguntas Frequentes|Respostas para as dúvidas mais comuns
            Sobre|Guia de Recursos|Exemplos visuais de como usar cada funcionalidade
            Sobre|Manual do Usuário|Guia completo de uso do aplicativo
            Sobre|Sobre|Informações do app, versão e licenças
            Sobre|Versão do aplicativo|Número da versão instalada e build
            Sobre|Desenvolvido por|Informações sobre o desenvolvedor do app
            Sobre|Histórico de alterações|Novidades e correções de cada versão do app
        """

        const val VARIOS_EMPREGOS = """
            Gestão de Empregos|Emprego ativo|Editar dados, versão, jornada e opções do emprego atual
            Gestão de Empregos|Empresa e Cargos|Dados da empresa, cargos, salários e histórico profissional
            Gestão de Empregos|Configuração Geral|Opções de registro, NSR, localização e foto
            Gestão de Empregos|Jornadas e Registros|Versões de jornada, ausências e ajustes de saldo
            Gestão de Empregos|Opções de registro|Ajustar regras e opções usadas no registro de ponto
            Gestão de Empregos|Número Sequencial de Registro (NSR)|Exigir e configurar o NSR do comprovante
            Gestão de Empregos|Localização no registro|Vincular e exigir coordenadas geográficas ao registro
            Gestão de Empregos|Foto e Comprovante|Exigir foto e validar comprovante no registro
            Gestão de Empregos|Comentário em Hora Extra|Exigir justificativa em hora extra e sinalizar débito de saldo significativo
            Gestão de Empregos|Opções de Exibição do registro|Exibir duração do turno e do intervalo
            Calendário|Eventos de saldo|Veja saldos iniciais, ajustes e reinícios do banco
            Gestão de Empregos|Meus Empregos|Cadastre, edite e organize seus empregos
            Gestão de Empregos|Trocar Emprego Ativo|Selecione qual emprego estará ativo agora
            Relatórios|Espelho de Ponto|Gerar PDF ou CSV mensal
            Relatórios|Gráficos do Ponto|Visualizar mês RH, ciclo do banco, saldo e horários
            Relatórios|Painel de Pendências|Saúde e inconsistências do ponto
            Relatórios|Horas Extras|Dias com hora extra e justificativas por período
            Calendário|Histórico|Resumo do período, filtros e dias registrados
            Relatórios|Como o saldo foi calculado|Dia a dia de como o saldo do banco de horas foi formado
            Relatórios|Conciliação|Compare o app com o extrato da empresa
            Gestão de Empregos|Calculadora de Salário|Valor da hora, da hora extra e do banco de horas em R$
            Configurações Gerais|Aparência|Tema, cores e densidade visual
            Configurações Gerais|Personalização|Abrir diretamente esta seção de aparência
            Configurações Gerais|Telas splash|Abrir diretamente esta seção de aparência
            Configurações Gerais|Tema do aplicativo|Abrir diretamente esta seção de aparência
            Configurações Gerais|Visualização de turnos|Abrir diretamente esta seção de aparência
            Configurações Gerais|Material You|Abrir diretamente esta seção de aparência
            Configurações Gerais|Acessibilidade|Abrir diretamente esta seção de aparência
            Configurações Gerais|Notificações|Lembretes e alertas de ponto
            Configurações Gerais|Ativação geral|Abrir diretamente esta seção de notificações
            Configurações Gerais|Permissões e comportamento|Abrir diretamente esta seção de notificações
            Configurações Gerais|Lembretes de ponto|Abrir diretamente esta seção de notificações
            Configurações Gerais|Alertas de jornada e banco|Abrir diretamente esta seção de notificações
            Configurações Gerais|Estilo das mensagens|Abrir diretamente esta seção de notificações
            Configurações Gerais|Privacidade|Proteção do app e biometria
            Configurações Gerais|Proteção do aplicativo|Abrir diretamente esta seção de privacidade
            Configurações Gerais|Conteúdo sensível|Abrir diretamente esta seção de privacidade
            Configurações Gerais|Meus Dados|Abrir diretamente esta seção de privacidade
            Configurações Gerais|Bloquear depois de|Tempo fora do app até pedir de novo
            Configurações Gerais|Configuração de Jornada|Padrões de carga horária e tolerâncias
            Configurações Gerais|Carga Horária Diária|Abrir diretamente este ajuste de jornada
            Configurações Gerais|Intervalo Mínimo|Abrir diretamente este ajuste de jornada
            Configurações Gerais|Tolerância Geral|Abrir diretamente este ajuste de jornada
            Backups e Dados|Gerenciar Dados|Exporte, importe e organize seus dados
            Backups e Dados|Nuvem|Abrir diretamente esta seção de dados
            Backups e Dados|Agendamento do Backup Automático|Abrir diretamente esta seção de dados
            Backups e Dados|Neste aparelho|Abrir diretamente esta seção de dados
            Backups e Dados|Exportar Pacote Completo|Abrir diretamente esta seção de dados
            Backups e Dados|Restaurar ou importar|Abrir diretamente esta seção de dados
            Backups e Dados|Manutenção|Abrir diretamente esta seção de dados
            Backups e Dados|Lixeira|Itens excluídos recentemente
            Backups e Dados|Comprovantes|Fotos, anexos e comprovantes salvos
            Backups e Dados|Auditoria|Logs e rastreio de ações importantes
            Sobre|Chamados e Suporte|Abra chamados e acompanhe solicitações de suporte
            Sobre|Atualização de Software|Verifique versão e atualizações disponíveis
            Sobre|Ajuda|Orientações de uso do aplicativo
            Sobre|E-mail de Suporte|Enviar uma mensagem para o suporte por e-mail
            Sobre|Perguntas Frequentes|Respostas para as dúvidas mais comuns
            Sobre|Guia de Recursos|Exemplos visuais de como usar cada funcionalidade
            Sobre|Manual do Usuário|Guia completo de uso do aplicativo
            Sobre|Sobre|Informações do app, versão e licenças
            Sobre|Versão do aplicativo|Número da versão instalada e build
            Sobre|Desenvolvido por|Informações sobre o desenvolvedor do app
            Sobre|Histórico de alterações|Novidades e correções de cada versão do app
        """

        const val SEM_EMPREGO = """
            Gestão de Empregos|Meus Empregos|Cadastre, edite e organize seus empregos
            Relatórios|Espelho de Ponto|Gerar PDF ou CSV mensal
            Relatórios|Gráficos do Ponto|Visualizar mês RH, ciclo do banco, saldo e horários
            Relatórios|Painel de Pendências|Saúde e inconsistências do ponto
            Relatórios|Horas Extras|Dias com hora extra e justificativas por período
            Calendário|Histórico|Resumo do período, filtros e dias registrados
            Relatórios|Como o saldo foi calculado|Dia a dia de como o saldo do banco de horas foi formado
            Relatórios|Conciliação|Compare o app com o extrato da empresa
            Gestão de Empregos|Calculadora de Salário|Valor da hora, da hora extra e do banco de horas em R$
            Configurações Gerais|Aparência|Tema, cores e densidade visual
            Configurações Gerais|Personalização|Abrir diretamente esta seção de aparência
            Configurações Gerais|Telas splash|Abrir diretamente esta seção de aparência
            Configurações Gerais|Tema do aplicativo|Abrir diretamente esta seção de aparência
            Configurações Gerais|Visualização de turnos|Abrir diretamente esta seção de aparência
            Configurações Gerais|Material You|Abrir diretamente esta seção de aparência
            Configurações Gerais|Acessibilidade|Abrir diretamente esta seção de aparência
            Configurações Gerais|Notificações|Lembretes e alertas de ponto
            Configurações Gerais|Ativação geral|Abrir diretamente esta seção de notificações
            Configurações Gerais|Permissões e comportamento|Abrir diretamente esta seção de notificações
            Configurações Gerais|Lembretes de ponto|Abrir diretamente esta seção de notificações
            Configurações Gerais|Alertas de jornada e banco|Abrir diretamente esta seção de notificações
            Configurações Gerais|Estilo das mensagens|Abrir diretamente esta seção de notificações
            Configurações Gerais|Privacidade|Proteção do app e biometria
            Configurações Gerais|Proteção do aplicativo|Abrir diretamente esta seção de privacidade
            Configurações Gerais|Conteúdo sensível|Abrir diretamente esta seção de privacidade
            Configurações Gerais|Meus Dados|Abrir diretamente esta seção de privacidade
            Configurações Gerais|Bloquear depois de|Tempo fora do app até pedir de novo
            Configurações Gerais|Configuração de Jornada|Padrões de carga horária e tolerâncias
            Configurações Gerais|Carga Horária Diária|Abrir diretamente este ajuste de jornada
            Configurações Gerais|Intervalo Mínimo|Abrir diretamente este ajuste de jornada
            Configurações Gerais|Tolerância Geral|Abrir diretamente este ajuste de jornada
            Backups e Dados|Gerenciar Dados|Exporte, importe e organize seus dados
            Backups e Dados|Nuvem|Abrir diretamente esta seção de dados
            Backups e Dados|Agendamento do Backup Automático|Abrir diretamente esta seção de dados
            Backups e Dados|Neste aparelho|Abrir diretamente esta seção de dados
            Backups e Dados|Exportar Pacote Completo|Abrir diretamente esta seção de dados
            Backups e Dados|Restaurar ou importar|Abrir diretamente esta seção de dados
            Backups e Dados|Manutenção|Abrir diretamente esta seção de dados
            Backups e Dados|Lixeira|Itens excluídos recentemente
            Backups e Dados|Comprovantes|Fotos, anexos e comprovantes salvos
            Backups e Dados|Auditoria|Logs e rastreio de ações importantes
            Sobre|Chamados e Suporte|Abra chamados e acompanhe solicitações de suporte
            Sobre|Atualização de Software|Verifique versão e atualizações disponíveis
            Sobre|Ajuda|Orientações de uso do aplicativo
            Sobre|E-mail de Suporte|Enviar uma mensagem para o suporte por e-mail
            Sobre|Perguntas Frequentes|Respostas para as dúvidas mais comuns
            Sobre|Guia de Recursos|Exemplos visuais de como usar cada funcionalidade
            Sobre|Manual do Usuário|Guia completo de uso do aplicativo
            Sobre|Sobre|Informações do app, versão e licenças
            Sobre|Versão do aplicativo|Número da versão instalada e build
            Sobre|Desenvolvido por|Informações sobre o desenvolvedor do app
            Sobre|Histórico de alterações|Novidades e correções de cada versão do app
        """
    }
}
