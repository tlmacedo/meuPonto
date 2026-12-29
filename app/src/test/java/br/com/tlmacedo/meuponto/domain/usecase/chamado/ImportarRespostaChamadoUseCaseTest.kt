package br.com.tlmacedo.meuponto.domain.usecase.chamado

import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoParsedPackage
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoRespostaParser
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.ChamadoEnvelopeV2
import br.com.tlmacedo.meuponto.domain.model.chamado.ChamadoPacoteAppInfo
import br.com.tlmacedo.meuponto.domain.model.chamado.ChamadoPacotePayload
import br.com.tlmacedo.meuponto.domain.model.chamado.DESTINO_APP_MOBILE
import br.com.tlmacedo.meuponto.domain.model.chamado.ManifestEntrada
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.RespostaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.RetornoAnaliseV2
import br.com.tlmacedo.meuponto.domain.model.chamado.RetornoChamadoV2
import br.com.tlmacedo.meuponto.domain.model.chamado.RetornoMensagemUsuarioV2
import br.com.tlmacedo.meuponto.domain.model.chamado.RetornoResolucaoV2
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.TIPO_PACOTE_CHAMADO_USUARIO
import br.com.tlmacedo.meuponto.domain.model.chamado.TIPO_PACOTE_PREENCHIMENTO_RETORNO
import br.com.tlmacedo.meuponto.domain.model.chamado.TIPO_PACOTE_RETORNO_CHAMADO
import br.com.tlmacedo.meuponto.domain.repository.ChamadoRepository
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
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
        status = StatusChamado.ABERTO,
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
        every { parser.parsear(any()) } returns Result.success(pacoteLegado(manifest))

        val resultado = useCase.parsear(mockk())

        assertThat(resultado.isSuccess).isTrue()
        val resposta = resultado.getOrThrow()
        assertThat(resposta.identificador).isEqualTo(identificadorTeste)
        assertThat(resposta.novoStatus).isEqualTo(StatusChamado.AGUARDANDO_USUARIO)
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
            every { parser.parsear(any()) } returns Result.success(pacoteLegado(manifest))

            val resultado = useCase.parsear(mockk())

            assertThat(resultado.isSuccess).isTrue()
            val resposta = resultado.getOrThrow()
            assertThat(resposta.solucaoDisponivelVersionName).isNull()
            assertThat(resposta.solucaoDisponivelVersionCode).isNull()
            assertThat(resposta.supportRevision).isNull()
            assertThat(resposta.documentoHumano).isNull()
        }

    @Test
    fun `parsear deve falhar quando tipo for diferente de RESPOSTA_SUPORTE`() = runTest {
        val manifest = manifestEntradaValido().copy(tipo = "CHAMADO_USUARIO")
        every { parser.parsear(any()) } returns Result.success(pacoteLegado(manifest))

        val resultado = useCase.parsear(mockk())

        assertThat(resultado.isFailure).isTrue()
        assertThat((resultado.exceptionOrNull() as FalhaDominio).texto).isEqualTo(TextoChamado.TIPO_DOCUMENTO_INVALIDO.texto())
    }

    @Test
    fun `parsear deve falhar quando versao for maior que suportada`() = runTest {
        val manifest = manifestEntradaValido().copy(versao = 999)
        every { parser.parsear(any()) } returns Result.success(pacoteLegado(manifest))

        val resultado = useCase.parsear(mockk())

        assertThat(resultado.isFailure).isTrue()
        assertThat((resultado.exceptionOrNull() as FalhaDominio).texto).isEqualTo(TextoChamado.VERSAO_PROTOCOLO_NAO_SUPORTADA.texto())
    }

    @Test
    fun `parsear deve falhar quando status for invalido`() = runTest {
        val manifest = manifestEntradaValido().copy(novoStatus = "STATUS_INEXISTENTE")
        every { parser.parsear(any()) } returns Result.success(pacoteLegado(manifest))

        val resultado = useCase.parsear(mockk())

        assertThat(resultado.isFailure).isTrue()
        assertThat((resultado.exceptionOrNull() as FalhaDominio).texto).isEqualTo(TextoChamado.STATUS_INVALIDO.texto())
    }

    @Test
    fun `parsear deve falhar quando identificador for nulo`() = runTest {
        val manifest = manifestEntradaValido().copy(identificador = null)
        every { parser.parsear(any()) } returns Result.success(pacoteLegado(manifest))

        val resultado = useCase.parsear(mockk())

        assertThat(resultado.isFailure).isTrue()
        assertThat((resultado.exceptionOrNull() as FalhaDominio).texto).isEqualTo(TextoChamado.RESPOSTA_SEM_IDENTIFICADOR.texto())
    }

    @Test
    fun `parsear deve falhar quando parser retornar erro`() = runTest {
        every { parser.parsear(any()) } returns Result.failure(Exception("Arquivo corrompido"))

        val resultado = useCase.parsear(mockk())

        assertThat(resultado.isFailure).isTrue()
    }

    @Test
    fun `parsear deve aceitar retorno V2 via chamado json`() = runTest {
        every { parser.parsear(any()) } returns Result.success(pacoteV2())

        val resultado = useCase.parsear(mockk())

        assertThat(resultado.isSuccess).isTrue()
        val resposta = resultado.getOrThrow()
        assertThat(resposta.identificador).isEqualTo(identificadorTeste)
        assertThat(resposta.novoStatus).isEqualTo(StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO)
        assertThat(resposta.sequencia).isEqualTo(4)
        assertThat(resposta.supportRevision).isEqualTo(2)
        assertThat(resposta.solucaoDisponivelVersionCode).isEqualTo(17)
        assertThat(resposta.tituloMensagemUsuario).isEqualTo("Chamado resolvido pela equipe")
        assertThat(resposta.proximaAcao).contains("Atualize o app")
        assertThat(resposta.documentoHumano).contains("Resumo em markdown")
        assertThat(resposta.comentarios).contains("Correção aplicada no agendador")
        assertThat(resposta.tokenSync).isEqualTo(tokenSyncValido)
    }

    @Test
    fun `parsear deve recusar pacote destinado ao desktop`() = runTest {
        every { parser.parsear(any()) } returns Result.success(
            pacoteV2(
                envelope = envelopeV2(tipoPacote = TIPO_PACOTE_CHAMADO_USUARIO)
            )
        )

        val resultado = useCase.parsear(mockk())

        assertThat(resultado.isFailure).isTrue()
        assertThat((resultado.exceptionOrNull() as FalhaDominio).texto).isEqualTo(TextoChamado.PACOTE_PARA_EQUIPE.texto())
    }

    @Test
    fun `parsear deve recusar preenchimento retorno chamado`() = runTest {
        every { parser.parsear(any()) } returns Result.success(
            pacoteV2(
                envelope = envelopeV2(tipoPacote = TIPO_PACOTE_PREENCHIMENTO_RETORNO)
            )
        )

        val resultado = useCase.parsear(mockk())

        assertThat(resultado.isFailure).isTrue()
        assertThat((resultado.exceptionOrNull() as FalhaDominio).texto).isEqualTo(TextoChamado.PACOTE_PARA_DESKTOP.texto())
    }

    // ── aplicar ───────────────────────────────────────────────────────────────

    @Test
    fun `aplicar deve atualizar chamado quando tokens correspondem e sequencia e valida`() = runTest {
        val resposta = respostaChamadoValida()
        val chamadoAtualizado = chamadoBase.copy(status = StatusChamado.AGUARDANDO_USUARIO)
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
        assertThat((resultado.exceptionOrNull() as FalhaDominio).texto).isEqualTo(TextoChamado.PACOTE_NAO_CORRESPONDE.texto())
        coVerify(exactly = 0) { chamadoRepository.aplicarResposta(any(), any()) }
    }

    @Test
    fun `aplicar deve falhar quando sequencia for menor ou igual a sequenciaSync`() = runTest {
        val chamadoComSequencia3 = chamadoBase.copy(sequenciaSync = 3)
        val resposta = respostaChamadoValida().copy(sequencia = 2) // sequencia < sequenciaSync
        coEvery { chamadoRepository.buscarPorId(1L) } returns chamadoComSequencia3

        val resultado = useCase.aplicar(1L, resposta)

        assertThat(resultado.isFailure).isTrue()
        assertThat((resultado.exceptionOrNull() as FalhaDominio).texto).isEqualTo(TextoChamado.PACOTE_JA_IMPORTADO.texto())
        coVerify(exactly = 0) { chamadoRepository.aplicarResposta(any(), any()) }
    }

    @Test
    fun `aplicar deve falhar quando identificador nao corresponde ao chamado`() = runTest {
        val resposta = respostaChamadoValida().copy(identificador = "CHM-OUTRO-ID")
        coEvery { chamadoRepository.buscarPorId(1L) } returns chamadoBase

        val resultado = useCase.aplicar(1L, resposta)

        assertThat(resultado.isFailure).isTrue()
        assertThat((resultado.exceptionOrNull() as FalhaDominio).texto).isEqualTo(TextoChamado.RETORNO_DE_OUTRO_CHAMADO.texto(resposta.identificador))
        coVerify(exactly = 0) { chamadoRepository.aplicarResposta(any(), any()) }
    }

    @Test
    fun `aplicar deve falhar quando chamado nao for encontrado`() = runTest {
        val resposta = respostaChamadoValida()
        coEvery { chamadoRepository.buscarPorId(99L) } returns null

        val resultado = useCase.aplicar(99L, resposta)

        assertThat(resultado.isFailure).isTrue()
        assertThat((resultado.exceptionOrNull() as FalhaDominio).texto).isEqualTo(TextoChamado.RETORNO_DE_OUTRO_CHAMADO.texto(resposta.identificador))
    }

    @Test
    fun `aplicar deve falhar quando chamado nao tem tokenSync`() = runTest {
        val chamadoSemToken = chamadoBase.copy(tokenSync = "")
        val resposta = respostaChamadoValida()
        coEvery { chamadoRepository.buscarPorId(1L) } returns chamadoSemToken

        val resultado = useCase.aplicar(1L, resposta)

        assertThat(resultado.isFailure).isTrue()
        assertThat((resultado.exceptionOrNull() as FalhaDominio).texto).isEqualTo(TextoChamado.PACOTE_NAO_CORRESPONDE.texto())
    }

    @Test
    fun `aplicar deve falhar para chamado fechado`() = runTest {
        val resposta = respostaChamadoValida()
        coEvery { chamadoRepository.buscarPorId(1L) } returns chamadoBase.copy(status = StatusChamado.RESOLVIDO)

        val resultado = useCase.aplicar(1L, resposta)

        assertThat(resultado.isFailure).isTrue()
        assertThat((resultado.exceptionOrNull() as FalhaDominio).texto).isEqualTo(TextoChamado.CHAMADO_FECHADO.texto())
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun manifestEntradaValido() = ManifestEntrada(
        versao = 2,
        tipo = "RESPOSTA_SUPORTE",
        identificador = identificadorTeste,
        sequencia = 2,
        tokenSync = tokenSyncValido,
        novoStatus = "AGUARDANDO_USUARIO",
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
        novoStatus = StatusChamado.AGUARDANDO_USUARIO,
        supportStatus = "EM_PROGRESSO",
        mensagem = "Estamos trabalhando no seu chamado.",
        comentarios = listOf("Por favor aguarde."),
        solicitacoes = emptyList(),
        respondidoPor = "Equipe MeuPonto",
        processadoEm = LocalDateTime.now()
    )

    private fun pacoteLegado(manifest: ManifestEntrada) = ChamadoParsedPackage(
        envelopeV2 = null,
        retornoV2 = null,
        manifestEntrada = manifest,
        documentoHumano = null,
        entryNames = listOf("manifest.json")
    )

    private fun pacoteV2(
        envelope: ChamadoEnvelopeV2 = envelopeV2(),
        retorno: RetornoChamadoV2 = retornoV2(),
        manifest: ManifestEntrada = manifestEntradaValido()
    ) = ChamadoParsedPackage(
        envelopeV2 = envelope,
        retornoV2 = retorno,
        manifestEntrada = manifest,
        documentoHumano = "Resumo em markdown do atendimento.",
        entryNames = listOf("chamado.json", "retorno_chamado.json", "manifest.json")
    )

    private fun envelopeV2(tipoPacote: String = TIPO_PACOTE_RETORNO_CHAMADO) = ChamadoEnvelopeV2(
        tipoPacote = tipoPacote,
        chamadoId = identificadorTeste,
        titulo = "Erro no app",
        slug = "erro_no_app",
        packageRevision = 4,
        geradoEm = "2026-05-23T15:00:00",
        origem = "APP_DESKTOP",
        destino = DESTINO_APP_MOBILE,
        app = ChamadoPacoteAppInfo(
            nome = "Meu Ponto",
            packageName = "br.com.tlmacedo.meuponto",
            versaoOrigem = "1.2.16",
            codigoVersaoOrigem = 16
        ),
        payload = ChamadoPacotePayload(
            arquivoPrincipal = "retorno_chamado.json",
            historico = "historico.json"
        )
    )

    private fun retornoV2() = RetornoChamadoV2(
        chamadoId = identificadorTeste,
        packageRevision = 4,
        supportRevision = 2,
        tokenSync = tokenSyncValido,
        supportStatus = StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO.name,
        respondidoPor = "Equipe MeuPonto",
        respondidoEm = "2026-05-23T15:00:00",
        analise = RetornoAnaliseV2(
            resumo = "Chamado resolvido pela equipe.",
            causaRaiz = "Rotina de reagendamento não era disparada.",
            notasTecnicas = listOf("Correção aplicada no agendador")
        ),
        resolucao = RetornoResolucaoV2(
            fixedInVersionName = "1.2.17",
            fixedInVersionCode = 17
        ),
        mensagemUsuario = RetornoMensagemUsuarioV2(
            titulo = "Chamado resolvido pela equipe",
            mensagem = "A correção foi implementada na versão 1.2.17.",
            proximaAcao = "Atualize o app e teste novamente."
        )
    )
}
