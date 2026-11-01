package br.com.tlmacedo.meuponto.uitests.validacoes

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import br.com.tlmacedo.meuponto.uitests.Robo
import com.google.common.truth.Truth.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pendência: "Teto global de 840dp em MainActivity permanece até a onda 5 do roadmap" e o modo de
 * dois painéis da Home (≥ 840dp, fonte não muito grande). A largura em dp é simulada pela densidade.
 *
 * Automático: o conteúdo respeita o teto e fica centralizado. Visual (capturas `largura_*.png`):
 * se os dois painéis da Home aparecem a 1000dp com fonte 1.0× e somem com fonte 2.0×.
 */
@RunWith(AndroidJUnit4::class)
class ValidacaoLarguraTest {
    private val robo = Robo()
    private val ambiente = AmbienteTela(robo)

    @Before
    fun preparar() = exigirModoValidacao()

    @After
    fun devolverAparelho() = ambiente.restaurar()

    /** Faixa horizontal (esquerda, direita) ocupada pelo conteúdo do app, em px. */
    private fun faixaDoConteudo(): Pair<Int, Int> {
        val caixas = robo.device.findObjects(By.pkg(Robo.PACOTE))
            .filter { !it.text.isNullOrBlank() || !it.contentDescription.isNullOrBlank() }
            .map { it.visibleBounds }
        assertThat(caixas).isNotEmpty()
        return caixas.minOf { it.left } to caixas.maxOf { it.right }
    }

    private fun conferirTeto(larguraDp: Int, nome: String, ir: Robo.() -> Unit) {
        ambiente.aplicar(fonte = 1.0f, larguraDp = larguraDp)
        robo.reiniciarApp()
        robo.ir()
        robo.capturar("largura_${larguraDp}dp_$nome")
        val (esq, dir) = faixaDoConteudo()
        val dp = robo.device.displayWidth.toFloat() / larguraDp // px por dp
        val ocupadoDp = (dir - esq) / dp
        val sobraEsq = esq / dp
        val sobraDir = (robo.device.displayWidth - dir) / dp
        if (TETO_GLOBAL_ATIVO) assertThat(ocupadoDp).isAtMost(TETO_DP + 2f)
        assertThat(kotlin.math.abs(sobraEsq - sobraDir)).isAtMost(MARGEM_ASSIMETRIA_DP)
    }

    @Test
    fun acimaDoTetoOConteudoFicaLimitadoECentralizado() {
        for (tela in TELAS_PRINCIPAIS.filter { it.nome in setOf("home", "configuracoes", "ferias_hub") }) {
            conferirTeto(1000, tela.nome, tela.ir)
        }
    }

    @Test
    fun abaixoDoTetoOConteudoUsaALarguraDisponivel() {
        ambiente.aplicar(fonte = 1.0f, larguraDp = 700)
        robo.reiniciarApp()
        robo.capturar("largura_700dp_home")
        val (esq, dir) = faixaDoConteudo()
        assertThat((dir - esq).toFloat() / robo.device.displayWidth).isAtLeast(0.8f)
    }

    @Test
    fun homeAMilDpComFonteGrandeCapturaParaConferirOsPaineis() {
        ambiente.aplicar(fonte = 1.0f, larguraDp = 1000)
        robo.reiniciarApp()
        robo.capturar("paineis_1000dp_fonte1x")
        ambiente.aplicar(fonte = 2.0f)
        robo.reiniciarApp()
        robo.capturar("paineis_1000dp_fonte2x")
        assertThat(robo.appEstaVivo()).isTrue()
    }

    companion object {
        /** Enquanto `MainActivity` tiver `widthIn(max = 840.dp)`. Com a onda 5, desligar e revisar. */
        const val TETO_GLOBAL_ATIVO = true
        const val TETO_DP = 840f
        const val MARGEM_ASSIMETRIA_DP = 8f
    }
}
