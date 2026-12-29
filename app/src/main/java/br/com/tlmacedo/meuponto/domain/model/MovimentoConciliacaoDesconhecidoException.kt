package br.com.tlmacedo.meuponto.domain.model

import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.paraLog
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.TextoConciliacao

/**
 * Há movimento de conciliação com categoria ou tipo que esta versão do app não conhece (por exemplo,
 * restaurado de um backup de versão futura). Nos caminhos que decidem pendente e idempotência ignorá-lo
 * poderia gerar conciliação duplicada ou acima do pendente; por isso eles falham com esta exceção.
 *
 * A mensagem da exceção é só para log. A frase para a pessoa é [texto]; quem devolve a falha para a tela
 * usa [comoFalha] (ou [comoFalhaDeReversao]), que mantém esta exceção como causa.
 */
class MovimentoConciliacaoDesconhecidoException : IllegalStateException(TEXTO.paraLog()) {

    /** Frase para a pessoa: há movimentos da data criados por uma versão mais nova do app. */
    val texto: TextoDominio get() = TEXTO

    /** Falha com a frase de [texto] e esta exceção como causa. */
    fun comoFalha(): FalhaDominio = FalhaDominio(texto, this)

    /** Falha com a frase da reversão (o movimento a reverter é de versão mais nova) e esta exceção como causa. */
    fun comoFalhaDeReversao(): FalhaDominio =
        FalhaDominio(TextoConciliacao.MOVIMENTO_DE_VERSAO_NOVA_REVERSAO.texto(), this)

    private companion object {
        val TEXTO: TextoDominio = TextoConciliacao.MOVIMENTO_DE_VERSAO_NOVA.texto()
    }
}

/** Há movimento de versão mais nova nesta falha ou em alguma causa dela (a tela pede para atualizar o app). */
fun Throwable.vemDeMovimentoDesconhecido(): Boolean =
    generateSequence(this) { it.cause }.take(8).any { it is MovimentoConciliacaoDesconhecidoException }
