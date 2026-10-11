package br.com.tlmacedo.meuponto.domain.model.notificacao

object CatalogoMensagensNotificacao {

    val modelos: List<ModeloMensagemNotificacao> = listOf(
        entradaAntes(),
        entradaNoHorario(),
        entradaDepois(),
        saidaIntervaloAntes(),
        saidaIntervaloNoHorario(),
        saidaIntervaloDepois(),
        voltaIntervaloAntes(),
        voltaIntervaloNoHorario(),
        voltaIntervaloDepois(),
        saidaCasaAntes(),
        saidaCasaNoHorario(),
        saidaCasaDepois(),
        jornadaCompleta(),
        saldoPositivo(),
        saldoNegativo(),
        turnoMaximo(),
        jornadaMaxima(),
        entreJornadas()
    ).flatten().comIdETom()

    fun porTipo(tipo: TipoNotificacaoPonto): List<ModeloMensagemNotificacao> =
        modelos.filter { it.tipo == tipo }

    private fun entradaAntes() = listOf(
        m(
            TipoNotificacaoPonto.ENTRADA_ANTES,
            "Jornada chegando, {nome}",
            "Sua entrada começa em {minutos}. Entrada prevista às {horarioEntrada}. Já deixa o café no modo turbo.",
            AcaoNotificacao.REGISTRAR_ENTRADA,
            AcaoNotificacao.ADIAR_LEMBRETE
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_ANTES,
            "Quase na hora, {nome}",
            "Faltam {minutos} para registrar a entrada em {empresaApelido}.",
            AcaoNotificacao.REGISTRAR_ENTRADA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_ANTES,
            "Preparando para começar",
            "{nome}, sua entrada está prevista para {horarioEntrada}. Bora deixar o ponto redondinho.",
            AcaoNotificacao.REGISTRAR_ENTRADA,
            AcaoNotificacao.VER_JORNADA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_ANTES,
            "Alerta elegante de entrada",
            "Daqui a {minutos} começa sua jornada. Nada de deixar o ponto virar suspense.",
            AcaoNotificacao.REGISTRAR_ENTRADA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_ANTES,
            "Bom dia, {nome}",
            "Sua jornada começa às {horarioEntrada}. Quando estiver pronto, registre sua entrada.",
            AcaoNotificacao.REGISTRAR_ENTRADA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_ANTES,
            "Entrada chegando na área",
            "Faltam {minutos} para começar. Seu resumo do dia será calculado a partir desse registro.",
            AcaoNotificacao.REGISTRAR_ENTRADA,
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_ANTES,
            "Atenção ao primeiro registro",
            "{nome}, sua entrada prevista é {horarioEntrada}. Esse registro abre sua jornada de hoje.",
            AcaoNotificacao.REGISTRAR_ENTRADA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_ANTES,
            "Estamos quase no horário",
            "Entrada em {minutos}. Um toque agora evita ajuste depois.",
            AcaoNotificacao.REGISTRAR_ENTRADA
        )
    )

    private fun entradaNoHorario() = listOf(
        m(
            TipoNotificacaoPonto.ENTRADA_NO_HORARIO,
            "Hora de registrar a entrada, {nome}",
            "Sua jornada começou agora às {horarioEntrada}.",
            AcaoNotificacao.REGISTRAR_ENTRADA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_NO_HORARIO,
            "Partiu começar o expediente",
            "Registre sua entrada para iniciar o cálculo da jornada de hoje.",
            AcaoNotificacao.REGISTRAR_ENTRADA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_NO_HORARIO,
            "Seu dia de trabalho começou",
            "Entrada prevista: {horarioEntrada}. Vamos manter esse ponto bonito.",
            AcaoNotificacao.REGISTRAR_ENTRADA,
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_NO_HORARIO,
            "É agora, {nome}",
            "Horário de entrada atingido. Registre o ponto para iniciar sua jornada.",
            AcaoNotificacao.REGISTRAR_ENTRADA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_NO_HORARIO,
            "Entrada liberada",
            "Chegou o horário previsto. Pode registrar sua entrada sem drama trabalhista.",
            AcaoNotificacao.REGISTRAR_ENTRADA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_NO_HORARIO,
            "Começando com organização",
            "Registre sua entrada e acompanhe saldo, intervalo e saída prevista.",
            AcaoNotificacao.REGISTRAR_ENTRADA,
            AcaoNotificacao.VER_JORNADA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_NO_HORARIO,
            "Hora oficial da entrada",
            "{nome}, registre sua entrada às {horarioEntrada} para manter o cálculo certinho.",
            AcaoNotificacao.REGISTRAR_ENTRADA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_NO_HORARIO,
            "Bora trabalhar com ponto certo",
            "Sua entrada está prevista para agora. Um toque e seguimos o baile.",
            AcaoNotificacao.REGISTRAR_ENTRADA
        )
    )

