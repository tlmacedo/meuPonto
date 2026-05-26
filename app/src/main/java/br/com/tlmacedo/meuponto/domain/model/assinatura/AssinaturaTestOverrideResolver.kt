package br.com.tlmacedo.meuponto.domain.model.assinatura

import java.time.LocalDateTime

object AssinaturaTestOverrideResolver {

    fun resolver(
        assinaturaReal: AssinaturaUsuario,
        planoOverride: PlanoAssinatura?,
        overrideHabilitado: Boolean,
        agora: LocalDateTime = LocalDateTime.now()
    ): AssinaturaUsuario {
        if (!overrideHabilitado || planoOverride == null) return assinaturaReal

        return AssinaturaUsuario(
            usuarioId = assinaturaReal.usuarioId,
            plano = planoOverride,
            ativa = true,
            origem = OrigemAssinatura.ADMIN,
            iniciouEm = assinaturaReal.iniciouEm,
            expiraEm = null,
            atualizadoEm = agora
        )
    }
}
