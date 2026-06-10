package br.com.tlmacedo.meuponto.domain.model.importacao

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.LocalTime

@Serializable
data class ImportacaoResultadoPendente(
    val diasProcessados: Int,
    val pontosImportados: Int,
    val pontosIgnorados: Int,
    val pontosSubstituidos: Int,
    val ausenciasImportadas: Int,
    val ausenciasIgnoradas: Int,
    val eventosBancoImportados: Int = 0,
    val anotacoesImportadas: Int = 0,
    val pendenciasResolvidas: Int = 0,
    val itensIgnoradosPeloUsuario: Int = 0,
    val pendencias: List<PendenciaSerializada>,
    val erros: List<ErroSerializado>,
    val periodoInicio: String?,
    val periodoFim: String?,
    val appOrigem: String,
    val geradoEm: String,
)

@Serializable
data class PendenciaSerializada(
    val data: String,
    val descricao: String,
    val tipo: String,
    val horarioExistente: String? = null,
    val horarioImportado: String? = null,
)

@Serializable
data class ErroSerializado(
    val data: String?,
    val descricao: String,
)

fun ResultadoImportacaoPontoFacil.serializar(): ImportacaoResultadoPendente =
    ImportacaoResultadoPendente(
        diasProcessados = diasProcessados,
        pontosImportados = pontosImportados,
        pontosIgnorados = pontosIgnorados,
        pontosSubstituidos = pontosSubstituidos,
        ausenciasImportadas = ausenciasImportadas,
        ausenciasIgnoradas = ausenciasIgnoradas,
        eventosBancoImportados = eventosBancoImportados,
        anotacoesImportadas = anotacoesImportadas,
        pendenciasResolvidas = pendenciasResolvidas,
        itensIgnoradosPeloUsuario = itensIgnoradosPeloUsuario,
        pendencias = pendencias.map { p ->
            PendenciaSerializada(
                data = p.data.toString(),
                descricao = p.descricao,
                tipo = p.tipo.name,
                horarioExistente = p.horarioExistente?.toString(),
                horarioImportado = p.horarioImportado?.toString(),
            )
        },
        erros = erros.map { e -> ErroSerializado(data = e.data?.toString(), descricao = e.descricao) },
        periodoInicio = periodoInicio?.toString(),
        periodoFim = periodoFim?.toString(),
        appOrigem = appOrigem,
        geradoEm = geradoEm,
    )

fun ImportacaoResultadoPendente.deserializar(): ResultadoImportacaoPontoFacil =
    ResultadoImportacaoPontoFacil(
        diasProcessados = diasProcessados,
        pontosImportados = pontosImportados,
        pontosIgnorados = pontosIgnorados,
        pontosSubstituidos = pontosSubstituidos,
        ausenciasImportadas = ausenciasImportadas,
        ausenciasIgnoradas = ausenciasIgnoradas,
        eventosBancoImportados = eventosBancoImportados,
        anotacoesImportadas = anotacoesImportadas,
        pendenciasResolvidas = pendenciasResolvidas,
        itensIgnoradosPeloUsuario = itensIgnoradosPeloUsuario,
        pendencias = pendencias.mapNotNull { p ->
            runCatching {
                PendenciaImportacao(
                    data = LocalDate.parse(p.data),
                    descricao = p.descricao,
                    tipo = TipoPendenciaImportacao.valueOf(p.tipo),
                    horarioExistente = p.horarioExistente?.let { LocalTime.parse(it) },
                    horarioImportado = p.horarioImportado?.let { LocalTime.parse(it) },
                )
            }.getOrNull()
        },
        erros = erros.map { e ->
            ErroImportacao(
                data = e.data?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                descricao = e.descricao,
            )
        },
        periodoInicio = periodoInicio?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        periodoFim = periodoFim?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        appOrigem = appOrigem,
        geradoEm = geradoEm,
    )
