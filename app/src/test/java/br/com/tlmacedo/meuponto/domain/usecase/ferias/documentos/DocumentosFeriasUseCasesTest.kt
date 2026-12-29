package br.com.tlmacedo.meuponto.domain.usecase.ferias.documentos

import br.com.tlmacedo.meuponto.domain.usecase.ferias.TextoFerias
import br.com.tlmacedo.meuponto.domain.texto.texto
import android.net.Uri
import com.google.common.truth.Truth.assertThat
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ferias.DocumentoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDocumentoFerias
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.DocumentoFeriasRepository
import br.com.tlmacedo.meuponto.util.foto.DocumentoFeriasStorage
import br.com.tlmacedo.meuponto.util.foto.ResultadoArmazenamento
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.slot
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.LocalDate

class DocumentosFeriasUseCasesTest {

    private val ausenciaRepo = mockk<AusenciaRepository>()
    private val docRepo = mockk<DocumentoFeriasRepository>()
    private val storage = mockk<DocumentoFeriasStorage>()
    private val uri = mockk<Uri>()

    private fun ausencia(tipo: TipoAusencia) = Ausencia(
        id = 7, empregoId = 2, tipo = tipo,
        dataInicio = LocalDate.of(2026, 7, 1), dataFim = LocalDate.of(2026, 7, 30)
    )

    private fun doc(id: Long = 5) = DocumentoFerias(
        id = id, ausenciaId = 7, tipo = TipoDocumentoFerias.RECIBO_FERIAS, nome = null,
        arquivoPath = "ausencias/documentos_ferias/emprego_2/ausencia_7/doc_$id.pdf",
        mimeType = "application/pdf", tamanhoBytes = 10, hash = "h"
    )

    private val adicionar get() = AdicionarDocumentoFeriasUseCase(ausenciaRepo, docRepo, storage)

    @Test
    fun `adicionar a ausencia de outro tipo e recusado`() = runTest {
        coEvery { ausenciaRepo.buscarPorId(7) } returns ausencia(TipoAusencia.Atestado)

        val r = adicionar(7, TipoDocumentoFerias.OUTRO, null, uri)

        assertThat(r).isInstanceOf(ResultadoDocumento.Recusado::class.java)
        coVerify(exactly = 0) { storage.salvar(any(), any(), any()) }
    }

    @Test
    fun `excecao do banco ao buscar a ausencia vira Erro e nao salva arquivo`() = runTest {
        coEvery { ausenciaRepo.buscarPorId(7) } throws IllegalStateException("banco fechado")

        val r = adicionar(7, TipoDocumentoFerias.OUTRO, null, uri)

        assertThat(r).isEqualTo(ResultadoDocumento.Erro(TextoFerias.DOCUMENTO_SALVAR_FALHOU.texto()))
        coVerify(exactly = 0) { storage.salvar(any(), any(), any()) }
    }

    @Test(expected = kotlinx.coroutines.CancellationException::class)
    fun `cancelamento ao buscar a ausencia e relancado`() = runTest {
        coEvery { ausenciaRepo.buscarPorId(7) } throws kotlinx.coroutines.CancellationException("cancelado")
        adicionar(7, TipoDocumentoFerias.OUTRO, null, uri)
    }

    @Test
    fun `adicionar a ausencia inexistente e recusado`() = runTest {
        coEvery { ausenciaRepo.buscarPorId(7) } returns null

        assertThat(adicionar(7, TipoDocumentoFerias.OUTRO, null, uri))
            .isInstanceOf(ResultadoDocumento.Recusado::class.java)
    }

    @Test
    fun `adicionar grava a linha com tipo nome vazio como null mime tamanho e hash`() = runTest {
        coEvery { ausenciaRepo.buscarPorId(7) } returns ausencia(TipoAusencia.Ferias)
        coEvery { storage.salvar(uri, 2, 7) } returns
            ResultadoArmazenamento.Salvo("caminho/doc.pdf", "application/pdf", 123, "abc")
        val gravado = slot<DocumentoFerias>()
        coEvery { docRepo.inserir(capture(gravado)) } returns 11

        val r = adicionar(7, TipoDocumentoFerias.AVISO_FERIAS, "   ", uri)

        assertThat(r).isInstanceOf(ResultadoDocumento.Sucesso::class.java)
        with(gravado.captured) {
            assertThat(ausenciaId).isEqualTo(7)
            assertThat(tipo).isEqualTo(TipoDocumentoFerias.AVISO_FERIAS)
            assertThat(nome).isNull()
            assertThat(arquivoPath).isEqualTo("caminho/doc.pdf")
            assertThat(mimeType).isEqualTo("application/pdf")
            assertThat(tamanhoBytes).isEqualTo(123)
            assertThat(hash).isEqualTo("abc")
        }
        assertThat((r as ResultadoDocumento.Sucesso).documento.id).isEqualTo(11)
    }

    @Test
    fun `nome informado e aparado`() = runTest {
        coEvery { ausenciaRepo.buscarPorId(7) } returns ausencia(TipoAusencia.Ferias)
        coEvery { storage.salvar(uri, 2, 7) } returns
            ResultadoArmazenamento.Salvo("c.jpg", "image/jpeg", 1, null)
        val gravado = slot<DocumentoFerias>()
        coEvery { docRepo.inserir(capture(gravado)) } returns 1

        adicionar(7, TipoDocumentoFerias.OUTRO, "  Cópia  ", uri)

        assertThat(gravado.captured.nome).isEqualTo("Cópia")
    }

