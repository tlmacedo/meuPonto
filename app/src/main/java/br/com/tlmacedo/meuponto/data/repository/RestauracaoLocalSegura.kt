package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream

/*
 * Peças da restauração local segura (C-122, spec §6 e §7). Nada aqui é chamado pelo app ainda: o
 * repositório e a partida passam a usar estas funções no PR 3.
 *
 * Regra que atravessa o arquivo: só `Exception` é tratada. Um `Error` (falta de memória, ou a queda
 * simulada dos testes) atravessa sem que nada seja limpo, porque a guarda e o diário em disco são o
 * que permite desfazer na próxima abertura do app.
 */

private const val LOG_TAG_RESTAURACAO_LOCAL = "MeuPontoBackup"

/** Maior tamanho aceito para o diário: três linhas curtas. Acima disso o arquivo não é nosso. */
private const val TAMANHO_MAXIMO_DIARIO = 256L

/** Pastas que a restauração local troca, relativas a `filesDir`. */
internal val PASTAS_RESTAURADAS: List<String> = listOf("comprovantes", "logos", "chamados", "datastore")

/**
 * Caminhos oficiais e a pasta de trabalho.
 *
 * @property banco arquivo oficial do banco (`databases/meuponto.db`).
 * @property arquivos pasta que contém as [PASTAS_RESTAURADAS] (`filesDir`).
 * @property trabalho pasta de trabalho da restauração. Tem de ficar no mesmo sistema de arquivos de
 * [banco] e [arquivos], porque a troca é feita por renomeação.
 */
internal data class LocaisRestauracao(val banco: File, val arquivos: File, val trabalho: File) {

    /** Pasta de uma restauração: `trabalho/<marca>`, com o pacote extraído e a guarda. */
    fun pastaDaMarca(marca: Long): File = File(trabalho, marca.toString())

    /** Estado de antes da troca: `trabalho/<marca>/guarda`. */
    fun guarda(marca: Long): File = File(pastaDaMarca(marca), "guarda")

    /** Diário da restauração em curso: `trabalho/diario`. */
    val diario: File get() = File(trabalho, "diario")

    /** Arquivo em que o diário é escrito antes de ser renomeado para [diario]. */
    val diarioTemporario: File get() = File(trabalho, "diario.tmp")

    companion object {
        /**
         * A pasta de trabalho fica em `noBackupFilesDir`: mesma partição de `databases/` e `files/`,
         * não é esvaziada pelo sistema como o cache e não entra no backup automático do Android.
         */
        fun de(context: Context): LocaisRestauracao = LocaisRestauracao(
            banco = context.getDatabasePath(MeuPontoDatabase.DATABASE_NAME),
            arquivos = context.filesDir,
            trabalho = File(context.noBackupFilesDir, "restauracao_local")
        )
    }
}

/**
 * Copia [origem] sobre [destino] e força a ida ao disco antes de devolver: a cópia de segurança do
 * banco precisa existir de verdade antes de o diário dizer que a troca começou.
 */
internal fun copiarParaODisco(origem: File, destino: File) {
    destino.parentFile?.mkdirs()
    origem.inputStream().use { entrada ->
        FileOutputStream(destino).use { saida ->
            entrada.copyTo(saida)
            saida.fd.sync()
        }
    }
}

/** Operações de arquivo, trocáveis nos testes para simular falha em cada ponto. */
internal class OperacoesArquivo(
    val copiar: (File, File) -> Unit = ::copiarParaODisco,
    val apagar: (File) -> Boolean = File::delete,
    val apagarPasta: (File) -> Boolean = File::deleteRecursively,
    val renomear: (File, File) -> Boolean = File::renameTo
)

internal enum class FaseRestauracao { TROCANDO, CONCLUIDA }

/**
 * O que fica gravado em disco enquanto a troca acontece.
 *
 * @property haviaBanco existia banco no caminho oficial antes da troca. Sem isso, desfazer não
 * apaga o banco oficial.
 */
internal data class DiarioRestauracao(val marca: Long, val fase: FaseRestauracao, val haviaBanco: Boolean)

