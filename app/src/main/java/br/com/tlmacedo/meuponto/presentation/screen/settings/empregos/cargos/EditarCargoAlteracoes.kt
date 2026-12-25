package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.cargos

import androidx.compose.ui.platform.LocalContext
import android.content.res.Resources
import androidx.compose.runtime.Composable
import br.com.tlmacedo.meuponto.domain.usecase.cargo.CalculosSalariais
import br.com.tlmacedo.meuponto.presentation.components.campos.FormatoCampos
import br.com.tlmacedo.meuponto.presentation.components.campos.localeDosCampos
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale
import androidx.annotation.StringRes
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/*
 * Alterações não salvas de "Editar cargo" (padrão de salvar, C-92): quais campos mudaram em relação ao salvo, quantas
 * alterações há, o valor anterior formatado e o descartar. Só na edição: na criação não há o que comparar.
 */

/** Cargo como foi carregado do banco: o que o descartar restaura e contra o que a contagem compara. */
data class CargoSalvo(
    val funcao: String,
    val salarioInicialCentavos: Long?,
    val dataInicio: LocalDate?,
    val dataFim: LocalDate?,
    val isCargoAtual: Boolean,
    val ajustes: List<AjusteFormItem>,
)

/** Campos do cargo; cada um conta UMA alteração. Os ajustes contam à parte, um por ajuste (ver [totalAlteracoes]). */
enum class CampoCargo { FUNCAO, SALARIO, DATA_INICIO, TERMINO }

private val PT_BR: Locale = Locale.forLanguageTag("pt-BR")

/** Verdadeiro se o [campo] difere do valor salvo. */
fun EditarCargoUiState.alterado(campo: CampoCargo): Boolean {
    val s = salvo ?: return false
    return when (campo) {
        CampoCargo.FUNCAO -> funcao != s.funcao
        CampoCargo.SALARIO -> salarioInicialCentavos != s.salarioInicialCentavos
        CampoCargo.DATA_INICIO -> dataInicio != s.dataInicio
        // "Cargo atual" e data de término são um só campo: vale o que será gravado (sem término se for atual).
        CampoCargo.TERMINO -> isCargoAtual != s.isCargoAtual || (!isCargoAtual && dataFim != s.dataFim)
    }
}

/** Como o [ajuste] se compara ao salvo: "novo", "alterado" ou nulo (igual). A base e a divergência são calculadas e não contam. */
@StringRes
fun EditarCargoUiState.situacaoDoAjuste(ajuste: AjusteFormItem): Int? {
    val s = salvo ?: return null
    if (ajuste.id == 0L) return R.string.config_novo
    val original = s.ajustes.firstOrNull { it.id == ajuste.id } ?: return R.string.config_novo
    val mudou = original.tipo != ajuste.tipo || original.dataAjuste != ajuste.dataAjuste ||
        original.valorCentavos != ajuste.valorCentavos
    return if (mudou) R.string.config_alterado else null
}

/** Ajustes que existiam no salvo e foram removidos da lista. */
val EditarCargoUiState.ajustesRemovidos: Int
    get() {
        val s = salvo ?: return 0
        val ids = ajustes.map { it.id }.toSet()
        return s.ajustes.count { it.id !in ids }
    }

/** Total de alterações não salvas: campos + ajustes novos, alterados ou removidos. */
val EditarCargoUiState.totalAlteracoes: Int
    get() = CampoCargo.entries.count { alterado(it) } +
        ajustes.count { situacaoDoAjuste(it) != null } + ajustesRemovidos

/** Valor SALVO do [campo] como o campo o exibe ("antes X"); nulo se não foi alterado. */
fun EditarCargoUiState.valorAnterior(resources: Resources, campo: CampoCargo, locale: Locale = PT_BR): String? {
    if (!alterado(campo)) return null
    val s = salvo ?: return null
    return when (campo) {
        CampoCargo.FUNCAO -> s.funcao.ifBlank { resources.getString(R.string.config_vazio) }
        CampoCargo.SALARIO -> s.salarioInicialCentavos?.let {
            NumberFormat.getCurrencyInstance(PT_BR).format(CalculosSalariais.paraDouble(it))
        } ?: resources.getString(R.string.config_vazio)
        CampoCargo.DATA_INICIO -> s.dataInicio?.let { FormatoCampos.formatarData(it, locale) } ?: resources.getString(R.string.config_nao_definida)
        CampoCargo.TERMINO -> if (s.isCargoAtual) resources.getString(R.string.config_cargo_atual_3) else s.dataFim?.let { FormatoCampos.formatarData(it, locale) } ?: resources.getString(R.string.config_sem_termino)
    }
}

/** Valor salvo do interruptor "Cargo atual" ("ligado"/"desligado"), só se ele mudou. */
fun EditarCargoUiState.anteriorCargoAtual(resources: Resources): String? {
    val s = salvo ?: return null
    return if (isCargoAtual != s.isCargoAtual) resources.getString(if (s.isCargoAtual) R.string.config_ligado_minusculo else R.string.config_desligado_minusculo) else null
}

/** Data de término salva, só se o cargo continua com término e a data mudou (ou passou a ter término). */
@Composable
internal fun EditarCargoUiState.anteriorDataFim(): String? {
    val s = salvo ?: return null
    if (isCargoAtual || dataFim == s.dataFim) return null
    return s.dataFim?.let { FormatoCampos.formatarData(it, localeDosCampos()) } ?: stringResource(R.string.config_sem_termino)
}

/** [valorAnterior] no idioma dos campos da tela, para uso dentro da composição. */
@Composable
internal fun EditarCargoUiState.anterior(campo: CampoCargo): String? = valorAnterior(LocalContext.current.resources, campo, localeDosCampos())

/** Descartar: volta tudo ao salvo (inclusive ajustes removidos, novos e editados) e limpa os erros dos campos. */
fun EditarCargoUiState.descartado(): EditarCargoUiState {
    val s = salvo ?: return this
    return copy(
        funcao = s.funcao,
        funcaoErro = null,
        salarioInicialCentavos = s.salarioInicialCentavos,
        salarioErro = null,
        dataInicio = s.dataInicio,
        dataInicioErro = null,
        dataFim = s.dataFim,
        isCargoAtual = s.isCargoAtual,
        ajustes = s.ajustes,
    ).recalculado()
}
