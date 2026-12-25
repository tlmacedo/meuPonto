package br.com.tlmacedo.meuponto.presentation.screen.auditoria

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.domain.model.AcaoAuditoria
import br.com.tlmacedo.meuponto.domain.model.AuditLog
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Capturas da Auditoria redesenhada (cartão neutro por dia, ícones por ação sem cor, filtros em cartão neutro):
 * Escuro 1 e Claro, 360dp, fonte 1.0× e 2.0×; lista com resumo, lista com filtros abertos e vazio.
 * Gravar com `-Proborazzi.test.record=true`; saída em `src/test/snapshots/auditoria/`. Sem Hilt: usa o corpo
 * sem estado. Não captura a folha de detalhes nem campos com foco.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h800dp-xxhdpi")
class AuditoriaCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun gravarTela(nome: String, fonte: Float, tema: String, estado: AuditoriaUiState) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AuditoriaCorpo(
                        uiState = estado,
                        onNavigateToAssinatura = {},
                        onFiltroChanged = {},
                        onLogClick = {},
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/auditoria/$nome.png")
    }

    private fun log(id: Long, acao: AcaoAuditoria, entidade: String, dia: LocalDate, hora: String, antes: String? = null) =
        AuditLog(
            id = id, entidade = entidade, entidadeId = 1200 + id, acao = acao,
            dadosAnteriores = antes, criadoEm = LocalDateTime.of(dia, java.time.LocalTime.parse(hora)),
        )

    private val dia1 = LocalDate.of(2026, 12, 24)
    private val dia2 = LocalDate.of(2026, 12, 23)

    private val logs = listOf(
        log(1, AcaoAuditoria.INSERT, "Ponto", dia1, "08:02:11"),
        log(2, AcaoAuditoria.UPDATE, "Ponto", dia1, "07:58:40", antes = "hora=08:00"),
        log(3, AcaoAuditoria.SOFT_DELETE, "Ponto", dia1, "07:41:03"),
        log(4, AcaoAuditoria.RESTORE, "Ponto", dia2, "18:20:55"),
        log(5, AcaoAuditoria.DELETE, "Emprego", dia2, "12:00:09"),
        log(6, AcaoAuditoria.PERMANENT_DELETE, "Ponto", dia2, "09:12:30"),
    )

    private val comLogs = AuditoriaUiState(
        logs = logs,
        logsAgrupados = logs.groupBy { it.data },
        isPremiumAtivo = true,
        empregoApelido = "Prefeitura Municipal",
    )

    private val comFiltros = comLogs.copy(
        showFiltros = true,
        filtroAtivo = FiltroAuditoria(
            acoes = setOf(AcaoAuditoria.UPDATE, AcaoAuditoria.RESTORE),
            entityTypes = setOf("Ponto"),
            dataInicio = LocalDate.of(2026, 12, 1),
        ),
    )

    private val vazio = AuditoriaUiState(isPremiumAtivo = true)

    @Test fun escuro_lista() = gravarTela("escuro_lista", 1f, "dark", comLogs)

    @Test fun claro_lista() = gravarTela("claro_lista", 1f, "light", comLogs)

    @Test fun escuro_filtros() = gravarTela("escuro_filtros", 1f, "dark", comFiltros)

    @Test fun claro_filtros() = gravarTela("claro_filtros", 1f, "light", comFiltros)

    @Test fun claro_vazio() = gravarTela("claro_vazio", 1f, "light", vazio)

    @Test fun escuro_free() = gravarTela("escuro_free", 1f, "dark", comLogs.copy(isPremiumAtivo = false))

    @Test fun escuro_lista_fonte2x() = gravarTela("escuro_lista_fonte2x", 2f, "dark", comLogs)

    @Test fun claro_filtros_fonte2x() = gravarTela("claro_filtros_fonte2x", 2f, "light", comFiltros)
}
