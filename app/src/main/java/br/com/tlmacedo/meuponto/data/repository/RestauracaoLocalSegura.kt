package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.nio.channels.FileChannel
import java.nio.file.StandardOpenOption

/*
 * Peças da restauração local segura (C-122, spec §6 e §7). Nada aqui é chamado pelo app ainda: o
 * repositório e a partida passam a usar estas funções no PR 3.
 *
 * Regra que atravessa o arquivo: só `Exception` é tratada. Um `Error` (falta de memória, ou a queda
 * simulada dos testes) atravessa sem que nada seja limpo, porque a guarda e o diário em disco são o
 * que permite desfazer na próxima abertura do app.
 *
 * Durabilidade: cada arquivo gravado aqui vai ao disco (`fsync`) e, depois de cada renomeação, criação
 * ou remoção que muda o estado da troca, a pasta que contém a entrada também é sincronizada (ver
 * [OperacoesArquivo.renomearDuravel]). É MELHOR ESFORÇO: há plataformas e sistemas de arquivos em que
 * sincronizar uma pasta não é possível, e nesse caso a troca segue. Por isso a recuperação tem de
 * tolerar qualquer estado intermediário: o que não fecha com o diário vira falha que preserva tudo.
 *
 * O diário é o primeiro a entrar e o último a sair. Ele é gravado (`PREPARANDO`) antes de existir
 * qualquer guarda e só é apagado depois de `trabalho/<marca>` ter saído inteira, em todos os caminhos
 * (sucesso, desfazer e falha antes da troca). Por isso guarda, marcador ou descarte SEM diário legível
 * nunca é sobra: é diário perdido, e a recuperação devolve falha sem apagar nada.
 *
 * A guarda existe como PASTA em toda troca em curso: é criada e sincronizada antes de o diário dizer
 * `TROCANDO`, mesmo quando não há nada a guardar (sem banco e sem pasta anterior). Por isso o desfazer
 * exige a pasta antes de tocar em qualquer coisa: ausente ou arquivo é guarda perdida (falha que
 * preserva o banco oficial e o diário), nunca "não havia nada".
 *
 * Ausência não prova desfazer concluído. Sem `trabalho/<marca>`, o desfazer devolve falha sem tocar em
 * nada, haja ou não diário em disco: pasta e diário ausentes também é o retrato de um estado de
 * trabalho perdido no meio da troca. A única prova de "já desfeito" é o diário `DESFEITA` lido do
 * disco. O mesmo vale para as pastas: o que existe e não é pasta (na guarda, no lugar oficial ou no
 * descarte) não vale como a pasta de antes nem como prova.
 *
 * "A pasta nunca saiu do lugar" também não se deduz de um arquivo que falta. Quem diz é o diário: depois
 * de cada pasta ir para a guarda, e ANTES de a do pacote entrar, ele é regravado com aquela pasta em
 * [DiarioRestauracao.pastasGuardadas]. Pasta fora dessa lista e presente no lugar oficial é a de antes,
 * porque a do pacote ainda não podia ter entrado.
 *
 * Sucesso exige PROVA POSITIVA; ausência, retorno de operação e falha engolida não são prova. A tabela de
 * cada sucesso e do que o sustenta está na spec §6 ("Prova de cada sucesso"). Em resumo:
 * - "não existe" só vale com confirmação do sistema ([comprovadamenteAusente]); não conseguir olhar não é
 *   ausência;
 * - copiar, apagar e renomear são conferidos no disco depois de feitos, não pelo que devolveram;
 * - o banco e cada auxiliar têm presença e tamanho no diário ([DiarioRestauracao.arquivosDoBanco]): a
 *   guarda e o estado devolvido têm de bater exatamente com ele;
 * - o desfazer relê o que devolveu antes de gravar `DESFEITA`, e só é sucesso depois de a pasta da marca e
 *   o diário terem comprovadamente saído. Se a limpeza não termina, é falha com `DESFEITA` (ou `CONCLUIDA`)
 *   em disco: a próxima abertura só tenta limpar de novo, sem refazer nem desfazer nada.
 *
 * Diário ilegível nunca é apagado pela partida nem pela falha antes da troca, haja ou não algo ao lado.
 *
 * Resíduos conhecidos hoje. A lista não é prova de que não há outros: duas perdas ao mesmo tempo já
 * escaparam de quatro rodadas de revisão.
 * 1. Diário que volta no tempo. Onde a plataforma não deixa sincronizar pasta, uma queda de energia
 *    pode desfazer a passagem `PREPARANDO` → `TROCANDO` e manter renomeações posteriores. A partida
 *    lê `PREPARANDO`; se alguma pasta QUE EXISTIA já tinha ido para a guarda (marcador, descarte ou
 *    pasta dentro da guarda), isso contradiz a fase e vira falha que preserva tudo. Enquanto nenhuma
 *    pasta que existia tiver ido para a guarda, não há como perceber (pasta que não existia e o pacote
 *    trouxe entra sem deixar sinal): a guarda é apagada como sobra e fica o banco do pacote, com as
 *    pastas do pacote que já tinham entrado e as demais de antes.
 * 2. Prova por descarte. "Guarda ausente, descarte presente e oficial presente" é lido como pasta já
 *    devolvida. Isso supõe que só a restauração cria a pasta oficial entre a ida da pasta do pacote
 *    para o descarte e a volta da guarda. Se, nesse intervalo, a guarda se perder E outro código do
 *    app recriar a pasta oficial (só possível no desfazer com o app vivo, nunca na partida), a pasta
 *    recriada é aceita como a de antes.
 *    O mesmo vale na ida, entre a pasta sair para a guarda e o diário registrar isso: se a guardada e
 *    o marcador se perderem E outro código recriar a pasta oficial, a recriada é lida como não mexida.
 * 3. Estados sem saída automática: diário perdido com guarda em disco; diário ilegível, mesmo sozinho;
 *    e guarda, oficial e descarte da mesma pasta presentes ao mesmo tempo. Todos devolvem falha em
 *    toda abertura, sem apagar nada, até alguém decidir o que fazer com `trabalho/` (plano, pendência
 *    (b) do PR 3). Uma NOVA restauração ainda grava o diário dela por cima do que estiver em disco,
 *    inclusive ilegível: impedir isso é a mesma pendência.
 * 4. `TROCANDO` sem a pasta da guarda. Onde a plataforma não deixa sincronizar pasta, uma queda de
 *    energia pode manter o diário `TROCANDO` e perder a criação da guarda. Se não havia banco nem
 *    pasta a guardar, o estado oficial pode estar íntegro, mas não há como provar: a partida devolve
 *    falha em toda abertura, sem apagar nada (mesma saída do resíduo 3).
 * 5. Pasta de trabalho perdida inteira (ou `trabalho/<marca>` e o diário juntos) com a troca em curso.
 *    Quem está com a troca na memória recebe falha grave na hora, sem nada apagado. Já a próxima
 *    abertura não acha diário nem pasta da marca, que é o estado normal de quem nunca restaurou:
 *    devolve [Recuperacao.NADA] e o banco do pacote fica. Não há registro fora de `trabalho/`.
 * 6. Diário que volta no tempo E guarda perdida. Se uma queda de energia desfizer o registro de que a
 *    pasta foi guardada (onde não há sincronização de pasta) e, além disso, a guardada e o marcador
 *    dela se perderem, a pasta do pacote é lida como a de antes. O marcador `.guardada` existe para
 *    este caso: enquanto ele estiver em disco, é falha.
 * 7. Arquivo que aparece no lugar de uma pasta oficial QUE EXISTIA depois do retrato do diário (antes
 *    dele, a troca é recusada): a troca para, e o desfazer não fecha. Falha grave, com tudo preservado.
 *    No lugar de pasta que não existia, o intruso é removido pelo desfazer, como qualquer outro.
 * 8. Perda física de conteúdo com o nome e o tamanho no lugar. Arquivo que some ou estraga DENTRO de uma
 *    pasta guardada (o diário só diz que a pasta existia), e cópia do banco ou de um auxiliar com o mesmo
 *    tamanho e bytes trocados, não são percebidos. A pasta vai e volta por renomeação, sem copiar nada, e
 *    a cópia do banco vai ao disco antes do `TROCANDO`: só defeito de disco ou outro código mexendo em
 *    `trabalho/` chega a isso.
 * 9. Limpeza que nunca termina (arquivo que o sistema se recusa a apagar): falha em toda abertura, com o
 *    estado oficial inteiro e o diário dizendo qual é (`CONCLUIDA` ou `DESFEITA`).
 * 10. Pasta oficial que o pacote não trouxe e outro código recria durante a troca: não impede a conclusão.
 */

private const val LOG_TAG_RESTAURACAO_LOCAL = "MeuPontoBackup"

/** Maior tamanho aceito para o diário: dezesseis linhas curtas (≈400 bytes no pior caso). Acima disso não é nosso. */
private const val TAMANHO_MAXIMO_DIARIO = 512L

