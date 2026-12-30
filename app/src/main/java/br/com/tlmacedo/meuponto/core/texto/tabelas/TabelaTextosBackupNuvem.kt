package br.com.tlmacedo.meuponto.core.texto.tabelas

import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.TabelaTextos
import br.com.tlmacedo.meuponto.domain.usecase.backup.TextoBackupNuvem
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/** Erros do backup na nuvem: Google Drive, Dropbox e OneDrive (C-88). */
object TabelaTextosBackupNuvem : TabelaTextos<TextoBackupNuvem>(TextoBackupNuvem::class) {
    override fun recurso(chave: TextoBackupNuvem): Int = when (chave) {
        TextoBackupNuvem.NAO_AUTENTICADO -> R.string.dom_backup_nuvem_nao_autenticado
        TextoBackupNuvem.NAO_AUTENTICADO_NO_GOOGLE_DRIVE -> R.string.dom_backup_nuvem_nao_autenticado_no_google_drive
        TextoBackupNuvem.NAO_AUTENTICADO_NO_DROPBOX -> R.string.dom_backup_nuvem_nao_autenticado_no_dropbox
        TextoBackupNuvem.NAO_AUTENTICADO_NO_ONEDRIVE -> R.string.dom_backup_nuvem_nao_autenticado_no_onedrive
        TextoBackupNuvem.NENHUM_EMPREGO_ATIVO -> R.string.dom_backup_nuvem_nenhum_emprego_ativo
        TextoBackupNuvem.EMPREGO_NAO_ENCONTRADO -> R.string.dom_backup_nuvem_emprego_nao_encontrado
        TextoBackupNuvem.BANCO_NAO_ENCONTRADO -> R.string.dom_backup_nuvem_banco_nao_encontrado
        TextoBackupNuvem.NENHUM_BACKUP_ENCONTRADO -> R.string.dom_backup_nuvem_nenhum_backup_encontrado
        TextoBackupNuvem.IMAGEM_NAO_ENCONTRADA -> R.string.dom_backup_nuvem_imagem_nao_encontrada
        TextoBackupNuvem.GOOGLE_DRIVE_TESTE_CONEXAO_FALHOU -> R.string.dom_backup_nuvem_google_drive_teste_conexao_falhou
        TextoBackupNuvem.GOOGLE_DRIVE_DOWNLOAD_FALHOU -> R.string.dom_backup_nuvem_google_drive_download_falhou
        TextoBackupNuvem.GOOGLE_DRIVE_EXCLUSAO_FALHOU -> R.string.dom_backup_nuvem_google_drive_exclusao_falhou
        TextoBackupNuvem.GOOGLE_DRIVE_CRIAR_PASTA_FALHOU -> R.string.dom_backup_nuvem_google_drive_criar_pasta_falhou
        TextoBackupNuvem.GOOGLE_DRIVE_UPLOAD_FALHOU -> R.string.dom_backup_nuvem_google_drive_upload_falhou
        TextoBackupNuvem.GOOGLE_DRIVE_LISTAGEM_FALHOU -> R.string.dom_backup_nuvem_google_drive_listagem_falhou
        TextoBackupNuvem.DROPBOX_TESTE_CONEXAO_FALHOU -> R.string.dom_backup_nuvem_dropbox_teste_conexao_falhou
        TextoBackupNuvem.DROPBOX_UPLOAD_FALHOU -> R.string.dom_backup_nuvem_dropbox_upload_falhou
        TextoBackupNuvem.DROPBOX_UPLOAD_IMAGEM_FALHOU -> R.string.dom_backup_nuvem_dropbox_upload_imagem_falhou
        TextoBackupNuvem.DROPBOX_DOWNLOAD_FALHOU -> R.string.dom_backup_nuvem_dropbox_download_falhou
        TextoBackupNuvem.DROPBOX_EXCLUSAO_FALHOU -> R.string.dom_backup_nuvem_dropbox_exclusao_falhou
        TextoBackupNuvem.DROPBOX_LISTAGEM_FALHOU -> R.string.dom_backup_nuvem_dropbox_listagem_falhou
        TextoBackupNuvem.ONEDRIVE_TESTE_CONEXAO_FALHOU -> R.string.dom_backup_nuvem_onedrive_teste_conexao_falhou
        TextoBackupNuvem.ONEDRIVE_UPLOAD_FALHOU -> R.string.dom_backup_nuvem_onedrive_upload_falhou
        TextoBackupNuvem.ONEDRIVE_UPLOAD_IMAGEM_FALHOU -> R.string.dom_backup_nuvem_onedrive_upload_imagem_falhou
        TextoBackupNuvem.ONEDRIVE_DOWNLOAD_FALHOU -> R.string.dom_backup_nuvem_onedrive_download_falhou
        TextoBackupNuvem.ONEDRIVE_EXCLUSAO_FALHOU -> R.string.dom_backup_nuvem_onedrive_exclusao_falhou
        TextoBackupNuvem.ONEDRIVE_LISTAGEM_FALHOU -> R.string.dom_backup_nuvem_onedrive_listagem_falhou
    }
}

/** Registra a tabela do backup na nuvem no conjunto que o `ResolvedorTextos` recebe. */
@Module
@InstallIn(SingletonComponent::class)
object TabelaTextosBackupNuvemModule {
    @Provides
    @IntoSet
    fun tabelaTextosBackupNuvem(): TabelaTextos<*> = TabelaTextosBackupNuvem
}
