// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/navigation/Transicoes.kt
package br.com.tlmacedo.meuponto.presentation.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.ui.unit.IntOffset
import br.com.tlmacedo.meuponto.presentation.components.MotionSpecs

/** Os três jeitos de uma tela entrar/sair. Ver DESIGN.md → Motion. */
enum class PerfilTransicao { Hierarquico, Modal, Instantaneo }

/** Escolhe o perfil a partir das rotas (`destination.route`, que pode ser nula). */
object RegrasTransicao {
    private val rotasModais = setOf(
        MeuPontoDestinations.CHAMADO_CREATE,
        MeuPontoDestinations.EDIT_PONTO,
        MeuPontoDestinations.NOVA_AUSENCIA,
        MeuPontoDestinations.EDITAR_AUSENCIA,
        MeuPontoDestinations.NOVO_FERIADO,
        MeuPontoDestinations.EDITAR_FERIADO,
        MeuPontoDestinations.EDITAR_EMPREGO
    )

    /** Navegação para a frente: [origem] → [destino]. */
    fun paraFrente(origem: String?, destino: String?): PerfilTransicao = when {
        origem == MeuPontoDestinations.ONBOARDING -> PerfilTransicao.Instantaneo
        destino != null && destino in rotasModais -> PerfilTransicao.Modal
        else -> PerfilTransicao.Hierarquico
    }

    /** Voltar: o perfil é o da navegação que está sendo desfeita. */
    fun aoVoltar(saindo: String?, voltando: String?): PerfilTransicao =
        paraFrente(origem = voltando, destino = saindo)
}

/** Builders de transição por perfil. Com [desligado] (Remover animações) tudo é troca instantânea. */
object Transicoes {
    private const val FRACAO_ENTRADA = 0.30f
    private const val FRACAO_PARALAXE = 0.15f
    private const val FRACAO_MODAL = 0.25f
    private const val ALFA_FUNDO_MODAL = 0.6f

    private fun fadeCurto() = tween<Float>(durationMillis = 150)

    fun entrar(perfil: PerfilTransicao, desligado: Boolean): EnterTransition = when {
        desligado -> EnterTransition.None
        perfil == PerfilTransicao.Hierarquico ->
            slideInHorizontally(MotionSpecs.padrao(IntOffset.VisibilityThreshold)) { (it * FRACAO_ENTRADA).toInt() } +
                    fadeIn(MotionSpecs.padrao())
        perfil == PerfilTransicao.Modal ->
            slideInVertically(MotionSpecs.expressivo(IntOffset.VisibilityThreshold)) { (it * FRACAO_MODAL).toInt() } +
                    fadeIn(MotionSpecs.padrao())
        else -> fadeIn(fadeCurto())
    }

    fun sair(perfil: PerfilTransicao, desligado: Boolean): ExitTransition = when {
        desligado -> ExitTransition.None
        perfil == PerfilTransicao.Hierarquico ->
            slideOutHorizontally(MotionSpecs.padrao(IntOffset.VisibilityThreshold)) { -(it * FRACAO_PARALAXE).toInt() } +
                    fadeOut(MotionSpecs.padrao())
        perfil == PerfilTransicao.Modal ->
            fadeOut(MotionSpecs.padrao(), targetAlpha = ALFA_FUNDO_MODAL)
        else -> fadeOut(fadeCurto())
    }

    fun entrarAoVoltar(perfil: PerfilTransicao, desligado: Boolean): EnterTransition = when {
        desligado -> EnterTransition.None
        perfil == PerfilTransicao.Hierarquico ->
            slideInHorizontally(MotionSpecs.padrao(IntOffset.VisibilityThreshold)) { -(it * FRACAO_PARALAXE).toInt() } +
                    fadeIn(MotionSpecs.padrao())
        // Simétrico à saída para a frente: a tela de baixo saiu até ALFA_FUNDO_MODAL, então volta dele (não de 0).
        perfil == PerfilTransicao.Modal ->
            fadeIn(MotionSpecs.padrao(), initialAlpha = ALFA_FUNDO_MODAL)
        else -> fadeIn(fadeCurto())
    }

    fun sairAoVoltar(perfil: PerfilTransicao, desligado: Boolean): ExitTransition = when {
        desligado -> ExitTransition.None
        perfil == PerfilTransicao.Hierarquico ->
            slideOutHorizontally(MotionSpecs.padrao(IntOffset.VisibilityThreshold)) { (it * FRACAO_ENTRADA).toInt() } +
                    fadeOut(MotionSpecs.padrao())
        perfil == PerfilTransicao.Modal ->
            slideOutVertically(MotionSpecs.padrao(IntOffset.VisibilityThreshold)) { (it * FRACAO_MODAL).toInt() } +
                    fadeOut(MotionSpecs.padrao())
        else -> fadeOut(fadeCurto())
    }
}
