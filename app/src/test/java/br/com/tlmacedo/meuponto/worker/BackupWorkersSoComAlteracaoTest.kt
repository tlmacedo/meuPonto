package br.com.tlmacedo.meuponto.worker

import android.content.Context
import androidx.work.Data
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.domain.repository.BackupRepository
import br.com.tlmacedo.meuponto.domain.repository.DropboxBackupRepository
import br.com.tlmacedo.meuponto.domain.repository.GoogleDriveBackupRepository
import br.com.tlmacedo.meuponto.domain.repository.OneDriveBackupRepository
import br.com.tlmacedo.meuponto.domain.service.SistemaNotificacaoService
import br.com.tlmacedo.meuponto.domain.usecase.backup.TipoBackupDestino
import br.com.tlmacedo.meuponto.domain.usecase.backup.VerificacaoBackup
import br.com.tlmacedo.meuponto.domain.usecase.backup.VerificarAtividadeDesdeUltimoBackupUseCase
import com.google.common.util.concurrent.Futures
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Garante o contrato dos workers de backup automático: sem alteração desde o
 * último backup do destino, saem em silêncio (sem foreground/notificação, sem
 * chamar o repositório); com alteração, rodam e só salvam a impressão digital
 * (a calculada ANTES do backup) em caso de sucesso.
 */
class BackupWorkersSoComAlteracaoTest {

    private val context = mockk<Context>(relaxed = true)
    private val verificar = mockk<VerificarAtividadeDesdeUltimoBackupUseCase>(relaxed = true)
    private val notificacao = mockk<SistemaNotificacaoService>(relaxed = true)
    private val local = mockk<BackupRepository>(relaxed = true)
    private val drive = mockk<GoogleDriveBackupRepository>(relaxed = true)
    private val dropbox = mockk<DropboxBackupRepository>(relaxed = true)
    private val oneDrive = mockk<OneDriveBackupRepository>(relaxed = true)

    private val paramsCriados = mutableListOf<WorkerParameters>()

    private fun params(forcar: Boolean): WorkerParameters {
        val p = mockk<WorkerParameters>(relaxed = true)
        paramsCriados += p
        every { p.inputData } returns Data.Builder().putBoolean("forcar_backup", forcar).build()
        every { p.runAttemptCount } returns 0
        every { p.foregroundUpdater.setForegroundAsync(any(), any(), any()) } returns Futures.immediateFuture(null)
        return p
    }

    private fun worker(destino: TipoBackupDestino, forcar: Boolean): ListenableWorker {
        val p = params(forcar)
        return when (destino) {
            TipoBackupDestino.LOCAL -> LocalBackupWorker(context, p, local, verificar)
            TipoBackupDestino.GOOGLE_DRIVE -> GoogleDriveBackupWorker(context, p, resolvedorDeTeste(context), drive, notificacao, verificar)
            TipoBackupDestino.DROPBOX -> DropboxBackupWorker(context, p, resolvedorDeTeste(context), dropbox, notificacao, verificar)
            TipoBackupDestino.ONE_DRIVE -> OneDriveBackupWorker(context, p, resolvedorDeTeste(context), oneDrive, notificacao, verificar)
        }
    }

    private fun configurarRepositorio(destino: TipoBackupDestino, sucesso: Boolean) {
        val r = if (sucesso) Result.success(Unit) else Result.failure(RuntimeException("falhou"))
        coEvery { local.realizarBackupLocal() } returns r
        coEvery { drive.isUsuarioAutenticado() } returns true
        coEvery { drive.uploadBackup() } returns r
        coEvery { dropbox.isUsuarioAutenticado() } returns true
        coEvery { dropbox.uploadBackup() } returns r
        coEvery { oneDrive.isUsuarioAutenticado() } returns true
        coEvery { oneDrive.uploadBackup() } returns r
    }

    private fun verificarRepositorioNaoChamado() {
        coVerify(exactly = 0) { local.realizarBackupLocal() }
        coVerify(exactly = 0) { drive.uploadBackup() }
        coVerify(exactly = 0) { dropbox.uploadBackup() }
        coVerify(exactly = 0) { oneDrive.uploadBackup() }
    }

