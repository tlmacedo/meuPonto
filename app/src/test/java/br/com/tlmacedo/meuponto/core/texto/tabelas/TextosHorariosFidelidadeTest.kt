package br.com.tlmacedo.meuponto.core.texto.tabelas

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloCurtoRes
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.AntecedenciaNotificacao
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.PreferenciasGlobais.BackupPeriodo
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fidelidade dos textos de horários (C-88, PR 24): cada rótulo resolvido é igual, caractere a caractere, ao
 * literal que estava no domínio antes da migração (copiado de `tools/check_textos.sh --listar`).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class TextosHorariosFidelidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `rotulos de DiaSemana`() {
        assertEquals("Domingo", context.getString(DiaSemana.DOMINGO.rotuloRes()))
        assertEquals("Segunda-feira", context.getString(DiaSemana.SEGUNDA.rotuloRes()))
        assertEquals("Terça-feira", context.getString(DiaSemana.TERCA.rotuloRes()))
        assertEquals("Quarta-feira", context.getString(DiaSemana.QUARTA.rotuloRes()))
        assertEquals("Quinta-feira", context.getString(DiaSemana.QUINTA.rotuloRes()))
        assertEquals("Sexta-feira", context.getString(DiaSemana.SEXTA.rotuloRes()))
        assertEquals("Sábado", context.getString(DiaSemana.SABADO.rotuloRes()))
    }

    @Test
    fun `rotulos curtos de DiaSemana`() {
        assertEquals("Dom", context.getString(DiaSemana.DOMINGO.rotuloCurtoRes()))
        assertEquals("Seg", context.getString(DiaSemana.SEGUNDA.rotuloCurtoRes()))
        assertEquals("Ter", context.getString(DiaSemana.TERCA.rotuloCurtoRes()))
        assertEquals("Qua", context.getString(DiaSemana.QUARTA.rotuloCurtoRes()))
        assertEquals("Qui", context.getString(DiaSemana.QUINTA.rotuloCurtoRes()))
        assertEquals("Sex", context.getString(DiaSemana.SEXTA.rotuloCurtoRes()))
        assertEquals("Sáb", context.getString(DiaSemana.SABADO.rotuloCurtoRes()))
    }

    @Test
    fun `o rotulo de tela e o texto em portugues fixo do dia sao iguais em portugues`() {
        DiaSemana.entries.forEach { dia ->
            assertEquals(dia.descricao, context.getString(dia.rotuloRes()))
            assertEquals(dia.descricaoCurta, context.getString(dia.rotuloCurtoRes()))
        }
    }

    @Test
    fun `rotulos de AntecedenciaNotificacao`() {
        assertEquals("Não notificar", context.getString(AntecedenciaNotificacao.NAO_NOTIFICAR.rotuloRes()))
        assertEquals("No horário", context.getString(AntecedenciaNotificacao.NO_HORARIO.rotuloRes()))
        assertEquals("5 minutos antes", context.getString(AntecedenciaNotificacao.CINCO.rotuloRes()))
        assertEquals("10 minutos antes", context.getString(AntecedenciaNotificacao.DEZ.rotuloRes()))
        assertEquals("15 minutos antes", context.getString(AntecedenciaNotificacao.QUINZE.rotuloRes()))
        assertEquals("20 minutos antes", context.getString(AntecedenciaNotificacao.VINTE.rotuloRes()))
        assertEquals("30 minutos antes", context.getString(AntecedenciaNotificacao.TRINTA.rotuloRes()))
        assertEquals("1 hora antes", context.getString(AntecedenciaNotificacao.SESSENTA.rotuloRes()))
    }

    @Test
    fun `rotulos de BackupPeriodo`() {
        assertEquals("Diário", context.getString(BackupPeriodo.DIARIO.rotuloRes()))
        assertEquals("Semanal", context.getString(BackupPeriodo.SEMANAL.rotuloRes()))
        assertEquals("Mensal", context.getString(BackupPeriodo.MENSAL.rotuloRes()))
    }
}
