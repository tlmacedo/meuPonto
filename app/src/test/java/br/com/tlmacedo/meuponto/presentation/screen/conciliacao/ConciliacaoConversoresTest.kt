package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.presentation.screen.home.recursosDeArquivo
import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.MovimentoConciliacaoDesconhecidoException
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.TextoConciliacao
import br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Locale

/** Conversão do texto digitado (extrato e decisões) em eventos/decisões: bordas do formato HH:mm. */
class ConciliacaoConversoresTest {
    private val data = LocalDate.of(2026, 10, 15)
    private val agora = LocalDateTime.of(2026, 12, 1, 8, 0)

    private val recursos = recursosDeArquivo()

    private fun extrato(vararg f: EventoExtratoForm) = converterEventosDoExtrato(f.toList(), 1L, data, agora, recursos)
    private fun linha(credito: String = "", debito: String = "", saldo: String = "", status: String = "OK") =
        EventoExtratoForm(codigo = "1", descricao = "d", credito = credito, debito = debito, saldoOficial = saldo, status = status)

    private fun invalido(r: ConversaoExtrato) = (r as ConversaoExtrato.Invalido).mensagem
    private fun validos(r: ConversaoExtrato) = (r as ConversaoExtrato.Valido).eventos

    @Test fun `24 00 e aceito e 24 01 e recusado no credito e no debito`() {
        assertEquals(1440, validos(extrato(linha(credito = "24:00"))).single().minutosCredito)
        assertEquals(1440, validos(extrato(linha(debito = "24:00"))).single().minutosDebito)
        assertTrue(invalido(extrato(linha(credito = "24:01"))).contains("24:00"))
        assertTrue(invalido(extrato(linha(debito = "24:01"))).contains("24:00"))
    }

    @Test fun `espacos nas pontas sao aceitos`() {
        assertEquals(60, validos(extrato(linha(credito = " 1:00 "))).single().minutosCredito)
        assertEquals(60, TextoMinutos.analisar("  1:00  "))
    }

    @Test fun `1000 horas e recusado e menos zero zero e recusado onde nao ha sinal`() {
        assertNull(TextoMinutos.analisar("1000:00"))
        assertTrue(invalido(extrato(linha(credito = "1000:00"))).contains("crédito inválido"))
        assertNull(TextoMinutos.analisar("-0:00"))
        assertTrue(invalido(extrato(linha(debito = "-0:00"))).contains("débito inválido"))
        assertEquals(0, TextoMinutos.analisar("-0:00", permitirNegativo = true)) // saldo oficial aceita o sinal
        assertEquals(0, validos(extrato(linha(saldo = "-0:00"))).single().saldoOficialMin)
    }

    @Test fun `linha sem credito debito e saldo e recusada`() {
        assertEquals("Evento 1: informe crédito, débito ou saldo oficial.", invalido(extrato(linha())))
        assertEquals("Evento 1: informe crédito, débito ou saldo oficial.", invalido(extrato(linha(credito = "  "))))
    }

    @Test fun `so o saldo oficial ja basta e crédito zero explicito e aceito`() {
        assertEquals(30, validos(extrato(linha(saldo = "00:30"))).single().saldoOficialMin)
        assertEquals(0, validos(extrato(linha(credito = "0:00"))).single().minutosCredito)
    }

    @Test fun `status em branco e recusado`() {
        assertTrue(invalido(extrato(linha(credito = "1:00", status = "  "))).contains("informe o status"))
    }

    @Test fun `quando o segundo evento e invalido a mensagem cita o Evento 2`() {
        val m = invalido(extrato(linha(credito = "1:00"), linha(credito = "abc")))
        assertTrue(m, m.startsWith("Evento 2"))
        val vazio = invalido(extrato(linha(credito = "1:00"), linha()))
        assertTrue(vazio, vazio.startsWith("Evento 2:"))
    }

    // ------------------------------------------------------------------ decisões

    private fun decisoes(vararg f: DecisaoForm) = converterDecisoes(f.toList(), recursos, resolvedorDeTeste())

