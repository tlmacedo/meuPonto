package br.com.tlmacedo.meuponto.domain.model.ferias

import br.com.tlmacedo.meuponto.domain.texto.TextoDominio

enum class CodigoValidacaoFerias {
    OK, INTERVALO_INVALIDO, SOBREPOSICAO, MAXIMO_PERIODOS, PERIODO_CURTO, FALTA_PERIODO_LONGO,
    EXCEDE_DIREITO, INICIO_PROXIMO_DESCANSO, VENDA_EXCEDE_LIMITE, VENDA_FORA_DO_PRAZO
}

/**
 * Resultado de uma validação das regras de férias; [bloqueia] = a UI deve impedir salvar.
 * [texto] é a frase do motivo, resolvida fora do domínio.
 */
data class ResultadoValidacaoFerias(
    val codigo: CodigoValidacaoFerias,
    val texto: TextoDominio? = null,
    val bloqueia: Boolean = codigo != CodigoValidacaoFerias.OK && codigo != CodigoValidacaoFerias.VENDA_FORA_DO_PRAZO
) {
    val valido: Boolean get() = codigo == CodigoValidacaoFerias.OK

    companion object {
        val Ok = ResultadoValidacaoFerias(CodigoValidacaoFerias.OK)
    }
}
