package br.com.tlmacedo.meuponto.presentation.screen.home.captura

/** As quatro configurações de aceite da Fundação: compacto, fonte 2.0×, tablet retrato e paisagem. */
enum class HomeConfig(val rotulo: String, val qualifiers: String, val fonte: Float) {
    TELEFONE("telefone", "w360dp-h800dp-xxhdpi", 1.0f),
    // Fonte 1.3x: limiar em que a linha do banco ainda aparece na célula do calendário (altura da célula).
    FONTE_1_3("fonte1_3", "w360dp-h1000dp-xxhdpi", 1.3f),
    FONTE_GRANDE("fonte2x", "w360dp-h1600dp-xxhdpi", 2.0f),
    TABLET_RETRATO("tablet_retrato", "w800dp-h1280dp-xhdpi", 1.0f),
    TABLET_PAISAGEM("tablet_paisagem", "w1280dp-h800dp-xhdpi", 1.0f),
    // Tela larga (>= 840dp) com fonte 2x: não vira dois painéis, fica em uma coluna.
    TABLET_PAISAGEM_FONTE_GRANDE("tablet_paisagem_fonte2x", "w1280dp-h800dp-xhdpi", 2.0f);

    /**
     * Tablet: a captura passa pela casca real (teto de 840dp da MainActivity + TelaAdaptativa/
     * ThemedScaffold com o padding lateral), para mostrar a largura que o aparelho de fato dá.
     */
    val comCascaDoAparelho: Boolean get() = rotulo.startsWith("tablet")
}
