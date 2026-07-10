// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/service/ChamadoIdentificadorServiceImpl.kt
package br.com.tlmacedo.meuponto.data.service

import br.com.tlmacedo.meuponto.domain.service.ChamadoIdentificadorService
import java.security.MessageDigest
import java.time.Instant
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChamadoIdentificadorServiceImpl @Inject constructor() : ChamadoIdentificadorService {

    private val formatter = DateTimeFormatter.ofPattern("yyyyMMdd")

    override fun gerar(usuarioEmail: String, deviceModel: String, installationId: String): String {
        val data = LocalDateTime.now().format(formatter)
        val agora = Instant.now()
        val entrada =
            "$installationId|$usuarioEmail|$deviceModel|${agora.toEpochMilli()}|${System.nanoTime()}"
        val sufixo = MessageDigest.getInstance("SHA-256")
            .digest(entrada.toByteArray())
            .joinToString("") { "%02X".format(it) }
            .take(8)
        return "CHM-$data-$sufixo"
    }
}