/**
 * Grava em arquivo temporário, força a ida ao disco e renomeia: o diário nunca fica pela metade.
 * Formato: três linhas, `marca=<número>`, `fase=<nome>` e `haviaBanco=<true|false>`.
 */
internal fun gravarDiario(locais: LocaisRestauracao, diario: DiarioRestauracao) {
    locais.trabalho.mkdirs()
    val temporario = locais.diarioTemporario
    // Formato de arquivo, lido só por lerDiario: não é frase para a pessoa.
    val texto = textoTecnico("marca=${diario.marca}\nfase=${diario.fase.name}\nhaviaBanco=${diario.haviaBanco}\n")
    FileOutputStream(temporario).use { saida ->
        saida.write(texto.toByteArray(Charsets.UTF_8))
        saida.fd.sync()
    }
    check(temporario.renameTo(locais.diario)) { textoTecnico("renomear:diario") }
}

/** O que há no lugar do diário. "Não existe" e "existe mas não dá para ler" NÃO são a mesma coisa. */
internal sealed interface LeituraDiario {
    /** Não há arquivo de diário: nenhuma troca chegou a começar (ou já terminou e foi limpa). */
    data object Ausente : LeituraDiario

    /**
     * Há algo no lugar do diário, mas não dá para ler: faltou ou sobrou linha, valor inesperado ou
     * erro de leitura. O estado da troca é desconhecido; nada pode ser apagado com base nisso.
     */
    data object Ilegivel : LeituraDiario

    data class Lido(val diario: DiarioRestauracao) : LeituraDiario
}

/** Lê o diário distinguindo ausente de ilegível. Não lança `Exception`. */
internal fun examinarDiario(locais: LocaisRestauracao): LeituraDiario = try {
    val arquivo = locais.diario
    when {
        !arquivo.exists() -> LeituraDiario.Ausente
        !arquivo.isFile || arquivo.length() > TAMANHO_MAXIMO_DIARIO -> LeituraDiario.Ilegivel
        else -> {
            val linhas = arquivo.readText(Charsets.UTF_8).split("\n").filter { it.isNotEmpty() }
            val campos = linhas.associate { it.substringBefore("=") to it.substringAfter("=", "") }
            val marca = campos["marca"]?.toLongOrNull()
            val fase = FaseRestauracao.entries.firstOrNull { it.name == campos["fase"] }
            val haviaBanco = campos["haviaBanco"]?.toBooleanStrictOrNull()
            if (linhas.size != 3 || campos.size != 3 || marca == null || fase == null || haviaBanco == null) {
                LeituraDiario.Ilegivel
            } else {
                LeituraDiario.Lido(DiarioRestauracao(marca, fase, haviaBanco))
            }
        }
    }
} catch (e: Exception) {
    Timber.tag(LOG_TAG_RESTAURACAO_LOCAL).w(e, "backup_local_restore_diario_ilegivel")
    LeituraDiario.Ilegivel
}

/**
 * O diário, ou `null` se não existe ou não dá para ler. Para decidir o que APAGAR, use
 * [examinarDiario]: diário ilegível não autoriza tratar a pasta de trabalho como sobra.
 */
internal fun lerDiario(locais: LocaisRestauracao): DiarioRestauracao? =
    (examinarDiario(locais) as? LeituraDiario.Lido)?.diario

/** Remove o diário e o temporário dele. Quem precisa saber se saiu confere [LocaisRestauracao.diario]. */
internal fun apagarDiario(locais: LocaisRestauracao) {
    locais.diarioTemporario.delete()
    locais.diario.delete()
}

/** Pacote já extraído e validado em `trabalho/<marca>/novo`. */
internal class PacotePreparado(
    val marca: Long,
    /** Banco do pacote, fechado, sem auxiliares ao lado e já gravado em disco. */
    val banco: File,
    /** Nome da pasta (de [PASTAS_RESTAURADAS]) → pasta extraída. Só as que vieram no pacote. */
    val pastas: Map<String, File>,
    /** Pacote sem as pastas (arquivo `.db` solto): as pastas oficiais não são tocadas (P4). */
    val soBanco: Boolean
)

