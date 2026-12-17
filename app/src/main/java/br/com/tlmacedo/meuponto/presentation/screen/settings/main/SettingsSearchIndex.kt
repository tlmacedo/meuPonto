// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/main/SettingsSearchIndex.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.main

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Work
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.SettingsSearchDestination
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.SettingsSearchTargets

/**
 * Índice local da busca da tela Configurações.
 *
 * Mantém a feature sem alterar rotas, ViewModel ou componentes globais nesta fase.
 * Cada resultado navega diretamente para a configuração correspondente.
 */
internal fun buildSettingsSearchResults(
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
            id = id,
            onNavigateToEmpregoSettings = onNavigateToEmpregoSettings,
            onNavigateToEmpregoSearchTarget = onNavigateToEmpregoSearchTarget,
            onNavigateToOpcoesRegistro = onNavigateToOpcoesRegistro,
            onNavigateToOpcoesRegistroSearchTarget = onNavigateToOpcoesRegistroSearchTarget,
            onNavigateToIniciosCiclo = onNavigateToIniciosCiclo,
        )
    }

    adicionarAtalhosGerais(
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
        onNavigateToAparencia = onNavigateToAparencia,
        onNavigateToNotificacoes = onNavigateToNotificacoes,
        onNavigateToPrivacidade = onNavigateToPrivacidade,
        onNavigateToJornada = onNavigateToJornada,
        onNavigateToSearchTarget = onNavigateToSearchTarget,
    )
    adicionarBackupsEDados(
        onNavigateToBackup = onNavigateToBackup,
        onNavigateToLixeira = onNavigateToLixeira,
        onNavigateToComprovantes = onNavigateToComprovantes,
        onNavigateToAuditoria = onNavigateToAuditoria,
        onNavigateToSearchTarget = onNavigateToSearchTarget,
    )
    adicionarSobre(
        onNavigateToChamados = onNavigateToChamados,
        onNavigateToAtualizacaoSoftware = onNavigateToAtualizacaoSoftware,
        onNavigateToAjuda = onNavigateToAjuda,
        onNavigateToSobre = onNavigateToSobre,
        onNavigateToHistoricoAlteracoes = onNavigateToHistoricoAlteracoes,
    )
}

