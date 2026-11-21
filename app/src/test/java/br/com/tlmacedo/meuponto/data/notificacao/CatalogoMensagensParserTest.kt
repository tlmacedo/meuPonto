package br.com.tlmacedo.meuponto.data.notificacao

import br.com.tlmacedo.meuponto.domain.model.notificacao.AcaoNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.SeveridadeNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoPonto
import br.com.tlmacedo.meuponto.domain.model.notificacao.TomMensagem
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Instant

class CatalogoMensagensParserTest {

    private fun item(
        id: String = "entrada_antes_001",
        tipo: String = "ENTRADA_ANTES",
        tom: String = "SERIO",
        severidade: String = "LEMBRETE",
        titulo: String = "Bom dia, {nome}",
        corpo: String = "Entrada às {horarioEntrada}.",
        extras: String = ""
    ) = """{"id":"$id","tipo":"$tipo","tom":"$tom","severidade":"$severidade",
        "titulo":"$titulo","corpo":"$corpo","acaoPrincipal":"REGISTRAR_ENTRADA"$extras}"""

    private fun catalogo(vararg itens: String, schema: String = "1") =
        """{"schemaVersion":$schema,"updatedAt":"2026-10-11T12:00:00Z","items":[${itens.joinToString(",")}]}"""

    private fun ok(json: String) = (CatalogoMensagensParser.parse(json) as ResultadoParse.Ok).catalogo

    @Test
    fun `item valido usa os padroes de peso ativo e versao`() {
        val c = ok(catalogo(item()))
        assertThat(c.mensagens).hasSize(1)
        val m = c.mensagens.single()
        assertThat(m.modelo.id).isEqualTo("entrada_antes_001")
        assertThat(m.modelo.tipo).isEqualTo(TipoNotificacaoPonto.ENTRADA_ANTES)
        assertThat(m.modelo.tom).isEqualTo(TomMensagem.SERIO)
        assertThat(m.modelo.severidade).isEqualTo(SeveridadeNotificacao.LEMBRETE)
        assertThat(m.modelo.acaoPrincipal).isEqualTo(AcaoNotificacao.REGISTRAR_ENTRADA)
        assertThat(m.modelo.acaoSecundaria).isNull()
        assertThat(m.modelo.peso).isEqualTo(1)
        assertThat(m.active).isTrue()
        assertThat(m.version).isEqualTo(1)
        assertThat(c.descartadas).isEmpty()
    }

    @Test
    fun `item invalido e descartado sem afetar os outros`() {
        val c = ok(
            catalogo(
                item(id = "ok_001"),
                item(id = "ruim_tipo", tipo = "TIPO_QUE_NAO_EXISTE"),
                item(id = "ruim_tom", tom = "TRISTE"),
                item(id = "ruim_var", titulo = "Oi {desconhecida}"),
                item(id = "ruim_chave", corpo = "texto { solto"),
                item(id = "vazio", titulo = "   "),
                item(id = "ok_002")
            )
        )
        assertThat(c.mensagens.map { it.modelo.id }).containsExactly("ok_001", "ok_002")
        assertThat(c.descartadas).hasSize(5)
    }

    @Test
    fun `aviso alerta ou critica aceita qualquer tom`() {
        val c = ok(
            catalogo(
                item(id = "a1", severidade = "ALERTA", tom = "ENGRACADO"),
                item(id = "a2", severidade = "CRITICA", tom = "ENGRACADO"),
                item(id = "a3", severidade = "ALERTA", tom = "SERIO"),
                item(id = "a4", severidade = "CRITICA", tom = "SARCASTICO"),
                item(id = "l1", severidade = "LEMBRETE", tom = "SARCASTICO")
            )
        )
        assertThat(c.mensagens.map { it.modelo.id }).containsExactly("a1", "a2", "a3", "a4", "l1")
    }

    @Test
    fun `limites de tamanho de titulo e corpo`() {
        val c = ok(
            catalogo(
                item(id = "t_ok", titulo = "x".repeat(80)),
                item(id = "t_longo", titulo = "x".repeat(81)),
                item(id = "c_ok", corpo = "y".repeat(300)),
                item(id = "c_longo", corpo = "y".repeat(301))
            )
        )
        assertThat(c.mensagens.map { it.modelo.id }).containsExactly("t_ok", "c_ok")
    }

    @Test
    fun `peso fora de 1 a 100 e id invalido descartam o item`() {
        val c = ok(
            catalogo(
                item(id = "p_ok", extras = ""","peso":100"""),
                item(id = "p_zero", extras = ""","peso":0"""),
                item(id = "p_alto", extras = ""","peso":101"""),
                item(id = "id com espaco"),
                item(id = "")
            )
        )
        assertThat(c.mensagens.map { it.modelo.id }).containsExactly("p_ok")
        assertThat(c.mensagens.single().modelo.peso).isEqualTo(100)
    }

    @Test
    fun `ids duplicados mantem a maior versao`() {
        val c = ok(
            catalogo(
                item(id = "dup", titulo = "antiga", extras = ""","version":1"""),
                item(id = "dup", titulo = "nova", extras = ""","version":3"""),
                item(id = "dup", titulo = "meio", extras = ""","version":2""")
            )
        )
        assertThat(c.mensagens).hasSize(1)
        assertThat(c.mensagens.single().modelo.titulo).isEqualTo("nova")
    }

