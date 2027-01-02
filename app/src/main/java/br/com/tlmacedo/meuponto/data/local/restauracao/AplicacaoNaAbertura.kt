package br.com.tlmacedo.meuponto.data.local.restauracao

import android.util.Log
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.APLICADO
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.APLICANDO
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.CONFERINDO
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.PREPARANDO
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.PRONTO
import br.com.tlmacedo.meuponto.data.local.restauracao.PastasRestauracao.Companion.NOME_ANTIGO
import br.com.tlmacedo.meuponto.data.local.restauracao.PastasRestauracao.Companion.NOME_DA_LISTA
import br.com.tlmacedo.meuponto.data.local.restauracao.PastasRestauracao.Companion.NOME_NOVO
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import java.io.File
import java.io.IOException
import java.nio.file.FileSystemException

/** No log do sistema: na partida ainda não há Timber (spec §7.1). */
internal const val TAG_DA_PARTIDA = "MeuPontoPartida"

/** Por que a aplicação não pôde continuar. Em todos, nada foi apagado e a partida seguinte tenta de novo. */
internal enum class MotivoParada {
    /** Algo existe e não pode ser visto ou listado: "não dá para ver" não é "não existe". */
    PASTA_ILEGIVEL,

    /** Dois nomes de estado, nome desconhecido, ou algo que não é pasta no lugar dela. */
    ESTADO_DESCONHECIDO,
    SINCRONIZACAO_RECUSADA,
    RENOMEACAO_RECUSADA,
    LISTA_ILEGIVEL,

    /** Combinação que a sequência da troca não produz (spec §7.3). */
    FORA_DA_SEQUENCIA,
    BANCO_NAO_PASSOU,
    ERRO_INESPERADO
}

internal sealed interface ResultadoDaPartida {
    data object NadaAFazer : ResultadoDaPartida

    /** Só depois de o banco novo abrir e passar, nesta partida ou numa anterior. */
    data object Aplicada : ResultadoDaPartida

    /** `preparando/`: interrompido ou recusado. O estado antigo está intacto. */
    data object NaoConcluida : ResultadoDaPartida

    /** [estado]: o nome que está no disco. [detalhe] é técnico e não leva nome de arquivo da pessoa nem conteúdo. */
    data class Parada(
        val motivo: MotivoParada,
        val estado: EstadoRestauracao?,
        val item: ItemRestaurado?,
        val detalhe: String
    ) : ResultadoDaPartida
}

/** `antigo/` não existe ou só tem a pasta vazia `antigo/banco/`, criada no preparo. */
internal fun antigoSemConteudo(pastas: PastasRestauracao, estado: EstadoRestauracao): Boolean {
    val antigo = pastas.antigo(estado)
    return !existe(antigo) || listar(antigo).all { it.name == ItemRestaurado.BANCO.pasta && ehPasta(it) && listar(it).isEmpty() }
}

internal data class Renomeacao(val origem: File, val destino: File)

/**
 * Aplica a restauração que estiver pendente (spec §7.2 a §7.4). Nunca lança: todo Throwable vira resultado.
 *
 * Só renomeia e sincroniza, sempre por [disco]; não cria nem apaga nada. Nenhum progresso fica em memória: a próxima
 * ação sai do que está no disco, e por isso continuar depois de uma queda é o mesmo caminho de aplicar do começo.
 *
 * @param codigoDoApp `versionCode` do app instalado
 * @param versaoDoBanco a versão do banco deste app
 * @param conferirBanco abre e confere o banco novo no lugar oficial; só é chamada com `conferindo/` no disco
 */
internal fun aplicarRestauracaoPendente(
    pastas: PastasRestauracao,
    codigoDoApp: Int,
    versaoDoBanco: Int,
    disco: OperacoesDisco,
    conferirBanco: () -> ResultadoDaConferencia
): ResultadoDaPartida = Aplicacao(pastas, codigoDoApp, versaoDoBanco, disco, conferirBanco).executar()

