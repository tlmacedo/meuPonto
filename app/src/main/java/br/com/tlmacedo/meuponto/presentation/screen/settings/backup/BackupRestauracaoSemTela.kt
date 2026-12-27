package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import android.content.Context
import android.widget.Toast
import br.com.tlmacedo.meuponto.presentation.util.reiniciarAplicativoAposRestauracao
import br.com.tlmacedo.meuponto.util.RestauracaoNuvemException

/**
 * Restauração que falhou com o banco já fechado e sem a tela de backup para mostrar a mensagem:
 * avisa por Toast (o sistema o exibe mesmo com o processo encerrado) e reinicia o app, senão ele
 * seguiria aberto com o banco fechado e as consultas nunca retornariam.
 *
 * @return `true` se tratou a falha; `false` se a tela deve mostrar a mensagem como sempre.
 */
internal fun reiniciarSeFalhouComBancoFechadoSemTela(context: Context, erro: Throwable, temTela: Boolean): Boolean {
    if (temTela || (erro as? RestauracaoNuvemException)?.bancoFechado != true) return false
    Toast.makeText(context, erro.message, Toast.LENGTH_LONG).show()
    context.reiniciarAplicativoAposRestauracao()
    return true
}
