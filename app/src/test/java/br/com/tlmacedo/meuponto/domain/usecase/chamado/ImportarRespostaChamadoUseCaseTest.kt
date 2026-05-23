package br.com.tlmacedo.meuponto.domain.usecase.chamado

import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoRespostaParser
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.ManifestEntrada
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.RespostaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.domain.repository.ChamadoRepository
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime

class ImportarRespostaChamadoUseCaseTest {

    private lateinit var useCase: ImportarRespostaChamadoUseCase
    private val chamadoRepository = mockk<ChamadoRepository>()
    private val parser = mockk<ChamadoRespostaParser>()

    private val identificadorTeste = "CHM-20260523-ABCD1234"
    private val tokenSyncValido = "token_hmac_valido"
    private val chamadoBase = Chamado(
        id = 1L,
        identificador = identificadorTeste,
        titulo = "Erro no app",
        descricao = "Descrição do erro",
        categoria = CategoriaChamado.BUG,
        prioridade = PrioridadeChamado.ALTA,
        status = StatusChamado.EM_ANALISE,
        usuarioEmail = "usuario@test.com",
        usuarioNome = "Usuário Teste",
        resposta = null,
        criadoEm = LocalDateTime.now().minusDays(1),
        atualizadoEm = LocalDateTime.now().minusDays(1),
        empregoId = null,
        tokenSync = tokenSyncValido,
        sequenciaSync = 1
    )

    @Before
    fun setUp() {
        useCase = ImportarRespostaChamadoUseCase(chamadoRepository, parser)
    }

    // ── parsear ───────────────────────────────────────────────────────────────

    @Test
    fun `parsear deve retornar RespostaChamado quando manifest valido`() = runTest {
        val manifest = manifestEntradaValido()
        every { parser.parsear(any()) } returns Result.success(manifest)

        val resultado = useCase.parsear(mockk())

        assertThat(resultado.isSuccess).isTrue()
        val resposta = resultado.getOrThrow()
        assertThat(resposta.identificador).isEqualTo(identificadorTeste)
        assertThat(resposta.novoStatus).isEqualTo(StatusChamado.EM_PROGRESSO)
        assertThat(resposta.sequencia).isEqualTo(2)
        assertThat(resposta.tokenSync).isEqualTo(tokenSyncValido)
        assertThat(resposta.solucaoDisponivelVersionName).isEqualTo("1.2.10")
        assertThat(resposta.solucaoDisponivelVersionCode).isEqualTo(10)
    }

    @Test
    fun `parsear deve manter compatibilidade quando manifest nao informa versao da solucao`() =
        runTest {
            val manifest = manifestEntradaValido().copy(
                solucaoDisponivelVersionName = null,
                solucaoDisponivelVersionCode = null
            )
            every { parser.parsear(any()) } returns Result.success(manifest)

            val resultado = useCase.parsear(mockk())

            assertThat(resultado.isSuccess).isTrue()
            val resposta = resultado.getOrThrow()
            assertThat(resposta.solucaoDisponivelVersionName).isNull()
            assertThat(resposta.solucaoDisponivelVersionCode).isNull()
    }

    @Test
    fun `parsear deve falhar quando tipo for diferente de RESPOSTA_SUPORTE`() = runTest {
        val manifest = manifestEntradaValido().copy(tipo = "CHAMADO_USUARIO")
        every { parser.parsear(any()) } returns Result.success(manifest)

        val resultado = useCase.parsear(mockk())

        assertThat(resultado.isFailure).isTrue()
        assertThat(resultado.exceptionOrNull()?.message).contains("Tipo de documento inválido")
    }

    @Test
    fun `parsear deve falhar quando versao for maior que suportada`() = runTest {
        val manifest = manifestEntradaValido().copy(versao = 999)
        every { parser.parsear(any()) } returns Result.success(manifest)

        val resultado = useCase.parsear(mockk())

        assertThat(resultado.isFailure).isTrue()
        assertThat(resultado.exceptionOrNull()?.message).contains("Versão")
    }

    @Test
    fun `parsear deve falhar quando status for invalido`() = runTest {
        val manifest = manifestEntradaValido().copy(novoStatus = "STATUS_INEXISTENTE")
        every { parser.parsear(any()) } returns Result.success(manifest)

        val resultado = useCase.parsear(mockk())

        assertThat(resultado.isFailure).isTrue()
        assertThat(resultado.exceptionOrNull()?.message).contains("Status")
    }

    @Test
    fun `parsear deve falhar quando identificador for nulo`() = runTest {
        val manifest = manifestEntradaValido().copy(identificador = null)
        every { parser.parsear(any()) } returns Result.success(manifest)

        val resultado = useCase.parsear(mockk())

        assertThat(resultado.isFailure).isTrue()
        assertThat(resultado.exceptionOrNull()?.message).contains("identificador")
    }