private fun MutableList<SettingsSearchResult>.adicionarEmpregoAtual(
    id: Long,
    onNavigateToEmpregoSettings: () -> Unit,
    onNavigateToEmpregoSearchTarget: (String) -> Unit,
    onNavigateToOpcoesRegistro: (Long) -> Unit,
    onNavigateToOpcoesRegistroSearchTarget: (String) -> Unit,
    onNavigateToIniciosCiclo: (Long) -> Unit,
) {
    add(
        SettingsSearchResult(
            title = "Emprego ativo",
            subtitle = "Editar dados, versão, jornada e opções do emprego atual",
            group = "Gestão de Empregos",
            icon = Icons.Outlined.Work,
            keywords = listOf("empresa", "trabalho", "vínculo", "vinculo", "contrato"),
            onClick = onNavigateToEmpregoSettings
        )
    )
    listOf(
        SettingsSearchResult(
            id = SettingsSearchTargets.EMPREGO_EMPRESA,
            title = "Empresa e Cargos",
            subtitle = "Dados da empresa, cargos, salários e histórico profissional",
            group = "Gestão de Empregos",
            screen = "Emprego ativo",
            section = "Empresa e Cargos",
            icon = Icons.Outlined.Business,
            keywords = listOf("empresa", "cargo", "salário", "salario", "endereço", "endereco"),
            onClick = {
                onNavigateToEmpregoSearchTarget(SettingsSearchTargets.EMPREGO_EMPRESA)
            },
        ),
        SettingsSearchResult(
            id = SettingsSearchTargets.EMPREGO_GERAL,
            title = "Configuração Geral",
            subtitle = "Opções de registro, NSR, localização e foto",
            group = "Gestão de Empregos",
            screen = "Emprego ativo",
            section = "Configuração Geral",
            icon = Icons.Outlined.AccessTime,
            keywords = listOf("registro", "nsr", "localização", "localizacao", "foto"),
            onClick = {
                onNavigateToEmpregoSearchTarget(SettingsSearchTargets.EMPREGO_GERAL)
            },
        ),
        SettingsSearchResult(
            id = SettingsSearchTargets.EMPREGO_JORNADAS,
            title = "Jornadas e Registros",
            subtitle = "Versões de jornada, ausências e ajustes de saldo",
            group = "Gestão de Empregos",
            screen = "Emprego ativo",
            section = "Jornadas e Registros",
            icon = Icons.Outlined.History,
            keywords = listOf("jornada", "versão", "versao", "ausência", "ausencia", "saldo"),
            onClick = {
                onNavigateToEmpregoSearchTarget(SettingsSearchTargets.EMPREGO_JORNADAS)
            },
        ),
    ).forEach(::add)
    add(
        SettingsSearchResult(
            title = "Opções de registro",
            subtitle = "Ajustar regras e opções usadas no registro de ponto",
            group = "Gestão de Empregos",
            icon = Icons.Outlined.AccessTime,
            keywords = listOf("ponto", "registro", "batida", "entrada", "saída", "saida"),
            onClick = { onNavigateToOpcoesRegistro(id) }
        )
    )
    listOf(
        SettingsSearchResult(
            id = SettingsSearchTargets.OPCOES_REGISTRO_NSR,
            title = "Número Sequencial de Registro (NSR)",
            subtitle = "Exigir e configurar o NSR do comprovante",
            group = "Gestão de Empregos",
            screen = "Opções de registro",
            section = "Número Sequencial de Registro (NSR)",
            icon = Icons.Outlined.AccessTime,
            keywords = listOf("nsr", "numero sequencial", "comprovante", "obrigatorio"),
            onClick = { onNavigateToOpcoesRegistroSearchTarget(SettingsSearchTargets.OPCOES_REGISTRO_NSR) }
        ),
        SettingsSearchResult(
            id = SettingsSearchTargets.OPCOES_REGISTRO_LOCALIZACAO,
            title = "Localização no registro",
            subtitle = "Vincular e exigir coordenadas geográficas ao registro",
            group = "Gestão de Empregos",
            screen = "Opções de registro",
            section = "Localização",
            icon = Icons.Outlined.AccessTime,
            keywords = listOf(
                "localizacao",
                "localização",
                "gps",
                "geolocalizacao",
                "obrigatoria"
            ),
            onClick = { onNavigateToOpcoesRegistroSearchTarget(SettingsSearchTargets.OPCOES_REGISTRO_LOCALIZACAO) }
        ),
        SettingsSearchResult(
            id = SettingsSearchTargets.OPCOES_REGISTRO_FOTO,
            title = "Foto e Comprovante",
            subtitle = "Exigir foto e validar comprovante no registro",
            group = "Gestão de Empregos",
            screen = "Opções de registro",
            section = "Foto e Comprovante",
            icon = Icons.Outlined.AccessTime,
            keywords = listOf("foto", "comprovante", "ocr", "camera", "obrigatoria"),
            onClick = { onNavigateToOpcoesRegistroSearchTarget(SettingsSearchTargets.OPCOES_REGISTRO_FOTO) }
        ),
        SettingsSearchResult(
            id = SettingsSearchTargets.OPCOES_REGISTRO_COMENTARIOS,
            title = "Comentário em Hora Extra",
            subtitle = "Exigir justificativa em hora extra e sinalizar débito de saldo significativo",
            group = "Gestão de Empregos",
            screen = "Opções de registro",
            section = "Comentários",
            icon = Icons.Outlined.AccessTime,
            keywords = listOf(
                "extra", "hora extra", "debito", "débito", "justificativa",
                "comentario", "comentário", "comentarios obrigatorios"
            ),
            onClick = { onNavigateToOpcoesRegistroSearchTarget(SettingsSearchTargets.OPCOES_REGISTRO_COMENTARIOS) }
        ),
        SettingsSearchResult(
            id = SettingsSearchTargets.OPCOES_REGISTRO_EXIBICAO,
            title = "Opções de Exibição do registro",
            subtitle = "Exibir duração do turno e do intervalo",
            group = "Gestão de Empregos",
            screen = "Opções de registro",
            section = "Opções de Exibição",
            icon = Icons.Outlined.AccessTime,
            keywords = listOf(
                "exibicao",
                "exibição",
                "duracao",
                "duração",
                "turno",
                "intervalo"
            ),
            onClick = { onNavigateToOpcoesRegistroSearchTarget(SettingsSearchTargets.OPCOES_REGISTRO_EXIBICAO) }
        ),
    ).forEach(::add)
    add(
        SettingsSearchResult(
            title = "Eventos de saldo",
            subtitle = "Veja saldos iniciais, ajustes e reinícios do banco",
            group = "Calendário",
            icon = Icons.Outlined.RestartAlt,
            keywords = listOf("banco de horas", "saldo", "ajuste", "reinício", "reinicio"),
            onClick = { onNavigateToIniciosCiclo(id) }
        )
    )
}

