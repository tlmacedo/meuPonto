package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.domain.model.privacidade.ConfiguracaoBloqueio
import br.com.tlmacedo.meuponto.domain.model.privacidade.ConfiguracaoVisibilidade
import br.com.tlmacedo.meuponto.domain.model.privacidade.TempoParaBloquear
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
    private val chaveAntigaBiometria = booleanPreferencesKey("biometria_habilitada")
    private val chaveAntigaAutomatico = booleanPreferencesKey("bloqueio_automatico_habilitada")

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
    fun migrarApagaAsChavesAntigasDeBiometriaEBloqueio() = runTest {
        for (chave in listOf(chaveAntigaBiometria, chaveAntigaAutomatico)) {
            repo.limparTudo()
            repo.dataStoreParaTeste.edit { it[chave] = true }

            assertThat(repo.migrarChavesAntigasDePrivacidade()).isTrue()

            assertThat(repo.dataStoreParaTeste.data.first().contains(chave)).isFalse()
            assertThat(repo.observarAvisoChavesAntigasPendente().first()).isTrue()
        }
    }

    @Test
    fun migrarComBiometriaAntigaLigadaNaoLigaAChaveNova() = runTest {
        repo.dataStoreParaTeste.edit {
            it[chaveAntigaBiometria] = true
            it[chaveAntigaAutomatico] = true
        }

        repo.migrarChavesAntigasDePrivacidade()

        assertThat(repo.observarConfiguracaoBloqueio().first()).isEqualTo(ConfiguracaoBloqueio())
        assertThat(repo.observarAvisoChavesAntigasPendente().first()).isTrue()
    }

    @Test
    fun bloqueioComecaNosPadroes() = runTest {
        assertThat(repo.observarConfiguracaoBloqueio().first()).isEqualTo(
            ConfiguracaoBloqueio(biometria = false, automatico = false, tempo = TempoParaBloquear.UM_MINUTO)
        )
        assertThat(repo.observarAvisoBloqueioDesligadoPendente().first()).isFalse()
    }

    @Test
    fun definirGravaAsPreferenciasDoBloqueio() = runTest {
        repo.definirBloqueioPorBiometria(true)
        repo.definirBloqueioAutomatico(true)
        repo.definirTempoParaBloquear(TempoParaBloquear.QUINZE_MINUTOS)

        assertThat(repo.observarConfiguracaoBloqueio().first()).isEqualTo(
            ConfiguracaoBloqueio(true, true, TempoParaBloquear.QUINZE_MINUTOS)
        )
    }

    @Test
    fun desligarABiometriaDesligaOAutomatico() = runTest {
        repo.definirBloqueioPorBiometria(true)
        repo.definirBloqueioAutomatico(true)

        repo.definirBloqueioPorBiometria(false)

        val config = repo.observarConfiguracaoBloqueio().first()
        assertThat(config.biometria).isFalse()
        assertThat(config.automatico).isFalse()
    }

    @Test
    fun tempoDesconhecidoGravadoViraPadrao() = runTest {
        repo.dataStoreParaTeste.edit {
            it[stringPreferencesKey("privacidade_tempo_para_bloquear")] = "DUAS_HORAS"
        }

        assertThat(repo.observarConfiguracaoBloqueio().first().tempo)
            .isEqualTo(TempoParaBloquear.PADRAO)
    }

    @Test
    fun avisoDeBloqueioDesligadoLigaEDesliga() = runTest {
        repo.definirAvisoBloqueioDesligadoPendente(true)
        assertThat(repo.observarAvisoBloqueioDesligadoPendente().first()).isTrue()

        repo.definirAvisoBloqueioDesligadoPendente(false)
        assertThat(repo.observarAvisoBloqueioDesligadoPendente().first()).isFalse()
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
