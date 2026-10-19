package br.com.tlmacedo.meuponto.data.local.database.util

import android.database.Cursor
import androidx.sqlite.db.SupportSQLiteDatabase
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DatabaseCheckpointManagerTest {

    private fun gerenciadorComBusy(busy: Int): DatabaseCheckpointManager {
        val cursor = mockk<Cursor>(relaxed = true)
        every { cursor.moveToFirst() } returns true
        every { cursor.getInt(0) } returns busy
        val sqlite = mockk<SupportSQLiteDatabase>()
        every { sqlite.query(any<String>()) } returns cursor
        return DatabaseCheckpointManager { sqlite }
    }

    @Test
    fun `checkpoint de backup bloqueado marca o indicador de ocupado`() = runTest {
        val m = gerenciadorComBusy(1)
        m.prepareForBackup()
        assertTrue(m.checkpointDeBackupFicouOcupado)
    }

    @Test
    fun `checkpoint de backup concluido nao marca o indicador`() = runTest {
        val m = gerenciadorComBusy(0)
        m.prepareForBackup()
        assertFalse(m.checkpointDeBackupFicouOcupado)
    }

    @Test
    fun `reiniciar o indicador desfaz a marca de ocupado`() = runTest {
        val m = gerenciadorComBusy(1)
        m.prepareForBackup()
        m.reiniciarIndicadorCheckpointDeBackup()
        assertFalse(m.checkpointDeBackupFicouOcupado)
    }

    @Test
    fun `um checkpoint ocupado nao e apagado por um posterior concluido sem reinicio`() = runTest {
        val cursor = mockk<Cursor>(relaxed = true)
        every { cursor.moveToFirst() } returns true
        every { cursor.getInt(0) } returnsMany listOf(1, 0)
        val sqlite = mockk<SupportSQLiteDatabase>()
        every { sqlite.query(any<String>()) } returns cursor
        val m = DatabaseCheckpointManager { sqlite }

        m.prepareForBackup()
        m.prepareForBackup()

        assertTrue(m.checkpointDeBackupFicouOcupado)
    }
}
