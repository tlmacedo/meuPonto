package br.com.tlmacedo.meuponto.presentation.theme

import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class AdaptiveInfoTest {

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
    fun `largura compacta usa uma coluna`() {
        assertThat(info(360).columns).isEqualTo(1)
        assertThat(info(599).columns).isEqualTo(1)
    }

    @Test
    fun `largura media usa duas colunas e expandida usa tres`() {
        assertThat(info(600).columns).isEqualTo(2)
        assertThat(info(839).columns).isEqualTo(2)
        assertThat(info(840).columns).isEqualTo(3)
    }

    @Test
    fun `fonte muito grande forca uma coluna mesmo em tablet`() {
        assertThat(info(900, fonte = 1.6f).columns).isEqualTo(1)
        assertThat(info(700, fonte = 2.0f).columns).isEqualTo(1)
    }

    @Test
    fun `fonte 2x em largura compacta usa padding horizontal de 10dp`() {
        val i = info(360, fonte = 2.0f)
        assertThat(i.columns).isEqualTo(1)
        assertThat(i.screenHorizontalPadding).isEqualTo(10.dp)
    }

    @Test
    fun `largura maxima de conteudo por tipo`() {
        val i = info(1000)
        assertThat(i.contentMaxWidth(TipoConteudo.Formulario)).isEqualTo(560.dp)
        assertThat(i.contentMaxWidth(TipoConteudo.Lista)).isEqualTo(720.dp)
        assertThat(i.contentMaxWidth(TipoConteudo.Painel)).isEqualTo(1200.dp)
    }
}
