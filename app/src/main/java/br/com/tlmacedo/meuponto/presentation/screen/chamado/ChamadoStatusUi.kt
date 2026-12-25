package br.com.tlmacedo.meuponto.presentation.screen.chamado

import androidx.compose.ui.graphics.vector.ImageVector
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

/**
 * Mapa único de status → ícone para as telas de Chamados (lista, detalhe, histórico e diálogos).
 *
 * Padrão visual (C-80): status NÃO tem cor própria; é comunicado por ícone + texto, sempre
 * na cor neutra/acento do tema. Usa só ícones já existentes no catálogo [IconesApp].
 */
fun StatusChamado.icone(): ImageVector = when (this) {
    StatusChamado.ABERTO -> IconesApp.Circulo
    StatusChamado.PACOTE_EXPORTADO -> IconesApp.Arquivar
    StatusChamado.ENVIADO_PARA_EQUIPE -> IconesApp.Enviar
    StatusChamado.EM_ANALISE -> IconesApp.Buscar
    StatusChamado.AGUARDANDO_USUARIO -> IconesApp.Pausar
    StatusChamado.RESPONDIDO_PELO_USUARIO -> IconesApp.Chamados
    StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO -> IconesApp.Atualizacao
    StatusChamado.AGUARDANDO_VALIDACAO_USUARIO -> IconesApp.Alvo
    StatusChamado.REABERTO -> IconesApp.Reiniciar
    StatusChamado.RESOLVIDO -> IconesApp.Verificado
    StatusChamado.CANCELADO -> IconesApp.Fechar
}

/** Prioridade → ícone de tendência (seta), nunca por cor. */
fun PrioridadeChamado.icone(): ImageVector = when (this) {
    PrioridadeChamado.BAIXA -> IconesApp.TendenciaBaixa
    PrioridadeChamado.MEDIA -> IconesApp.TendenciaEstavel
    PrioridadeChamado.ALTA -> IconesApp.TendenciaAlta
    PrioridadeChamado.CRITICA -> IconesApp.Alerta
}
