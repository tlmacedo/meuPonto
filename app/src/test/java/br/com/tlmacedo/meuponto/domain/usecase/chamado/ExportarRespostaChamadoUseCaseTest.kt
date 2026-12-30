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
import br.com.tlmacedo.meuponto.domain.model.chamado.TIPO_CHAMADO_RESPOSTA_USUARIO
import br.com.tlmacedo.meuponto.domain.repository.ChamadoRepository
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.LocalDateTime

class ExportarRespostaChamadoUseCaseTest {

    private val chamadoRepository = mockk<ChamadoRepository>()
    private val chamadoPackageService = mockk<ChamadoPackageService>()
    private val chamadoUsuarioResolver = mockk<ChamadoUsuarioResolver>()

    private val useCase = ExportarRespostaChamadoUseCase(
        chamadoRepository = chamadoRepository,
        chamadoPackageService = chamadoPackageService,
        chamadoUsuarioResolver = chamadoUsuarioResolver
    )

    @Test
    fun `executar cria zip de resposta com anexos e tipo correto`() = runTest {
        val chamado = chamado(status = StatusChamado.AGUARDANDO_USUARIO, sequenciaSync = 2)
        val usuario = Usuario(id = "1", nome = "Usuário", email = "usuario@test.com")
        val anexo = mockk<Uri>()
        val paramsSlot = slot<ChamadoPackageParams>()
        val pacote = ChamadoPackageResult(
            fileName = "resposta.zip",
            uri = mockk()
        )

        coEvery { chamadoRepository.buscarPorId(1L) } returns chamado
        coEvery { chamadoRepository.buscarHistorico(1L) } returns emptyList()
        coEvery {
            chamadoRepository.atualizarStatus(
                any(),
                any(),
                any()
            )
        } returns Result.success(chamado)
        coEvery { chamadoUsuarioResolver.resolver() } returns usuario
        every { chamadoPackageService.criarPacote(capture(paramsSlot)) } returns pacote

        val resultado = useCase.executar(
            chamadoId = 1L,
            descricaoAdicional = "Segue log solicitado",
            novosAnexos = listOf(anexo)
        )

        assertThat(resultado.getOrThrow()).isEqualTo(pacote)
        assertThat(paramsSlot.captured.tipo).isEqualTo(TIPO_CHAMADO_RESPOSTA_USUARIO)
        assertThat(paramsSlot.captured.sequencia).isEqualTo(3)
        assertThat(paramsSlot.captured.descricao).isEqualTo("Segue log solicitado")
        assertThat(paramsSlot.captured.anexos).containsExactly(anexo)
    }

    @Test
    fun `executar falha quando chamado nao esta aguardando usuario`() = runTest {
        coEvery { chamadoRepository.buscarPorId(1L) } returns chamado(StatusChamado.ABERTO)

        val resultado = useCase.executar(1L, "Resposta", emptyList())

        assertThat(resultado.isFailure).isTrue()
        assertThat((resultado.exceptionOrNull() as FalhaDominio).texto).isEqualTo(TextoChamado.RESPOSTA_NAO_PERMITIDA.texto(StatusChamado.ABERTO.texto()))
    }

    private fun chamado(
        status: StatusChamado,
        sequenciaSync: Int = 0
    ) = Chamado(
        id = 1L,
        identificador = "CHM-001",
        titulo = "Erro no app",
        descricao = "Descrição",
        categoria = CategoriaChamado.BUG,
        prioridade = PrioridadeChamado.ALTA,
        status = status,
        empregoId = null,
        usuarioEmail = "usuario@test.com",
        usuarioNome = "Usuário",
        resposta = null,
        criadoEm = LocalDateTime.of(2026, 5, 23, 12, 0),
        atualizadoEm = LocalDateTime.of(2026, 5, 23, 12, 0),
        tokenSync = "token",
        sequenciaSync = sequenciaSync
    )
}
