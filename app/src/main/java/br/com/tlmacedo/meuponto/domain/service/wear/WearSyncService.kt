package br.com.tlmacedo.meuponto.domain.service.wear

interface WearSyncService {
    suspend fun syncPontoStatus(
        data: String,
        trabalhado: String,
        saldoDia: String,
        saldoAtual: String,
        ultimoPonto: String?,
        ultimoTipo: String?,
        emExpediente: Boolean,
        precisaAbrirApp: Boolean = false,
        motivoBloqueio: String? = null
    )
}
