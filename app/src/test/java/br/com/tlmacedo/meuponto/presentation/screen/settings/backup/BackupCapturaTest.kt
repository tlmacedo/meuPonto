package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.domain.repository.CloudFile
import br.com.tlmacedo.meuponto.domain.repository.LocalBackupFile
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDateTime
import java.time.ZoneId

private const val TELA = "pt-rBR-w360dp-h800dp-xhdpi"
private const val TELA_ALTA = "pt-rBR-w360dp-h1500dp-xhdpi"
private const val TELA_MUITO_ALTA = "pt-rBR-w360dp-h3000dp-xhdpi"

/**
 * Capturas do Backup e Dados redesenhado (cartão do último backup e cartão neutro com 6 seções recolhíveis):
 * Escuro 1 e Claro, 360dp, fonte 1.0× e 2.0×. Gravar com `-Proborazzi.test.record=true`; saída em
 * `src/test/snapshots/backup/`. Sem Hilt: usa o corpo sem estado.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = TELA)
class BackupCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun instante(dia: Int) =
        LocalDateTime.of(2026, 12, dia, 2, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun arquivo(dia: Int, tamanho: Long) =
        CloudFile(id = "$dia", name = "b$dia.zip", size = tamanho, modifiedTime = instante(dia), mimeType = "application/zip")

    private fun local(dia: Int) = LocalBackupFile(
        nome = "meuponto_back_202612${dia}_020000.zip",
        caminho = "/tmp/$dia.zip",
        tamanho = 18_400_000L,
        dataCriacao = instante(dia),
    )

    private val conectado = BackupUiState(
        isLoading = false,
        totalEmpregos = 2,
        totalPontos = 1284,
        totalFeriados = 38,
        tamanhoBanco = "3,1 MB",
        tamanhoImagens = "15,3 MB",
        tamanhoEstimado = "18,4 MB",
        backupAutomaticoLocalAtivo = true,
        backupHora = 2,
        backupMinuto = 0,
        backupNuvemAtivo = true,
        isGoogleAutenticado = true,
        verificandoGoogle = false,
        verificandoDropbox = false,
        verificandoOneDrive = false,
        contaGoogle = "pessoa@exemplo.com",
        ultimoBackupNuvem = instante(25),
        backupsNuvem = listOf(arquivo(25, 19_300_000L), arquivo(24, 19_200_000L)),
        backupsLocais = (25 downTo 14).map(::local),
        ultimoBackupLocal = instante(25) - 1,
        mesesParaLimpeza = 6,
    )

    private val semNada = BackupUiState(
        isLoading = true,
        verificandoGoogle = false,
        verificandoDropbox = false,
        verificandoOneDrive = false,
    )

    private fun mostrar(fonte: Float, tema: String, conteudo: @Composable () -> Unit) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    conteudo()
                }
            }
        }
    }

    private fun gravar(
        nome: String,
        fonte: Float = 1f,
        tema: String = "dark",
        estado: BackupUiState = conectado,
        abertas: Set<SecaoBackup> = emptySet(),
    ) {
        mostrar(fonte, tema) {
            BackupCorpo(
                uiState = estado,
                dialogos = BackupTelaDialogos(),
                onAction = {}, onExportar = {}, onRestaurarDeArquivo = {},
                onImportarPontoFacil = {}, onEscolherPasta = {},
                abertasDeInicio = abertas,
            )
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/backup/$nome.png")
    }

    @Test fun fechado_escuro() = gravar("fechado_escuro")

    @Test fun fechado_claro() = gravar("fechado_claro", tema = "light")

    @Test
    @Config(sdk = [35], qualifiers = TELA_MUITO_ALTA)
    fun fechado_escuro_fonte2x() = gravar("fechado_escuro_fonte2x", fonte = 2f)

    @Test fun sem_backup() = gravar("sem_backup", estado = semNada)

    @Test
    @Config(sdk = [35], qualifiers = TELA_ALTA)
    fun nuvem() = gravar("nuvem", abertas = setOf(SecaoBackup.NUVEM))

    @Test
    @Config(sdk = [35], qualifiers = TELA_ALTA)
    fun nuvem_desconectada() = gravar("nuvem_desconectada", estado = semNada, abertas = setOf(SecaoBackup.NUVEM))

    @Test
    @Config(sdk = [35], qualifiers = TELA_MUITO_ALTA)
    fun nuvem_fonte2x() = gravar("nuvem_fonte2x", fonte = 2f, abertas = setOf(SecaoBackup.NUVEM))

    @Test
    @Config(sdk = [35], qualifiers = TELA_ALTA)
    fun agendamento() = gravar("agendamento", abertas = setOf(SecaoBackup.AGENDAMENTO))

    @Test
    @Config(sdk = [35], qualifiers = TELA_MUITO_ALTA)
    fun agendamento_fonte2x() = gravar("agendamento_fonte2x", fonte = 2f, abertas = setOf(SecaoBackup.AGENDAMENTO))

    @Test
    @Config(sdk = [35], qualifiers = TELA_ALTA)
    fun locais_claro() = gravar("locais_claro", tema = "light", abertas = setOf(SecaoBackup.LOCAIS))

    @Test
    @Config(sdk = [35], qualifiers = TELA_ALTA)
    fun locais_vazio() = gravar("locais_vazio", estado = semNada, abertas = setOf(SecaoBackup.LOCAIS))

    @Test
    @Config(sdk = [35], qualifiers = TELA_MUITO_ALTA)
    fun locais_fonte2x() = gravar("locais_fonte2x", fonte = 2f, abertas = setOf(SecaoBackup.LOCAIS))

    @Test
    @Config(sdk = [35], qualifiers = TELA_ALTA)
    fun restaurar_e_dados() =
        gravar("restaurar_e_dados", abertas = setOf(SecaoBackup.RESTAURAR, SecaoBackup.DADOS))

    @Test
    @Config(sdk = [35], qualifiers = TELA_MUITO_ALTA)
    fun restaurar_e_dados_fonte2x() = gravar(
        "restaurar_e_dados_fonte2x", fonte = 2f, abertas = setOf(SecaoBackup.RESTAURAR, SecaoBackup.DADOS)
    )

    @Test fun manutencao_claro() = gravar("manutencao_claro", tema = "light", abertas = setOf(SecaoBackup.MANUTENCAO))

    @Test
    @Config(sdk = [35], qualifiers = TELA_MUITO_ALTA)
    fun manutencao_fonte2x() = gravar("manutencao_fonte2x", fonte = 2f, abertas = setOf(SecaoBackup.MANUTENCAO))

    private fun gravarModal(nome: String, fonte: Float) {
        mostrar(fonte, "dark") {
            BackupsLocaisModal(
                backups = conectado.backupsLocais,
                onDismiss = {}, onInfo = {}, onRestaurar = {}, onExcluir = {}, onLimparTodos = {},
            )
        }
        composeRule.onNode(isDialog()).captureRoboImage("src/test/snapshots/backup/$nome.png")
    }

    @Test fun modal_de_backups() = gravarModal("modal", 1f)

    @Test fun modal_de_backups_fonte2x() = gravarModal("modal_fonte2x", 2f)
}
