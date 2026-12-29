package br.com.tlmacedo.meuponto.domain.model

import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import java.time.LocalDate

/**
 * Montagem única da chave de idempotência dos movimentos de conciliação.
 *
 * Formato: `empregoId|data|categoria|tipo|competencia:minutos` (competência ausente vira
 * `sem-competencia`). Ao reverter um movimento a chave é renomeada para `<chave>#rev<id>`, liberando a
 * mesma decisão para ser reaplicada; o SQL do DAO (`carimbarRevertidoLiberandoChave`) concatena
 * [SUFIXO_REVERTIDA] + id e [revertida] é o espelho em Kotlin (um teste confere os dois).
 *
 * Por isso uma chave de decisão NUNCA pode terminar em `#rev<n>` (colidiria com uma revertida) nem a
 * competência pode conter `|` (ambiguidade entre campos) ou `#rev`: [competenciaValida] rejeita ambos.
 */
object ChaveConciliacao {
    const val SUFIXO_REVERTIDA = "#rev"
    private const val SEM_COMPETENCIA = "sem-competencia"

    /** Competência é opcional; se vier, não pode conter `|` nem `#rev` (sem diferenciar maiúsculas). */
    fun competenciaValida(competencia: String?): Boolean =
        competencia == null || (!competencia.contains('|') && !competencia.contains(SUFIXO_REVERTIDA, ignoreCase = true))

    fun montar(
        empregoId: Long,
        data: LocalDate,
        categoria: CategoriaHora,
        tipo: TipoMovimentoConciliacao,
        competencia: String?,
        minutos: Int
    ): String {
        require(competenciaValida(competencia)) { textoTecnico("A competência não pode conter \"|\" nem \"#rev\".") }
        return "$empregoId|$data|$categoria|$tipo|${competencia ?: SEM_COMPETENCIA}:$minutos"
    }

    /** Chave que um movimento revertido passa a ter. */
    fun revertida(chave: String, id: Long): String = "$chave$SUFIXO_REVERTIDA$id"
}
