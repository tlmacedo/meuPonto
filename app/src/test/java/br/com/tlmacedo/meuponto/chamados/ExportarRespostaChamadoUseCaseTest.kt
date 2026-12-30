package br.com.tlmacedo.meuponto.chamados

import android.net.Uri
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoPackageParams
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoPackageResult
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoPackageService
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoUsuarioResolver
import br.com.tlmacedo.meuponto.domain.model.Usuario
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.TIPO_CHAMADO_RESPOSTA_USUARIO
import br.com.tlmacedo.meuponto.domain.repository.ChamadoRepository
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.chamado.ExportarRespostaChamadoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.chamado.TextoChamado
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime

class ExportarRespostaChamadoUseCaseTest {

    private lateinit var chamadoRepository: ChamadoRepository
    private lateinit var chamadoPackageService: ChamadoPackageService
    private lateinit var chamadoUsuarioResolver: ChamadoUsuarioResolver
    private lateinit var useCase: ExportarRespostaChamadoUseCase

    private val usuario = Usuario(
        id = "user-1",
        nome = "Usuário Teste",
        email = "usuario@teste.com"
    )

    @Before
    fun setup() {
        chamadoRepository = mockk(relaxed = true)
        chamadoPackageService = mockk()
        chamadoUsuarioResolver = mockk()

        useCase = ExportarRespostaChamadoUseCase(
            chamadoRepository = chamadoRepository,
            chamadoPackageService = chamadoPackageService,
            chamadoUsuarioResolver = chamadoUsuarioResolver
        )

        coEvery { chamadoUsuarioResolver.resolver() } returns usuario
    }

    @Test
    fun `deve bloquear resposta quando status nao permite`() = runTest {
        val chamado = chamado(status = StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO)
        coEvery { chamadoRepository.buscarPorId(chamado.id) } returns chamado

        val resultado = useCase.executar(
            chamadoId = chamado.id,
            descricaoAdicional = "teste",
            novosAnexos = emptyList()
        )

        assertThat(resultado.isFailure).isTrue()
        assertThat((resultado.exceptionOrNull() as FalhaDominio).texto).isEqualTo(TextoChamado.RESPOSTA_NAO_PERMITIDA.texto(StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO.texto()))

        coVerify(exactly = 0) {
            chamadoPackageService.criarPacote(any())
        }
    }

    @Test
    fun `deve responder solicitacao da equipe e mudar para respondido pelo usuario`() = runTest {
        val chamado = chamado(
            status = StatusChamado.AGUARDANDO_USUARIO,
            sequenciaSync = 2
        )
        val paramsSlot = slot<ChamadoPackageParams>()

        coEvery { chamadoRepository.buscarPorId(chamado.id) } returns chamado
        every { chamadoPackageService.criarPacote(capture(paramsSlot)) } returns pacoteResultado()
        coEvery {
            chamadoRepository.atualizarStatus(
                chamadoId = chamado.id,
                novoStatus = StatusChamado.RESPONDIDO_PELO_USUARIO,
                mensagem = match { it.contains("RESPOSTA_USUARIO_REGISTRADA") }
            )
        } returns Result.success(chamado.copy(status = StatusChamado.RESPONDIDO_PELO_USUARIO))

        val resultado = useCase.executar(
            chamadoId = chamado.id,
            descricaoAdicional = "Segue vídeo e logs solicitados.",
            novosAnexos = emptyList()
        )

        assertThat(resultado.isSuccess).isTrue()
        assertThat(paramsSlot.captured.identificador).isEqualTo(chamado.identificador)
        assertThat(paramsSlot.captured.tipo).isEqualTo(TIPO_CHAMADO_RESPOSTA_USUARIO)
        assertThat(paramsSlot.captured.sequencia).isEqualTo(3)
        assertThat(paramsSlot.captured.descricao).isEqualTo("Segue vídeo e logs solicitados.")

        coVerify {
            chamadoRepository.atualizarStatus(
                chamadoId = chamado.id,
                novoStatus = StatusChamado.RESPONDIDO_PELO_USUARIO,
                mensagem = match { it.contains("RESPOSTA_USUARIO_REGISTRADA") }
            )
        }
    }

