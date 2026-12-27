package br.com.tlmacedo.meuponto.presentation

import android.net.Uri
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado

/* Estados que a raiz do app consome do [MainViewModel]. */

data class AlertaUpdateChamados(
    val versionName: String,
    val versionCode: Int,
    val chamados: List<Chamado>
)

data class RespostaChamadoExterna(
    val chamadoId: Long,
    val uri: Uri
)

data class PerguntaRegistroRapidoWidget(
    val appWidgetId: Int,
    val empregoId: Long,
    val latitude: Double?,
    val longitude: Double?,
    val endereco: String?
)
