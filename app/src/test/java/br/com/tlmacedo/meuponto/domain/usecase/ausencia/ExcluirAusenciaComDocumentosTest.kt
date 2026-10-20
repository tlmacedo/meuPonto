package br.com.tlmacedo.meuponto.domain.usecase.ausencia

import com.google.common.truth.Truth.assertThat
import br.com.tlmacedo.meuponto.domain.model.ferias.DocumentoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDocumentoFerias
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.DocumentoFeriasRepository
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.exclusao.ExcluirAusenciaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.exclusao.ResultadoExcluirAusencia
import br.com.tlmacedo.meuponto.util.foto.DocumentoFeriasStorage
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ExcluirAusenciaComDocumentosTest {

    private val ausenciaRepo = mockk<AusenciaRepository>()
    private val docRepo = mockk<DocumentoFeriasRepository>()
    private val storage = mockk<DocumentoFeriasStorage>()
    private val useCase = ExcluirAusenciaUseCase(ausenciaRepo, docRepo, storage)

    private fun doc(id: Long) = DocumentoFerias(
        id = id, ausenciaId = 7, tipo = TipoDocumentoFerias.OUTRO, nome = null,
        arquivoPath = "ausencias/documentos_ferias/emprego_1/ausencia_7/doc_$id.pdf",
        mimeType = "application/pdf", tamanhoBytes = 1, hash = null
    )

    @Test
    fun `com 2 documentos apaga os arquivos e a ausencia`() = runTest {
        coEvery { docRepo.listarPorAusencia(7) } returns listOf(doc(1), doc(2))
        coEvery { ausenciaRepo.excluirPorId(7) } just runs
        coEvery { storage.remover(any()) } returns true

        val r = useCase(7)

        assertThat(r).isEqualTo(ResultadoExcluirAusencia.Sucesso)
        coVerify(exactly = 2) { storage.remover(any()) }
        coVerify(ordering = io.mockk.Ordering.ORDERED) {
            docRepo.listarPorAusencia(7)
            ausenciaRepo.excluirPorId(7)
            storage.remover(doc(1).arquivoPath)
        }
    }

    @Test
    fun `se um remover lanca excecao a ausencia ainda e excluida e o outro arquivo e tentado`() = runTest {
        coEvery { docRepo.listarPorAusencia(7) } returns listOf(doc(1), doc(2))
        coEvery { ausenciaRepo.excluirPorId(7) } just runs
        coEvery { storage.remover(doc(1).arquivoPath) } throws RuntimeException("io")
        coEvery { storage.remover(doc(2).arquivoPath) } returns true

        val r = useCase(7)

        assertThat(r).isEqualTo(ResultadoExcluirAusencia.Sucesso)
        coVerify(exactly = 1) { ausenciaRepo.excluirPorId(7) }
        coVerify(exactly = 1) { storage.remover(doc(2).arquivoPath) }
    }

    @Test
    fun `se listar documentos falha a ausencia ainda e excluida`() = runTest {
        coEvery { docRepo.listarPorAusencia(7) } throws RuntimeException("banco")
        coEvery { ausenciaRepo.excluirPorId(7) } just runs

        assertThat(useCase(7)).isEqualTo(ResultadoExcluirAusencia.Sucesso)
    }

    @Test
    fun `se a exclusao da ausencia falha os arquivos sao preservados`() = runTest {
        coEvery { docRepo.listarPorAusencia(7) } returns listOf(doc(1))
        coEvery { ausenciaRepo.excluirPorId(7) } throws RuntimeException("banco")

        assertThat(useCase(7)).isInstanceOf(ResultadoExcluirAusencia.Erro::class.java)
        coVerify(exactly = 0) { storage.remover(any()) }
    }

    @Test
    fun `ausencia sem documentos exclui como antes`() = runTest {
        coEvery { docRepo.listarPorAusencia(7) } returns emptyList()
        coEvery { ausenciaRepo.excluirPorId(7) } just runs

        assertThat(useCase(7)).isEqualTo(ResultadoExcluirAusencia.Sucesso)
        coVerify(exactly = 0) { storage.remover(any()) }
    }
}
