package br.com.tlmacedo.meuponto.data.local.restauracao

import android.database.sqlite.SQLiteFullException
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import br.com.tlmacedo.meuponto.domain.usecase.backup.TextoBackupLocal
import java.io.File
import java.io.IOException

/**
 * Passos 6 e 7 do preparo (C-122, spec §6 e §12): o banco do pacote é aberto, migrado e conferido **na cópia**, com o
 * app em uso, e fica num arquivo só.
 *
 * É a mesma abertura da conferência, e roda mesmo quando a versão já é a atual: o que a abertura do app recusaria é
 * descoberto aqui, antes do ponto sem volta.
 *
 * @param conferir abre, migra, confere e fecha o banco do caminho recebido
 */
internal fun migrarBancoDoPacote(
    banco: File,
    pastaDeCache: File,
    disco: OperacoesDisco,
    conferir: (File) -> ResultadoDaConferencia
) {
    val resultado = try {
        conferir(banco)
    } finally {
        apagarTravaDaBiblioteca(pastaDeCache, banco)
    }
    if (resultado is ResultadoDaConferencia.NaoPassou) {
        throw FalhaDominio(TextoBackupLocal.BANCO_NAO_MIGROU.texto(), IllegalStateException(resultado.detalhe, resultado.erro))
    }
    deixarNumArquivoSo(banco, disco)
}

/**
 * Disco cheio em qualquer ponto da cadeia de [erro]: o Room e a cópia podem embrulhar a causa. Fora do SQLite não há tipo
 * próprio em todas as APIs, só o texto do sistema, que não é traduzido.
 */
internal fun faltouEspaco(erro: Throwable): Boolean = generateSequence(erro) { it.cause }.any {
    it is SQLiteFullException || (it is IOException && textoTecnico("No space left on device") in it.toString())
}

/**
 * Não confia no fechamento: em aparelho (API 37) sobraram um `-wal` de 0 byte e um `-shm` ao lado do banco fechado, e
 * `pronto/` com auxiliar é recusado. `-wal` ou `-journal` com dados é falha: o arquivo principal não estaria completo.
 */
private fun deixarNumArquivoSo(banco: File, disco: OperacoesDisco) {
    val auxiliares = AUXILIARES_NA_ORDEM.map { File(banco.path + it) }.filter(::existe)
    if (auxiliares.any { !it.name.endsWith("-shm") && tamanhoDoArquivo(it) != 0L }) {
        throw IOException(textoTecnico("sobrou auxiliar com dados ao lado do banco do pacote"))
    }
    if (!auxiliares.all(disco::apagarTudo) || listar(banco.parentFile!!).map { it.name } != listOf(banco.name)) {
        throw IOException(textoTecnico("o banco do pacote não ficou num arquivo só"))
    }
    disco.sincronizarArquivo(banco)
}

/**
 * A `sqlite-framework` cria um `.lck` vazio em `cache/`, sob o caminho absoluto do banco (spec §12). Sobrar não faz mal:
 * só o arquivo e as pastas que ficarem vazias saem, sem conferir.
 */
private fun apagarTravaDaBiblioteca(pastaDeCache: File, banco: File) {
    val trava = File(pastaDeCache, "${banco.absolutePath}.lck")
    trava.delete()
    generateSequence(trava.parentFile) { it.parentFile }.takeWhile { it != pastaDeCache && it.delete() }.count()
}
