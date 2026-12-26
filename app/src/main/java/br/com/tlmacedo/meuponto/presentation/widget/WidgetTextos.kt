package br.com.tlmacedo.meuponto.presentation.widget

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.glance.LocalContext

/** Texto de recurso dentro de um widget Glance (o `stringResource` do Compose não funciona aqui). */
@Composable
internal fun textoWidget(@StringRes id: Int, vararg args: Any): String = LocalContext.current.getString(id, *args)
