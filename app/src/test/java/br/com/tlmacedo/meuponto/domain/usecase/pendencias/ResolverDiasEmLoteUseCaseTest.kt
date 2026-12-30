package br.com.tlmacedo.meuponto.domain.usecase.pendencias

import br.com.tlmacedo.meuponto.domain.usecase.ausencia.TextoAusencia
import br.com.tlmacedo.meuponto.domain.model.Inconsistencia
import br.com.tlmacedo.meuponto.domain.model.InconsistenciaDetectada
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.JustificativaDiaRepository
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.criacao.CriarAusenciaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.criacao.ResultadoCriarAusencia
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ListarPendenciasPontoUseCase.ResultadoPendencias
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import br.com.tlmacedo.meuponto.domain.texto.texto

class ResolverDiasEmLoteUseCaseTest {

    private lateinit var listar: ListarPendenciasPontoUseCase
    private lateinit var justificativas: JustificativaDiaRepository
    private lateinit var criarAusencia: CriarAusenciaUseCase
    private lateinit var ausencias: AusenciaRepository
    private lateinit var useCase: ResolverDiasEmLoteUseCase

    private val emprego = 1L
    private val seg = LocalDate.of(2026, 3, 2) // segunda-feira
    private fun dia(n: Int) = seg.plusDays(n.toLong()) // 0=seg ... 4=sex, 5=sáb, 6=dom, 7=seg

    @Before
    fun setup() {
        listar = mockk()
        justificativas = mockk(relaxed = true)
        criarAusencia = mockk()
        ausencias = mockk(relaxed = true)
        useCase = ResolverDiasEmLoteUseCase(listar, justificativas, criarAusencia, ausencias)
    }

    private fun faltaSemJustificativa(data: LocalDate) = PendenciaDia(
        data = data,
        inconsistencias = listOf(InconsistenciaDetectada(Inconsistencia.FALTA_SEM_JUSTIFICATIVA)),
        quantidadePontos = 0
    )

    private fun elegiveis(vararg datas: LocalDate) {
        coEvery { listar(emprego, any(), any()) } returns ResultadoPendencias(
            bloqueados = emptyList(),
            pendentes = datas.map { faltaSemJustificativa(it) },
            informativos = emptyList(),
            emAndamento = emptyList(),
            normais = emptyList()
        )
    }

    private fun aceitarCriacoes(criadas: MutableList<Ausencia> = mutableListOf()) {
        val slot = slot<Ausencia>()
        var proximoId = 100L
        coEvery { criarAusencia(capture(slot)) } answers {
            criadas.add(slot.captured)
            ResultadoCriarAusencia.Sucesso(slot.captured.copy(id = proximoId++))
        }
    }

    @Test
    fun `justificar grava uma linha por dia elegivel e conta pulados`() = runTest {
        // 10 dias: seg a ter da semana seguinte; sáb/dom e um feriado (qui) não são elegíveis
        elegiveis(dia(0), dia(1), dia(2), dia(4), dia(7), dia(8))
        val r = useCase.justificar(emprego, dia(0), dia(9), "  Atestado  ")
        assertEquals(ModoLote.JUSTIFICATIVA, r.modo)
        assertEquals(listOf(dia(0), dia(1), dia(2), dia(4), dia(7), dia(8)), r.aplicados)
        assertEquals(4, r.pulados)
        assertEquals(null, r.erro)
        coVerify(exactly = 6) { justificativas.salvar(emprego, any(), "Atestado") }
        coVerify(exactly = 0) { justificativas.salvar(emprego, dia(3), any()) }
    }

    @Test
    fun `motivo em branco devolve erro e nao toca nada`() = runTest {
        val r = useCase.justificar(emprego, dia(0), dia(4), "   ")
        assertEquals(TextoPendencias.MOTIVO_DO_LOTE_OBRIGATORIO.texto(), r.erro)
        assertTrue(r.aplicados.isEmpty())
        coVerify(exactly = 0) { listar(any(), any(), any()) }
        coVerify(exactly = 0) { justificativas.salvar(any(), any(), any()) }
        val a = useCase.registrarAusencia(emprego, dia(0), dia(4), "")
        assertNotNull(a.erro)
        coVerify(exactly = 0) { criarAusencia(any<Ausencia>()) }
    }

