package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import br.com.tlmacedo.meuponto.presentation.theme.AdaptiveInfo
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ModoPainelTest {

    private fun info(larguraDp: Int, fonte: Float = 1f) = AdaptiveInfo(
        widthClass = when {
            larguraDp < 600 -> WindowWidthSizeClass.Compact
            larguraDp < 840 -> WindowWidthSizeClass.Medium
            else -> WindowWidthSizeClass.Expanded
        },
        heightClass = WindowHeightSizeClass.Medium,
        screenWidthDp = larguraDp,
        screenHeightDp = 800,
        fontScale = fonte
    )

    @Test
    fun `abaixo de 840dp empilha`() {
        assertThat(modoPainel(info(839))).isEqualTo(ModoPainel.Empilhado)
        assertThat(modoPainel(info(360))).isEqualTo(ModoPainel.Empilhado)
    }

    @Test
    fun `a partir de 840dp usa dois paineis`() {
        assertThat(modoPainel(info(840))).isEqualTo(ModoPainel.DoisPaineis)
        assertThat(modoPainel(info(1280))).isEqualTo(ModoPainel.DoisPaineis)
    }

    @Test
    fun `fonte muito grande empilha mesmo em tela larga`() {
        assertThat(modoPainel(info(1280, fonte = 1.6f))).isEqualTo(ModoPainel.Empilhado)
    }
}