internal enum class EtapaTroca { GUARDA_DO_BANCO, DIARIO, TROCA_DO_BANCO, TROCA_DAS_PASTAS, CONFERENCIA, CONCLUSAO }

internal enum class DesfechoFalha {
    /** Falhou antes de qualquer arquivo oficial ser tocado. */
    NADA_MUDOU,

    /** Algo oficial chegou a ser trocado e foi devolvido: o estado é o de antes. */
    DESFEITA,

    /** Não foi possível devolver tudo. A guarda e o diário ficam em disco para a próxima abertura. */
    GRAVE
}

/** A mensagem é só para log; quem chama escolhe a frase pelo [desfecho] e pela [etapa]. */
internal class FalhaTrocaLocal(val etapa: EtapaTroca, val desfecho: DesfechoFalha, cause: Throwable?) :
    Exception(textoTecnico("troca local falhou: etapa=$etapa desfecho=$desfecho"), cause)

/**
 * Etapas 3 a 8 da spec §6, com o banco já fechado e limpo (ver [fecharBancoParaTroca]). Em falha,
 * desfaz o que fez e lança [FalhaTrocaLocal].
 *
 * 3. guarda: copia o banco oficial e os auxiliares que existirem para `trabalho/<marca>/guarda`;
 * 4. diário `TROCANDO`: daqui em diante, app encerrado = desfazer na próxima abertura;
 * 5. remove os auxiliares e renomeia o banco do pacote sobre o oficial (o caminho nunca fica vazio);
 * 6. cada pasta oficial vai para a guarda por renomeação e a do pacote entra no lugar;
 * 7. confere o banco no caminho oficial e exige que não haja `-wal` nem `-journal` com dados;
 * 8. diário `CONCLUIDA`, apaga `trabalho/<marca>` e o diário.
 *
 * [antesDaEtapa] é chamado antes de cada etapa (e antes de cada pasta, em `TROCA_DAS_PASTAS`; com
 * [PacotePreparado.soBanco] essa etapa não acontece).
 */
internal fun trocarEstadoLocal(
    locais: LocaisRestauracao,
    pacote: PacotePreparado,
    ops: OperacoesArquivo = OperacoesArquivo(),
    validarBanco: (File) -> Unit = ::validarBancoSQLite,
    antesDaEtapa: (EtapaTroca) -> Unit = {}
) {
    require(PASTAS_RESTAURADAS.containsAll(pacote.pastas.keys)) {
        textoTecnico("pasta desconhecida no pacote: ${pacote.pastas.keys - PASTAS_RESTAURADAS.toSet()}")
    }
    val guarda = locais.guarda(pacote.marca)

    // Etapas 3 e 4: nenhum arquivo oficial é tocado; falha aqui só descarta a pasta de trabalho.
    val haviaBanco = try {
        antesDaEtapa(EtapaTroca.GUARDA_DO_BANCO)
        guardarBanco(locais, guarda, ops)
    } catch (e: Exception) {
        descartarSemMudanca(locais, pacote.marca, ops)
        throw FalhaTrocaLocal(EtapaTroca.GUARDA_DO_BANCO, DesfechoFalha.NADA_MUDOU, e)
    }
    val diario = DiarioRestauracao(pacote.marca, FaseRestauracao.TROCANDO, haviaBanco)
    try {
        antesDaEtapa(EtapaTroca.DIARIO)
        gravarDiario(locais, diario)
    } catch (e: Exception) {
        descartarSemMudanca(locais, pacote.marca, ops)
        throw FalhaTrocaLocal(EtapaTroca.DIARIO, DesfechoFalha.NADA_MUDOU, e)
    }

    // Etapas 5 a 7: qualquer falha devolve o estado guardado.
    var etapa = EtapaTroca.TROCA_DO_BANCO
    try {
        antesDaEtapa(EtapaTroca.TROCA_DO_BANCO)
        trocarBancoOficial(locais, pacote, ops)

        etapa = EtapaTroca.TROCA_DAS_PASTAS
        if (!pacote.soBanco) {
            PASTAS_RESTAURADAS.forEach { nome ->
                antesDaEtapa(EtapaTroca.TROCA_DAS_PASTAS)
                trocarPasta(File(locais.arquivos, nome), File(guarda, nome), pacote.pastas[nome], ops)
            }
        }

        etapa = EtapaTroca.CONFERENCIA
        antesDaEtapa(EtapaTroca.CONFERENCIA)
        conferirBancoOficial(locais.banco, validarBanco)
    } catch (e: Exception) {
        Timber.tag(LOG_TAG_RESTAURACAO_LOCAL).e(e, "backup_local_restore_troca_falha etapa=%s", etapa)
        val desfeita = desfazerTroca(locais, diario, ops)
        throw FalhaTrocaLocal(etapa, if (desfeita) DesfechoFalha.DESFEITA else DesfechoFalha.GRAVE, e)
    }

    concluirTroca(locais, diario, ops, antesDaEtapa)
}

