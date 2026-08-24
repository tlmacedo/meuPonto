package br.com.tlmacedo.meuponto.domain.model.assinatura

/**
 * Enquanto o app estiver na série de versões 1.2.x, todo usuário tem acesso premium
 * liberado, independentemente de ter uma assinatura real ativa. O bloqueio volta a
 * valer a partir da série 2.x.x.
 */
object PremiumPromocionalResolver {

    fun versaoElegivel(versionName: String): Boolean = versionName.startsWith("1.2.")

    fun resolver(assinaturaReal: AssinaturaUsuario, versionName: String): AssinaturaUsuario {
        if (!versaoElegivel(versionName)) return assinaturaReal
        if (assinaturaReal.isPremiumAtivo) return assinaturaReal

        return assinaturaReal.copy(
            plano = PlanoAssinatura.PREMIUM,
            ativa = true,
            origem = OrigemAssinatura.PROMOCIONAL,
            expiraEm = null
        )
    }
}
