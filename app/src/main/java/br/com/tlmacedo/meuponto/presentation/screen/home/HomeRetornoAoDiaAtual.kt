// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeRetornoAoDiaAtual.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import java.time.LocalDate

/**
 * Regra do chamado CHM-20261113-B0A07551: ao voltar do segundo plano a Home deve exibir o dia atual.
 *
 * O [HomeViewModel] sobrevive enquanto o processo estiver vivo e guarda `dataSelecionada` desde a
 * criação; sem esta regra, quem navegou para "ontem" e reabriu o app via recentes continuava nele.
 */
internal object HomeRetornoAoDiaAtual {

    /**
     * Tempo mínimo fora de vista para considerar uma "reabertura". Abaixo disso (câmera de
     * comprovante, seletor de arquivos, troca rápida de app) o usuário mantém o dia que editava.
     */
    const val LIMITE_SEGUNDO_PLANO_MS: Long = 2 * 60 * 1000L

    /**
     * Decide se a Home deve voltar para [hoje].
     *
     * @param ultimaSelecaoMs momento da última seleção explícita de data (-1 se nunca houve).
     * @param instanteSaidaMs momento em que o app saiu de vista, ou null se não houve saída
     *   (início a frio ou navegação interna entre telas): nesse caso nunca reseta.
     */
    fun deveVoltarParaHoje(
        dataSelecionada: LocalDate,
        hoje: LocalDate,
        instanteSaidaMs: Long?,
        agoraMs: Long,
        ultimaSelecaoMs: Long = -1L,
        limiteMs: Long = LIMITE_SEGUNDO_PLANO_MS
    ): Boolean {
        if (instanteSaidaMs == null || dataSelecionada == hoje) return false
        // Data escolhida depois da saída (ex.: toque num dia do Histórico, deep link) tem prioridade:
        // a marca é antiga e não deve desfazer uma seleção explícita.
        if (ultimaSelecaoMs >= instanteSaidaMs) return false
        return agoraMs - instanteSaidaMs >= limiteMs
    }
}

/**
 * Marca, em nível de processo, quando a [br.com.tlmacedo.meuponto.presentation.MainActivity] saiu
 * de vista. Fica fora do ViewModel porque a Home pode nem estar composta quando o app é
 * enviado ao segundo plano (ex.: usuário em outra tela); a verificação só ocorre ao voltar à Home.
 * O valor é consumido uma única vez, para a navegação interna não repetir o reset.
 */
internal object HomeMarcadorSegundoPlano {
    @Volatile
    private var instanteSaidaMs: Long? = null

    fun registrarSaida(agoraMs: Long = System.currentTimeMillis()) {
        instanteSaidaMs = agoraMs
    }

    fun consumirSaida(): Long? {
        val valor = instanteSaidaMs
        instanteSaidaMs = null
        return valor
    }
}
