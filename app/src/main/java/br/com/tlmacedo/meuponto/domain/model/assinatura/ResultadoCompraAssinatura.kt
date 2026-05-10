package br.com.tlmacedo.meuponto.domain.model.assinatura

/**
 * Resultado de uma tentativa de iniciar ou concluir fluxo de compra.
 *
 * Evita que a UI trate todos os erros do Google Play Billing como um simples Boolean.
 */
sealed interface ResultadoCompraAssinatura {

    val mensagemUsuario: String?

    data object Iniciada : ResultadoCompraAssinatura {
        override val mensagemUsuario: String? = null
    }

    data object Cancelada : ResultadoCompraAssinatura {
        override val mensagemUsuario: String =
            "Compra cancelada. Nenhuma cobrança foi realizada."
    }

    data object ServicoIndisponivel : ResultadoCompraAssinatura {
        override val mensagemUsuario: String =
            "A Google Play está temporariamente indisponível. Tente novamente em instantes."
    }

    data object BillingIndisponivel : ResultadoCompraAssinatura {
        override val mensagemUsuario: String =
            "Compras pela Google Play não estão disponíveis neste dispositivo ou conta."
    }

    data object ProdutoIndisponivel : ResultadoCompraAssinatura {
        override val mensagemUsuario: String =
            "Este plano ainda não está disponível para compra. Tente novamente mais tarde."
    }

    data object ProdutoJaComprado : ResultadoCompraAssinatura {
        override val mensagemUsuario: String =
            "Este plano já está associado à sua conta. Use Restaurar compra para atualizar o status."
    }

    data object NaoIniciada : ResultadoCompraAssinatura {
        override val mensagemUsuario: String =
            "Não foi possível abrir a compra pela Google Play. Verifique sua conexão e tente novamente."
    }

    data class Erro(
        val codigo: Int? = null,
        val detalhe: String? = null
    ) : ResultadoCompraAssinatura {
        override val mensagemUsuario: String =
            "Não foi possível iniciar a compra. Tente novamente mais tarde."
    }
}
