// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/entity/ChamadoEntity.kt
package br.com.tlmacedo.meuponto.data.local.database.entity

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
    val categoria: String,
    val status: String = "ABERTO",
    val prioridade: String = "NORMAL",
    val empregoId: Long? = null,
    val usuarioId: Long? = null,
    val usuarioNome: String,
    val usuarioEmail: String,
    val resposta: String? = null,
    val anexos: String? = null,
    val avaliacaoNota: String? = null,
    val avaliacaoComentario: String? = null,
    val avaliadoEm: String? = null,
    val resolvidoEm: String? = null,
    val criadoEm: String,
    val atualizadoEm: String,
    /** Token HMAC-SHA256 gerado na criação do chamado. Incluído em todos os ZIPs trocados. */
    val tokenSync: String = "",
    /** Contador de respostas importadas com sucesso. Aumenta a cada importação válida. */
    val sequenciaSync: Int = 0,
    /** Versão mínima do app que contém a solução informada pela equipe técnica. */
    val solucaoDisponivelVersionName: String? = null,
    val solucaoDisponivelVersionCode: Int? = null,
    /** Preenchido quando o usuário já foi alertado que a solução está disponível no update atual. */
    val updateAlertadoEm: String? = null,
    /** UUID do chamado no backend, preenchido após o primeiro envio bem-sucedido. */
    val remoteId: String? = null,
    /** Código público atribuído pelo backend (pode diferir do identificador local). */
    val codigoPublico: String? = null,
    /** Estado de sincronização com o backend: LOCAL_ONLY, PENDING, SYNCED ou ERROR. */
    val syncStatus: String = "LOCAL_ONLY",
    /** Última sincronização bem-sucedida (upload ou evento aplicado). */
    val lastSyncedAt: String? = null,
    /** Data em que o Backend recebeu o chamado (recebido_em remoto, ISO). */
    val recebidoEmRemoto: String? = null,
    /** Última alteração relevante registrada no Backend (atualizado_em remoto, ISO). */
    val atualizadoEmRemoto: String? = null,
    /**
     * Análise/resolução técnica completa produzida pela equipe (JSON opaco do
     * backend). Armazenada para o chamado ficar íntegro no aparelho; sem UI.
     */
    val analiseTecnicaJson: String? = null,
    val analiseAtualizadaEmRemoto: String? = null,
    /**
     * Preenchido só quando uma reconciliação confirmou, via round-trip real ao
     * backend, que o diagnóstico e a contagem de anexos estão completos lá —
     * distinto de [lastSyncedAt], que só significa "a última chamada teve sucesso".
     */
    val verificadoCompletoEm: String? = null,
    val payloadCriacaoSyncJson: String? = null,
    val versaoIntegridade: Int? = null,
    val estadoIntegridade: String? = null,
    val hashPacoteMobile: String? = null,
    val hashDiagnostico: String? = null,
    val hashEstadoRemoto: String? = null,
    val sequenciaRemota: Long = 0L,
    val estadoVerificacaoIntegridade: String = "PENDENTE",
    val detalheVerificacaoIntegridade: String? = null,
    /**
     * Métricas de andamento calculadas pelo backend (CHM-20260721-15B78882),
     * guardadas como JSON opaco — mesmo padrão de [analiseTecnicaJson].
     */
    val metricasJson: String? = null,
)
