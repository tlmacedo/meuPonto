package br.com.tlmacedo.meuponto.presentation.screen.home.search

import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.Inconsistencia
import br.com.tlmacedo.meuponto.domain.model.InconsistenciaDetectada
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.detalheIntervaloRealizado
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import android.content.Context
import android.content.res.Resources
import androidx.test.core.app.ApplicationProvider
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val recursos: Resources get() = ApplicationProvider.getApplicationContext<Context>().resources

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DiaSearchIndexTest {

    private val emprego = Emprego(
        id = 7,
        nome = "Empresa",
        dataInicioTrabalho = LocalDate.of(2026, 7, 1)
    )

    @Test
    fun `normaliza acentos datas e exige todos os termos no mesmo campo`() {
        val documents = buildDiaSearchDocuments(recursos, resolvedorDeTeste(), 
            emprego = emprego,
            pontos = emptyList(),
            ausencias = emptyList(),
            feriados = emptyList(),
            pendencias = emptyList(),
            today = LocalDate.of(2026, 7, 9)
        )

        val byDay = searchDiaDocuments(documents, "quinta julho")
        val byDate = searchDiaDocuments(documents, "09/07/2026")
        val noCrossDocumentMatch = searchDiaDocuments(documents, "quinta sexta")

        assertTrue(byDay.any { it.data == LocalDate.of(2026, 7, 9) })
        assertEquals(LocalDate.of(2026, 7, 9), byDate.single().data)
        assertTrue(noCrossDocumentMatch.isEmpty())
    }

    @Test
    fun `indexa uma linha por campo nas seis categorias`() {
        val date = LocalDate.of(2026, 7, 9)
        val point = Ponto(
            id = 11,
            empregoId = emprego.id,
            dataHora = LocalDateTime.of(date, LocalTime.of(8, 15)),
            horaConsiderada = LocalTime.of(8, 0),
            nsr = "987",
            observacao = "Reunião externa"
        )
        val absence = Ausencia(
            id = 12,
            empregoId = emprego.id,
            tipo = TipoAusencia.Atestado,
            dataInicio = date,
            observacao = "Consulta médica"
        )
        val holiday = Feriado.criarNacional("Festa Nacional", 9, 7).copy(id = 13)
        val pending = PendenciaDia(
            data = date,
            inconsistencias = listOf(
                InconsistenciaDetectada(
                    Inconsistencia.INTERVALO_MINIMO_INSUFICIENTE,
                    detalheIntervaloRealizado(10, 60)
                )
            ),
            quantidadePontos = 2
        )

        val documents = buildDiaSearchDocuments(recursos, resolvedorDeTeste(), 
            emprego = emprego,
            pontos = listOf(
                point,
                point.copy(
                    id = 14,
                    dataHora = LocalDateTime.of(date, LocalTime.of(9, 15))
                )
            ),
            ausencias = listOf(absence),
            feriados = listOf(holiday),
            pendencias = listOf(pending),
            today = date
        )

        assertTrue(
            searchDiaDocuments(documents, "09/07/2026")
                .any { it.category == DiaSearchCategory.DIA }
        )
        val pointResults = searchDiaDocuments(documents, "nsr 987")
        assertEquals(2, pointResults.size)
        assertTrue(pointResults.all { it.category == DiaSearchCategory.PONTO })
        assertEquals(
            DiaSearchCategory.COMENTARIO,
            searchDiaDocuments(documents, "reuniao externa").single().category
        )
        assertEquals(
            DiaSearchCategory.INCONSISTENCIA,
            searchDiaDocuments(documents, "intervalo insuficiente").single().category
        )
        // Rótulo e detalhe saem de recurso (C-88): a frase inteira, para um id ou uma chave nunca irem à busca.
        val issue = documents.single { it.category == DiaSearchCategory.INCONSISTENCIA }
        assertEquals("Intervalo menor que o mínimo configurado • Realizado: 10min | Mínimo: 60min", issue.value)
        assertEquals(
            "inconsistência pendência Intervalo menor que o mínimo configurado " +
                "INTERVALO_MINIMO_INSUFICIENTE Realizado: 10min | Mínimo: 60min",
            issue.searchableText
        )
        assertEquals(
            DiaSearchCategory.FERIADO,
            searchDiaDocuments(documents, "festa nacional").single().category
        )
        assertEquals(
            DiaSearchCategory.AUSENCIA,
            searchDiaDocuments(documents, "consulta medica").single().category
        )
    }

    @Test
    fun `materializa feriado recorrente e ausencia em todos os dias do intervalo`() {
        val annualHoliday = Feriado.criarNacional("Ano Novo", 1, 1).copy(id = 20)
        val absence = Ausencia(
            id = 21,
            empregoId = emprego.id,
            tipo = TipoAusencia.Ferias,
            dataInicio = LocalDate.of(2027, 1, 2),
            dataFim = LocalDate.of(2027, 1, 4)
        )
        val documents = buildDiaSearchDocuments(recursos, resolvedorDeTeste(), 
            emprego = emprego.copy(dataInicioTrabalho = LocalDate.of(2025, 12, 1)),
            pontos = emptyList(),
            ausencias = listOf(absence),
            feriados = listOf(annualHoliday),
            pendencias = emptyList(),
            today = LocalDate.of(2026, 7, 9)
        )

        assertEquals(
            listOf(LocalDate.of(2027, 1, 1), LocalDate.of(2026, 1, 1)),
            searchDiaDocuments(documents, "ano novo").map { it.data }
        )
        assertEquals(
            listOf(
                LocalDate.of(2027, 1, 4),
                LocalDate.of(2027, 1, 3),
                LocalDate.of(2027, 1, 2)
            ),
            searchDiaDocuments(documents, "ferias").map { it.data }
        )
    }

    @Test
    fun `usa primeiro registro quando emprego nao tem data inicial e ordena mais recente primeiro`() {
        val employmentWithoutStart = emprego.copy(dataInicioTrabalho = null)
        val oldPoint = point(31, LocalDate.of(2025, 12, 30))
        val recentPoint = point(32, LocalDate.of(2026, 1, 2))
        val documents = buildDiaSearchDocuments(recursos, resolvedorDeTeste(), 
            emprego = employmentWithoutStart,
            pontos = listOf(oldPoint, recentPoint),
            ausencias = emptyList(),
            feriados = emptyList(),
            pendencias = emptyList(),
            today = LocalDate.of(2026, 1, 1)
        )

        assertEquals(
            LocalDate.of(2025, 12, 30), determineDiaSearchPeriod(
                employmentWithoutStart,
                listOf(oldPoint, recentPoint),
                emptyList(),
                emptyList(),
                emptyList(),
                LocalDate.of(2026, 1, 1)
            ).start
        )
        assertEquals(
            listOf(LocalDate.of(2026, 1, 2), LocalDate.of(2025, 12, 30)),
            searchDiaDocuments(documents, "entrada 08:00").map { it.data }
        )
    }

    private fun point(id: Long, date: LocalDate) = Ponto(
        id = id,
        empregoId = emprego.id,
        dataHora = LocalDateTime.of(date, LocalTime.of(8, 0)),
        horaConsiderada = LocalTime.of(8, 0)
    )
}
