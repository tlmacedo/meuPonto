package br.com.tlmacedo.meuponto.presentation.screen.ferias.documentos

import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.domain.usecase.ferias.TextoFerias
import br.com.tlmacedo.meuponto.domain.texto.texto
import android.net.Uri
import br.com.tlmacedo.meuponto.domain.model.ferias.DocumentoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDocumentoFerias
import br.com.tlmacedo.meuponto.domain.usecase.ferias.documentos.AdicionarDocumentoFeriasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.documentos.ExcluirDocumentoFeriasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.documentos.ObterDocumentosFeriasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.documentos.ResultadoDocumento
import br.com.tlmacedo.meuponto.domain.usecase.ferias.documentos.ResultadoExcluirDocumento
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class DocumentosFeriasViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val obter = mockk<ObterDocumentosFeriasUseCase>()
    private val adicionar = mockk<AdicionarDocumentoFeriasUseCase>()
    private val excluir = mockk<ExcluirDocumentoFeriasUseCase>()
    private val uri = mockk<Uri>(relaxed = true)
    private val base = LocalDateTime.of(2026, 10, 18, 9, 0)

    private val fluxo = MutableStateFlow<List<DocumentoFerias>>(emptyList())

    private fun doc(
        id: Long,
        tipo: TipoDocumentoFerias = TipoDocumentoFerias.OUTRO,
        ausenciaId: Long = 10,
        minutos: Long = 0
    ) = DocumentoFerias(
        id = id,
        ausenciaId = ausenciaId,
        tipo = tipo,
        nome = null,
        arquivoPath = "ausencias/documentos_ferias/$id.pdf",
        mimeType = "application/pdf",
        tamanhoBytes = 10,
        hash = null,
        criadoEm = base.plusMinutes(minutos)
    )

    private lateinit var viewModel: DocumentosFeriasViewModel

    @Before
    fun setup() {
        every { obter.observar(10) } returns fluxo
        viewModel = DocumentosFeriasViewModel(
            obter, adicionar, excluir, mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true), resolvedorDeTeste()
        )
    }

    @Test
    fun `carregar expoe a lista mais recente primeiro`() {
        fluxo.value = listOf(doc(1, minutos = 0), doc(3, minutos = 20), doc(2, minutos = 10))

        viewModel.carregar(10)

        val estado = viewModel.uiState.value
        assertThat(estado.carregando).isFalse()
        assertThat(estado.ausenciaId).isEqualTo(10)
        assertThat(estado.documentos.map { it.id }).containsExactly(3L, 2L, 1L).inOrder()
    }

    @Test
    fun `documentos de outra ausencia nunca entram na lista`() {
        fluxo.value = listOf(doc(1), doc(2, ausenciaId = 99))

        viewModel.carregar(10)

        assertThat(viewModel.uiState.value.documentos.map { it.id }).containsExactly(1L)
    }

    @Test
    fun `lista atualiza quando o repositorio emite de novo`() {
        viewModel.carregar(10)
        assertThat(viewModel.uiState.value.documentos).isEmpty()

        fluxo.value = listOf(doc(1))

        assertThat(viewModel.uiState.value.documentos).hasSize(1)
    }

    @Test
    fun `aoReceberArquivo sugere AVISO quando ainda nao ha aviso`() {
        viewModel.carregar(10)
        viewModel.aoReceberArquivo(uri)
        assertThat(viewModel.uiState.value.pendente)
            .isEqualTo(DocumentoPendente(uri, TipoDocumentoFerias.AVISO_FERIAS))
    }

    @Test
    fun `aoReceberArquivo sugere RECIBO quando ja ha aviso e nao ha recibo`() {
        fluxo.value = listOf(doc(1, TipoDocumentoFerias.AVISO_FERIAS))
        viewModel.carregar(10)
        viewModel.aoReceberArquivo(uri)
        assertThat(viewModel.uiState.value.pendente?.tipoSugerido).isEqualTo(TipoDocumentoFerias.RECIBO_FERIAS)
    }

    @Test
    fun `aoReceberArquivo sugere OUTRO quando aviso e recibo ja existem`() {
        fluxo.value = listOf(
            doc(1, TipoDocumentoFerias.AVISO_FERIAS),
            doc(2, TipoDocumentoFerias.RECIBO_FERIAS)
        )
        viewModel.carregar(10)
        viewModel.aoReceberArquivo(uri)
        assertThat(viewModel.uiState.value.pendente?.tipoSugerido).isEqualTo(TipoDocumentoFerias.OUTRO)
    }

    @Test
    fun `confirmarAdicao chama o caso de uso e fecha o pendente`() {
        coEvery { adicionar(10, TipoDocumentoFerias.RECIBO_FERIAS, "Recibo", uri) } returns
            ResultadoDocumento.Sucesso(doc(5))
        viewModel.carregar(10)
        viewModel.aoReceberArquivo(uri)

        viewModel.confirmarAdicao(TipoDocumentoFerias.RECIBO_FERIAS, "Recibo")

        coVerify(exactly = 1) { adicionar(10, TipoDocumentoFerias.RECIBO_FERIAS, "Recibo", uri) }
        val estado = viewModel.uiState.value
        assertThat(estado.pendente).isNull()
        assertThat(estado.adicionando).isFalse()
        assertThat(estado.mensagem).isNull()
    }

    @Test
    fun `recusado aparece na mensagem sem fechar a janela`() {
        coEvery { adicionar(any(), any(), any(), any()) } returns
            ResultadoDocumento.Recusado(TextoFerias.DOCUMENTO_SO_FERIAS.texto())
        viewModel.carregar(10)
        viewModel.aoReceberArquivo(uri)

        viewModel.confirmarAdicao(TipoDocumentoFerias.OUTRO, null)

        val estado = viewModel.uiState.value
        assertThat(estado.mensagem).isEqualTo("Só é possível anexar documentos a férias.")
        assertThat(estado.ausenciaId).isEqualTo(10)
        assertThat(estado.adicionando).isFalse()
    }

    @Test
    fun `recusa e erro do armazenamento aparecem como vieram`() {
        coEvery { adicionar(any(), any(), any(), any()) } returns
            ResultadoDocumento.RecusadoPeloArmazenamento("Escolha uma imagem ou PDF.")
        viewModel.carregar(10)
        viewModel.aoReceberArquivo(uri)
        viewModel.confirmarAdicao(TipoDocumentoFerias.OUTRO, null)
        assertThat(viewModel.uiState.value.mensagem).isEqualTo("Escolha uma imagem ou PDF.")
        assertThat(viewModel.uiState.value.adicionando).isFalse()

        coEvery { adicionar(any(), any(), any(), any()) } returns ResultadoDocumento.ErroDoArmazenamento("Falhou.")
        viewModel.aoReceberArquivo(uri)
        viewModel.confirmarAdicao(TipoDocumentoFerias.OUTRO, null)
        assertThat(viewModel.uiState.value.mensagem).isEqualTo("Falhou.")
        assertThat(viewModel.uiState.value.adicionando).isFalse()
    }

    @Test
    fun `erro aparece na mensagem e limparMensagem apaga`() {
        coEvery { adicionar(any(), any(), any(), any()) } returns ResultadoDocumento.Erro(TextoFerias.DOCUMENTO_SALVAR_FALHOU.texto())
        viewModel.carregar(10)
        viewModel.aoReceberArquivo(uri)
        viewModel.confirmarAdicao(TipoDocumentoFerias.OUTRO, null)
        assertThat(viewModel.uiState.value.mensagem).isEqualTo("Não foi possível salvar o documento. Tente de novo.")

        viewModel.limparMensagem()

        assertThat(viewModel.uiState.value.mensagem).isNull()
    }

    @Test
    fun `adicionar duas vezes seguidas grava uma so`() {
        val gate = CompletableDeferred<ResultadoDocumento>()
        coEvery { adicionar(any(), any(), any(), any()) } coAnswers { gate.await() }
        viewModel.carregar(10)
        viewModel.aoReceberArquivo(uri)

        viewModel.confirmarAdicao(TipoDocumentoFerias.AVISO_FERIAS, null)
        assertThat(viewModel.uiState.value.adicionando).isTrue()
        viewModel.confirmarAdicao(TipoDocumentoFerias.AVISO_FERIAS, null)
        gate.complete(ResultadoDocumento.Sucesso(doc(1)))

        coVerify(exactly = 1) { adicionar(any(), any(), any(), any()) }
        assertThat(viewModel.uiState.value.adicionando).isFalse()
    }

    @Test
    fun `confirmarAdicao sem pendente nao faz nada`() {
        viewModel.carregar(10)
        viewModel.confirmarAdicao(TipoDocumentoFerias.OUTRO, null)
        coVerify(exactly = 0) { adicionar(any(), any(), any(), any()) }
    }

    @Test
    fun `cancelarAdicao descarta o pendente`() {
        viewModel.carregar(10)
        viewModel.aoReceberArquivo(uri)
        viewModel.cancelarAdicao()
        assertThat(viewModel.uiState.value.pendente).isNull()
    }

    @Test
    fun `excluir chama o caso de uso e a lista atualiza`() {
        val d = doc(1)
        fluxo.value = listOf(d)
        coEvery { excluir(1) } coAnswers {
            fluxo.value = emptyList()
            ResultadoExcluirDocumento.Sucesso
        }
        viewModel.carregar(10)

        viewModel.excluir(d)

        coVerify(exactly = 1) { excluir(1) }
        assertThat(viewModel.uiState.value.documentos).isEmpty()
    }

    @Test
    fun `excluir com erro mostra mensagem e mantem a janela`() {
        val d = doc(1)
        fluxo.value = listOf(d)
        coEvery { excluir(1) } returns ResultadoExcluirDocumento.Erro(TextoFerias.DOCUMENTO_EXCLUIR_FALHOU.texto())
        viewModel.carregar(10)

        viewModel.excluir(d)

        assertThat(viewModel.uiState.value.mensagem).isEqualTo("Não foi possível excluir o documento.")
        assertThat(viewModel.uiState.value.documentos).hasSize(1)
    }

    @Test
    fun `excluir o documento aberto fecha o visualizador`() {
        val d = doc(1)
        fluxo.value = listOf(d)
        coEvery { excluir(1) } returns ResultadoExcluirDocumento.Sucesso
        viewModel.carregar(10)
        viewModel.abrir(d)

        viewModel.excluir(d)

        assertThat(viewModel.uiState.value.documentoAberto).isNull()
    }

    @Test
    fun `abrir e fecharDocumento controlam o documento aberto`() {
        val d = doc(1)
        viewModel.carregar(10)
        viewModel.abrir(d)
        assertThat(viewModel.uiState.value.documentoAberto).isEqualTo(d)
        viewModel.fecharDocumento()
        assertThat(viewModel.uiState.value.documentoAberto).isNull()
    }
}
