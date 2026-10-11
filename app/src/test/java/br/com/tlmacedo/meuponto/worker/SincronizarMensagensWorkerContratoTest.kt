package br.com.tlmacedo.meuponto.worker

import br.com.tlmacedo.meuponto.domain.repository.ResultadoSincronizacao
import br.com.tlmacedo.meuponto.domain.repository.SincronizadorCatalogoMensagens
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test

class SincronizarMensagensWorkerContratoTest {

    @Test
    fun `nome do trabalho unico e estavel`() {
        assertThat(SincronizarMensagensWorker.WORK_NAME).isEqualTo("sincronizar_mensagens_notificacao")
    }

    @Test
    fun `o worker sempre forca a sincronizacao`() = runTest {
        var forcou: Boolean? = null
        val falso = object : SincronizadorCatalogoMensagens {
            override suspend fun sincronizar(forcar: Boolean): ResultadoSincronizacao {
                forcou = forcar
                return ResultadoSincronizacao.FALHA
            }
        }
        // O resultado do worker não depende do resultado da sincronização (falha silenciosa).
        val resultado = SincronizarMensagensWorker.executar(falso)
        assertThat(forcou).isTrue()
        assertThat(resultado).isEqualTo(androidx.work.ListenableWorker.Result.success())
    }
}
