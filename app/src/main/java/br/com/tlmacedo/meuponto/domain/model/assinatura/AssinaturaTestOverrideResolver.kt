package br.com.tlmacedo.meuponto.domain.model.assinatura

import timber.log.Timber

object AssinaturaTestOverrideResolver {
    fun combinar(assinatureReal: AssinaturaUsuario, overrideString: String?): AssinaturaUsuario {
        Timber.d("AssinaturaTestOverrideResolver: Combinando assinatura real com override=$overrideString")

        if (overrideString == null || overrideString == "REAL") {
            Timber.d("AssinaturaTestOverrideResolver: Usando assinatura real (sem override)")
            return assinatureReal
        }

        val planoCombinado = runCatching {
            PlanoAssinatura.valueOf(overrideString)
        }.getOrNull()

        if (planoCombinado == null) {
            Timber.w("AssinaturaTestOverrideResolver: Plano inválido: $overrideString, usando real")
            return assinatureReal
        }

        val resultado = assinatureReal.copy(
            plano = planoCombinado,
            origem = OrigemAssinatura.LOCAL
        )
        Timber.i("AssinaturaTestOverrideResolver: Assinatura combinada: plano=$planoCombinado (override=$overrideString)")
        return resultado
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