private fun MutableList<SettingsSearchResult>.adicionarAtalhosGerais(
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
            title = "Meus Empregos",
            subtitle = "Cadastre, edite e organize seus empregos",
            group = "Gestão de Empregos",
            icon = Icons.Outlined.Business,
            keywords = listOf("emprego", "empresa", "trabalho", "cadastro"),
            onClick = onNavigateToGerenciarEmpregos
        )
    )

    if (possuiMaisDeUmEmprego) {
        add(
            SettingsSearchResult(
                title = "Trocar Emprego Ativo",
                subtitle = "Selecione qual emprego estará ativo agora",
                group = "Gestão de Empregos",
                icon = Icons.Outlined.SwapHoriz,
                keywords = listOf("alternar", "mudar", "empresa ativa"),
                onClick = onNavigateToTrocarEmprego
            )
        )
    }

    add(
        SettingsSearchResult(
            title = "Espelho de Ponto",
            subtitle = "Gerar PDF ou CSV mensal",
            group = "Relatórios",
            icon = Icons.Outlined.History,
            keywords = listOf("relatório", "relatorio", "pdf", "csv", "exportar"),
            onClick = onNavigateToRelatorios
        )
    )
    add(
        SettingsSearchResult(
            title = "Gráficos do Ponto",
            subtitle = "Visualizar mês RH, ciclo do banco, saldo e horários",
            group = "Relatórios",
            icon = Icons.Outlined.Analytics,
            keywords = listOf("grafico", "gráfico", "saldo", "jornada", "banco"),
            onClick = onNavigateToGraficos
        )
    )
    add(
        SettingsSearchResult(
            title = "Painel de Pendências",
            subtitle = "Saúde e inconsistências do ponto",
            group = "Relatórios",
            icon = Icons.Outlined.Notifications,
            keywords = listOf("pendência", "pendencia", "inconsistência", "inconsistencia", "erro"),
            onClick = onNavigateToPendencias
        )
    )
    add(
        SettingsSearchResult(
            title = "Horas Extras",
            subtitle = "Dias com hora extra e justificativas por período",
            group = "Relatórios",
            icon = Icons.Outlined.Schedule,
            keywords = listOf("hora extra", "horas extras", "justificativa", "período", "periodo"),
            onClick = onNavigateToHorasExtras
        )
    )
    add(
        SettingsSearchResult(
            title = "Histórico",
            subtitle = "Resumo do período, filtros e dias registrados",
            group = "Calendário",
            icon = Icons.Outlined.History,
            keywords = listOf(
                "histórico", "historico", "calendário", "calendario", "dias", "registros", "período", "periodo",
                "feriado", "feriados", "ausência", "ausencia", "falta", "afastamento", "férias", "ferias", "abono"
            ),
            onClick = onNavigateToHistorico
        )
    )
    add(
        SettingsSearchResult(
            title = "Como o saldo foi calculado",
            subtitle = "Dia a dia de como o saldo do banco de horas foi formado",
            group = "Relatórios",
            icon = Icons.Outlined.Info,
            keywords = listOf("saldo", "banco de horas", "cálculo", "calculo", "explicação", "explicacao", "como foi calculado"),
            onClick = onNavigateToExplicacaoSaldo
        )
    )
    add(
        SettingsSearchResult(
            title = "Conciliação",
            subtitle = "Compare o app com o extrato da empresa",
            group = "Relatórios",
            icon = Icons.Outlined.CompareArrows,
            keywords = listOf("conciliação", "conciliacao", "extrato", "oficial", "retido", "excedente", "banco de horas", "espelho", "empresa"),
            onClick = onNavigateToConciliacao
        )
    )
    add(
        SettingsSearchResult(
            title = "Calculadora de Salário",
            subtitle = "Valor da hora, da hora extra e do banco de horas em R$",
            group = "Gestão de Empregos",
            icon = Icons.Outlined.Calculate,
            keywords = listOf("salário", "salario", "valor da hora", "hora extra", "calculadora", "reais", "emprego"),
            onClick = onNavigateToCalculadoraSalario
        )
    )
}
