package br.com.tlmacedo.meuponto.domain.model.imagem

/**
 * Resultado salvo após editar uma imagem.
 *
 * A imagem original deve ser preservada; alterações geram uma nova versão.
 */
data class ImagemEdicaoResultado(
    val originalPath: String,
    val editedPath: String,
    val acoes: List<ImagemEditAction>,
    val criadoEmMillis: Long = System.currentTimeMillis()
)

