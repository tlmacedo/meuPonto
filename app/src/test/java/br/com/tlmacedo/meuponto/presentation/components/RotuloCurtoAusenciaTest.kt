// Arquivo: app/src/test/java/br/com/tlmacedo/meuponto/presentation/components/RotuloCurtoAusenciaTest.kt
package br.com.tlmacedo.meuponto.presentation.components

import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoFolga
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import android.content.Context
import android.content.res.Resources
import androidx.test.core.app.ApplicationProvider
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val recursos: Resources get() = ApplicationProvider.getApplicationContext<Context>().resources

/** O rótulo da célula do calendário (~44dp) nunca pode ter uma palavra que force quebra no meio. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RotuloCurtoAusenciaTest {

    private fun ausencia(tipo: TipoAusencia) = Ausencia(
        empregoId = 1L,
        tipo = tipo,
        tipoFolga = TipoFolga.DAY_OFF,
        dataInicio = LocalDate.of(2026, 7, 6),
        dataFim = LocalDate.of(2026, 7, 6)
    )

    private val tipos = listOf(
        TipoAusencia.Ferias, TipoAusencia.Feriado.Oficial, TipoAusencia.Atestado,
        TipoAusencia.Falta.Justificada, TipoAusencia.Falta.Injustificada, TipoAusencia.DayOff,
        TipoAusencia.Declaracao, TipoAusencia.Abono, TipoAusencia.CompensacaoBanco,
        TipoAusencia.Treinamento, TipoAusencia.Folga
    )

    @Test
    fun `compensacao usa rotulo abreviado`() {
        assertEquals("Comp.", rotuloCurtoAusencia(recursos, ausencia(TipoAusencia.CompensacaoBanco)))
    }

    @Test
    fun `nenhuma palavra do rotulo passa do limite da celula`() {
        tipos.forEach { tipo ->
            rotuloCurtoAusencia(recursos, ausencia(tipo)).split(' ').forEach { palavra ->
                assertTrue("'$palavra' ($tipo) passa de $MAX_CHARS_PALAVRA_ROTULO", palavra.length <= MAX_CHARS_PALAVRA_ROTULO)
            }
        }
    }
}