    @Test
    fun `acao secundaria invalida descarta o item mas ausente e aceita`() {
        val c = ok(
            catalogo(
                item(id = "s_ok", extras = ""","acaoSecundaria":"ADIAR_LEMBRETE""""),
                item(id = "s_ruim", extras = ""","acaoSecundaria":"VOAR""""),
                item(id = "s_nula", extras = ""","acaoSecundaria":null""")
            )
        )
        assertThat(c.mensagens.map { it.modelo.id }).containsExactly("s_ok", "s_nula")
    }

    @Test
    fun `janela de datas e versao do app respeitam as bordas`() {
        val c = ok(
            catalogo(
                item(
                    id = "janela",
                    extras = ""","startsAt":"2026-12-01T00:00:00Z","endsAt":"2026-12-31T00:00:00Z","minAppVersionCode":38,"maxAppVersionCode":40"""
                )
            )
        )
        val m = c.mensagens.single()
        val inicio = Instant.parse("2026-12-01T00:00:00Z")
        val fim = Instant.parse("2026-12-31T00:00:00Z")
        assertThat(m.disponivel(inicio.minusSeconds(1), 38)).isFalse()
        assertThat(m.disponivel(inicio, 38)).isTrue()          // começa inclusive
        assertThat(m.disponivel(fim.minusSeconds(1), 40)).isTrue()
        assertThat(m.disponivel(fim, 40)).isFalse()            // termina exclusive
        assertThat(m.disponivel(inicio, 37)).isFalse()         // versão mínima
        assertThat(m.disponivel(inicio, 41)).isFalse()         // versão máxima
    }

    @Test
    fun `item inativo nao fica disponivel e data invalida descarta`() {
        val c = ok(
            catalogo(
                item(id = "inativo", extras = ""","active":false"""),
                item(id = "data_ruim", extras = ""","startsAt":"ontem"""")
            )
        )
        assertThat(c.mensagens.map { it.modelo.id }).containsExactly("inativo")
        assertThat(c.mensagens.single().disponivel(Instant.now(), 1)).isFalse()
    }

    @Test
    fun `arquivo rejeitado quando schema futuro json invalido sem items ou grande demais`() {
        assertThat(CatalogoMensagensParser.parse(catalogo(item(), schema = "2")))
            .isInstanceOf(ResultadoParse.Rejeitado::class.java)
        assertThat(CatalogoMensagensParser.parse("{ não é json"))
            .isInstanceOf(ResultadoParse.Rejeitado::class.java)
        assertThat(CatalogoMensagensParser.parse("[]"))
            .isInstanceOf(ResultadoParse.Rejeitado::class.java)
        assertThat(CatalogoMensagensParser.parse("""{"schemaVersion":1}"""))
            .isInstanceOf(ResultadoParse.Rejeitado::class.java)
        val gigante = catalogo(item(titulo = "x".repeat(CatalogoMensagensParser.TAMANHO_MAXIMO_BYTES)))
        assertThat(CatalogoMensagensParser.parse(gigante))
            .isInstanceOf(ResultadoParse.Rejeitado::class.java)
    }

    @Test
    fun `items vazio e valido e campos desconhecidos sao ignorados`() {
        assertThat(ok(catalogo()).mensagens).isEmpty()
        val c = ok(catalogo(item(extras = ""","campoNovoFuturo":{"a":1}""")))
        assertThat(c.mensagens).hasSize(1)
    }

    @Test
    fun `as 16 variaveis conhecidas sao aceitas`() {
        val todas = CatalogoMensagensParser.VARIAVEIS_CONHECIDAS.joinToString(" ") { "{$it}" }
        assertThat(CatalogoMensagensParser.VARIAVEIS_CONHECIDAS).hasSize(16)
        val c = ok(catalogo(item(corpo = todas.take(300))))
        assertThat(c.mensagens).hasSize(1)
    }

    @Test
    fun `schemaVersion presente e invalido rejeita o arquivo e ausente e aceito`() {
        listOf("\"2\"", "2.5", "0", "-1", "true").forEach { valor ->
            assertThat(CatalogoMensagensParser.parse(catalogo(item(), schema = valor)))
                .isInstanceOf(ResultadoParse.Rejeitado::class.java)
        }
        val semSchema = """{"items":[${item()}]}"""
        assertThat(ok(semSchema).mensagens).hasSize(1)
        assertThat(ok(semSchema).schemaVersion).isEqualTo(1)
    }

    @Test
    fun `parse nunca lanca com numeros absurdos ou aninhamento profundo`() {
        listOf("1e99999999999", "NaN").forEach { valor ->
            assertThat(CatalogoMensagensParser.parse(catalogo(item(), schema = valor)))
                .isInstanceOf(ResultadoParse.Rejeitado::class.java)
        }
        val fundo = "[".repeat(100_000)
        assertThat(CatalogoMensagensParser.parse(fundo))
            .isInstanceOf(ResultadoParse.Rejeitado::class.java)
    }

    @Test
    fun `peso nao inteiro ou de tipo errado descarta apenas o item`() {
        val c = ok(
            catalogo(
                item(id = "p_ok"),
                item(id = "p_frac", extras = ""","peso":1.5"""),
                item(id = "p_texto", extras = ""","peso":"5""""),
                item(id = "p_bool", extras = ""","peso":true""")
            )
        )
        assertThat(c.mensagens.map { it.modelo.id }).containsExactly("p_ok")
    }
}
