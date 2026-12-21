package br.com.tlmacedo.meuponto.presentation.screen.home

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

/**
 * Garante a permissão de câmera para a câmera própria (usada no anexo de imagem de ausências).
 *
 * Ela não pede permissão sozinha: antes era concedida de carona no fluxo do Registrar ponto, que agora
 * só usa o scanner de documentos e a galeria. Devolve se a permissão já está concedida; quando [precisa]
 * é verdadeiro e falta a permissão, pede ao usuário e chama [aoNegar] se ele recusar.
 */
@Composable
internal fun rememberPermissaoCameraPropria(precisa: Boolean, aoNegar: () -> Unit): Boolean {
    val contexto = LocalContext.current
    var concedida by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(contexto, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val pedir = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        concedida = ok
        if (!ok) aoNegar()
    }
    LaunchedEffect(precisa, concedida) {
        if (precisa && !concedida) pedir.launch(Manifest.permission.CAMERA)
    }
    return concedida
}
