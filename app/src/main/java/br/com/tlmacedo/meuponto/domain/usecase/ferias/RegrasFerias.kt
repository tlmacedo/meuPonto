package br.com.tlmacedo.meuponto.domain.usecase.ferias

import br.com.tlmacedo.meuponto.domain.model.ferias.CodigoValidacaoFerias.*
import br.com.tlmacedo.meuponto.domain.model.ferias.FRACAO_MAXIMA_ABONO
import br.com.tlmacedo.meuponto.domain.model.ferias.IntervaloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.ResultadoValidacaoFerias
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import java.time.LocalDate

/** Regras de férias da CLT (arts. 130, 134 e 143), puras e sem Android. Estimativa informativa. */
object RegrasFerias {
    const val MAX_PERIODOS = 3
    const val MIN_PERIODO_LONGO = 14
    const val MIN_PERIODO_CURTO = 5
    const val PRAZO_PEDIDO_VENDA_DIAS = 15L

    /** Art. 130: dias de direito conforme as faltas injustificadas no período aquisitivo. */
    fun diasDeDireito(faltasInjustificadas: Int): Int = when {
        faltasInjustificadas <= 5 -> 30
        faltasInjustificadas <= 14 -> 24
        faltasInjustificadas <= 23 -> 18
        faltasInjustificadas <= 32 -> 12
        else -> 0
    }

    /** Art. 143: até 1/3 dos dias de direito. */
    fun limiteAbono(diasDeDireito: Int): Int = diasDeDireito / FRACAO_MAXIMA_ABONO

    /**
     * Art. 134 §1º. O total a gozar é `diasDeDireito - diasVendidos`. Aceita registros parciais:
     * é válido enquanto ainda existir uma forma de completar o restante respeitando as regras.
     */
    fun validarFracionamento(
        periodos: List<IntervaloFerias>,
        diasDeDireito: Int,
        diasVendidos: Int
    ): ResultadoValidacaoFerias {
        if (periodos.isEmpty()) return ResultadoValidacaoFerias.Ok
        if (periodos.any { it.fim.isBefore(it.inicio) }) {
            return erro(INTERVALO_INVALIDO, TextoFerias.INTERVALO_INVALIDO.texto())
        }
        val ordenados = periodos.sortedBy { it.inicio }
        if (ordenados.zipWithNext().any { (a, b) -> !b.inicio.isAfter(a.fim) }) {
            return erro(SOBREPOSICAO, TextoFerias.PERIODOS_SOBREPOSTOS.texto())
        }
        if (periodos.size > MAX_PERIODOS) {
            return erro(MAXIMO_PERIODOS, TextoFerias.MAXIMO_PERIODOS.texto(MAX_PERIODOS))
        }
        val gozados = periodos.sumOf { it.dias }
        if (gozados + diasVendidos > diasDeDireito) {
            return erro(EXCEDE_DIREITO, TextoFerias.EXCEDE_DIREITO.texto(gozados, diasVendidos, diasDeDireito))
        }
        val total = diasDeDireito - diasVendidos
        val restante = total - gozados
        val dias = periodos.map { it.dias }
        val maiorExistente = dias.max()

        if (restante == 0) {
            if (periodos.size >= 2) {
                if (dias.any { it < MIN_PERIODO_CURTO }) return erro(PERIODO_CURTO, TextoFerias.PERIODO_CURTO.texto(MIN_PERIODO_CURTO))
                if (maiorExistente < MIN_PERIODO_LONGO) return erro(FALTA_PERIODO_LONGO, TextoFerias.FALTA_PERIODO_LONGO.texto(MIN_PERIODO_LONGO))
            }
            return ResultadoValidacaoFerias.Ok
        }

        // Restam dias: precisa existir uma forma de completar o restante respeitando as regras.
        val n = periodos.size
        if (dias.any { it < MIN_PERIODO_CURTO }) {
            return erro(PERIODO_CURTO, TextoFerias.PERIODO_CURTO.texto(MIN_PERIODO_CURTO))
        }
        // Caminho 1 (k = 0): os dias restantes somam-se a um período já existente de 14 ou mais.
        // Caminho 2 (k >= 1): completa com k períodos novos (n + k <= 3); um deles tem 14 ou mais e os demais 5 ou mais.
        val viavel = maiorExistente >= MIN_PERIODO_LONGO ||
            (1..(MAX_PERIODOS - n)).any { k ->
                restante >= MIN_PERIODO_CURTO * k && restante - MIN_PERIODO_CURTO * (k - 1) >= MIN_PERIODO_LONGO
            }
        return if (viavel) ResultadoValidacaoFerias.Ok
        else erro(FALTA_PERIODO_LONGO, TextoFerias.NAO_COMPLETA_RESTANTE.texto(total, MIN_PERIODO_LONGO, MAX_PERIODOS))
    }

    /** Art. 134 §3º: o início não pode cair nos 2 dias que antecedem feriado ou descanso semanal. */
    fun validarInicio(inicio: LocalDate, ehDescansoOuFeriado: (LocalDate) -> Boolean): ResultadoValidacaoFerias =
        if ((1L..2L).any { ehDescansoOuFeriado(inicio.plusDays(it)) }) {
            erro(INICIO_PROXIMO_DESCANSO, TextoFerias.INICIO_PROXIMO_DESCANSO.texto())
        } else ResultadoValidacaoFerias.Ok

    /** Art. 143: venda de até 1/3; o pedido deve ser feito até 15 dias antes do fim do período aquisitivo. */
    fun validarVenda(
        diasVendidos: Int,
        diasDeDireito: Int,
        solicitadaEm: LocalDate?,
        fimAquisitivo: LocalDate
    ): ResultadoValidacaoFerias {
        val limite = limiteAbono(diasDeDireito)
        if (diasVendidos < 0 || diasVendidos > limite) {
            return erro(VENDA_EXCEDE_LIMITE, TextoFerias.VENDA_EXCEDE_LIMITE.texto(limite, diasDeDireito))
        }
        if (solicitadaEm != null && solicitadaEm.isAfter(fimAquisitivo.minusDays(PRAZO_PEDIDO_VENDA_DIAS))) {
            return ResultadoValidacaoFerias(
                VENDA_FORA_DO_PRAZO,
                TextoFerias.VENDA_FORA_DO_PRAZO.texto(PRAZO_PEDIDO_VENDA_DIAS),
                bloqueia = false
            )
        }
        return ResultadoValidacaoFerias.Ok
    }

    private fun erro(codigo: br.com.tlmacedo.meuponto.domain.model.ferias.CodigoValidacaoFerias, texto: TextoDominio) =
        ResultadoValidacaoFerias(codigo, texto)
}
