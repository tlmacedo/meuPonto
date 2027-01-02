package br.com.tlmacedo.meuponto.data.service.wear

object WearSyncConstants {
    const val PATH_PONTO_STATUS = "/meuponto/status"
    const val PATH_PONTO_COMMAND = "/meuponto/command"

    const val KEY_DATA = "data"
    const val KEY_TRABALHADO = "trabalhado"
    const val KEY_SALDO_DIA = "saldo_dia"
    const val KEY_SALDO_ATUAL = "saldo_atual"
    const val KEY_ULTIMO_PONTO = "ultimo_ponto"
    const val KEY_ULTIMO_TIPO = "ultimo_tipo"
    const val KEY_EM_EXPEDIENTE = "em_expediente"
    const val KEY_COMMAND_REGISTER = "register_point"
    const val KEY_PRECISA_ABRIR_APP = "precisa_abrir_app"
    const val KEY_MOTIVO_BLOQUEIO = "motivo_bloqueio"

    /** Valor de horas ou saldo que o celular não tem para mostrar. Campo ausente apareceria no relógio como zero. */
    const val VALOR_SEM_DADO = "--:--"
}
