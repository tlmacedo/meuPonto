package br.com.tlmacedo.meuponto.presentation.screen.home

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.domain.model.OpcoesCompartilhamentoDia
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.usecase.ponto.GerarTextoCompartilhamentoDiaUseCase
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * Fidelidade das sobras da Home (C-88, PR 31): os dois pontos que ainda mostravam a descrição GRAVADA do tipo de
 * ausência (`TipoAusencia.descricao`, em português fixo) passaram a resolver o rótulo no idioma do app. Em
 * português a frase é igual, caractere a caractere, ao literal de antes (copiado de `TipoAusencia.kt`).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class HomeTextosSobrasFidelidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val data = LocalDate.of(2026, 11, 10)

    private val antes: Map<TipoAusencia, String> = mapOf(
        TipoAusencia.Folga to "Folga semanal",
        TipoAusencia.Ferias to "Férias",
        TipoAusencia.Feriado.Oficial to "Feriado",
        TipoAusencia.Feriado.DiaPonte to "Dia ponte",
        TipoAusencia.Feriado.Facultativo to "Facultativo",
        TipoAusencia.Atestado to "Atestado",
        TipoAusencia.Declaracao to "Declaração",
        TipoAusencia.Abono to "Abono",
        TipoAusencia.DayOff to "Day off",
        TipoAusencia.Treinamento to "Treinamento",
        TipoAusencia.CompensacaoBanco to "Diminuir banco de horas",
        TipoAusencia.Falta.Justificada to "Falta justificada",
        TipoAusencia.Falta.Injustificada to "Falta injustificada",
    )

    @Test
    fun `classificacao do resumo do dia com ausencia mostra a mesma frase de antes`() {
        // HomeUiState.kt (classificacaoResumoDia): antes `ausencia.tipoDescricao`.
        assertEquals(TipoAusencia.todos.toSet(), antes.keys)
        antes.forEach { (tipo, frase) ->
            val estado = HomeUiState(
                dataSelecionada = data,
                ausenciaDoDia = Ausencia(empregoId = 1, tipo = tipo, dataInicio = data)
            )
            assertEquals(frase, estado.classificacaoResumoDia(context.resources))
        }
    }

    @Test
    fun `texto compartilhado do dia com ausencia mostra a mesma linha de antes`() {
        // HomeCompartilharDia.kt:53: antes `resumoDia.tipoAusencia?.descricao` dentro de "Dia: %1$s".
        val gerar = GerarTextoCompartilhamentoDiaUseCase(resolvedorDeTeste(context))
        val opcoes = OpcoesCompartilhamentoDia(
            horarios = true, trabalhado = false, saldoDia = false, bancoHoras = false, comprovantes = false
        )
        antes.forEach { (tipo, frase) ->
            val dados = HomeUiState(
                dataSelecionada = data,
                resumoDia = ResumoDia(data = data, tipoAusencia = tipo)
            ).paraCompartilhamento()
            assertEquals("Dia: $frase", gerar(dados, opcoes).lines()[1])
        }
    }
}
