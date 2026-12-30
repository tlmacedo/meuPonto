package br.com.tlmacedo.meuponto.core.texto.tabelas

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.core.texto.rotulos.tipoPontoRotuloRes
import br.com.tlmacedo.meuponto.domain.model.FotoComprovante
import br.com.tlmacedo.meuponto.domain.model.FotoOrigem
import br.com.tlmacedo.meuponto.domain.model.TipoJornadaDia
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

/**
 * Fidelidade do rótulo de tela do comprovante (C-88, PR 23): o tipo do ponto mostrado no detalhe é igual,
 * caractere a caractere, ao literal que a tela lia de `FotoComprovante.tipoPontoDescricao` antes da migração.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class TextosFotoFidelidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun foto(indice: Int) = FotoComprovante(
        pontoId = 1, empregoId = 1,
        data = LocalDate.of(2026, 3, 11), diaSemana = DayOfWeek.WEDNESDAY, hora = LocalTime.of(15, 16),
        indicePontoDia = indice, versaoJornada = 1, tipoJornadaDia = TipoJornadaDia.NORMAL,
        horasTrabalhadasDiaMinutos = 0, saldoDiaMinutos = 0, saldoBancoHorasMinutos = 0,
        fotoPath = "f.jpg", fotoTimestamp = Instant.EPOCH, fotoOrigem = FotoOrigem.CAMERA,
        fotoTamanhoBytes = 0, fotoHashSha256 = "x"
    )

    @Test
    fun `rotulo do tipo do ponto do comprovante`() {
        assertEquals("Entrada", context.getString(foto(indice = 1).tipoPontoRotuloRes()))
        assertEquals("Saída", context.getString(foto(indice = 2).tipoPontoRotuloRes()))
    }

    @Test
    fun `o rotulo de tela e o texto gravado sao iguais em portugues para qualquer indice`() {
        (1..6).forEach { indice ->
            val foto = foto(indice)
            assertEquals(foto.tipoPontoDescricao, context.getString(foto.tipoPontoRotuloRes()))
        }
    }
}