/** Etapa 3. Devolve se havia banco no caminho oficial. */
private fun guardarBanco(locais: LocaisRestauracao, guarda: File, ops: OperacoesArquivo): Boolean {
    check(guarda.mkdirs() || guarda.isDirectory) { textoTecnico("criar:guarda") }
    val haviaBanco = locais.banco.exists()
    if (haviaBanco) {
        (listOf("") + SUFIXOS_AUXILIARES)
            .map { File(locais.banco.path + it) to File(guarda, locais.banco.name + it) }
            .filter { (oficial, _) -> oficial.exists() }
            .forEach { (oficial, copia) -> ops.copiar(oficial, copia) }
    }
    return haviaBanco
}

/**
 * Falha antes de qualquer troca: apaga o que foi preparado. Se por algum motivo ficar em disco um
 * diário legível (que mandaria desfazer), a pasta da marca fica, para a próxima abertura ter de onde
 * devolver. Nada oficial foi tocado, então sem diário legível a guarda desta marca é só uma cópia.
 */
private fun descartarSemMudanca(locais: LocaisRestauracao, marca: Long, ops: OperacoesArquivo) {
    try {
        apagarDiario(locais)
        if (examinarDiario(locais) !is LeituraDiario.Lido) ops.apagarPasta(locais.pastaDaMarca(marca))
    } catch (e: Exception) {
        Timber.tag(LOG_TAG_RESTAURACAO_LOCAL).w(e, "backup_local_restore_sobra marca=%d", marca)
    }
}

/** Etapa 5: o banco oficial nunca fica ausente; o novo entra por renomeação, sem auxiliar ao lado. */
private fun trocarBancoOficial(locais: LocaisRestauracao, pacote: PacotePreparado, ops: OperacoesArquivo) {
    removerAuxiliares(locais.banco, ops)
    // Aparelho novo: a pasta databases/ pode ainda não existir.
    locais.banco.parentFile?.mkdirs()
    check(ops.renomear(pacote.banco, locais.banco)) { textoTecnico("renomear:${locais.banco.name}") }
}

private fun removerAuxiliares(banco: File, ops: OperacoesArquivo) {
    SUFIXOS_AUXILIARES.map { File(banco.path + it) }.forEach { auxiliar ->
        check(!auxiliar.exists() || ops.apagar(auxiliar)) { textoTecnico("remover:${auxiliar.name}") }
    }
}

/**
 * Etapa 6, uma pasta: a oficial vai para a guarda (ou fica lá uma pasta vazia, marcando que não
 * existia) e a do pacote entra no lugar. Pasta que o pacote não trouxe: a oficial sai e nada entra.
 */
private fun trocarPasta(oficial: File, guardada: File, nova: File?, ops: OperacoesArquivo) {
    if (oficial.exists()) {
        check(ops.renomear(oficial, guardada)) { textoTecnico("guardar:${oficial.name}") }
    } else {
        check(guardada.mkdirs() || guardada.isDirectory) { textoTecnico("marcar:${oficial.name}") }
    }
    if (nova != null) {
        check(ops.renomear(nova, oficial)) { textoTecnico("renomear:${oficial.name}") }
    }
}

