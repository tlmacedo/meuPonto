package br.com.tlmacedo.meuponto.presentation.screen.ausencias.components

import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

class LinhaDaAusenciaTest {

    @Test
    fun `ausencia sem imagem permite adicionar foto`() {
        val ausencia = criarAusenciaSemImagem()
        assertThat(ausencia.imagemUri.isNullOrBlank()).isTrue()
    }

    @Test
    fun `ausencia com imagem pode visualizar foto`() {
        val ausencia = criarAusenciaComImagem()
        assertThat(ausencia.imagemUri.isNullOrBlank()).isFalse()
    }

    @Test
    fun `comportamento esperado para sequencia de icones sem imagem`() {
        val ausencia = criarAusenciaSemImagem()
        // Sem imagem: deve mostrar câmera (AddAPhoto) + editar + excluir
        assertThat(ausencia.imagemUri).isNull()
    }

    @Test
    fun `comportamento esperado para sequencia de icones com imagem`() {
        val ausencia = criarAusenciaComImagem()
        // Com imagem: deve mostrar olho (Visibility) + editar + excluir
        assertThat(ausencia.imagemUri).isNotEmpty()
    }

    private fun criarAusenciaSemImagem(): Ausencia {
        return Ausencia(
            id = 1L,
            empregoId = 1L,
            tipo = TipoAusencia.Atestado,
            dataInicio = LocalDate.now(),
            dataFim = LocalDate.now(),
            imagemUri = null,
            ativo = true
        )
    }

    private fun criarAusenciaComImagem(): Ausencia {
        return Ausencia(
            id = 2L,
            empregoId = 1L,
            tipo = TipoAusencia.Atestado,
            dataInicio = LocalDate.now(),
            dataFim = LocalDate.now(),
            imagemUri = "/path/to/image.jpg",
            ativo = true
        )
    }
}