    @Test
    fun `deve registrar nao resolvido quando solucao instalada aguarda teste`() = runTest {
        val chamado = chamado(
            status = StatusChamado.AGUARDANDO_VALIDACAO_USUARIO,
            sequenciaSync = 4
        )
        val paramsSlot = slot<ChamadoPackageParams>()

        coEvery { chamadoRepository.buscarPorId(chamado.id) } returns chamado
        every { chamadoPackageService.criarPacote(capture(paramsSlot)) } returns pacoteResultado()
        coEvery {
            chamadoRepository.atualizarStatus(
                chamadoId = chamado.id,
                novoStatus = StatusChamado.REABERTO,
                mensagem = match { it.contains("USUARIO_INFORMOU_NAO_RESOLVIDO") }
            )
        } returns Result.success(chamado.copy(status = StatusChamado.REABERTO))

        val resultado = useCase.executar(
            chamadoId = chamado.id,
            descricaoAdicional = "",
            novosAnexos = emptyList()
        )

        assertThat(resultado.isSuccess).isTrue()
        assertThat(paramsSlot.captured.sequencia).isEqualTo(5)
        assertThat(paramsSlot.captured.descricao)
            .contains("solução instalada não resolveu")

        coVerify {
            chamadoRepository.atualizarStatus(
                chamadoId = chamado.id,
                novoStatus = StatusChamado.REABERTO,
                mensagem = match { it.contains("USUARIO_INFORMOU_NAO_RESOLVIDO") }
            )
        }
    }

    @Test
    fun `deve permitir reexportar quando chamado esta reaberto`() = runTest {
        val chamado = chamado(
            status = StatusChamado.REABERTO,
            sequenciaSync = 5
        )
        val paramsSlot = slot<ChamadoPackageParams>()

        coEvery { chamadoRepository.buscarPorId(chamado.id) } returns chamado
        every { chamadoPackageService.criarPacote(capture(paramsSlot)) } returns pacoteResultado()
        coEvery {
            chamadoRepository.atualizarStatus(
                chamadoId = chamado.id,
                novoStatus = StatusChamado.REABERTO,
                mensagem = match { it.contains("USUARIO_INFORMOU_NAO_RESOLVIDO") }
            )
        } returns Result.success(chamado)

        val resultado = useCase.executar(
            chamadoId = chamado.id,
            descricaoAdicional = "Mesmo após atualizar, o problema continua.",
            novosAnexos = emptyList()
        )

        assertThat(resultado.isSuccess).isTrue()
        assertThat(paramsSlot.captured.sequencia).isEqualTo(6)
        assertThat(paramsSlot.captured.descricao)
            .isEqualTo("Mesmo após atualizar, o problema continua.")

        coVerify(exactly = 0) {
            chamadoRepository.atualizarStatus(
                chamadoId = any(),
                novoStatus = any(),
                mensagem = any()
            )
        }
    }

    @Test
    fun `deve falhar quando chamado nao possui token sync`() = runTest {
        val chamado = chamado(
            status = StatusChamado.AGUARDANDO_USUARIO,
            tokenSync = ""
        )
        coEvery { chamadoRepository.buscarPorId(chamado.id) } returns chamado

        val resultado = useCase.executar(
            chamadoId = chamado.id,
            descricaoAdicional = "teste",
            novosAnexos = emptyList()
        )

        assertThat(resultado.isFailure).isTrue()
        assertThat((resultado.exceptionOrNull() as FalhaDominio).texto).isEqualTo(TextoChamado.SEM_TOKEN_SINCRONIZACAO.texto())

        coVerify(exactly = 0) {
            chamadoPackageService.criarPacote(any())
        }
    }

    private fun chamado(
        status: StatusChamado,
        sequenciaSync: Int = 1,
        tokenSync: String = "TOKEN_SYNC_TESTE"
    ): Chamado {
        return Chamado(
            id = 10L,
            identificador = "CHM-20260523-92595894",
            titulo = "play store não atualiza",
            descricao = "Descrição do chamado",
            passosParaReproduzir = "Abrir atualização e verificar",
            deviceInfo = null,
            categoria = CategoriaChamado.SUPORTE,
            prioridade = PrioridadeChamado.ALTA,
            status = status,
            empregoId = null,
            usuarioEmail = "usuario@teste.com",
            usuarioNome = "Usuário Teste",
            resposta = null,
            anexos = null,
            criadoEm = LocalDateTime.of(2026, 5, 23, 23, 53),
            atualizadoEm = LocalDateTime.of(2026, 5, 23, 23, 54),
            tokenSync = tokenSync,
            sequenciaSync = sequenciaSync,
            solucaoDisponivelVersionName = "1.2.14",
            solucaoDisponivelVersionCode = 14
        )
    }

    private fun pacoteResultado(): ChamadoPackageResult {
        return ChamadoPackageResult(
            fileName = "CHM-20260523-92595894_play_store_nao_atualiza_rev02.zip",
            uri = mockk<Uri>(relaxed = true)
        )
    }
}
