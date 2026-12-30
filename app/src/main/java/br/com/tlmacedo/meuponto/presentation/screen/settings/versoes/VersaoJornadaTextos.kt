package br.com.tlmacedo.meuponto.presentation.screen.settings.versoes

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import br.com.tlmacedo.meuponto.core.texto.rotulos.periodoTexto
import br.com.tlmacedo.meuponto.core.texto.rotulos.tituloTexto
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada

/**
 * Título e período da versão para as telas deste pacote, no idioma do app (C-88, PR 3). O domínio devolve só a
 * chave (`VersaoJornada.textoTitulo` e `textoPeriodo`); a frase é resolvida aqui. Ficam neste arquivo, e não na
 * tela, porque `VersoesJornadaScreen.kt` está no teto de linhas.
 */
@Composable
internal fun VersaoJornada.titulo(): String = tituloTexto(LocalContext.current)

/** Período da versão: "início até fim" ou "início em diante". */
@Composable
internal fun VersaoJornada.periodoFormatado(): String = periodoTexto(LocalContext.current)
