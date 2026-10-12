// Arquivo: app/src/test/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeLayoutDecisoesTest.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import br.com.tlmacedo.meuponto.presentation.theme.AdaptiveInfo
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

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
    fun `direcao compara as datas`() {
        val d = LocalDate.of(2026, 10, 12)
        assertThat(direcaoTrocaDia(d, d.plusDays(1))).isEqualTo(DirecaoDia.Proximo)
        assertThat(direcaoTrocaDia(d, d.minusDays(5))).isEqualTo(DirecaoDia.Anterior)
        assertThat(direcaoTrocaDia(d, d)).isEqualTo(DirecaoDia.Nenhuma)
    }

    @Test
    fun `resumo e botao ficam sempre fixos em dois paineis e respeitam a preferencia no resto`() {
        assertThat(resumoEBotaoFixos(preferencia = false, adaptive = info(1280))).isTrue()
        assertThat(resumoEBotaoFixos(preferencia = false, adaptive = info(360))).isFalse()
        // Paisagem baixa de telefone
        assertThat(resumoEBotaoFixos(preferencia = true, adaptive = info(800, altura = 400))).isFalse()
        assertThat(resumoEBotaoFixos(preferencia = true, adaptive = info(360))).isTrue()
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
}
