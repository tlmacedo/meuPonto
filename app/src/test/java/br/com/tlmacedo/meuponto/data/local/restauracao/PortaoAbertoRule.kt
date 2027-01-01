package br.com.tlmacedo.meuponto.data.local.restauracao

import org.junit.rules.ExternalResource

/**
 * Abre o portão para o teste que monta o banco do app por `DatabaseModule` sem a `MeuPontoApplication`, que é quem o abre
 * na partida. Fecha no fim: o estado é do processo, e o processo dos testes é um só.
 */
class PortaoAbertoRule : ExternalResource() {
    override fun before() = PortaoDaPartida.decidir(ResultadoDaPartida.NadaAFazer)
    override fun after() = PortaoDaPartida.redefinir()
}
