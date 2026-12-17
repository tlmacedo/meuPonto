package br.com.tlmacedo.meuponto.presentation.navigation

/**
 * C-77: ordem das abas visitadas. A troca de aba não empilha telas (ver [navegarParaAba]), então
 * o voltar na raiz de uma aba consulta esta lista. Sem repetidos, para nunca ficar em ciclo, e
 * zerada na Início, onde o voltar passa a ser a saída do app.
 */
internal data class HistoricoDeAbas(val abas: List<String> = emptyList()) {

    fun trocar(atual: String, destino: String): HistoricoDeAbas =
        if (destino == MeuPontoDestinations.HOME_BASE) HistoricoDeAbas()
        else HistoricoDeAbas(abas.filter { it != atual && it != destino } + atual)

    fun anterior(): String = abas.lastOrNull() ?: MeuPontoDestinations.HOME_BASE

    fun aposVoltar(): HistoricoDeAbas = HistoricoDeAbas(abas.dropLast(1))
}
