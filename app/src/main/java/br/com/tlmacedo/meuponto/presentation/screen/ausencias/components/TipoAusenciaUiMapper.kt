// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/ausencias/components/TipoAusenciaUiMapper.kt
package br.com.tlmacedo.meuponto.presentation.screen.ausencias.components

import androidx.compose.ui.graphics.vector.ImageVector
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

fun TipoAusencia.toIcon(): ImageVector {
    return when (this) {
        TipoAusencia.Folga -> IconesApp.Inicio
        TipoAusencia.Ferias -> IconesApp.Ferias

        TipoAusencia.Feriado.Oficial,
        TipoAusencia.Feriado.DiaPonte,
        TipoAusencia.Feriado.Facultativo -> IconesApp.Ausencia

        TipoAusencia.Atestado -> IconesApp.Saude
        TipoAusencia.Declaracao,
        TipoAusencia.Abono -> IconesApp.Comprovante
        TipoAusencia.DayOff -> IconesApp.Inativo
        TipoAusencia.CompensacaoBanco -> IconesApp.HorasExtras
        TipoAusencia.Treinamento -> IconesApp.Escola
        TipoAusencia.Falta.Justificada -> IconesApp.Ponto
        TipoAusencia.Falta.Injustificada -> IconesApp.Ausencia
    }
}
