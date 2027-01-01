package br.com.tlmacedo.meuponto.data.local.restauracao

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.security.MessageDigest

/** Lista do pacote (C-122, spec §6.2, plano Tarefa 1.2). */
class ListaDoPacoteTest {

    @get:Rule
    val temporaria = TemporaryFolder()

    private val banco = BancoDaLista(tamanho = 4_096, sha256 = "ab".repeat(32), userVersion = 80)

    private val completa = ListaDoPacote(
        tipo = TipoPacote.COMPLETO,
        app = 41,
        banco = banco,
        arquivos = mapOf(
            "comprovantes/2026/a.jpg" to 10L,
            "comprovantes/com espaço e acentuação.jpg" to 0L,
            "logos/ponto;vírgula 100% \"certo\".png" to 7L,
            "chamados/quebra\nde\r\nlinha=1.txt" to 8L,
            "chamados/emoji 📷 e barra\\invertida" to 9L,
            "datastore/meuponto.preferences_pb" to 3_000_000_000L
        ),
        aoConcluir = setOf(AcaoAoConcluir.ONBOARDING_CONCLUIDO),
        criadoEm = "2026-12-30T21:15:00"
    )

    private fun arquivo(texto: String) = File(temporaria.root, "pacote.lista").apply { writeText(texto) }

    private fun ler(texto: String) = lerListaDoPacote(arquivo(texto))

    private fun exigirIlegivel(texto: String, caso: String) =
        assertWithMessage(caso).that(ler(texto)).isInstanceOf(LeituraDaLista.Ilegivel::class.java)

    /** Refaz o `fim`, para a recusa vir da regra testada, e não do hash. */
    private fun comFim(linhas: List<String>): String {
        val corpo = linhas.joinToString("") { "$it\n" }
        val sha = MessageDigest.getInstance("SHA-256").digest(corpo.toByteArray()).joinToString("") { "%02x".format(it) }
        return corpo + "fim=$sha\n"
    }

    private val linhasBoas = listOf(
        "formato=1", "tipo=COMPLETO", "app=41", "banco=4096;${"ab".repeat(32)};80", "arquivo=logos/l.png;5", "total=1"
    )

    @Test
    fun `ida e volta, com nomes dificeis`() {
        assertThat(ler(completa.comoTexto())).isEqualTo(LeituraDaLista.Lida(completa))

        val soBanco = ListaDoPacote(
            TipoPacote.SO_BANCO, 41, banco, emptyMap(),
            setOf(AcaoAoConcluir.LIMPAR_REFERENCIAS, AcaoAoConcluir.REFAZER_RECALCULOS, AcaoAoConcluir.ONBOARDING_CONCLUIDO)
        )
        assertThat(ler(soBanco.comoTexto())).isEqualTo(LeituraDaLista.Lida(soBanco))
    }

    /** O formato não pode mudar sem querer: uma versão futura do app precisa ler o que esta gravou (spec §6.2). */
    @Test
    fun `o texto gravado e o da spec`() {
        val lista = ListaDoPacote(
            TipoPacote.COMPLETO, 41, banco, mapOf("logos/a b;c.png" to 5L), setOf(AcaoAoConcluir.ONBOARDING_CONCLUIDO), "2026-12-30"
        )
        assertThat(lista.comoTexto()).isEqualTo(
            comFim(
                listOf(
                    "formato=1", "tipo=COMPLETO", "app=41", "criadoEm=2026-12-30", "aoConcluir=onboarding_concluido",
                    "banco=4096;${"ab".repeat(32)};80", "arquivo=logos/a%20b%3Bc.png;5", "total=1"
                )
            )
        )
        assertThat(ler(comFim(linhasBoas))).isInstanceOf(LeituraDaLista.Lida::class.java)
    }

    @Test
    fun `cortada em cada byte e ilegivel, inclusive sem a ultima quebra de linha`() {
        val bytes = completa.comoTexto().toByteArray()
        val alvo = File(temporaria.root, "cortada")
        for (tamanho in bytes.indices) {
            alvo.writeBytes(bytes.copyOf(tamanho))
            assertWithMessage("cortada em $tamanho").that(lerListaDoPacote(alvo)).isInstanceOf(LeituraDaLista.Ilegivel::class.java)
        }
    }

