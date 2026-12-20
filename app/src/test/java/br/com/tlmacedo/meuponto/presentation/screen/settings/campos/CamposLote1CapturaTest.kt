package br.com.tlmacedo.meuponto.presentation.screen.settings.campos

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.presentation.components.campos.TemaDeCaptura
import br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.ajustes.AjusteFormCampos
import br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.ajustes.AjusteSaldoEmpregoUiState
import br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.ciclos.NovoEventoSaldoCampos
import br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.editar.EditarEmpregoContent
import br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.editar.EditarEmpregoUiState
import br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.editar.SecaoFormulario
import br.com.tlmacedo.meuponto.presentation.screen.settings.horarios.CamposEntradaSaida
import br.com.tlmacedo.meuponto.presentation.screen.settings.versoes.CamposSimulacaoPagamento
import br.com.tlmacedo.meuponto.presentation.screen.settings.versoes.EditarVersaoContent
import br.com.tlmacedo.meuponto.presentation.screen.settings.versoes.EditarVersaoUiState
import br.com.tlmacedo.meuponto.presentation.screen.settings.versoes.SecaoVersao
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
 * Capturas do lote 1 da troca de campos (C-87): as cinco telas de Configurações que passaram a usar a família de
 * campos padrão. Escuro 1 (tema "dark"), 360dp, fonte 1.0× e 2.0×. Gravar com
 * `-Proborazzi.test.record=true`; saída em `src/test/snapshots/campos-lote1/`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h2400dp-xxhdpi")
