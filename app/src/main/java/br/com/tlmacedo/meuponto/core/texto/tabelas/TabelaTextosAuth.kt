package br.com.tlmacedo.meuponto.core.texto.tabelas

import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.TabelaTextos
import br.com.tlmacedo.meuponto.domain.usecase.auth.TextoAuth
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/** Erros do login local e da conexão com a nuvem por OAuth (C-88). */
object TabelaTextosAuth : TabelaTextos<TextoAuth>(TextoAuth::class) {
    override fun recurso(chave: TextoAuth): Int = when (chave) {
        TextoAuth.USUARIO_NAO_ENCONTRADO -> R.string.dom_auth_usuario_nao_encontrado
        TextoAuth.SENHA_INCORRETA -> R.string.dom_auth_senha_incorreta
        TextoAuth.EMAIL_JA_CADASTRADO -> R.string.dom_auth_email_ja_cadastrado
        TextoAuth.CONTA_NAO_ENCONTRADA_PARA_EMAIL -> R.string.dom_auth_conta_nao_encontrada_para_email
        TextoAuth.EMAIL_RECUPERACAO_FALHOU -> R.string.dom_auth_email_recuperacao_falhou
        TextoAuth.NENHUM_USUARIO_LOGADO -> R.string.dom_auth_nenhum_usuario_logado
        TextoAuth.DROPBOX_OAUTH_FALHOU -> R.string.dom_auth_dropbox_oauth_falhou
        TextoAuth.GOOGLE_DRIVE_OAUTH_FALHOU -> R.string.dom_auth_google_drive_oauth_falhou
        TextoAuth.ONEDRIVE_OAUTH_FALHOU -> R.string.dom_auth_onedrive_oauth_falhou
        TextoAuth.CODIGO_OAUTH_AUSENTE -> R.string.dom_auth_codigo_oauth_ausente
        TextoAuth.PROVEDOR_OAUTH_DESCONHECIDO -> R.string.dom_auth_provedor_oauth_desconhecido
    }
}

/** Registra a tabela de login e OAuth no conjunto que o `ResolvedorTextos` recebe. */
@Module
@InstallIn(SingletonComponent::class)
object TabelaTextosAuthModule {
    @Provides
    @IntoSet
    fun tabelaTextosAuth(): TabelaTextos<*> = TabelaTextosAuth
}
