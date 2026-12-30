package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto

/**
 * Frases dos casos de uso de ponto mostradas à pessoa (C-88): registrar, excluir, apagar de vez e restaurar
 * da lixeira. A frase de cada chave fica em `res/values/strings_dom_ponto.xml`, ligada por `TabelaTextosPonto`.
 *
 * Texto GRAVADO não passa por aqui: os motivos de auditoria (`RestaurarPontoUseCase`,
 * `ExcluirPontoPermanenteUseCase`) e as frases "Lembretes bloqueados: …" do resumo do dia (gravadas na lista
 * de notificações do dia) continuam em português fixo, no próprio código.
 */
enum class TextoPonto : ChaveTexto {
    // Registrar
    /** Argumento: o limite de horas extras sem comentário, em minutos (Int). */
    OBSERVACAO_OBRIGATORIA_HORA_EXTRA,

    /** Argumentos: o tipo do ponto (`TipoPonto.texto()`) e a hora registrada ("HH:mm"). */
    REGISTRADA_AS,

    /** Argumentos: o tipo do ponto (`TipoPonto.texto()`), a hora registrada e a hora considerada ("HH:mm"). */
    REGISTRADA_AS_COM_CONSIDERADA,

    /** Argumento: a causa (`Throwable.comoArgumento()`). */
    REGISTRAR_FALHOU,

    /** Aviso curto dos canais sem tela de registro (widget e registro rápido). */
    INTERVALO_MINIMO,

    // Excluir
    MOTIVO_EXCLUSAO_OBRIGATORIO,
    MOTIVO_EXCLUSAO_CURTO,

    /** Argumento: a causa (`Throwable.comoArgumento()`). */
    EXCLUIR_FALHOU,

    // Lixeira: apagar de vez e restaurar
    /** Argumento: o id do ponto (Long). */
    NAO_ENCONTRADO,
    NAO_ESTA_NA_LIXEIRA,

    /** Argumentos: a hora do ponto que já existe ("HH:mm") e o intervalo mínimo em minutos (Long). */
    RESTAURACAO_EM_CONFLITO,

    /** Começa em minúscula de propósito: a Lixeira a põe depois de "Erro ao restaurar: ". */
    FOTO_NAO_RECUPERADA,
}
