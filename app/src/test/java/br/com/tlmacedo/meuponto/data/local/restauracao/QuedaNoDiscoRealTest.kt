package br.com.tlmacedo.meuponto.data.local.restauracao

import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * A matriz do [QuedaNaAplicacaoTest] com as operações do sistema de verdade, inclusive cada sincronização (C-122). Uma
 * falha por cenário; a queda dupla e a queda de energia continuam só no disco simulado.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class QuedaNoDiscoRealTest {

    @get:Rule
    val temporaria = TemporaryFolder()

    private var contador = 0
    private lateinit var matriz: MatrizNoDiscoReal

    @Before
    fun setup() {
        matriz = MatrizNoDiscoReal(ApplicationProvider.getApplicationContext(), temporaria.newFolder("moldes")) {
            val raiz = File(temporaria.root, "c${contador++}")
            PastasRestauracao(File(raiz, "databases/meuponto.db"), File(raiz, "files"), File(raiz, "no_backup/restauracao_local"))
        }
    }

    // Contados à mão: 1 conferência; renomeações: 3 de estado, 1 por arquivo do banco (antigos e novo) e 2 por pasta.
    private val completo = PontosExercitados(mover = 15, sincronizar = 35, conferir = 1)
    private val soBanco = PontosExercitados(mover = 7, sincronizar = 19, conferir = 1)

    @Test
    fun `queda antes de cada operacao real, com bancos reais`() = exigir(Falha.CAIR_ANTES, comBancoReal = true)

    @Test
    fun `falta de memoria no lugar de cada operacao real, com bancos reais`() = exigir(Falha.FALTAR_MEMORIA, comBancoReal = true)

    @Test
    fun `queda depois de cada operacao real, com bancos reais`() = exigir(Falha.CAIR_DEPOIS, comBancoReal = true)

    @Test
    fun `recusa no lugar de cada operacao real, com bancos reais`() = exigir(Falha.RECUSAR, comBancoReal = true)

    /** Arquivos pequenos, para caber também o `-journal`, que não convive com um `-wal` de verdade. */
    @Test
    fun `qualquer falha em cada operacao real, com os tres auxiliares`() {
        for (falha in Falha.entries) exigir(falha, comBancoReal = false)
    }

    @Test
    fun `qualquer falha enquanto o pacote e recusado deixa o estado antigo, no disco real`() {
        for (tipo in TipoPacote.entries) for (falha in Falha.entries) {
            assertWithMessage("$tipo $falha").that(matriz.falharEmCadaPontoDaRecusaDoPacote(tipo, falha))
                .isEqualTo(PontosExercitados(mover = 1, sincronizar = 2))
        }
    }

    private fun exigir(falha: Falha, comBancoReal: Boolean) {
        for ((tipo, pontos) in listOf(TipoPacote.COMPLETO to completo, TipoPacote.SO_BANCO to soBanco)) {
            // O `-journal` a mais: uma renomeação e duas sincronizações.
            val esperados = if (comBancoReal) pontos else pontos.copy(mover = pontos.mover + 1, sincronizar = pontos.sincronizar + 2)
            assertWithMessage("$tipo $falha").that(matriz.falharEmCadaPonto(tipo, falha, comBancoReal)).isEqualTo(esperados)
        }
    }
}
