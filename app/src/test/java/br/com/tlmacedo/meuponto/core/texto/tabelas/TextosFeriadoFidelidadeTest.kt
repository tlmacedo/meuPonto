package br.com.tlmacedo.meuponto.core.texto.tabelas

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.core.texto.rotulos.descricaoRes
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.feriado.RecorrenciaFeriado
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fidelidade dos textos de feriado (C-88, PR 22): cada rótulo resolvido é igual, caractere a caractere, ao
 * literal que estava no domínio antes da migração (copiado de `tools/check_textos.sh --listar`).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class TextosFeriadoFidelidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `rotulos de TipoFeriado`() {
        assertEquals("Nacional", context.getString(TipoFeriado.NACIONAL.rotuloRes()))
        assertEquals("Estadual", context.getString(TipoFeriado.ESTADUAL.rotuloRes()))
        assertEquals("Municipal", context.getString(TipoFeriado.MUNICIPAL.rotuloRes()))
        assertEquals("Ponto Facultativo", context.getString(TipoFeriado.FACULTATIVO.rotuloRes()))
        assertEquals("Ponte", context.getString(TipoFeriado.PONTE.rotuloRes()))
    }

    @Test
    fun `descricoes de RecorrenciaFeriado`() {
        assertEquals("Anual - Repete todo ano", context.getString(RecorrenciaFeriado.ANUAL.descricaoRes()))
        assertEquals("Único - Apenas este ano", context.getString(RecorrenciaFeriado.UNICO.descricaoRes()))
    }
}
