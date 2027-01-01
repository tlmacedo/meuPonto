package br.com.tlmacedo.meuponto.core.texto.tabelas

import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.TabelaTextos
import br.com.tlmacedo.meuponto.domain.usecase.backup.TextoBackupLocal
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/** Erros do backup local: gravação, exclusão, restauração e teste de integridade (C-88). */
object TabelaTextosBackupLocal : TabelaTextos<TextoBackupLocal>(TextoBackupLocal::class) {
    override fun recurso(chave: TextoBackupLocal): Int = when (chave) {
        TextoBackupLocal.ARQUIVO_PUBLICO_NAO_CRIADO -> R.string.dom_backup_local_arquivo_publico_nao_criado
        TextoBackupLocal.ARQUIVO_PUBLICO_NAO_ABRIU -> R.string.dom_backup_local_arquivo_publico_nao_abriu
        TextoBackupLocal.EXCLUSAO_FALHOU -> R.string.dom_backup_local_exclusao_falhou
        TextoBackupLocal.ARQUIVO_NAO_ABRIU -> R.string.dom_backup_local_arquivo_nao_abriu
        TextoBackupLocal.ARQUIVO_NAO_ENCONTRADO -> R.string.dom_backup_local_arquivo_nao_encontrado
        TextoBackupLocal.ARQUIVO_DE_BANCO_NAO_ENCONTRADO -> R.string.dom_backup_local_arquivo_de_banco_nao_encontrado
        TextoBackupLocal.ARQUIVO_VAZIO -> R.string.dom_backup_local_arquivo_vazio
        TextoBackupLocal.MANIFESTO_NAO_ENCONTRADO -> R.string.dom_backup_local_manifesto_nao_encontrado
        TextoBackupLocal.BANCO_NAO_ENCONTRADO_NO_BACKUP -> R.string.dom_backup_local_banco_nao_encontrado_no_backup
        TextoBackupLocal.ENTRADA_VAZIA -> R.string.dom_backup_local_entrada_vazia
        TextoBackupLocal.ENTRADA_ABSOLUTA -> R.string.dom_backup_local_entrada_absoluta
        TextoBackupLocal.ENTRADA_INSEGURA -> R.string.dom_backup_local_entrada_insegura
        TextoBackupLocal.ENTRADA_FORA_DO_DIRETORIO -> R.string.dom_backup_local_entrada_fora_do_diretorio
        TextoBackupLocal.TIPO_INCOMPATIVEL -> R.string.dom_backup_local_tipo_incompativel
        TextoBackupLocal.VERSAO_AUSENTE_OU_INVALIDA -> R.string.dom_backup_local_versao_ausente_ou_invalida
        TextoBackupLocal.VERSAO_NAO_SUPORTADA -> R.string.dom_backup_local_versao_nao_suportada
        TextoBackupLocal.BANCO_DO_MANIFESTO_INCOMPATIVEL -> R.string.dom_backup_local_banco_do_manifesto_incompativel
        TextoBackupLocal.REMOCAO_FALHOU -> R.string.dom_backup_local_remocao_falhou
        TextoBackupLocal.COPIA_DE_DIRETORIO_FALHOU -> R.string.dom_backup_local_copia_de_diretorio_falhou
        TextoBackupLocal.BANCO_AUSENTE_OU_VAZIO -> R.string.dom_backup_local_banco_ausente_ou_vazio
        TextoBackupLocal.INTEGRIDADE_NAO_VERIFICADA -> R.string.dom_backup_local_integridade_nao_verificada
        TextoBackupLocal.BANCO_CORROMPIDO -> R.string.dom_backup_local_banco_corrompido
        TextoBackupLocal.LEITURA_DA_PASTA_PUBLICA_FALHOU -> R.string.dom_backup_local_leitura_da_pasta_publica_falhou
        TextoBackupLocal.ARQUIVO_NAO_ENCONTRADO_NO_ARMAZENAMENTO -> R.string.dom_backup_local_arquivo_nao_encontrado_no_armazenamento
        TextoBackupLocal.CAMINHO_NAO_E_ARQUIVO -> R.string.dom_backup_local_caminho_nao_e_arquivo
        TextoBackupLocal.ARQUIVO_ESTA_VAZIO -> R.string.dom_backup_local_arquivo_esta_vazio
        TextoBackupLocal.ZIP_SEM_ENTRADAS -> R.string.dom_backup_local_zip_sem_entradas
        TextoBackupLocal.BANCO_NO_ZIP_VAZIO -> R.string.dom_backup_local_banco_no_zip_vazio
        TextoBackupLocal.ZIP_INVALIDO -> R.string.dom_backup_local_zip_invalido
        TextoBackupLocal.ERRO_DESCONHECIDO -> R.string.dom_backup_local_erro_desconhecido
        TextoBackupLocal.NENHUM_BACKUP_ESPECIFICADO -> R.string.dom_backup_local_nenhum_backup_especificado
        TextoBackupLocal.RESTAURACAO_FALHA_CRITICA -> R.string.dom_backup_local_restauracao_falha_critica
        TextoBackupLocal.PACOTE_CORTADO -> R.string.dom_backup_local_pacote_cortado
        // A mesma frase que a restauração já mostra.
        TextoBackupLocal.BANCO_DE_VERSAO_MAIS_NOVA -> R.string.backup_restauracao_versao_mais_nova
        TextoBackupLocal.BANCO_NAO_MIGROU -> R.string.dom_backup_local_banco_nao_migrou
        TextoBackupLocal.RESTAURACAO_EM_ANDAMENTO -> R.string.dom_backup_local_restauracao_em_andamento
        TextoBackupLocal.GRAVACAO_NAO_CONFIRMADA -> R.string.dom_backup_local_gravacao_nao_confirmada
        TextoBackupLocal.PREPARO_RECUSADO -> R.string.dom_backup_local_preparo_recusado
        TextoBackupLocal.SEM_ESPACO -> R.string.dom_backup_local_sem_espaco
        TextoBackupLocal.ERRO_COM_MENSAGEM -> R.string.dom_backup_local_erro_com_mensagem
    }
}

/** Registra a tabela do backup local no conjunto que o `ResolvedorTextos` recebe. */
@Module
@InstallIn(SingletonComponent::class)
object TabelaTextosBackupLocalModule {
    @Provides
    @IntoSet
    fun tabelaTextosBackupLocal(): TabelaTextos<*> = TabelaTextosBackupLocal
}
