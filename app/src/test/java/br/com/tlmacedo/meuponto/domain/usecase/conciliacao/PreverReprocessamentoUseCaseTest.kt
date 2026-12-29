package br.com.tlmacedo.meuponto.domain.usecase.conciliacao

import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.ConciliacaoMovimento
import br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.ClasseReprocessamento.RETIDO_MAIOR_QUE_DECIDIDO
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.ClasseReprocessamento.RETIDO_MENOR_QUE_DECIDIDO
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class PreverReprocessamentoUseCaseTest {
    private val repo = FakeConciliacaoRepository()
    private val ctx = FakeContextoConciliacao()
    private val prever = PreverReprocessamentoUseCase(repo, ctx, Dispatchers.Unconfined)
    private val conciliar = ConciliarExcedenteUseCase(repo, ctx)
    private fun d(dia: Int) = LocalDate.of(2026, 10, dia)

    private fun movimento(
        data: LocalDate, tipo: TipoMovimentoConciliacao = TipoMovimentoConciliacao.RESTITUIDO, minutos: Int = 213,
        categoria: CategoriaHora = CategoriaHora.DIURNA, revertido: Boolean = false
    ) = ConciliacaoMovimento(
        id = repo.movimentos.size + 1L, empregoId = 1L, dataReferencia = data, categoria = categoria, tipo = tipo,
        minutos = minutos, chaveIdempotencia = "k$data$tipo$minutos$revertido", extratoEventoId = null, competencia = null,
        justificativa = "x", ajusteSaldoId = null, criadoEm = LocalDateTime.of(2026, 10, 20, 8, 0),
        revertidoEm = if (revertido) LocalDateTime.of(2026, 10, 21, 8, 0) else null
    )

    private fun decidido(data: LocalDate, tipo: TipoMovimentoConciliacao, minutos: Int, retidoAtual: Int) {
        repo.movimentos += movimento(data, tipo, minutos)
        ctx.dia(data, saldoDiaMinutos = 108, retidoMinutos = retidoAtual)
    }

    // --- Classificação por dia ---

    @Test
    fun `retido maior que o decidido entra como classe incerta`() = runTest {
        // 15/10 decidido 213; a regra vigente agora retém 224 (decisão incompleta ou regra nova: não dá para saber).
        decidido(d(15), TipoMovimentoConciliacao.RESTITUIDO, 213, retidoAtual = 224)
        decidido(d(16), TipoMovimentoConciliacao.RESTITUIDO, 60, retidoAtual = 60)

        val dias = prever(1L, d(1), d(31)).getOrThrow()

        assertEquals(listOf(DiaReprocessado(d(15), decididoMin = 213, retidoAtualMin = 224)), dias)
        assertEquals(11, dias.single().diferencaMin)
        assertEquals(RETIDO_MAIOR_QUE_DECIDIDO, dias.single().classe)
    }

    @Test
    fun `retido menor que o decidido entra como classe certa`() = runTest {
        decidido(d(16), TipoMovimentoConciliacao.PAGO, 100, retidoAtual = 40)

        val dia = prever(1L, d(1), d(31)).getOrThrow().single()

        assertEquals(DiaReprocessado(d(16), 100, 40), dia)
        assertEquals(-60, dia.diferencaMin)
        assertEquals(RETIDO_MENOR_QUE_DECIDIDO, dia.classe)
    }

    @Test
    fun `classe certa vem antes da incerta e cada classe segue a data`() = runTest {
        decidido(d(5), TipoMovimentoConciliacao.PAGO, 100, retidoAtual = 150) // incerta
        decidido(d(10), TipoMovimentoConciliacao.PAGO, 100, retidoAtual = 30) // certa
        decidido(d(12), TipoMovimentoConciliacao.PAGO, 100, retidoAtual = 160) // incerta
        decidido(d(20), TipoMovimentoConciliacao.PAGO, 100, retidoAtual = 10) // certa

        val dias = prever(1L, d(1), d(31)).getOrThrow()

        assertEquals(listOf(d(10), d(20), d(5), d(12)), dias.map { it.data })
        assertEquals(
            listOf(RETIDO_MENOR_QUE_DECIDIDO, RETIDO_MENOR_QUE_DECIDIDO, RETIDO_MAIOR_QUE_DECIDIDO, RETIDO_MAIOR_QUE_DECIDIDO),
            dias.map { it.classe }
        )
    }

    @Test
    fun `dia com decidido igual ao retido atual nao aparece`() = runTest {
        decidido(d(15), TipoMovimentoConciliacao.PAGO, 100, retidoAtual = 100)
        // Dia com retido e sem decisão nenhuma: o pendente dele já aparece na lista normal de conciliação.
        ctx.dia(d(16), saldoDiaMinutos = 0, retidoMinutos = 90)

        assertTrue(prever(1L, d(1), d(31)).getOrThrow().isEmpty())
    }

    @Test
    fun `pago e restituido ativos do mesmo dia somam no decidido`() = runTest {
        repo.movimentos += movimento(d(15), TipoMovimentoConciliacao.PAGO, 100)
        repo.movimentos += movimento(d(15), TipoMovimentoConciliacao.RESTITUIDO, 113)
        ctx.dia(d(15), saldoDiaMinutos = 108, retidoMinutos = 200)

        val dia = prever(1L, d(1), d(31)).getOrThrow().single()

        assertEquals(DiaReprocessado(d(15), 213, 200), dia)
        assertEquals(RETIDO_MENOR_QUE_DECIDIDO, dia.classe)
    }

    // --- Movimentos que não entram na soma ---

    @Test
    fun `restituido revertido nao conta so o pago ativo`() = runTest {
        repo.movimentos += movimento(d(15), TipoMovimentoConciliacao.PAGO, 100)
        repo.movimentos += movimento(d(15), TipoMovimentoConciliacao.RESTITUIDO, 50, revertido = true)
        ctx.dia(d(15), saldoDiaMinutos = 108, retidoMinutos = 150)

        assertEquals(100, prever(1L, d(1), d(31)).getOrThrow().single().decididoMin)
    }

    @Test
    fun `tolerancia revertida ativa nao entra na soma`() = runTest {
        repo.movimentos += movimento(d(15), TipoMovimentoConciliacao.PAGO, 100)
        repo.movimentos += movimento(d(15), TipoMovimentoConciliacao.TOLERANCIA_REVERTIDA, 10, CategoriaHora.TOLERANCIA)
        ctx.dia(d(15), saldoDiaMinutos = 108, retidoMinutos = 110)

        assertEquals(100, prever(1L, d(1), d(31)).getOrThrow().single().decididoMin)
    }

    @Test
    fun `dia so com movimentos revertidos fica de fora`() = runTest {
        repo.movimentos += movimento(d(17), TipoMovimentoConciliacao.PAGO, 50, revertido = true)
        repo.movimentos += movimento(d(17), TipoMovimentoConciliacao.RESTITUIDO, 20, revertido = true)
        ctx.dia(d(17), saldoDiaMinutos = 0, retidoMinutos = 70)

        assertTrue(prever(1L, d(1), d(31)).getOrThrow().isEmpty())
    }

    @Test
    fun `dia so com pendente fica de fora`() = runTest {
        decidido(d(18), TipoMovimentoConciliacao.PENDENTE, 90, retidoAtual = 120)

        assertTrue(prever(1L, d(1), d(31)).getOrThrow().isEmpty())
    }

    @Test
    fun `dia so com tolerancia revertida fica de fora`() = runTest {
        repo.movimentos += movimento(d(18), TipoMovimentoConciliacao.TOLERANCIA_REVERTIDA, 10, CategoriaHora.TOLERANCIA)
        ctx.dia(d(18), saldoDiaMinutos = 0, retidoMinutos = 30)

        assertTrue(prever(1L, d(1), d(31)).getOrThrow().isEmpty())
    }

    @Test
    fun `pendente ao lado de pago nao soma no decidido`() = runTest {
        repo.movimentos += movimento(d(15), TipoMovimentoConciliacao.PAGO, 100)
        repo.movimentos += movimento(d(15), TipoMovimentoConciliacao.PENDENTE, 113)
        ctx.dia(d(15), saldoDiaMinutos = 108, retidoMinutos = 213)

        val dia = prever(1L, d(1), d(31)).getOrThrow().single()

        assertEquals(DiaReprocessado(d(15), 100, 213), dia)
        assertEquals(RETIDO_MAIOR_QUE_DECIDIDO, dia.classe)
    }

    // --- Somente leitura e pós-condição ---

    @Test
    fun `reprocessar nao altera movimentos existentes`() = runTest {
        decidido(d(15), TipoMovimentoConciliacao.RESTITUIDO, 213, retidoAtual = 224)
        val antes = repo.movimentos.toList()

        prever(1L, d(1), d(31)).getOrThrow()

        assertEquals(antes, repo.movimentos.toList())
        assertEquals(0, repo.chamadasAplicar)
        assertEquals(0, repo.chamadasReverter)
        assertTrue(repo.ajustes.ajustes.isEmpty())
    }

    @Test
    fun `confirmar gera ajuste apenas uma vez e zera a previa`() = runTest {
        // Dia afetado: decidido 100 (PAGO), a regra atual retém 224. Confirmar = fluxo de conciliação existente.
        decidido(d(15), TipoMovimentoConciliacao.PAGO, 100, retidoAtual = 224)
        assertEquals(1, prever(1L, d(1), d(31)).getOrThrow().size)
        val decisao = DecisaoConciliacao(CategoriaHora.DIURNA, TipoMovimentoConciliacao.RESTITUIDO, 124, "Reprocessamento")

        repeat(2) {
            val previa = conciliar.previa(1L, d(15), listOf(decisao)).getOrThrow()
            conciliar.aplicar(previa).getOrThrow()
        }

        assertEquals(1, repo.ajustes.ajustes.size)
        assertEquals(124, repo.ajustes.ajustes.single().minutos)
        assertEquals(2, repo.movimentos.size) // o PAGO original + uma única restituição
        // Pós-condição: 100 + 124 = 224 = retido atual, o dia sai da prévia.
        assertTrue(prever(1L, d(1), d(31)).getOrThrow().isEmpty())
    }

    @Test
    fun `decisao com minutos diferentes deixa o dia afetado`() = runTest {
        decidido(d(15), TipoMovimentoConciliacao.PAGO, 100, retidoAtual = 224)
        val decisao = DecisaoConciliacao(CategoriaHora.DIURNA, TipoMovimentoConciliacao.RESTITUIDO, 50, "Parcial")
        val previa = conciliar.previa(1L, d(15), listOf(decisao)).getOrThrow()
        conciliar.aplicar(previa).getOrThrow()

        val dia = prever(1L, d(1), d(31)).getOrThrow().single()

        assertEquals(DiaReprocessado(d(15), decididoMin = 150, retidoAtualMin = 224), dia)
        assertEquals(RETIDO_MAIOR_QUE_DECIDIDO, dia.classe)
    }

    // --- Validação do período (o repositório nunca é consultado) ---

    private fun assertSemConsultas() {
        assertEquals(0, repo.leiturasMovimentosDia)
        assertEquals(0, ctx.leiturasResumo)
    }

    @Test
    fun `periodo invertido falha em portugues sem consultar nada`() = runTest {
        assertEquals("O período é inválido: o fim vem antes do início.", prever(1L, d(10), d(9)).fraseDaFalha())
        assertSemConsultas()
    }

    @Test
    fun `367 dias falha e 366 dias passa`() = runTest {
        val de = d(1)
        val longo = prever(1L, de, de.plusDays(366)).exceptionOrNull()
        assertTrue(longo is FalhaDominio)
        assertEquals("O período é longo demais: escolha no máximo 366 dias.", longo!!.fraseDaFalha())
        assertSemConsultas()

        assertTrue(prever(1L, de, de.plusDays(365)).isSuccess)
        assertEquals(366, repo.leiturasMovimentosDia)
    }

    @Test
    fun `mesmo dia no inicio e no fim passa`() = runTest {
        decidido(d(15), TipoMovimentoConciliacao.PAGO, 100, retidoAtual = 40)

        assertEquals(1, prever(1L, d(15), d(15)).getOrThrow().size)
        assertEquals(1, repo.leiturasMovimentosDia)
    }

    @Test
    fun `ano bissexto de 1 de janeiro a 31 de dezembro tem 366 dias e passa`() = runTest {
        val resultado = prever(1L, LocalDate.of(2028, 1, 1), LocalDate.of(2028, 12, 31))

        assertTrue(resultado.isSuccess)
        assertEquals(366, repo.leiturasMovimentosDia)
    }

    // --- Falhas ---

    @Test
    fun `falha de um dia falha a lista e cita o dia`() = runTest {
        repo.datasComMovimentoDesconhecido += d(15)

        val falha = prever(1L, d(14), d(16)).exceptionOrNull()

        assertTrue(falha!!.fraseDaFalha()!!.startsWith("Não foi possível reprocessar o dia 15/10: "))
    }

    @Test
    fun `falha no meio com dias afetados antes e depois falha a lista inteira`() = runTest {
        decidido(d(14), TipoMovimentoConciliacao.PAGO, 100, retidoAtual = 40)
        repo.datasComMovimentoDesconhecido += d(15)
        decidido(d(16), TipoMovimentoConciliacao.PAGO, 100, retidoAtual = 40)

        val resultado = prever(1L, d(14), d(16))

        assertTrue(resultado.isFailure)
        assertNull(resultado.getOrNull())
        assertTrue(resultado.fraseDaFalha()!!.startsWith("Não foi possível reprocessar o dia 15/10: "))
    }

    @Test
    fun `falha no primeiro dia do periodo falha a lista`() = runTest {
        repo.datasComMovimentoDesconhecido += d(14)
        decidido(d(15), TipoMovimentoConciliacao.PAGO, 100, retidoAtual = 40)

        val resultado = prever(1L, d(14), d(16))

        assertNull(resultado.getOrNull())
        assertTrue(resultado.fraseDaFalha()!!.startsWith("Não foi possível reprocessar o dia 14/10: "))
    }

    @Test
    fun `falha no ultimo dia do periodo falha a lista`() = runTest {
        decidido(d(14), TipoMovimentoConciliacao.PAGO, 100, retidoAtual = 40)
        repo.datasComMovimentoDesconhecido += d(16)

        val resultado = prever(1L, d(14), d(16))

        assertNull(resultado.getOrNull())
        assertTrue(resultado.fraseDaFalha()!!.startsWith("Não foi possível reprocessar o dia 16/10: "))
    }

    @Test
    fun `excecao generica do repositorio vira falha com mensagem do dia`() = runTest {
        repo.falharLeituraMovimentos = true

        val resultado = prever(1L, d(14), d(16))

        assertEquals("Não foi possível reprocessar o dia 14/10: erro inesperado.", resultado.fraseDaFalha())
    }

    @Test
    fun `excecao generica do contexto vira falha com mensagem do dia`() = runTest {
        decidido(d(15), TipoMovimentoConciliacao.PAGO, 100, retidoAtual = 40)
        ctx.falhasResumoPorData[d(15)] = IllegalStateException("motor falhou")

        val resultado = prever(1L, d(14), d(16))

        assertEquals("Não foi possível reprocessar o dia 15/10: erro inesperado.", resultado.fraseDaFalha())
    }

    @Test
    fun `cancelamento e relancado e nao vira falha`() = runTest {
        decidido(d(15), TipoMovimentoConciliacao.PAGO, 100, retidoAtual = 40)
        ctx.falhasResumoPorData[d(15)] = CancellationException("cancelado")

        var relancada: CancellationException? = null
        try {
            prever(1L, d(14), d(16))
        } catch (e: CancellationException) {
            relancada = e
        }

        assertEquals("cancelado", relancada?.message)
    }
}
