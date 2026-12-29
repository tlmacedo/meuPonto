package br.com.tlmacedo.meuponto.data.local.database.entity

import br.com.tlmacedo.meuponto.data.mapper.toDomain
import br.com.tlmacedo.meuponto.data.mapper.toEntity
import br.com.tlmacedo.meuponto.domain.model.ferias.DocumentoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDocumentoFerias
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDateTime

class DocumentoFeriasEntityTest {

    private fun doc(
        tipo: TipoDocumentoFerias = TipoDocumentoFerias.RECIBO_FERIAS,
        nome: String? = "Recibo julho",
        mimeType: String = "application/pdf"
    ) = DocumentoFerias(
        id = 7,
        ausenciaId = 3,
        tipo = tipo,
        nome = nome,
        arquivoPath = "ferias/3/abc.pdf",
        mimeType = mimeType,
        tamanhoBytes = 12345,
        hash = "deadbeef",
        criadoEm = LocalDateTime.of(2026, 10, 18, 9, 30, 15)
    )

    @Test
    fun `ida e volta preserva todos os campos`() {
        val original = doc()
        assertThat(original.toEntity().toDomain()).isEqualTo(original)
    }

    @Test
    fun `ida e volta preserva campos opcionais nulos`() {
        val original = doc(nome = null).copy(hash = null)
        assertThat(original.toEntity().toDomain()).isEqualTo(original)
    }

    @Test
    fun `tipo e gravado pelo name do enum`() {
        assertThat(doc(TipoDocumentoFerias.AVISO_FERIAS).toEntity().tipo).isEqualTo("AVISO_FERIAS")
    }

    @Test
    fun `tipo desconhecido no banco vira OUTRO`() {
        val entity = doc().toEntity().copy(tipo = "TIPO_QUE_NAO_EXISTE")
        assertThat(entity.toDomain().tipo).isEqualTo(TipoDocumentoFerias.OUTRO)
    }

    @Test
    fun `nome livre vale quando nao vazio e e nulo caso contrario`() {
        // O rótulo do tipo, usado quando não há nome livre, é conferido em TextosDocumentosFeriasTest.
        assertThat(doc(nome = "Meu aviso").nomeLivre).isEqualTo("Meu aviso")
        assertThat(doc(TipoDocumentoFerias.AVISO_FERIAS, nome = null).nomeLivre).isNull()
        assertThat(doc(TipoDocumentoFerias.RECIBO_FERIAS, nome = "").nomeLivre).isNull()
        assertThat(doc(TipoDocumentoFerias.OUTRO, nome = "   ").nomeLivre).isNull()
    }

    @Test
    fun `ehPdf so para application pdf`() {
        assertThat(doc(mimeType = "application/pdf").ehPdf).isTrue()
        assertThat(doc(mimeType = "image/jpeg").ehPdf).isFalse()
        assertThat(doc(mimeType = "image/png").ehPdf).isFalse()
    }
}