    private fun entradaDepois() = listOf(
        m(
            TipoNotificacaoPonto.ENTRADA_DEPOIS,
            "Entrada ainda não registrada, {nome}",
            "O horário previsto era {horarioEntrada}. Registre agora para evitar inconsistência.",
            AcaoNotificacao.REGISTRAR_ENTRADA,
            AcaoNotificacao.JUSTIFICAR,
            SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_DEPOIS,
            "Ops, passou do horário",
            "Sua entrada estava prevista para {horarioEntrada}. Ainda dá para registrar e manter o histórico organizado.",
            AcaoNotificacao.REGISTRAR_ENTRADA,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_DEPOIS,
            "Seu ponto está esperando",
            "Não encontramos a entrada de hoje. Quer registrar agora?",
            AcaoNotificacao.REGISTRAR_ENTRADA,
            AcaoNotificacao.ADIAR_LEMBRETE,
            SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_DEPOIS,
            "Entrada pendente",
            "{nome}, já passaram {minutos} do horário previsto de entrada.",
            AcaoNotificacao.REGISTRAR_ENTRADA,
            AcaoNotificacao.JUSTIFICAR,
            SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_DEPOIS,
            "A jornada ainda não começou no app",
            "Sem entrada registrada, o cálculo do dia pode ficar incompleto.",
            AcaoNotificacao.REGISTRAR_ENTRADA,
            AcaoNotificacao.VER_RESUMO_DIA,
            SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_DEPOIS,
            "Pequeno atraso detectado",
            "Entrada prevista: {horarioEntrada}. Registro atual pode impactar o saldo do dia.",
            AcaoNotificacao.REGISTRAR_ENTRADA,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_DEPOIS,
            "Ponto aberto? Ainda não",
            "{nome}, sua entrada ainda não foi registrada. Melhor resolver antes que vire arqueologia.",
            AcaoNotificacao.REGISTRAR_ENTRADA,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_DEPOIS,
            "Registro de entrada atrasado",
            "Se você já começou a trabalhar, registre a entrada para manter sua jornada rastreável.",
            AcaoNotificacao.REGISTRAR_ENTRADA,
            AcaoNotificacao.JUSTIFICAR,
            SeveridadeNotificacao.ALERTA
        )
    )

