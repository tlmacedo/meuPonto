package br.com.tlmacedo.meuponto.domain.model.dia

import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.Textos

/**
 * O que faz do dia um dia especial (C-88): vai para a coluna "Ocorrência" do CSV, o selo do PDF e a explicação do
 * saldo. Não é texto gravado.
 *
 * @property rotulo Tipo da ausência, por chave; quem mostra resolve no idioma do app. Nulo no feriado.
 * @property digitado O que a pessoa escreveu (observação da ausência) ou o nome do feriado: sai como está.
 */
data class DescricaoDiaEspecial(
    val rotulo: TextoDominio? = null,
    val digitado: String? = null
) {
    /** Frase pronta: "Rótulo - digitado", ou só a parte que existir. */
    fun resolver(textos: Textos): String =
        listOfNotNull(rotulo?.let(textos::de), digitado).joinToString(" - ")
}
