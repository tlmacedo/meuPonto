package br.com.tlmacedo.meuponto.data.local.datastore

import android.content.Context
import br.com.tlmacedo.meuponto.domain.usecase.backup.TipoBackupDestino
import br.com.tlmacedo.meuponto.util.security.SecureTokenStorage
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Impressão digital e confirmação "em dia" do backup: quando são guardadas e quando são limpas. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PreferenciasGlobaisDataStoreBackupTest {

    private val store = PreferenciasGlobaisDataStore(
        RuntimeEnvironment.getApplication() as Context,
        mockk<SecureTokenStorage>(relaxed = true) {
            every { updates } returns flowOf(Unit)
        }
    )

    private suspend fun prepararTodos() {
        TipoBackupDestino.values().forEach {
            store.salvarImpressaoDigitalBackup(it, "fp-${it.name}")
            store.registrarBackupEmDia(it)
        }
    }

    private suspend fun assertLimpo(vararg destinos: TipoBackupDestino) = destinos.forEach {
        assertNull("impressao de $it", store.obterImpressaoDigitalBackup(it))
    }

    private suspend fun assertMantido(vararg destinos: TipoBackupDestino) = destinos.forEach {
        assertEquals("fp-${it.name}", store.obterImpressaoDigitalBackup(it))
    }

    @Test
    fun `salva e le a impressao por destino`() = runBlocking(kotlinx.coroutines.Dispatchers.Default) {
        prepararTodos()
        assertMantido(*TipoBackupDestino.values())
    }

    @Test
    fun `registrar em dia grava o instante so para local e nuvem`() = runBlocking(kotlinx.coroutines.Dispatchers.Default) {
        store.limparReferenciasBackup()
        store.registrarBackupEmDia(TipoBackupDestino.LOCAL)
        store.registrarBackupEmDia(TipoBackupDestino.DROPBOX)
        val prefs = store.preferenciasGlobais.first()
        assertNotNull(prefs)
        assert(prefs.backupLocalEmDiaEm > 0L)
        assertEquals(0L, prefs.backupNuvemEmDiaEm)
    }

    @Test
    fun `limparReferenciasBackup sem argumento limpa todos os destinos e os em dia`() = runBlocking(kotlinx.coroutines.Dispatchers.Default) {
        prepararTodos()
        store.limparReferenciasBackup()
        assertLimpo(*TipoBackupDestino.values())
        val prefs = store.preferenciasGlobais.first()
        assertEquals(0L, prefs.backupLocalEmDiaEm)
        assertEquals(0L, prefs.backupNuvemEmDiaEm)
    }

    @Test
    fun `limparReferenciasBackup de um destino preserva os outros`() = runBlocking(kotlinx.coroutines.Dispatchers.Default) {
        prepararTodos()
        store.limparReferenciasBackup(TipoBackupDestino.ONE_DRIVE)
        assertLimpo(TipoBackupDestino.ONE_DRIVE)
        assertMantido(TipoBackupDestino.LOCAL, TipoBackupDestino.GOOGLE_DRIVE, TipoBackupDestino.DROPBOX)
    }

    @Test
    fun `trocar a pasta publica limpa so o destino local`() = runBlocking(kotlinx.coroutines.Dispatchers.Default) {
        prepararTodos()
        store.salvarBackupPastaPublicaUri("content://pasta/nova")
        assertLimpo(TipoBackupDestino.LOCAL)
        assertEquals(0L, store.preferenciasGlobais.first().backupLocalEmDiaEm)
        assertMantido(TipoBackupDestino.GOOGLE_DRIVE, TipoBackupDestino.DROPBOX, TipoBackupDestino.ONE_DRIVE)
    }

    @Test
    fun `zerar o ultimo backup de cada destino limpa a referencia dele`() = runBlocking(kotlinx.coroutines.Dispatchers.Default) {
        prepararTodos(); store.salvarBackup(backupAutomaticoAtivo = true, ultimoBackup = 0L)
        assertLimpo(TipoBackupDestino.LOCAL)
        prepararTodos(); store.salvarBackup(backupAutomaticoAtivo = true, ultimoBackupNuvem = 0L)
        assertLimpo(TipoBackupDestino.GOOGLE_DRIVE)
        prepararTodos(); store.salvarDropbox(ultimoBackup = 0L)
        assertLimpo(TipoBackupDestino.DROPBOX)
        prepararTodos(); store.salvarGoogleDrive(ultimoBackup = 0L)
        assertLimpo(TipoBackupDestino.GOOGLE_DRIVE)
        prepararTodos(); store.salvarOneDrive(ultimoBackup = 0L)
        assertLimpo(TipoBackupDestino.ONE_DRIVE)
    }
}
