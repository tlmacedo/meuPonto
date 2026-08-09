// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/extensions/TipoAusenciaExtensions.kt
package br.com.tlmacedo.meuponto.domain.extensions

import br.com.tlmacedo.meuponto.domain.model.TipoJornadaDia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia

// ============================================================================
// CLASSIFICAÇÃO MACRO
// ============================================================================

val TipoAusencia?.isNormalOrTrue: Boolean
    get() = this == null

val TipoAusencia?.isFolgaOrFalse: Boolean
    get() = this?.isFolga == true

val TipoAusencia?.isDescansoOrFalse: Boolean
    get() = this?.isDescanso == true

val TipoAusencia?.isAusenciaOrFalse: Boolean
    get() = this?.isAusencia == true

// ============================================================================
// TIPOS ESPECÍFICOS
// ============================================================================

val TipoAusencia.isFerias: Boolean
    get() = this is TipoAusencia.Ferias

val TipoAusencia.isFeriado: Boolean
    get() = this is TipoAusencia.Feriado

val TipoAusencia.isFeriadoOficial: Boolean
    get() = this is TipoAusencia.Feriado.Oficial

val TipoAusencia.isDiaPonte: Boolean
    get() = this is TipoAusencia.Feriado.DiaPonte

val TipoAusencia.isFacultativo: Boolean
    get() = this is TipoAusencia.Feriado.Facultativo

val TipoAusencia.isAtestado: Boolean
    get() = this is TipoAusencia.Atestado

val TipoAusencia.isDeclaracao: Boolean
    get() = this is TipoAusencia.Declaracao

val TipoAusencia.isAbono: Boolean
    get() = this is TipoAusencia.Abono

val TipoAusencia.isDayOff: Boolean
    get() = this is TipoAusencia.DayOff

val TipoAusencia.isDiminuirBanco: Boolean
    get() = this is TipoAusencia.CompensacaoBanco

val TipoAusencia.isFaltaJustificada: Boolean
    get() = this is TipoAusencia.Falta.Justificada

val TipoAusencia.isFaltaInjustificada: Boolean
    get() = this is TipoAusencia.Falta.Injustificada

val TipoAusencia?.isFeriasOrFalse: Boolean
    get() = this?.isFerias == true

val TipoAusencia?.isFeriadoOrFalse: Boolean
    get() = this?.isFeriado == true

val TipoAusencia?.isAtestadoOrFalse: Boolean
    get() = this?.isAtestado == true

val TipoAusencia?.isDeclaracaoOrFalse: Boolean
    get() = this?.isDeclaracao == true

val TipoAusencia?.isAbonoOrFalse: Boolean
    get() = this?.isAbono == true

val TipoAusencia?.isDayOffOrFalse: Boolean
    get() = this?.isDayOff == true

val TipoAusencia?.isDiminuirBancoOrFalse: Boolean
    get() = this?.isDiminuirBanco == true

val TipoAusencia?.isFaltaJustificadaOrFalse: Boolean
    get() = this?.isFaltaJustificada == true

val TipoAusencia?.isFaltaInjustificadaOrFalse: Boolean
    get() = this?.isFaltaInjustificada == true

// ============================================================================
// REGRAS DERIVADAS
// ============================================================================

val TipoAusencia.isAbonado: Boolean
    get() = when {
        isFerias -> true
        isFeriado -> true
        isFolga -> true
        isDayOff -> true
        isFaltaJustificada -> true
        isAtestado -> true
        else -> false
    }

val TipoAusencia.isDebito: Boolean
    get() = when {
        isFaltaInjustificada -> true
        isDiminuirBanco -> true
        else -> false
    }

val TipoAusencia.isParcial: Boolean
    get() = isDeclaracao || isAbono

val TipoAusencia.isIntegral: Boolean
    get() = !isParcial

val TipoAusencia?.zeraJornadaOrFalse: Boolean
    get() = this?.zeraJornada == true

val TipoAusencia.bloqueiaPonto: Boolean
    get() = when {
        isFerias -> true
        isDayOff -> true
        else -> bloqueiaRegistroPonto
    }

val TipoAusencia?.bloqueiaPontoOrFalse: Boolean
    get() = this?.bloqueiaPonto == true

// ============================================================================
// PRIORIDADE PARA CALENDÁRIO / RESUMO DO DIA
// ============================================================================

val TipoAusencia.prioridade: Int
    get() = when (this) {
        TipoAusencia.Falta.Injustificada -> 100
        TipoAusencia.Falta.Justificada -> 90
        TipoAusencia.Atestado -> 80
        TipoAusencia.Declaracao -> 70
        /*
         * Abono mantém a mesma regra funcional da Declaração.
         * A prioridade precisa ser única porque o teste de domínio exige
         * ordenação determinística entre todos os tipos.
         */
        TipoAusencia.Abono -> 69
        TipoAusencia.DayOff -> 60
        TipoAusencia.CompensacaoBanco -> 50
        TipoAusencia.Treinamento -> 45
        TipoAusencia.Ferias -> 40
        TipoAusencia.Feriado.Oficial -> 30
        TipoAusencia.Feriado.DiaPonte -> 20
        TipoAusencia.Feriado.Facultativo -> 10
        TipoAusencia.Folga -> 5
    }

// ============================================================================
// CONVERSÃO PARA AUDITORIA / FOTO / JORNADA
// ============================================================================

fun TipoAusencia.toTipoJornadaDia(): TipoJornadaDia {
    return when (this) {
        TipoAusencia.Folga -> TipoJornadaDia.FOLGA

        TipoAusencia.Ferias -> TipoJornadaDia.FERIAS

        TipoAusencia.Feriado.Oficial,
        TipoAusencia.Feriado.DiaPonte -> TipoJornadaDia.FERIADO

        TipoAusencia.Feriado.Facultativo -> TipoJornadaDia.PONTO_FACULTATIVO

        TipoAusencia.Atestado -> TipoJornadaDia.LICENCA

        TipoAusencia.DayOff,
        TipoAusencia.Falta.Justificada,
        TipoAusencia.Declaracao,
        TipoAusencia.Abono -> TipoJornadaDia.COMPENSACAO

        TipoAusencia.Falta.Injustificada,
        TipoAusencia.CompensacaoBanco,
        TipoAusencia.Treinamento -> TipoJornadaDia.NORMAL
    }
}