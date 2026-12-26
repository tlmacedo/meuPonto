package br.com.tlmacedo.meuponto.presentation.screen.history

import android.content.res.Resources
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado

/** Categoria visual da célula do dia no Histórico (precedência: Feriado > Férias > Falta). */
enum class CategoriaDia { FERIADO, FERIAS, FALTA }

/**
 * Escala de fonte acima da qual a linha do banco de horas some da célula, igual para todas as células.
 * A célula limita a escala interna a 1.15 e a linha do banco (8sp) comporta o pior caso "(-12h05)" nessa
 * escala a 360dp (conferido nas capturas calendario_telefone e calendario_fonte1_3); por isso o limite é 1.3.
 */
const val FONT_SCALE_ESCONDE_BANCO = 1.3f

/**
 * Define a categoria do dia. Feriado = [InfoDiaHistorico.temFeriado] ou ausência do tipo
 * [TipoAusencia.Feriado]; férias = [TipoAusencia.Ferias]; falta = justificada ou injustificada.
 * Retorna `null` quando o dia não pertence a nenhuma categoria (inclusive atestado).
 */
fun categoriaDoDia(info: InfoDiaHistorico?): CategoriaDia? {
    if (info == null) return null
    val tipos = info.ausencias.map { it.tipo } + listOfNotNull(info.ausenciaPrincipal?.tipo)
    return when {
        info.temFeriado || tipos.any { it is TipoAusencia.Feriado } -> CategoriaDia.FERIADO
        tipos.any { it is TipoAusencia.Ferias } -> CategoriaDia.FERIAS
        tipos.any { it is TipoAusencia.Falta } -> CategoriaDia.FALTA
        else -> null
    }
}

/** Sigla curta do tipo de feriado para a célula; `null` vira "Feriado". */
fun siglaDoFeriado(res: Resources, tipo: TipoFeriado?): String = res.getString(
    when (tipo) {
        TipoFeriado.NACIONAL -> R.string.historico_sigla_nacional
        TipoFeriado.ESTADUAL -> R.string.historico_sigla_estadual
        TipoFeriado.MUNICIPAL -> R.string.historico_sigla_municipal
        TipoFeriado.FACULTATIVO -> R.string.historico_sigla_facultativo
        TipoFeriado.PONTE -> R.string.historico_sigla_ponte
        null -> R.string.historico_feriado
    }
)

/** Estado da linha do banco de horas dentro da célula do dia. */
sealed interface LinhaBanco {
    /** Linha não exibida. */
    object Oculta : LinhaBanco

    /** Dia com pontos, mas sem saldo acumulado calculado. */
    object Indisponivel : LinhaBanco

    /** Saldo acumulado do banco, em minutos, ao fim do dia. */
    data class Valor(val minutos: Int) : LinhaBanco
}

/**
 * Decide a linha do banco: oculta sem info/pontos, com banco desabilitado ou com fonte acima de
 * [FONT_SCALE_ESCONDE_BANCO]; indisponível quando o acumulado é `null`; senão o valor.
 */
fun linhaBancoDoDia(
    info: InfoDiaHistorico?,
    bancoHabilitado: Boolean,
    acumuladoMinutos: Int?,
    fontScale: Float
): LinhaBanco = when {
    info == null || info.pontos.isEmpty() -> LinhaBanco.Oculta
    !bancoHabilitado -> LinhaBanco.Oculta
    fontScale > FONT_SCALE_ESCONDE_BANCO -> LinhaBanco.Oculta
    acumuladoMinutos == null -> LinhaBanco.Indisponivel
    else -> LinhaBanco.Valor(acumuladoMinutos)
}
