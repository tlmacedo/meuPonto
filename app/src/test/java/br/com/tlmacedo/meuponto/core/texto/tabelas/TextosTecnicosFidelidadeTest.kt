package br.com.tlmacedo.meuponto.core.texto.tabelas

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.R
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fidelidade dos textos de tela que saíram do código técnico (C-88, PR 14): cada frase resolvida é igual,
 * caractere a caractere, ao literal que estava em `AppUpdateChecker` antes da migração (copiado de
 * `tools/check_textos.sh --listar`). O `AppUpdateChecker` resolve com `context.getString`, sem chave.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class TextosTecnicosFidelidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `erros da verificacao de atualizacao mostrados no dialogo`() {
        assertEquals(
            "Não foi possível verificar atualizações. Verifique sua conexão ou abra a Play Store diretamente.",
            context.getString(R.string.dom_tecnicos_atualizacao_verificacao_falhou)
        )
        assertEquals(
            "Não foi possível obter informações de atualização.",
            context.getString(R.string.dom_tecnicos_atualizacao_sem_informacoes)
        )
    }
}
