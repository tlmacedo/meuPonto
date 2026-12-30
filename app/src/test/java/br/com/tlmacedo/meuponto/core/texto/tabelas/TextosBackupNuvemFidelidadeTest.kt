package br.com.tlmacedo.meuponto.core.texto.tabelas

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.backup.TextoBackupNuvem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fidelidade dos textos do backup na nuvem (C-88): cada frase resolvida é igual, caractere a caractere, ao
 * literal que estava no código antes da migração (copiado de `tools/check_textos.sh --listar`, com o número
 * da linha de antes). Uma comparação por literal: 25 do Google Drive, 24 do Dropbox e 24 do OneDrive. Frase
 * repetida usa a mesma chave.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class TextosBackupNuvemFidelidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val textos = ResolvedorTextos(context, setOf(TabelaTextosBackupNuvem))

    @Test
    fun `erros de GoogleDriveBackupRepositoryImpl`() {
        // linha 86
        assertEquals(
            "Não autenticado",
            textos.de(TextoBackupNuvem.NAO_AUTENTICADO.texto())
        )
        // linha 101
        assertEquals(
            "Google Drive testarConexao falhou: 401",
            textos.de(TextoBackupNuvem.GOOGLE_DRIVE_TESTE_CONEXAO_FALHOU.texto(401))
        )
        // linha 227
        assertEquals(
            "Não autenticado no Google Drive",
            textos.de(TextoBackupNuvem.NAO_AUTENTICADO_NO_GOOGLE_DRIVE.texto())
        )
        // linha 230
        assertEquals(
            "Nenhum emprego ativo",
            textos.de(TextoBackupNuvem.NENHUM_EMPREGO_ATIVO.texto())
        )
        // linha 232
        assertEquals(
            "Emprego não encontrado",
            textos.de(TextoBackupNuvem.EMPREGO_NAO_ENCONTRADO.texto())
        )
        // linha 241
        assertEquals(
            "Banco não encontrado",
            textos.de(TextoBackupNuvem.BANCO_NAO_ENCONTRADO.texto())
        )
        // linha 283
        assertEquals(
            "Não autenticado",
            textos.de(TextoBackupNuvem.NAO_AUTENTICADO.texto())
        )
        // linha 286
        assertEquals(
            "Nenhum emprego ativo",
            textos.de(TextoBackupNuvem.NENHUM_EMPREGO_ATIVO.texto())
        )
        // linha 288
        assertEquals(
            "Emprego não encontrado",
            textos.de(TextoBackupNuvem.EMPREGO_NAO_ENCONTRADO.texto())
        )
        // linha 382
        assertEquals(
            "Não autenticado",
            textos.de(TextoBackupNuvem.NAO_AUTENTICADO.texto())
        )
        // linha 385
        assertEquals(
            "Imagem não encontrada: 2026/12/foto.jpg",
            textos.de(TextoBackupNuvem.IMAGEM_NAO_ENCONTRADA.texto("2026/12/foto.jpg"))
        )
        // linha 389
        assertEquals(
            "Nenhum emprego ativo",
            textos.de(TextoBackupNuvem.NENHUM_EMPREGO_ATIVO.texto())
        )
        // linha 391
        assertEquals(
            "Emprego não encontrado",
            textos.de(TextoBackupNuvem.EMPREGO_NAO_ENCONTRADO.texto())
        )
        // linha 429
        assertEquals(
            "Não autenticado",
            textos.de(TextoBackupNuvem.NAO_AUTENTICADO.texto())
        )
        // linha 432
        assertEquals(
            "Nenhum emprego ativo",
            textos.de(TextoBackupNuvem.NENHUM_EMPREGO_ATIVO.texto())
        )
        // linha 434
        assertEquals(
            "Emprego não encontrado",
            textos.de(TextoBackupNuvem.EMPREGO_NAO_ENCONTRADO.texto())
        )
        // linha 461
        assertEquals(
            "Não autenticado",
            textos.de(TextoBackupNuvem.NAO_AUTENTICADO.texto())
        )
        // linha 465
        assertEquals(
            "Nenhum backup encontrado",
            textos.de(TextoBackupNuvem.NENHUM_BACKUP_ENCONTRADO.texto())
        )
        // linha 474
        assertEquals(
            "Download Google Drive falhou: 401",
            textos.de(TextoBackupNuvem.GOOGLE_DRIVE_DOWNLOAD_FALHOU.texto(401))
        )
        // linha 577
        assertEquals(
            "Não autenticado",
            textos.de(TextoBackupNuvem.NAO_AUTENTICADO.texto())
        )
        // linha 598
        assertEquals(
            "Google Drive delete falhou: 401",
            textos.de(TextoBackupNuvem.GOOGLE_DRIVE_EXCLUSAO_FALHOU.texto(401))
        )
        // linha 806
        assertEquals(
            "Criar pasta Google Drive falhou: 403",
            textos.de(TextoBackupNuvem.GOOGLE_DRIVE_CRIAR_PASTA_FALHOU.texto(403))
        )
        // linha 849
        assertEquals(
            "Upload Google Drive falhou: 401 Unauthorized",
            textos.de(TextoBackupNuvem.GOOGLE_DRIVE_UPLOAD_FALHOU.texto(401, "Unauthorized"))
        )
        // linha 871
        assertEquals(
            "Upload Google Drive falhou: 401 Unauthorized",
            textos.de(TextoBackupNuvem.GOOGLE_DRIVE_UPLOAD_FALHOU.texto(401, "Unauthorized"))
        )
        // linha 891
        assertEquals(
            "Google Drive list falhou: 401",
            textos.de(TextoBackupNuvem.GOOGLE_DRIVE_LISTAGEM_FALHOU.texto(401))
        )
    }

    @Test
    fun `erros de DropboxBackupRepositoryImpl`() {
        // linha 101
        assertEquals(
            "Não autenticado",
            textos.de(TextoBackupNuvem.NAO_AUTENTICADO.texto())
        )
        // linha 118
        assertEquals(
            "Dropbox: 401",
            textos.de(TextoBackupNuvem.DROPBOX_TESTE_CONEXAO_FALHOU.texto(401))
        )
        // linha 248
        assertEquals(
            "Não autenticado no Dropbox",
            textos.de(TextoBackupNuvem.NAO_AUTENTICADO_NO_DROPBOX.texto())
        )
        // linha 251
        assertEquals(
            "Nenhum emprego ativo",
            textos.de(TextoBackupNuvem.NENHUM_EMPREGO_ATIVO.texto())
        )
        // linha 253
        assertEquals(
            "Emprego não encontrado",
            textos.de(TextoBackupNuvem.EMPREGO_NAO_ENCONTRADO.texto())
        )
        // linha 259
        assertEquals(
            "Banco não encontrado",
            textos.de(TextoBackupNuvem.BANCO_NAO_ENCONTRADO.texto())
        )
        // linha 298
        assertEquals(
            "Upload Dropbox falhou: 401",
            textos.de(TextoBackupNuvem.DROPBOX_UPLOAD_FALHOU.texto(401))
        )
        // linha 325
        assertEquals(
            "Não autenticado",
            textos.de(TextoBackupNuvem.NAO_AUTENTICADO.texto())
        )
        // linha 328
        assertEquals(
            "Nenhum emprego ativo",
            textos.de(TextoBackupNuvem.NENHUM_EMPREGO_ATIVO.texto())
        )
        // linha 330
        assertEquals(
            "Emprego não encontrado",
            textos.de(TextoBackupNuvem.EMPREGO_NAO_ENCONTRADO.texto())
        )
        // linha 437
        assertEquals(
            "Não autenticado",
            textos.de(TextoBackupNuvem.NAO_AUTENTICADO.texto())
        )
        // linha 440
        assertEquals(
            "Imagem não encontrada: 2026/12/foto.jpg",
            textos.de(TextoBackupNuvem.IMAGEM_NAO_ENCONTRADA.texto("2026/12/foto.jpg"))
        )
        // linha 444
        assertEquals(
            "Nenhum emprego ativo",
            textos.de(TextoBackupNuvem.NENHUM_EMPREGO_ATIVO.texto())
        )
        // linha 446
        assertEquals(
            "Emprego não encontrado",
            textos.de(TextoBackupNuvem.EMPREGO_NAO_ENCONTRADO.texto())
        )
        // linha 473
        assertEquals(
            "Upload imagem Dropbox falhou: 401",
            textos.de(TextoBackupNuvem.DROPBOX_UPLOAD_IMAGEM_FALHOU.texto(401))
        )
        // linha 491
        assertEquals(
            "Não autenticado",
            textos.de(TextoBackupNuvem.NAO_AUTENTICADO.texto())
        )
        // linha 494
        assertEquals(
            "Nenhum emprego ativo",
            textos.de(TextoBackupNuvem.NENHUM_EMPREGO_ATIVO.texto())
        )
        // linha 496
        assertEquals(
            "Emprego não encontrado",
            textos.de(TextoBackupNuvem.EMPREGO_NAO_ENCONTRADO.texto())
        )
        // linha 517
        assertEquals(
            "Não autenticado",
            textos.de(TextoBackupNuvem.NAO_AUTENTICADO.texto())
        )
        // linha 521
        assertEquals(
            "Nenhum backup encontrado",
            textos.de(TextoBackupNuvem.NENHUM_BACKUP_ENCONTRADO.texto())
        )
        // linha 533
        assertEquals(
            "Download Dropbox falhou: 401",
            textos.de(TextoBackupNuvem.DROPBOX_DOWNLOAD_FALHOU.texto(401))
        )
        // linha 634
        assertEquals(
            "Não autenticado",
            textos.de(TextoBackupNuvem.NAO_AUTENTICADO.texto())
        )
        // linha 654
        assertEquals(
            "Dropbox delete falhou: 401",
            textos.de(TextoBackupNuvem.DROPBOX_EXCLUSAO_FALHOU.texto(401))
        )
        // linha 845
        assertEquals(
            "Dropbox list falhou: 401",
            textos.de(TextoBackupNuvem.DROPBOX_LISTAGEM_FALHOU.texto(401))
        )
    }

    @Test
    fun `erros de OneDriveBackupRepositoryImpl`() {
        // linha 83
        assertEquals(
            "Não autenticado no OneDrive",
            textos.de(TextoBackupNuvem.NAO_AUTENTICADO_NO_ONEDRIVE.texto())
        )
        // linha 99
        assertEquals(
            "OneDrive: 401",
            textos.de(TextoBackupNuvem.ONEDRIVE_TESTE_CONEXAO_FALHOU.texto(401))
        )
        // linha 206
        assertEquals(
            "Não autenticado no OneDrive",
            textos.de(TextoBackupNuvem.NAO_AUTENTICADO_NO_ONEDRIVE.texto())
        )
        // linha 209
        assertEquals(
            "Nenhum emprego ativo",
            textos.de(TextoBackupNuvem.NENHUM_EMPREGO_ATIVO.texto())
        )
        // linha 211
        assertEquals(
            "Emprego não encontrado",
            textos.de(TextoBackupNuvem.EMPREGO_NAO_ENCONTRADO.texto())
        )
        // linha 217
        assertEquals(
            "Banco não encontrado",
            textos.de(TextoBackupNuvem.BANCO_NAO_ENCONTRADO.texto())
        )
        // linha 251
        assertEquals(
            "OneDrive upload falhou: 401",
            textos.de(TextoBackupNuvem.ONEDRIVE_UPLOAD_FALHOU.texto(401))
        )
        // linha 310
        assertEquals(
            "Não autenticado",
            textos.de(TextoBackupNuvem.NAO_AUTENTICADO.texto())
        )
        // linha 313
        assertEquals(
            "Nenhum emprego ativo",
            textos.de(TextoBackupNuvem.NENHUM_EMPREGO_ATIVO.texto())
        )
        // linha 315
        assertEquals(
            "Emprego não encontrado",
            textos.de(TextoBackupNuvem.EMPREGO_NAO_ENCONTRADO.texto())
        )
        // linha 414
        assertEquals(
            "Não autenticado",
            textos.de(TextoBackupNuvem.NAO_AUTENTICADO.texto())
        )
        // linha 417
        assertEquals(
            "Imagem não encontrada: 2026/12/foto.jpg",
            textos.de(TextoBackupNuvem.IMAGEM_NAO_ENCONTRADA.texto("2026/12/foto.jpg"))
        )
        // linha 421
        assertEquals(
            "Nenhum emprego ativo",
            textos.de(TextoBackupNuvem.NENHUM_EMPREGO_ATIVO.texto())
        )
        // linha 423
        assertEquals(
            "Emprego não encontrado",
            textos.de(TextoBackupNuvem.EMPREGO_NAO_ENCONTRADO.texto())
        )
        // linha 447
        assertEquals(
            "Upload imagem OneDrive falhou: 401",
            textos.de(TextoBackupNuvem.ONEDRIVE_UPLOAD_IMAGEM_FALHOU.texto(401))
        )
        // linha 466
        assertEquals(
            "Não autenticado",
            textos.de(TextoBackupNuvem.NAO_AUTENTICADO.texto())
        )
        // linha 469
        assertEquals(
            "Nenhum emprego ativo",
            textos.de(TextoBackupNuvem.NENHUM_EMPREGO_ATIVO.texto())
        )
        // linha 471
        assertEquals(
            "Emprego não encontrado",
            textos.de(TextoBackupNuvem.EMPREGO_NAO_ENCONTRADO.texto())
        )
        // linha 491
        assertEquals(
            "Não autenticado",
            textos.de(TextoBackupNuvem.NAO_AUTENTICADO.texto())
        )
        // linha 495
        assertEquals(
            "Nenhum backup encontrado",
            textos.de(TextoBackupNuvem.NENHUM_BACKUP_ENCONTRADO.texto())
        )
        // linha 506
        assertEquals(
            "OneDrive download falhou: 401",
            textos.de(TextoBackupNuvem.ONEDRIVE_DOWNLOAD_FALHOU.texto(401))
        )
        // linha 605
        assertEquals(
            "Não autenticado",
            textos.de(TextoBackupNuvem.NAO_AUTENTICADO.texto())
        )
        // linha 626
        assertEquals(
            "OneDrive delete falhou: 401",
            textos.de(TextoBackupNuvem.ONEDRIVE_EXCLUSAO_FALHOU.texto(401))
        )
        // linha 820
        assertEquals(
            "OneDrive list falhou: 401",
            textos.de(TextoBackupNuvem.ONEDRIVE_LISTAGEM_FALHOU.texto(401))
        )
    }

    @Test
    fun `upload do Google Drive com corpo vazio mantem o espaco no fim`() {
        // Antes: "Upload Google Drive falhou: ${resp.code} $body", com `body` vazio quando a resposta não traz corpo.
        assertEquals(
            "Upload Google Drive falhou: 500 ",
            textos.de(TextoBackupNuvem.GOOGLE_DRIVE_UPLOAD_FALHOU.texto(500, ""))
        )
    }

    @Test
    fun `mensagem tecnica da falha continua trazendo o codigo HTTP e o corpo`() {
        // Os três workers de backup não repetem a tentativa quando a mensagem técnica traz "401" ou
        // "unauthorized": o código e o corpo precisam continuar dentro de `message`, agora como argumentos.
        val upload = FalhaDominio(TextoBackupNuvem.GOOGLE_DRIVE_UPLOAD_FALHOU.texto(401, "Unauthorized"))
        assertTrue(upload.message.orEmpty().contains("401"))
        assertTrue(upload.message.orEmpty().contains("unauthorized", ignoreCase = true))
        assertTrue(FalhaDominio(TextoBackupNuvem.DROPBOX_UPLOAD_FALHOU.texto(401)).message.orEmpty().contains("401"))
        assertTrue(FalhaDominio(TextoBackupNuvem.ONEDRIVE_UPLOAD_FALHOU.texto(401)).message.orEmpty().contains("401"))
    }

    @Test
    fun `nenhuma chave sozinha dispara a regra de nao repetir dos workers`() {
        // Sem argumento, a mensagem técnica é só o nome da chave: ele não pode conter "401" nem "unauthorized".
        TextoBackupNuvem.entries.forEach { chave ->
            val mensagem = FalhaDominio(chave.texto()).message.orEmpty()
            assertFalse(chave.name, mensagem.contains("401"))
            assertFalse(chave.name, mensagem.contains("unauthorized", ignoreCase = true))
        }
    }

    @Test
    fun `falha do envio de imagem resolve a mesma frase que ia para a fila`() {
        // `CloudSyncQueueWorker` grava `deFalha(e)` na coluna `ultimoErro`: em português a frase é a de antes.
        assertEquals(
            "Imagem não encontrada: 2026/12/foto.jpg",
            textos.deFalha(FalhaDominio(TextoBackupNuvem.IMAGEM_NAO_ENCONTRADA.texto("2026/12/foto.jpg")))
        )
        assertEquals("Não autenticado", textos.deFalha(FalhaDominio(TextoBackupNuvem.NAO_AUTENTICADO.texto())))
    }
}
