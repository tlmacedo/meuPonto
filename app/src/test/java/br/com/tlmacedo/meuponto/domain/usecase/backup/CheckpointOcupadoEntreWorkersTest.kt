package br.com.tlmacedo.meuponto.domain.usecase.backup

import android.database.Cursor
import androidx.sqlite.db.SupportSQLiteDatabase
import br.com.tlmacedo.meuponto.data.local.database.util.DatabaseCheckpointManager
import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.every
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * Os 4 workers rodam em paralelo e dividem o mesmo DatabaseCheckpointManager (singleton).
 * Um checkpoint bloqueado de um worker não pode ser "apagado" pelo início de outro.
 */
class CheckpointOcupadoEntreWorkersTest {

    private val dataStore = mockk<PreferenciasGlobaisDataStore>(relaxed = true)
    private val impressao = mockk<ImpressaoDigitalDadosBackup>()

    private fun cursorBusy(busy: Int) = mockk<Cursor>(relaxed = true).also {
        every { it.moveToFirst() } returns true
        every { it.getInt(0) } returns busy
    }

    @Test
    fun `worker B iniciar depois do checkpoint ocupado de A nao libera o salvamento de A`() = runTest {
        coEvery { impressao.calcular(any()) } returns "FP"
        coEvery { dataStore.obterImpressaoDigitalBackup(any()) } returns null
        var busy = 1
        val sqlite = mockk<SupportSQLiteDatabase>()
        every { sqlite.query(any<String>()) } answers { cursorBusy(busy) }
        val manager = DatabaseCheckpointManager { sqlite }
        val useCase = VerificarAtividadeDesdeUltimoBackupUseCase(dataStore, impressao, manager)

        // A (Drive) verifica e faz o checkpoint, que fica bloqueado.
        val vA = useCase.verificar(TipoBackupDestino.GOOGLE_DRIVE)
        manager.prepareForBackup()
        // B (Dropbox) começa a verificação no meio do backup de A.
        val vB = useCase.verificar(TipoBackupDestino.DROPBOX)
        // A termina com sucesso: o checkpoint bloqueado dele vale, não salva.
        useCase.registrarSucesso(TipoBackupDestino.GOOGLE_DRIVE, vA)
        coVerify(exactly = 0) { dataStore.salvarImpressaoDigitalBackup(TipoBackupDestino.GOOGLE_DRIVE, any()) }

        // B faz o próprio checkpoint, desta vez concluído, e termina: o bloqueio de A veio antes
        // da verificação de B, então B pode salvar.
        busy = 0
        manager.prepareForBackup()
        useCase.registrarSucesso(TipoBackupDestino.DROPBOX, vB)
        coVerify(exactly = 1) { dataStore.salvarImpressaoDigitalBackup(TipoBackupDestino.DROPBOX, "FP") }
    }

    @Test
    fun `checkpoint ocupado depois da verificacao de B impede B de salvar mesmo com A ja encerrado`() = runTest {
        coEvery { impressao.calcular(any()) } returns "FP"
        coEvery { dataStore.obterImpressaoDigitalBackup(any()) } returns null
        val sqlite = mockk<SupportSQLiteDatabase>()
        every { sqlite.query(any<String>()) } answers { cursorBusy(1) }
        val manager = DatabaseCheckpointManager { sqlite }
        val useCase = VerificarAtividadeDesdeUltimoBackupUseCase(dataStore, impressao, manager)

        val vB = useCase.verificar(TipoBackupDestino.ONE_DRIVE)
        manager.prepareForBackup()                 // bloqueio de qualquer worker depois da verificação de B
        useCase.verificar(TipoBackupDestino.LOCAL) // outro worker iniciando não pode zerar nada
        useCase.registrarSucesso(TipoBackupDestino.ONE_DRIVE, vB)

        coVerify(exactly = 0) { dataStore.salvarImpressaoDigitalBackup(any(), any()) }
    }
}
