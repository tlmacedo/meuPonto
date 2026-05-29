package br.com.tlmacedo.meuponto.domain.model

data class ConfiguracaoNotificacoes(
    // Lembretes de horário
    val horaComecaAtivo: Boolean = true,
    val horaComecaAntecedenciaMinutos: Int = 0,
    val entradaAntesMinutos: Int = 0,
    val entradaNoHorarioAtivo: Boolean = true,
    val entradaDepoisMinutos: Int = 0,

    val horaIntervaloAtivo: Boolean = false,
    val intervaloAntesMinutos: Int = 0,
    val intervaloNoHorarioAtivo: Boolean = true,
    val intervaloDepoisMinutos: Int = 0,

    val horaRetornarAtivo: Boolean = true,
    val horaRetornarAntecedenciaMinutos: Int = 10,
    val retornoAntesMinutos: Int = 5,
    val retornoNoHorarioAtivo: Boolean = true,
    val retornoDepoisMinutos: Int = 0,

    val horaIrCasaAtivo: Boolean = true,
    val horaIrCasaAntecedenciaMinutos: Int = 10,
    val horaIrCasaAtrasoMinutos: Int = -1,
    val saidaAntesMinutos: Int = 10,
    val saidaNoHorarioAtivo: Boolean = true,
    val saidaDepoisMinutos: Int = 0,

    // Alertas de saldo
    val jornadaCompletaAtivo: Boolean = true,
    val saldoMensalPositivoAtivo: Boolean = false,
    val bancoHorasPositivoAtivo: Boolean = true,

    // Alertas de jornada
    val turnoMaximoExcedidoAtivo: Boolean = true,
    val turnoMaximoAntecedenciaMinutos: Int = 20,

    val jornadaMaximaExcedidaAtivo: Boolean = true,
    val jornadaMaximaAntecedenciaMinutos: Int = 20,

    // Metas
    val metaSemanalAtivo: Boolean = false,
    val metaMensalAtivo: Boolean = false,

    // Comportamento
    val tocarIncessantemente: Boolean = false,
    val permitirVerAgendadas: Boolean = false
)
