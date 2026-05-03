package br.com.tlmacedo.meuponto.domain.model.imagem

/**
 * Ações aplicadas numa imagem de comprovante.
 *
 * Esse modelo será usado para auditoria e histórico de alterações.
 */
enum class ImagemEditAction {
    ROTACIONAR,
    RECORTAR,
    DESENHAR,
    ZOOM_VISUAL,
    RESETAR,
    SALVAR_VERSAO_EDITADA
}