private const val NOME_GUARDA = "guarda"
private const val NOME_DESCARTE = "descarte"
private const val SUFIXO_GUARDADA = ".guardada"
private const val SUFIXO_DEVOLVIDA = ".devolvida"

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
    fun guarda(marca: Long): File = File(pastaDaMarca(marca), NOME_GUARDA)

    /**
     * Descarte de uma pasta no desfazer: `trabalho/<marca>/descarte/<pasta>`. É para onde vai, por
     * renomeação, a pasta que estava no lugar oficial (a do pacote) antes de a guardada voltar; se não
     * havia pasta no lugar oficial, é criada vazia. Nada aqui é apagado antes da limpeza final. A
     * existência dela é a prova de que a pasta do pacote saiu do lugar oficial.
     */
    fun descarte(marca: Long, pasta: String): File = File(File(pastaDaMarca(marca), NOME_DESCARTE), pasta)

    /** Diário da restauração em curso: `trabalho/diario`. */
    val diario: File get() = File(trabalho, "diario")

    /** Arquivo em que o diário é escrito antes de ser renomeado para [diario]. */
    val diarioTemporario: File get() = File(trabalho, "diario.tmp")

    /**
     * Marcador de passo `trabalho/<marca>/<pasta>.guardada`: a pasta oficial JÁ foi para a guarda.
     * Fica fora de `guarda/` de propósito: se a guarda se perder, o marcador ainda diz que ela existiu.
     * É evidência a mais, nunca condição: quem prova que a pasta NÃO saiu é o diário
     * ([DiarioRestauracao.pastasGuardadas]), e a falta deste arquivo não prova nada.
     */
    fun marcadorGuardada(marca: Long, pasta: String): File = File(pastaDaMarca(marca), pasta + SUFIXO_GUARDADA)

    /**
     * Marcador de passo `trabalho/<marca>/<pasta>.devolvida`: a pasta guardada JÁ voltou ao lugar
     * oficial. Só é gravado DEPOIS da volta; nunca antes.
     */
    fun marcadorDevolvida(marca: Long, pasta: String): File = File(pastaDaMarca(marca), pasta + SUFIXO_DEVOLVIDA)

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

/**
 * Força a ida ao disco das entradas de [pasta] (o `fsync` da pasta): é o que torna durável uma
 * renomeação, criação ou remoção feita dentro dela. Lança se a plataforma não deixa abrir uma pasta
 * para isso; quem chama por [OperacoesArquivo.sincronizar] trata como melhor esforço.
 */
internal fun sincronizarPastaNoDisco(pasta: File) {
    FileChannel.open(pasta.toPath(), StandardOpenOption.READ).use { it.force(true) }
}

/**
 * Operações de arquivo, trocáveis nos testes para simular falha em cada ponto.
 *
 * [renomear] é a renomeação crua; o código da troca usa [renomearDuravel], que sincroniza as pastas
 * envolvidas com [sincronizarPasta].
 */
internal class OperacoesArquivo(
    val copiar: (File, File) -> Unit = ::copiarParaODisco,
    val apagar: (File) -> Boolean = File::delete,
    val apagarPasta: (File) -> Boolean = File::deleteRecursively,
    val renomear: (File, File) -> Boolean = File::renameTo,
    val sincronizarPasta: (File) -> Unit = ::sincronizarPastaNoDisco
) {
    /**
     * Renomeia e, se deu certo, sincroniza a pasta de destino e a de origem (quando são outras): sem
     * isso a renomeação pode não sobreviver a uma queda de energia, mesmo com os arquivos gravados.
     * `true` só se [renomear] informou sucesso E o disco confirma: a origem saiu e o destino está lá. A
     * sincronização nunca transforma sucesso em falha.
     */
    fun renomearDuravel(origem: File, destino: File): Boolean {
        if (!renomear(origem, destino)) return false
        if (!comprovadamenteAusente(origem) || !destino.exists()) return false
        listOfNotNull(destino.absoluteFile.parentFile, origem.absoluteFile.parentFile).distinct().forEach(::sincronizar)
        return true
    }

    /** Apaga [arquivo], se houver. `true` só com prova de que ele não está mais lá. */
    fun apagarComProva(arquivo: File): Boolean {
        if (!comprovadamenteAusente(arquivo)) apagar(arquivo)
        return comprovadamenteAusente(arquivo)
    }

    /** Apaga [pasta] inteira, se houver. `true` só com prova de que ela não está mais lá. */
    fun apagarPastaComProva(pasta: File): Boolean {
        if (!comprovadamenteAusente(pasta)) apagarPasta(pasta)
        return comprovadamenteAusente(pasta)
    }

    /** Copia e confere que o destino é um arquivo do tamanho da origem. Lança se não for. */
    fun copiarComProva(origem: File, destino: File) {
        copiar(origem, destino)
        val esperado = checkNotNull(tamanhoComprovado(origem)) { textoTecnico("tamanho:${origem.name}") }
        val recebido = tamanhoComprovado(destino)
        check(recebido == esperado) { textoTecnico("copiar:${origem.name} esperado=$esperado recebido=$recebido") }
    }

    /**
     * Sincroniza [pasta] em MELHOR ESFORÇO: uma `Exception` (plataforma que não abre pasta, pasta que
     * já saiu) é registrada e a troca segue. Garantia real: onde o sistema aceita, a entrada fica
     * durável; onde não aceita, vale o que a recuperação consegue ler na próxima abertura.
     */
    fun sincronizar(pasta: File) {
        try {
            sincronizarPasta(pasta)
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_RESTAURACAO_LOCAL).w(e, "backup_local_restore_sincronizar_falha pasta=%s", pasta.name)
        }
    }
}

/**
 * Fase gravada no diário. O que a partida faz com cada uma está em [recuperarRestauracaoInterrompida].
 */
internal enum class FaseRestauracao {
    /** Diário gravado antes de existir guarda: nada oficial foi tocado. Na partida, só limpa. */
    PREPARANDO,

    /** A troca começou: app encerrado aqui = desfazer na próxima abertura. */
    TROCANDO,

    /** A restauração vale: falta só a limpeza. O estado é o do backup. */
    CONCLUIDA,

    /** O desfazer devolveu tudo: falta só a limpeza. O estado é o de antes. */
    DESFEITA
}

/**
 * O que fica gravado em disco enquanto a troca acontece. Nenhum campo tem valor padrão de propósito:
 * "não havia" tem de ser afirmado por quem grava, nunca deduzido de um campo que faltou.
 *
 * @property haviaBanco existia banco no caminho oficial antes da troca. Sem isso, desfazer não
 * apaga o banco oficial.
 * @property arquivosDoBanco manifesto do banco: sufixo (`""` para o arquivo principal e os
 * [SUFIXOS_AUXILIARES]) → tamanho em bytes, só dos que existiam. A guarda tem de ter exatamente estes,
 * com estes tamanhos, e o desfazer só termina quando o lugar oficial também tem.
 * @property trocaPastas a troca mexe nas [PASTAS_RESTAURADAS]. `false` no pacote só com o banco (P4):
 * o desfazer não toca em pasta nenhuma.
 * @property pastasQueExistiam quais das [PASTAS_RESTAURADAS] existiam no lugar oficial antes da troca
 * (manifesto de presença). Pasta listada aqui tem de voltar da guarda; se a guarda dela sumiu, é falha
 * grave e nada é apagado. Pasta fora da lista não existia: o desfazer remove a que o pacote pôs.
 * @property pastasGuardadas quais das [pastasQueExistiam] já foram para a guarda. Cada uma entra aqui
 * depois da ida e antes de a do pacote ocupar o lugar. Por isso, pasta que existia, está fora desta
 * lista e está no lugar oficial é a de antes; pasta desta lista só está de volta com prova da volta.
 */
internal data class DiarioRestauracao(
    val marca: Long,
    val fase: FaseRestauracao,
    val haviaBanco: Boolean,
    val arquivosDoBanco: Map<String, Long>,
    val trocaPastas: Boolean,
    val pastasQueExistiam: Set<String>,
    val pastasGuardadas: Set<String>
) {
    init {
        require(ARQUIVOS_DO_BANCO.containsAll(arquivosDoBanco.keys) && arquivosDoBanco.values.all { it >= 0L }) {
            textoTecnico("manifesto do banco inválido: $arquivosDoBanco")
        }
        require(("" in arquivosDoBanco) == haviaBanco) {
            textoTecnico("manifesto do banco contradiz haviaBanco=$haviaBanco: $arquivosDoBanco")
        }
        require(PASTAS_RESTAURADAS.containsAll(pastasQueExistiam)) {
            textoTecnico("pasta desconhecida no diário: ${pastasQueExistiam - PASTAS_RESTAURADAS.toSet()}")
        }
        // Contradição não é diário: na leitura, isto vira "ilegível" (falha que preserva tudo).
        require(pastasQueExistiam.containsAll(pastasGuardadas)) {
            textoTecnico("pasta guardada que não existia: ${pastasGuardadas - pastasQueExistiam}")
        }
        require(pastasGuardadas.isEmpty() || (trocaPastas && fase != FaseRestauracao.PREPARANDO)) {
            textoTecnico("pasta guardada fora da troca: fase=$fase trocaPastas=$trocaPastas")
        }
    }
}

/** O arquivo principal do banco (sufixo vazio) e os auxiliares. */
private val ARQUIVOS_DO_BANCO: List<String> = listOf("") + SUFIXOS_AUXILIARES

/** Valor, no diário, de um arquivo do banco que não existia. */
private const val ARQUIVO_AUSENTE = "ausente"

/** Chave, no diário, da linha com o tamanho do arquivo do banco de [sufixo]. */
private fun chaveBanco(sufixo: String): String = "banco." + sufixo.ifEmpty { "principal" }

/** Chave, no diário, da linha que diz se a pasta [nome] existia antes da troca. */
private fun chaveHavia(nome: String): String = "havia.$nome"

/** Chave, no diário, da linha que diz se a pasta [nome] já foi para a guarda. */
private fun chaveGuardada(nome: String): String = "guardada.$nome"