/**
 * Erro inesperado sem estado identificado (spec §7.1). Sem a pasta [trabalho] não há restauração, e quem nunca restaurou
 * não pode ficar sem abrir o app por um erro passageiro. Com ela no disco, mesmo vazia, os dados podem estar pela metade.
 *
 * O erro pode ser falta de memória: é uma consulta só, e se ela ou a montagem do caminho falhar, é Parada, com as duas
 * causas no detalhe. Quando o app abre, o erro fica só no log: sem ele, ninguém saberia que a partida falhou.
 */
internal fun decidirErroInesperado(erro: Throwable, trabalho: () -> File): ResultadoDaPartida {
    var falhaDaConsulta: Throwable? = null
    val semPasta = try {
        comprovadamenteAusente(trabalho())
    } catch (e: Throwable) {
        falhaDaConsulta = e
        false
    }
    if (semPasta) {
        registrarAberturaApesarDoErro(erro)
        return ResultadoDaPartida.NadaAFazer
    }
    val consulta = falhaDaConsulta?.let { textoTecnico("; a consulta da pasta de trabalho também falhou: ${descrever(it)}") }.orEmpty()
    return ResultadoDaPartida.Parada(MotivoParada.ERRO_INESPERADO, null, null, descrever(erro) + consulta)
}

/** Nunca lança: a decisão já foi tomada, e uma falha ao registrar (inclusive falta de memória) não pode mudá-la. */
private fun registrarAberturaApesarDoErro(erro: Throwable) {
    try {
        Log.w(
            TAG_DA_PARTIDA,
            textoTecnico("partida: esperado decidir a restauração; recebido ${descrever(erro)}; sem pasta de trabalho, app aberto")
        )
    } catch (_: Throwable) {
        // Não há outro lugar para registrar: o Timber ainda não existe.
    }
}

/** Interrompe a aplicação num ponto em que ela não pode decidir ou o sistema recusou. */
private class ParadaException(val motivo: MotivoParada, val detalhe: String) : Exception()

