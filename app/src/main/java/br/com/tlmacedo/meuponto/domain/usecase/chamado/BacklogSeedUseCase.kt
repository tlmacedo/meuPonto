// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/chamado/BacklogSeedUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.chamado

import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.SeveridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.TipoChamado
import br.com.tlmacedo.meuponto.domain.repository.ChamadoRepository
import java.time.LocalDateTime
import javax.inject.Inject

class BacklogSeedUseCase @Inject constructor(
    private val chamadoRepository: ChamadoRepository
) {
    suspend operator fun invoke() {
        // Idempotente: só insere se o primeiro item ainda não existe
        val jaExiste = chamadoRepository.buscarPorIdentificador("MP-BUG-001")
        if (jaExiste != null) return

        BACKLOG.forEach { chamado ->
            chamadoRepository.inserirLocal(chamado)
        }
    }

    private suspend fun ChamadoRepository.buscarPorIdentificador(id: String): Chamado? =
        observarTodos().firstOrNull()?.firstOrNull { it.identificador == id }

    companion object {
        private const val QA_EMAIL = "qa@meuponto.internal"
        private const val QA_NOME = "QA"
        private val AGORA = LocalDateTime.of(2026, 5, 21, 0, 0)

        private fun chamado(
            id: String,
            titulo: String,
            tipo: TipoChamado,
            area: String,
            severidade: SeveridadeChamado,
            prioridade: PrioridadeChamado
        ) = Chamado(
            identificador = id,
            titulo = titulo,
            descricao = "",
            tipo = tipo,
            severidade = severidade,
            prioridade = prioridade,
            status = StatusChamado.ABERTO,
            area = area,
            empregoId = null,
            usuarioEmail = QA_EMAIL,
            usuarioNome = QA_NOME,
            criadoEm = AGORA,
            atualizadoEm = AGORA
        )

        val BACKLOG = listOf(
            chamado("MP-BUG-001", "Botões Arquivar/Editar sobrepõem nome e status na listagem de empregos",
                TipoChamado.BUG, "Empregos", SeveridadeChamado.S2_MEDIA, PrioridadeChamado.P1_PROXIMA_BUILD),
            chamado("MP-BUG-002", "Texto \"Meta\" e \"Feito\" quebra incorretamente nos cards de resumo",
                TipoChamado.BUG, "Histórico", SeveridadeChamado.S2_MEDIA, PrioridadeChamado.P1_PROXIMA_BUILD),
            chamado("MP-BUG-003", "FAB \"Novo Feriado\" sobrepõe último card da lista",
                TipoChamado.BUG, "Feriados", SeveridadeChamado.S2_MEDIA, PrioridadeChamado.P1_PROXIMA_BUILD),
            chamado("MP-BUG-004", "Contador de feriados fica contraditório ao aplicar filtros",
                TipoChamado.BUG, "Feriados", SeveridadeChamado.S1_ALTA, PrioridadeChamado.P1_PROXIMA_BUILD),
            chamado("MP-BUG-005", "Limpar filtros remove botão, mas não reseta estado da lista",
                TipoChamado.BUG, "Feriados", SeveridadeChamado.S2_MEDIA, PrioridadeChamado.P1_PROXIMA_BUILD),
            chamado("MP-UX-006", "Botões de ano não indicam visualmente qual filtro está ativo",
                TipoChamado.MELHORIA_UX_UI, "Feriados", SeveridadeChamado.S3_BAIXA, PrioridadeChamado.P2_BACKLOG_CURTO),
            chamado("MP-BUG-007", "Cálculo e classificação de saldo diário não refletem tolerâncias exibidas",
                TipoChamado.BUG, "Histórico / Banco de horas", SeveridadeChamado.S1_ALTA, PrioridadeChamado.P0_AGORA),
            chamado("MP-BUG-008", "Lista expandida de problemas diários corta último item",
                TipoChamado.BUG, "Histórico", SeveridadeChamado.S2_MEDIA, PrioridadeChamado.P1_PROXIMA_BUILD),
            chamado("MP-BUG-009", "Card \"No banco\" exibe datas sobrepostas e ilegíveis",
                TipoChamado.BUG, "Período aquisitivo", SeveridadeChamado.S2_MEDIA, PrioridadeChamado.P1_PROXIMA_BUILD),
            chamado("MP-BUG-010", "Campos de período aparecem duplicados, desalinhados e redundantes",
                TipoChamado.BUG, "Período aquisitivo", SeveridadeChamado.S2_MEDIA, PrioridadeChamado.P1_PROXIMA_BUILD),
            chamado("MP-CRASH-011", "App fecha ao clicar em \"Ajuda\" na seção Sobre",
                TipoChamado.CRASH, "Configurações / Ajuda", SeveridadeChamado.S0_BLOQUEANTE, PrioridadeChamado.P0_AGORA),
            chamado("MP-FEAT-012", "Adicionar lupa de busca para localizar configurações",
                TipoChamado.FEATURE, "Configurações", SeveridadeChamado.S4_IDEIA, PrioridadeChamado.P3_BACKLOG),
            chamado("MP-CRASH-013", "App fecha ao clicar em \"Lixeira\"",
                TipoChamado.CRASH, "Configurações / Backup e Dados", SeveridadeChamado.S0_BLOQUEANTE, PrioridadeChamado.P0_AGORA),
            chamado("MP-FEAT-014", "Lembrete de tolerância do intervalo",
                TipoChamado.FEATURE, "Notificações", SeveridadeChamado.S3_BAIXA, PrioridadeChamado.P2_BACKLOG_CURTO),
            chamado("MP-UX-015", "Padronizar termos \"Registrar\" e \"Lançar\"",
                TipoChamado.MELHORIA_UX_UI, "Home", SeveridadeChamado.S3_BAIXA, PrioridadeChamado.P2_BACKLOG_CURTO),
            chamado("MP-BUG-016", "Dia corrente aparece como problema antes do fim do expediente",
                TipoChamado.BUG, "Histórico", SeveridadeChamado.S1_ALTA, PrioridadeChamado.P1_PROXIMA_BUILD),
            chamado("MP-UX-017", "Trocar ícone de Histórico por símbolo mais intuitivo",
                TipoChamado.MELHORIA_UX_UI, "Navegação", SeveridadeChamado.S3_BAIXA, PrioridadeChamado.P3_BACKLOG),
            chamado("MP-BUG-018", "Geolocalização automática não inicia ao abrir modal de registro",
                TipoChamado.BUG, "Registro de ponto / Localização", SeveridadeChamado.S1_ALTA, PrioridadeChamado.P1_PROXIMA_BUILD),
            chamado("MP-UX-019", "Ícones de foto sobrepõem imagem do comprovante",
                TipoChamado.MELHORIA_UX_UI, "Registro de ponto / Foto", SeveridadeChamado.S2_MEDIA, PrioridadeChamado.P2_BACKLOG_CURTO),
            chamado("MP-BUG-020", "Importação do Ponto Fácil trouxe apenas pontos após almoço",
                TipoChamado.BUG, "Importação", SeveridadeChamado.S1_ALTA, PrioridadeChamado.P1_PROXIMA_BUILD),
            chamado("MP-UX-021", "Exibir endereço legível em vez de apenas latitude/longitude",
                TipoChamado.MELHORIA_UX_UI, "Localização", SeveridadeChamado.S2_MEDIA, PrioridadeChamado.P2_BACKLOG_CURTO),
            chamado("MP-CRASH-022", "Erro do Google Play Services ao abrir detalhes de localização",
                TipoChamado.CRASH, "Google Maps / Play Services", SeveridadeChamado.S0_BLOQUEANTE, PrioridadeChamado.P0_AGORA),
            chamado("MP-PERF-023", "App exibe tela branca no cold start/warm start por ausência de splash nativa",
                TipoChamado.PERFORMANCE, "Inicialização", SeveridadeChamado.S2_MEDIA, PrioridadeChamado.P2_BACKLOG_CURTO),
            chamado("MP-BUG-024", "Eixo Y do gráfico sobrepõe horários e datas",
                TipoChamado.BUG, "Gráficos", SeveridadeChamado.S2_MEDIA, PrioridadeChamado.P2_BACKLOG_CURTO),
            chamado("MP-UX-025", "Escala do eixo Y usa intervalos quebrados e pouco legíveis",
                TipoChamado.MELHORIA_UX_UI, "Gráficos", SeveridadeChamado.S3_BAIXA, PrioridadeChamado.P3_BACKLOG),
            chamado("MP-BUG-026", "Campos de data desalinhados, hint com baixo contraste e espaçamento inconsistente",
                TipoChamado.BUG, "Cadastro/Edição de emprego", SeveridadeChamado.S2_MEDIA, PrioridadeChamado.P2_BACKLOG_CURTO),
            chamado("MP-BUG-027", "Usuário não recebeu nenhuma notificação do app",
                TipoChamado.BUG, "Notificações", SeveridadeChamado.S1_ALTA, PrioridadeChamado.P1_PROXIMA_BUILD)
        )
    }
}