    @Test fun `decisao com minutos negativos e recusada`() {
        val r = decisoes(DecisaoForm(minutos = "-01:00", justificativa = "x")) as ConversaoDecisoes.Invalida
        assertEquals("Decisão 1: informe os minutos no formato HH:mm.", r.mensagem)
    }

    @Test fun `competencia valida no formato AAAA-MM e aceita`() {
        val r = decisoes(DecisaoForm(minutos = "01:00", competencia = " 2026-10 ", justificativa = "x")) as ConversaoDecisoes.Valida
        assertEquals("2026-10", r.decisoes.single().competencia)
    }

    @Test fun `competencia com barra vertical e recusada pelo dominio com a mensagem`() {
        val r = decisoes(DecisaoForm(minutos = "01:00", competencia = "2026|10", justificativa = "x")) as ConversaoDecisoes.Invalida
        assertEquals("Decisão 1: A competência informada é inválida.", r.mensagem)
    }

    @Test fun `segunda decisao invalida cita a Decisao 2`() {
        val r = decisoes(
            DecisaoForm(minutos = "01:00", justificativa = "x"), DecisaoForm(minutos = "", justificativa = "y")
        ) as ConversaoDecisoes.Invalida
        assertTrue(r.mensagem.startsWith("Decisão 2:"))
    }

    @Test fun `mesma decisao compara minutos pelo valor e ignora espacos`() {
        val a = DecisaoForm(id = 1, minutos = "1:48", justificativa = "Folha ")
        val b = DecisaoForm(id = 9, minutos = "01:48", justificativa = "Folha")
        assertTrue(a.mesmaDecisaoQue(b))
        assertFalse(a.mesmaDecisaoQue(b.copy(minutos = "01:49")))
        assertFalse(a.mesmaDecisaoQue(b.copy(tipo = TipoMovimentoConciliacao.PAGO)))
        assertFalse(a.mesmaDecisaoQue(b.copy(categoria = CategoriaHora.NOTURNA)))
        assertFalse(a.mesmaDecisaoQue(b.copy(competencia = "2026-10")))
        assertFalse("minutos ilegíveis nunca são 'iguais'", a.copy(minutos = "x").mesmaDecisaoQue(b.copy(minutos = "x")))
    }

    // ------------------------------------------------------------------ formatação

    @Test fun `formatar usa digitos latinos mesmo com o aparelho em arabe`() {
        val original = Locale.getDefault()
        try {
            for (locale in listOf(Locale("ar"), Locale("ar", "EG"), Locale("fa", "IR"))) {
                Locale.setDefault(locale)
                assertEquals("02:05", TextoMinutos.formatar(125))
            }
        } finally {
            Locale.setDefault(original)
        }
    }

    // ------------------------------------------------------------------ erro da lista

    @Test fun `movimento de versao mais nova em qualquer nivel da causa pede para atualizar o app`() {
        val textos = resolvedorDeTeste()
        val desconhecido = MovimentoConciliacaoDesconhecidoException()
        // Como a lista devolve: falha do dia, causada pela falha da divergência, causada pelo movimento desconhecido.
        val doDia = FalhaDominio(
            TextoConciliacao.DIA_FALHOU.texto("15/10", desconhecido.texto), desconhecido.comoFalha()
        )
        listOf(desconhecido.comoFalha(), doDia).forEach { e ->
            val m = mensagemDaListaComAcao(e, recursos, textos)
            assertTrue(m, m.endsWith(" Atualize o app para conciliar este mês."))
        }
        assertEquals(
            "Não foi possível calcular o dia 15/10: Há movimentos de conciliação desta data criados por uma versão mais " +
                "nova do app; atualize o app antes de conciliar. Atualize o app para conciliar este mês.",
            mensagemDaListaComAcao(doDia, recursos, textos)
        )
        val outra = mensagemDaListaComAcao(FalhaDominio(TextoConciliacao.LISTAGEM_FALHOU.texto(), Exception("x")), recursos, textos)
        assertEquals("Não foi possível listar os dias para conciliação. Toque em Tentar de novo; se persistir, atualize o app.", outra)
    }
}
