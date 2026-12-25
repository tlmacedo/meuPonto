package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import br.com.tlmacedo.meuponto.domain.repository.CloudFile
import br.com.tlmacedo.meuponto.domain.repository.LocalBackupFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Regra do cartão de topo: qual é o último backup, de onde veio e quando o tamanho pode ser mostrado. */
class UltimoBackupTest {

    private fun nuvem(quando: Long) = CloudFile("id", "b.zip", 500L, quando, "application/zip")

    @Test
    fun `sem nenhum registro nao ha ultimo backup`() {
        assertNull(ultimoBackupMaisRecente(BackupUiState(), "Neste aparelho"))
    }

    @Test
    fun `escolhe o mais recente entre nuvem e local com o tamanho do arquivo`() {
        val estado = BackupUiState(
            ultimoBackupNuvem = 2_000L,
            backupsNuvem = listOf(nuvem(2_000L)),
            ultimoBackupLocal = 1_000L,
        )

        assertEquals(UltimoBackup(2_000L, "Google Drive", 500L), ultimoBackupMaisRecente(estado, "Neste aparelho"))
    }

    @Test
    fun `backup local mais novo vence a nuvem`() {
        val estado = BackupUiState(
            ultimoBackupDropbox = 1_000L,
            ultimoBackupLocal = 3_000L,
            backupsLocais = listOf(LocalBackupFile("b.zip", "/b.zip", 900L, 3_000L)),
        )

        assertEquals(UltimoBackup(3_000L, "Neste aparelho", 900L), ultimoBackupMaisRecente(estado, "Neste aparelho"))
    }

    @Test
    fun `sem arquivos listados vale o registro salvo, sem tamanho`() {
        val estado = BackupUiState(ultimoBackupOneDrive = 5_000L)

        assertEquals(UltimoBackup(5_000L, "OneDrive", null), ultimoBackupMaisRecente(estado, "Neste aparelho"))
    }

    @Test
    fun `arquivo excluido nao continua aparecendo, vale o mais novo da lista`() {
        val estado = BackupUiState(ultimoBackupOneDrive = 5_000L, backupsOneDrive = listOf(nuvem(4_000L)))

        assertEquals(UltimoBackup(4_000L, "OneDrive", 500L), ultimoBackupMaisRecente(estado, "Neste aparelho"))
    }

    @Test
    fun `lista com arquivos e sem registro salvo aparece no topo`() {
        val estado = BackupUiState(backupsDropbox = listOf(nuvem(1_000L), nuvem(2_000L)))

        assertEquals(UltimoBackup(2_000L, "Dropbox", 500L), ultimoBackupMaisRecente(estado, "Neste aparelho"))
    }
}