    @Test
    fun `recusa ou erro do storage nao grava linha`() = runTest {
        coEvery { ausenciaRepo.buscarPorId(7) } returns ausencia(TipoAusencia.Ferias)
        coEvery { storage.salvar(uri, 2, 7) } returns ResultadoArmazenamento.Recusado("não")
        assertThat(adicionar(7, TipoDocumentoFerias.OUTRO, null, uri))
            .isEqualTo(ResultadoDocumento.RecusadoPeloArmazenamento("não"))

        coEvery { storage.salvar(uri, 2, 7) } returns ResultadoArmazenamento.Erro("falhou")
        assertThat(adicionar(7, TipoDocumentoFerias.OUTRO, null, uri))
            .isEqualTo(ResultadoDocumento.ErroDoArmazenamento("falhou"))

        coVerify(exactly = 0) { docRepo.inserir(any()) }
    }

    @Test
    fun `falha ao gravar a linha apaga o arquivo recem salvo e devolve Erro`() = runTest {
        coEvery { ausenciaRepo.buscarPorId(7) } returns ausencia(TipoAusencia.Ferias)
        coEvery { storage.salvar(uri, 2, 7) } returns
            ResultadoArmazenamento.Salvo("c.jpg", "image/jpeg", 1, null)
        coEvery { docRepo.inserir(any()) } throws RuntimeException("banco")
        coEvery { storage.remover("c.jpg") } returns true

        val r = adicionar(7, TipoDocumentoFerias.OUTRO, null, uri)

        assertThat(r).isInstanceOf(ResultadoDocumento.Erro::class.java)
        coVerify(exactly = 1) { storage.remover("c.jpg") }
    }

    @Test
    fun `excluir apaga linha e depois o arquivo`() = runTest {
        coEvery { docRepo.buscarPorId(5) } returns doc()
        coEvery { docRepo.excluir(5) } just runs
        coEvery { storage.remover(any()) } returns true

        val r = ExcluirDocumentoFeriasUseCase(docRepo, storage)(5)

        assertThat(r).isEqualTo(ResultadoExcluirDocumento.Sucesso)
        coVerify(ordering = io.mockk.Ordering.ORDERED) {
            docRepo.excluir(5)
            storage.remover(doc().arquivoPath)
        }
    }

    @Test
    fun `excluir devolve Sucesso mesmo se remover do arquivo falha ou lanca`() = runTest {
        coEvery { docRepo.buscarPorId(5) } returns doc()
        coEvery { docRepo.excluir(5) } just runs
        coEvery { storage.remover(any()) } returns false
        assertThat(ExcluirDocumentoFeriasUseCase(docRepo, storage)(5))
            .isEqualTo(ResultadoExcluirDocumento.Sucesso)

        coEvery { storage.remover(any()) } throws RuntimeException("io")
        assertThat(ExcluirDocumentoFeriasUseCase(docRepo, storage)(5))
            .isEqualTo(ResultadoExcluirDocumento.Sucesso)
    }

    @Test
    fun `excluir documento inexistente devolve Erro`() = runTest {
        coEvery { docRepo.buscarPorId(5) } returns null

        assertThat(ExcluirDocumentoFeriasUseCase(docRepo, storage)(5))
            .isEqualTo(ResultadoExcluirDocumento.Erro(TextoFerias.DOCUMENTO_NAO_ENCONTRADO.texto()))
    }

    @Test
    fun `excluir devolve Erro quando a linha nao pode ser apagada e preserva o arquivo`() = runTest {
        coEvery { docRepo.buscarPorId(5) } returns doc()
        coEvery { docRepo.excluir(5) } throws RuntimeException("banco")

        assertThat(ExcluirDocumentoFeriasUseCase(docRepo, storage)(5))
            .isEqualTo(ResultadoExcluirDocumento.Erro(TextoFerias.DOCUMENTO_EXCLUIR_FALHOU.texto()))
        coVerify(exactly = 0) { storage.remover(any()) }
    }

    @Test
    fun `observar e observarContagem delegam ao repositorio`() = runTest {
        every { docRepo.observarPorAusencia(7) } returns flowOf(listOf(doc()))
        every { docRepo.observarContagemPorAusencia(listOf(7, 8)) } returns flowOf(mapOf(7L to 1, 8L to 0))
        val uc = ObterDocumentosFeriasUseCase(docRepo)

        var lista: List<DocumentoFerias>? = null
        uc.observar(7).collect { lista = it }
        var mapa: Map<Long, Int>? = null
        uc.observarContagem(listOf(7, 8)).collect { mapa = it }

        assertThat(lista).hasSize(1)
        assertThat(mapa).containsExactly(7L, 1, 8L, 0)
    }

    @Test
    fun `contagem devolve 0 para ausencia sem documentos`() = runTest {
        coEvery { docRepo.listarPorAusencia(7) } returns emptyList()
        coEvery { docRepo.listarPorAusencia(8) } returns listOf(doc(), doc(6))

        val uc = ContarDocumentosFeriasUseCase(docRepo)

        assertThat(uc(7)).isEqualTo(0)
        assertThat(uc(8)).isEqualTo(2)
    }
}
