package br.com.tlmacedo.meuponto.domain.usecase.jornada

import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto

/**
 * Textos de jornada e de versão de jornada (C-88, PR 3). A frase fica em `strings_dom_jornada.xml`; o domínio
 * só devolve a chave.
 */
enum class TextoJornada : ChaveTexto {
    // Falhas dos casos de uso de versão de jornada (antes: `VersaoJornadaException`).
    EMPREGO_NAO_ENCONTRADO,
    VERSAO_NAO_ENCONTRADA,
    UNICA_VERSAO,

    /** Argumentos: o número da versão que conflita (Int) e o período dela (`VersaoJornada.textoPeriodo`). */
    SOBREPOSICAO_DATAS,

    /** Argumento: a mensagem crua de uma exceção inesperada, mostrada sem frase em volta. */
    ERRO_COM_MENSAGEM,
    ERRO_DESCONHECIDO,

    // Faixas da simulação de pagamento (`LimitesSimulacao.validar`). Argumentos: mínimo, máximo e valor recebido (Int).
    SIMULACAO_DIVISOR_FORA_DA_FAIXA,
    SIMULACAO_ADICIONAL_HORA_EXTRA_FORA_DA_FAIXA,
    SIMULACAO_ADICIONAL_NOTURNO_FORA_DA_FAIXA,

    // Textos de tela da versão (`VersaoJornada.textoPeriodo` e `textoTitulo`).
    /** Argumentos: início e fim, já formatados (dd/MM/yyyy). */
    PERIODO_COM_FIM,

    /** Argumento: o início, já formatado (dd/MM/yyyy). */
    PERIODO_EM_DIANTE,

    /** Argumento: o número da versão (Int). */
    TITULO,

    /** Argumentos: o número da versão (Int) e a descrição (digitada pela pessoa ou gravada pelo app). */
    TITULO_COM_DESCRICAO,

    // Erros de `ValidarVersaoJornadaUseCase`. O nome de cada constante é o código que o erro já tinha
    // (`ErroValidacao.codigo`): não renomear.
    JORNADA_INVALIDA,
    INTERVALO_INVALIDO,
    DIA_INICIO_INVALIDO,
    PERIODO_BANCO_INVALIDO,
    CARGA_HORARIA_INVALIDA,
    TURNO_MAXIMO_INVALIDO,
    DATA_FIM_ANTERIOR_INICIO,
}
