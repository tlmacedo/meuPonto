package br.com.tlmacedo.meuponto.presentation.screen.ausencias.form

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoFolga
import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.EstadoCiclo
import br.com.tlmacedo.meuponto.domain.model.ferias.SaldoCiclo
import br.com.tlmacedo.meuponto.domain.usecase.ferias.CicloComSaldo
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.list.AusenciaFormUiState
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.list.ModoPeriodo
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
import java.time.LocalTime

/**
 * Capturas de "Nova/Editar ausência" no padrão das telas refeitas (C-80): cartões por assunto, campos padrão (período
 * em um campo só), barra de salvar/criar, 360dp, Escuro 1, Claro e fonte 2.0×. Gravar com
 * `-Proborazzi.test.record=true`; saída em `src/test/snapshots/ausencias/form/`.
 *
 * As datas são sempre passadas (o contador de férias depende de "início no futuro" e mudaria o quadro com o tempo).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h1400dp-xxhdpi")
class AusenciaFormCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val ciclo = CicloFerias(
        id = 4, empregoId = 1, numero = 4, inicioAquisitivo = LocalDate.of(2024, 11, 10),
        fimAquisitivo = LocalDate.of(2025, 11, 9), fimConcessivo = LocalDate.of(2026, 11, 9)
    )

    private val feriasGravada = Ausencia(
        id = 41, empregoId = 1, tipo = TipoAusencia.Ferias, dataInicio = LocalDate.of(2026, 1, 12),
        dataFim = LocalDate.of(2026, 1, 26), periodoAquisitivoId = 4, descricao = "Férias",
        dataInicioPeriodoAquisitivo = ciclo.inicioAquisitivo, dataFimPeriodoAquisitivo = ciclo.fimAquisitivo
    )

    private val declaracaoGravada = Ausencia(
        id = 31, empregoId = 1, tipo = TipoAusencia.Declaracao, dataInicio = LocalDate.of(2026, 12, 1),
        observacao = "Consulta médica", horaInicio = LocalTime.of(14, 0),
        duracaoDeclaracaoMinutos = 120, duracaoAbonoMinutos = 120
    )

    private fun cicloComSaldo() = CicloComSaldo(ciclo, SaldoCiclo(30, 0, 15, 0, 0), EstadoCiclo.DISPONIVEL, listOf(feriasGravada))

    /** Férias gravadas, abertas para editar, com o período e a observação já alterados (2 alterações). */
    private fun feriasEditando() = AusenciaFormUiState.fromAusencia(feriasGravada).copy(
        empregoApelido = "Sidia",
        salvo = feriasGravada,
        dataInicioTrabalho = LocalDate.of(2021, 11, 10),
        ciclosDisponiveis = listOf(cicloComSaldo()),
        cicloSelecionado = cicloComSaldo(),
        dataInicio = LocalDate.of(2026, 2, 2),
        dataFim = LocalDate.of(2026, 2, 16),
        observacao = "Viagem em família",
    )

    private fun declaracaoNova() = AusenciaFormUiState(
        empregoId = 1, empregoApelido = "Sidia", tipo = TipoAusencia.Declaracao,
        dataInicio = LocalDate.of(2026, 12, 24), horaInicio = LocalTime.of(14, 0),
        duracaoDeclaracaoHoras = 2, duracaoDeclaracaoMinutos = 0, duracaoAbonoHoras = 2, duracaoAbonoMinutos = 0,
        jornadaPrevistaMinutos = 480, horasTrabalhadasMinutos = 360, observacao = "Consulta médica",
    )

    private fun gravar(nome: String, fonte: Float, tema: String, ui: AusenciaFormUiState) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                AusenciaFormContent(
                    uiState = ui,
                    snackbarHostState = SnackbarHostState(),
                    onAction = {},
                    onVoltarTopo = {},
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/ausencias/form/$nome.png")
    }

    @Test fun escuro_ferias_editando() = gravar("escuro_ferias_editando", 1f, "dark", feriasEditando())

    @Test fun claro_ferias_editando() = gravar("claro_ferias_editando", 1f, "light", feriasEditando())

    @Test fun escuro_ferias_quantidade_de_dias() = gravar(
        "escuro_ferias_quantidade_de_dias", 1f, "dark",
        feriasEditando().copy(modoPeriodo = ModoPeriodo.QUANTIDADE_DIAS, quantidadeDias = 5)
    )

    @Test fun escuro_ferias_novas_sem_ciclo() = gravar(
        "escuro_ferias_novas_sem_ciclo", 1f, "dark",
        AusenciaFormUiState(
            empregoId = 1, empregoApelido = "Sidia", tipo = TipoAusencia.Ferias,
            dataInicio = LocalDate.of(2026, 3, 2), dataFim = LocalDate.of(2026, 3, 16),
            dataInicioPeriodoAquisitivo = ciclo.inicioAquisitivo, dataFimPeriodoAquisitivo = ciclo.fimAquisitivo,
        )
    )

    @Test fun escuro_declaracao_nova() = gravar("escuro_declaracao_nova", 1f, "dark", declaracaoNova())

    @Test fun claro_declaracao_editando() = gravar(
        "claro_declaracao_editando", 1f, "light",
        AusenciaFormUiState.fromAusencia(declaracaoGravada).copy(
            empregoApelido = "Sidia", salvo = declaracaoGravada, jornadaPrevistaMinutos = 480,
            horasTrabalhadasMinutos = 360, horaInicio = LocalTime.of(15, 30)
        )
    )

    @Test fun escuro_folga_nova() = gravar(
        "escuro_folga_nova", 1f, "dark",
        AusenciaFormUiState(
            empregoId = 1, empregoApelido = "Sidia", tipo = TipoAusencia.DayOff, tipoFolga = TipoFolga.COMPENSACAO,
            dataInicio = LocalDate.of(2026, 12, 28), dataFim = LocalDate.of(2026, 12, 28),
        )
    )

    @Test fun escuro_atestado_novo_com_comprovante_vazio() = gravar(
        "escuro_atestado_novo_com_comprovante_vazio", 1f, "dark",
        AusenciaFormUiState(
            empregoId = 1, empregoApelido = "Sidia", tipo = TipoAusencia.Atestado,
            dataInicio = LocalDate.of(2026, 12, 22), dataFim = LocalDate.of(2026, 12, 23),
            observacao = "Gripe",
        )
    )

    @Config(qualifiers = "pt-rBR-w360dp-h2600dp-xxhdpi")
    @Test fun escuro_fonte2x() = gravar("escuro_fonte2x", 2f, "dark", declaracaoNova())

    @Config(qualifiers = "pt-rBR-w360dp-h2600dp-xxhdpi")
    @Test fun claro_ferias_fonte2x() = gravar("claro_ferias_fonte2x", 2f, "light", feriasEditando())
}
