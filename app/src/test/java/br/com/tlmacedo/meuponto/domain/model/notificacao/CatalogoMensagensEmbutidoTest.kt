package br.com.tlmacedo.meuponto.domain.model.notificacao

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CatalogoMensagensEmbutidoTest {

    private val modelos = CatalogoMensagensNotificacao.modelos

    @Test
    fun `sao 144 mensagens com ids unicos no formato tipo_nnn`() {
        assertThat(modelos).hasSize(144)
        assertThat(modelos.map { it.id }).containsNoDuplicates()
        modelos.forEach { assertThat(it.id).matches("[a-z_]+_\\d{3}") }
        assertThat(modelos.first { it.tipo == TipoNotificacaoPonto.ENTRADA_ANTES }.id)
            .isEqualTo("entrada_antes_001")
    }

    @Test
    fun `quarenta mensagens sao engracadas e todas sao de lembrete`() {
        val engracadas = modelos.filter { it.tom == TomMensagem.ENGRACADO }
        assertThat(engracadas).hasSize(40)
        assertThat(engracadas.map { it.severidade }.toSet())
            .containsExactly(SeveridadeNotificacao.LEMBRETE)
    }

    @Test
    fun `avisos alerta e critica sao sempre serios`() {
        val avisos = modelos.filter {
            it.severidade == SeveridadeNotificacao.ALERTA || it.severidade == SeveridadeNotificacao.CRITICA
        }
        assertThat(avisos).isNotEmpty()
        avisos.forEach { assertThat(it.tom).isEqualTo(TomMensagem.SERIO) }
    }

    @Test
    fun `todo tipo tem pelo menos quatro mensagens serias`() {
        TipoNotificacaoPonto.entries.forEach { tipo ->
            val serias = modelos.count { it.tipo == tipo && it.tom == TomMensagem.SERIO }
            assertThat(serias).isAtLeast(4)
        }
    }

    @Test
    fun `tipos de lembrete tem quatro engracadas e quatro serias`() {
        val tiposDeLembrete = modelos.filter { it.severidade == SeveridadeNotificacao.LEMBRETE }
            .map { it.tipo }.toSet()
        assertThat(tiposDeLembrete).hasSize(10)
        tiposDeLembrete.forEach { tipo ->
            assertThat(modelos.count { it.tipo == tipo && it.tom == TomMensagem.ENGRACADO }).isEqualTo(4)
            assertThat(modelos.count { it.tipo == tipo && it.tom == TomMensagem.SERIO }).isEqualTo(4)
        }
    }

    @Test
    fun `todo id engracado existe no catalogo`() {
        assertThat(modelos.map { it.id }).containsAtLeastElementsIn(IdsEngracadosEmbutidos)
    }

    @Test
    fun `tom preferido desconhecido ou nulo vira sarcasticas, o padrao`() {
        assertThat(TomMensagensNotificacao.from(null)).isEqualTo(TomMensagensNotificacao.SARCASTICAS)
        assertThat(TomMensagensNotificacao.from("xyz")).isEqualTo(TomMensagensNotificacao.SARCASTICAS)
        assertThat(TomMensagensNotificacao.from("misturar")).isEqualTo(TomMensagensNotificacao.MISTURAR)
        assertThat(TomMensagem.from("sarcastico")).isEqualTo(TomMensagem.SARCASTICO)
        assertThat(TomMensagensNotificacao.from("serias")).isEqualTo(TomMensagensNotificacao.SERIAS)
        assertThat(TomMensagem.from(" engracado ")).isEqualTo(TomMensagem.ENGRACADO)
        assertThat(TomMensagem.from("outro")).isNull()
    }
}