/**
 * Etapa 7. O banco encoberto por um `-wal` órfão passa no `integrity_check` (spec §2.3), então o
 * tamanho dos auxiliares é conferido ANTES de abrir o banco (abrir pode incorporar e remover o
 * `-wal`, e a conferência passaria em falso) e de novo depois.
 */
private fun conferirBancoOficial(banco: File, validarBanco: (File) -> Unit) {
    exigirSemAuxiliarComDados(banco)
    validarBanco(banco)
    exigirSemAuxiliarComDados(banco)
}

private fun exigirSemAuxiliarComDados(banco: File) {
    listOf("-wal", "-journal").map { File(banco.path + it) }.forEach { auxiliar ->
        check(auxiliar.length() == 0L) {
            textoTecnico("auxiliar com dados ao lado do banco novo: ${auxiliar.name}=${auxiliar.length()} bytes")
        }
    }
}

/**
 * Etapa 8. Com `CONCLUIDA` em disco a restauração vale mesmo que o app morra durante a limpeza.
 *
 * Se não der para gravar `CONCLUIDA`, o diário `TROCANDO` não pode ficar: a próxima abertura
 * desfaria uma restauração já dada como concluída. Então o diário é apagado (sem diário a partida só
 * limpa a sobra); se nem isso for possível, a troca é desfeita agora e a falha é relatada.
 */
private fun concluirTroca(
    locais: LocaisRestauracao,
    diario: DiarioRestauracao,
    ops: OperacoesArquivo,
    antesDaEtapa: (EtapaTroca) -> Unit
) {
    try {
        antesDaEtapa(EtapaTroca.CONCLUSAO)
        gravarDiario(locais, diario.copy(fase = FaseRestauracao.CONCLUIDA))
    } catch (e: Exception) {
        Timber.tag(LOG_TAG_RESTAURACAO_LOCAL).e(e, "backup_local_restore_conclusao_falha marca=%d", diario.marca)
        apagarDiario(locais)
        if (locais.diario.exists()) {
            val desfeita = desfazerTroca(locais, diario, ops)
            throw FalhaTrocaLocal(
                EtapaTroca.CONCLUSAO, if (desfeita) DesfechoFalha.DESFEITA else DesfechoFalha.GRAVE, e
            )
        }
    }
    // Daqui em diante o sucesso está garantido: o que sobrar é lixo, que a partida apaga.
    try {
        if (!ops.apagarPasta(locais.pastaDaMarca(diario.marca))) {
            Timber.tag(LOG_TAG_RESTAURACAO_LOCAL).w("backup_local_restore_sobra marca=%d", diario.marca)
        }
    } catch (e: Exception) {
        Timber.tag(LOG_TAG_RESTAURACAO_LOCAL).w(e, "backup_local_restore_sobra marca=%d", diario.marca)
    }
    apagarDiario(locais)
}

/**
 * Devolve o estado guardado em `trabalho/<marca>/guarda`. Serve ao erro durante a troca e à partida
 * do app. `false` se algo não pôde ser devolvido; nesse caso a guarda e o diário ficam no lugar.
 *
 * Idempotente: pode ser repetido depois de outra queda. Por isso o banco e os auxiliares voltam por
 * CÓPIA (a guarda continua inteira até o fim) e cada pasta só é mexida enquanto tem entrada na guarda.
 *
 * Ordem do fim: devolve tudo, apaga o diário e só então limpa `trabalho/<marca>`. Uma queda durante
 * a limpeza deixa sobra sem diário, que a partida só apaga.
 *
 * Como distingue "já desfeito" de "guarda perdida":
 * - `trabalho/<marca>` não existe e não há diário em disco: já foi desfeito; devolve `true`.
 * - `trabalho/<marca>` não existe mas há diário em disco: não há de onde devolver; devolve `false`.
 * - `trabalho/<marca>` existe sem o banco na guarda e `haviaBanco == true`: devolve `false` sem
 *   tocar em nada. O banco oficial só é apagado quando o diário diz que não havia banco antes.
 */
