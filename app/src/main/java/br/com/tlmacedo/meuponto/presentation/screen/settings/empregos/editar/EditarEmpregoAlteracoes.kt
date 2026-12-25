package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.editar

import androidx.compose.ui.platform.LocalContext
import android.content.res.Resources
import androidx.compose.runtime.Composable
import br.com.tlmacedo.meuponto.presentation.components.campos.FormatoCampos
import br.com.tlmacedo.meuponto.presentation.components.campos.localeDosCampos
import java.util.Locale
import br.com.tlmacedo.meuponto.R

/*
 * Alterações não salvas de "Dados da empresa" (padrão de salvar, C-92): quais campos mudaram em relação ao salvo
 * (os `original*` do estado), quantas alterações há, o valor anterior formatado e o descartar. Só na edição: na
 * criação não há o que comparar (contagem 0).
 */

/** Campos visíveis de "Dados da empresa"; cada um conta UMA alteração. A descrição não tem campo na tela. */
enum class CampoEmprego { NOME, APELIDO, DATA_INICIO, DATA_TERMINO, ENDERECO, LOGO }

private val PT_BR: Locale = Locale.forLanguageTag("pt-BR")

/** Verdadeiro se o [campo] difere do valor salvo. */
fun EditarEmpregoUiState.alterado(campo: CampoEmprego): Boolean {
    if (isNovoEmprego) return false
    return when (campo) {
        CampoEmprego.NOME -> nome != originalNome
        CampoEmprego.APELIDO -> apelido != originalApelido
        CampoEmprego.DATA_INICIO -> dataInicioTrabalho != originalDataInicioTrabalho
        CampoEmprego.DATA_TERMINO -> dataTerminoTrabalho != originalDataTerminoTrabalho
        CampoEmprego.ENDERECO -> endereco != originalEndereco
        CampoEmprego.LOGO -> logo != originalLogo
    }
}

/** Total de alterações não salvas da tela. */
val EditarEmpregoUiState.totalAlteracoes: Int
    get() = CampoEmprego.entries.count { alterado(it) }

/** Valor SALVO do [campo] como o campo o exibe ("antes X"); nulo se não foi alterado. */
fun EditarEmpregoUiState.valorAnterior(resources: Resources, campo: CampoEmprego, locale: Locale = PT_BR): String? {
    if (!alterado(campo)) return null
    return when (campo) {
        CampoEmprego.NOME -> originalNome.ifBlank { resources.getString(R.string.config_vazio) }
        CampoEmprego.APELIDO -> originalApelido.ifBlank { resources.getString(R.string.config_vazio) }
        CampoEmprego.DATA_INICIO -> originalDataInicioTrabalho?.let { FormatoCampos.formatarData(it, locale) } ?: resources.getString(R.string.config_nao_definida)
        CampoEmprego.DATA_TERMINO -> originalDataTerminoTrabalho?.let { FormatoCampos.formatarData(it, locale) } ?: resources.getString(R.string.config_em_andamento)
        CampoEmprego.ENDERECO -> originalEndereco.ifBlank { resources.getString(R.string.config_vazio) }
        CampoEmprego.LOGO -> if (originalLogo == null) resources.getString(R.string.config_sem_logotipo) else resources.getString(R.string.config_outro_logotipo)
    }
}

/** [valorAnterior] no idioma dos campos da tela, para uso dentro da composição. */
@Composable
internal fun EditarEmpregoUiState.anterior(campo: CampoEmprego): String? = valorAnterior(LocalContext.current.resources, campo, localeDosCampos())

/** Descartar: volta os campos ao valor salvo e limpa o erro do nome. Não mexe nos originais nem na seção aberta. */
fun EditarEmpregoUiState.descartado(): EditarEmpregoUiState = copy(
    nome = originalNome,
    nomeErro = null,
    apelido = originalApelido,
    endereco = originalEndereco,
    descricao = originalDescricao,
    dataInicioTrabalho = originalDataInicioTrabalho,
    dataTerminoTrabalho = originalDataTerminoTrabalho,
    logo = originalLogo,
)
