// path: app/src/main/java/br/com/tlmacedo/meuponto/domain/service/ChamadoIdentificadorService.kt
package br.com.tlmacedo.meuponto.domain.service

interface ChamadoIdentificadorService {
    fun gerar(usuarioEmail: String, deviceModel: String, installationId: String): String
}
