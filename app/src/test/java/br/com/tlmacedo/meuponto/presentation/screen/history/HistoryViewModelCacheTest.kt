package br.com.tlmacedo.meuponto.presentation.screen.history

import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Cache de saldos no ViewModel (review do PR #100, item E). */
@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelCacheTest {

    private val h = HistoryVmHarness()

    @Before
    fun setUp() = h.preparar()

    @After
    fun tearDown() = h.encerrar()

    @Test
    fun `reemitir o emprego ativo com o mesmo id e outro conteudo recalcula os saldos`() {
        h.criarViewModel()
        val antes = h.chamadasBanco
        assertTrue("sem cálculo na abertura", antes > 0)

        // Mesmo emprego (id 1) editado: o objeto novo muda a jornada/banco de horas.
        h.empregoAtivo.value = h.emprego(id = 1L, nome = "Emprego Teste editado")
        h.avancar()

        assertTrue("sem recálculo: antes=$antes depois=${h.chamadasBanco}", h.chamadasBanco > antes)
    }
}
