package br.com.tlmacedo.meuponto.data.notificacao

import br.com.tlmacedo.meuponto.domain.model.notificacao.AcaoNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.ModeloMensagemNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.SeveridadeNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoPonto
import br.com.tlmacedo.meuponto.domain.model.notificacao.TomMensagem
import br.com.tlmacedo.meuponto.domain.model.notificacao.TomMensagensNotificacao
import br.com.tlmacedo.meuponto.domain.repository.ResultadoSincronizacao
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class CatalogoMensagensRemotoTest {

    @get:Rule
    val pasta = TemporaryFolder()

    private class FetcherFalso(var resposta: RespostaCatalogo) : CatalogoHttpFetcher {
        var chamadas = 0
        var ultimoEtag: String? = null
        override fun buscar(url: String, etag: String?): RespostaCatalogo {
            chamadas++
            ultimoEtag = etag
            return resposta
        }
    }

    private val embutida = ModeloMensagemNotificacao(
        tipo = TipoNotificacaoPonto.ENTRADA_ANTES, titulo = "embutida", corpo = "reserva",
        severidade = SeveridadeNotificacao.LEMBRETE, acaoPrincipal = AcaoNotificacao.REGISTRAR_ENTRADA,
        id = "entrada_antes_001", tom = TomMensagem.SERIO
    )

    private fun json(vararg titulos: String, tom: String = "SERIO", extras: String = "") =
        """{"schemaVersion":1,"items":[${
            titulos.mapIndexed { i, t ->
                """{"id":"r_$i","tipo":"ENTRADA_ANTES","tom":"$tom","severidade":"LEMBRETE","titulo":"$t",
                   "corpo":"corpo","acaoPrincipal":"REGISTRAR_ENTRADA"$extras}"""
            }.joinToString(",")
        }]}"""

    private var agoraMs = 1_000_000_000_000L
    private val relogio = object : Clock() {
        override fun getZone() = ZoneOffset.UTC
        override fun withZone(zone: java.time.ZoneId?) = this
        override fun instant(): Instant = Instant.ofEpochMilli(agoraMs)
    }

    private fun criar(
        fetcher: CatalogoHttpFetcher,
        url: String = "https://exemplo.test/mensagens.json",
        versionCode: Int = 38
    ) = CatalogoMensagensRemoto(
        diretorio = File(pasta.root, "notificacoes"),
        fetcher = fetcher,
        manifestUrl = url,
        versionCode = versionCode,
        relogio = relogio,
        embutidas = { if (it == TipoNotificacaoPonto.ENTRADA_ANTES) listOf(embutida) else emptyList() }
    )

    private fun titulos(c: CatalogoMensagensRemoto, tom: TomMensagensNotificacao = TomMensagensNotificacao.MISTURAR) =
        c.candidatas(TipoNotificacaoPonto.ENTRADA_ANTES, tom).map { it.titulo }

    @Test
    fun `sem cache usa a reserva embutida`() {
        val c = criar(FetcherFalso(RespostaCatalogo.Falha("x")))
        assertThat(titulos(c)).containsExactly("embutida")
    }

    @Test
    fun `sincronizacao baixa valida grava e passa a usar as remotas`() = runTest {
        val fetcher = FetcherFalso(RespostaCatalogo.Corpo(json("Nova A", "Nova B"), "\"v1\""))
        val c = criar(fetcher)
        assertThat(c.sincronizar()).isEqualTo(ResultadoSincronizacao.ATUALIZADO)
        assertThat(titulos(c)).containsExactly("Nova A", "Nova B")
        assertThat(File(pasta.root, "notificacoes/mensagens.json").exists()).isTrue()
    }

    @Test
    fun `um novo processo carrega o cache gravado`() = runTest {
        criar(FetcherFalso(RespostaCatalogo.Corpo(json("Persistida"), "\"v1\""))).sincronizar()
        val outro = criar(FetcherFalso(RespostaCatalogo.Falha("offline")))
        assertThat(titulos(outro)).containsExactly("Persistida")
    }

    @Test
    fun `cache fresco nao busca de novo mas forcar busca com o etag`() = runTest {
        val fetcher = FetcherFalso(RespostaCatalogo.Corpo(json("A"), "\"v1\""))
        val c = criar(fetcher)
        c.sincronizar()
        assertThat(c.sincronizar()).isEqualTo(ResultadoSincronizacao.FRESCO)
        assertThat(fetcher.chamadas).isEqualTo(1)

        fetcher.resposta = RespostaCatalogo.NaoModificado
        assertThat(c.sincronizar(forcar = true)).isEqualTo(ResultadoSincronizacao.NAO_MODIFICADO)
        assertThat(fetcher.chamadas).isEqualTo(2)
        assertThat(fetcher.ultimoEtag).isEqualTo("\"v1\"")
        assertThat(titulos(c)).containsExactly("A")
    }

    @Test
    fun `cache com mais de seis horas e sincronizado de novo`() = runTest {
        val fetcher = FetcherFalso(RespostaCatalogo.Corpo(json("A"), null))
        val c = criar(fetcher)
        c.sincronizar()
        agoraMs += 6 * 60 * 60 * 1000L + 1
        fetcher.resposta = RespostaCatalogo.Corpo(json("B"), null)
        assertThat(c.sincronizar()).isEqualTo(ResultadoSincronizacao.ATUALIZADO)
        assertThat(titulos(c)).containsExactly("B")
    }

    @Test
    fun `nova publicacao altera uma mensagem e desativa outra nas notificacoes seguintes`() = runTest {
        val fetcher = FetcherFalso(RespostaCatalogo.Corpo(json("Original", "Sera desativada"), "\"v1\""))
        val c = criar(fetcher)
        c.sincronizar()
        assertThat(titulos(c)).containsExactly("Original", "Sera desativada")

        fun item(id: String, titulo: String, extras: String) =
            """{"id":"$id","tipo":"ENTRADA_ANTES","tom":"SERIO","severidade":"LEMBRETE","titulo":"$titulo",
               "corpo":"corpo","acaoPrincipal":"REGISTRAR_ENTRADA"$extras}"""
        agoraMs += 6 * 60 * 60 * 1000L + 1
        fetcher.resposta = RespostaCatalogo.Corpo(
            """{"schemaVersion":1,"items":[${item("r_0", "Editada", ",\"version\":2")},${item("r_1", "Sera desativada", ",\"active\":false")}]}""",
            "\"v2\""
        )

        assertThat(c.sincronizar()).isEqualTo(ResultadoSincronizacao.ATUALIZADO)
        assertThat(titulos(c)).containsExactly("Editada")
    }

    @Test
    fun `resposta invalida ou falha mantem o ultimo cache bom`() = runTest {
        val fetcher = FetcherFalso(RespostaCatalogo.Corpo(json("Boa"), "\"v1\""))
        val c = criar(fetcher)
        c.sincronizar()

        fetcher.resposta = RespostaCatalogo.Corpo("{ não é json", "\"v2\"")
        assertThat(c.sincronizar(forcar = true)).isEqualTo(ResultadoSincronizacao.FALHA)
        fetcher.resposta = RespostaCatalogo.Falha("HTTP 500")
        assertThat(c.sincronizar(forcar = true)).isEqualTo(ResultadoSincronizacao.FALHA)
        fetcher.resposta = RespostaCatalogo.Corpo("""{"schemaVersion":9,"items":[]}""", null)
        assertThat(c.sincronizar(forcar = true)).isEqualTo(ResultadoSincronizacao.FALHA)

        assertThat(titulos(c)).containsExactly("Boa")
        assertThat(titulos(criar(FetcherFalso(RespostaCatalogo.Falha("x"))))).containsExactly("Boa")
    }

    @Test
    fun `cache corrompido em disco e ignorado e cai na reserva`() {
        val dir = File(pasta.root, "notificacoes").apply { mkdirs() }
        File(dir, "mensagens.json").writeText("lixo{{{")
        assertThat(titulos(criar(FetcherFalso(RespostaCatalogo.Falha("x"))))).containsExactly("embutida")
    }

    @Test
    fun `url em branco ou sem https desativa e nao chama a rede`() = runTest {
        val fetcher = FetcherFalso(RespostaCatalogo.Corpo(json("A"), null))
        assertThat(criar(fetcher, url = "").sincronizar()).isEqualTo(ResultadoSincronizacao.DESATIVADO)
        assertThat(criar(fetcher, url = "http://inseguro.test/m.json").sincronizar())
            .isEqualTo(ResultadoSincronizacao.DESATIVADO)
        assertThat(fetcher.chamadas).isEqualTo(0)
    }

    @Test
    fun `url vazia ignora e apaga o cache remoto existente`() = runTest {
        criar(FetcherFalso(RespostaCatalogo.Corpo(json("Antiga"), "\"v1\""))).sincronizar()
        val desligado = criar(FetcherFalso(RespostaCatalogo.Falha("x")), url = "")
        assertThat(titulos(desligado)).containsExactly("embutida")
        desligado.sincronizar()
        assertThat(File(pasta.root, "notificacoes/mensagens.json").exists()).isFalse()
    }

    @Test
    fun `todas as remotas indisponiveis por versao ou inatividade caem na reserva sem erro`() = runTest {
        val fetcher = FetcherFalso(RespostaCatalogo.Corpo(json("Futura", extras = ""","minAppVersionCode":99"""), null))
        val c = criar(fetcher, versionCode = 38)
        c.sincronizar()
        assertThat(titulos(c)).containsExactly("embutida")
    }

    @Test
    fun `preferencia serias com remotas so engracadas cai na reserva seria`() = runTest {
        val fetcher = FetcherFalso(RespostaCatalogo.Corpo(json("Piada", tom = "ENGRACADO"), null))
        val c = criar(fetcher)
        c.sincronizar()
        assertThat(titulos(c, TomMensagensNotificacao.SERIAS)).containsExactly("embutida")
        assertThat(titulos(c, TomMensagensNotificacao.MISTURAR)).containsExactly("Piada")
    }

    @Test
    fun `tipo que a reserva nao tem devolve vazio apenas no teste e nunca lanca`() {
        val c = criar(FetcherFalso(RespostaCatalogo.Falha("x")))
        assertThat(c.candidatas(TipoNotificacaoPonto.SALDO_POSITIVO, TomMensagensNotificacao.MISTURAR)).isEmpty()
    }

    @Test
    fun `cache corrompido em disco e curado pela proxima sincronizacao sem enviar etag`() = runTest {
        criar(FetcherFalso(RespostaCatalogo.Corpo(json("Antiga"), "\"v1\""))).sincronizar()
        val arquivo = File(pasta.root, "notificacoes/mensagens.json")
        arquivo.writeText("lixo{{{")

        val fetcher = object : CatalogoHttpFetcher {
            var ultimoEtag: String? = "nunca chamado"
            override fun buscar(url: String, etag: String?): RespostaCatalogo {
                ultimoEtag = etag
                return if (etag != null) RespostaCatalogo.NaoModificado
                else RespostaCatalogo.Corpo(json("Curada"), "\"v2\"")
            }
        }
        val c = criar(fetcher)
        assertThat(c.sincronizar()).isEqualTo(ResultadoSincronizacao.ATUALIZADO)
        assertThat(fetcher.ultimoEtag).isNull()
        assertThat(titulos(c)).containsExactly("Curada")
        assertThat(CatalogoMensagensParser.parse(arquivo.readText())).isInstanceOf(ResultadoParse.Ok::class.java)
    }

    @Test
    fun `cache corrompido dentro da janela de seis horas nao e considerado fresco`() = runTest {
        criar(FetcherFalso(RespostaCatalogo.Corpo(json("Antiga"), null))).sincronizar()
        File(pasta.root, "notificacoes/mensagens.json").writeText("lixo{{{")

        val fetcher = FetcherFalso(RespostaCatalogo.Falha("offline"))
        assertThat(criar(fetcher).sincronizar()).isEqualTo(ResultadoSincronizacao.FALHA)
        assertThat(fetcher.chamadas).isEqualTo(1)
    }
}
