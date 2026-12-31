package br.com.tlmacedo.meuponto.domain.usecase.versaojornada

import br.com.tlmacedo.meuponto.data.local.database.dao.HorarioDiaSemanaDao
import br.com.tlmacedo.meuponto.data.local.database.dao.VersaoJornadaDao
import br.com.tlmacedo.meuponto.data.local.database.entity.toEntity
import br.com.tlmacedo.meuponto.data.repository.VersaoJornadaRepositoryImpl
import br.com.tlmacedo.meuponto.domain.model.AuditLog
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.repository.AuditLogRepository
import br.com.tlmacedo.meuponto.domain.service.AuditService
import br.com.tlmacedo.meuponto.presentation.screen.onboarding.OnboardingUiState
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

/**
 * Trava dos textos GRAVADOS de jornada (C-88, PR 3): ficam em português fixo, no próprio código, e não podem
 * virar recurso nem mudar um caractere enquanto o plano dos gravados não chegar.
 *
 * - Motivos de auditoria da versão de jornada (`VersaoJornadaRepositoryImpl`): vão para `audit_logs.motivo`.
 *   Nenhum deles lê o título nem o período da versão, que este PR levou para recurso.
 * - Descrições automáticas gravadas em `versoes_jornada.descricao`: "Configuração inicial" (`CriarEmpregoUseCase`,
 *   também travada em `TextoGravadoEmpregoFeriadoTest`) e "Jornada Inicial" (onboarding). Depois de gravadas, a
 *   tela mostra a descrição como está, igual à que a pessoa digita.
 *
 * Os valores esperados são literais copiados do código de antes da migração.
 */
class TextoGravadoJornadaTest {

    private val raiz = File("src/main/java/br/com/tlmacedo/meuponto")

    private fun fonte(arquivo: String): String = File(raiz, arquivo).also {
        assertTrue("fonte não encontrada: ${it.path}", it.isFile)
    }.readText()

    private val logs = mutableListOf<AuditLog>()
    private val versoes = mockk<VersaoJornadaDao>(relaxed = true)
    private val horarios = mockk<HorarioDiaSemanaDao>(relaxed = true)
    private val repositorio = run {
        val auditoria = mockk<AuditLogRepository>()
        coEvery { auditoria.inserir(capture(logs)) } returns 1L
        VersaoJornadaRepositoryImpl(versoes, horarios, AuditService(auditoria))
    }

    private val versao = VersaoJornada(
        id = 5, empregoId = 7, dataInicio = LocalDate.of(2026, 1, 10), numeroVersao = 3,
        descricao = "Configuração inicial"
    )

    @Test
    fun `motivos de auditoria de inserir, atualizar e excluir a versao nao mudam`() = runTest {
        coEvery { versoes.inserir(any()) } returns 5L
        coEvery { versoes.buscarPorId(any()) } returns null

        repositorio.inserir(versao)
        repositorio.atualizar(versao)
        repositorio.excluir(versao)

        assertEquals(
            listOf(
                "Versão de jornada v3 criada (início: 10/01/2026)",
                "Versão de jornada v3 atualizada",
                "Versão de jornada v3 excluída",
            ),
            logs.map { it.motivo }
        )
    }

    @Test
    fun `motivos de auditoria de criar nova versao copiando da anterior nao mudam`() = runTest {
        coEvery { versoes.buscarVersaoAnterior(7, any()) } returns versao.toEntity()
        coEvery { versoes.buscarProximaVersao(7, any()) } returns null
        coEvery { versoes.buscarMaiorNumeroVersao(7) } returns 3
        coEvery { versoes.inserir(any()) } returns 9L
        coEvery { horarios.buscarPorVersaoJornada(any()) } returns emptyList()

        repositorio.criarNovaVersao(
            empregoId = 7, dataInicio = LocalDate.of(2026, 3, 1), descricao = null, copiarDaVersaoAnterior = true
        )

        assertEquals(
            listOf(
                "Versão v3 ajustada para encerrar em 28/02/2026",
                "Nova versão v4 criada (início: 01/03/2026) - Copiada da v3",
            ),
            logs.map { it.motivo }
        )
        assertEquals("dataFim=null", logs[0].dadosAnteriores)
        assertEquals("dataFim=28/02/2026", logs[0].dadosNovos)
    }

    @Test
    fun `motivo de auditoria de criar nova versao sem copiar nao muda`() = runTest {
        coEvery { versoes.buscarVersaoAnterior(7, any()) } returns null
        coEvery { versoes.buscarProximaVersao(7, any()) } returns null
        coEvery { versoes.buscarMaiorNumeroVersao(7) } returns null
        coEvery { versoes.inserir(any()) } returns 9L

        repositorio.criarNovaVersao(
            empregoId = 7, dataInicio = LocalDate.of(2026, 3, 1), descricao = null, copiarDaVersaoAnterior = false
        )

        assertEquals(listOf("Nova versão v1 criada (início: 01/03/2026)"), logs.map { it.motivo })
    }

    @Test
    fun `as descricoes automaticas gravadas na versao de jornada continuam literais e iguais`() {
        assertTrue(
            fonte("domain/usecase/emprego/CriarEmpregoUseCase.kt").contains("descricao = \"Configuração inicial\",")
        )
        val onboarding = fonte("presentation/screen/onboarding/OnboardingViewModel.kt")
        assertEquals("Jornada Inicial", OnboardingUiState().versaoDescricao)
        assertTrue(onboarding.contains("val versaoDescricao: String = DESCRICAO_JORNADA_INICIAL_GRAVADA,"))
        assertTrue(onboarding.contains("descricao = state.versaoDescricao.ifBlank { DESCRICAO_JORNADA_INICIAL_GRAVADA },"))
        assertTrue(
            fonte("presentation/screen/onboarding/OnboardingTextosGravados.kt")
                .contains("const val DESCRICAO_JORNADA_INICIAL_GRAVADA = \"Jornada Inicial\"")
        )
    }

    @Test
    fun `a descricao gravada entra no titulo como esta, sem passar por recurso`() {
        // O título leva a descrição como argumento: o texto gravado não é traduzido nem comparado.
        assertEquals(listOf<Any>(3, "Configuração inicial"), versao.textoTitulo.args)
    }
}