private class Aplicacao(
    private val pastas: PastasRestauracao,
    private val codigoDoApp: Int,
    private val versaoDoBanco: Int,
    private val disco: OperacoesDisco,
    private val conferirBanco: () -> ResultadoDaConferencia
) {
    // Só para dizer onde parou. A única decisão que lê [estado] é a do erro inesperado: com ele identificado, é Parada.
    private var estado: EstadoRestauracao? = null
    private var item: ItemRestaurado? = null

    fun executar(): ResultadoDaPartida = try {
        decidir()
    } catch (e: ParadaException) {
        ResultadoDaPartida.Parada(e.motivo, estado, item, e.detalhe)
    } catch (e: IOException) {
        ResultadoDaPartida.Parada(MotivoParada.PASTA_ILEGIVEL, estado, item, descrever(e))
    } catch (e: Throwable) {
        // Inclusive falta de memória. Com estado identificado a aplicação pode estar pela metade, e deixar passar abriria o
        // app com estado misto. Sem ele, só abre se a pasta de trabalho comprovadamente não existe.
        if (estado != null) ResultadoDaPartida.Parada(MotivoParada.ERRO_INESPERADO, estado, item, descrever(e))
        else decidirErroInesperado(e) { pastas.trabalho }
    }

    /** Spec §7.2: o nome da pasta decide, e é sincronizado antes de qualquer ação. */
    private fun decidir(): ResultadoDaPartida {
        if (!existe(pastas.trabalho)) return ResultadoDaPartida.NadaAFazer
        val achados = listar(pastas.trabalho)
        if (achados.isEmpty()) return ResultadoDaPartida.NadaAFazer

        val encontrado = EstadoRestauracao.entries.find { it.pasta == achados.singleOrNull()?.name }
        if (encontrado == null || !ehPasta(pastas.de(encontrado))) {
            val conhecidos = EstadoRestauracao.entries.map { it.pasta }.filter { nome -> achados.any { it.name == nome } }
            parar(MotivoParada.ESTADO_DESCONHECIDO, textoTecnico("${achados.size} nomes na pasta de trabalho; estados: $conhecidos"))
        }
        estado = encontrado
        return when (encontrado) {
            PREPARANDO -> {
                // O nome pode ter vindo de um pacote recusado: sem confirmá-lo, uma queda de energia traria `pronto/` de
                // volta, e o pacote seria aplicado por cima dos pontos novos (P13). A lista não é lida, mesmo completa.
                sincronizar(pastas.trabalho)
                exigirAntigoSemConteudo(PREPARANDO)
                ResultadoDaPartida.NaoConcluida
            }

            PRONTO -> {
                sincronizar(pastas.trabalho)
                exigirAntigoSemConteudo(PRONTO)
                val lista = listaDoPacoteAprovado()
                if (lista == null) {
                    // Se ficasse em `pronto/`, uma falha passageira o recusaria hoje e ele seria aceito amanhã.
                    renomearEstado(PRONTO, PREPARANDO)
                    ResultadoDaPartida.NaoConcluida
                } else {
                    renomearEstado(PRONTO, APLICANDO)
                    trocar(lista)
                    conferirEConcluir()
                }
            }

            APLICANDO -> {
                // A última renomeação pode ter sido feita sem ser confirmada; a próxima só pode vir depois disso.
                pastasDaTroca().forEach(::sincronizar)
                when (val leitura = lerListaDoPacote(pastas.lista(APLICANDO))) {
                    is LeituraDaLista.Ilegivel -> parar(MotivoParada.LISTA_ILEGIVEL, leitura.motivo)
                    // O `app` da lista não conta mais: a troca já começou e só há caminho para a frente (spec §12).
                    is LeituraDaLista.Lida -> trocar(leitura.lista)
                }
                conferirEConcluir()
            }

            CONFERINDO -> {
                sincronizar(pastas.trabalho)
                conferirEConcluir()
            }

            // O banco novo já foi aprovado numa partida anterior. A sincronização do nome é de quem for apagar `antigo/`.
            APLICADO -> ResultadoDaPartida.Aplicada
        }
    }

    /** Antes de `aplicando/`, `antigo/` só pode ter a pasta vazia `antigo/banco/`. Qualquer outra coisa não se explica. */
    private fun exigirAntigoSemConteudo(estado: EstadoRestauracao) {
        if (!antigoSemConteudo(pastas, estado)) parar(MotivoParada.FORA_DA_SEQUENCIA, textoTecnico("há conteúdo em antigo/ antes de a troca começar"))
    }

    /**
     * A lista de `pronto/`, ou nulo se algo não confere **ou não pode ser lido** (spec §7.2). Só `Exception` recusa o
     * pacote; falta de memória sobe e vira Parada.
     */
    private fun listaDoPacoteAprovado(): ListaDoPacote? = try {
        (lerListaDoPacote(pastas.lista(PRONTO)) as? LeituraDaLista.Lida)?.lista?.takeIf { pacoteConfere(it) }
    } catch (_: Exception) {
        null
    }

    private fun pacoteConfere(lista: ListaDoPacote): Boolean {
        val novo = pastas.novo(PRONTO)
        val pastaDoBanco = File(novo, ItemRestaurado.BANCO.pasta)
        return lista.app == codigoDoApp && lista.banco.userVersion == versaoDoBanco &&
            nomesEm(pastas.de(PRONTO)) == setOf(NOME_DA_LISTA, NOME_NOVO, NOME_ANTIGO) &&
            // Sem `antigo/banco/` a primeira renomeação não teria para onde ir, e na abertura não se cria pasta.
            ehPasta(File(pastas.antigo(PRONTO), ItemRestaurado.BANCO.pasta)) &&
            nomesEm(novo) == lista.itens.map { it.pasta }.toSet() &&
            // Exatamente um arquivo: um auxiliar ao lado, mesmo vazio, não veio do preparo.
            nomesEm(pastaDoBanco) == setOf(pastas.banco.name) &&
            lista.itens.filter { it != ItemRestaurado.BANCO }
                .all { pastaDoPacoteConfere(File(novo, it.pasta), lista.arquivosDe(it)) } &&
            bancoConfere(File(pastaDoBanco, pastas.banco.name), lista.banco)
    }

    /** Spec §7.3: uma renomeação de cada vez, relendo o disco antes de cada uma. */
    private fun trocar(lista: ListaDoPacote) {
        // O conteúdo do que já está trocado é conferido no começo e no fim; no meio só se olha o que existe, porque
        // conferir lê o banco inteiro e ninguém mais escreve ali.
        var conferir = true
        while (true) {
            val proxima = proximaRenomeacao(lista, conferir) ?: break
            conferir = false
            renomear(proxima)
        }
        proximaRenomeacao(lista, conferir = true)?.let {
            parar(MotivoParada.FORA_DA_SEQUENCIA, textoTecnico("item por trocar depois do fim da troca"))
        }
        item = null
        pastasDaTroca().forEach(::sincronizar)
        renomearEstado(APLICANDO, CONFERINDO)
    }

    /**
     * Lê a situação de todos os itens, exige que o quadro inteiro seja um dos que a sequência produz e devolve a próxima
     * renomeação, ou nulo se está tudo trocado.
     */
    private fun proximaRenomeacao(lista: ListaDoPacote, conferir: Boolean): Renomeacao? {
        item = null
        exigirSoOConhecido(lista)
        var proxima: Renomeacao? = null
        var itemDaVez: ItemRestaurado? = null
        for (atual in lista.itens) {
            item = atual
            val situacao = situacaoDe(atual, lista, conferir)
            if (itemDaVez == null) {
                if (situacao.renomeacao != null) {
                    itemDaVez = atual
                    proxima = situacao.renomeacao
                }
            } else if (!situacao.noComeco) {
                parar(
                    MotivoParada.FORA_DA_SEQUENCIA,
                    textoTecnico("${atual.pasta} saiu do começo com ${itemDaVez.pasta} por trocar")
                )
            }
        }
        item = itemDaVez
        return proxima
    }

    /** [renomeacao] nula: trocado. [noComeco]: nada deste item foi movido ainda. */
    private class Situacao(val renomeacao: Renomeacao?, val noComeco: Boolean)

    private fun situacaoDe(atual: ItemRestaurado, lista: ListaDoPacote, conferir: Boolean): Situacao {
        if (atual == ItemRestaurado.BANCO) {
            val etapa = lerEtapaDoBanco(pastas) { !conferir || bancoConfere(pastas.banco, lista.banco) }
            if (etapa is EtapaDoBanco.ForaDaSequencia) parar(MotivoParada.FORA_DA_SEQUENCIA, etapa.detalhe)
            return Situacao(renomeacaoDoBanco(pastas, etapa), noComeco = etapa == EtapaDoBanco.Intacto)
        }
        val etapa = lerEtapaDaPasta(pastas, atual) { !conferir || pastaNoLugarConfere(pastas, atual, lista.arquivosDe(atual)) }
        if (etapa is EtapaDaPasta.ForaDaSequencia) parar(MotivoParada.FORA_DA_SEQUENCIA, etapa.detalhe)
        return Situacao(
            renomeacaoDaPasta(pastas, atual, etapa),
            noComeco = etapa == EtapaDaPasta.Intacta || etapa == EtapaDaPasta.NaoExistia
        )
    }

    /** Nada além do que a sequência produz na pasta do estado, em `novo/` e em `antigo/`. */
    private fun exigirSoOConhecido(lista: ListaDoPacote) {
        val itens = lista.itens.map { it.pasta }.toSet()
        val doBanco = (listOf("") + AUXILIARES_NA_ORDEM).map { pastas.banco.name + it }.toSet()
        val banco = ItemRestaurado.BANCO.pasta
        val emAntigo = nomesEm(pastas.antigo(APLICANDO))
        // Só existem depois de a antiga ser guardada, e o pacote só com o banco nem toca em `datastore`.
        val recriadas = if (ItemRestaurado.DATASTORE.pasta in emAntigo) emAntigo.filter(::ehRecriada).toSet() else emptySet()

        val conhecido = nomesEm(pastas.de(APLICANDO)) == setOf(NOME_DA_LISTA, NOME_NOVO, NOME_ANTIGO) &&
            itens.containsAll(nomesEm(pastas.novo(APLICANDO))) &&
            (nomesEm(File(pastas.novo(APLICANDO), banco)) - pastas.banco.name).isEmpty() &&
            itens.containsAll(emAntigo - recriadas) &&
            doBanco.containsAll(nomesEm(File(pastas.antigo(APLICANDO), banco)))
        if (!conhecido) parar(MotivoParada.FORA_DA_SEQUENCIA, textoTecnico("há algo que a troca não produz em novo/ ou em antigo/"))
    }

    /** Spec §7.4: só depois de o banco novo abrir e passar o nome vira `aplicado/`. A lista e o hash não são usados aqui. */
    private fun conferirEConcluir(): ResultadoDaPartida {
        item = ItemRestaurado.BANCO
        val resultado = try {
            conferirBanco()
        } catch (e: Exception) {
            ResultadoDaConferencia.NaoPassou(descrever(e))
        }
        if (resultado is ResultadoDaConferencia.NaoPassou) parar(MotivoParada.BANCO_NAO_PASSOU, resultado.detalhe)
        item = null
        renomearEstado(CONFERINDO, APLICADO)
        return ResultadoDaPartida.Aplicada
    }

    /** As pastas em que a troca renomeia algo, mais a do nome do estado (spec §7.3). */
    private fun pastasDaTroca(): List<File> {
        val banco = ItemRestaurado.BANCO.pasta
        val novo = pastas.novo(APLICANDO)
        val antigo = pastas.antigo(APLICANDO)
        return listOf(
            pastas.trabalho, pastas.banco.absoluteFile.parentFile!!, pastas.arquivos, novo, File(novo, banco), antigo, File(antigo, banco)
        )
    }

    private fun nomesEm(pasta: File): Set<String> = listar(pasta).map { it.name }.toSet()

    private fun renomearEstado(de: EstadoRestauracao, para: EstadoRestauracao) = renomear(Renomeacao(pastas.de(de), pastas.de(para))) {
        estado = para
    }

    /** [aoMover] roda quando a renomeação aparece no disco, mesmo que a sincronização dela tenha sido recusada. */
    private fun renomear(renomeacao: Renomeacao, aoMover: () -> Unit = {}) {
        try {
            disco.renomear(renomeacao.origem, renomeacao.destino)
            aoMover()
        } catch (e: SincronizacaoRecusadaException) {
            // Seguir deixaria duas renomeações sem confirmação, e uma queda de energia poderia trocar a ordem delas.
            aoMover()
            parar(MotivoParada.SINCRONIZACAO_RECUSADA, descrever(e.cause ?: e))
        } catch (e: Exception) {
            // Sem plano B de copiar e apagar: a renomeação atômica é o que mantém o disco num estado previsto.
            parar(MotivoParada.RENOMEACAO_RECUSADA, descrever(e))
        }
    }

    private fun sincronizar(pasta: File) {
        try {
            disco.sincronizarPasta(pasta)
        } catch (e: Exception) {
            parar(MotivoParada.SINCRONIZACAO_RECUSADA, descrever(e))
        }
    }

    private fun parar(motivo: MotivoParada, detalhe: String): Nothing = throw ParadaException(motivo, detalhe)
}

/**
 * Tipo do erro e, em operação de arquivo, o motivo dado pelo sistema. A mensagem da exceção fica de fora: ela traz
 * caminho de arquivo, e este texto vai para o diagnóstico que a pessoa pode enviar.
 */
internal fun descrever(erro: Throwable): String {
    val motivo = (erro as? FileSystemException)?.reason
    val causa = erro.cause?.javaClass?.simpleName
    return textoTecnico(listOfNotNull(erro.javaClass.simpleName, motivo, causa).joinToString(": "))
}
