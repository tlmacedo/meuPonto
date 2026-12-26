package br.com.tlmacedo.meuponto.presentation.screen.editponto

import androidx.compose.runtime.Composable
import br.com.tlmacedo.meuponto.presentation.components.campos.FormatoCampos
import br.com.tlmacedo.meuponto.presentation.components.campos.localeDosCampos
import java.util.Locale
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.platform.LocalContext
import android.content.res.Resources

/*
 * Alterações não salvas de "Editar ponto" (padrão de salvar, C-92): quais campos mudaram em relação ao ponto gravado,
 * quantas alterações há e o valor anterior formatado. O "salvo" é o próprio [EditPontoUiState.ponto] (relido do banco
 * ao carregar, ao salvar e ao descartar).
 */

/** Campos do ponto; cada um conta UMA alteração. O NSR só muda pela leitura do comprovante (OCR). */
enum class CampoPonto { DATA, HORA, EMPREGO, OBSERVACAO, NSR, FOTO }

private val PT_BR: Locale = Locale.forLanguageTag("pt-BR")

/** Verdadeiro se o [campo] difere do ponto gravado. */
fun EditPontoUiState.alterado(campo: CampoPonto): Boolean {
    val p = ponto ?: return false
    return when (campo) {
        CampoPonto.DATA -> data != p.dataHora.toLocalDate()
        CampoPonto.HORA -> hora != p.dataHora.toLocalTime().withSecond(0).withNano(0)
        CampoPonto.EMPREGO -> empregoSelecionado?.id != p.empregoId
        CampoPonto.OBSERVACAO -> observacao.trim() != (p.observacao ?: "").trim()
        CampoPonto.NSR -> nsr.trim() != (p.nsr ?: "").trim()
        // Compara o que será gravado (igual ao salvar): tirar e remover uma foto nova volta ao estado salvo.
        CampoPonto.FOTO -> (if (fotoRemovida) null else fotoRelativePath) != p.fotoComprovantePath
    }
}

/** Total de alterações não salvas. */
val EditPontoUiState.totalAlteracoes: Int
    get() = CampoPonto.entries.count { alterado(it) }

/** Valor GRAVADO do [campo] como o campo o exibe ("antes X"); nulo se não foi alterado. */
fun EditPontoUiState.valorAnterior(recursos: Resources, campo: CampoPonto, locale: Locale = PT_BR): String? {
    if (!alterado(campo)) return null
    val p = ponto ?: return null
    return when (campo) {
        CampoPonto.DATA -> FormatoCampos.formatarData(p.dataHora.toLocalDate(), locale)
        CampoPonto.HORA -> FormatoCampos.formatarHora(p.dataHora.toLocalTime().withSecond(0).withNano(0), locale)
        CampoPonto.EMPREGO -> empregos.firstOrNull { it.id == p.empregoId }?.nome ?: recursos.getString(R.string.edit_outro_emprego)
        CampoPonto.OBSERVACAO -> (p.observacao ?: "").ifBlank { recursos.getString(R.string.edit_vazio) }
        CampoPonto.NSR -> (p.nsr ?: "").ifBlank { recursos.getString(R.string.edit_vazio) }
        CampoPonto.FOTO -> recursos.getString(
            if (p.fotoComprovantePath.isNullOrBlank()) R.string.edit_sem_foto else R.string.edit_com_foto
        )
    }
}

/** [valorAnterior] no idioma dos campos da tela, para uso dentro da composição. */
@Composable
internal fun EditPontoUiState.anterior(campo: CampoPonto): String? =
    valorAnterior(LocalContext.current.resources, campo, localeDosCampos())
