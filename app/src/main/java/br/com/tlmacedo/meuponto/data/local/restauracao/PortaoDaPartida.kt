package br.com.tlmacedo.meuponto.data.local.restauracao

import androidx.annotation.VisibleForTesting

/** O que a partida decidiu sobre abrir os dados (C-122, spec §8). */
internal sealed interface EstadoDoPortao {
    data object Aberto : EstadoDoPortao
    data class Fechado(val motivo: MotivoDoPortao) : EstadoDoPortao
}

internal sealed interface MotivoDoPortao {
    /** Antes de [PortaoDaPartida.decidir]: uma ordem de partida inesperada falha para o lado seguro. */
    data object NaoDecidido : MotivoDoPortao

    /** O aparelho reiniciou e ainda não foi desbloqueado: os arquivos do app não estão acessíveis. Não é restauração parada. */
    data object AguardandoDesbloqueio : MotivoDoPortao

    data class RestauracaoParada(val parada: ResultadoDaPartida.Parada) : MotivoDoPortao
}

/**
 * Decidido em `MeuPontoApplication.attachBaseContext` e igual até o processo morrer: para tentar de novo, o processo
 * reinicia. Sem Hilt, porque existe antes dele. Fechado, ninguém abre o banco nem roda o código normal do app.
 */
internal object PortaoDaPartida {

    @Volatile
    var estado: EstadoDoPortao = EstadoDoPortao.Fechado(MotivoDoPortao.NaoDecidido)
        private set

    val aberto: Boolean get() = estado == EstadoDoPortao.Aberto

    fun decidir(resultado: ResultadoDaPartida) {
        estado = when (resultado) {
            // `preparando/` e `aplicado/` não são estados ativos: os dados no lugar oficial estão inteiros.
            ResultadoDaPartida.NadaAFazer, ResultadoDaPartida.Aplicada, ResultadoDaPartida.NaoConcluida -> EstadoDoPortao.Aberto
            is ResultadoDaPartida.Parada -> EstadoDoPortao.Fechado(MotivoDoPortao.RestauracaoParada(resultado))
        }
    }

    fun aguardarDesbloqueio() {
        estado = EstadoDoPortao.Fechado(MotivoDoPortao.AguardandoDesbloqueio)
    }

    @VisibleForTesting
    fun redefinir() {
        estado = EstadoDoPortao.Fechado(MotivoDoPortao.NaoDecidido)
    }
}