    @Test
    fun `intervalo invertido devolve vazio sem erro`() = runTest {
        val r = useCase.justificar(emprego, dia(4), dia(0), "Motivo")
        assertTrue(r.aplicados.isEmpty())
        assertEquals(0, r.pulados)
        assertEquals(null, r.erro)
        coVerify(exactly = 0) { justificativas.salvar(any(), any(), any()) }
    }

    @Test
    fun `dia que a listagem nao devolve nunca e gravado`() = runTest {
        elegiveis(dia(0))
        useCase.justificar(emprego, dia(0), dia(4), "Motivo")
        coVerify(exactly = 1) { justificativas.salvar(any(), any(), any()) }
        coVerify(exactly = 0) { justificativas.salvar(emprego, dia(1), any()) }
        coVerify(exactly = 0) { justificativas.salvar(emprego, dia(4), any()) }
    }

    @Test
    fun `ausencia unica para segunda a sexta consecutivos`() = runTest {
        elegiveis(dia(0), dia(1), dia(2), dia(3), dia(4))
        val criadas = mutableListOf<Ausencia>()
        aceitarCriacoes(criadas)
        val r = useCase.registrarAusencia(emprego, dia(0), dia(4), "Atestado")
        assertEquals(1, criadas.size)
        assertEquals(dia(0), criadas[0].dataInicio)
        assertEquals(dia(4), criadas[0].dataFim)
        assertEquals(TipoAusencia.Falta.Justificada, criadas[0].tipo)
        assertEquals(listOf(100L), r.ausenciasCriadas)
        assertEquals(5, r.aplicados.size)
        assertEquals(0, r.pulados)
    }

    @Test
    fun `fim de semana no meio nao quebra o trecho`() = runTest {
        elegiveis(dia(4), dia(7))
        val criadas = mutableListOf<Ausencia>()
        aceitarCriacoes(criadas)
        val r = useCase.registrarAusencia(emprego, dia(4), dia(7), "Atestado")
        assertEquals(1, criadas.size)
        assertEquals(dia(4), criadas[0].dataInicio)
        assertEquals(dia(7), criadas[0].dataFim)
        assertEquals(2, r.aplicados.size)
        assertEquals(2, r.pulados) // sábado e domingo
    }

    @Test
    fun `dia com ponto no meio gera duas ausencias`() = runTest {
        elegiveis(dia(0), dia(1), dia(3), dia(4))
        val criadas = mutableListOf<Ausencia>()
        aceitarCriacoes(criadas)
        val r = useCase.registrarAusencia(emprego, dia(0), dia(4), "Atestado")
        assertEquals(2, criadas.size)
        assertEquals(dia(0) to dia(1), criadas[0].dataInicio to criadas[0].dataFim)
        assertEquals(dia(3) to dia(4), criadas[1].dataInicio to criadas[1].dataFim)
        assertEquals(2, r.ausenciasCriadas.size)
        assertEquals(1, r.pulados)
    }

    @Test
    fun `trecho recusado nao aborta os demais e conta como recusado`() = runTest {
        elegiveis(dia(0), dia(1), dia(3), dia(4))
        coEvery { criarAusencia(match<Ausencia> { it.dataInicio == dia(0) }) } returns
            ResultadoCriarAusencia.Erro(TextoAusencia.SOBREPOSICAO.texto())
        coEvery { criarAusencia(match<Ausencia> { it.dataInicio == dia(3) }) } answers {
            ResultadoCriarAusencia.Sucesso((firstArg<Ausencia>()).copy(id = 7L))
        }
        val r = useCase.registrarAusencia(emprego, dia(0), dia(4), "Atestado")
        assertEquals(listOf(dia(3), dia(4)), r.aplicados)
        assertEquals(listOf(7L), r.ausenciasCriadas)
        assertEquals(2, r.recusados)
        assertEquals(TextoAusencia.SOBREPOSICAO.texto(), r.motivoRecusa)
        assertEquals(1, r.pulados)
    }

