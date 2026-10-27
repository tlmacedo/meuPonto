package br.com.tlmacedo.meuponto.presentation.screen.ausencias.list

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.model.feriado.RecorrenciaFeriado
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado
import br.com.tlmacedo.meuponto.presentation.screen.history.InfoDiaHistorico
import br.com.tlmacedo.meuponto.presentation.screen.home.captura.RelogioCongeladoRule
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.YearMonth

/**
 * Calendário da tela de Ausências (Task 11b, fix I5): outubro/2026 com feriado, férias, atestado,
 * falta justificada, falta e folga, para conferir o realce por tipo e a legenda própria.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class AusenciasCalendarioCapturaTest {
    private val relogio = RelogioCongeladoRule()
    private val composeRule = createComposeRule()

    @get:Rule
    val regras: RuleChain = RuleChain.outerRule(relogio).around(composeRule)

    private val criadoEm = LocalDate.of(2026, 10, 1).atStartOfDay()

    private fun ausencia(id: Long, tipo: TipoAusencia, dia: Int, ate: Int = dia): List<InfoDiaHistorico> =
        (dia..ate).map { d ->
            val data = LocalDate.of(2026, 10, d)
            val a = Ausencia(
                id = id, empregoId = 1L, tipo = tipo, dataInicio = LocalDate.of(2026, 10, dia),
                dataFim = LocalDate.of(2026, 10, ate), criadoEm = criadoEm, atualizadoEm = criadoEm,
            )
            InfoDiaHistorico(resumoDia = ResumoDia(data = data, tipoAusencia = tipo), ausencias = listOf(a))
        }

    private fun dias(): List<InfoDiaHistorico> {
        val data = LocalDate.of(2026, 10, 12)
        val feriado = Feriado(
            id = 1L, nome = "Nossa Senhora Aparecida", tipo = TipoFeriado.NACIONAL,
            recorrencia = RecorrenciaFeriado.UNICO, dataEspecifica = data, anoReferencia = 2026,
            criadoEm = criadoEm, atualizadoEm = criadoEm,
        )
        return ausencia(10, TipoAusencia.Ferias, 19, 23) +
            ausencia(11, TipoAusencia.Atestado, 6) +
            ausencia(12, TipoAusencia.Falta.Justificada, 7) +
            ausencia(13, TipoAusencia.Falta.Injustificada, 8) +
            ausencia(14, TipoAusencia.Folga, 9) +
            ausencia(15, TipoAusencia.CompensacaoBanco, 14, 15) +
            InfoDiaHistorico(resumoDia = ResumoDia(data = data), feriado = feriado)
    }

    private fun capturar(tema: String, nome: String) {
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    // Mesma margem lateral do ThemedScaffold da tela.
                    LazyColumn(modifier = Modifier.padding(horizontal = 16.dp)) {
                        itensCalendarioAusencias(listOf(YearMonth.of(2026, 10)), dias()) {}
                    }
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/ausencias/$nome.png")
    }

    @Test fun ausenciasCalendario_telefone() = capturar("light", "ausencias_calendario_telefone")
    @Test fun ausenciasCalendario_escuro() = capturar("dark", "ausencias_calendario_escuro")
}
