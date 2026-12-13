package br.com.tlmacedo.meuponto.domain.model

/**
 * Faixas e padrões do divisor da hora mensal e dos adicionais (HE e noturno) usados só pela simulação de
 * pagamento (estimativa). Fonte única: a UI da versão de jornada, os casos de uso de criar/atualizar versão e
 * os padrões de [VersaoJornada] leem daqui, para a validação não divergir entre camadas.
 */
object LimitesSimulacao {
    const val DIVISOR_MIN = 1
    const val DIVISOR_MAX = 400
    const val PERCENTUAL_MIN = 0
    const val PERCENTUAL_MAX = 300

    const val DIVISOR_PADRAO = 200
    const val ADICIONAL_HORA_EXTRA_PADRAO = 50
    const val ADICIONAL_NOTURNO_PADRAO = 20

    val FAIXA_DIVISOR: IntRange = DIVISOR_MIN..DIVISOR_MAX
    val FAIXA_PERCENTUAL: IntRange = PERCENTUAL_MIN..PERCENTUAL_MAX

    /** Mensagem pt-BR da primeira violação encontrada, ou nulo se os três valores (quando informados) estão na faixa. */
    fun validar(divisor: Int?, adicionalHoraExtra: Int?, adicionalNoturno: Int?): String? = when {
        divisor != null && divisor !in FAIXA_DIVISOR ->
            "O divisor da hora mensal deve ficar entre $DIVISOR_MIN e $DIVISOR_MAX (recebido: $divisor)."
        adicionalHoraExtra != null && adicionalHoraExtra !in FAIXA_PERCENTUAL ->
            "O adicional de hora extra deve ficar entre $PERCENTUAL_MIN% e $PERCENTUAL_MAX% (recebido: $adicionalHoraExtra%)."
        adicionalNoturno != null && adicionalNoturno !in FAIXA_PERCENTUAL ->
            "O adicional noturno deve ficar entre $PERCENTUAL_MIN% e $PERCENTUAL_MAX% (recebido: $adicionalNoturno%)."
        else -> null
    }
}
