package br.com.tlmacedo.meuponto.presentation.components.botoes

import br.com.tlmacedo.meuponto.presentation.components.CamposDoGrupo
import br.com.tlmacedo.meuponto.presentation.components.GrupoRecolhivel
import br.com.tlmacedo.meuponto.presentation.components.CartaoDeGrupos
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.LinhaSwitch
import br.com.tlmacedo.meuponto.presentation.components.SeletorNeutro
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoData
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoDuracao
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoTexto
import br.com.tlmacedo.meuponto.presentation.components.campos.TemaDeCaptura
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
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
import android.content.Context
import android.content.res.Resources
import androidx.test.core.app.ApplicationProvider

private val recursos: Resources get() = ApplicationProvider.getApplicationContext<Context>().resources

/**
 * Capturas do padrão de salvar (C-92): barra de salvar (1 e N alterações, fonte 1× e 2×), barra de criar, aviso ao
 * sair, campos com valor anterior e seção com contador. Escuro 1, 360dp. Gravar com
 * `-Proborazzi.test.record=true`; saída em `src/test/snapshots/barra-salvar/`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h900dp-xxhdpi")
class BarraSalvarCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun gravar(nome: String, fonte: Float = 1f, tema: String = "dark", conteudo: @Composable () -> Unit) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent { TemaDeCaptura(tema, conteudo) }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/barra-salvar/$nome.png")
    }

    /** Barra de ponta a ponta, sem a margem de 16dp das capturas de campos. */
    private fun gravarBarra(nome: String, fonte: Float = 1f, conteudo: @Composable () -> Unit) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "dark") {
                Surface(modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.background) { conteudo() }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/barra-salvar/$nome.png")
    }

    @Test
    fun textos_no_singular_e_no_plural() {
        assertEquals("1 alteração não salva", textoAlteracoesNaoSalvas(recursos, 1))
        assertEquals("3 alterações não salvas", textoAlteracoesNaoSalvas(recursos, 3))
        assertEquals("Há 1 alteração não salva nesta tela.", textoAvisoSairSemSalvar(recursos, 1))
        assertEquals("Há 3 alterações não salvas nesta tela.", textoAvisoSairSemSalvar(recursos, 3))
    }

    @Test fun barra_1_alteracao() = gravarBarra("barra_1_alteracao") {
        BarraSalvar(quantidade = 1, salvando = false, podeSalvar = true, onDescartar = {}, onSalvar = {})
    }

    @Test fun barra_3_alteracoes() = gravarBarra("barra_3_alteracoes") {
        BarraSalvar(quantidade = 3, salvando = false, podeSalvar = true, onDescartar = {}, onSalvar = {})
    }

    @Test fun barra_1_alteracao_fonte2x() = gravarBarra("barra_1_alteracao_fonte2x", 2f) {
        BarraSalvar(quantidade = 1, salvando = false, podeSalvar = true, onDescartar = {}, onSalvar = {})
    }

    @Test fun barra_12_alteracoes_fonte2x() = gravarBarra("barra_12_alteracoes_fonte2x", 2f) {
        BarraSalvar(quantidade = 12, salvando = false, podeSalvar = true, onDescartar = {}, onSalvar = {})
    }

    @Test fun barra_invalida_salvar_desabilitado() = gravarBarra("barra_invalida") {
        BarraSalvar(quantidade = 2, salvando = false, podeSalvar = false, onDescartar = {}, onSalvar = {})
    }

    @Test fun barra_sem_alteracoes_nao_aparece() {
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "dark") {
                BarraSalvar(quantidade = 0, salvando = false, podeSalvar = true, onDescartar = {}, onSalvar = {})
            }
        }
        composeRule.onNodeWithText("Salvar").assertDoesNotExist()
        composeRule.onNodeWithText("Descartar").assertDoesNotExist()
    }

    @Test fun barra_criar() = gravarBarra("barra_criar") {
        BarraCriar(texto = "Criar versão", habilitado = true, salvando = false, onClick = {})
    }

    @Test fun barra_criar_fonte2x() = gravarBarra("barra_criar_fonte2x", 2f) {
        BarraCriar(texto = "Criar emprego", habilitado = false, salvando = false, onClick = {})
    }

    private fun gravarDialogo(nome: String, quantidade: Int, fonte: Float) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "dark") {
                DialogoSairSemSalvar(quantidade = quantidade, onSalvarESair = {}, onContinuar = {}, onDescartar = {})
            }
        }
        composeRule.onNode(isDialog()).captureRoboImage("src/test/snapshots/barra-salvar/$nome.png")
    }

    @Test fun dialogo_sair() = gravarDialogo("dialogo_sair", 3, 1f)

    @Test fun dialogo_sair_1_alteracao_fonte2x() = gravarDialogo("dialogo_sair_fonte2x", 1, 2f)

    @Test fun campos_com_valor_anterior_escuro() = gravar("campos_alterados_escuro") { CamposAlterados() }

    @Test fun campos_com_valor_anterior_claro() = gravar("campos_alterados_claro", tema = "light") { CamposAlterados() }

    @Test fun campos_com_valor_anterior_fonte2x() = gravar("campos_alterados_fonte2x", fonte = 2f) { CamposAlterados() }

    @Test fun secao_com_contador_fechada_e_aberta() = gravar("secao_contador") {
        CartaoDeGrupos {
            GrupoRecolhivel(
                titulo = "Jornada e Carga Horária", icone = IconesApp.Jornada, resumo = "Carga: 08:00 | Int: 01:00",
                expandido = false, onAlternar = {}, alteracoesPendentes = 3,
            ) {}
            GrupoRecolhivel(
                titulo = "Validação e Regras", icone = IconesApp.Regras, expandido = true, onAlternar = {},
                alteracoesPendentes = 1,
            ) {
                CamposDoGrupo {
                    LinhaSwitch("Exigir justificativa", checked = true, onCheckedChange = {}, valorAnterior = "desligado")
                }
            }
            GrupoRecolhivel(
                titulo = "Banco de Horas", icone = IconesApp.BancoHoras, resumo = "Desativado",
                expandido = false, onAlternar = {},
            ) {}
        }
    }

    @Composable
    private fun CamposAlterados() {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
            CampoTexto(valor = "Jornada 2027", onValorChange = {}, rotulo = "Descrição da versão", valorAnterior = "Jornada 2026")
            CampoData(data = LocalDate.of(2027, 1, 1), onDataChange = {}, rotulo = "Data início", valorAnterior = "01/01/2026")
            CampoDuracao(minutos = 420, onMinutosChange = {}, rotulo = "Carga horária diária", valorAnterior = "8h")
            CampoTexto(valor = "Sem alteração", onValorChange = {}, rotulo = "Campo igual ao salvo")
            CampoTexto(valor = "", onValorChange = {}, rotulo = "Campo alterado com erro", erro = "Informe um valor", valorAnterior = "Antigo")
            LinhaSwitch(titulo = "Tolerância só no primeiro intervalo", checked = false, onCheckedChange = {}, valorAnterior = "ligado")
            SeletorNeutro(
                opcoes = listOf(true, false), selecionada = false, rotuloDaOpcao = { if (it) "Crédito" else "Débito" },
                onSelecionar = {}, valorAnterior = "Crédito",
            )
        }
    }
}
