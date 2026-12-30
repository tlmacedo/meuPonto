package br.com.tlmacedo.meuponto.core.texto.rotulos

import android.content.Context
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.core.texto.tabelas.TabelaTextosJornada
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio

/**
 * Textos da versão de jornada, já como frase, para a tela que só tem o [Context] (C-88, PR 3).
 *
 * O título e o período nascem em `VersaoJornada` com chave de `TextoJornada`, por isso basta a tabela de
 * jornada: a tela não depende de injeção e as capturas montam o composable direto.
 */
private fun TextoDominio.fraseDeJornada(context: Context): String =
    ResolvedorTextos(context, setOf(TabelaTextosJornada)).de(this)

/** Título da versão: "Versão N" ou "Versão N - descrição". */
fun VersaoJornada.tituloTexto(context: Context): String = textoTitulo.fraseDeJornada(context)

/** Período da versão: "início até fim" ou "início em diante". */
fun VersaoJornada.periodoTexto(context: Context): String = textoPeriodo.fraseDeJornada(context)
