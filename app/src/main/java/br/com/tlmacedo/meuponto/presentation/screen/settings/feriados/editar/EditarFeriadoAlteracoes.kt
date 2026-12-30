package br.com.tlmacedo.meuponto.presentation.screen.settings.feriados.editar

import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.feriado.AbrangenciaFeriado
import br.com.tlmacedo.meuponto.domain.model.feriado.RecorrenciaFeriado
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado
import br.com.tlmacedo.meuponto.presentation.components.campos.FormatoCampos
import br.com.tlmacedo.meuponto.presentation.components.campos.localeDosCampos
import java.time.LocalDate
import java.time.MonthDay
import java.time.format.TextStyle
import java.util.Locale

/*
 * Alterações não salvas de "Editar evento do calendário" (padrão de salvar, C-92): quais campos mudaram em relação ao
 * salvo, quantas alterações há, o valor anterior formatado e o descartar. Só na edição: na criação não há o que comparar.
 */

/** Evento como foi carregado do banco: o que o descartar restaura e contra o que a contagem compara. */
data class FeriadoSalvo(
    val nome: String,
    val tipo: TipoFeriado,
    val recorrencia: RecorrenciaFeriado,
    val abrangencia: AbrangenciaFeriado,
    val diaMes: MonthDay?,
    val dataEspecifica: LocalDate?,
    val uf: String?,
    val municipio: String?,
    val emprego: Emprego?,
    val observacao: String,
    val ativo: Boolean,
)

/** Campos do evento; cada um conta UMA alteração, e só enquanto está visível (os escondidos não contam). */
enum class CampoFeriado { NOME, TIPO, RECORRENCIA, DIA_MES, DATA, UF, MUNICIPIO, ABRANGENCIA, EMPREGO, OBSERVACAO, ATIVO }

private val PT_BR: Locale = Locale.forLanguageTag("pt-BR")

/** Foto do que está carregado/gravado, usada como "salvo". */
internal fun EditarFeriadoUiState.comoSalvo() = FeriadoSalvo(
    nome = nome, tipo = tipo, recorrencia = recorrencia, abrangencia = abrangencia, diaMes = diaMes,
    dataEspecifica = dataEspecifica, uf = uf, municipio = municipio, emprego = empregoSelecionado,
    observacao = observacao, ativo = ativo,
)

/** Verdadeiro se o [campo] está visível e difere do valor salvo. */
fun EditarFeriadoUiState.alterado(campo: CampoFeriado): Boolean {
    val s = salvo ?: return false
    return when (campo) {
        CampoFeriado.NOME -> nome.trim() != s.nome.trim()
        CampoFeriado.TIPO -> tipo != s.tipo
        CampoFeriado.RECORRENCIA -> recorrencia != s.recorrencia
        CampoFeriado.DIA_MES -> recorrencia == RecorrenciaFeriado.ANUAL && diaMes != s.diaMes
        CampoFeriado.DATA -> recorrencia == RecorrenciaFeriado.UNICO && dataEspecifica != s.dataEspecifica
        CampoFeriado.UF -> showUfField && uf != s.uf
        CampoFeriado.MUNICIPIO -> showMunicipioField && municipio.orEmpty().trim() != s.municipio.orEmpty().trim()
        CampoFeriado.ABRANGENCIA -> abrangencia != s.abrangencia
        CampoFeriado.EMPREGO -> showEmpregoField && empregoSelecionado?.id != s.emprego?.id
        CampoFeriado.OBSERVACAO -> observacao.trim() != s.observacao.trim()
        CampoFeriado.ATIVO -> ativo != s.ativo
    }
}

/** Total de alterações não salvas (só na edição). */
val EditarFeriadoUiState.totalAlteracoes: Int
    get() = CampoFeriado.entries.count { alterado(it) }

/** Pode gravar: formulário válido. */
val EditarFeriadoUiState.podeSalvar: Boolean get() = isFormValid

private fun MonthDay.nomeDoMes(): String =
    month.getDisplayName(TextStyle.FULL, PT_BR).replaceFirstChar { it.uppercase() }

