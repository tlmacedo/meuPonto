package br.com.tlmacedo.meuponto.domain.usecase.privacidade

import br.com.tlmacedo.meuponto.domain.model.privacidade.ConfiguracaoBloqueio
import br.com.tlmacedo.meuponto.domain.model.privacidade.TempoParaBloquear
import br.com.tlmacedo.meuponto.domain.model.privacidade.TempoParaBloquear.IMEDIATAMENTE
import br.com.tlmacedo.meuponto.domain.model.privacidade.TempoParaBloquear.QUINZE_MINUTOS
import br.com.tlmacedo.meuponto.domain.model.privacidade.TempoParaBloquear.UM_MINUTO
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** Tabela 4.2 da spec da C-100: quando o app fica bloqueado. */
class PoliticaDeBloqueioTest {

    private fun config(
        biometria: Boolean = true,
        automatico: Boolean = true,
        tempo: TempoParaBloquear = UM_MINUTO,
    ) = ConfiguracaoBloqueio(biometria, automatico, tempo)

    /** Volta [fora] milissegundos depois de ter saído. */
    private fun voltar(
        config: ConfiguracaoBloqueio,
        fora: Long,
        esperandoResultado: Boolean = false,
    ) = PoliticaDeBloqueio.bloquearAoVoltar(config, 10_000L, 10_000L + fora, esperandoResultado)

    @Test
    fun `opcoes de tempo e padrao`() {
        assertThat(TempoParaBloquear.entries.map { it.millis })
            .containsExactly(0L, 60_000L, 300_000L, 900_000L).inOrder()
        assertThat(TempoParaBloquear.PADRAO).isEqualTo(UM_MINUTO)
        assertThat(ConfiguracaoBloqueio())
            .isEqualTo(ConfiguracaoBloqueio(biometria = false, automatico = false, tempo = UM_MINUTO))
    }

    @Test
    fun `processo novo bloqueia so com a biometria ligada`() {
        assertThat(PoliticaDeBloqueio.bloquearAoAbrirProcesso(config(automatico = false))).isTrue()
        assertThat(PoliticaDeBloqueio.bloquearAoAbrirProcesso(config())).isTrue()
        assertThat(PoliticaDeBloqueio.bloquearAoAbrirProcesso(config(biometria = false))).isFalse()
    }

    @Test
    fun `biometria desligada nunca bloqueia`() {
        val desligada = config(biometria = false, tempo = IMEDIATAMENTE)
        assertThat(voltar(desligada, 3_600_000)).isFalse()
        assertThat(PoliticaDeBloqueio.bloquearAoVoltar(desligada, null, 5, false)).isFalse()
    }

    @Test
    fun `automatico desligado nunca bloqueia ao voltar`() {
        val desligado = config(automatico = false, tempo = IMEDIATAMENTE)
        assertThat(voltar(desligado, 3_600_000)).isFalse()
        assertThat(PoliticaDeBloqueio.bloquearAoVoltar(desligado, null, 5, false)).isFalse()
    }

    @Test
    fun `imediatamente bloqueia com zero milissegundos`() {
        assertThat(voltar(config(tempo = IMEDIATAMENTE), 0)).isTrue()
    }

    @Test
    fun `um minuto bloqueia so a partir de 60000 ms`() {
        assertThat(voltar(config(), 59_999)).isFalse()
        assertThat(voltar(config(), 60_000)).isTrue()
    }

    @Test
    fun `saida esperando resultado tolera ate cinco minutos`() {
        val imediato = config(tempo = IMEDIATAMENTE)
        assertThat(voltar(imediato, 299_999, esperandoResultado = true)).isFalse()
        assertThat(voltar(imediato, 300_000, esperandoResultado = true)).isTrue()
    }

    @Test
    fun `passada a tolerancia vale o tempo escolhido`() {
        val quinze = config(tempo = QUINZE_MINUTOS)
        assertThat(voltar(quinze, 360_000, esperandoResultado = true)).isFalse()
        assertThat(voltar(quinze, 900_000, esperandoResultado = true)).isTrue()
    }

    @Test
    fun `instante de saida ausente bloqueia`() {
        assertThat(PoliticaDeBloqueio.bloquearAoVoltar(config(), null, 10_000, false)).isTrue()
        assertThat(PoliticaDeBloqueio.bloquearAoVoltar(config(), null, 10_000, true)).isTrue()
    }

    @Test
    fun `relogio que andou para tras bloqueia`() {
        assertThat(voltar(config(), -1)).isTrue()
        assertThat(voltar(config(), -1, esperandoResultado = true)).isTrue()
    }
}
