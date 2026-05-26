package br.com.tlmacedo.meuponto.domain.model.assinatura

object AssinaturaTestOverrideResolver {
    fun combinar(assinatureReal: AssinaturaUsuario, overrideString: String?): AssinaturaUsuario {
        if (overrideString == null || overrideString == "REAL") {
            return assinatureReal
        }

        val planoCombinado = runCatching {
            PlanoAssinatura.valueOf(overrideString)
        }.getOrNull() ?: return assinatureReal

        return assinatureReal.copy(
            plano = planoCombinado,
            origem = OrigemAssinatura.LOCAL
        )
    }
}
