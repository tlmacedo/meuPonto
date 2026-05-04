package br.com.tlmacedo.meuponto.presentation.components.premium

import androidx.compose.runtime.Composable
import br.com.tlmacedo.meuponto.domain.model.assinatura.AssinaturaUsuario
import br.com.tlmacedo.meuponto.domain.model.assinatura.RecursoPremium

/**
 * Gate visual para bloquear recursos premium de forma padronizada.
 *
 * Regra:
 * - Se a assinatura permite o recurso, renderiza o conteúdo.
 * - Caso contrário, mostra o card de paywall.
 *
 * Isso evita espalhar if/else de assinatura em várias telas.
 */
@Composable
fun PremiumResourceGate(
    assinatura: AssinaturaUsuario?,
    recurso: RecursoPremium,
    onVerPlanosClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val liberado = assinatura?.podeUsar(recurso) == true

    if (liberado) {
        content()
    } else {
        PremiumGateCard(
            recurso = recurso,
            onVerPlanosClick = onVerPlanosClick
        )
    }
}
