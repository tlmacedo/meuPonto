package br.com.tlmacedo.meuponto.core.texto.tabelas

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.core.texto.rotulos.periodoTexto
import br.com.tlmacedo.meuponto.core.texto.rotulos.tituloTexto
import br.com.tlmacedo.meuponto.domain.model.LimitesSimulacao
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.jornada.TextoJornada
import br.com.tlmacedo.meuponto.domain.usecase.validacao.ValidarVersaoJornadaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.validacao.ValidarVersaoJornadaUseCase.ErroValidacao
import br.com.tlmacedo.meuponto.domain.usecase.versaojornada.AtualizarVersaoJornadaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.versaojornada.CriarVersaoJornadaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.versaojornada.ExcluirVersaoJornadaUseCase
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * Fidelidade dos textos de jornada e de versão de jornada (C-88, PR 3): cada frase resolvida é igual, caractere
 * a caractere, ao literal que estava no domínio antes da migração (copiado de `tools/check_textos.sh --listar`).
 *
 * A mensagem que a tela mostra é `ResolvedorTextos.mensagem(erro, reserva)`: os testes de caso de uso resolvem a
 * falha por esse mesmo caminho e comparam com o `message` que a antiga `VersaoJornadaException` carregava.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class TextosJornadaFidelidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val textos = ResolvedorTextos(context, setOf(TabelaTextosJornada))

    private val inicio = LocalDate.of(2026, 1, 10)
    private val repo = mockk<VersaoJornadaRepository>(relaxed = true)
    private val horarios = mockk<HorarioDiaSemanaRepository>(relaxed = true)
    private val empregos = mockk<EmpregoRepository>()

    /** A frase que a tela mostra para a falha do caso de uso (`textos.mensagem` devolve `deFalha` quando há frase). */
    private fun fraseDaFalha(resultado: Result<*>): String? = textos.deFalha(resultado.exceptionOrNull()!!)

    private fun versao(
        id: Long = 5, numero: Int = 3, fim: LocalDate? = LocalDate.of(2026, 2, 10), descricao: String? = null
    ) = VersaoJornada(
        id = id, empregoId = 1, dataInicio = inicio, dataFim = fim, numeroVersao = numero, descricao = descricao
    )

    @Test
    fun `falhas dos casos de uso de versao de jornada`() {
        assertEquals(
            "Nenhum emprego ativo encontrado. Configure um emprego antes de criar versões de jornada.",
            textos.de(TextoJornada.EMPREGO_NAO_ENCONTRADO.texto())
        )
        assertEquals("Versão de jornada não encontrada.", textos.de(TextoJornada.VERSAO_NAO_ENCONTRADA.texto()))
        assertEquals(
            "Não é possível excluir a única versão de jornada. Crie outra versão antes de excluir esta.",
            textos.de(TextoJornada.UNICA_VERSAO.texto())
        )
        assertEquals(
            "O período informado conflita com a versão 3 (10/01/2026 até 10/02/2026).",
            textos.de(TextoJornada.SOBREPOSICAO_DATAS.texto(3, versao().textoPeriodo))
        )
        assertEquals(
            "O período informado conflita com a versão 12 (10/01/2026 em diante).",
            textos.de(TextoJornada.SOBREPOSICAO_DATAS.texto(12, versao(fim = null).textoPeriodo))
        )
        assertEquals("Erro desconhecido", textos.de(TextoJornada.ERRO_DESCONHECIDO.texto()))
        // Antes: a mensagem crua da exceção, sem frase em volta (inclusive com % e apóstrofo).
        assertEquals("disco 100% cheio em D'Ávila", textos.de(TextoJornada.ERRO_COM_MENSAGEM.texto("disco 100% cheio em D'Ávila")))
    }

    @Test
    fun `faixas da simulacao de pagamento`() {
        assertEquals(
            "O divisor da hora mensal deve ficar entre 1 e 400 (recebido: 401).",
            textos.de(LimitesSimulacao.validar(401, null, null)!!)
        )
        assertEquals(
            "O divisor da hora mensal deve ficar entre 1 e 400 (recebido: 0).",
            textos.de(LimitesSimulacao.validar(0, 50, 20)!!)
        )
        assertEquals(
            "O adicional de hora extra deve ficar entre 0% e 300% (recebido: -1%).",
            textos.de(LimitesSimulacao.validar(200, -1, 20)!!)
        )
        assertEquals(
            "O adicional noturno deve ficar entre 0% e 300% (recebido: 301%).",
            textos.de(LimitesSimulacao.validar(null, null, 301)!!)
        )
    }

    @Test
    fun `periodo e titulo da versao`() {
        assertEquals("10/01/2026 até 10/02/2026", versao().periodoTexto(context))
        assertEquals("10/01/2026 em diante", versao(fim = null).periodoTexto(context))
        assertEquals("Versão 3", versao().tituloTexto(context))
        assertEquals(
            "Versão 3 - Padaria D'Ávila 100%",
            versao(descricao = "Padaria D'Ávila 100%").tituloTexto(context)
        )
        // Número grande sai sem separador de milhar, como no template antigo.
        assertEquals("Versão 1234", versao(numero = 1234).tituloTexto(context))
    }

    @Test
    fun `erros da validacao da versao de jornada`() {
        assertEquals("Jornada máxima deve estar entre 1 e 24 horas", textos.de(ErroValidacao.JornadaInvalida.texto))
        assertEquals(
            "Intervalo interjornada deve estar entre 0 e 24 horas",
            textos.de(ErroValidacao.IntervaloInvalido.texto)
        )
        assertEquals(
            "Dia de início do fechamento deve estar entre 1 e 28",
            textos.de(ErroValidacao.DiaInicioFechamentoInvalido.texto)
        )
        assertEquals("Período do banco de horas inválido", textos.de(ErroValidacao.PeriodoBancoInvalido.texto))
        assertEquals(
            "Carga horária diária deve estar entre 1 e 24 horas",
            textos.de(ErroValidacao.CargaHorariaInvalida.texto)
        )
        assertEquals("Turno máximo deve estar entre 1 e 12 horas", textos.de(ErroValidacao.TurnoMaximoInvalido.texto))
        assertEquals(
            "Data de fim deve ser posterior à data de início",
            textos.de(ErroValidacao.DataFimAnteriorInicio.texto)
        )
    }

    @Test
    fun `a lista de textos da validacao resolve na ordem e junta como a mensagem antiga`() {
        val invalido = ValidarVersaoJornadaUseCase()(
            versao().copy(jornadaMaximaDiariaMinutos = 0, diaInicioFechamentoRH = 30)
        ) as ValidarVersaoJornadaUseCase.ResultadoValidacao.Invalido

        // Antes: `mensagem` = erros.joinToString("\n") { it.mensagem }.
        assertEquals(
            "Jornada máxima deve estar entre 1 e 24 horas\nDia de início do fechamento deve estar entre 1 e 28",
            invalido.textos.joinToString("\n") { textos.de(it) }
        )
    }

    @Test
    fun `a frase que sai de criar e a de antes`() = runBlocking {
        val criar = CriarVersaoJornadaUseCase(repo, horarios, empregos)

        coEvery { empregos.buscarAtivos() } returns emptyList()
        assertEquals(
            "Nenhum emprego ativo encontrado. Configure um emprego antes de criar versões de jornada.",
            fraseDaFalha(criar(CriarVersaoJornadaUseCase.Params(dataInicio = inicio)))
        )

        coEvery { empregos.buscarAtivos() } returns listOf(mockk(relaxed = true) { every { id } returns 1L })
        coEvery { repo.buscarPorEmprego(1L) } returns listOf(versao())
        assertEquals(
            "O período informado conflita com a versão 3 (10/01/2026 até 10/02/2026).",
            fraseDaFalha(criar(CriarVersaoJornadaUseCase.Params(dataInicio = inicio)))
        )

        assertEquals(
            "O adicional de hora extra deve ficar entre 0% e 300% (recebido: 301%).",
            fraseDaFalha(criar(CriarVersaoJornadaUseCase.Params(dataInicio = inicio, adicionalHoraExtraPercentual = 301)))
        )

        coEvery { repo.buscarPorEmprego(1L) } throws IllegalStateException("Banco indisponível")
        assertEquals("Banco indisponível", fraseDaFalha(criar(CriarVersaoJornadaUseCase.Params(dataInicio = inicio))))

        coEvery { repo.buscarPorEmprego(1L) } throws IllegalStateException()
        assertEquals("Erro desconhecido", fraseDaFalha(criar(CriarVersaoJornadaUseCase.Params(dataInicio = inicio))))
    }

    @Test
    fun `a frase que sai de atualizar e a de antes`() = runBlocking {
        val atualizar = AtualizarVersaoJornadaUseCase(repo)
        val params = AtualizarVersaoJornadaUseCase.Params(versaoId = 5, dataInicio = inicio)

        coEvery { repo.buscarPorId(5L) } returns null
        assertEquals("Versão de jornada não encontrada.", fraseDaFalha(atualizar(params)))

        coEvery { repo.buscarPorId(5L) } returns versao()
        coEvery { repo.buscarPorEmprego(1L) } returns listOf(versao(), versao(id = 6, numero = 4, fim = null))
        assertEquals(
            "O período informado conflita com a versão 4 (10/01/2026 em diante).",
            fraseDaFalha(atualizar(params))
        )

        assertEquals(
            "O divisor da hora mensal deve ficar entre 1 e 400 (recebido: 0).",
            fraseDaFalha(atualizar(params.copy(divisorHoraMensal = 0)))
        )

        coEvery { repo.buscarPorId(5L) } throws IllegalStateException("Banco indisponível")
        assertEquals("Banco indisponível", fraseDaFalha(atualizar(params)))

        coEvery { repo.buscarPorId(5L) } throws IllegalStateException()
        assertEquals("Erro desconhecido", fraseDaFalha(atualizar(params)))
    }

    @Test
    fun `a frase que sai de excluir e a de antes`() = runBlocking {
        val excluir = ExcluirVersaoJornadaUseCase(repo, horarios)

        coEvery { repo.buscarPorId(5L) } returns null
        assertEquals("Versão de jornada não encontrada.", fraseDaFalha(excluir(5L)))

        coEvery { repo.buscarPorId(5L) } returns versao()
        coEvery { repo.buscarPorEmprego(1L) } returns listOf(versao())
        assertEquals(
            "Não é possível excluir a única versão de jornada. Crie outra versão antes de excluir esta.",
            fraseDaFalha(excluir(5L))
        )

        coEvery { repo.buscarPorEmprego(1L) } throws IllegalStateException("Banco indisponível")
        assertEquals("Banco indisponível", fraseDaFalha(excluir(5L)))

        coEvery { repo.buscarPorEmprego(1L) } throws IllegalStateException()
        assertEquals("Erro desconhecido", fraseDaFalha(excluir(5L)))
    }
}
