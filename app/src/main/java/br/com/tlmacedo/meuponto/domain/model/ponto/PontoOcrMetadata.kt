package br.com.tlmacedo.meuponto.domain.model.ponto

data class PontoOcrMetadata(
    val dataFromOcr: Boolean,
    val horaFromOcr: Boolean,
    val nsrFromOcr: Boolean
)
