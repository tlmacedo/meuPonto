package br.com.tlmacedo.meuponto.core.texto.rotulos

import androidx.annotation.StringRes
import br.com.tlmacedo.meuponto.domain.model.FotoComprovante
import br.com.tlmacedo.meuponto.domain.model.TipoPonto

/**
 * Rótulo do tipo de ponto do comprovante (entrada ou saída), no idioma do app (C-88). É o mesmo rótulo de
 * [TipoPonto]: não há recurso próprio. `FotoComprovante.tipoPontoDescricao` continua em português fixo, só para
 * a descrição EXIF gravada no arquivo.
 */
@StringRes
fun FotoComprovante.tipoPontoRotuloRes(): Int =
    (if (isEntrada) TipoPonto.ENTRADA else TipoPonto.SAIDA).rotuloRes()
