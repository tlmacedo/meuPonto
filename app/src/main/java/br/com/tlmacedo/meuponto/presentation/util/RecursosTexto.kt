package br.com.tlmacedo.meuponto.presentation.util

import android.content.res.Resources
import androidx.annotation.ArrayRes

/** `string-array` como lista, para textos montados fora de composables (ex.: índice da busca). */
fun Resources.lista(@ArrayRes id: Int): List<String> = getStringArray(id).toList()