    @Test
    fun `sem alteracao sai em silencio sem foreground nem backup nos 4 destinos`() = runTest {
        TipoBackupDestino.values().forEach { destino ->
            coEvery { verificar.verificar(destino, false) } returns VerificacaoBackup(false, "FP")

            val resultado = (worker(destino, forcar = false) as androidx.work.CoroutineWorker).doWork()

            assertEquals("destino $destino", ListenableWorker.Result.success(), resultado)
            coVerify(exactly = 1) { verificar.registrarSemAlteracao(destino) }
            coVerify(exactly = 0) { verificar.registrarSucesso(destino, any()) }
        }
        verify(exactly = 0) { notificacao.criarNotificacaoBackupProgresso(any()) }
        // Nem o foreground do WorkManager chega a ser pedido.
        paramsCriados.forEach { verify(exactly = 0) { it.foregroundUpdater.setForegroundAsync(any(), any(), any()) } }
        verificarRepositorioNaoChamado()
    }

    @Test
    fun `com alteracao roda o backup e salva a impressao calculada antes dele`() = runTest {
        TipoBackupDestino.values().forEach { destino ->
            val v = VerificacaoBackup(true, "FP-ANTES-$destino")
            coEvery { verificar.verificar(destino, false) } returns v
            configurarRepositorio(destino, sucesso = true)

            val resultado = (worker(destino, false) as androidx.work.CoroutineWorker).doWork()

            assertEquals("destino $destino", ListenableWorker.Result.success(), resultado)
            coVerify(exactly = 1) { verificar.registrarSucesso(destino, v) }
            coVerify(exactly = 0) { verificar.registrarSemAlteracao(destino) }
        }
    }

    @Test
    fun `falha do backup nao salva a impressao nos 4 destinos`() = runTest {
        TipoBackupDestino.values().forEach { destino ->
            coEvery { verificar.verificar(destino, false) } returns VerificacaoBackup(true, "FP")
            configurarRepositorio(destino, sucesso = false)

            val resultado = (worker(destino, false) as androidx.work.CoroutineWorker).doWork()

            assertEquals("destino $destino", ListenableWorker.Result.retry(), resultado)
            coVerify(exactly = 0) { verificar.registrarSucesso(destino, any()) }
        }
    }

    @Test
    fun `backup forcado pede verificacao forcada e salva a impressao em sucesso`() = runTest {
        listOf(TipoBackupDestino.GOOGLE_DRIVE, TipoBackupDestino.DROPBOX, TipoBackupDestino.ONE_DRIVE)
            .forEach { destino ->
                val v = VerificacaoBackup(true, "FP-FORCADO")
                coEvery { verificar.verificar(destino, true) } returns v
                configurarRepositorio(destino, sucesso = true)

                val resultado = (worker(destino, true) as androidx.work.CoroutineWorker).doWork()

                assertEquals(ListenableWorker.Result.success(), resultado)
                coVerifyOrder {
                    verificar.verificar(destino, true)
                    verificar.registrarSucesso(destino, v)
                }
            }
    }

    @Test
    fun `verificacao que lanca excecao prossegue com o backup`() = runTest {
        coEvery { verificar.verificar(TipoBackupDestino.LOCAL, false) } throws IllegalStateException("x")
        configurarRepositorio(TipoBackupDestino.LOCAL, sucesso = true)

        val resultado = (worker(TipoBackupDestino.LOCAL, false) as androidx.work.CoroutineWorker).doWork()

        assertEquals(ListenableWorker.Result.success(), resultado)
        coVerify(exactly = 1) { local.realizarBackupLocal() }
    }

    @Test
    fun `cancelamento durante a verificacao e relancado e nao vira backup`() = runTest {
        TipoBackupDestino.values().forEach { destino ->
            coEvery { verificar.verificar(destino, false) } throws kotlinx.coroutines.CancellationException("cancelado")

            val relancou = try {
                (worker(destino, false) as androidx.work.CoroutineWorker).doWork()
                false
            } catch (e: kotlinx.coroutines.CancellationException) {
                true
            }

            assertEquals("destino $destino", true, relancou)
        }
        verificarRepositorioNaoChamado()
    }
}