/**
 * Grava em arquivo temporário, força a ida ao disco, renomeia e sincroniza a pasta de trabalho
 * ([OperacoesArquivo.renomearDuravel]): o diário nunca fica pela metade.
 *
 * Depois de renomear, o diário é relido: gravar só é sucesso se o que está em disco é [diario].
 *
 * Formato: dezesseis linhas, todas terminadas em `\n`: `marca=<número>`, `fase=<nome>`,
 * `haviaBanco=<true|false>`, `trocaPastas=<true|false>`, uma `banco.<arquivo>=<bytes|ausente>` para o banco
 * e cada auxiliar e, para cada uma das [PASTAS_RESTAURADAS], uma
 * `havia.<pasta>=<true|false>` e uma `guardada.<pasta>=<true|false>`. Cada pasta é um booleano explícito
 * (e não uma lista) para que um arquivo cortado nunca possa ser lido como um diário válido com menos
 * pastas: "não foi guardada" tem de estar escrito.
 */
internal fun gravarDiario(
    locais: LocaisRestauracao,
    diario: DiarioRestauracao,
    ops: OperacoesArquivo = OperacoesArquivo()
) {
    locais.trabalho.mkdirs()
    val temporario = locais.diarioTemporario
    // Formato de arquivo, lido só por examinarDiario: não é frase para a pessoa.
    val linhas = listOf(
        "marca=${diario.marca}",
        "fase=${diario.fase.name}",
        "haviaBanco=${diario.haviaBanco}",
        "trocaPastas=${diario.trocaPastas}"
    ) + ARQUIVOS_DO_BANCO.map { "${chaveBanco(it)}=${diario.arquivosDoBanco[it] ?: ARQUIVO_AUSENTE}" } +
        PASTAS_RESTAURADAS.map { "${chaveHavia(it)}=${it in diario.pastasQueExistiam}" } +
        PASTAS_RESTAURADAS.map { "${chaveGuardada(it)}=${it in diario.pastasGuardadas}" }
    val texto = textoTecnico(linhas.joinToString(separator = "\n", postfix = "\n"))
    FileOutputStream(temporario).use { saida ->
        saida.write(texto.toByteArray(Charsets.UTF_8))
        saida.fd.sync()
    }
    check(ops.renomearDuravel(temporario, locais.diario)) { textoTecnico("renomear:diario") }
    check(lerDiario(locais) == diario) { textoTecnico("reler:diario") }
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

/** Lê o diário distinguindo ausente de ilegível (inclusive "não deu para olhar"). Não lança `Exception`. */
internal fun examinarDiario(locais: LocaisRestauracao): LeituraDiario = examinarDiario(locais.diario)

private fun examinarDiario(arquivo: File): LeituraDiario = try {
    when {
        comprovadamenteAusente(arquivo) -> LeituraDiario.Ausente
        !arquivo.isFile || arquivo.length() > TAMANHO_MAXIMO_DIARIO -> LeituraDiario.Ilegivel
        else -> {
            val texto = arquivo.readText(Charsets.UTF_8)
            val linhas = texto.split("\n").filter { it.isNotEmpty() }
            val campos = linhas.associate { it.substringBefore("=") to it.substringAfter("=", "") }
            val marca = campos["marca"]?.toLongOrNull()
            val fase = FaseRestauracao.entries.firstOrNull { it.name == campos["fase"] }
            val haviaBanco = campos["haviaBanco"]?.toBooleanStrictOrNull()
            val trocaPastas = campos["trocaPastas"]?.toBooleanStrictOrNull()
            // `null` = linha que falta ou não é tamanho nem "ausente": ilegível, nunca "não existia".
            val banco = ARQUIVOS_DO_BANCO.associateWith { tamanhoNoDiario(campos[chaveBanco(it)]) }
            // Manifesto de presença e avanço da guarda: uma linha de cada por pasta, todas obrigatórias.
            // Diário sem elas (formato antigo, ou arquivo cortado) é ilegível, nunca "nenhuma pasta
            // existia" nem "nenhuma foi guardada".
            val havia = PASTAS_RESTAURADAS.associateWith { campos[chaveHavia(it)]?.toBooleanStrictOrNull() }
            val guardada = PASTAS_RESTAURADAS.associateWith { campos[chaveGuardada(it)]?.toBooleanStrictOrNull() }
            val totalDeLinhas = 4 + ARQUIVOS_DO_BANCO.size + 2 * PASTAS_RESTAURADAS.size
            if (!texto.endsWith("\n") || linhas.size != totalDeLinhas || campos.size != totalDeLinhas ||
                marca == null || fase == null || haviaBanco == null || trocaPastas == null ||
                banco.values.any { it == null } || havia.values.any { it == null } || guardada.values.any { it == null }
            ) {
                LeituraDiario.Ilegivel
            } else {
                LeituraDiario.Lido(
                    DiarioRestauracao(
                        marca, fase, haviaBanco,
                        arquivosDoBanco = banco.mapValues { checkNotNull(it.value) }.filterValues { it != SEM_ARQUIVO },
                        trocaPastas = trocaPastas,
                        pastasQueExistiam = havia.filterValues { it == true }.keys,
                        pastasGuardadas = guardada.filterValues { it == true }.keys
                    )
                )
            }
        }
    }
} catch (e: Exception) {
    Timber.tag(LOG_TAG_RESTAURACAO_LOCAL).w(e, "backup_local_restore_diario_ilegivel")
    LeituraDiario.Ilegivel
}

/** Marca, na leitura, o arquivo do banco que o diário diz que não existia. */
private const val SEM_ARQUIVO = -1L

private fun tamanhoNoDiario(valor: String?): Long? =
    if (valor == ARQUIVO_AUSENTE) SEM_ARQUIVO else valor?.toLongOrNull()?.takeIf { it >= 0L }

/**
 * O diário, ou `null` se não existe ou não dá para ler. Para decidir o que APAGAR, use
 * [examinarDiario]: diário ilegível não autoriza tratar a pasta de trabalho como sobra.
 */
internal fun lerDiario(locais: LocaisRestauracao): DiarioRestauracao? =
    (examinarDiario(locais) as? LeituraDiario.Lido)?.diario

/**
 * Remove o temporário e, só depois de ele sair, o diário; sincroniza a pasta de trabalho (melhor
 * esforço). `true` só com prova de que os dois saíram.
 *
 * O diário é o ÚLTIMO a sair: só chame depois de `trabalho/<marca>` ter sido apagada inteira. Guarda,
 * marcador ou descarte sem diário é lido na partida como diário perdido (falha).
 */
internal fun apagarDiario(locais: LocaisRestauracao, ops: OperacoesArquivo = OperacoesArquivo()): Boolean {
    val saiu = ops.apagarComProva(locais.diarioTemporario) && ops.apagarComProva(locais.diario)
    // Ler ou apagar um diário que não existe não cria nem toca na pasta de trabalho.
    if (locais.trabalho.isDirectory) ops.sincronizar(locais.trabalho)
    return saiu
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

/**
 * Etapas anunciadas por [trocarEstadoLocal], na ordem. `DIARIO_DE_PREPARO` grava o diário
 * `PREPARANDO` (antes de existir guarda); `DIARIO` grava o `TROCANDO`.
 */
internal enum class EtapaTroca {
    DIARIO_DE_PREPARO, GUARDA_DO_BANCO, DIARIO, TROCA_DO_BANCO, TROCA_DAS_PASTAS, CONFERENCIA, CONCLUSAO
}

internal enum class DesfechoFalha {
    /**
     * Falhou antes de qualquer arquivo oficial ser tocado. Fala só do estado oficial: pode ter sobrado
     * pasta de trabalho, com o diário `PREPARANDO`, que a partida limpa.
     */
    NADA_MUDOU,

    /** Algo oficial chegou a ser trocado e foi devolvido, e a pasta de trabalho foi limpa: o estado é o de antes. */
    DESFEITA,

    /**
     * Não há prova de que terminou. Ou não foi possível devolver tudo (a guarda e o diário `TROCANDO` ficam
     * em disco), ou só a limpeza não terminou: o diário em disco diz `DESFEITA` (vale o estado de antes) ou
     * `CONCLUIDA` (vale o do backup), e a próxima abertura só limpa.
     */
    GRAVE
}

/** A mensagem é só para log; quem chama escolhe a frase pelo [desfecho] e pela [etapa]. */
internal class FalhaTrocaLocal(val etapa: EtapaTroca, val desfecho: DesfechoFalha, cause: Throwable?) :
    Exception(textoTecnico("troca local falhou: etapa=$etapa desfecho=$desfecho"), cause)

/**
 * Etapas 3 a 8 da spec §6, com o banco já fechado e limpo (ver [fecharBancoParaTroca]). Em falha,
 * desfaz o que fez e lança [FalhaTrocaLocal].
 *
 * 3a. diário `PREPARANDO`, durável, ANTES de existir qualquer guarda;
 * 3b. guarda: copia o banco oficial e os auxiliares que existirem para `trabalho/<marca>/guarda`;
 *     A pasta da guarda é criada e sincronizada sempre, mesmo sem banco a copiar;
 * 4. diário `TROCANDO`, com o que havia antes (banco e cada pasta, fotografados de novo neste
 *    instante): daqui em diante, app encerrado = desfazer na próxima abertura;
 * 5. remove os auxiliares e renomeia o banco do pacote sobre o oficial (o caminho nunca fica vazio);
 * 6. cada pasta oficial que existia vai para a guarda por renomeação, o diário registra isso
 *    ([DiarioRestauracao.pastasGuardadas]) e só então a do pacote entra no lugar;
 * 7. confere o banco no caminho oficial e exige que não haja `-wal` nem `-journal` com dados;
 * 8. diário `CONCLUIDA`, apaga `trabalho/<marca>` e, por último, o diário. Se `CONCLUIDA` não puder
 *    ser gravado, a troca é desfeita na hora ([EtapaTroca.CONCLUSAO]): sem esse registro em disco a
 *    restauração não vale. Se só a limpeza não termina, lança [DesfechoFalha.GRAVE] SEM desfazer.
 *
 * [antesDaEtapa] é chamado antes de cada etapa (e antes de cada pasta, em `TROCA_DAS_PASTAS`; com
 * [PacotePreparado.soBanco] essa etapa não acontece).
 *
 * Exclusão mútua: esta função NÃO impede duas restaurações ao mesmo tempo, nem uma restauração junto
 * com a recuperação da partida. Quem chama garante que só uma roda por vez, do preparo à limpeza
 * (PR 3, critério de bloqueio; não é o papel do `TrincoTrocaBanco`).
 *
 * Durabilidade: renomeações e o diário sincronizam as pastas envolvidas em melhor esforço (ver
 * [OperacoesArquivo.renomearDuravel]); os resíduos disso estão no comentário do topo do arquivo.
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

    // Guarda, marcador ou descarte com esta marca não é desta troca: pode ser a única cópia de um estado
    // de antes. Recusa sem gravar diário e sem descartar nada.
    try {
        val pastaDaMarca = locais.pastaDaMarca(pacote.marca)
        check(comprovadamenteAusente(pastaDaMarca) || !temGuardaMarcadorOuDescarte(pastaDaMarca)) {
            textoTecnico("marca ${pacote.marca} já usada")
        }
    } catch (e: Exception) {
        throw FalhaTrocaLocal(EtapaTroca.DIARIO_DE_PREPARO, DesfechoFalha.NADA_MUDOU, e)
    }

    // Etapas 3a, 3b e 4: nenhum arquivo oficial é tocado; falha aqui só descarta a pasta de trabalho.
    var etapa = EtapaTroca.DIARIO_DE_PREPARO
    var diario = try {
        antesDaEtapa(EtapaTroca.DIARIO_DE_PREPARO)
        // O diário vem ANTES da guarda: guarda sem diário passa a significar, sempre, diário perdido.
        conferirPacote(pacote)
        val retrato = retratoParaODiario(locais, pacote, FaseRestauracao.PREPARANDO, arquivosDoBanco(locais.banco))
        gravarDiario(locais, retrato, ops)
        locais.trabalho.parentFile?.let(ops::sincronizar)

        etapa = EtapaTroca.GUARDA_DO_BANCO
        antesDaEtapa(EtapaTroca.GUARDA_DO_BANCO)
        val guardados = guardarBanco(locais, locais.guarda(pacote.marca), ops)

        etapa = EtapaTroca.DIARIO
        antesDaEtapa(EtapaTroca.DIARIO)
        // Manifesto de presença fotografado de novo, com tudo oficial ainda intocado: o que vale para
        // o desfazer é este, e não o do preparo (a cópia do banco pode ter levado tempo).
        retratoParaODiario(locais, pacote, FaseRestauracao.TROCANDO, guardados).also { gravarDiario(locais, it, ops) }
    } catch (e: Exception) {
        descartarSemMudanca(locais, pacote.marca, ops)
        throw FalhaTrocaLocal(etapa, DesfechoFalha.NADA_MUDOU, e)
    }

    // Etapas 5 a 7: qualquer falha devolve o estado guardado.
    etapa = EtapaTroca.TROCA_DO_BANCO
    try {
        antesDaEtapa(EtapaTroca.TROCA_DO_BANCO)
        trocarBancoOficial(locais, pacote, ops)

        etapa = EtapaTroca.TROCA_DAS_PASTAS
        if (diario.trocaPastas) {
            PASTAS_RESTAURADAS.forEach { nome ->
                antesDaEtapa(EtapaTroca.TROCA_DAS_PASTAS)
                if (nome in diario.pastasQueExistiam) {
                    guardarPasta(locais, diario.marca, nome, ops)
                    // Na memória antes do disco: se a gravação falhar, o desfazer imediato já sabe que saiu.
                    diario = diario.copy(pastasGuardadas = diario.pastasGuardadas + nome)
                    gravarDiario(locais, diario, ops)
                } else {
                    // O diário diz que não existia: se apareceu depois, a troca para e o desfazer a remove.
                    check(comprovadamenteAusente(File(locais.arquivos, nome))) {
                        textoTecnico("esperado=$nome ausente recebido=presente")
                    }
                }
                porPastaDoPacote(locais, nome, pacote.pastas[nome], ops)
            }
        }

        etapa = EtapaTroca.CONFERENCIA
        antesDaEtapa(EtapaTroca.CONFERENCIA)
        conferirBancoOficial(locais.banco, validarBanco)
        if (diario.trocaPastas) {
            pacote.pastas.keys.forEach {
                check(File(locais.arquivos, it).isDirectory) { textoTecnico("esperado=$it do pacote recebido=ausente") }
            }
        }
    } catch (e: Exception) {
        Timber.tag(LOG_TAG_RESTAURACAO_LOCAL).e(e, "backup_local_restore_troca_falha etapa=%s", etapa)
        val desfeita = desfazerTroca(locais, diario, ops)
        throw FalhaTrocaLocal(etapa, if (desfeita) DesfechoFalha.DESFEITA else DesfechoFalha.GRAVE, e)
    }

    concluirTroca(locais, diario, ops, antesDaEtapa)
}

/** O pacote tem o que promete: banco com conteúdo e cada pasta como pasta. Lança antes de qualquer troca. */
private fun conferirPacote(pacote: PacotePreparado) {
    check((tamanhoComprovado(pacote.banco) ?: 0L) > 0L) { textoTecnico("pacote sem banco") }
    pacote.pastas.forEach { (nome, pasta) -> check(pasta.isDirectory) { textoTecnico("pacote: $nome não é pasta") } }
}

/**
 * Manifesto do que há agora em [banco] e ao lado dele: sufixo → tamanho. Lança se algum existe e não é
 * arquivo regular, ou se não dá para saber: "não consegui olhar" nunca vira "não existia".
 */
private fun arquivosDoBanco(banco: File): Map<String, Long> = ARQUIVOS_DO_BANCO
    .filterNot { comprovadamenteAusente(File(banco.path + it)) }
    .associateWith { sufixo ->
        checkNotNull(tamanhoComprovado(File(banco.path + sufixo))) { textoTecnico("ler:${banco.name}$sufixo") }
    }

/**
 * O diário com o que há AGORA no lugar oficial (manifesto de presença das pastas), nenhuma guardada.
 *
 * Arquivo no lugar de uma pasta que entraria na troca: lança, e a troca é recusada sem tocar em nada.
 * Listado como "existia", ele iria para a guarda e o desfazer nunca fecharia (arquivo não vale como pasta).
 */
private fun retratoParaODiario(
    locais: LocaisRestauracao,
    pacote: PacotePreparado,
    fase: FaseRestauracao,
    arquivosDoBanco: Map<String, Long>
): DiarioRestauracao {
    val existentes = PASTAS_RESTAURADAS.filterNot { comprovadamenteAusente(File(locais.arquivos, it)) }
    if (!pacote.soBanco) {
        existentes.forEach {
            check(File(locais.arquivos, it).isDirectory) { textoTecnico("esperado=$it como pasta recebido=arquivo") }
        }
    }
    return DiarioRestauracao(
        marca = pacote.marca,
        fase = fase,
        haviaBanco = "" in arquivosDoBanco,
        arquivosDoBanco = arquivosDoBanco,
        trocaPastas = !pacote.soBanco,
        pastasQueExistiam = existentes.toSet(),
        pastasGuardadas = emptySet()
    )
}

/**
 * Etapa 3b. Devolve o manifesto do que foi copiado ([DiarioRestauracao.arquivosDoBanco]), conferido contra
 * o lugar oficial e contra a guarda. A pasta da guarda é criada mesmo sem banco a
 * copiar: o desfazer a exige ([conferirGuarda]), e ela tem de existir antes do diário `TROCANDO`.
 */
private fun guardarBanco(locais: LocaisRestauracao, guarda: File, ops: OperacoesArquivo): Map<String, Long> {
    check(guarda.mkdirs() || guarda.isDirectory) { textoTecnico("criar:guarda") }
    val arquivos = arquivosDoBanco(locais.banco)
    val bancoGuardado = File(guarda, locais.banco.name)
    arquivos.keys.forEach { ops.copiarComProva(File(locais.banco.path + it), File(bancoGuardado.path + it)) }
    check(arquivosDoBanco(locais.banco) == arquivos && arquivosDoBanco(bancoGuardado) == arquivos) {
        textoTecnico("banco mudou durante a cópia de segurança")
    }
    // As cópias foram ao disco arquivo a arquivo; aqui vão as entradas: a guarda e as pastas criadas
    // para ela têm de existir de verdade antes de o diário dizer que a troca começou.
    listOfNotNull(guarda, guarda.parentFile, locais.trabalho, locais.trabalho.parentFile).forEach(ops::sincronizar)
    return arquivos
}

/**
 * Falha antes de qualquer troca (etapas 3a, 3b e 4): apaga o que foi preparado. Nada oficial foi
 * tocado, então a guarda desta marca é só uma cópia.
 *
 * Ordem: primeiro `trabalho/<marca>`, com o diário `PREPARANDO` ainda em disco; só depois o diário.
 * Se a pasta não sair inteira, o diário fica e a partida termina a limpeza. Se por algum motivo
 * houver em disco um diário de outra marca ou de outra fase (que manda desfazer ou limpar) ou um ilegível (que não é o
 * desta troca: o dela entra inteiro, por renomeação), nada é apagado aqui, nem o pacote extraído: quem
 * resolve é a próxima abertura.
 */
private fun descartarSemMudanca(locais: LocaisRestauracao, marca: Long, ops: OperacoesArquivo) {
    try {
        val leitura = examinarDiario(locais)
        if (leitura is LeituraDiario.Ilegivel) return
        if (leitura is LeituraDiario.Lido &&
            (leitura.diario.marca != marca || leitura.diario.fase != FaseRestauracao.PREPARANDO)
        ) return
        limparMarcaEDepoisODiario(locais, marca, ops)
    } catch (e: Exception) {
        Timber.tag(LOG_TAG_RESTAURACAO_LOCAL).w(e, "backup_local_restore_sobra marca=%d", marca)
    }
}

/**
 * Limpeza final de uma marca já resolvida (o diário em disco diz `PREPARANDO`, `CONCLUIDA` ou
 * `DESFEITA`): apaga `trabalho/<marca>`, sincroniza e só então apaga o diário. Se a pasta não saiu
 * inteira, o diário FICA, para a partida terminar a limpeza: guarda, marcador ou descarte sem diário
 * seria lido como diário perdido. Não lança `Exception`.
 *
 * `true` só com prova de que a pasta da marca e o diário saíram. Com `false`, quem chama não pode
 * informar sucesso: o diário que ficou diz à próxima abertura para só limpar.
 */
private fun limparMarcaEDepoisODiario(locais: LocaisRestauracao, marca: Long, ops: OperacoesArquivo): Boolean {
    val limpou = try {
        ops.apagarPastaComProva(locais.pastaDaMarca(marca)) && run {
            // A saída da pasta vai ao disco antes de o diário sair.
            if (locais.trabalho.isDirectory) ops.sincronizar(locais.trabalho)
            apagarDiario(locais, ops)
        }
    } catch (e: Exception) {
        Timber.tag(LOG_TAG_RESTAURACAO_LOCAL).w(e, "backup_local_restore_sobra marca=%d", marca)
        false
    }
    if (!limpou) Timber.tag(LOG_TAG_RESTAURACAO_LOCAL).e("backup_local_restore_limpeza_falha marca=%d", marca)
    return limpou
}

/** Etapa 5: o banco oficial nunca fica ausente; o novo entra por renomeação, sem auxiliar ao lado. */
private fun trocarBancoOficial(locais: LocaisRestauracao, pacote: PacotePreparado, ops: OperacoesArquivo) {
    removerAuxiliares(locais.banco, ops)
    // Aparelho novo: a pasta databases/ pode ainda não existir.
    locais.banco.parentFile?.mkdirs()
    val tamanho = tamanhoComprovado(pacote.banco)
    check(ops.renomearDuravel(pacote.banco, locais.banco) && tamanhoComprovado(locais.banco) == tamanho) {
        textoTecnico("renomear:${locais.banco.name}")
    }
}

private fun removerAuxiliares(banco: File, ops: OperacoesArquivo) {
    SUFIXOS_AUXILIARES.map { File(banco.path + it) }.forEach { auxiliar ->
        check(ops.apagarComProva(auxiliar)) { textoTecnico("remover:${auxiliar.name}") }
    }
}

/**
 * Etapa 6, primeira metade, para pasta que existia (quem diz é o diário): a oficial vai para a guarda e o
 * marcador `.guardada` registra o passo. Quem chama grava em seguida o diário com a pasta em
 * [DiarioRestauracao.pastasGuardadas], e só depois põe a do pacote ([porPastaDoPacote]).
 *
 * Essa ordem não deixa estado ambíguo: queda antes do registro no diário encontra a pasta na guarda (a
 * devolver) ou ainda no lugar (não mexida), e o lugar oficial nunca tem a do pacote. Registrar a
 * INTENÇÃO, antes de mover, não serviria: queda logo depois dela deixaria em disco o mesmo retrato de
 * uma guarda perdida.
 */
private fun guardarPasta(locais: LocaisRestauracao, marca: Long, nome: String, ops: OperacoesArquivo) {
    val oficial = File(locais.arquivos, nome)
    check(oficial.isDirectory) { textoTecnico("esperado=$nome como pasta recebido=ausente ou arquivo") }
    check(ops.renomearDuravel(oficial, File(locais.guarda(marca), nome))) { textoTecnico("guardar:$nome") }
    criarMarcador(locais.marcadorGuardada(marca, nome), ops)
}

/** Etapa 6, segunda metade: a pasta do pacote entra no lugar oficial. Se o pacote não trouxe ([nova] nula), nada entra. */
private fun porPastaDoPacote(locais: LocaisRestauracao, nome: String, nova: File?, ops: OperacoesArquivo) {
    if (nova != null) {
        check(ops.renomearDuravel(nova, File(locais.arquivos, nome))) { textoTecnico("renomear:$nome") }
    }
}

/** Cria o marcador de passo (arquivo vazio) e sincroniza a pasta dele. Repetir não é erro. */
private fun criarMarcador(marcador: File, ops: OperacoesArquivo) {
    check(marcador.createNewFile() || marcador.isFile) { textoTecnico("marcar:${marcador.name}") }
    marcador.parentFile?.let(ops::sincronizar)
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
        check(comprovadamenteSemDados(auxiliar)) {
            textoTecnico("auxiliar com dados ao lado do banco novo: ${auxiliar.name}=${auxiliar.length()} bytes")
        }
    }
}

/**
 * Etapa 8. Com `CONCLUIDA` em disco a restauração vale mesmo que o app morra durante a limpeza.
 *
 * Se não der para gravar `CONCLUIDA`, a troca é desfeita agora e a falha é relatada. O diário
 * `TROCANDO` não pode ficar (a próxima abertura desfaria uma restauração dada como concluída) e
 * também não pode ser apagado com a guarda em disco (guarda sem diário é lida como diário perdido).
 */
private fun concluirTroca(
    locais: LocaisRestauracao,
    diario: DiarioRestauracao,
    ops: OperacoesArquivo,
    antesDaEtapa: (EtapaTroca) -> Unit
) {
    try {
        antesDaEtapa(EtapaTroca.CONCLUSAO)
        gravarDiario(locais, diario.copy(fase = FaseRestauracao.CONCLUIDA), ops)
    } catch (e: Exception) {
        Timber.tag(LOG_TAG_RESTAURACAO_LOCAL).e(e, "backup_local_restore_conclusao_falha marca=%d", diario.marca)
        val desfeita = desfazerTroca(locais, diario, ops)
        throw FalhaTrocaLocal(EtapaTroca.CONCLUSAO, if (desfeita) DesfechoFalha.DESFEITA else DesfechoFalha.GRAVE, e)
    }
    // Com CONCLUIDA em disco a troca não pode mais ser desfeita (a guarda pode ter saído pela metade).
    // Sem prova da limpeza, é falha grave com o estado do backup no lugar: a partida só limpa.
    if (!limparMarcaEDepoisODiario(locais, diario.marca, ops)) {
        throw FalhaTrocaLocal(
            EtapaTroca.CONCLUSAO, DesfechoFalha.GRAVE,
            IllegalStateException(textoTecnico("restauração concluída, limpeza não terminou"))
        )
    }
}

/**
 * Devolve o estado guardado em `trabalho/<marca>/guarda`. Serve ao erro durante a troca e à partida
 * do app. `false` se algo não pôde ser devolvido; nesse caso diário, guarda, marcadores e descarte
 * ficam no lugar. `false` também se tudo foi devolvido mas a limpeza não terminou: o diário em disco
 * diz `DESFEITA`, e repetir só limpa.
 *
 * Idempotente enquanto houver diário em disco: pode ser repetido depois de outra queda, em qualquer
 * ponto, até a limpeza final. O banco e os auxiliares voltam por CÓPIA (a guarda do banco continua
 * inteira até a limpeza final, e é exigida em toda tentativa: não há marcador que possa encobrir a
 * perda dela). Cada pasta volta por renomeação, e o estado dela é relido do disco a cada tentativa
 * ([estadoDaPastaNoDesfazer]).
 *
 * Antes de tocar em qualquer coisa, tudo é conferido contra o diário, só com leitura
 * ([conferirGuarda]). Se não fecha, devolve `false` sem apagar nada: a pasta do backup NUNCA é mantida
 * em silêncio no lugar de uma pasta que se perdeu.
 *
 * Devolução de uma pasta que existia e está na guarda, nesta ordem:
 * 1. a pasta que está no lugar oficial (a do pacote) é RENOMEADA para o descarte
 *    ([LocaisRestauracao.descarte]); se não há pasta no lugar oficial, o descarte é criado vazio;
 * 2. a guardada é renomeada de volta para o lugar oficial;
 * 3. só então o marcador `.devolvida` é gravado.
 * Nada é apagado nesses passos: o descarte só sai na limpeza final.
 *
 * Ordem do fim: devolve tudo, grava o diário `DESFEITA`, apaga `trabalho/<marca>` e, por último, o
 * diário. Uma queda durante a limpeza encontra `DESFEITA` na próxima abertura, que só limpa. Se
 * `DESFEITA` não puder ser gravado, devolve `false` com tudo preservado (a repetição refaz).
 *
 * Como distingue "já desfeito" de "guarda perdida":
 * - o diário em disco diz `CONCLUIDA` para esta marca: a restauração vale; devolve `false` sem tocar em
 *   nada, mesmo que quem chama tenha o `TROCANDO` na memória.
 * - o diário em disco diz `DESFEITA` para esta marca: já foi desfeito; termina a limpeza (`true` se terminou). É a
 *   ÚNICA prova aceita de "já desfeito", com ou sem `trabalho/<marca>` em disco.
 * - `trabalho/<marca>` não existe (e o diário em disco não diz `DESFEITA`): não há de onde devolver;
 *   devolve `false` sem tocar em nada, haja ou não diário em disco. Pasta e diário ausentes NÃO provam
 *   desfazer concluído: no desfazer imediato o diário vem da memória, e é assim que fica o disco se o
 *   estado de trabalho se perder no meio da troca. Depois de um desfazer que terminou e limpou tudo,
 *   quem repete é a partida, que não acha diário e devolve [Recuperacao.NADA].
 * - `trabalho/<marca>` existe mas a guarda não é uma pasta (sumiu, ou há um arquivo no lugar): devolve
 *   `false` sem tocar em nada, mesmo que o diário diga que não havia banco nem pastas.
 * - `trabalho/<marca>` existe sem o banco na guarda e `haviaBanco == true`: devolve `false` sem
 *   tocar em nada. O banco oficial só é apagado quando o diário diz que não havia banco antes.
 * - pasta que o diário diz que existia: ver a tabela de [estadoDaPastaNoDesfazer]. "Guarda ausente"
 *   só é aceita com prova: o descarte, o marcador `.devolvida` (gravado depois da volta), ou o diário
 *   dizendo que a pasta não chegou a ser guardada. A falta do marcador `.guardada` não prova nada.
 * - pasta que o diário diz que não existia: a que estiver no lugar oficial (a do pacote) é removida.
 * - `trocaPastas == false` (pacote só com o banco): nenhuma pasta é tocada.
 */
internal fun desfazerTroca(
    locais: LocaisRestauracao,
    diario: DiarioRestauracao,
    ops: OperacoesArquivo = OperacoesArquivo()
): Boolean {
    // Só uma troca em curso se desfaz: concluída, a guarda pode já estar apagada pela metade.
    if (diario.fase != FaseRestauracao.TROCANDO) return false

    // Repetição depois de uma queda na limpeza: tudo já foi devolvido, falta só limpar.
    val emDisco = lerDiario(locais)
    if (emDisco != null && emDisco.marca == diario.marca) {
        if (emDisco.fase == FaseRestauracao.DESFEITA) return limparMarcaEDepoisODiario(locais, diario.marca, ops)
        if (emDisco.fase == FaseRestauracao.CONCLUIDA) return false
    }

    // Sem a pasta da marca não há de onde devolver, e a ausência dela (mesmo junto com a do diário)
    // não prova que já foi desfeito: quem prova é só o diário DESFEITA, conferido acima.
    if (!locais.pastaDaMarca(diario.marca).isDirectory) {
        Timber.tag(LOG_TAG_RESTAURACAO_LOCAL).e(
            "backup_local_restore_desfazer_falha marca=%d esperado=pasta da marca recebido=ausente ou arquivo diarioEmDisco=%s",
            diario.marca, locais.diario.exists()
        )
        return false
    }

    val guarda = locais.guarda(diario.marca)
    try {
        conferirGuarda(locais, diario)
        devolverBanco(locais.banco, guarda, diario.arquivosDoBanco, ops)
        if (diario.trocaPastas) devolverPastas(locais, diario, ops)
        // As remoções do desfazer (banco novo quando não havia banco, pasta que não existia) não passam
        // por renomeação: as duas pastas oficiais vão ao disco ANTES de o diário dizer DESFEITA. Sem
        // isso, uma queda de energia traria o banco ou a pasta do backup de volta sem diário que mande
        // desfazer.
        listOfNotNull(locais.banco.absoluteFile.parentFile, locais.arquivos)
            .filter { it.isDirectory }
            .forEach(ops::sincronizar)
        gravarDiario(locais, diario.copy(fase = FaseRestauracao.DESFEITA), ops)
    } catch (e: Exception) {
        Timber.tag(LOG_TAG_RESTAURACAO_LOCAL).e(
            e, "backup_local_restore_desfazer_falha marca=%d haviaBanco=%s", diario.marca, diario.haviaBanco
        )
        return false
    }

    return limparMarcaEDepoisODiario(locais, diario.marca, ops)
}

/**
 * Devolve o banco e os auxiliares que o manifesto do diário ([arquivos]) diz que existiam. Quem manda é o
 * manifesto, nunca o que se acha na guarda: um esperado que falte lança. No fim, o lugar oficial é relido
 * e tem de ser exatamente o manifesto.
 */
private fun devolverBanco(banco: File, guarda: File, arquivos: Map<String, Long>, ops: OperacoesArquivo) {
    val guardado = File(guarda, banco.name)
    removerAuxiliares(banco, ops)
    if ("" in arquivos) {
        // Mesmo protocolo da ida: copia ao lado e renomeia, para o caminho oficial nunca ficar vazio.
        val temporario = File(banco.path + SUFIXO_TEMPORARIO_DESFAZER)
        try {
            ops.copiarComProva(guardado, temporario)
            check(ops.renomearDuravel(temporario, banco)) { textoTecnico("renomear:${banco.name}") }
        } finally {
            // Só existe aqui se a cópia ou a renomeação falhou (o desfazer já é falha). Se não sair, a
            // repetição o regrava por cima.
            if (temporario.exists() && !temporario.delete()) {
                Timber.tag(LOG_TAG_RESTAURACAO_LOCAL).w("backup_local_restore_sobra nome=%s", temporario.name)
            }
        }
    } else {
        // Aparelho sem banco antes da restauração: o estado de antes é "sem banco".
        check(ops.apagarComProva(banco)) { textoTecnico("remover:${banco.name}") }
    }
    (arquivos.keys - "").forEach { ops.copiarComProva(File(guardado.path + it), File(banco.path + it)) }

    val devolvidos = arquivosDoBanco(banco)
    check(devolvidos == arquivos) { textoTecnico("banco devolvido: esperado=$arquivos recebido=$devolvidos") }
}

/** Como está, em disco, uma pasta que o diário diz que existia. Ver [estadoDaPastaNoDesfazer]. */
internal enum class EstadoPastaNoDesfazer {
    /** O diário diz que a pasta não chegou a ser guardada, e ela está no lugar oficial: nada a fazer. */
    NAO_MEXIDA,

    /** A guardada está na guarda: (re)fazer a devolução. */
    A_DEVOLVER,

    /** Já voltou ao lugar oficial, mas o app morreu antes do marcador: falta só gravar `.devolvida`. */
    DEVOLVIDA_SEM_MARCADOR,

    /** Já voltou e o marcador `.devolvida` está gravado: nada a fazer. */
    DEVOLVIDA,

    /** Não fecha (guarda perdida ou combinação impossível): falha grave, nada é apagado. */
    NAO_FECHA
}

/**
 * Classifica, SÓ COM LEITURA, a pasta [nome] (que o diário diz que existia). É a única regra, usada
 * pela conferência e pela devolução, para as duas não divergirem.
 *
 * "Saiu" = o diário lista a pasta em [DiarioRestauracao.pastasGuardadas] OU o marcador `.guardada` está
 * em disco. "Não saiu" exige que o diário diga que ela não foi guardada (o marcador só acrescenta).
 *
 * | Guarda | Oficial | Descarte | Saiu | `.devolvida` | Estado |
 * | --- | --- | --- | --- | --- | --- |
 * | está | não importa | não está | não importa | não | [EstadoPastaNoDesfazer.A_DEVOLVER] |
 * | está | não está | está | não importa | não | `A_DEVOLVER` (queda entre o descarte e a volta) |
 * | está | está | está | não importa | não importa | `NAO_FECHA` (ver abaixo) |
 * | está | não importa | não importa | não importa | sim | `NAO_FECHA` (o marcador só é gravado depois da volta) |
 * | não está | está | não importa | não importa | sim | [EstadoPastaNoDesfazer.DEVOLVIDA] |
 * | não está | está | está | não importa | não | [EstadoPastaNoDesfazer.DEVOLVIDA_SEM_MARCADOR] |
 * | não está | está | não está | não | não | [EstadoPastaNoDesfazer.NAO_MEXIDA] |
 * | não está | está | não está | sim | não | `NAO_FECHA`: a guarda se perdeu |
 * | não está | não está | não importa | não importa | não importa | `NAO_FECHA`: a pasta não está em lugar nenhum |
 *
 * "Está" quer dizer que é uma PASTA. Se na guarda, no lugar oficial ou no descarte há algo que existe
 * e não é pasta, o estado é `NAO_FECHA` antes de qualquer linha da tabela: um arquivo não é a pasta de
 * antes, não prova a devolução e também não é "ausente". Do mesmo modo, um marcador que existe e não é
 * arquivo regular é `NAO_FECHA`: não foi a restauração que o gravou.
 *
 * Guarda, oficial e descarte presentes ao mesmo tempo: a pasta do pacote já foi para o descarte e
 * outra apareceu no lugar oficial antes de a guardada voltar (outro código do app a recriou). A
 * escolha é NÃO adivinhar: falha preservando as três. A versão de antes continua inteira na guarda,
 * mas a saída não é automática (resíduo 3 do topo do arquivo).
 */
internal fun estadoDaPastaNoDesfazer(
    locais: LocaisRestauracao,
    diario: DiarioRestauracao,
    nome: String
): EstadoPastaNoDesfazer {
    val marca = diario.marca
    val entradas = listOf(
        File(locais.guarda(marca), nome), File(locais.arquivos, nome), locais.descarte(marca, nome)
    )
    // Arquivo no lugar de pasta não é a pasta de antes, não é prova e não é "ausente".
    if (entradas.any { !comprovadamenteAusente(it) && !it.isDirectory }) return EstadoPastaNoDesfazer.NAO_FECHA
    val (naGuarda, oficial, descarte) = entradas.map { it.isDirectory }
    val marcadorGuardada = locais.marcadorGuardada(marca, nome)
    val marcadorDevolvida = locais.marcadorDevolvida(marca, nome)
    if (listOf(marcadorGuardada, marcadorDevolvida).any { !comprovadamenteAusente(it) && !it.isFile }) {
        return EstadoPastaNoDesfazer.NAO_FECHA
    }
    val saiu = nome in diario.pastasGuardadas || marcadorGuardada.isFile
    val devolvida = marcadorDevolvida.isFile
    return when {
        naGuarda && (devolvida || (oficial && descarte)) -> EstadoPastaNoDesfazer.NAO_FECHA
        naGuarda -> EstadoPastaNoDesfazer.A_DEVOLVER
        !oficial -> EstadoPastaNoDesfazer.NAO_FECHA
        devolvida -> EstadoPastaNoDesfazer.DEVOLVIDA
        descarte -> EstadoPastaNoDesfazer.DEVOLVIDA_SEM_MARCADOR
        !saiu -> EstadoPastaNoDesfazer.NAO_MEXIDA
        else -> EstadoPastaNoDesfazer.NAO_FECHA
    }
}

/** Para o log da falha: o que havia em disco para a pasta que não fechou. */
private fun retratoDaPasta(locais: LocaisRestauracao, diario: DiarioRestauracao, nome: String): String = textoTecnico(
    "pasta=$nome guardadaNoDiario=${nome in diario.pastasGuardadas} guarda=${File(locais.guarda(diario.marca), nome).exists()} " +
        "oficial=${File(locais.arquivos, nome).exists()} descarte=${locais.descarte(diario.marca, nome).exists()} " +
        "guardada=${locais.marcadorGuardada(diario.marca, nome).exists()} " +
        "devolvida=${locais.marcadorDevolvida(diario.marca, nome).exists()}"
)

/**
 * Confere, SÓ COM LEITURA e antes de o desfazer tocar em qualquer coisa, se o que há em disco fecha
 * com o diário. Lança (e o desfazer devolve `false`, preservando tudo) quando:
 *
 * - a guarda não existe como pasta. Ela é criada antes do diário `TROCANDO` mesmo vazia, então a falta
 *   dela é perda, e sem ela não se apaga o banco oficial nem com `haviaBanco == false`;
 * - o banco e os auxiliares na guarda não são exatamente os do diário ([DiarioRestauracao.arquivosDoBanco]):
 *   falta um, sobra um, um não é arquivo ou o tamanho é outro;
 * - uma pasta que existia está num estado que não fecha ([EstadoPastaNoDesfazer.NAO_FECHA]);
 * - há na guarda uma pasta que o diário diz que não existia, ou que não entrava na troca.
 *
 * Guarda ausente nunca é lida como "não existia": quem diz o que existia é o diário.
 */
private fun conferirGuarda(locais: LocaisRestauracao, diario: DiarioRestauracao) {
    val guarda = locais.guarda(diario.marca)
    check(guarda.isDirectory) {
        textoTecnico("esperado=guarda como pasta recebido=${if (guarda.exists()) "arquivo" else "ausente"}")
    }
    val guardados = arquivosDoBanco(File(guarda, locais.banco.name))
    check(guardados == diario.arquivosDoBanco) {
        textoTecnico("banco na guarda: esperado=${diario.arquivosDoBanco} recebido=$guardados")
    }

    PASTAS_RESTAURADAS.forEach { nome ->
        if (!diario.trocaPastas || nome !in diario.pastasQueExistiam) {
            check(comprovadamenteAusente(File(guarda, nome))) {
                textoTecnico("esperado=guarda sem $nome recebido=$nome na guarda")
            }
            return@forEach
        }
        check(estadoDaPastaNoDesfazer(locais, diario, nome) != EstadoPastaNoDesfazer.NAO_FECHA) {
            textoTecnico("estado que não fecha: ${retratoDaPasta(locais, diario, nome)}")
        }
    }
}

/**
 * Devolve as pastas. Pasta que não existia: remove a que estiver no lugar oficial (a do pacote). Pasta
 * que existia: age pelo estado relido do disco ([estadoDaPastaNoDesfazer]); só
 * [EstadoPastaNoDesfazer.A_DEVOLVER] move alguma coisa ([devolverPasta]). No fim, todas são relidas.
 */
private fun devolverPastas(locais: LocaisRestauracao, diario: DiarioRestauracao, ops: OperacoesArquivo) {
    PASTAS_RESTAURADAS.forEach { nome ->
        val oficial = File(locais.arquivos, nome)
        if (nome !in diario.pastasQueExistiam) {
            check(ops.apagarPastaComProva(oficial)) { textoTecnico("remover:$nome") }
            return@forEach
        }
        when (estadoDaPastaNoDesfazer(locais, diario, nome)) {
            EstadoPastaNoDesfazer.A_DEVOLVER -> devolverPasta(locais, diario.marca, nome, ops)
            // A pasta voltou e o app morreu antes do marcador: o descarte é a prova; só falta marcar.
            EstadoPastaNoDesfazer.DEVOLVIDA_SEM_MARCADOR ->
                criarMarcador(locais.marcadorDevolvida(diario.marca, nome), ops)
            EstadoPastaNoDesfazer.NAO_MEXIDA, EstadoPastaNoDesfazer.DEVOLVIDA -> Unit
            // Já conferido antes de começar; se mudou no meio do desfazer, para sem apagar nada.
            EstadoPastaNoDesfazer.NAO_FECHA ->
                error(textoTecnico("estado que não fecha: ${retratoDaPasta(locais, diario, nome)}"))
        }
    }

    // Prova do conjunto, antes de o diário dizer DESFEITA.
    PASTAS_RESTAURADAS.forEach { nome ->
        val fechou = if (nome in diario.pastasQueExistiam) {
            estadoDaPastaNoDesfazer(locais, diario, nome) in
                listOf(EstadoPastaNoDesfazer.NAO_MEXIDA, EstadoPastaNoDesfazer.DEVOLVIDA)
        } else {
            comprovadamenteAusente(File(locais.arquivos, nome))
        }
        check(fechou) { textoTecnico("não voltou: ${retratoDaPasta(locais, diario, nome)}") }
    }
}

/**
 * Os três passos da devolução de uma pasta que está na guarda. Nada é apagado: a pasta do pacote vai
 * para o descarte, a guardada volta, e só então o marcador `.devolvida` é gravado. Repetir depois de
 * uma queda em qualquer ponto é seguro: enquanto a guardada está na guarda, o passo 1 só acontece se
 * ainda não foi feito (descarte ausente), e depois da volta o estado já não é "a devolver".
 */
private fun devolverPasta(locais: LocaisRestauracao, marca: Long, nome: String, ops: OperacoesArquivo) {
    val oficial = File(locais.arquivos, nome)
    val descarte = locais.descarte(marca, nome)
    // Passo 1: a prova de que a pasta do pacote saiu do lugar oficial.
    criarPastaDuravel(checkNotNull(descarte.parentFile), ops)
    if (!comprovadamenteAusente(oficial)) {
        check(ops.renomearDuravel(oficial, descarte)) { textoTecnico("descartar:$nome") }
    } else {
        // O pacote não trouxe esta pasta (ou a queda veio antes de ela entrar): o descarte vazio é o
        // que vai separar "já devolvida" de "guarda perdida" se o app morrer antes do marcador.
        criarPastaDuravel(descarte, ops)
    }
    // Passo 2: a de antes volta.
    check(ops.renomearDuravel(File(locais.guarda(marca), nome), oficial)) { textoTecnico("devolver:$nome") }
    // Passo 3: só agora, com a pasta de volta.
    criarMarcador(locais.marcadorDevolvida(marca, nome), ops)
}

/** Cria [pasta] (se ainda não existe) e sincroniza a pasta que a contém. */
private fun criarPastaDuravel(pasta: File, ops: OperacoesArquivo) {
    check(pasta.mkdirs() || pasta.isDirectory) { textoTecnico("criar:${pasta.name}") }
    pasta.parentFile?.let(ops::sincronizar)
}

/** Sufixo da cópia que o desfazer faz ao lado do banco oficial antes de renomear. */
internal const val SUFIXO_TEMPORARIO_DESFAZER = ".desfazer_tmp"

internal enum class Recuperacao {
    /** Não havia nada pendente. */
    NADA,

    /** Havia sobra de uma restauração que não chegou a trocar nada (sem guarda, ou `PREPARANDO`); foi apagada. */
    LIMPOU_SOBRAS,

    /**
     * Uma restauração interrompida no meio da troca foi desfeita: o estado é o de antes. Vale também
     * para o diário `DESFEITA` (o desfazer terminou numa execução anterior e só faltava a limpeza).
     */
    DESFEZ,

    /** A restauração já tinha concluído; só faltava a limpeza. O estado é o do backup. */
    CONCLUIU_LIMPEZA,

    /**
     * Não foi possível desfazer nem conferir, há guarda sem diário, ou o diário é ilegível: nada é apagado, e
     * diário, guarda, marcadores e descarte ficam no lugar. Ou o estado oficial já está resolvido e só a
     * limpeza não terminou: o diário fica e a próxima abertura tenta limpar de novo, sem mexer em nada oficial.
     */
    FALHOU
}

/**
 * Chamada antes de qualquer abertura do banco. Não propaga `Exception`: qualquer uma é registrada e
 * vira [Recuperacao.FALHOU].
 *
 * - sem pasta de trabalho, ou vazia: [Recuperacao.NADA], sem criar nada;
 * - SEM diário e sem guarda, marcador nem descarte (só restos do preparo do pacote): apaga;
 * - SEM diário e com guarda, marcador ou descarte em alguma pasta: o diário se perdeu. O diário é
 *   gravado antes da guarda e só sai depois dela, então isso nunca é sobra legítima. NÃO apaga nada
 *   e devolve [Recuperacao.FALHOU];
 * - SEM diário e com o temporário de um diário que já tinha passado de `PREPARANDO`: também é diário
 *   perdido. NÃO apaga nada e devolve [Recuperacao.FALHOU];
 * - diário `PREPARANDO`: nada oficial foi tocado; apaga. Se houver marcador, descarte ou pasta dentro
 *   de alguma guarda, a fase e o disco se contradizem (resíduo 1 do topo do arquivo): NÃO apaga nada
 *   e devolve [Recuperacao.FALHOU]. O mesmo se uma guarda existe e não dá para listar;
 * - diário `TROCANDO`: desfaz ([desfazerTroca]) e apaga o que sobrar. Se a guarda não existe como
 *   pasta (ou qualquer outra coisa não fecha com o diário), NÃO apaga nada e devolve
 *   [Recuperacao.FALHOU];
 * - diário `DESFEITA`: já foi desfeito; só limpa e devolve [Recuperacao.DESFEZ];
 * - diário `CONCLUIDA`: só limpa, mantendo o estado novo;
 * - em todos os casos que limpam, limpeza sem prova de que terminou devolve [Recuperacao.FALHOU];
 * - diário ILEGÍVEL, com ou sem pasta ao lado: NÃO apaga nada e devolve [Recuperacao.FALHOU]. O estado
 *   da troca é desconhecido: ao lado pode estar a única cópia do estado de antes e, sozinho, ele é o
 *   único sinal de que o banco no lugar oficial pode ser o do pacote, com a guarda perdida. O diário é
 *   gravado por temporário e renomeação, então isso só acontece com disco danificado ou erro de
 *   leitura; repetir o aviso é melhor do que seguir como se nada houvesse.
 *
 * Exclusão mútua: como [trocarEstadoLocal], supõe que nenhuma restauração roda ao mesmo tempo. A
 * trava do PR 3 tem de cobrir também esta chamada.
 */
internal fun recuperarRestauracaoInterrompida(
    locais: LocaisRestauracao,
    ops: OperacoesArquivo = OperacoesArquivo()
): Recuperacao = try {
    if (comprovadamenteAusente(locais.trabalho)) {
        Recuperacao.NADA
    } else {
        val sobras = checkNotNull(locais.trabalho.listFiles()) { textoTecnico("listar:trabalho") }
        val pastas = sobras.filter { it != locais.diario && it.isDirectory }
        val leitura = examinarDiario(locais)
        when {
            sobras.isEmpty() -> Recuperacao.NADA
            leitura is LeituraDiario.Ilegivel ->
                falhaPreservandoTudo(textoTecnico("esperado=diario legivel recebido=ilegivel"), sobras)
            leitura !is LeituraDiario.Lido ->
                if (pastas.any(::temGuardaMarcadorOuDescarte)) {
                    falhaPreservandoTudo(textoTecnico("esperado=diario recebido=guarda sem diario"), sobras)
                } else if (temporarioDeDiarioPerdido(locais)) {
                    falhaPreservandoTudo(textoTecnico("esperado=diario recebido=só o temporario dele"), sobras)
                } else {
                    seLimpou(limparSobras(locais, ops, marcaResolvida = null), Recuperacao.LIMPOU_SOBRAS)
                }
            leitura.diario.fase == FaseRestauracao.PREPARANDO ->
                if (pastas.any(::temSinalDeTroca)) {
                    falhaPreservandoTudo(textoTecnico("esperado=nada trocado (PREPARANDO) recebido=sinal de troca"), sobras)
                } else {
                    seLimpou(limparSobras(locais, ops, leitura.diario.marca), Recuperacao.LIMPOU_SOBRAS)
                }
            leitura.diario.fase == FaseRestauracao.CONCLUIDA ->
                seLimpou(limparSobras(locais, ops, leitura.diario.marca), Recuperacao.CONCLUIU_LIMPEZA)
            leitura.diario.fase == FaseRestauracao.DESFEITA ->
                seLimpou(limparSobras(locais, ops, leitura.diario.marca), Recuperacao.DESFEZ)
            desfazerTroca(locais, leitura.diario, ops) ->
                seLimpou(limparSobras(locais, ops, leitura.diario.marca), Recuperacao.DESFEZ)
            else -> Recuperacao.FALHOU
        }
    }
} catch (e: Exception) {
    Timber.tag(LOG_TAG_RESTAURACAO_LOCAL).e(e, "backup_local_restore_recuperacao_falha")
    Recuperacao.FALHOU
}

/** O [resultado] só vale com a limpeza comprovada; o estado oficial não muda por causa dela. */
private fun seLimpou(limpou: Boolean, resultado: Recuperacao): Recuperacao {
    if (limpou) return resultado
    Timber.tag(LOG_TAG_RESTAURACAO_LOCAL).e("backup_local_restore_limpeza_falha resultado=%s", resultado)
    return Recuperacao.FALHOU
}

/**
 * O primeiro diário é `PREPARANDO`, e os seguintes são gravados por cima dele. Temporário legível de fase
 * posterior sem diário nenhum só existe se o diário se perdeu.
 */
private fun temporarioDeDiarioPerdido(locais: LocaisRestauracao): Boolean {
    val leitura = examinarDiario(locais.diarioTemporario)
    return leitura is LeituraDiario.Lido && leitura.diario.fase != FaseRestauracao.PREPARANDO
}

private fun falhaPreservandoTudo(motivo: String, sobras: Array<File>): Recuperacao {
    Timber.tag(LOG_TAG_RESTAURACAO_LOCAL).e(
        "backup_local_restore_recuperacao_falha %s sobras=%s", motivo, sobras.map { it.name }
    )
    return Recuperacao.FALHOU
}

/** Marcadores de passo (`.guardada`, `.devolvida`) gravados em [pastaDaMarca]. */
private fun temMarcador(pastaDaMarca: File): Boolean =
    checkNotNull(pastaDaMarca.listFiles()) { textoTecnico("listar:${pastaDaMarca.name}") }
        .any { it.name.endsWith(SUFIXO_GUARDADA) || it.name.endsWith(SUFIXO_DEVOLVIDA) }

/**
 * [pastaDaMarca] tem algo que só existe com diário em disco: a guarda (mesmo vazia), o descarte ou um
 * marcador de passo. Sem diário legível, isso é diário perdido.
 */
private fun temGuardaMarcadorOuDescarte(pastaDaMarca: File): Boolean =
    listOf(NOME_GUARDA, NOME_DESCARTE).any { !comprovadamenteAusente(File(pastaDaMarca, it)) } || temMarcador(pastaDaMarca)

/**
 * [pastaDaMarca] tem algo que só existe DEPOIS de o diário dizer `TROCANDO`: marcador, descarte ou
 * pasta dentro da guarda. Com `PREPARANDO` a guarda só pode ter o banco e os auxiliares dele. Só
 * enxerga pasta que existia antes: a troca do banco e a entrada de pasta que não existia não deixam
 * sinal (resíduo 1 do topo do arquivo).
 *
 * Guarda ausente é normal aqui (o diário `PREPARANDO` vem antes dela). Guarda que existe e não dá
 * para listar (arquivo no lugar, erro de leitura) lança: "não consegui ler" não é "sem sinal", e a
 * partida devolve falha sem apagar nada.
 */
private fun temSinalDeTroca(pastaDaMarca: File): Boolean {
    val guarda = File(pastaDaMarca, NOME_GUARDA)
    return !comprovadamenteAusente(File(pastaDaMarca, NOME_DESCARTE)) || temMarcador(pastaDaMarca) ||
        (!comprovadamenteAusente(guarda) && checkNotNull(guarda.listFiles()) { textoTecnico("listar:guarda") }.any { it.isDirectory })
}

/**
 * Apaga as sobras da pasta de trabalho e, só se todas saíram, o diário (por último, depois de a saída
 * delas ir ao disco). Se alguma não saiu, o diário fica e a próxima abertura termina a limpeza. `true` só
 * com prova: a pasta de trabalho, listada de novo, tem no máximo as pastas preservadas abaixo.
 *
 * A pasta da [marcaResolvida] (a do diário que autorizou a limpeza) sai inteira. Qualquer OUTRA pasta
 * com guarda, marcador ou descarte não é deste diário: fica onde está, e na próxima abertura é lida
 * como guarda sem diário (falha). Ela não impede o `true`: o que se afirma é sobre a [marcaResolvida].
 */
private fun limparSobras(locais: LocaisRestauracao, ops: OperacoesArquivo, marcaResolvida: Long?): Boolean {
    val daMarcaResolvida = marcaResolvida?.let(locais::pastaDaMarca)
    val (preservadas, apagaveis) = (listarTrabalho(locais) - setOf(locais.diario, locais.diarioTemporario))
        .partition { it.isDirectory && it != daMarcaResolvida && temGuardaMarcadorOuDescarte(it) }
    // Tenta todas antes de decidir: uma que não sai não impede as outras.
    val ficaram = apagaveis.filterNot { apagarSobra(it, ops) }
    if (ficaram.isNotEmpty()) return false
    ops.sincronizar(locais.trabalho)
    return apagarDiario(locais, ops) && preservadas.containsAll(listarTrabalho(locais))
}

/** O que há em `trabalho/`. Lança se não dá para listar: "não consegui ler" não é "vazia". */
private fun listarTrabalho(locais: LocaisRestauracao): List<File> =
    checkNotNull(locais.trabalho.listFiles()) { textoTecnico("listar:trabalho") }.toList()

private fun apagarSobra(sobra: File, ops: OperacoesArquivo): Boolean {
    val apagou = try {
        if (sobra.isDirectory) ops.apagarPastaComProva(sobra) else ops.apagarComProva(sobra)
    } catch (e: Exception) {
        Timber.tag(LOG_TAG_RESTAURACAO_LOCAL).w(e, "backup_local_restore_sobra nome=%s", sobra.name)
        false
    }
    if (!apagou) Timber.tag(LOG_TAG_RESTAURACAO_LOCAL).w("backup_local_restore_sobra nome=%s", sobra.name)
    return apagou
}
