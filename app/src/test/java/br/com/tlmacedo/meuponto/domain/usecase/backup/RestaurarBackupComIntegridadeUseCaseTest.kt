package br.com.tlmacedo.meuponto.domain.usecase.backup

import br.com.tlmacedo.meuponto.domain.repository.BackupRepository
import br.com.tlmacedo.meuponto.domain.repository.GoogleDriveBackupRepository
import br.com.tlmacedo.meuponto.domain.texto.comoFalha
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.backup.RestaurarBackupComIntegridadeUseCase.Resultado
import br.com.tlmacedo.meuponto.util.RestauracaoNuvemException
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * O erro da restauração chega à tela como chave (C-88): a falha do domínio leva a própria frase, a exceção
 * comum leva a mensagem crua e a exceção sem mensagem cai na frase de reserva, como antes.
 */
class RestaurarBackupComIntegridadeUseCaseTest {

    private val backupRepository: BackupRepository = mockk()
    private val googleDrive: GoogleDriveBackupRepository = mockk()
    private val useCase = RestaurarBackupComIntegridadeUseCase(backupRepository, googleDrive, mockk())

    @Test
    fun `restauracao local com sucesso`() = runTest {
        coEvery { backupRepository.restaurarBackupLocal("a.zip") } returns Result.success(Unit)

        assertEquals(Resultado.Sucesso, useCase(localFileName = "a.zip"))
    }

    @Test
    fun `falha do dominio na restauracao local leva a chave e os argumentos`() = runTest {
        val texto = TextoBackupLocal.ENTRADA_INSEGURA.texto("files/../x")
        coEvery { backupRepository.restaurarBackupLocal("a.zip") } returns texto.comoFalha()

        assertEquals(Resultado.Erro(texto), useCase(localFileName = "a.zip"))
    }

    @Test
    fun `excecao comum na restauracao local leva a mensagem crua`() = runTest {
        coEvery { backupRepository.restaurarBackupLocal("a.zip") } returns
            Result.failure(IllegalStateException("disk I/O error"))

        assertEquals(
            Resultado.Erro(TextoBackupLocal.ERRO_COM_MENSAGEM.texto("disk I/O error")),
            useCase(localFileName = "a.zip")
        )
    }

    @Test
    fun `excecao sem mensagem na restauracao local vira erro desconhecido`() = runTest {
        coEvery { backupRepository.restaurarBackupLocal("a.zip") } returns Result.failure(IllegalStateException())

        assertEquals(Resultado.Erro(TextoBackupLocal.ERRO_DESCONHECIDO.texto()), useCase(localFileName = "a.zip"))
    }

    @Test
    fun `falha da nuvem leva a mensagem crua e o pedido de reinicio`() = runTest {
        coEvery { googleDrive.downloadERestaurarBackup("id") } returns
            Result.failure(RestauracaoNuvemException("Arquivo inválido", bancoFechado = true))

        assertEquals(
            Resultado.Erro(TextoBackupLocal.ERRO_COM_MENSAGEM.texto("Arquivo inválido"), exigeReinicio = true),
            useCase(fileId = "id")
        )
    }

    @Test
    fun `falha da nuvem sem mensagem vira erro desconhecido e nao pede reinicio`() = runTest {
        coEvery { googleDrive.downloadERestaurarBackup("id") } returns Result.failure(RuntimeException())

        assertEquals(Resultado.Erro(TextoBackupLocal.ERRO_DESCONHECIDO.texto()), useCase(fileId = "id"))
    }

    @Test
    fun `sem arquivo local nem da nuvem`() = runTest {
        assertEquals(Resultado.Erro(TextoBackupLocal.NENHUM_BACKUP_ESPECIFICADO.texto()), useCase())
    }

    @Test
    fun `excecao lancada pelo repositorio leva a mensagem crua ou a frase de falha critica`() = runTest {
        coEvery { backupRepository.restaurarBackupLocal("a.zip") } throws IllegalStateException("banco fechado")
        assertEquals(
            Resultado.Erro(TextoBackupLocal.ERRO_COM_MENSAGEM.texto("banco fechado")),
            useCase(localFileName = "a.zip")
        )

        coEvery { backupRepository.restaurarBackupLocal("a.zip") } throws IllegalStateException()
        assertEquals(
            Resultado.Erro(TextoBackupLocal.RESTAURACAO_FALHA_CRITICA.texto()),
            useCase(localFileName = "a.zip")
        )
    }
}
