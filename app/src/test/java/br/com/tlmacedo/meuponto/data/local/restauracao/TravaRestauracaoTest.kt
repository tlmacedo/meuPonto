package br.com.tlmacedo.meuponto.data.local.restauracao

import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Test

/** Exclusão mútua das restaurações (C-122, spec §10). O uso pelo preparo está em [PreparoRestauracaoTest]. */
class TravaRestauracaoTest {

    private val trava = TravaRestauracao()

    @Test
    fun `a segunda falha na hora, e o estado diz quem esta com a trava`() {
        assertThat(trava.estado.value).isEqualTo(EstadoDaTrava.LIVRE)
        for (primeira in listOf(EstadoDaTrava.LOCAL, EstadoDaTrava.NUVEM)) {
            assertThat(trava.tentarPegar(primeira)).isTrue()
            for (segunda in listOf(EstadoDaTrava.LOCAL, EstadoDaTrava.NUVEM)) assertThat(trava.tentarPegar(segunda)).isFalse()
            assertThat(trava.estado.value).isEqualTo(primeira)
            trava.soltar(primeira)
            assertThat(trava.estado.value).isEqualTo(EstadoDaTrava.LIVRE)
        }
    }

    @Test
    fun `quem nao pegou nao solta`() {
        assertThrows(IllegalStateException::class.java) { trava.soltar(EstadoDaTrava.LOCAL) }
        trava.tentarPegar(EstadoDaTrava.NUVEM)
        assertThrows(IllegalStateException::class.java) { trava.soltar(EstadoDaTrava.LOCAL) }
        assertThat(trava.estado.value).isEqualTo(EstadoDaTrava.NUVEM)
        assertThat(trava.tentarPegar(EstadoDaTrava.LOCAL)).isFalse()
    }
}
