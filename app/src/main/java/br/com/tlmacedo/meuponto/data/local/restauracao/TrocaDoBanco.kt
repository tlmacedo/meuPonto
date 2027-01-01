package br.com.tlmacedo.meuponto.data.local.restauracao

import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.APLICANDO
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import java.io.File

/**
 * Auxiliares do banco na ordem em que saem do lugar oficial, sempre depois do principal (spec §7.3): `-wal` e `-journal`
 * antes de `-shm`, porque têm dados e o `-shm` o SQLite refaz.
 */
internal val AUXILIARES_NA_ORDEM = listOf("-wal", "-journal", "-shm")

/** Deduzida do disco, nunca gravada (spec §7.3). */
internal sealed interface EtapaDoBanco {
    /** B0: nada saiu. */
    data object Intacto : EtapaDoBanco

    /** B1: o principal já saiu e há auxiliar antigo no lugar oficial. É esperado, não defeito. [proximo]: o sufixo a mover. */
    data class Saindo(val proximo: String) : EtapaDoBanco

    /** B2: o conjunto antigo está inteiro em `antigo/banco/`, e o lugar oficial está limpo. */
    data object Vazio : EtapaDoBanco

    /** B3: o novo está no lugar e confere. */
    data object Trocado : EtapaDoBanco

    /** Todo o resto: Parada, nada é movido. */
    data class ForaDaSequencia(val detalhe: String) : EtapaDoBanco
}

private fun noPacote(pastas: PastasRestauracao) = File(pastas.novo(APLICANDO), "${ItemRestaurado.BANCO.pasta}/${pastas.banco.name}")
private fun guardado(pastas: PastasRestauracao, sufixo: String = "") =
    File(pastas.antigo(APLICANDO), "${ItemRestaurado.BANCO.pasta}/${pastas.banco.name}$sufixo")
private fun oficial(pastas: PastasRestauracao, sufixo: String = "") = File(pastas.banco.path + sufixo)

/**
 * Lê em que ponto da troca o banco está. [confere] diz se o banco do lugar oficial é o da lista; só é chamada quando o
 * novo já saiu do pacote, porque lê o arquivo inteiro.
 */
internal fun lerEtapaDoBanco(pastas: PastasRestauracao, confere: () -> Boolean): EtapaDoBanco {
    val novo = existe(noPacote(pastas))
    val noLugar = existe(oficial(pastas))
    val antigo = existe(guardado(pastas))
    val auxiliaresNoLugar = AUXILIARES_NA_ORDEM.filter { existe(oficial(pastas, it)) }
    val auxiliaresGuardados = AUXILIARES_NA_ORDEM.filter { existe(guardado(pastas, it)) }
    fun fora() = EtapaDoBanco.ForaDaSequencia(
        textoTecnico(
            "banco: novo=$novo oficial=$noLugar antigo=$antigo auxiliares oficiais=$auxiliaresNoLugar antigos=$auxiliaresGuardados"
        )
    )
    return when {
        novo && noLugar && !antigo -> if (auxiliaresGuardados.isEmpty()) EtapaDoBanco.Intacto else fora()

        novo && !noLugar && antigo -> {
            val proximo = auxiliaresNoLugar.firstOrNull() ?: return EtapaDoBanco.Vazio
            // Os guardados têm de vir todos antes, na ordem; o mesmo auxiliar nos dois lugares também cai aqui.
            val emOrdem = auxiliaresGuardados.all { AUXILIARES_NA_ORDEM.indexOf(it) < AUXILIARES_NA_ORDEM.indexOf(proximo) }
            if (emOrdem) EtapaDoBanco.Saindo(proximo) else fora()
        }

        !novo && noLugar && antigo && auxiliaresNoLugar.isEmpty() ->
            if (confere()) EtapaDoBanco.Trocado
            else EtapaDoBanco.ForaDaSequencia(textoTecnico("banco: o que está no lugar oficial não confere com a lista"))

        else -> fora()
    }
}

/** A única renomeação que a [etapa] permite, ou nula se o banco já está trocado. */
internal fun renomeacaoDoBanco(pastas: PastasRestauracao, etapa: EtapaDoBanco): Renomeacao? = when (etapa) {
    EtapaDoBanco.Intacto -> Renomeacao(oficial(pastas), guardado(pastas))
    is EtapaDoBanco.Saindo -> Renomeacao(oficial(pastas, etapa.proximo), guardado(pastas, etapa.proximo))
    EtapaDoBanco.Vazio -> Renomeacao(noPacote(pastas), oficial(pastas))
    EtapaDoBanco.Trocado, is EtapaDoBanco.ForaDaSequencia -> null
}

/** Tamanho primeiro, que é barato; depois o SHA-256. Vale só até alguém abrir o banco, que muda os bytes dele. */
internal fun bancoConfere(banco: File, esperado: BancoDaLista): Boolean =
    tamanhoDoArquivo(banco) == esperado.tamanho && sha256Hex(banco) == esperado.sha256
