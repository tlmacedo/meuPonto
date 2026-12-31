package br.com.tlmacedo.meuponto.core.texto.tabelas

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.core.texto.rotulos.detalheTexto
import br.com.tlmacedo.meuponto.core.texto.rotulos.periodoTexto
import br.com.tlmacedo.meuponto.core.texto.rotulos.tituloTexto
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoFolga
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.DocumentoFeriasRepository
import br.com.tlmacedo.meuponto.domain.repository.PeriodoAquisitivoRepository
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.TextoAusencia
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.criacao.AtualizarAusenciaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.criacao.CriarAusenciaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.criacao.ResultadoAtualizarAusencia
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.criacao.ResultadoCriarAusencia
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.exclusao.ExcluirAusenciaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.exclusao.ResultadoExcluirAusencia
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.ferias.selecionarProximaFeriasCountdown
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.validacao.ResultadoValidacaoSobreposicao
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.validacao.ValidarSobreposicaoAusenciaUseCase
import br.com.tlmacedo.meuponto.util.foto.DocumentoFeriasStorage
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * Fidelidade dos textos dos casos de uso de ausência (C-88, PR 16): cada frase resolvida é igual, caractere a
 * caractere, ao literal que estava em `domain/usecase/ausencia/` antes da migração (copiados de
 * `tools/check_textos.sh --listar`). Os testes "pelo caminho" rodam o caso de uso de verdade e resolvem o que
 * ele devolve, como a tela faz.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class TextosAusenciaCasosDeUsoFidelidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    // A tabela dos tipos entra porque a sobreposição leva o tipo como texto aninhado.
    private val textos = ResolvedorTextos(context, setOf(TabelaTiposAusencia, TabelaTiposFolga, TabelaTextosAusencia))

    private val inicio = LocalDate.of(2024, 6, 12)
    private val fim = LocalDate.of(2024, 6, 20)

    @Test
    fun `cada chave tem a frase que estava no dominio`() {
        // CriarAusenciaUseCase.kt:58 e AtualizarAusenciaUseCase.kt:56
        assertEquals("A data de fim não pode ser anterior à data de início", textos.de(TextoAusencia.DATA_FIM_ANTERIOR.texto()))
        // AtualizarAusenciaUseCase.kt:50, :63 e :131
        assertEquals("Ausência inválida: ID não informado", textos.de(TextoAusencia.ID_NAO_INFORMADO.texto()))
        assertEquals("Ausência não encontrada", textos.de(TextoAusencia.NAO_ENCONTRADA.texto()))
        assertEquals("Período de férias inválido", textos.de(TextoAusencia.PERIODO_FERIAS_INVALIDO.texto()))
        // CriarAusenciaUseCase.kt:100, AtualizarAusenciaUseCase.kt:93 e ExcluirAusenciaUseCase.kt:61
        assertEquals("Erro ao salvar ausência: disco cheio", textos.de(TextoAusencia.SALVAR_FALHOU.texto("disco cheio")))
        assertEquals("Erro ao atualizar ausência: disco cheio", textos.de(TextoAusencia.ATUALIZAR_FALHOU.texto("disco cheio")))
        assertEquals("Erro ao excluir ausência: disco cheio", textos.de(TextoAusencia.EXCLUIR_FALHOU.texto("disco cheio")))
        // ExcluirAusenciaUseCase.kt:43
        assertEquals("ID inválido", textos.de(TextoAusencia.ID_INVALIDO.texto()))
        // ValidarSobreposicaoAusenciaUseCase.kt:60, :61 e :63
        assertEquals(
            "Já existe uma ausência (Atestado) no período de 12/06 - 20/06/2024",
            textos.de(TextoAusencia.SOBREPOSICAO_COM_DETALHE.texto(TipoAusencia.Atestado.texto(), "12/06 - 20/06/2024"))
        )
        assertEquals("Já existe uma ausência registrada neste período", textos.de(TextoAusencia.SOBREPOSICAO.texto()))
        // SelecionarProximaFeriasCountdownUseCase.kt:48, :49 e :55
        assertEquals("Férias começam amanhã", textos.de(TextoAusencia.FERIAS_COMECAM_AMANHA.texto()))
        assertEquals("Férias em 20 dias", textos.de(TextoAusencia.FERIAS_EM_DIAS.texto(20L)))
        assertEquals("01/11/2026 até 15/11/2026", textos.de(TextoAusencia.FERIAS_PERIODO.texto("01/11/2026", "15/11/2026")))
        assertEquals(
            "PA 15/03/2022 a 14/03/2023",
            textos.de(TextoAusencia.FERIAS_PERIODO_AQUISITIVO.texto("15/03/2022", "14/03/2023"))
        )
        // Ausencia.kt (tipoDescricaoCompleta), lida pelo resumo do dia até o PR 31b
        assertEquals("Folga (Day-off)", textos.de(TextoAusencia.FOLGA_COM_SUBTIPO.texto(TipoFolga.DAY_OFF.texto())))
        assertEquals("Folga (Compensação)", textos.de(TextoAusencia.FOLGA_COM_SUBTIPO.texto(TipoFolga.COMPENSACAO.texto())))
        assertEquals(15, TextoAusencia.entries.size)
    }

    @Test
    fun `sobreposicao pelo caminho mostra o tipo e o periodo como antes, para todo tipo`() = runTest {
        val repositorio = mockk<AusenciaRepository>()
        val validar = ValidarSobreposicaoAusenciaUseCase(repositorio)
        coEvery { repositorio.existeSobreposicao(1, inicio, fim, 0) } returns true

        TipoAusencia.todos.forEach { tipo ->
            val existente = Ausencia(id = 5, empregoId = 1, tipo = tipo, dataInicio = inicio, dataFim = fim)
            coEvery { repositorio.buscarPorPeriodo(1, inicio, fim) } returns listOf(existente)

            val resultado = validar(1, inicio, fim) as ResultadoValidacaoSobreposicao.Sobreposicao

            // Literal antigo: "Já existe uma ausência (${primeira.tipo.descricao}) " + "no período de ${primeira.formatarPeriodo()}"
            val antes = "Já existe uma ausência (${tipo.descricao}) " + "no período de ${existente.formatarPeriodo()}"
            assertEquals(antes, textos.de(resultado.texto))
        }

        coEvery { repositorio.buscarPorPeriodo(1, inicio, fim) } returns emptyList()
        val semDetalhe = validar(1, inicio, fim) as ResultadoValidacaoSobreposicao.Sobreposicao
        assertEquals("Já existe uma ausência registrada neste período", textos.de(semDetalhe.texto))
    }

    @Test
    fun `criar pelo caminho devolve as mesmas frases`() = runTest {
        val repositorio = mockk<AusenciaRepository>()
        val validar = mockk<ValidarSobreposicaoAusenciaUseCase>()
        val criar = CriarAusenciaUseCase(repositorio, validar)
        coEvery { validar(any(), any(), any(), any()) } returns ResultadoValidacaoSobreposicao.SemSobreposicao

        val dataInvertida = criar(empregoId = 1, tipo = TipoAusencia.Atestado, dataInicio = fim, dataFim = inicio)
        assertEquals(
            "A data de fim não pode ser anterior à data de início",
            textos.de((dataInvertida as ResultadoCriarAusencia.Erro).texto)
        )

        coEvery { repositorio.inserir(any()) } throws IllegalStateException("disco cheio")
        val falha = criar(empregoId = 1, tipo = TipoAusencia.Atestado, dataInicio = inicio, dataFim = fim)
        assertEquals("Erro ao salvar ausência: disco cheio", textos.de((falha as ResultadoCriarAusencia.Erro).texto))

        // Exceção sem mensagem: a interpolação antiga ("${e.message}") escrevia "null"; continua igual.
        coEvery { repositorio.inserir(any()) } throws IllegalStateException()
        val semMensagem = criar(empregoId = 1, tipo = TipoAusencia.Atestado, dataInicio = inicio, dataFim = fim)
        assertEquals("Erro ao salvar ausência: null", textos.de((semMensagem as ResultadoCriarAusencia.Erro).texto))

        coEvery { validar(any(), any(), any(), any()) } returns
            ResultadoValidacaoSobreposicao.Sobreposicao(TextoAusencia.SOBREPOSICAO.texto())
        val sobreposta = criar(empregoId = 1, tipo = TipoAusencia.Atestado, dataInicio = inicio, dataFim = fim)
        assertEquals(
            "Já existe uma ausência registrada neste período",
            textos.de((sobreposta as ResultadoCriarAusencia.Erro).texto)
        )
    }

    @Test
    fun `atualizar pelo caminho devolve as mesmas frases`() = runTest {
        val repositorio = mockk<AusenciaRepository>()
        val validar = mockk<ValidarSobreposicaoAusenciaUseCase>()
        val atualizar = AtualizarAusenciaUseCase(repositorio, validar, mockk<PeriodoAquisitivoRepository>())
        val ausencia = Ausencia(id = 3, empregoId = 1, tipo = TipoAusencia.Atestado, dataInicio = inicio, dataFim = fim)
        fun frase(resultado: ResultadoAtualizarAusencia) = textos.de((resultado as ResultadoAtualizarAusencia.Erro).texto)

        assertEquals("Ausência inválida: ID não informado", frase(atualizar(ausencia.copy(id = 0))))
        assertEquals(
            "A data de fim não pode ser anterior à data de início",
            frase(atualizar(ausencia.copy(dataInicio = fim, dataFim = inicio)))
        )

        coEvery { repositorio.buscarPorId(3) } returns null
        assertEquals("Ausência não encontrada", frase(atualizar(ausencia)))

        coEvery { repositorio.buscarPorId(3) } returns ausencia
        coEvery { validar(any(), any(), any(), any()) } returns ResultadoValidacaoSobreposicao.SemSobreposicao
        coEvery { repositorio.atualizar(any()) } throws IllegalStateException("disco cheio")
        assertEquals("Erro ao atualizar ausência: disco cheio", frase(atualizar(ausencia)))
    }

    @Test
    fun `excluir pelo caminho devolve as mesmas frases`() = runTest {
        val repositorio = mockk<AusenciaRepository>()
        val documentos = mockk<DocumentoFeriasRepository>()
        val excluir = ExcluirAusenciaUseCase(repositorio, documentos, mockk<DocumentoFeriasStorage>())
        fun frase(resultado: ResultadoExcluirAusencia) = textos.de((resultado as ResultadoExcluirAusencia.Erro).texto)

        assertEquals("ID inválido", frase(excluir(0)))

        coEvery { documentos.listarPorAusencia(7) } returns emptyList()
        coEvery { repositorio.excluirPorId(7) } throws IllegalStateException("disco cheio")
        assertEquals("Erro ao excluir ausência: disco cheio", frase(excluir(7)))
    }

    @Test
    fun `contador de ferias mostra titulo, periodo e detalhe como antes`() {
        val hoje = LocalDate.of(2026, 10, 12)
        fun ferias(inicioFerias: LocalDate, gravado: String? = null, comDatasDoCiclo: Boolean = true) = Ausencia(
            id = 10, empregoId = 1, tipo = TipoAusencia.Ferias,
            dataInicio = inicioFerias, dataFim = inicioFerias.plusDays(14),
            periodoAquisitivo = gravado,
            dataInicioPeriodoAquisitivo = LocalDate.of(2022, 3, 15).takeIf { comDatasDoCiclo },
            dataFimPeriodoAquisitivo = LocalDate.of(2023, 3, 14).takeIf { comDatasDoCiclo },
            exibirContadorFerias = true
        )
        fun contador(ausencia: Ausencia) = selecionarProximaFeriasCountdown(listOf(ausencia), empregoId = 1, hoje = hoje)!!

        // Literais antigos: "Férias em $dias dias", "$inicio até $fim" e "PA $inicio a $fim"
        val emVinteDias = contador(ferias(hoje.plusDays(20)))
        assertEquals("Férias em 20 dias", emVinteDias.tituloTexto(context))
        assertEquals("01/11/2026 até 15/11/2026", emVinteDias.periodoTexto(context))
        assertEquals("PA 15/03/2022 a 14/03/2023", emVinteDias.detalheTexto(context))

        // Um dia: "Férias começam amanhã"; dois dias já usam a frase com número.
        assertEquals("Férias começam amanhã", contador(ferias(hoje.plusDays(1))).tituloTexto(context))
        assertEquals("Férias em 2 dias", contador(ferias(hoje.plusDays(2))).tituloTexto(context))
        // Número grande sai sem separador de milhar, como na interpolação antiga.
        assertEquals("Férias em 1200 dias", contador(ferias(hoje.plusDays(1200))).tituloTexto(context))

        // Período aquisitivo gravado na ausência vence o calculado e sai como está.
        assertEquals("2022/2023", contador(ferias(hoje.plusDays(20), gravado = "2022/2023")).detalheTexto(context))
        // Sem texto gravado e sem as datas do ciclo não há detalhe.
        assertNull(contador(ferias(hoje.plusDays(20), comDatasDoCiclo = false)).detalheTexto(context))
    }
}
