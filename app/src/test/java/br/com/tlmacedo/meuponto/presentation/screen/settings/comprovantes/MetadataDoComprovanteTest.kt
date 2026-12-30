package br.com.tlmacedo.meuponto.presentation.screen.settings.comprovantes

import br.com.tlmacedo.meuponto.domain.model.FotoComprovante
import br.com.tlmacedo.meuponto.domain.model.FotoOrigem
import br.com.tlmacedo.meuponto.domain.model.TipoJornadaDia
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

/**
 * Trava do texto GRAVADO no arquivo ao compartilhar um comprovante (C-88, PR 23): a descrição EXIF fica inteira
 * em português fixo, igual à de antes, mesmo com a tela lendo o tipo do ponto por recurso.
 */
class MetadataDoComprovanteTest {

    private fun foto(indice: Int) = FotoComprovante(
        pontoId = 7, empregoId = 3,
        data = LocalDate.of(2026, 3, 11), diaSemana = DayOfWeek.WEDNESDAY, hora = LocalTime.of(15, 16),
        indicePontoDia = indice, versaoJornada = 1, tipoJornadaDia = TipoJornadaDia.NORMAL,
        horasTrabalhadasDiaMinutos = 0, saldoDiaMinutos = 0, saldoBancoHorasMinutos = 0,
        fotoPath = "f.jpg", fotoTimestamp = Instant.EPOCH, fotoOrigem = FotoOrigem.CAMERA,
        fotoTamanhoBytes = 0, fotoHashSha256 = "x"
    )

    @Test
    fun `descricao gravada da entrada com empresa`() {
        val metadata = metadataDoComprovante(foto(indice = 1), nomeFuncionario = "Ana", nomeEmpresa = "Acme")

        assertEquals("Comprovante de ponto - Entrada - 11/03/2026 15:16 - Acme", metadata.description)
        assertEquals("ponto:7;emprego:3", metadata.userComment)
        assertEquals("Ana", metadata.artist)
        assertEquals("Acme", metadata.copyright)
    }

    @Test
    fun `descricao gravada da saida sem empresa`() {
        val metadata = metadataDoComprovante(foto(indice = 2), nomeFuncionario = null, nomeEmpresa = null)

        assertEquals("Comprovante de ponto - Saída - 11/03/2026 15:16", metadata.description)
    }
}
