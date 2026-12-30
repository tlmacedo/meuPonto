package br.com.tlmacedo.meuponto.domain.usecase.pendencias

import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.texto

/*
 * Detalhes de uma pendência do dia (C-88): cada função monta a chave com os números na ordem da frase.
 * Os minutos entram inteiros e saem divididos em horas e minutos, como a frase sempre mostrou.
 */

/** "Turno de 7h 5min | Máximo: 6h 0min". */
internal fun detalheTurnoExcedido(turnoMinutos: Int, maximoMinutos: Int): TextoDominio =
    TextoPendencias.DETALHE_TURNO_EXCEDIDO.texto(turnoMinutos / 60, turnoMinutos % 60, maximoMinutos / 60, maximoMinutos % 60)

/** "Total: 12h 0min | Máximo: 10h 0min". */
internal fun detalheJornadaExcedida(totalMinutos: Int, maximoMinutos: Int): TextoDominio =
    TextoPendencias.DETALHE_JORNADA_EXCEDIDA.texto(totalMinutos / 60, totalMinutos % 60, maximoMinutos / 60, maximoMinutos % 60)

/** [base] seguido de " | Excedente não contabilizado no banco de horas: 2h 0min (a pagar em folha)". */
internal fun detalheExcedenteNaoContabilizado(base: TextoDominio, excedenteMinutos: Int): TextoDominio =
    TextoPendencias.DETALHE_EXCEDENTE_NAO_CONTABILIZADO.texto(base, excedenteMinutos / 60, excedenteMinutos % 60)

/** "Intervalo de 9h 30min entre dias | Mínimo: 11h 0min". */
internal fun detalheDescansoEntreDias(descansoMinutos: Long, minimoMinutos: Int): TextoDominio =
    TextoPendencias.DETALHE_DESCANSO_ENTRE_DIAS.texto(
        descansoMinutos / 60, descansoMinutos % 60, minimoMinutos / 60, minimoMinutos % 60
    )

/** "350m do local". */
internal fun detalheDistanciaDoLocal(metros: Int): TextoDominio = TextoPendencias.DETALHE_DISTANCIA_DO_LOCAL.texto(metros)

/** "Realizado: 50min | Mínimo: 60min". */
internal fun detalheIntervaloRealizado(realizadoMinutos: Int, minimoMinutos: Int): TextoDominio =
    TextoPendencias.DETALHE_INTERVALO_REALIZADO.texto(realizadoMinutos, minimoMinutos)
