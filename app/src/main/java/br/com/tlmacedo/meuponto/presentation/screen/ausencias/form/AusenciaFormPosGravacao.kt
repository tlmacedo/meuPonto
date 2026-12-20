package br.com.tlmacedo.meuponto.presentation.screen.ausencias.form

import android.net.Uri
import br.com.tlmacedo.meuponto.domain.model.FotoOrigem
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.usecase.foto.SalvarImagemAusenciaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.notificacao.AgendarLembretesUseCase
import timber.log.Timber

// Passos depois de gravar a ausência, fora do ViewModel para ele não passar do limite de tamanho.

/**
 * Ausência lançada/editada para hoje pode ter sido registrada depois que
 * os lembretes de jornada do dia já foram agendados (AlarmManager). Sem
 * isso, os alarmes já armados ficam obsoletos até a próxima virada de dia,
 * dependendo apenas da re-checagem em LembreteAlarmReceiver no disparo.
 * OrquestrarLembretesDiaUseCase já ignora datas diferentes de hoje.
 */
suspend fun reagendarLembretesDeHoje(agendarLembretesUseCase: AgendarLembretesUseCase) {
    runCatching { agendarLembretesUseCase() }
        .onFailure { Timber.e(it, "Erro ao reagendar lembretes após salvar ausência") }
}

suspend fun processarImagemSeNecessario(
salvarImagemAusenciaUseCase: SalvarImagemAusenciaUseCase,
ausenciaRepository: AusenciaRepository,
ausencia: Ausencia,
imagemUri: String?
) {
    if (imagemUri.isNullOrBlank()) return
    if (!imagemUri.startsWith("content://") && !imagemUri.startsWith("file://") && !imagemUri.startsWith(
            "/"
        )
    ) return
    val relativePath = salvarImagemAusenciaUseCase(Uri.parse(imagemUri), ausencia) ?: return
    ausenciaRepository.atualizarImagemUri(
        ausenciaId = ausencia.id,
        imagemUri = relativePath,
        fotoOrigem = FotoOrigem.GALERIA
    )
}
