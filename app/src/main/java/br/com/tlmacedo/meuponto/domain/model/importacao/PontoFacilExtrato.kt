package br.com.tlmacedo.meuponto.domain.model.importacao

import java.time.LocalDate
import java.time.LocalTime

data class PontoFacilMetadados(
    val appVersao: String,
    val geradoEm: String,
    val periodoInicio: LocalDate?,
    val periodoFim: LocalDate?,
)

data class PontoFacilDia(
    val data: LocalDate,
    val batidas: List<PontoFacilBatida> = emptyList(),
    val eventoEspecial: EventoEspecialPF? = null,
    // Additional annotations on same day (e.g. Ajuste manual alongside a Feriado)
    val eventosAdicionais: List<EventoEspecialPF> = emptyList(),
)

data class PontoFacilBatida(
    val hora: LocalTime,
    val nsr: String?,
    val latitude: Double?,
    val longitude: Double?,
    val isEntrada: Boolean,
)

sealed class EventoEspecialPF {
    data class FeriadoOficial(val nome: String?) : EventoEspecialPF()
    data class FeriadoDiaPonte(val nome: String?) : EventoEspecialPF()
    data class FeriadoSemana(val nome: String?) : EventoEspecialPF()
    data class Ferias(val contaComoTrabalhado: Boolean = false) : EventoEspecialPF()
    data class FaltaSemAbono(val obs: String?) : EventoEspecialPF()
    data class FolgaCompensacao(val obs: String?) : EventoEspecialPF()
    data class DayOff(val obs: String?) : EventoEspecialPF()
    data class AjusteManual(val descricao: String, val duracaoMinutos: Int? = null) : EventoEspecialPF()
    object BancoZerado : EventoEspecialPF()
    data class Desconhecido(val textoOriginal: String, val duracaoMinutos: Int? = null) : EventoEspecialPF()
}

data class PontoFacilExtrato(
    val metadados: PontoFacilMetadados,
    val dias: List<PontoFacilDia>,
)
