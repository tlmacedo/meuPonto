package br.com.tlmacedo.meuponto.presentation.screen.home.captura

/** As quatro configurações de aceite da Fundação: compacto, fonte 2.0×, tablet retrato e paisagem. */
enum class HomeConfig(val rotulo: String, val qualifiers: String, val fonte: Float) {
    TELEFONE("telefone", "w360dp-h800dp-xxhdpi", 1.0f),
    FONTE_GRANDE("fonte2x", "w360dp-h1600dp-xxhdpi", 2.0f),
    TABLET_RETRATO("tablet_retrato", "w800dp-h1280dp-xhdpi", 1.0f),
    TABLET_PAISAGEM("tablet_paisagem", "w1280dp-h800dp-xhdpi", 1.0f),
}