internal fun desfazerTroca(
    locais: LocaisRestauracao,
    diario: DiarioRestauracao,
    ops: OperacoesArquivo = OperacoesArquivo()
): Boolean {
    // Restauração concluída não se desfaz: a guarda pode já estar apagada pela metade.
    if (diario.fase != FaseRestauracao.TROCANDO) return false

    val pastaDaMarca = locais.pastaDaMarca(diario.marca)
    if (!pastaDaMarca.exists()) return !locais.diario.exists()

    val guarda = locais.guarda(diario.marca)
    try {
        devolverBanco(locais.banco, guarda, diario.haviaBanco, ops)
        devolverPastas(locais.arquivos, guarda, ops)
        apagarDiario(locais)
        check(!locais.diario.exists()) { textoTecnico("apagar:diario") }
    } catch (e: Exception) {
        Timber.tag(LOG_TAG_RESTAURACAO_LOCAL).e(
            e, "backup_local_restore_desfazer_falha marca=%d haviaBanco=%s", diario.marca, diario.haviaBanco
        )
        return false
    }

    try {
        if (!ops.apagarPasta(pastaDaMarca)) {
            Timber.tag(LOG_TAG_RESTAURACAO_LOCAL).w("backup_local_restore_sobra marca=%d", diario.marca)
        }
    } catch (e: Exception) {
        Timber.tag(LOG_TAG_RESTAURACAO_LOCAL).w(e, "backup_local_restore_sobra marca=%d", diario.marca)
    }
    return true
}

private fun devolverBanco(banco: File, guarda: File, haviaBanco: Boolean, ops: OperacoesArquivo) {
    if (!haviaBanco) {
        // Aparelho sem banco antes da restauração: o estado de antes é "sem banco".
        removerAuxiliares(banco, ops)
        check(!banco.exists() || ops.apagar(banco)) { textoTecnico("remover:${banco.name}") }
        return
    }

    val guardado = File(guarda, banco.name)
    // Conferido antes de tocar em qualquer coisa: guarda vazia nunca significa "não havia banco".
    check(guardado.isFile && guardado.length() > 0L) {
        textoTecnico("esperado=banco na guarda recebido=ausente ou vazio")
    }

    removerAuxiliares(banco, ops)
    // Mesmo protocolo da ida: copia ao lado e renomeia, para o caminho oficial nunca ficar vazio.
    val temporario = File(banco.path + SUFIXO_TEMPORARIO_DESFAZER)
    try {
        ops.copiar(guardado, temporario)
        check(ops.renomear(temporario, banco)) { textoTecnico("renomear:${banco.name}") }
    } finally {
        // Só existe aqui se a cópia ou a renomeação falhou.
        if (temporario.exists()) temporario.delete()
    }
    SUFIXOS_AUXILIARES.forEach { sufixo ->
        val auxiliarGuardado = File(guarda, banco.name + sufixo)
        if (auxiliarGuardado.exists()) ops.copiar(auxiliarGuardado, File(banco.path + sufixo))
    }
}

/** Para cada pasta com entrada na guarda: apaga a oficial (a do pacote) e renomeia a guardada de volta. */
private fun devolverPastas(arquivos: File, guarda: File, ops: OperacoesArquivo) {
    PASTAS_RESTAURADAS.forEach { nome ->
        val guardada = File(guarda, nome)
        if (!guardada.exists()) return@forEach
        val oficial = File(arquivos, nome)
        check(!oficial.exists() || ops.apagarPasta(oficial)) { textoTecnico("remover:$nome") }
        check(ops.renomear(guardada, oficial)) { textoTecnico("devolver:$nome") }
    }
}

/** Sufixo da cópia que o desfazer faz ao lado do banco oficial antes de renomear. */
internal const val SUFIXO_TEMPORARIO_DESFAZER = ".desfazer_tmp"

internal enum class Recuperacao {
    /** Não havia nada pendente. */
    NADA,

    /** Havia sobra de uma restauração que não chegou a trocar nada; foi apagada. */
    LIMPOU_SOBRAS,

    /** Uma restauração interrompida no meio da troca foi desfeita: o estado é o de antes. */
    DESFEZ,

