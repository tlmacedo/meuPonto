package br.com.tlmacedo.meuponto.data.local.database.util

import android.database.Cursor
import androidx.sqlite.db.SupportSQLiteDatabase
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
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
        assertEquals(1L, m.checkpointsDeBackupOcupados)
    }

    @Test
    fun `checkpoint de backup concluido nao marca o indicador`() = runTest {
        val m = gerenciadorComBusy(0)
        m.prepareForBackup()
        assertEquals(0L, m.checkpointsDeBackupOcupados)
    }

    @Test
    fun `contador acumula bloqueios e nunca diminui`() = runTest {
        val cursor = mockk<Cursor>(relaxed = true)
        every { cursor.moveToFirst() } returns true
        every { cursor.getInt(0) } returnsMany listOf(1, 0, 1)
        val sqlite = mockk<SupportSQLiteDatabase>()
        every { sqlite.query(any<String>()) } returns cursor
        val m = DatabaseCheckpointManager { sqlite }

        m.prepareForBackup(); m.prepareForBackup(); m.prepareForBackup()

        assertEquals(2L, m.checkpointsDeBackupOcupados)
    }
}