/** Rótulo da UF com o nome do estado ("SP - São Paulo"). */
internal fun rotuloUf(resources: Resources, uf: String): String =
    "$uf - ${resources.getStringArray(R.array.config_nomes_uf).getOrNull(SIGLAS_UF.indexOf(uf)) ?: ""}"

/** Valor SALVO do [campo] como o campo o exibe ("antes X"); nulo se não foi alterado. */
fun EditarFeriadoUiState.valorAnterior(resources: Resources, campo: CampoFeriado, locale: Locale = PT_BR): String? {
    if (!alterado(campo)) return null
    val s = salvo ?: return null
    return when (campo) {
        CampoFeriado.NOME -> s.nome.ifBlank { resources.getString(R.string.config_vazio) }
        CampoFeriado.TIPO -> resources.getString(s.tipo.rotuloRes())
        CampoFeriado.RECORRENCIA -> resources.getString(rotuloRecorrencia(s.recorrencia))
        CampoFeriado.DIA_MES -> s.diaMes?.let { resources.getString(R.string.config_dia_de_mes, it.dayOfMonth, it.nomeDoMes()) }
            ?: resources.getString(R.string.config_nao_definido)
        CampoFeriado.DATA -> s.dataEspecifica?.let { FormatoCampos.formatarData(it, locale) }
            ?: resources.getString(R.string.config_nao_definida)
        CampoFeriado.UF -> s.uf?.let { rotuloUf(resources, it) } ?: resources.getString(R.string.config_nao_definida)
        CampoFeriado.MUNICIPIO -> s.municipio?.takeIf { it.isNotBlank() } ?: resources.getString(R.string.config_vazio)
        CampoFeriado.ABRANGENCIA -> resources.getString(rotuloAbrangencia(s.abrangencia))
        CampoFeriado.EMPREGO -> s.emprego?.nome ?: resources.getString(R.string.config_nenhum_minusculo)
        CampoFeriado.OBSERVACAO -> s.observacao.ifBlank { resources.getString(R.string.config_vazio) }
        CampoFeriado.ATIVO -> resources.getString(if (s.ativo) R.string.config_ligado_minusculo else R.string.config_desligado_minusculo)
    }
}

/** [valorAnterior] no idioma dos campos da tela, para uso dentro da composição. */
@Composable
internal fun EditarFeriadoUiState.anterior(campo: CampoFeriado): String? =
    valorAnterior(LocalContext.current.resources, campo, localeDosCampos())

/** Descartar: volta tudo ao salvo e limpa os erros dos campos. */
fun EditarFeriadoUiState.descartado(): EditarFeriadoUiState {
    val s = salvo ?: return this
    return copy(
        nome = s.nome, tipo = s.tipo, recorrencia = s.recorrencia, abrangencia = s.abrangencia, diaMes = s.diaMes,
        dataEspecifica = s.dataEspecifica, uf = s.uf, municipio = s.municipio, empregoSelecionado = s.emprego,
        observacao = s.observacao, ativo = s.ativo,
        nomeError = null, dataError = null, ufError = null, municipioError = null, empregoError = null,
    )
}

@StringRes
internal fun rotuloRecorrencia(r: RecorrenciaFeriado): Int = when (r) {
    RecorrenciaFeriado.ANUAL -> R.string.config_anual_todo_ano
    RecorrenciaFeriado.UNICO -> R.string.config_data_unica
}

@StringRes
internal fun rotuloAbrangencia(a: AbrangenciaFeriado): Int = when (a) {
    AbrangenciaFeriado.GLOBAL -> R.string.config_todos_os_empregos
    AbrangenciaFeriado.EMPREGO_ESPECIFICO -> R.string.config_emprego_especifico
}

/** Siglas na mesma ordem de `R.array.config_nomes_uf`. */
private val SIGLAS_UF = listOf(
    "AC", "AL", "AP", "AM", "BA", "CE", "DF", "ES", "GO", "MA", "MT", "MS", "MG",
    "PA", "PB", "PR", "PE", "PI", "RJ", "RN", "RS", "RO", "RR", "SC", "SP", "SE", "TO"
)
