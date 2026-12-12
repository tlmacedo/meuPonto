// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/saldo/ClassificarHorasDiaUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.saldo

import br.com.tlmacedo.meuponto.domain.model.HorasDiaClassificadas
import br.com.tlmacedo.meuponto.domain.model.ModoLimiteExcedente
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import javax.inject.Inject

/** Trecho trabalhado; pertence inteiro ao dia da entrada, mesmo se cruzar 00:00. */
data class TrechoTrabalhado(val inicio: LocalDateTime, val fim: LocalDateTime)

/**
 * Parâmetros da classificação.
 *
 * @property cargaMin jornada obrigatória do dia (ex.: 492)
 * @property limiteDiarioMin teto diário (ex.: 600)
 * @property modo GLOBAL (padrão de hoje) ou POR_CATEGORIA (hipótese não confirmada)
 * @property noturnoInicioMin início do período noturno em minutos do dia (22:00 = 1320)
 * @property noturnoFimMin fim do período noturno (05:00 = 300); a janela cruza a meia-noite
 * @property horaNoturnaSegundos duração da hora noturna (52min30s = 3150)
 */
data class ParametrosClassificacao(
    val cargaMin: Int,
    val limiteDiarioMin: Int,
    val modo: ModoLimiteExcedente,
    val noturnoInicioMin: Int = 1320,
    val noturnoFimMin: Int = 300,
    val horaNoturnaSegundos: Int = 3150
)

/**
 * Classifica as horas de um dia em normais, extras diurnas/noturnas, banco e retido.
 *
 * Origem: chamado CHM-20261130-3F748AF8 (spec 7.1). A regra "por categoria" é uma
 * hipótese NÃO confirmada; o padrão do sistema é GLOBAL. Função pura, sem repositório.
 *
 * Regras:
 * - minutos noturnos físicos são somados no dia e convertidos de uma vez:
 *   round(noturnoFisico * 3600 / horaNoturnaSegundos), arredondando meio para cima;
 * - a carga é consumida primeiro pelo diurno físico, depois pelo noturno convertido;
 * - GLOBAL: teto único sobre os minutos FÍSICOS (sem conversão noturna, como o app de hoje);
 *   o retido é atribuído ao diurno primeiro;
 * - POR_CATEGORIA: limite de cada categoria = max(0, teto - carga).
 */
class ClassificarHorasDiaUseCase @Inject constructor() {

    operator fun invoke(
        trechos: List<TrechoTrabalhado>,
        p: ParametrosClassificacao
    ): HorasDiaClassificadas {
        var diurnoFisico = 0
        var noturnoFisico = 0
        for (trecho in trechos) {
            // Fatia minuto a minuto: o corte noturno pode cair no meio do trecho.
            val total = ChronoUnit.MINUTES.between(trecho.inicio, trecho.fim).coerceAtLeast(0)
            val minutoInicial = trecho.inicio.hour * 60 + trecho.inicio.minute
            for (i in 0 until total.toInt()) {
                val m = (minutoInicial + i) % MINUTOS_DIA
                // Janela noturna cruza a meia-noite (inicio > fim).
                val noturno = if (p.noturnoInicioMin > p.noturnoFimMin) {
                    m >= p.noturnoInicioMin || m < p.noturnoFimMin
                } else {
                    m >= p.noturnoInicioMin && m < p.noturnoFimMin
                }
                if (noturno) noturnoFisico++ else diurnoFisico++
            }
        }

        // Meio para cima em aritmética inteira: floor(x + 0,5).
        val noturnoConvertido =
            ((noturnoFisico.toLong() * 3600 * 2 + p.horaNoturnaSegundos) /
                (2L * p.horaNoturnaSegundos)).toInt()
        val totalConvertido = diurnoFisico + noturnoConvertido

        // GLOBAL usa minutos FISICOS (sem conversao noturna), igual ao app de hoje;
        // a conversao noturna so vale em POR_CATEGORIA. Em GLOBAL, extraNoturnaConvertidaMin
        // carrega, portanto, os minutos noturnos fisicos excedentes.
        val global = p.modo == ModoLimiteExcedente.GLOBAL
        val noturnoEfetivo = if (global) noturnoFisico else noturnoConvertido
        val totalEfetivo = diurnoFisico + noturnoEfetivo

        val normais = minOf(totalEfetivo, p.cargaMin)
        val extraDiurna = maxOf(0, diurnoFisico - p.cargaMin)
        // Sobra da carga depois do diurno e consumida pelo noturno.
        val sobraCarga = maxOf(0, p.cargaMin - diurnoFisico)
        val extraNoturna = maxOf(0, noturnoEfetivo - sobraCarga)

        val bancoDiurno: Int
        val bancoNoturno: Int
        val retidoDiurno: Int
        val retidoNoturno: Int
        when (p.modo) {
            ModoLimiteExcedente.GLOBAL -> {
                val paraSaldo = minOf(totalEfetivo, p.limiteDiarioMin)
                val retido = totalEfetivo - paraSaldo
                retidoDiurno = minOf(retido, extraDiurna)
                retidoNoturno = retido - retidoDiurno
                bancoDiurno = extraDiurna - retidoDiurno
                bancoNoturno = extraNoturna - retidoNoturno
            }
            ModoLimiteExcedente.POR_CATEGORIA -> {
                val limite = maxOf(0, p.limiteDiarioMin - p.cargaMin)
                bancoDiurno = minOf(extraDiurna, limite)
                bancoNoturno = minOf(extraNoturna, limite)
                retidoDiurno = extraDiurna - bancoDiurno
                retidoNoturno = extraNoturna - bancoNoturno
            }
        }

        return HorasDiaClassificadas(
            trabalhadoFisicoMin = diurnoFisico + noturnoFisico,
            trabalhadoConvertidoMin = totalConvertido,
            noturnoFisicoMin = noturnoFisico,
            noturnoConvertidoMin = noturnoConvertido,
            normaisMin = normais,
            extraDiurnaMin = extraDiurna,
            extraNoturnaConvertidaMin = extraNoturna,
            bancoDiurnoMin = bancoDiurno,
            bancoNoturnoMin = bancoNoturno,
            retidoDiurnoMin = retidoDiurno,
            retidoNoturnoMin = retidoNoturno
        )
    }

    private companion object {
        const val MINUTOS_DIA = 1440
    }
}