class CamposLote1CapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun gravar(nome: String, fonte: Float, conteudo: @Composable () -> Unit) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent { TemaDeCaptura("dark", conteudo) }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/campos-lote1/$nome.png")
    }

    // ---- 1. Editar emprego -------------------------------------------------------------------------------

    private val emprego = EditarEmpregoUiState(
        isLoading = false,
        isNovoEmprego = false,
        nome = "Empresa Exemplo Ltda",
        apelido = "Empresa Exemplo",
        endereco = "Av. Paulista, 1000 - São Paulo/SP",
        dataInicioTrabalho = LocalDate.of(2023, 1, 9),
        dataTerminoTrabalho = null,
        secaoExpandida = SecaoFormulario.DADOS_BASICOS,
        originalNome = "Empresa Exemplo Ltda", originalApelido = "Empresa Exemplo",
        originalEndereco = "Av. Paulista, 1000 - São Paulo/SP", originalDataInicioTrabalho = LocalDate.of(2023, 1, 9),
    )

    @Test fun emprego_dados_basicos() = gravar("emprego_dados_basicos", 1f) {
        EditarEmpregoContent(uiState = emprego, onAction = {})
    }

    @Test fun emprego_dados_basicos_fonte2x() = gravar("emprego_dados_basicos_fonte2x", 2f) {
        EditarEmpregoContent(uiState = emprego, onAction = {})
    }

    @Test fun emprego_novo_cargo_inicial() = gravar("emprego_novo_cargo_inicial", 1f) {
        EditarEmpregoContent(
            uiState = EditarEmpregoUiState(
                isLoading = false, isNovoEmprego = true, nome = "Empresa Nova", funcaoInicial = "Desenvolvedor Android",
                salarioInicial = 4250.0, secaoExpandida = SecaoFormulario.CARGO_INICIAL,
            ),
            onAction = {},
        )
    }

    // ---- 2. Ajuste de saldo ------------------------------------------------------------------------------

    private val ajuste = AjusteSaldoEmpregoUiState(
        isLoading = false, mostrarDialogNovo = true, formData = LocalDate.of(2026, 12, 18),
        formHoras = 2, formMinutos = 30, formTipo = TipoAjusteSaldo.MANUAL,
        formJustificativa = "Ajuste combinado com o RH na reunião de fechamento do mês, conforme e-mail",
    )

    @Test fun ajuste_saldo() = gravar("ajuste_saldo", 1f) { AjusteFormCampos(ajuste, onAction = {}) }

    @Test fun ajuste_saldo_fonte2x() = gravar("ajuste_saldo_fonte2x", 2f) { AjusteFormCampos(ajuste, onAction = {}) }

    // ---- 3. Início de ciclo / novo evento de saldo -------------------------------------------------------

    @Composable
    private fun eventoSaldo() = NovoEventoSaldoCampos(
        tipo = TipoAjusteSaldo.MANUAL, onTipoChange = {}, data = LocalDate.of(2026, 12, 1), onDataChange = {},
        isCredito = true, onCreditoChange = {}, horas = 12, minutos = 40, onDuracaoChange = {},
        justificativa = "Saldo trazido do sistema antigo", onJustificativaChange = {},
    )

    @Test fun ciclo_novo_evento() = gravar("ciclo_novo_evento", 1f) { eventoSaldo() }

    @Test fun ciclo_novo_evento_fonte2x() = gravar("ciclo_novo_evento_fonte2x", 2f) { eventoSaldo() }

    // ---- 4. Editar versão --------------------------------------------------------------------------------

    private fun versao(secao: SecaoVersao) = EditarVersaoUiState(
        isLoading = false, isNovaVersao = false, descricao = "Jornada 2026",
        dataInicio = LocalDate.of(2026, 3, 1), dataFim = null, secaoExpandida = secao,
        bancoHorasHabilitado = true, dataInicioCicloBancoAtual = LocalDate.of(2026, 9, 1),
        saldoInicialHoras = 12, saldoInicialMinutos = 40,
        // Sem alterações pendentes: os originais iguais aos valores (capturas dos campos, sem a barra de salvar)
        empregoId = 1L, originalDescricao = "Jornada 2026", originalDataInicio = LocalDate.of(2026, 3, 1),
        originalBancoHorasHabilitado = true, originalDataInicioCicloBancoAtual = LocalDate.of(2026, 9, 1),
        originalSaldoInicialHoras = 12, originalSaldoInicialMinutos = 40,
    )

    @Test fun versao_horas_extras_noturno() = gravar("versao_horas_extras_noturno", 1f) {
        EditarVersaoContent(versao(SecaoVersao.HORAS_EXTRAS_NOTURNO), onAction = {}, onNavigateBack = {}, snackbarHostState = remember { SnackbarHostState() })
    }

    @Test fun versao_horas_extras_noturno_fonte2x() = gravar("versao_horas_extras_noturno_fonte2x", 2f) {
        EditarVersaoContent(versao(SecaoVersao.HORAS_EXTRAS_NOTURNO), onAction = {}, onNavigateBack = {}, snackbarHostState = remember { SnackbarHostState() })
    }

    @Test fun versao_vigencia() = gravar("versao_vigencia", 1f) {
        EditarVersaoContent(versao(SecaoVersao.VIGENCIA_IDENTIFICACAO), onAction = {}, onNavigateBack = {}, snackbarHostState = remember { SnackbarHostState() })
    }

    @Test fun versao_vigencia_fonte2x() = gravar("versao_vigencia_fonte2x", 2f) {
        EditarVersaoContent(versao(SecaoVersao.VIGENCIA_IDENTIFICACAO), onAction = {}, onNavigateBack = {}, snackbarHostState = remember { SnackbarHostState() })
    }

    @Test fun versao_banco_horas() = gravar("versao_banco_horas", 1f) {
        EditarVersaoContent(versao(SecaoVersao.BANCO_HORAS), onAction = {}, onNavigateBack = {}, snackbarHostState = remember { SnackbarHostState() })
    }

    @Test fun versao_banco_horas_fonte2x() = gravar("versao_banco_horas_fonte2x", 2f) {
        EditarVersaoContent(versao(SecaoVersao.BANCO_HORAS), onAction = {}, onNavigateBack = {}, snackbarHostState = remember { SnackbarHostState() })
    }

    // A seção "Horas extras e noturno" só aparece em debug (BuildConfig), então captura os campos direto.
    @Test fun versao_simulacao() = gravar("versao_simulacao", 1f) {
        CamposSimulacaoPagamento(versao(SecaoVersao.HORAS_EXTRAS_NOTURNO).copy(adicionalNoturnoTexto = "5"), onAction = {})
    }

    @Test fun versao_simulacao_fonte2x() = gravar("versao_simulacao_fonte2x", 2f) {
        CamposSimulacaoPagamento(
            versao(SecaoVersao.HORAS_EXTRAS_NOTURNO).copy(adicionalNoturnoTexto = "5000"), onAction = {},
        )
    }

    // ---- 6. Subitens no padrão (recuo, durações, switches, sliders neutros) ----------------------------------

    @Test fun versao_jornada() = gravar("versao_jornada", 1f) {
        EditarVersaoContent(versao(SecaoVersao.JORNADA_CARGA), onAction = {}, onNavigateBack = {}, snackbarHostState = remember { SnackbarHostState() })
    }

    @Test fun versao_jornada_fonte2x() = gravar("versao_jornada_fonte2x", 2f) {
        EditarVersaoContent(versao(SecaoVersao.JORNADA_CARGA), onAction = {}, onNavigateBack = {}, snackbarHostState = remember { SnackbarHostState() })
    }

    @Test fun versao_fechamento() = gravar("versao_fechamento", 1f) {
        EditarVersaoContent(versao(SecaoVersao.FECHAMENTO_SALDO), onAction = {}, onNavigateBack = {}, snackbarHostState = remember { SnackbarHostState() })
    }

    @Test fun versao_fechamento_fonte2x() = gravar("versao_fechamento_fonte2x", 2f) {
        EditarVersaoContent(versao(SecaoVersao.FECHAMENTO_SALDO), onAction = {}, onNavigateBack = {}, snackbarHostState = remember { SnackbarHostState() })
    }

    // ---- 5. Horários -------------------------------------------------------------------------------------

    @Test fun horarios_turno() = gravar("horarios_turno", 1f) {
        CamposEntradaSaida(LocalTime.of(8, 0), LocalTime.of(12, 0), {}, {}, turno = 1)
    }

    @Test fun horarios_turno_fonte2x() = gravar("horarios_turno_fonte2x", 2f) {
        CamposEntradaSaida(LocalTime.of(8, 0), null, {}, {}, turno = 1)
    }
}
