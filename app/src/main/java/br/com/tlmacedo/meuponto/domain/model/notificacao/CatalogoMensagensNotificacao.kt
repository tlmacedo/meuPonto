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
            "{nome}, o expediente está vindo",
            "Faltam {minutos} para as {horarioEntrada}. Termine o café com dignidade: o ponto não se registra sozinho.",
            AcaoNotificacao.REGISTRAR_ENTRADA,
            AcaoNotificacao.ADIAR_LEMBRETE
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_ANTES,
            "Entrada em {minutos}",
            "Sua entrada em {empresaApelido} está prevista para as {horarioEntrada}. Registre assim que chegar.",
            AcaoNotificacao.REGISTRAR_ENTRADA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_ANTES,
            "Seu ponto também acordou cedo",
            "Ele já está aqui, pontual e sem café, esperando você registrar a entrada às {horarioEntrada}. Faltam {minutos}.",
            AcaoNotificacao.REGISTRAR_ENTRADA,
            AcaoNotificacao.VER_JORNADA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_ANTES,
            "Bom dia, {nome}",
            "Sua jornada começa às {horarioEntrada}. Quando estiver pronto, registre a entrada.",
            AcaoNotificacao.REGISTRAR_ENTRADA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_ANTES,
            "Contagem regressiva, versão sofrida",
            "{minutos} para a entrada. Dá tempo de olhar o celular mais uma vez, mas o ponto já está de olho.",
            AcaoNotificacao.REGISTRAR_ENTRADA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_ANTES,
            "Primeiro registro do dia",
            "Faltam {minutos} para a entrada das {horarioEntrada}. Esse registro abre o cálculo da sua jornada.",
            AcaoNotificacao.REGISTRAR_ENTRADA,
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_ANTES,
            "Spoiler: o expediente vai começar",
            "Às {horarioEntrada}, com ou sem vontade. Faltam {minutos}; chegue e registre a entrada antes que o relógio comece a rir.",
            AcaoNotificacao.REGISTRAR_ENTRADA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_ANTES,
            "Quase no horário",
            "Entrada às {horarioEntrada}, em {minutos}. Registrar na hora evita ajustes depois.",
            AcaoNotificacao.REGISTRAR_ENTRADA
        )
    )

    private fun entradaNoHorario() = listOf(
        m(
            TipoNotificacaoPonto.ENTRADA_NO_HORARIO,
            "Hora de registrar a entrada",
            "{nome}, sua jornada começa agora, às {horarioEntrada}. Registre a entrada.",
            AcaoNotificacao.REGISTRAR_ENTRADA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_NO_HORARIO,
            "É agora. Sem plot twist.",
            "São {horarioEntrada}, o expediente começou e o ponto continua exatamente onde você o deixou. Um toque e você fica oficialmente presente.",
            AcaoNotificacao.REGISTRAR_ENTRADA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_NO_HORARIO,
            "Seu dia de trabalho começou",
            "Entrada prevista para {horarioEntrada}. Registre para iniciar o cálculo da jornada.",
            AcaoNotificacao.REGISTRAR_ENTRADA,
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_NO_HORARIO,
            "O ponto não bate sozinho",
            "Já tentamos esperar sentados. Nada. São {horarioEntrada}: toque para registrar a entrada.",
            AcaoNotificacao.REGISTRAR_ENTRADA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_NO_HORARIO,
            "Hora oficial da entrada",
            "{nome}, registre a entrada agora, às {horarioEntrada}, para manter o cálculo correto.",
            AcaoNotificacao.REGISTRAR_ENTRADA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_NO_HORARIO,
            "Presença confirmada. Quase.",
            "Falta só um toque seu. O resto do dia o app calcula; a parte de chegar, infelizmente, continua com você.",
            AcaoNotificacao.REGISTRAR_ENTRADA,
            AcaoNotificacao.VER_JORNADA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_NO_HORARIO,
            "Chegou o grande momento",
            "Segure a emoção, {nome}: são {horarioEntrada} e o ponto espera o seu toque. Nada de aplausos.",
            AcaoNotificacao.REGISTRAR_ENTRADA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_NO_HORARIO,
            "É agora, {nome}",
            "Horário de entrada atingido. Registre o ponto para iniciar sua jornada.",
            AcaoNotificacao.REGISTRAR_ENTRADA
        )
    )

    private fun entradaDepois() = listOf(
        m(
            TipoNotificacaoPonto.ENTRADA_DEPOIS,
            "Entrada não registrada, {nome}",
            "O horário previsto era {horarioEntrada}. Registre agora para evitar inconsistência na jornada.",
            AcaoNotificacao.REGISTRAR_ENTRADA,
            AcaoNotificacao.JUSTIFICAR,
            SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_DEPOIS,
            "Passou do horário de entrada",
            "Sua entrada estava prevista para {horarioEntrada}. Ainda dá para registrar e manter o histórico organizado.",
            AcaoNotificacao.REGISTRAR_ENTRADA,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_DEPOIS,
            "Não encontramos sua entrada",
            "Não há registro de entrada hoje. Quer registrar agora?",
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
            "Jornada sem entrada no app",
            "Sem o registro de entrada, o cálculo do dia fica incompleto. Registre ou justifique.",
            AcaoNotificacao.REGISTRAR_ENTRADA,
            AcaoNotificacao.VER_RESUMO_DIA,
            SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_DEPOIS,
            "Atraso na entrada",
            "Entrada prevista: {horarioEntrada}. O horário registrado pode alterar o saldo do dia.",
            AcaoNotificacao.REGISTRAR_ENTRADA,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_DEPOIS,
            "Seu ponto ainda está fechado",
            "{nome}, sua entrada de hoje ainda não foi registrada. Resolva agora para não acumular ajustes.",
            AcaoNotificacao.REGISTRAR_ENTRADA,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.ENTRADA_DEPOIS,
            "Entrada atrasada",
            "Se você já começou a trabalhar, registre a entrada para manter a jornada rastreável.",
            AcaoNotificacao.REGISTRAR_ENTRADA,
            AcaoNotificacao.JUSTIFICAR,
            SeveridadeNotificacao.ALERTA
        )
    )

    private fun saidaIntervaloAntes() = listOf(
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_ANTES,
            "Intervalo em {minutos}",
            "{nome}, sua saída para o intervalo está prevista para as {horarioSaidaIntervalo}.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_ANTES,
            "O almoço está chegando",
            "Faltam {minutos}. O estômago já sabe; resta avisar o ponto, que não adivinha.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_ANTES,
            "Pausa programada em breve",
            "Saída para o intervalo prevista às {horarioSaidaIntervalo}. Você já trabalhou {tempoTrabalhado}.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO,
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_ANTES,
            "{minutos} para a liberdade condicional",
            "Seu intervalo começa às {horarioSaidaIntervalo}. Aguente mais um pouco: o prato não vai a lugar nenhum.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_ANTES,
            "Primeiro turno quase no fim",
            "Saída para o intervalo prevista às {horarioSaidaIntervalo}. Registre quando sair.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_ANTES,
            "Fome detectada (por nós)",
            "Faltam {minutos} para o intervalo. Já são {tempoTrabalhado} de trabalho; café não conta como almoço.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_ANTES,
            "Prepare a pausa",
            "{nome}, faltam {minutos} para registrar a saída para o intervalo.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_ANTES,
            "O relógio e o estômago combinaram",
            "Em {minutos} começa o intervalo. Só não saia sem registrar: o ponto não aceita \"fui ali e já volto\" como comprovante.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO
        )
    )

    private fun saidaIntervaloNoHorario() = listOf(
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_NO_HORARIO,
            "Hora do intervalo, {nome}",
            "Registre a saída para o intervalo agora.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_NO_HORARIO,
            "Almoço autorizado pelo relógio",
            "São {horarioSaidaIntervalo}: pode sair. Mas registre antes, porque o ponto tem memória e nenhuma boa vontade.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_NO_HORARIO,
            "Intervalo iniciado",
            "{nome}, registre a saída para o intervalo de {tempoIntervalo}.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_NO_HORARIO,
            "Fome oficial declarada",
            "O intervalo começou às {horarioSaidaIntervalo}. Toque no ponto e vá almoçar como uma pessoa civilizada.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO,
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_NO_HORARIO,
            "Hora de respirar",
            "Registre a saída para o intervalo e aproveite a pausa.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_NO_HORARIO,
            "O app liberou você",
            "Pausa de {tempoIntervalo}. Registre a saída e aproveite: o trabalho espera, ele é paciente e não tem para onde ir.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_NO_HORARIO,
            "Fechando o primeiro turno",
            "Registre a saída para o intervalo para calcular corretamente o tempo trabalhado.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_NO_HORARIO,
            "Pausa. Registro. Almoço. Nessa ordem.",
            "A ordem importa, {nome}: primeiro o toque no ponto, depois o prato.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO
        )
    )

    private fun saidaIntervaloDepois() = listOf(
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_DEPOIS,
            "Saída para o intervalo não registrada",
            "{nome}, sua saída estava prevista para as {horarioSaidaIntervalo}.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO,
            AcaoNotificacao.JUSTIFICAR,
            SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_DEPOIS,
            "Você ainda está no primeiro turno",
            "Já passaram {minutos} do horário previsto para o intervalo.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_DEPOIS,
            "Pausa pendente",
            "Não encontramos a saída para o intervalo. Isso pode afetar o cálculo da jornada.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO,
            AcaoNotificacao.VER_RESUMO_DIA,
            SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_DEPOIS,
            "Intervalo atrasado",
            "{nome}, se você já iniciou a pausa, registre a saída para o intervalo.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_DEPOIS,
            "Atenção ao intervalo",
            "O horário previsto era {horarioSaidaIntervalo}. Manter o registro correto evita inconsistências.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO,
            AcaoNotificacao.JUSTIFICAR,
            SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_DEPOIS,
            "Intervalo sem registro",
            "Se você saiu para almoçar, registre a saída para manter o ponto correto.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_DEPOIS,
            "Ponto aguardando a pausa",
            "Sem a saída para o intervalo, o app considera que você continua trabalhando.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_INTERVALO_DEPOIS,
            "Intervalo passou do horário",
            "{nome}, o intervalo estava previsto há {minutos}. Registre para não distorcer o cálculo do dia.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO,
            severidade = SeveridadeNotificacao.ALERTA
        )
    )

    private fun voltaIntervaloAntes() = listOf(
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_ANTES,
            "Retorno em {minutos}",
            "{nome}, sua volta do intervalo está prevista para as {horarioVoltaIntervalo}.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_ANTES,
            "O intervalo está acabando",
            "Faltam {minutos} para a volta. Dá tempo de uma última olhada no celular; só uma, a gente sabe como é.",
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
            "Fim da pausa se aproximando",
            "Seu retorno é às {horarioVoltaIntervalo}. Pode começar a lamentar, mas faça isso a caminho da mesa.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_ANTES,
            "Pausa na reta final",
            "{nome}, faltam {minutos} para o fim do intervalo de {tempoIntervalo}.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_ANTES,
            "Quase hora de voltar",
            "Retorno previsto às {horarioVoltaIntervalo}. Volte e registre, para o app não concluir que você fugiu de vez.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_ANTES,
            "Preparando o retorno",
            "Em {minutos} termina seu intervalo previsto. Registre a volta ao chegar.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO,
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_ANTES,
            "A soneca pós-almoço pede desculpas",
            "Seu intervalo termina em {minutos}. O sono depois do almoço é compreensível, mas não é justificativa aceita pelo ponto.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO
        )
    )

    private fun voltaIntervaloNoHorario() = listOf(
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_NO_HORARIO,
            "Hora de voltar, {nome}",
            "Registre a volta do intervalo agora.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_NO_HORARIO,
            "Intervalo encerrado. Oficialmente.",
            "São {horarioVoltaIntervalo}. A parte boa do dia acabou, mas o ponto continua: registre a volta.",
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
            "O app sentiu sua falta",
            "Ficou aqui, sozinho, olhando para o relógio. Registre a volta do intervalo.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO,
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_NO_HORARIO,
            "De volta ao expediente",
            "Toque para registrar sua volta do intervalo e retomar o cálculo da jornada.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_NO_HORARIO,
            "A mesa está esperando",
            "Ela não disse nada, mas está claramente chateada. Registre a volta do intervalo, {nome}.",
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
            "Fim da pausa, começo do problema",
            "Brincadeira. Mas registre a volta: sem ela, o ponto acha que o almoço virou ano sabático.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO
        )
    )

    private fun voltaIntervaloDepois() = listOf(
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_DEPOIS,
            "Volta do intervalo não registrada",
            "{nome}, sua volta estava prevista para as {horarioVoltaIntervalo}.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO,
            AcaoNotificacao.JUSTIFICAR,
            SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_DEPOIS,
            "Passou do retorno previsto",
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
            "{nome}, você pode ainda estar dentro da tolerância de retorno. Registre a volta para manter tudo correto.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_DEPOIS,
            "Intervalo mais longo que o previsto",
            "Sua volta passou do horário previsto e isso pode afetar o saldo do dia.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO,
            AcaoNotificacao.JUSTIFICAR,
            SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_DEPOIS,
            "O intervalo já terminou",
            "Se você voltou ao trabalho, registre o retorno agora.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_DEPOIS,
            "Volta atrasada",
            "Retorno previsto: {horarioVoltaIntervalo}. O horário registrado pode gerar diferença no cálculo.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.VOLTA_INTERVALO_DEPOIS,
            "Intervalo ainda em aberto",
            "{nome}, registre a volta para o app não considerar que você continua no intervalo.",
            AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO,
            severidade = SeveridadeNotificacao.ALERTA
        )
    )

    private fun saidaCasaAntes() = listOf(
        m(
            TipoNotificacaoPonto.SAIDA_CASA_ANTES,
            "Reta final, {nome}",
            "Faltam {minutos} para a saída prevista às {horarioSaida}.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_ANTES,
            "Resumo parcial do dia",
            "Saldo até agora: {saldoDia}. O app faz a conta direitinho; falta só você chegar às {horarioSaida} sem desistir.",
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_ANTES,
            "Falta pouco para a liberdade",
            "{minutos} para encerrar a jornada. O sofá já está esquentando; só falta você fingir produtividade até lá.",
            AcaoNotificacao.REGISTRAR_SAIDA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_ANTES,
            "Últimos minutos",
            "{nome}, sua saída está prevista para as {horarioSaida}. Registre ao encerrar.",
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
            "Contagem regressiva oficial",
            "Faltam {minutos} para a saída. Olhar o relógio a cada minuto não acelera nada, mas ninguém te julga.",
            AcaoNotificacao.REGISTRAR_SAIDA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_ANTES,
            "O fim está próximo (do expediente)",
            "Aguente firme: faltam {minutos} e você já trabalhou {tempoTrabalhado}. Seu eu do futuro agradece, e o sofá também.",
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
            "Sua saída prevista é agora, às {horarioSaida}. Registre para fechar a jornada.",
            AcaoNotificacao.REGISTRAR_SAIDA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_NO_HORARIO,
            "Jornada concluída",
            "Você chegou ao horário previsto de saída. Registre para fechar o dia.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_NO_HORARIO,
            "Missão cumprida. Sem medalha.",
            "O app só consegue oferecer um toque e o saldo final do dia. Registre a saída.",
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
            "São {horarioSaida}. Registre a saída antes que apareça um \"só uma coisinha rápida\".",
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
            "Literalmente. São {horarioSaida}: toque no botão e vá viver a vida, {nome}.",
            AcaoNotificacao.REGISTRAR_SAIDA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_NO_HORARIO,
            "Encerramento liberado",
            "O expediente acabou, mas o ponto só acredita se você registrar. Desconfiado, porém justo.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            AcaoNotificacao.VER_RESUMO_DIA
        )
    )

    private fun saidaCasaDepois() = listOf(
        m(
            TipoNotificacaoPonto.SAIDA_CASA_DEPOIS,
            "Passou do horário de saída",
            "{nome}, sua saída estava prevista para as {horarioSaida}. O tempo extra pode impactar o saldo do dia.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            AcaoNotificacao.VER_RESUMO_DIA,
            SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_DEPOIS,
            "Jornada ainda aberta",
            "Já passaram {minutos} da saída prevista. Registre a saída quando finalizar.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_DEPOIS,
            "Hora extra em andamento",
            "Sua jornada segue aberta depois do horário previsto. Saldo parcial: {saldoDia}.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            AcaoNotificacao.VER_RESUMO_DIA,
            SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_DEPOIS,
            "Expediente além do previsto",
            "Se você já terminou, registre a saída para evitar um cálculo maior que o real.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_DEPOIS,
            "Saída pendente",
            "{nome}, não encontramos a saída de hoje. Quer registrar agora?",
            AcaoNotificacao.REGISTRAR_SAIDA,
            AcaoNotificacao.JUSTIFICAR,
            SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_DEPOIS,
            "Atenção ao fechamento",
            "A jornada segue aberta depois das {horarioSaida}. O app continua contando esse tempo.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            AcaoNotificacao.VER_RESUMO_DIA,
            SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_DEPOIS,
            "Ainda trabalhando?",
            "Se sim, seguimos contando. Se não, registre a saída para o banco de horas refletir a realidade.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SAIDA_CASA_DEPOIS,
            "Ponto aberto há mais tempo",
            "A saída prevista passou há {minutos}. Verifique se você esqueceu de fechar o dia.",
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
            "Seu tempo trabalhado chegou a {tempoTrabalhado}. Registre a saída quando encerrar.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.JORNADA_COMPLETA,
            "Parabéns, você cumpriu o combinado",
            "{tempoTrabalhado} trabalhados, como previsto. Ninguém vai te dar medalha, mas o app anotou.",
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
            "O relógio e você agora estão quites",
            "Carga horária batida, saldo do dia: {saldoDia}. O resto é só gratidão (e talvez uma volta ao sofá).",
            AcaoNotificacao.REGISTRAR_SAIDA,
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.JORNADA_COMPLETA,
            "Carga horária batida",
            "Você chegou ao tempo planejado para hoje. Se encerrar agora, o cálculo fica correto.",
            AcaoNotificacao.REGISTRAR_SAIDA
        ),
        m(
            TipoNotificacaoPonto.JORNADA_COMPLETA,
            "Missão cumprida, versão burocrática",
            "{tempoTrabalhado} trabalhados. Sem fogos, sem confete: só um saldo de {saldoDia} e a sensação do dever cumprido, {nome}.",
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.JORNADA_COMPLETA,
            "Deu bom no relógio",
            "Você atingiu a carga do dia. O ponto está feliz, e isso é raro de ver.",
            AcaoNotificacao.VER_RESUMO_DIA
        )
    )

    private fun saldoPositivo() = listOf(
        m(
            TipoNotificacaoPonto.SALDO_POSITIVO,
            "Saldo positivo, {nome}",
            "Seu banco de horas está em {saldoBanco}.",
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
            "O banco finalmente te deve",
            "Saldo de {saldoBanco}. Uma inversão rara e merecida: dessa vez, o crédito é seu.",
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
            "Banco de horas em {saldoBanco}. Pequena vitória administrativa, a maior que o expediente permite.",
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.SALDO_POSITIVO,
            "Saldo em alta",
            "Seu banco de horas ganhou reforço hoje. Saldo atual: {saldoBanco}.",
            AcaoNotificacao.VER_BANCO_HORAS
        ),
        m(
            TipoNotificacaoPonto.SALDO_POSITIVO,
            "Hora extra: o investimento que ninguém pediu",
            "O banco de horas rende {saldoBanco}. Não paga boleto, mas compra uma folga.",
            AcaoNotificacao.VER_RESUMO_DIA
        ),
        m(
            TipoNotificacaoPonto.SALDO_POSITIVO,
            "{nome}, você está no azul",
            "Saldo de {saldoBanco}. O banco está tão positivo que quase dá vontade de continuar trabalhando. Quase.",
            AcaoNotificacao.VER_BANCO_HORAS
        )
    )

    private fun saldoNegativo() = listOf(
        m(
            TipoNotificacaoPonto.SALDO_NEGATIVO,
            "Saldo negativo, {nome}",
            "Seu banco de horas está em {saldoBanco}. Confira o resumo para entender o impacto.",
            AcaoNotificacao.VER_RESUMO_DIA,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SALDO_NEGATIVO,
            "Banco de horas negativo",
            "O saldo atual é de {saldoBanco}. Compense com calma e acompanhe o resumo.",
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
            "Saldo abaixo do previsto",
            "Seu saldo está em {saldoBanco}. Confira se algum registro ficou faltando.",
            AcaoNotificacao.VER_RESUMO_DIA,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SALDO_NEGATIVO,
            "Jornada abaixo do previsto",
            "O dia gerou diferença negativa. Saldo do dia: {saldoDia}.",
            AcaoNotificacao.VER_RESUMO_DIA,
            AcaoNotificacao.JUSTIFICAR,
            SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SALDO_NEGATIVO,
            "Hora de revisar o ponto",
            "O saldo ficou negativo. Pode haver atraso, saída antecipada ou registro pendente.",
            AcaoNotificacao.VER_RESUMO_DIA,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.SALDO_NEGATIVO,
            "Acompanhe seu saldo",
            "{nome}, o saldo atual está negativo: {saldoBanco}. Quanto antes você conferir, mais fácil é ajustar.",
            AcaoNotificacao.VER_BANCO_HORAS,
            severidade = SeveridadeNotificacao.ALERTA
        )
    )

    private fun turnoMaximo() = listOf(
        m(
            TipoNotificacaoPonto.TURNO_MAXIMO_SEM_INTERVALO_PROXIMO,
            "Intervalo recomendado em breve",
            "{nome}, você está perto de {limiteTurnoSemIntervalo} de trabalho sem intervalo.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO,
            severidade = SeveridadeNotificacao.CRITICA
        ),
        m(
            TipoNotificacaoPonto.TURNO_MAXIMO_SEM_INTERVALO_PROXIMO,
            "Pausa no radar",
            "Seu turno contínuo já está em {tempoTrabalhado}. Planeje o intervalo.",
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
            "Hora de fazer uma pausa",
            "Você está perto do limite de trabalho contínuo. Registre a saída para o intervalo.",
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
            "Limite de turno próximo",
            "Seu tempo contínuo está perto do máximo permitido: {limiteTurnoSemIntervalo}.",
            AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO,
            severidade = SeveridadeNotificacao.CRITICA
        ),
        m(
            TipoNotificacaoPonto.TURNO_MAXIMO_SEM_INTERVALO_PROXIMO,
            "O limite está chegando",
            "{nome}, você está quase no limite sem intervalo. Uma pausa planejada evita inconsistências.",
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
            "Perto do teto do dia",
            "Continuar pode exceder a jornada máxima configurada.",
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
            "Cuidado com o excesso de jornada",
            "Falta pouco para atingir {limiteJornadaDia}. Acompanhe antes de ultrapassar.",
            AcaoNotificacao.VER_RESUMO_DIA,
            severidade = SeveridadeNotificacao.CRITICA
        ),
        m(
            TipoNotificacaoPonto.JORNADA_MAXIMA_PROXIMA,
            "Jornada longa hoje",
            "Seu dia já soma {tempoTrabalhado}. O limite configurado é {limiteJornadaDia}.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            severidade = SeveridadeNotificacao.CRITICA
        ),
        m(
            TipoNotificacaoPonto.JORNADA_MAXIMA_PROXIMA,
            "Hora de avaliar o encerramento",
            "Você está perto do limite diário. Se já terminou, registre a saída.",
            AcaoNotificacao.REGISTRAR_SAIDA,
            severidade = SeveridadeNotificacao.CRITICA
        ),
        m(
            TipoNotificacaoPonto.JORNADA_MAXIMA_PROXIMA,
            "Revise o fechamento do dia",
            "{nome}, sua jornada está quase no limite. Confira o resumo e registre a saída se terminou.",
            AcaoNotificacao.VER_RESUMO_DIA,
            AcaoNotificacao.REGISTRAR_SAIDA,
            SeveridadeNotificacao.CRITICA
        )
    )

    private fun entreJornadas() = listOf(
        m(
            TipoNotificacaoPonto.ENTRE_JORNADAS,
            "Descanso entre jornadas",
            "{nome}, a próxima entrada recomendada é depois de {proximaEntradaPermitida}.",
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
            "Entrada antes do descanso mínimo",
            "O descanso mínimo entre jornadas é de {tempoDescansoEntreJornadas}. Confira antes de registrar.",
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
            "Descanso em andamento",
            "Você ainda não completou {tempoDescansoEntreJornadas} desde a última saída.",
            AcaoNotificacao.VER_RESUMO_DIA,
            severidade = SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.ENTRE_JORNADAS,
            "Retorno cedo demais",
            "Registrar a entrada agora pode gerar inconsistência no intervalo entre jornadas.",
            AcaoNotificacao.REGISTRAR_ENTRADA,
            AcaoNotificacao.JUSTIFICAR,
            SeveridadeNotificacao.ALERTA
        ),
        m(
            TipoNotificacaoPonto.ENTRE_JORNADAS,
            "Seu descanso também conta",
            "{nome}, faltam {tempoRestante} para completar o intervalo mínimo entre jornadas.",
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
