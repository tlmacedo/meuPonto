// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/MapaEstilo.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import br.com.tlmacedo.meuponto.presentation.theme.isDarkSurface
import com.google.android.gms.maps.model.MapStyleOptions

/** Estilo noturno do mapa (tons alinhados às superfícies escuras do app). */
private const val ESTILO_MAPA_ESCURO = """[
{"elementType":"geometry","stylers":[{"color":"#131b2a"}]},
{"elementType":"labels.text.fill","stylers":[{"color":"#9faabb"}]},
{"elementType":"labels.text.stroke","stylers":[{"color":"#0a0f19"}]},
{"featureType":"administrative","elementType":"geometry.stroke","stylers":[{"color":"#243049"}]},
{"featureType":"poi","elementType":"labels.text.fill","stylers":[{"color":"#7d8aa0"}]},
{"featureType":"poi.park","elementType":"geometry","stylers":[{"color":"#10261f"}]},
{"featureType":"road","elementType":"geometry","stylers":[{"color":"#1f2a40"}]},
{"featureType":"road","elementType":"geometry.stroke","stylers":[{"color":"#131b2a"}]},
{"featureType":"road.highway","elementType":"geometry","stylers":[{"color":"#2c3b5e"}]},
{"featureType":"transit","elementType":"geometry","stylers":[{"color":"#1a2338"}]},
{"featureType":"water","elementType":"geometry","stylers":[{"color":"#0a1322"}]}
]"""

/** Estilo noturno quando o tema ativo é escuro; `null` (mapa padrão) no tema claro. */
@Composable
fun rememberEstiloMapa(): MapStyleOptions? {
    val escuro = isDarkSurface
    return remember(escuro) { if (escuro) MapStyleOptions(ESTILO_MAPA_ESCURO) else null }
}
