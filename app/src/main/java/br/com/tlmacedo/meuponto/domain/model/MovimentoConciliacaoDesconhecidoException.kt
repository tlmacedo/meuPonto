package br.com.tlmacedo.meuponto.domain.model

/**
 * Há movimento de conciliação com categoria ou tipo que esta versão do app não conhece (por exemplo,
 * restaurado de um backup de versão futura). Nos caminhos que decidem pendente e idempotência ignorá-lo
 * poderia gerar conciliação duplicada ou acima do pendente; por isso eles falham com esta exceção, cuja
 * mensagem já é voltada ao usuário.
 */
class MovimentoConciliacaoDesconhecidoException(
    mensagem: String = MENSAGEM_PADRAO
) : IllegalStateException(mensagem) {
    companion object {
        const val MENSAGEM_PADRAO =
            "Há movimentos de conciliação desta data criados por uma versão mais nova do app; atualize o app antes de conciliar."
        const val MENSAGEM_REVERSAO =
            "Este movimento de conciliação foi criado por uma versão mais nova do app; atualize o app antes de revertê-lo."
    }
}
