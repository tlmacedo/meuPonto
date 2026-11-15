package br.com.tlmacedo.meuponto.domain.model

import java.time.LocalDate
import java.time.LocalTime

/** Itens que o usuário escolhe enviar ao compartilhar o dia (lembrados entre envios). */
data class OpcoesCompartilhamentoDia(
    val horarios: Boolean = true,
    val trabalhado: Boolean = true,
    val saldoDia: Boolean = false,
    val bancoHoras: Boolean = false,
    val comprovantes: Boolean = false
)

/**
 * Um turno do dia. [saida] nula significa turno em andamento; [saidaNoDiaSeguinte] marca
 * o turno que cruza a meia-noite (exibido como "(+1)").
 */
data class TurnoCompartilhamento(
    val entrada: LocalTime,
    val saida: LocalTime?,
    val saidaNoDiaSeguinte: Boolean
)

/** Dados já resolvidos (mesmos valores exibidos no card) para montar o texto compartilhado. */
data class DadosCompartilhamentoDia(
    val nomeUsuario: String?,
    val nomeEmpresa: String?,
    val data: LocalDate,
    val turnos: List<TurnoCompartilhamento>,
    val descricaoAusencia: String?,
    val trabalhadoMinutos: Int,
    val saldoDiaMinutos: Int,
    val bancoHorasMinutos: Int
)
