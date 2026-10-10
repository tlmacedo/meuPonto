package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.ui.unit.IntOffset
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class MotionTest {

    @Test
    fun `atraso escalonado cresce de 40ms em 40ms`() {
        assertThat(MotionTokens.atrasoEscalonado(0)).isEqualTo(0L)
        assertThat(MotionTokens.atrasoEscalonado(3)).isEqualTo(120L)
    }

    @Test
    fun `lista de 500 itens nao anima nem atrasa alem do limite`() {
        assertThat(MotionTokens.escalona(MotionTokens.MAX_ESCALONADOS - 1)).isTrue()
        assertThat(MotionTokens.escalona(MotionTokens.MAX_ESCALONADOS)).isFalse()
        assertThat(MotionTokens.escalona(499)).isFalse()
        assertThat(MotionTokens.atrasoEscalonado(499)).isEqualTo(0L)
    }

    @Test
    fun `indice negativo nao escalona`() {
        assertThat(MotionTokens.escalona(-1)).isFalse()
        assertThat(MotionTokens.atrasoEscalonado(-1)).isEqualTo(0L)
    }

    @Test
    fun `springs tem personalidades distintas`() {
        val rapido = MotionSpecs.rapido<Float>()
        val padrao = MotionSpecs.padrao<Float>()
        val expressivo = MotionSpecs.expressivo<Float>()
        assertThat(rapido.stiffness).isGreaterThan(padrao.stiffness)
        assertThat(padrao.stiffness).isGreaterThan(expressivo.stiffness)
        assertThat(expressivo.dampingRatio).isLessThan(padrao.dampingRatio)
    }

    @Test
    fun `com animacoes desligadas o spec vira snap`() {
        val spec = MotionSpecs.respeitando(true, MotionSpecs.padrao<Float>())
        assertThat(spec).isInstanceOf(SnapSpec::class.java)
    }

    @Test
    fun `com animacoes ligadas o spec e preservado`() {
        val original = MotionSpecs.padrao<Float>()
        val spec = MotionSpecs.respeitando(false, original)
        assertThat(spec).isInstanceOf(SpringSpec::class.java)
        assertThat(spec).isSameInstanceAs(original)
    }

    @Test
    fun `spec de IntOffset carrega o limiar de visibilidade`() {
        val spec = MotionSpecs.padrao<IntOffset>(IntOffset.VisibilityThreshold)
        assertThat(spec.visibilityThreshold).isEqualTo(IntOffset.VisibilityThreshold)
    }

    @Test
    fun `spec padrao sem limiar continua com os mesmos parametros`() {
        val spec = MotionSpecs.padrao<Float>()
        assertThat(spec.visibilityThreshold).isNull()
        assertThat(spec.dampingRatio).isEqualTo(0.85f)
    }
}