    private fun saidaIntervaloAntes() = listOf(
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_ANTES,
            "Intervalo chegando, {nome}",
            "Faltam {minutos} para sua saída de intervalo prevista às {horarioSaidaIntervalo}.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_ANTES,
            "Quase hora de pausar",
            "Seu intervalo começa em {minutos}. O almoço não se registra sozinho, infelizmente.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_ANTES,
            "Pausa programada em breve",
            "Saída para intervalo prevista: {horarioSaidaIntervalo}. Até aqui você trabalhou {tempoTrabalhado}.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO,
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_ANTES,
            "Prepare a pausa",
            "{nome}, faltam {minutos} para registrar a saída para intervalo.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_ANTES,
            "Intervalo no radar",
            "Seu primeiro turno está quase concluído. Saída prevista às {horarioSaidaIntervalo}.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_ANTES,
            "Almoço se aproximando",
            "Faltam {minutos} para a pausa. Seu ponto agradece a organização.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_ANTES,
            "Finalizando antes do intervalo",
            "Quando chegar {horarioSaidaIntervalo}, registre a saída para intervalo.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_ANTES,
            "Pausa estratégica chegando",
            "{nome}, em {minutos} começa seu intervalo previsto.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO
        )
    )

    private fun saidaIntervaloNoHorario() = listOf(
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_NO_HORARIO,
            "Hora do intervalo, {nome}",
            "Registre sua saída para intervalo agora.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_NO_HORARIO,
            "Pausa merecida",
            "Seu intervalo começou às {horarioSaidaIntervalo}. Registre a saída e bom descanso.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_NO_HORARIO,
            "Almoço autorizado pelo relógio",
            "Chegou o horário previsto do intervalo. Pode registrar a saída.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_NO_HORARIO,
            "Fechando o primeiro turno",
            "Registre a saída para intervalo para calcular corretamente o tempo trabalhado.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO,
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_NO_HORARIO,
            "Intervalo iniciado",
            "{nome}, registre a saída para o intervalo de {tempoIntervalo}.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_NO_HORARIO,
            "Ponto de intervalo",
            "Saída prevista agora: {horarioSaidaIntervalo}. Um toque e pausa feita.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_NO_HORARIO,
            "Hora de respirar",
            "Registre sua saída para intervalo e aproveite a pausa.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_NO_HORARIO,
            "Intervalo chamando",
            "O relógio disse: pausa. O app disse: registra primeiro.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO
        )
    )

    private fun saidaIntervaloDepois() = listOf(
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_DEPOIS,
            "Intervalo ainda não registrado",
            "{nome}, sua saída para intervalo estava prevista para {horarioSaidaIntervalo}.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO,
            AcaoNotificacao.JUSTIFICAR,
            SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_DEPOIS,
            "Você ainda está no primeiro turno",
            "Já passaram {minutos} do horário previsto do intervalo.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_DEPOIS,
            "Pausa pendente",
            "Não encontramos sua saída para intervalo. Isso pode afetar o cálculo da jornada.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO,
            AcaoNotificacao.VER_RESUMO_DIA,
            SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_DEPOIS,
            "Intervalo atrasado",
            "{nome}, registre a saída para intervalo se você já iniciou sua pausa.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_DEPOIS,
            "Atenção ao intervalo",
            "O horário previsto era {horarioSaidaIntervalo}. Manter esse registro correto evita inconsistências.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO,
            AcaoNotificacao.JUSTIFICAR,
            SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_DEPOIS,
            "Seu intervalo ficou para trás?",
            "Se você saiu para almoçar, registre a saída para manter o ponto certinho.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_DEPOIS,
            "Ponto aguardando pausa",
            "Sem saída de intervalo registrada, o app entende que você continua trabalhando.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_DEPOIS,
            "Intervalo passou do ponto",
            "{nome}, o intervalo estava previsto há {minutos}. Melhor registrar antes que o cálculo vire novela.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO,
            severidade = SeveridadeNotificacao.ALERTA
        )
    )

    private fun voltaIntervaloAntes() = listOf(
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_ANTES,
            "Retorno em breve, {nome}",
            "Faltam {minutos} para voltar do intervalo às {horarioVoltaIntervalo}.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_ANTES,
            "Intervalo quase terminando",
            "Prepare-se para registrar o retorno. Horário previsto: {horarioVoltaIntervalo}.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_ANTES,
            "Voltando ao modo trabalho",
            "Seu retorno está previsto em {minutos}. Respira fundo e salva o ponto.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_ANTES,
            "Pausa na reta final",
            "{nome}, falta pouco para encerrar o intervalo de {tempoIntervalo}.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_ANTES,
            "Retorno no radar",
            "Daqui a {minutos}, registre sua volta para continuar a jornada.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_ANTES,
            "Quase hora de voltar",
            "Seu retorno previsto é {horarioVoltaIntervalo}. Não deixe o app achando que você fugiu para o café.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_ANTES,
            "Intervalo quase completo",
            "O retorno está chegando. Registro correto evita saldo indevido.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO,
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_ANTES,
            "Preparando retorno",
            "{nome}, em {minutos} termina seu intervalo previsto.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO
        )
    )

    private fun voltaIntervaloNoHorario() = listOf(
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_NO_HORARIO,
            "Hora de voltar, {nome}",
            "Registre sua volta do intervalo agora.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_NO_HORARIO,
            "Intervalo concluído",
            "Retorno previsto às {horarioVoltaIntervalo}. Registre a volta para continuar a jornada.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_NO_HORARIO,
            "De volta ao expediente",
            "Um toque para registrar sua volta do intervalo.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_NO_HORARIO,
            "Retorno do intervalo",
            "{nome}, registre sua entrada após o intervalo para seguir o cálculo do dia.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO,
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_NO_HORARIO,
            "Pausa encerrada",
            "Chegou o horário previsto de retorno. Bora fechar esse intervalo bonitinho.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_NO_HORARIO,
            "O app sentiu sua falta",
            "Registre a volta do intervalo para continuar acompanhando sua jornada.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_NO_HORARIO,
            "Hora oficial de retorno",
            "Volta prevista: {horarioVoltaIntervalo}. Registre agora.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_NO_HORARIO,
            "Retorno liberado",
            "Seu intervalo terminou. Agora é registrar e seguir.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO
        )
    )

    private fun voltaIntervaloDepois() = listOf(
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_DEPOIS,
            "Retorno ainda não registrado",
            "{nome}, sua volta estava prevista para {horarioVoltaIntervalo}.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO,
            AcaoNotificacao.JUSTIFICAR,
            SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_DEPOIS,
            "Você passou do retorno previsto",
            "Já passaram {minutos} do horário de volta do intervalo.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_DEPOIS,
            "Retorno pendente",
            "Sem esse registro, o cálculo do intervalo e da jornada pode ficar incorreto.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO,
            AcaoNotificacao.VER_RESUMO_DIA,
            SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_DEPOIS,
            "Atenção à tolerância",
            "{nome}, você ainda pode estar dentro da tolerância de retorno. Registre para manter tudo certo.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_DEPOIS,
            "Intervalo estendido",
            "Sua volta passou do horário previsto. Isso pode impactar o saldo do dia.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO,
            AcaoNotificacao.JUSTIFICAR,
            SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_DEPOIS,
            "O intervalo já terminou no relógio",
            "Se você voltou ao trabalho, registre o retorno agora.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_DEPOIS,
            "Volta atrasada detectada",
            "Retorno previsto: {horarioVoltaIntervalo}. Registro atual pode gerar diferença no cálculo.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_DEPOIS,
            "O almoço acabou, mas o ponto não sabe",
            "{nome}, registre a volta para o app parar de imaginar que você ainda está no intervalo.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO,
            severidade = SeveridadeNotificacao.ALERTA
        )
    )

    private fun saidaCasaAntes() = listOf(
        m(
            TipoNotificacaoPonto.SAIDA_CASA_ANTES,
            "Reta final, {nome}",
            "Faltam {minutos} para sua saída prevista às {horarioSaida}.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_ANTES,
            "Fim do expediente chegando",
            "Seu saldo parcial do dia está em {saldoDia}. Saída prevista: {horarioSaida}.",
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_ANTES,
            "Quase missão cumprida",
            "Faltam {minutos} para encerrar a jornada. O sofá já está aquecendo.",
            AcaoNotificacao.REGISTRAR_SAIDA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_ANTES,
            "Últimos minutos",
            "{nome}, sua saída está prevista para {horarioSaida}. Falta pouco.",
            AcaoNotificacao.REGISTRAR_SAIDA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_ANTES,
            "Saída no radar",
            "Em {minutos} você completa a jornada prevista de hoje.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_ANTES,
            "Fechando o dia",
            "Prepare-se para registrar a saída às {horarioSaida}.",
            AcaoNotificacao.REGISTRAR_SAIDA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_ANTES,
            "Contagem regressiva",
            "Faltam {minutos} para encerrar o expediente. Aguente firme, mestre do ponto.",
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_ANTES,
            "Jornada quase completa",
            "Seu tempo trabalhado hoje está em {tempoTrabalhado}. Saída prevista às {horarioSaida}.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            AcaoNotificacao.VER_RESUMO_DIA
        )
    )

    private fun saidaCasaNoHorario() = listOf(
        m(
            TipoNotificacaoPonto.SAIDA_CASA_NO_HORARIO,
            "Hora de sair, {nome}",
            "Sua saída prevista é agora. Registre para fechar a jornada.",
            AcaoNotificacao.REGISTRAR_SAIDA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_NO_HORARIO,
            "Jornada concluída",
            "Você chegou ao horário previsto de saída: {horarioSaida}.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_NO_HORARIO,
            "Missão do dia cumprida",
            "Registre sua saída e veja o saldo final do dia.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_NO_HORARIO,
            "Fim de expediente",
            "{nome}, chegou a hora de fechar o ponto.",
            AcaoNotificacao.REGISTRAR_SAIDA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_NO_HORARIO,
            "Pode baixar as cortinas",
            "Saída prevista atingida. Registre sua saída para encerrar o dia.",
            AcaoNotificacao.REGISTRAR_SAIDA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_NO_HORARIO,
            "Seu dia fechou no horário",
            "Registre a saída para consolidar o cálculo da jornada.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_NO_HORARIO,
            "Ponto final do dia",
            "Horário de saída: {horarioSaida}. Um toque e pronto.",
            AcaoNotificacao.REGISTRAR_SAIDA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_NO_HORARIO,
            "Encerramento liberado",
            "{nome}, registre a saída e acompanhe seu saldo final.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            AcaoNotificacao.VER_RESUMO_DIA
        )
    )

    private fun saidaCasaDepois() = listOf(
        m(
            TipoNotificacaoPonto.SAIDA_CASA_DEPOIS,
            "Você passou do horário de saída",
            "{nome}, sua saída estava prevista para {horarioSaida}. O tempo extra pode impactar o saldo do dia.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            AcaoNotificacao.VER_RESUMO_DIA,
            SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_DEPOIS,
            "Jornada ainda aberta",
            "Já passaram {minutos} da saída prevista. Não esqueça de registrar quando finalizar.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_DEPOIS,
            "Horas extras em andamento",
            "Sua jornada segue aberta após o horário previsto. Saldo parcial: {saldoDia}.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            AcaoNotificacao.VER_RESUMO_DIA,
            SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_DEPOIS,
            "O expediente passou do ponto",
            "Se você já terminou, registre a saída para evitar cálculo exagerado.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_DEPOIS,
            "Saída pendente",
            "{nome}, não encontramos sua saída de hoje. Quer registrar agora?",
            AcaoNotificacao.REGISTRAR_SAIDA,
            AcaoNotificacao.JUSTIFICAR,
            SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_DEPOIS,
            "Atenção ao fechamento",
            "Jornada aberta depois das {horarioSaida}. O app está contando esse tempo.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            AcaoNotificacao.VER_RESUMO_DIA,
            SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_DEPOIS,
            "Ainda trabalhando?",
            "Se sim, seguimos contando. Se não, registra a saída antes que o banco de horas fique otimista demais.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_DEPOIS,
            "Ponto aberto há mais tempo",
            "Sua saída prevista passou há {minutos}. Verifique se esqueceu de fechar o dia.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            AcaoNotificacao.JUSTIFICAR,
            SeveridadeNotificacao.ALERTA
        )
    )

    private fun jornadaCompleta() = listOf(
        m(
            TipoNotificacaoPonto.JORNADA_COMPLETA,
            "Meta diária atingida, {nome}",
            "Você completou a jornada prevista de hoje. Saldo parcial: {saldoDia}.",
            AcaoNotificacao.VER_RESUMO_DIA,
            AcaoNotificacao.REGISTRAR_SAIDA
        ),
        m(
            TipoNotificacaoPonto.JORNADA_COMPLETA,
            "Jornada completa",
            "Seu tempo trabalhado chegou a {tempoTrabalhado}. Agora é só fechar certinho quando sair.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.JORNADA_COMPLETA,
            "Deu bom no relógio",
            "Você atingiu a carga prevista do dia. O ponto está feliz, e isso é raro.",
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.JORNADA_COMPLETA,
            "Objetivo do dia concluído",
            "{nome}, sua jornada prevista foi completada. Confira o resumo antes de sair.",
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.JORNADA_COMPLETA,
            "Carga horária batida",
            "Você chegou ao tempo planejado para hoje. Saldo do dia: {saldoDia}.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.JORNADA_COMPLETA,
            "Dia fechado no alvo",
            "Sua jornada prevista foi alcançada. Se terminar agora, o cálculo fica redondinho.",
            AcaoNotificacao.REGISTRAR_SAIDA
        ),
        m(
            TipoNotificacaoPonto.JORNADA_COMPLETA,
            "Jornada no ponto",
            "{nome}, você completou o tempo esperado hoje. Belo controle.",
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.JORNADA_COMPLETA,
            "Missão cumprida",
            "Carga diária concluída. O resumo do dia já está pronto para consulta.",
            AcaoNotificacao.VER_RESUMO_DIA
        )
    )

    private fun saldoPositivo() = listOf(
        m(
            TipoNotificacaoPonto.SALDO_POSITIVO,
            "Saldo positivo, {nome}",
            "Seu banco está em {saldoBanco}. Hoje você saiu do vermelho.",
            AcaoNotificacao.VER_BANCO_HORAS
        ),
        m(
            TipoNotificacaoPonto.SALDO_POSITIVO,
            "Banco de horas no azul",
            "Você quitou o saldo negativo. Saldo atual: {saldoBanco}.",
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.SALDO_POSITIVO,
            "Crédito de horas detectado",
            "Seu tempo extra está sendo considerado no saldo. Total atual: {saldoBanco}.",
            AcaoNotificacao.VER_BANCO_HORAS
        ),
        m(
            TipoNotificacaoPonto.SALDO_POSITIVO,
            "Você está acumulando horas",
            "{nome}, seu saldo atual é {saldoBanco}.",
            AcaoNotificacao.VER_BANCO_HORAS
        ),
        m(
            TipoNotificacaoPonto.SALDO_POSITIVO,
            "Placar favorável",
            "Banco de horas zerado ou positivo: {saldoBanco}. Pequena vitória administrativa.",
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.SALDO_POSITIVO,
            "Saldo subindo",
            "Seu banco de horas ganhou reforço hoje. Saldo atual: {saldoBanco}.",
            AcaoNotificacao.VER_BANCO_HORAS
        ),
        m(
            TipoNotificacaoPonto.SALDO_POSITIVO,
            "Hora extra registrada",
            "O tempo além da jornada prevista entrou no cálculo. Saldo: {saldoBanco}.",
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.SALDO_POSITIVO,
            "Banco respirando aliviado",
            "{nome}, você está com saldo de {saldoBanco}.",
            AcaoNotificacao.VER_BANCO_HORAS
        )
    )

    private fun saldoNegativo() = listOf(
        m(
            TipoNotificacaoPonto.SALDO_NEGATIVO,
            "Saldo negativo, {nome}",
            "Seu banco está em {saldoBanco}. Vale conferir o resumo para entender o impacto.",
            AcaoNotificacao.VER_RESUMO_DIA,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SALDO_NEGATIVO,
            "Banco de horas no vermelho",
            "Você está com saldo negativo de {saldoBanco}. Nada de pânico, só organização.",
            AcaoNotificacao.VER_BANCO_HORAS,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SALDO_NEGATIVO,
            "Diferença negativa detectada",
            "O cálculo atual indica saldo de {saldoBanco}. Verifique registros e justificativas.",
            AcaoNotificacao.VER_RESUMO_DIA,
            AcaoNotificacao.JUSTIFICAR,
            SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SALDO_NEGATIVO,
            "Atenção ao saldo",
            "{nome}, seu saldo acumulado ficou negativo. Total atual: {saldoBanco}.",
            AcaoNotificacao.VER_BANCO_HORAS,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SALDO_NEGATIVO,
            "O banco cobrou a conta",
            "Seu saldo está em {saldoBanco}. Confira se faltou algum registro.",
            AcaoNotificacao.VER_RESUMO_DIA,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SALDO_NEGATIVO,
            "Saldo abaixo do previsto",
            "A jornada atual gerou diferença negativa. Saldo do dia: {saldoDia}.",
            AcaoNotificacao.VER_RESUMO_DIA,
            AcaoNotificacao.JUSTIFICAR,
            SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SALDO_NEGATIVO,
            "Hora de revisar o ponto",
            "Seu saldo ficou negativo. Pode haver atraso, saída antecipada ou registro pendente.",
            AcaoNotificacao.VER_RESUMO_DIA,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SALDO_NEGATIVO,
            "Pequeno alerta de jornada",
            "{nome}, o saldo atual está negativo: {saldoBanco}. Melhor acompanhar antes que vire bola de neve.",
            AcaoNotificacao.VER_BANCO_HORAS,
            severidade = SeveridadeNotificacao.ALERTA
        )
    )

    private fun turnoMaximo() = listOf(
        m(
            TipoNotificacaoPonto.TURNO_MAXIMO_SEM_INTERVALO_PROXIMO,
            "Intervalo recomendado em breve",
            "{nome}, você está chegando perto de {limiteTurnoSemIntervalo} sem intervalo.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO,
            severidade = SeveridadeNotificacao.CRITICA
        ),
        m(
            TipoNotificacaoPonto.TURNO_MAXIMO_SEM_INTERVALO_PROXIMO,
            "Pausa no radar",
            "Seu turno contínuo já está em {tempoTrabalhado}. Melhor planejar o intervalo.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO,
            AcaoNotificacao.VER_RESUMO_DIA,
            SeveridadeNotificacao.CRITICA
        ),
        m(
            TipoNotificacaoPonto.TURNO_MAXIMO_SEM_INTERVALO_PROXIMO,
            "Cuidado com o turno direto",
            "Falta pouco para atingir o limite de {limiteTurnoSemIntervalo} sem pausa.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO,
            severidade = SeveridadeNotificacao.CRITICA
        ),
        m(
            TipoNotificacaoPonto.TURNO_MAXIMO_SEM_INTERVALO_PROXIMO,
            "Seu intervalo está pedindo passagem",
            "Você está próximo do limite de trabalho contínuo. O app recomenda registrar uma pausa.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO,
            severidade = SeveridadeNotificacao.CRITICA
        ),
        m(
            TipoNotificacaoPonto.TURNO_MAXIMO_SEM_INTERVALO_PROXIMO,
            "Alerta preventivo",
            "{nome}, continuar sem intervalo pode gerar inconsistência na jornada.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO,
            AcaoNotificacao.VER_REGRAS,
            SeveridadeNotificacao.CRITICA
        ),
        m(
            TipoNotificacaoPonto.TURNO_MAXIMO_SEM_INTERVALO_PROXIMO,
            "Pausa antes do limite",
            "Você ainda está dentro do tempo, mas o limite de turno sem intervalo está chegando.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO,
            severidade = SeveridadeNotificacao.CRITICA
        ),
        m(
            TipoNotificacaoPonto.TURNO_MAXIMO_SEM_INTERVALO_PROXIMO,
            "Evite dor de cabeça no cálculo",
            "Seu tempo contínuo está próximo do máximo permitido: {limiteTurnoSemIntervalo}.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO,
            severidade = SeveridadeNotificacao.CRITICA
        ),
        m(
            TipoNotificacaoPonto.TURNO_MAXIMO_SEM_INTERVALO_PROXIMO,
            "O relógio está de olho",
            "{nome}, você está quase atingindo o limite sem intervalo. Pausa planejada salva ponto.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO,
            severidade = SeveridadeNotificacao.CRITICA
        )
    )

    private fun jornadaMaxima() = listOf(
        m(
            TipoNotificacaoPonto.JORNADA_MAXIMA_PROXIMA,
            "Limite diário se aproximando",
            "{nome}, você está perto da jornada máxima de {limiteJornadaDia}.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            AcaoNotificacao.VER_RESUMO_DIA,
            SeveridadeNotificacao.CRITICA
        ),
        m(
            TipoNotificacaoPonto.JORNADA_MAXIMA_PROXIMA,
            "Atenção à jornada máxima",
            "Seu tempo trabalhado está em {tempoTrabalhado}. O limite diário é {limiteJornadaDia}.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            severidade = SeveridadeNotificacao.CRITICA
        ),
        m(
            TipoNotificacaoPonto.JORNADA_MAXIMA_PROXIMA,
            "Você está quase no teto do dia",
            "Continuar trabalhando pode exceder a jornada máxima configurada.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            AcaoNotificacao.VER_REGRAS,
            SeveridadeNotificacao.CRITICA
        ),
        m(
            TipoNotificacaoPonto.JORNADA_MAXIMA_PROXIMA,
            "Alerta importante",
            "{nome}, sua jornada está próxima do máximo permitido para hoje.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            AcaoNotificacao.VER_RESUMO_DIA,
            SeveridadeNotificacao.CRITICA
        ),
        m(
            TipoNotificacaoPonto.JORNADA_MAXIMA_PROXIMA,
            "Cuidado com excesso de jornada",
            "Falta pouco para atingir {limiteJornadaDia}. Melhor acompanhar antes de passar.",
            AcaoNotificacao.VER_RESUMO_DIA,
            severidade = SeveridadeNotificacao.CRITICA
        ),
        m(
            TipoNotificacaoPonto.JORNADA_MAXIMA_PROXIMA,
            "Jornada longa detectada",
            "Seu dia já soma {tempoTrabalhado}. O limite configurado é {limiteJornadaDia}.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            severidade = SeveridadeNotificacao.CRITICA
        ),
        m(
            TipoNotificacaoPonto.JORNADA_MAXIMA_PROXIMA,
            "Hora de avaliar o encerramento",
            "Você está perto do limite diário. Se já finalizou, registre a saída.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            severidade = SeveridadeNotificacao.CRITICA
        ),
        m(
            TipoNotificacaoPonto.JORNADA_MAXIMA_PROXIMA,
            "O dia rendeu bastante",
            "{nome}, sua jornada está quase no limite. O app recomenda revisar o fechamento.",
            AcaoNotificacao.VER_RESUMO_DIA,
            AcaoNotificacao.REGISTRAR_SAIDA,
            SeveridadeNotificacao.CRITICA
        )
    )

    private fun entreJornadas() = listOf(
        m(
            TipoNotificacaoPonto.ENTRE_JORNADAS,
            "Descanso entre jornadas",
            "{nome}, sua próxima entrada recomendada é após {proximaEntradaPermitida}.",
            AcaoNotificacao.VER_JORNADA,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.ENTRE_JORNADAS,
            "Ainda é tempo de descanso",
            "Faltam {tempoRestante} para completar o intervalo mínimo entre jornadas.",
            AcaoNotificacao.VER_RESUMO_DIA,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.ENTRE_JORNADAS,
            "Volta antecipada detectada",
            "Seu descanso mínimo entre jornadas é de {tempoDescansoEntreJornadas}. Confira antes de registrar.",
            AcaoNotificacao.VER_REGRAS,
            AcaoNotificacao.REGISTRAR_ENTRADA,
            SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.ENTRE_JORNADAS,
            "Atenção antes de começar",
            "{nome}, sua última saída ainda está dentro do período mínimo de descanso.",
            AcaoNotificacao.VER_JORNADA,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.ENTRE_JORNADAS,
            "O app recomenda aguardar",
            "Para respeitar o descanso entre jornadas, a próxima entrada ideal é {proximaEntradaPermitida}.",
            AcaoNotificacao.VER_JORNADA,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.ENTRE_JORNADAS,
            "Descanso ainda em andamento",
            "Você ainda não completou {tempoDescansoEntreJornadas} desde a última saída.",
            AcaoNotificacao.VER_RESUMO_DIA,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.ENTRE_JORNADAS,
            "Cuidado com retorno cedo demais",
            "Registrar entrada agora pode gerar inconsistência de intervalo entre jornadas.",
            AcaoNotificacao.REGISTRAR_ENTRADA,
            AcaoNotificacao.JUSTIFICAR,
            SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.ENTRE_JORNADAS,
            "Seu descanso também conta",
            "{nome}, falta {tempoRestante} para completar o intervalo mínimo entre jornadas.",
            AcaoNotificacao.VER_JORNADA,
            severidade = SeveridadeNotificacao.ALERTA
        )
    )

    /**
     * Atribui `id` (`<tipo minúsculo>_<001..>`, pela ordem de declaração) e o tom,
     * conforme [IdsEngracadosEmbutidos].
     */
    private fun List<ModeloMensagemNotificacao>.comIdETom(): List<ModeloMensagemNotificacao> {
        val contagem = mutableMapOf<TipoNotificacaoPonto, Int>()
        return map { modelo ->
            val numero = (contagem[modelo.tipo] ?: 0) + 1
            contagem[modelo.tipo] = numero
            val id = "${modelo.tipo.name.lowercase()}_${numero.toString().padStart(3, '0')}"
            modelo.copy(
                id = id,
                tom = if (id in IdsEngracadosEmbutidos) TomMensagem.ENGRACADO else TomMensagem.SERIO
            )
        }
    }

    private fun m(
        tipo: TipoNotificacaoPonto,
        titulo: String,
        corpo: String,
        acaoPrincipal: AcaoNotificacao,
        acaoSecundaria: AcaoNotificacao? = null,
        severidade: SeveridadeNotificacao = SeveridadeNotificacao.LEMBRETE
    ) = ModeloMensagemNotificacao(
        tipo = tipo,
        titulo = titulo,
        corpo = corpo,
        severidade = severidade,
        acaoPrincipal = acaoPrincipal,
        acaoSecundaria = acaoSecundaria
    )
}
