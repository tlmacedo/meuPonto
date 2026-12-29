package br.com.tlmacedo.meuponto.core.texto.tabelas

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.auth.TextoAuth
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fidelidade dos textos de login e OAuth (C-88): cada frase resolvida é igual, caractere a caractere, ao
 * literal que estava no código antes da migração (copiado de `tools/check_textos.sh --listar`).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class TextosAuthFidelidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val textos = ResolvedorTextos(context, setOf(TabelaTextosAuth))

    @Test
    fun `erros do login local (AuthRepositoryImpl)`() {
        // "Usuário não encontrado." aparecia duas vezes (login e loginPorEmail): uma chave só.
        assertEquals("Usuário não encontrado.", textos.de(TextoAuth.USUARIO_NAO_ENCONTRADO.texto()))
        assertEquals("Senha incorreta.", textos.de(TextoAuth.SENHA_INCORRETA.texto()))
        assertEquals("E-mail já cadastrado.", textos.de(TextoAuth.EMAIL_JA_CADASTRADO.texto()))
        assertEquals(
            "Não encontramos uma conta com este e-mail.",
            textos.de(TextoAuth.CONTA_NAO_ENCONTRADA_PARA_EMAIL.texto())
        )
        assertEquals(
            "Não foi possível enviar o e-mail de recuperação. Tente novamente mais tarde.",
            textos.de(TextoAuth.EMAIL_RECUPERACAO_FALHOU.texto())
        )
        assertEquals("Nenhum usuário logado.", textos.de(TextoAuth.NENHUM_USUARIO_LOGADO.texto()))
    }

    @Test
    fun `troca do codigo OAuth sem texto do servidor leva o codigo HTTP`() {
        assertEquals("Dropbox OAuth falhou: 400", textos.de(TextoAuth.DROPBOX_OAUTH_FALHOU.texto(400)))
        assertEquals("Google Drive OAuth falhou: 400", textos.de(TextoAuth.GOOGLE_DRIVE_OAUTH_FALHOU.texto(400)))
        assertEquals("OneDrive OAuth falhou: 503", textos.de(TextoAuth.ONEDRIVE_OAUTH_FALHOU.texto(503)))
    }

    @Test
    fun `erros do worker da troca do codigo OAuth`() {
        assertEquals("Código OAuth ausente", textos.de(TextoAuth.CODIGO_OAUTH_AUSENTE.texto()))
        assertEquals(
            "Provider OAuth desconhecido: BOX",
            textos.de(TextoAuth.PROVEDOR_OAUTH_DESCONHECIDO.texto("BOX"))
        )
        // "Erro desconhecido" passou a vir de um recurso que já existia, pela reserva de `mensagem`.
        assertEquals(
            "Erro desconhecido",
            textos.mensagem(Exception(null as String?), R.string.backup_nuvem_erro_desconhecido)
        )
    }

    @Test
    fun `a falha chega resolvida ao ponto em que vira texto`() {
        // É o que o worker grava em KEY_ERRO e o que as telas de Backup e de primeiro acesso mostram.
        val falha = FalhaDominio(TextoAuth.DROPBOX_OAUTH_FALHOU.texto(401))
        assertEquals("Dropbox OAuth falhou: 401", textos.mensagem(falha, R.string.backup_nuvem_erro_desconhecido))
        assertEquals("Dropbox OAuth falhou: 401", textos.deFalha(falha))
    }
}
