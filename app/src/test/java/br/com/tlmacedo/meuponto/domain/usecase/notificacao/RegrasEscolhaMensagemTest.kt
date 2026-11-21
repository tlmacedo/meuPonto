package br.com.tlmacedo.meuponto.domain.usecase.notificacao

import br.com.tlmacedo.meuponto.domain.model.notificacao.AcaoNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.ModeloMensagemNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.SeveridadeNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoPonto
import br.com.tlmacedo.meuponto.domain.model.notificacao.TomMensagem
import br.com.tlmacedo.meuponto.domain.model.notificacao.TomMensagensNotificacao
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import kotlin.random.Random

class RegrasEscolhaMensagemTest {

    private fun msg(id: String, tom: TomMensagem = TomMensagem.SERIO, peso: Int = 1) =
        ModeloMensagemNotificacao(
            tipo = TipoNotificacaoPonto.ENTRADA_ANTES, titulo = "t $id", corpo = "c $id",
            severidade = SeveridadeNotificacao.LEMBRETE, acaoPrincipal = AcaoNotificacao.REGISTRAR_ENTRADA,
            id = id, tom = tom, peso = peso
        )

    private val embutidas = listOf(msg("e1"), msg("e2", TomMensagem.ENGRACADO))

    @Test
    fun `misturar mantem todas com os pesos originais`() {
        val remotas = listOf(msg("r1", peso = 3), msg("r2", TomMensagem.ENGRACADO, peso = 2))
        val r = RegrasEscolhaMensagem.candidatas(remotas, embutidas, TomMensagensNotificacao.MISTURAR)
        assertThat(r.map { it.id to it.peso }).containsExactly("r1" to 3, "r2" to 2)
    }

    @Test
    fun `serias mantem so as serias`() {
        val remotas = listOf(msg("r1"), msg("r2", TomMensagem.ENGRACADO))
        val r = RegrasEscolhaMensagem.candidatas(remotas, embutidas, TomMensagensNotificacao.SERIAS)
        assertThat(r.map { it.id }).containsExactly("r1")
    }

    @Test
    fun `engracadas multiplica por quatro o peso das engracadas e mantem as serias`() {
        val remotas = listOf(msg("r1", peso = 2), msg("r2", TomMensagem.ENGRACADO, peso = 2))
        val r = RegrasEscolhaMensagem.candidatas(remotas, embutidas, TomMensagensNotificacao.ENGRACADAS)
        assertThat(r.associate { it.id to it.peso }).containsExactly("r1", 2, "r2", 8)
    }

    @Test
    fun `sarcasticas multiplica por quatro so o peso das sarcasticas`() {
        val remotas = listOf(
            msg("r1", peso = 2), msg("r2", TomMensagem.ENGRACADO, peso = 2), msg("r3", TomMensagem.SARCASTICO, peso = 2)
        )
        val r = RegrasEscolhaMensagem.candidatas(remotas, embutidas, TomMensagensNotificacao.SARCASTICAS)
        assertThat(r.associate { it.id to it.peso }).containsExactly("r1", 2, "r2", 2, "r3", 8)
    }

    @Test
    fun `serias exclui sarcasticas`() {
        val remotas = listOf(msg("r1"), msg("r3", TomMensagem.SARCASTICO))
        val r = RegrasEscolhaMensagem.candidatas(remotas, embutidas, TomMensagensNotificacao.SERIAS)
        assertThat(r.map { it.id }).containsExactly("r1")
    }

    @Test
    fun `sem remotas usa a reserva embutida com o mesmo criterio de tom`() {
        val r = RegrasEscolhaMensagem.candidatas(emptyList(), embutidas, TomMensagensNotificacao.SERIAS)
        assertThat(r.map { it.id }).containsExactly("e1")
    }

    @Test
    fun `serias com remotas so engracadas cai na reserva embutida seria`() {
        val remotas = listOf(msg("r1", TomMensagem.ENGRACADO))
        val r = RegrasEscolhaMensagem.candidatas(remotas, embutidas, TomMensagensNotificacao.SERIAS)
        assertThat(r.map { it.id }).containsExactly("e1")
    }

    @Test
    fun `se nem a reserva atende ao tom devolve todas as embutidas`() {
        val soEngracadas = listOf(msg("e9", TomMensagem.ENGRACADO))
        val r = RegrasEscolhaMensagem.candidatas(emptyList(), soEngracadas, TomMensagensNotificacao.SERIAS)
        assertThat(r.map { it.id }).containsExactly("e9")
    }

    @Test
    fun `escolha estavel nao depende da ordem da lista e repete para a mesma chave`() {
        val lista = listOf(msg("a"), msg("b"), msg("c"), msg("d"))
        val primeira = RegrasEscolhaMensagem.escolherEstavel(lista, "2026-05-05|ENTRADA_ANTES|-10")
        val embaralhada = RegrasEscolhaMensagem.escolherEstavel(lista.reversed(), "2026-05-05|ENTRADA_ANTES|-10")
        assertThat(embaralhada.id).isEqualTo(primeira.id)
        assertThat(RegrasEscolhaMensagem.escolherEstavel(lista, "2026-05-05|ENTRADA_ANTES|-10").id)
            .isEqualTo(primeira.id)
    }

    @Test
    fun `chave com hashcode negativo ou minimo nao quebra`() {
        val lista = listOf(msg("a"), msg("b"))
        val negativa = "polygenelubricants"   // hashCode == Int.MIN_VALUE
        assertThat(negativa.hashCode()).isEqualTo(Int.MIN_VALUE)
        assertThat(RegrasEscolhaMensagem.escolherEstavel(lista, negativa).id).isIn(listOf("a", "b"))
    }

    @Test
    fun `sorteio respeita o peso`() {
        val lista = listOf(msg("raro", peso = 1), msg("comum", peso = 99))
        val random = Random(42)
        val sorteados = List(2000) { RegrasEscolhaMensagem.escolherAleatoria(lista, random).id }
        val comuns = sorteados.count { it == "comum" }
        assertThat(comuns).isGreaterThan(1900)
        assertThat(sorteados).contains("raro")
    }

    @Test
    fun `sorteio com semente e reproduzivel`() {
        val lista = listOf(msg("a"), msg("b"), msg("c"))
        assertThat(RegrasEscolhaMensagem.escolherAleatoria(lista, Random(7)).id)
            .isEqualTo(RegrasEscolhaMensagem.escolherAleatoria(lista, Random(7)).id)
    }
}
