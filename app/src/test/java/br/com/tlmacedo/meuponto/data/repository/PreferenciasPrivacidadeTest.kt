package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.domain.model.privacidade.ConfiguracaoVisibilidade
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoNotificacaoEmpregoRepository
import com.google.common.truth.Truth.assertThat
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Chaves novas de privacidade (C-100) e apagamento das antigas, que nunca tiveram efeito. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PreferenciasPrivacidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val repo =
        PreferenciasRepositoryImpl(context, mockk<ConfiguracaoNotificacaoEmpregoRepository>())
    private val chaveAntigaOcultar = booleanPreferencesKey("ocultar_preview_habilitada")

    // O DataStore é único no processo de teste: limpa antes e depois para nada vazar.
    @Before
    fun preparar() = runTest { repo.limparTudo() }

    @After
    fun encerrar() = runTest { repo.limparTudo() }

    private suspend fun gravarChaveAntiga(valor: Boolean) {
        repo.dataStoreParaTeste.edit { it[chaveAntigaOcultar] = valor }
    }

    private suspend fun chaveAntigaExiste() =
        repo.dataStoreParaTeste.data.first().contains(chaveAntigaOcultar)

    @Test
    fun chavesNovasComecamDesligadas() = runTest {
        assertThat(repo.observarConfiguracaoVisibilidade().first())
            .isEqualTo(ConfiguracaoVisibilidade(ocultarRecentes = false, bloquearCaptura = false))
        assertThat(repo.observarAvisoChavesAntigasPendente().first()).isFalse()
    }

    @Test
    fun definirGravaCadaChaveSeparada() = runTest {
        repo.definirOcultarRecentes(true)
        assertThat(repo.observarConfiguracaoVisibilidade().first())
            .isEqualTo(ConfiguracaoVisibilidade(ocultarRecentes = true))

        repo.definirOcultarRecentes(false)
        repo.definirBloquearCaptura(true)
        assertThat(repo.observarConfiguracaoVisibilidade().first())
            .isEqualTo(ConfiguracaoVisibilidade(bloquearCaptura = true))
    }

    @Test
    fun migrarComChaveAntigaLigadaApagaEMarcaAviso() = runTest {
        gravarChaveAntiga(true)

        assertThat(repo.migrarChavesAntigasDePrivacidade()).isTrue()

        assertThat(chaveAntigaExiste()).isFalse()
        assertThat(repo.observarAvisoChavesAntigasPendente().first()).isTrue()
        // A escolha antiga não liga a chave nova: tudo começa desligado.
        assertThat(repo.observarConfiguracaoVisibilidade().first())
            .isEqualTo(ConfiguracaoVisibilidade())
    }

    @Test
    fun migrarNaoTocaNasChavesDeBiometriaNestePr() = runTest {
        repo.definirBiometriaHabilitada(true)
        repo.definirBloqueioAutomaticoHabilitado(true)

        assertThat(repo.migrarChavesAntigasDePrivacidade()).isFalse()

        assertThat(repo.isBiometriaHabilitada()).isTrue()
        assertThat(repo.isBloqueioAutomaticoHabilitado()).isTrue()
        assertThat(repo.observarAvisoChavesAntigasPendente().first()).isFalse()
    }

    @Test
    fun migrarSemChaveAntigaNaoMarcaAviso() = runTest {
        assertThat(repo.migrarChavesAntigasDePrivacidade()).isFalse()
        assertThat(repo.observarAvisoChavesAntigasPendente().first()).isFalse()

        gravarChaveAntiga(false)
        assertThat(repo.migrarChavesAntigasDePrivacidade()).isFalse()
        assertThat(chaveAntigaExiste()).isFalse()
        assertThat(repo.observarAvisoChavesAntigasPendente().first()).isFalse()
    }

    @Test
    fun migrarDuasVezesNaoRemarcaAvisoJaVisto() = runTest {
        gravarChaveAntiga(true)
        repo.migrarChavesAntigasDePrivacidade()
        repo.marcarAvisoChavesAntigasVisto()

        assertThat(repo.migrarChavesAntigasDePrivacidade()).isFalse()

        assertThat(repo.observarAvisoChavesAntigasPendente().first()).isFalse()
    }
}
