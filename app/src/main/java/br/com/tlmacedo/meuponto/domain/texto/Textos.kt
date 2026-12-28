package br.com.tlmacedo.meuponto.domain.texto

import javax.inject.Qualifier

/** Resolve a frase de uma chave. Sem qualificador: no idioma do app. Para quem monta documento no domínio. */
interface Textos {
    fun de(texto: TextoDominio): String

    /** FalhaDominio: a frase dela. Outra exceção: a mensagem crua, ou nulo. */
    fun deFalha(erro: Throwable): String?
}

/** Ponte temporária: `Textos` em pt-BR fixo, só para compor registro gravado. Sai no plano dos gravados. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class PtBrFixo
