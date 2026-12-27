package br.com.tlmacedo.meuponto.domain.model.privacidade

/** O que o usuário escolheu em "Proteção do app" (C-100). Tudo começa desligado. */
data class ConfiguracaoBloqueio(
    val biometria: Boolean = false,
    val automatico: Boolean = false,
    val tempo: TempoParaBloquear = TempoParaBloquear.PADRAO,
)