    @Test
    fun `desfazer de justificativa age so nas datas aplicadas`() = runTest {
        val r = ResultadoLote(ModoLote.JUSTIFICATIVA, listOf(dia(0), dia(2)), 3, emptyList())
        useCase.desfazer(emprego, r)
        coVerify(exactly = 1) { justificativas.desfazer(emprego, dia(0)) }
        coVerify(exactly = 1) { justificativas.desfazer(emprego, dia(2)) }
        coVerify(exactly = 2) { justificativas.desfazer(any(), any()) }
        coVerify(exactly = 0) { ausencias.excluirPorId(any()) }
    }

    @Test
    fun `desfazer de ausencia exclui so os ids criados`() = runTest {
        val r = ResultadoLote(ModoLote.AUSENCIA, listOf(dia(0)), 0, listOf(5L, 6L))
        useCase.desfazer(emprego, r)
        coVerify(exactly = 1) { ausencias.excluirPorId(5L) }
        coVerify(exactly = 1) { ausencias.excluirPorId(6L) }
        coVerify(exactly = 0) { justificativas.desfazer(any(), any()) }
    }

    @Test
    fun `ausencia recusada em todos os trechos informa recusados e motivo`() = runTest {
        elegiveis(dia(0), dia(1), dia(3), dia(4))
        coEvery { criarAusencia(any<Ausencia>()) } returns ResultadoCriarAusencia.Erro(TextoAusencia.SOBREPOSICAO.texto())
        val r = useCase.registrarAusencia(emprego, dia(0), dia(4), "Atestado")
        assertTrue(r.aplicados.isEmpty())
        assertTrue(r.ausenciasCriadas.isEmpty())
        assertEquals(4, r.recusados)
        assertEquals(TextoAusencia.SOBREPOSICAO.texto(), r.motivoRecusa)
        assertEquals(1, r.pulados) // só o dia 2, sem pendência
    }

    @Test
    fun `trecho recusado separa recusados de pulados e guarda o primeiro motivo`() = runTest {
        elegiveis(dia(0), dia(1), dia(3), dia(4))
        coEvery { criarAusencia(match<Ausencia> { it.dataInicio == dia(0) }) } returns
            ResultadoCriarAusencia.Erro(TextoAusencia.SOBREPOSICAO.texto())
        coEvery { criarAusencia(match<Ausencia> { it.dataInicio == dia(3) }) } returns
            ResultadoCriarAusencia.Erro(TextoAusencia.DATA_FIM_ANTERIOR.texto())
        val r = useCase.registrarAusencia(emprego, dia(0), dia(4), "Atestado")
        assertEquals(4, r.recusados)
        assertEquals(TextoAusencia.SOBREPOSICAO.texto(), r.motivoRecusa)
    }

    @Test
    fun `falha parcial do lote propaga a excecao depois de gravar os primeiros dias`() = runTest {
        elegiveis(dia(0), dia(1), dia(2))
        coEvery { justificativas.salvar(emprego, dia(1), any()) } throws IllegalStateException("boom")
        val falhou = runCatching { useCase.justificar(emprego, dia(0), dia(2), "Motivo") }
        assertTrue(falhou.exceptionOrNull() is IllegalStateException)
        coVerify(exactly = 1) { justificativas.salvar(emprego, dia(0), "Motivo") }
        coVerify(exactly = 0) { justificativas.salvar(emprego, dia(2), any()) }
    }

    @Test
    fun `motivo so com espacos e tabs devolve erro`() = runTest {
        val r = useCase.justificar(emprego, dia(0), dia(4), " \t  \t")
        assertEquals(TextoPendencias.MOTIVO_DO_LOTE_OBRIGATORIO.texto(), r.erro)
        coVerify(exactly = 0) { justificativas.salvar(any(), any(), any()) }
    }

    @Test
    fun `intervalo vazio com motivo em branco prioriza o erro do motivo`() = runTest {
        val r = useCase.justificar(emprego, dia(4), dia(0), "  ")
        assertEquals(TextoPendencias.MOTIVO_DO_LOTE_OBRIGATORIO.texto(), r.erro)
        val a = useCase.registrarAusencia(emprego, dia(4), dia(0), "")
        assertEquals(TextoPendencias.MOTIVO_DO_LOTE_OBRIGATORIO.texto(), a.erro)
    }
}