    @Test
    fun `byte trocado, linha trocada, repetida ou retirada e lixo no fim sao ilegiveis`() {
        val texto = completa.comoTexto()
        val bytes = texto.toByteArray()
        for (i in bytes.indices) {
            val alterado = bytes.copyOf().also { it[i] = (it[i].toInt() xor 1).toByte() }
            val alvo = File(temporaria.root, "alterada").apply { writeBytes(alterado) }
            assertWithMessage("byte $i").that(lerListaDoPacote(alvo)).isInstanceOf(LeituraDaLista.Ilegivel::class.java)
        }
        val linhas = texto.removeSuffix("\n").split("\n")
        for (i in 0 until linhas.size - 1) {
            exigirIlegivel((linhas.toMutableList().also { it.add(i, it.removeAt(i + 1)) }).joinToString("\n", postfix = "\n"), "troca $i")
            exigirIlegivel((linhas.toMutableList().also { it.add(i, it[i]) }).joinToString("\n", postfix = "\n"), "repete $i")
            exigirIlegivel((linhas.toMutableList().also { it.removeAt(i) }).joinToString("\n", postfix = "\n"), "retira $i")
        }
        exigirIlegivel(texto + "x", "lixo")
        exigirIlegivel(texto + "\n", "linha vazia")
        exigirIlegivel(texto + texto, "duas listas")
        exigirIlegivel("", "vazia")
    }

    /** O `fim` confere em todos: quem recusa é a regra do formato. */
    @Test
    fun `campo desconhecido, fora de ordem ou invalido e ilegivel mesmo com o fim certo`() {
        fun com(de: String, para: String?) = linhasBoas.mapNotNull { if (it == de) para else it }
        val ruins = mapOf(
            "formato desconhecido" to com("formato=1", "formato=2"),
            "sem formato" to com("formato=1", null),
            "tipo desconhecido" to com("tipo=COMPLETO", "tipo=OUTRO"),
            "app não numérico" to com("app=41", "app=x"),
            "app com zero à esquerda" to com("app=41", "app=041"),
            "total errado" to com("total=1", "total=2"),
            "sem total" to com("total=1", null),
            "sem banco" to com(linhasBoas[3], null),
            "banco sem versão" to com(linhasBoas[3], "banco=4096;${"ab".repeat(32)}"),
            "banco vazio" to com(linhasBoas[3], "banco=0;${"ab".repeat(32)};80"),
            "banco de versão 0" to com(linhasBoas[3], "banco=4096;${"ab".repeat(32)};0"),
            "sha curto" to com(linhasBoas[3], "banco=4096;abab;80"),
            "tamanho negativo" to com(linhasBoas[4], "arquivo=logos/l.png;-5"),
            "arquivo sem tamanho" to com(linhasBoas[4], "arquivo=logos/l.png"),
            "percentual quebrado" to com(linhasBoas[4], "arquivo=logos/%2;5"),
            "percentual desnecessário" to com(linhasBoas[4], "arquivo=logos/%6C.png;5"),
            "ação desconhecida" to linhasBoas.toMutableList().also { it.add(3, "aoConcluir=outra") },
            "ação repetida" to linhasBoas.toMutableList()
                .also { it.addAll(3, listOf("aoConcluir=onboarding_concluido", "aoConcluir=onboarding_concluido")) },
            "linha desconhecida" to linhasBoas.toMutableList().also { it.add(3, "outro=1") },
            "arquivo repetido" to linhasBoas.toMutableList().also { it.add(5, it[4]); it[6] = "total=2" },
            "pastas num pacote só com o banco" to com("tipo=COMPLETO", "tipo=SO_BANCO"),
            "ação de só banco em pacote completo" to linhasBoas.toMutableList().also { it.add(3, "aoConcluir=refazer_recalculos") }
        )
        for ((caso, linhas) in ruins) exigirIlegivel(comFim(linhas), caso)
    }

    @Test
    fun `caminho que sai das quatro pastas e recusado na leitura e na escrita`() {
        val ruins = listOf(
            "comprovantes/../../databases/meuponto.db", "../x", "/etc/passwd", "comprovantes", "comprovantes/", "comprovantes//a",
            "comprovantes/./a", "comprovantes/..", "banco/meuponto.db", "outra/a.jpg", ".trash/a", "", "comprovantes/a\u0000b"
        )
        for (caminho in ruins) {
            assertThrows(caminho, IllegalArgumentException::class.java) { completa.copy(arquivos = mapOf(caminho to 1L)) }
            val codificado = caminho.replace("\u0000", "%00")
            exigirIlegivel(comFim(linhasBoas.map { if (it.startsWith("arquivo=")) "arquivo=$codificado;5" else it }), caminho)
        }
        // Reticências no meio do nome não são caminho relativo.
        assertThat(completa.copy(arquivos = mapOf("logos/a..b" to 1L)).arquivos).hasSize(1)
    }

    @Test
    fun `ausente ou pasta no lugar do arquivo e ilegivel`() {
        assertThat(lerListaDoPacote(File(temporaria.root, "nada"))).isInstanceOf(LeituraDaLista.Ilegivel::class.java)
        assertThat(lerListaDoPacote(temporaria.newFolder("pasta"))).isInstanceOf(LeituraDaLista.Ilegivel::class.java)
    }
}