    /** A restauração já tinha concluído; só faltava a limpeza. O estado é o do backup. */
    CONCLUIU_LIMPEZA,

    /** Não foi possível desfazer nem conferir. A guarda e o diário ficam no lugar para nova tentativa. */
    FALHOU
}

/**
 * Chamada antes de qualquer abertura do banco. Não propaga `Exception`: qualquer uma é registrada e
 * vira [Recuperacao.FALHOU].
 *
 * - sem pasta de trabalho, ou vazia: [Recuperacao.NADA], sem criar nada;
 * - sem diário: o que houver é sobra de restauração que não trocou nada; apaga;
 * - diário `TROCANDO`: desfaz ([desfazerTroca]) e apaga o que sobrar;
 * - diário `CONCLUIDA`: só limpa, mantendo o estado novo;
 * - diário ILEGÍVEL com alguma pasta ao lado (pode ser a guarda de uma troca pela metade): NÃO apaga
 *   nada e devolve [Recuperacao.FALHOU]. O estado da troca é desconhecido e a guarda pode ser a
 *   única cópia do estado de antes. O diário é gravado por temporário e renomeação, então isso só
 *   acontece com disco danificado ou erro de leitura; mesmo assim, perder a guarda seria pior do que
 *   repetir o aviso. Diário ilegível sozinho (sem pasta nenhuma) não guarda nada: é apagado.
 */
internal fun recuperarRestauracaoInterrompida(
    locais: LocaisRestauracao,
    ops: OperacoesArquivo = OperacoesArquivo()
): Recuperacao = try {
    if (!locais.trabalho.exists()) {
        Recuperacao.NADA
    } else {
        val sobras = checkNotNull(locais.trabalho.listFiles()) { textoTecnico("listar:trabalho") }
        val leitura = examinarDiario(locais)
        when {
            sobras.isEmpty() -> Recuperacao.NADA
            leitura is LeituraDiario.Ilegivel && sobras.any { it != locais.diario && it.isDirectory } -> {
                Timber.tag(LOG_TAG_RESTAURACAO_LOCAL).e(
                    "backup_local_restore_recuperacao_falha esperado=diario legivel recebido=ilegivel sobras=%s",
                    sobras.map { it.name }
                )
                Recuperacao.FALHOU
            }
            leitura !is LeituraDiario.Lido -> {
                limparSobras(locais, ops)
                Recuperacao.LIMPOU_SOBRAS
            }
            leitura.diario.fase == FaseRestauracao.CONCLUIDA -> {
                limparSobras(locais, ops)
                Recuperacao.CONCLUIU_LIMPEZA
            }
            desfazerTroca(locais, leitura.diario, ops) -> {
                limparSobras(locais, ops)
                Recuperacao.DESFEZ
            }
            else -> Recuperacao.FALHOU
        }
    }
} catch (e: Exception) {
    Timber.tag(LOG_TAG_RESTAURACAO_LOCAL).e(e, "backup_local_restore_recuperacao_falha")
    Recuperacao.FALHOU
}

/**
 * Apaga tudo o que há na pasta de trabalho: primeiro as pastas, por último os arquivos (o diário).
 * Com diário `CONCLUIDA`, uma queda no meio ainda encontra o diário na próxima abertura. Falha aqui
 * é só lixo que fica: registra e segue.
 */
private fun limparSobras(locais: LocaisRestauracao, ops: OperacoesArquivo) {
    val sobras = locais.trabalho.listFiles().orEmpty()
    val (pastas, arquivos) = sobras.partition { it.isDirectory }
    (pastas + arquivos).forEach { sobra ->
        val apagou = try {
            if (sobra.isDirectory) ops.apagarPasta(sobra) else ops.apagar(sobra)
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_RESTAURACAO_LOCAL).w(e, "backup_local_restore_sobra nome=%s", sobra.name)
            true
        }
        if (!apagou) Timber.tag(LOG_TAG_RESTAURACAO_LOCAL).w("backup_local_restore_sobra nome=%s", sobra.name)
    }
}
