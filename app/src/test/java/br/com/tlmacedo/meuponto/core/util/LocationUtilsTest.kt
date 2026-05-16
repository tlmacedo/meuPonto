package br.com.tlmacedo.meuponto.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class LocationUtilsTest {

    // ── calcularDistancia ──────────────────────────────────────────────────

    @Test
    fun `calcularDistancia deve retornar zero para o mesmo ponto`() {
        val distancia = LocationUtils.calcularDistancia(-3.1190, -60.0217, -3.1190, -60.0217)
        assertEquals(0.0, distancia, 0.001)
    }

    @Test
    fun `calcularDistancia deve retornar distancia aproximada entre Manaus e Sao Paulo`() {
        // Manaus: -3.1190, -60.0217  /  São Paulo: -23.5505, -46.6333
        // Distância real ≈ 2690 km
        val distancia = LocationUtils.calcularDistancia(
            -3.1190, -60.0217,
            -23.5505, -46.6333
        )
        val distanciaKm = distancia / 1_000
        assertTrue("Esperado ~2690km, obtido ${distanciaKm}km", distanciaKm in 2500.0..2900.0)
    }

    @Test
    fun `calcularDistancia deve ser simetrica`() {
        val d1 = LocationUtils.calcularDistancia(-3.0, -60.0, -23.5, -46.6)
        val d2 = LocationUtils.calcularDistancia(-23.5, -46.6, -3.0, -60.0)
        assertEquals(d1, d2, 0.001)
    }

    @Test
    fun `calcularDistancia para pontos proximos deve ser pequena`() {
        // ~111 metros ao deslocar 0.001 grau de latitude
        val distancia = LocationUtils.calcularDistancia(0.0, 0.0, 0.001, 0.0)
        assertTrue("Esperado ~111m, obtido ${distancia}m", distancia in 50.0..200.0)
    }

    // ── formatarCoordenadas ────────────────────────────────────────────────

    @Test
    fun `formatarCoordenadas deve usar 6 casas decimais por padrao`() {
        val resultado = LocationUtils.formatarCoordenadas(-3.119000, -60.021700)
        assertEquals("-3.119000, -60.021700", resultado)
    }

    @Test
    fun `formatarCoordenadas deve respeitar casas decimais customizadas`() {
        val resultado = LocationUtils.formatarCoordenadas(-3.1190, -60.0217, casasDecimais = 2)
        assertEquals("-3.12, -60.02", resultado)
    }

    @Test
    fun `formatarCoordenadas deve formatar coordenadas positivas corretamente`() {
        val resultado = LocationUtils.formatarCoordenadas(51.5074, -0.1278, casasDecimais = 4)
        assertEquals("51.5074, -0.1278", resultado)
    }

    // ── formatarCoordenadasDMS ─────────────────────────────────────────────

    @Test
    fun `formatarCoordenadasDMS deve indicar direcao S para latitude negativa`() {
        val resultado = LocationUtils.formatarCoordenadasDMS(-3.119, -60.022)
        assertTrue("Deve conter S para latitude negativa", resultado.contains("S"))
    }

    @Test
    fun `formatarCoordenadasDMS deve indicar direcao W para longitude negativa`() {
        val resultado = LocationUtils.formatarCoordenadasDMS(-3.119, -60.022)
        assertTrue("Deve conter W para longitude negativa", resultado.contains("W"))
    }

    @Test
    fun `formatarCoordenadasDMS deve indicar N para latitude positiva`() {
        val resultado = LocationUtils.formatarCoordenadasDMS(51.5, -0.1)
        assertTrue("Deve conter N para latitude positiva", resultado.contains("N"))
    }

    @Test
    fun `formatarCoordenadasDMS deve indicar E para longitude positiva`() {
        val resultado = LocationUtils.formatarCoordenadasDMS(35.6, 139.7)
        assertTrue("Deve conter E para longitude positiva", resultado.contains("E"))
    }

    // ── formatarDistancia ──────────────────────────────────────────────────

    @Test
    fun `formatarDistancia deve exibir metros quando abaixo de 1000`() {
        assertEquals("250m", LocationUtils.formatarDistancia(250.0))
    }

    @Test
    fun `formatarDistancia deve exibir 0m para zero`() {
        assertEquals("0m", LocationUtils.formatarDistancia(0.0))
    }

    @Test
    fun `formatarDistancia deve exibir km quando igual ou acima de 1000`() {
        assertEquals("1.0km", LocationUtils.formatarDistancia(1_000.0))
        assertEquals("1.5km", LocationUtils.formatarDistancia(1_500.0))
        assertEquals("10.0km", LocationUtils.formatarDistancia(10_000.0))
    }

    @Test
    fun `formatarDistancia deve exibir 999m para 999 metros`() {
        assertEquals("999m", LocationUtils.formatarDistancia(999.0))
    }

    // ── coordenadasValidas ─────────────────────────────────────────────────

    @Test
    fun `coordenadasValidas deve retornar true para coordenadas validas`() {
        assertTrue(LocationUtils.coordenadasValidas(-3.1190, -60.0217))
        assertTrue(LocationUtils.coordenadasValidas(0.0, 0.0))
        assertTrue(LocationUtils.coordenadasValidas(90.0, 180.0))
        assertTrue(LocationUtils.coordenadasValidas(-90.0, -180.0))
    }

    @Test
    fun `coordenadasValidas deve retornar false para null`() {
        assertFalse(LocationUtils.coordenadasValidas(null, -60.0))
        assertFalse(LocationUtils.coordenadasValidas(-3.0, null))
        assertFalse(LocationUtils.coordenadasValidas(null, null))
    }

    @Test
    fun `coordenadasValidas deve retornar false para latitude fora do range`() {
        assertFalse(LocationUtils.coordenadasValidas(91.0, 0.0))
        assertFalse(LocationUtils.coordenadasValidas(-91.0, 0.0))
    }

    @Test
    fun `coordenadasValidas deve retornar false para longitude fora do range`() {
        assertFalse(LocationUtils.coordenadasValidas(0.0, 181.0))
        assertFalse(LocationUtils.coordenadasValidas(0.0, -181.0))
    }
}
