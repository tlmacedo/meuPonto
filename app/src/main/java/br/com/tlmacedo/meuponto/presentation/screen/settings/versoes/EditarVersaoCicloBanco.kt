package br.com.tlmacedo.meuponto.presentation.screen.settings.versoes

/** Posição do seletor de ciclo do banco (0 a 20) convertida em dias, semanas, meses ou um ano. */
internal fun EditarVersaoUiState.comCicloBanco(progresso: Float): EditarVersaoUiState {
    val p = progresso.toInt()
    return when {
        p <= 5 -> copy(
            periodoBancoDias = p + 1,
            periodoBancoSemanas = 0,
            periodoBancoMeses = 0,
            periodoBancoAnos = 0
        )

        p <= 8 -> copy(
            periodoBancoDias = 0,
            periodoBancoSemanas = p - 5,
            periodoBancoMeses = 0,
            periodoBancoAnos = 0
        )

        p <= 19 -> copy(
            periodoBancoDias = 0,
            periodoBancoSemanas = 0,
            periodoBancoMeses = p - 8,
            periodoBancoAnos = 0
        )

        else -> copy(
            periodoBancoDias = 0,
            periodoBancoSemanas = 0,
            periodoBancoMeses = 0,
            periodoBancoAnos = 1
        )
    }
}
