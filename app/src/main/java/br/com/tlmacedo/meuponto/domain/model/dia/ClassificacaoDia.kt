// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/model/dia/ClassificacaoDia.kt
package br.com.tlmacedo.meuponto.domain.model.dia

/** Classificação do dia. O rótulo fica em `RotulosSituacaoDia` (`rotuloRes()`), fora do domínio (C-88). */
enum class ClassificacaoDia {
    NORMAL,
    FOLGA,
    DESCANSO,
    AUSENCIA
}
