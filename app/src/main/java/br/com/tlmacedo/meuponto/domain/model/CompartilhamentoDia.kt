package br.com.tlmacedo.meuponto.domain.model

import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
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
    val saidaNoDiaSeguinte: Boolean,
    /** Pausa REAL antes deste turno (ex.: almoço), em minutos; nula no primeiro turno. */
    val pausaAntesRealMinutos: Int? = null,
    /** Pausa considerada após a tolerância; igual à real quando não houve ajuste. */
    val pausaAntesConsideradaMinutos: Int? = null
)

/** Dados já resolvidos (mesmos valores exibidos no card) para montar o texto compartilhado. */
data class DadosCompartilhamentoDia(
    val nomeUsuario: String?,
    val nomeEmpresa: String?,
    val data: LocalDate,
    val turnos: List<TurnoCompartilhamento>,
    /** Tipo de ausência do dia, por chave (C-88): quem gera o texto resolve no idioma do app. */
    val descricaoAusencia: TextoDominio?,
    val trabalhadoMinutos: Int,
    val saldoDiaMinutos: Int,
    val bancoHorasMinutos: Int,
    /** Tempo abonado no dia (abono/declaração); 0 quando não houve. */
    val abonadoMinutos: Int = 0
)
