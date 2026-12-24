package br.com.tlmacedo.meuponto.presentation.screen.ausencias.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.components.CartaoDoAno
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.components.LinhaDaAusencia
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.components.BarraFiltrosAusencias
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/**
 * Capturas da lista de Ausências redesenhada (um cartão neutro por ano com linhas finas, ícone Phosphor por tipo, menu ⋮, filtros ativos como chip): Escuro 1 e Claro,
 * 360dp, fonte 1.0× e 2.0×. Gravar com `-Proborazzi.test.record=true`; saída em `src/test/snapshots/ausencias/`.
 * O cenário reproduz a coluna da tela (barra de filtros + cartões por ano), sem Hilt.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h800dp-xxhdpi")
class AusenciasListaCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val ausencias = listOf(
        Ausencia(
            id = 1, empregoId = 1, tipo = TipoAusencia.Ferias,
            dataInicio = LocalDate.of(2026, 7, 6), dataFim = LocalDate.of(2026, 7, 20),
            dataInicioPeriodoAquisitivo = LocalDate.of(2025, 1, 10), dataFimPeriodoAquisitivo = LocalDate.of(2026, 1, 9),
        ),
        Ausencia(
            id = 2, empregoId = 1, tipo = TipoAusencia.Atestado,
            dataInicio = LocalDate.of(2026, 5, 12), dataFim = LocalDate.of(2026, 5, 13),
            descricao = "Consulta de retorno com o ortopedista", imagemUri = "/comprovante.jpg",
        ),
        Ausencia(
            id = 3, empregoId = 1, tipo = TipoAusencia.DayOff,
            dataInicio = LocalDate.of(2026, 3, 2), dataFim = LocalDate.of(2026, 3, 2),
        ),
    )

    private val anoAnterior = Ausencia(
        id = 4, empregoId = 1, tipo = TipoAusencia.Declaracao,
        dataInicio = LocalDate.of(2025, 11, 3), dataFim = LocalDate.of(2025, 11, 3),
        horaInicio = java.time.LocalTime.of(14, 0), duracaoDeclaracaoMinutos = 120, duracaoAbonoMinutos = 120,
        observacao = "Consulta médica",
    )

    private fun gravar(
        nome: String, fonte: Float, tipos: Set<TipoAusencia>, ano: Int?,
        tema: String = "dark", lista: List<Ausencia> = ausencias, recolhidos: Set<Int> = emptySet(),
    ) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column {
                        BarraFiltrosAusencias(
                            tipos = tipos, ano = ano, onAbrirFiltros = {}, onRemoverTipo = {},
                            onRemoverAno = {}, onLimpar = {},
                        )
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(lista.groupBy { it.dataInicio.year }.toList(), key = { it.first }) { (anoDoGrupo, doAno) ->
                                CartaoDoAno(
                                    ano = anoDoGrupo, ausencias = doAno,
                                    expandido = anoDoGrupo !in recolhidos, onAlternar = {},
                                ) { a ->
                                    LinhaDaAusencia(ausencia = a, onEditar = {}, onExcluir = {}, onClick = {})
                                }
                            }
                        }
                    }
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/ausencias/$nome.png")
    }

    @Test fun lista() = gravar("lista", 1f, setOf(TipoAusencia.Atestado), 2026)

    @Test fun lista_claro() = gravar("lista_claro", 1f, setOf(TipoAusencia.Atestado), 2026, tema = "light")

    @Test fun lista_fonte2x() = gravar("lista_fonte2x", 2f, setOf(TipoAusencia.Atestado), 2026)

    @Test fun lista_sem_filtros() = gravar("lista_sem_filtros", 1f, emptySet(), null)

    @Test fun lista_dois_anos_um_recolhido() = gravar(
        "lista_dois_anos_um_recolhido", 1f, emptySet(), null, lista = ausencias + anoAnterior, recolhidos = setOf(2026)
    )
}
