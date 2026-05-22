// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/entity/ChamadoEntity.kt
package br.com.tlmacedo.meuponto.data.local.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chamados")
data class ChamadoEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val identificador: String,
    val titulo: String,
    val descricao: String,
    val passosParaReproduzir: String? = null,
    val deviceInfo: String? = null,
    // Coluna mantida como "categoria" no banco para compatibilidade; representa TipoChamado
    @ColumnInfo(name = "categoria")
    val tipo: String = "SUPORTE",
    val status: String = "ABERTO",
    val prioridade: String = "P3_BACKLOG",
    val severidade: String? = null,
    val area: String? = null,
    val empregoId: Long? = null,
    val usuarioId: Long? = null,
    val usuarioNome: String,
    val usuarioEmail: String,
    val responsavelQA: String? = null,
    val responsavelDev: String? = null,
    val buildEncontrado: String? = null,
    val buildAlvo: String? = null,
    val resultadoAtual: String? = null,
    val resultadoEsperado: String? = null,
    val hipoteseInicial: String? = null,
    val causaRaiz: String? = null,
    val solucaoAplicada: String? = null,
    val criteriosAceite: String? = null,
    val versaoCorrigida: String? = null,
    val resposta: String? = null,
    val anexos: String? = null,
    val avaliacaoNota: String? = null,
    val avaliacaoComentario: String? = null,
    val avaliadoEm: String? = null,
    val resolvidoEm: String? = null,
    val criadoEm: String,
    val atualizadoEm: String
)
