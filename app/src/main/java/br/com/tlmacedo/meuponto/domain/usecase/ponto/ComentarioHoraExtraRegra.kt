package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.model.Ponto
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Regra única de "comentário obrigatório em hora extra" (Opções de Registro).
 *
 * CHM-20261118-0DBE60C2: a regra vivia duplicada em [RegistrarPontoUseCase] e no modal de
 * registro da Home. A cópia da Home divergia da do domínio (somava só os 4 primeiros pontos,
 * ignorava o acréscimo da jornada e exigia comentário também em pontos de entrada), então o
 * app pedia justificativa mesmo com a hora extra dentro do limite. Domínio e UI devem chamar
 * esta função, para nunca mais divergirem.
 */
object ComentarioHoraExtraRegra {

    /**
     * Informa se o novo ponto exige observação por hora extra acima do limite configurado.
     *
     * - A comparação é estritamente maior que o limite: com 20 min permitidos, exatamente
     *   20 min ainda dispensam justificativa.
     * - Só avalia quando o novo ponto fecha um par entrada/saída. Com quantidade ímpar de
     *   pontos o turno está em andamento e ainda não há jornada suficiente para decidir.
     * - [jornadaPrevistaMinutos] deve ser a jornada efetiva do dia (carga base + acréscimos).
     * - Usa a hora considerada (com tolerância) para respeitar ajustes já aplicados.
     */
    fun exigido(
        configuracaoObrigatoria: Boolean,
        limiteHoraExtraSemComentario: Int,
        jornadaPrevistaMinutos: Int,
        pontosNoDia: List<Ponto>,
        dataHoraNovoPonto: LocalDateTime,
        horaConsideradaNovoPonto: LocalTime,
        observacao: String?
    ): Boolean {
        if (!configuracaoObrigatoria) return false
        if (!observacao.isNullOrBlank()) return false

        val quantidadeAposRegistro = pontosNoDia.size + 1

        // Quantidade ímpar significa jornada/turno em andamento.
        if (quantidadeAposRegistro % 2 != 0) return false

        val minutosTrabalhados = minutosTrabalhadosComNovoPonto(
            pontosNoDia = pontosNoDia,
            dataHoraNovoPonto = dataHoraNovoPonto,
            horaConsideradaNovoPonto = horaConsideradaNovoPonto
        )

        val minutosHoraExtra = minutosTrabalhados - jornadaPrevistaMinutos
        return minutosHoraExtra > limiteHoraExtraSemComentario
    }

    /** Soma os pares entrada/saída (por hora considerada) incluindo o novo ponto. */
    private fun minutosTrabalhadosComNovoPonto(
        pontosNoDia: List<Ponto>,
        dataHoraNovoPonto: LocalDateTime,
        horaConsideradaNovoPonto: LocalTime
    ): Int {
        val dataHoraEfetivaNovoPonto =
            LocalDateTime.of(dataHoraNovoPonto.toLocalDate(), horaConsideradaNovoPonto)

        val pontosEfetivos = (pontosNoDia.map { it.dataHoraEfetiva } + dataHoraEfetivaNovoPonto)
            .sorted()

        var totalMinutos = 0L
        for (indice in pontosEfetivos.indices step 2) {
            val entrada = pontosEfetivos.getOrNull(indice)
            val saida = pontosEfetivos.getOrNull(indice + 1)
            if (entrada != null && saida != null && saida.isAfter(entrada)) {
                totalMinutos += Duration.between(entrada, saida).toMinutes()
            }
        }
        return totalMinutos.toInt()
    }
}
