package br.com.tlmacedo.meuponto.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Trava dos textos GRAVADOS de foto (C-88, PR 23): ficam em português fixo, no próprio código, e não podem
 * virar recurso nem mudar um caractere enquanto o plano dos gravados não chegar.
 *
 * - [FotoOrigem.descricao]: entra no motivo de auditoria do ponto e da ausência e no mapa de auditoria do ponto.
 *   Nenhuma tela lê; se uma tela precisar do rótulo, cria-se `rotuloRes()` à parte.
 * - [FotoComprovante.tipoPontoDescricao]: entra na descrição EXIF do arquivo compartilhado. A tela usa
 *   `tipoPontoRotuloRes()`.
 *
 * As guardas leem a fonte, sem compilar nada, como as de `GuardasTextoTest`.
 */
class TextoGravadoFotoTest {

    private val raiz = File("src/main/java/br/com/tlmacedo/meuponto")
    private val fontes: List<File> by lazy { raiz.walkTopDown().filter { it.extension == "kt" }.toList() }

    private fun caminho(arquivo: File): String = arquivo.relativeTo(raiz).invariantSeparatorsPath

    private fun fonte(arquivo: String): String = File(raiz, arquivo).also {
        assertTrue("fonte não encontrada: ${it.path}", it.isFile)
    }.readText()

    /** Linhas de código (fora de comentário) do arquivo que casam com a leitura. */
    private fun leituras(arquivo: File, leitura: Regex): Int = arquivo.readLines().count { linha ->
        val texto = linha.trim()
        leitura.containsMatchIn(texto) && !texto.startsWith("*") && !texto.startsWith("//") && !texto.startsWith("/*")
    }

    @Test
    fun `a descricao gravada da origem da foto continua igual`() {
        assertEquals(
            listOf("NENHUMA" to "Nenhuma", "CAMERA" to "Câmera", "GALERIA" to "Galeria", "EDITADA" to "Editada"),
            FotoOrigem.entries.map { it.name to it.descricao }
        )
    }

    @Test
    fun `os motivos de auditoria que levam a origem da foto continuam literais e iguais`() {
        assertTrue(
            fonte("data/repository/PontoRepositoryImpl.kt").contains(
                "motivo = if (fotoPath != null) \"Foto comprovante adicionada (\${fotoOrigem.descricao})\" " +
                        "else \"Foto comprovante removida\","
            )
        )
        val ausencia = fonte("data/repository/AusenciaRepositoryImpl.kt")
        assertTrue(ausencia.contains("\"Comprovante adicionado/editado (\${fotoOrigem.descricao})\""))
        assertTrue(ausencia.contains("\"Comprovante removido\""))
    }

    @Test
    fun `o mapa de auditoria do ponto leva a descricao gravada da origem`() {
        assertTrue(fonte("domain/model/Ponto.kt").contains("put(\"fotoOrigem\", fotoOrigem.descricao)"))
        val ponto = Ponto(
            empregoId = 1, dataHora = LocalDateTime.of(2026, 3, 11, 8, 0), horaConsiderada = LocalTime.of(8, 0),
            fotoOrigem = FotoOrigem.CAMERA
        )
        assertEquals("Câmera", ponto.toAuditMap()["fotoOrigem"])
    }

    @Test
    fun `descricao gravada da origem da foto so e lida nos arquivos conhecidos`() {
        assertTrue("fontes não encontradas: o caminho do teste mudou?", fontes.size > 100)
        // Arquivo → quantas linhas podem ler a descrição gravada. Uma linha a mais (ou arquivo novo) falha o teste.
        val permitidos = mapOf(
            // Motivo de auditoria da foto do ponto.
            "data/repository/PontoRepositoryImpl.kt" to 1,
            // Motivo de auditoria do comprovante da ausência.
            "data/repository/AusenciaRepositoryImpl.kt" to 1,
            // Mapa de auditoria do ponto (toAuditMap).
            "domain/model/Ponto.kt" to 1,
        )
        val leitura = Regex(
            """\b(fotoOrigem|origem|source|origemFoto)\??\.descricao\b|FotoOrigem(\.\w+)+\.descricao\b"""
        )
        val encontrados = fontes
            .filter { it.readText().contains("FotoOrigem") || it.readText().contains("fotoOrigem") }
            .associate { caminho(it) to leituras(it, leitura) }
            .filterValues { it > 0 }

        assertEquals("Leitura da descrição GRAVADA da origem da foto (para tela, crie rotuloRes())", permitidos, encontrados)
    }

    @Test
    fun `o tipo do ponto gravado na descricao do arquivo continua igual`() {
        fun foto(indice: Int) = FotoComprovante(
            pontoId = 1, empregoId = 1,
            data = LocalDate.of(2026, 3, 11), diaSemana = DayOfWeek.WEDNESDAY, hora = LocalTime.of(15, 16),
            indicePontoDia = indice, versaoJornada = 1, tipoJornadaDia = TipoJornadaDia.NORMAL,
            horasTrabalhadasDiaMinutos = 0, saldoDiaMinutos = 0, saldoBancoHorasMinutos = 0,
            fotoPath = "f.jpg", fotoTimestamp = Instant.EPOCH, fotoOrigem = FotoOrigem.CAMERA,
            fotoTamanhoBytes = 0, fotoHashSha256 = "x"
        )
        assertEquals("Entrada", foto(1).tipoPontoDescricao)
        assertEquals("Saída", foto(2).tipoPontoDescricao)
    }

    @Test
    fun `o tipo do ponto gravado so e lido pela descricao do arquivo`() {
        val leitores = fontes
            .associate { caminho(it) to leituras(it, Regex("""\.tipoPontoDescricao\b""")) }
            .filterValues { it > 0 }

        assertEquals(
            "Leitura de tipoPontoDescricao (texto GRAVADO; para tela, use tipoPontoRotuloRes())",
            mapOf("presentation/screen/settings/comprovantes/ComprovanteDetalhe.kt" to 1),
            leitores
        )
    }
}