    @Test
    fun `parsear deve falhar quando parser retornar erro`() = runTest {
        every { parser.parsear(any()) } returns Result.failure(Exception("Arquivo corrompido"))

        val resultado = useCase.parsear(mockk())

        assertThat(resultado.isFailure).isTrue()
    }

    // ── aplicar ───────────────────────────────────────────────────────────────

    @Test
    fun `aplicar deve atualizar chamado quando tokens correspondem e sequencia e valida`() = runTest {
        val resposta = respostaChamadoValida()
        val chamadoAtualizado = chamadoBase.copy(status = StatusChamado.EM_PROGRESSO)
        coEvery { chamadoRepository.buscarPorId(1L) } returns chamadoBase
        coEvery { chamadoRepository.aplicarResposta(1L, resposta) } returns Result.success(chamadoAtualizado)

        val resultado = useCase.aplicar(1L, resposta)

        assertThat(resultado.isSuccess).isTrue()
        coVerify { chamadoRepository.aplicarResposta(1L, resposta) }
    }

    @Test
    fun `aplicar deve falhar quando tokenSync nao corresponde`() = runTest {
        val resposta = respostaChamadoValida().copy(tokenSync = "token_errado")
        coEvery { chamadoRepository.buscarPorId(1L) } returns chamadoBase

        val resultado = useCase.aplicar(1L, resposta)

        assertThat(resultado.isFailure).isTrue()
        assertThat(resultado.exceptionOrNull()?.message).contains("Token de validação inválido")
        coVerify(exactly = 0) { chamadoRepository.aplicarResposta(any(), any()) }
    }

    @Test
    fun `aplicar deve falhar quando sequencia for menor ou igual a sequenciaSync`() = runTest {
        val chamadoComSequencia3 = chamadoBase.copy(sequenciaSync = 3)
        val resposta = respostaChamadoValida().copy(sequencia = 2) // sequencia < sequenciaSync
        coEvery { chamadoRepository.buscarPorId(1L) } returns chamadoComSequencia3

        val resultado = useCase.aplicar(1L, resposta)

        assertThat(resultado.isFailure).isTrue()
        assertThat(resultado.exceptionOrNull()?.message).contains("já foi importado")
        coVerify(exactly = 0) { chamadoRepository.aplicarResposta(any(), any()) }
    }

    @Test
    fun `aplicar deve falhar quando identificador nao corresponde ao chamado`() = runTest {
        val resposta = respostaChamadoValida().copy(identificador = "CHM-OUTRO-ID")
        coEvery { chamadoRepository.buscarPorId(1L) } returns chamadoBase

        val resultado = useCase.aplicar(1L, resposta)

        assertThat(resultado.isFailure).isTrue()
        assertThat(resultado.exceptionOrNull()?.message).contains("Identificador")
        coVerify(exactly = 0) { chamadoRepository.aplicarResposta(any(), any()) }
    }

    @Test
    fun `aplicar deve falhar quando chamado nao for encontrado`() = runTest {
        val resposta = respostaChamadoValida()
        coEvery { chamadoRepository.buscarPorId(99L) } returns null

        val resultado = useCase.aplicar(99L, resposta)

        assertThat(resultado.isFailure).isTrue()
        assertThat(resultado.exceptionOrNull()?.message).contains("não encontrado")
    }

    @Test
    fun `aplicar deve falhar quando chamado nao tem tokenSync`() = runTest {
        val chamadoSemToken = chamadoBase.copy(tokenSync = "")
        val resposta = respostaChamadoValida()
        coEvery { chamadoRepository.buscarPorId(1L) } returns chamadoSemToken

        val resultado = useCase.aplicar(1L, resposta)

        assertThat(resultado.isFailure).isTrue()
        assertThat(resultado.exceptionOrNull()?.message).contains("token de sincronização")
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun manifestEntradaValido() = ManifestEntrada(
        versao = 1,
        tipo = "RESPOSTA_SUPORTE",
        identificador = identificadorTeste,
        sequencia = 2,
        tokenSync = tokenSyncValido,
        novoStatus = "EM_PROGRESSO",
        mensagem = "Estamos trabalhando no seu chamado.",
        comentarios = listOf("Por favor aguarde."),
        solicitacoes = emptyList(),
        respondidoPor = "Equipe MeuPonto",
        processadoEm = "2026-05-23T15:00:00",
        solucaoDisponivelVersionName = "1.2.10",
        solucaoDisponivelVersionCode = 10
    )

    private fun respostaChamadoValida() = RespostaChamado(
        identificador = identificadorTeste,
        sequencia = 2,
        tokenSync = tokenSyncValido,
        novoStatus = StatusChamado.EM_PROGRESSO,
        mensagem = "Estamos trabalhando no seu chamado.",
        comentarios = listOf("Por favor aguarde."),
        solicitacoes = emptyList(),
        respondidoPor = "Equipe MeuPonto",
        processadoEm = LocalDateTime.now()
    )
}
