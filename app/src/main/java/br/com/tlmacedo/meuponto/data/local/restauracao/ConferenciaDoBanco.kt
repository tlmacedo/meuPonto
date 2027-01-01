package br.com.tlmacedo.meuponto.data.local.restauracao

internal sealed interface ResultadoDaConferencia {
    data object Passou : ResultadoDaConferencia
    data class NaoPassou(val detalhe: String) : ResultadoDaConferencia
}
