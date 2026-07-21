// path: app/src/main/java/br/com/tlmacedo/meuponto/presentation/widget/WidgetBackgroundBitmap.kt
package br.com.tlmacedo.meuponto.presentation.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.ui.unit.Dp

private const val BITMAP_DENSITY = 3f
private const val BITMAP_MAX_DIMENSION_PX = 800

/**
 * Desenha um degradê vertical real em um [Bitmap], já que o Glance não
 * suporta brush/gradiente nativo em `.background(...)` (só `ColorProvider` de
 * cor sólida, por ser renderizado via RemoteViews). O bitmap é exibido como
 * uma `Image` de fundo no lugar do `.background(...)` quando o modo de fundo
 * do widget é "gradiente".
 */
fun gerarBitmapGradiente(larguraDp: Dp, alturaDp: Dp, corInicio: Int, corFim: Int): Bitmap {
    val larguraPx = (larguraDp.value * BITMAP_DENSITY).toInt().coerceIn(1, BITMAP_MAX_DIMENSION_PX)
    val alturaPx = (alturaDp.value * BITMAP_DENSITY).toInt().coerceIn(1, BITMAP_MAX_DIMENSION_PX)

    val bitmap = Bitmap.createBitmap(larguraPx, alturaPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint().apply {
        isAntiAlias = true
        shader = LinearGradient(
            0f, 0f, 0f, alturaPx.toFloat(),
            corInicio, corFim,
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, larguraPx.toFloat(), alturaPx.toFloat(), paint)
    return bitmap
}
