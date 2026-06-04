package br.com.tlmacedo.meuponto.domain.usecase.chamado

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
import br.com.tlmacedo.meuponto.domain.repository.ChamadoRepository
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

class ExportarPacoteChamadoUseCaseTest {

    private lateinit var chamadoRepository: ChamadoRepository
    private lateinit var chamadoPackageService: ChamadoPackageService
    private lateinit var chamadoUsuarioResolver: ChamadoUsuarioResolver
    private lateinit var useCase: ExportarPacoteChamadoUseCase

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

        useCase = ExportarPacoteChamadoUseCase(
            chamadoRepository = chamadoRepository,
            chamadoPackageService = chamadoPackageService,
            chamadoUsuarioResolver = chamadoUsuarioResolver
        )

        coEvery { chamadoUsuarioResolver.resolver() } returns usuario
        coEvery { chamadoRepository.buscarHistorico(any()) } returns emptyList()
    }

    @Test
    fun `deve marcar pacote exportado quando chamado estava aberto`() = runTest {
        val chamado = chamado(status = StatusChamado.ABERTO)
        val paramsSlot = slot<ChamadoPackageParams>()
        coEvery { chamadoRepository.buscarPorId(chamado.id) } returns chamado
        every { chamadoPackageService.criarPacote(capture(paramsSlot)) } returns pacoteResultado()
        coEvery {
            chamadoRepository.atualizarStatus(
                chamadoId = chamado.id,
                novoStatus = StatusChamado.PACOTE_EXPORTADO,
                mensagem = match { it.contains("PACOTE_EXPORTADO") }
            )
        } returns Result.success(chamado.copy(status = StatusChamado.PACOTE_EXPORTADO))

        val resultado = useCase.executar(chamado.id)

        assertThat(resultado.isSuccess).isTrue()
        assertThat(paramsSlot.captured.sequencia).isEqualTo(1)
        coVerify {
            chamadoRepository.atualizarStatus(
                chamadoId = chamado.id,
                novoStatus = StatusChamado.PACOTE_EXPORTADO,
                mensagem = match { it.contains("PACOTE_EXPORTADO") }
            )
        }
    }

    @Test
    fun `reexportar em enviado para equipe nao deve regredir status`() = runTest {
        val chamado = chamado(status = StatusChamado.ENVIADO_PARA_EQUIPE)
        coEvery { chamadoRepository.buscarPorId(chamado.id) } returns chamado
        every { chamadoPackageService.criarPacote(any()) } returns pacoteResultado()

        val resultado = useCase.executar(chamado.id)

        assertThat(resultado.isSuccess).isTrue()
        coVerify(exactly = 0) {
            chamadoRepository.atualizarStatus(
                chamadoId = any(),
                novoStatus = any(),
                mensagem = any()
            )
        }
    }

    @Test
    fun `reexportar em pacote exportado nao deve duplicar transicao`() = runTest {
        val chamado = chamado(status = StatusChamado.PACOTE_EXPORTADO)
        coEvery { chamadoRepository.buscarPorId(chamado.id) } returns chamado
        every { chamadoPackageService.criarPacote(any()) } returns pacoteResultado()

        val resultado = useCase.executar(chamado.id)

        assertThat(resultado.isSuccess).isTrue()
        coVerify(exactly = 0) {
            chamadoRepository.atualizarStatus(
                chamadoId = any(),
                novoStatus = any(),
                mensagem = any()
            )
        }
    }

    private fun chamado(status: StatusChamado): Chamado = Chamado(
        id = 11L,
        identificador = "CHM-20260604-TEST01",
        titulo = "Erro ao compartilhar pacote",
        descricao = "Descrição",
        categoria = CategoriaChamado.SUPORTE,
        prioridade = PrioridadeChamado.MEDIA,
        status = status,
        empregoId = null,
        usuarioEmail = usuario.email,
        usuarioNome = usuario.nome,
        resposta = null,
        criadoEm = LocalDateTime.of(2026, 6, 4, 10, 0),
        atualizadoEm = LocalDateTime.of(2026, 6, 4, 10, 5)
    )

    private fun pacoteResultado() = ChamadoPackageResult(
        fileName = "CHM-20260604-TEST01_erro_ao_compartilhar_pacote.zip",
        uri = mockk<Uri>(relaxed = true)
    )
}
