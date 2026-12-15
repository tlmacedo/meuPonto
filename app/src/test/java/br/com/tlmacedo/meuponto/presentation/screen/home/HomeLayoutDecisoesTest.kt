// Arquivo: app/src/test/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeLayoutDecisoesTest.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import br.com.tlmacedo.meuponto.presentation.theme.AdaptiveInfo
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class HomeLayoutDecisoesTest {

    private fun info(largura: Int, fonte: Float = 1f, altura: Int = 800) = AdaptiveInfo(
        widthClass = when {
            largura < 600 -> WindowWidthSizeClass.Compact
            largura < 840 -> WindowWidthSizeClass.Medium
            else -> WindowWidthSizeClass.Expanded
        },
        heightClass = when {
            altura < 480 -> WindowHeightSizeClass.Compact
            altura < 900 -> WindowHeightSizeClass.Medium
            else -> WindowHeightSizeClass.Expanded
        },
        screenWidthDp = largura,
        screenHeightDp = altura,
        fontScale = fonte,
    )

    @Test
    fun `840dp ou mais com fonte normal usa dois paineis`() {
        assertThat(modoPainelHome(info(840))).isEqualTo(ModoPainelHome.DoisPaineis)
    }

    @Test
    fun `839dp usa uma coluna`() {
        assertThat(modoPainelHome(info(839))).isEqualTo(ModoPainelHome.UmaColuna)
    }

    @Test
    fun `tablet largo com fonte 2x cai em uma coluna`() {
        assertThat(modoPainelHome(info(1280, fonte = 2.0f))).isEqualTo(ModoPainelHome.UmaColuna)
    }

    @Test
    fun `fonte 1,59 ainda permite dois paineis e 1,6 nao`() {
        assertThat(modoPainelHome(info(1000, fonte = 1.59f))).isEqualTo(ModoPainelHome.DoisPaineis)
        assertThat(modoPainelHome(info(1000, fonte = 1.6f))).isEqualTo(ModoPainelHome.UmaColuna)
    }

    @Test
    fun `resumo fixa pela preferencia, menos deitado`() {
        assertThat(resumoFixo(preferencia = false, adaptive = info(1280))).isTrue()
        assertThat(resumoFixo(preferencia = false, adaptive = info(360))).isFalse()
        assertThat(resumoFixo(preferencia = true, adaptive = info(800, altura = 400))).isFalse()
        assertThat(resumoFixo(preferencia = true, adaptive = info(360))).isTrue()
    }

    @Test
    fun `com fonte muito grande o resumo rola mesmo com o alfinete`() {
        assertThat(resumoFixo(preferencia = true, adaptive = info(360, fonte = 2f))).isFalse()
    }

    @Test
    fun `barra de acoes fica fixa, menos com o telefone deitado`() {
        assertThat(barraDeAcoesFixa(info(360))).isTrue()
        assertThat(barraDeAcoesFixa(info(360, fonte = 2f))).isTrue()
        assertThat(barraDeAcoesFixa(info(800, altura = 400))).isFalse()
        assertThat(barraDeAcoesFixa(info(1280))).isTrue()
    }

    @Test
    fun `troca de dia sem animacoes vira snap`() {
        assertThat(especTrocaDia<Float>(desligado = true)).isInstanceOf(SnapSpec::class.java)
    }

    @Test
    fun `troca de dia com animacoes usa spring`() {
        assertThat(especTrocaDia<Float>(desligado = false)).isInstanceOf(SpringSpec::class.java)
    }

    @Test
    fun `salto curto anima a partir da pagina atual`() {
        assertThat(paginaDePartidaDoSalto(atual = 100, alvo = 103)).isEqualTo(100)
        assertThat(paginaDePartidaDoSalto(atual = 100, alvo = 97)).isEqualTo(100)
    }

    @Test
    fun `salto longo parte da pagina vizinha do alvo`() {
        assertThat(paginaDePartidaDoSalto(atual = 100, alvo = 104)).isEqualTo(103)
        assertThat(paginaDePartidaDoSalto(atual = 100, alvo = 40)).isEqualTo(41)
    }

    @Test
    fun `salto longo para tras de 4 paginas parte da vizinha posterior do alvo`() {
        assertThat(paginaDePartidaDoSalto(atual = 100, alvo = 96)).isEqualTo(97)
    }

    @Test
    fun `salto nulo parte da propria pagina atual`() {
        assertThat(paginaDePartidaDoSalto(atual = 100, alvo = 100)).isEqualTo(100)
    }

    @Test
    fun `salto longo ate a primeira pagina parte da pagina 1`() {
        assertThat(paginaDePartidaDoSalto(atual = 500, alvo = 0)).isEqualTo(1)
    }

    @Test
    fun `salto longo ate a ultima pagina parte da penultima`() {
        val ultima = HOME_PAGER_PAGE_COUNT - 1
        assertThat(paginaDePartidaDoSalto(atual = 0, alvo = ultima)).isEqualTo(ultima - 1)
    }

    @Test
    fun `proximo e anterior (uma pagina) nao animam, como em master`() {
        assertThat(deveAnimarSalto(paginaAtual = 100, paginaAlvo = 101, desligado = false)).isFalse()
        assertThat(deveAnimarSalto(paginaAtual = 100, paginaAlvo = 99, desligado = false)).isFalse()
    }

    @Test
    fun `mesma pagina nao anima (so alinha)`() {
        assertThat(deveAnimarSalto(paginaAtual = 100, paginaAlvo = 100, desligado = false)).isFalse()
    }

    @Test
    fun `saltos de duas ou mais paginas animam`() {
        assertThat(deveAnimarSalto(paginaAtual = 100, paginaAlvo = 102, desligado = false)).isTrue()
        assertThat(deveAnimarSalto(paginaAtual = 100, paginaAlvo = 98, desligado = false)).isTrue()
        assertThat(deveAnimarSalto(paginaAtual = 100, paginaAlvo = 40, desligado = false)).isTrue()
    }

    @Test
    fun `com remover animacoes nenhum salto anima`() {
        assertThat(deveAnimarSalto(paginaAtual = 100, paginaAlvo = 102, desligado = true)).isFalse()
        assertThat(deveAnimarSalto(paginaAtual = 100, paginaAlvo = 40, desligado = true)).isFalse()
    }
}
