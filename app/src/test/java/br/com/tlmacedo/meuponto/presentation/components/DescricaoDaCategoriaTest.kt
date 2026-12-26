package br.com.tlmacedo.meuponto.presentation.components

import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.presentation.screen.history.CategoriaDia
import br.com.tlmacedo.meuponto.presentation.screen.history.InfoDiaHistorico
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import android.content.Context
import android.content.res.Resources
import androidx.test.core.app.ApplicationProvider
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val recursos: Resources get() = ApplicationProvider.getApplicationContext<Context>().resources

/** Descrição da 2ª linha da célula por categoria. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DescricaoDaCategoriaTest {

    private val data = LocalDate.of(2026, 10, 20)

    private fun info(vararg ausencias: Ausencia) = InfoDiaHistorico(ResumoDia(data = data), ausencias = ausencias.toList())

    private fun ausencia(tipo: TipoAusencia, inicio: LocalDate, fim: LocalDate) =
        Ausencia(empregoId = 1L, tipo = tipo, dataInicio = inicio, dataFim = fim)

    @Test
    fun `ferias no periodo mostram dia sobre total`() = assertEquals(
        "3/20 dias",
        descricaoDaCategoria(recursos, data, info(ausencia(TipoAusencia.Ferias, LocalDate.of(2026, 10, 18), LocalDate.of(2026, 11, 6))), CategoriaDia.FERIAS)
    )

    @Test
    fun `ferias fora do periodo informado ficam sem descricao`() = assertNull(
        descricaoDaCategoria(recursos, data, info(ausencia(TipoAusencia.Ferias, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 6))), CategoriaDia.FERIAS)
    )

    @Test
    fun `ferias sem ausencia de ferias ficam sem descricao`() = assertNull(descricaoDaCategoria(recursos, data, info(), CategoriaDia.FERIAS))

    @Test
    fun `falta justificada diz just e injustificada nao tem descricao`() {
        assertEquals("just.", descricaoDaCategoria(recursos, data, info(ausencia(TipoAusencia.Falta.Justificada, data, data)), CategoriaDia.FALTA))
        assertNull(descricaoDaCategoria(recursos, data, info(ausencia(TipoAusencia.Falta.Injustificada, data, data)), CategoriaDia.FALTA))
    }
}
