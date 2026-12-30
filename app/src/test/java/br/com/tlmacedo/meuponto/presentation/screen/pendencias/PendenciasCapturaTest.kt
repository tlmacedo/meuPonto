package br.com.tlmacedo.meuponto.presentation.screen.pendencias

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.domain.model.Inconsistencia
import br.com.tlmacedo.meuponto.domain.model.InconsistenciaDetectada
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.usecase.backup.VerificarBackupSaudavelUseCase.StatusBackup
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.CalcularSaudeDoEmpregoUseCase.SaudeEmprego
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ListarPendenciasPontoUseCase.ResultadoPendencias
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.detalheDistanciaDoLocal
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.detalheIntervaloRealizado
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.detalheJornadaExcedida
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.YearMonth

/**
 * Capturas da tela Pendências no padrão das telas refeitas (cartão de saúde neutro, seções recolhíveis, linhas
 * finas por dia), 360dp, escuro, claro e fonte 2.0×. Gravar com `-Proborazzi.test.record=true`;
 * saída em `src/test/snapshots/pendencias/`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h1000dp-xxhdpi")
class PendenciasCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun dia(
        dia: Int,
        vararg itens: Pair<Inconsistencia, TextoDominio?>,
        pontos: Int = 1,
        justificativa: String? = null
    ) = PendenciaDia(
        data = LocalDate.of(2026, 12, dia),
        inconsistencias = itens.map { InconsistenciaDetectada(it.first, it.second) },
        quantidadePontos = pontos,
        temJustificativa = justificativa != null,
        justificativa = justificativa
    )

    private val estado = PendenciasUiState(
        mesReferencia = YearMonth.of(2026, 12),
        saude = SaudeEmprego(
            totalPendenciasMes = 5,
            temBloqueantes = true,
            backupStatus = StatusBackup.Atrasado(9),
            percentualSaude = 72,
            totalPendenciasAbertas = 5,
            totalPendenciasJustificadas = 1
        ),
        resultado = ResultadoPendencias(
            bloqueados = listOf(
                // Detalhe é chave desde a C-88 (PR 19): os exemplos usam os detalhes que o domínio de fato produz.
                dia(1, Inconsistencia.ENTRADA_SEM_SAIDA_PASSADO to detalheIntervaloRealizado(50, 60))
            ),
            pendentes = listOf(
                dia(
                    3,
                    Inconsistencia.COMPROVANTE_AUSENTE to detalheDistanciaDoLocal(350),
                    Inconsistencia.INTERVALO_INTERJORNADA_INSUFICIENTE to null
                ),
                dia(
                    4,
                    Inconsistencia.COMPROVANTE_AUSENTE to null,
                    justificativa = "Comprovante enviado por e-mail ao RH."
                ),
                dia(7, Inconsistencia.FALTA_SEM_JUSTIFICATIVA to null, pontos = 0)
            ),
            informativos = listOf(dia(8, Inconsistencia.SALDO_NEGATIVO to detalheJornadaExcedida(720, 600))),
            emAndamento = emptyList(),
            normais = emptyList()
        )
    )

    private fun gravar(nome: String, fonte: Float, tema: String, ui: PendenciasUiState = estado) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                PendenciasContent(
                    uiState = ui,
                    subtitulo = "SIDIA INSTITUTO DE CIÊNCIA E TECNOLOGIA",
                    logo = null,
                    snackbarHostState = SnackbarHostState(),
                    onNavigateBack = {},
                    onNavigateToDia = {},
                    onEvent = {},
                    diasExpandidosInicial = setOf(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 4))
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/pendencias/$nome.png")
    }

    @Test fun escuro() = gravar("escuro", 1f, "dark")

    @Test fun claro() = gravar("claro", 1f, "light")

    @Config(qualifiers = "pt-rBR-w360dp-h3600dp-xxhdpi")
    @Test fun escuro_fonte2x() = gravar("escuro_fonte2x", 2f, "dark")

    @Config(qualifiers = "pt-rBR-w360dp-h3600dp-xxhdpi")
    @Test fun claro_fonte2x_sem_backup() = gravar(
        "claro_fonte2x_nunca_backup", 2f, "light",
        estado.copy(saude = estado.saude!!.copy(backupStatus = StatusBackup.NuncaRealizado))
    )

    @Test fun vazio_mantem_estado_padrao() {
        val vazio = estado.copy(
            resultado = ResultadoPendencias(emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
        )
        assertEquals(emptyList<Any>(), vazio.secoes)
    }

    @Test fun secoes_ocultam_vazias_e_ordenam_por_data_decrescente() {
        val nomes = estado.secoes.map { it.first }
        assertEquals(
            listOf(SecaoPendencias.BLOQUEADOS, SecaoPendencias.PENDENTES, SecaoPendencias.INFORMATIVOS),
            nomes
        )
        assertEquals(listOf(7, 4, 3), estado.secoes[1].second.map { it.data.dayOfMonth })
    }

    @Test fun rotulo_do_dia_sem_ponto_da_abreviacao() {
        assertEquals("ter, 01/12", rotuloDiaCurto(LocalDate.of(2026, 12, 1)))
    }
}
