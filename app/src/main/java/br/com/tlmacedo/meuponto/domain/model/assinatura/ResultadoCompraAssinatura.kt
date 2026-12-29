package br.com.tlmacedo.meuponto.domain.model.assinatura

import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.assinatura.TextoAssinatura

/**
 * Resultado de uma tentativa de iniciar ou concluir fluxo de compra.
 *
 * Evita que a UI trate todos os erros do Google Play Billing como um simples Boolean.
 */
sealed interface ResultadoCompraAssinatura {

    /** Frase para a pessoa, como chave (C-88): quem mostra resolve com o `ResolvedorTextos`. */
    val textoUsuario: TextoDominio?

    data object Iniciada : ResultadoCompraAssinatura {
        override val textoUsuario: TextoDominio? = null
    }

    data object Cancelada : ResultadoCompraAssinatura {
        override val textoUsuario: TextoDominio = TextoAssinatura.COMPRA_CANCELADA.texto()
    }

    data object ServicoIndisponivel : ResultadoCompraAssinatura {
        override val textoUsuario: TextoDominio = TextoAssinatura.SERVICO_INDISPONIVEL.texto()
    }

    data object BillingIndisponivel : ResultadoCompraAssinatura {
        override val textoUsuario: TextoDominio = TextoAssinatura.BILLING_INDISPONIVEL.texto()
    }

    data object ProdutoIndisponivel : ResultadoCompraAssinatura {
        override val textoUsuario: TextoDominio = TextoAssinatura.PRODUTO_INDISPONIVEL.texto()
    }

    data object ProdutoJaComprado : ResultadoCompraAssinatura {
        override val textoUsuario: TextoDominio = TextoAssinatura.PRODUTO_JA_COMPRADO.texto()
    }

    data object NaoIniciada : ResultadoCompraAssinatura {
        override val textoUsuario: TextoDominio = TextoAssinatura.COMPRA_NAO_ABRIU.texto()
    }

    data class Erro(
        val codigo: Int? = null,
        val detalhe: String? = null
    ) : ResultadoCompraAssinatura {
        override val textoUsuario: TextoDominio = TextoAssinatura.COMPRA_FALHOU.texto()
    }
}
