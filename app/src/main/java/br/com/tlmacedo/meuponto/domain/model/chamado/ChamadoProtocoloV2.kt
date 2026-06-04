package br.com.tlmacedo.meuponto.domain.model.chamado

data class ChamadoEnvelopeV2(
    val schemaVersion: Int = CHAMADO_SCHEMA_VERSION_V2,
    val tipoPacote: String,
    val chamadoId: String,
    val titulo: String,
    val slug: String,
    val packageRevision: Int,
    val geradoEm: String,
    val origem: String,
    val destino: String,
    val app: ChamadoPacoteAppInfo,
    val compatibilidade: ChamadoPacoteCompatibilidade = ChamadoPacoteCompatibilidade(),
    val payload: ChamadoPacotePayload
)

data class ChamadoPacoteAppInfo(
    val nome: String,
    val packageName: String,
    val versaoOrigem: String,
    val codigoVersaoOrigem: Int,
    val versaoAlvo: String? = null,
    val codigoVersaoAlvo: Int? = null
)

data class ChamadoPacoteCompatibilidade(
    val mobileManifestV1: Boolean = true,
    val desktopV2: Boolean = true
)

data class ChamadoPacotePayload(
    val arquivoPrincipal: String,
    val documentoHumano: String? = null,
    val historico: String? = null,
    val hashes: String? = null
)

data class HistoricoExportacaoV2(
    val chamadoId: String,
    val eventos: List<HistoricoEventoV2>
)

data class HistoricoEventoV2(
    val id: Long,
    val criadoEm: String,
    val autor: String,
    val mensagem: String,
    val statusAnterior: String? = null,
    val statusNovo: String
)

data class RespostaUsuarioExportacaoV2(
    val chamadoId: String,
    val packageRevision: Int,
    val respondidoEm: String,
    val usuario: UsuarioRelato,
    val mensagem: String,
    val anexos: List<String>
)

data class RetornoChamadoV2(
    val chamadoId: String,
    val packageRevision: Int,
    val supportRevision: Int? = null,
    val tokenSync: String? = null,
    val supportStatus: String,
    val respondidoPor: String,
    val respondidoEm: String,
    val analise: RetornoAnaliseV2? = null,
    val solicitacoes: List<String> = emptyList(),
    val resolucao: RetornoResolucaoV2? = null,
    val mensagemUsuario: RetornoMensagemUsuarioV2? = null
)

data class RetornoAnaliseV2(
    val resumo: String? = null,
    val causaRaiz: String? = null,
    val notasTecnicas: List<String> = emptyList()
)

data class RetornoResolucaoV2(
    val tipo: String? = null,
    val fixedInVersionName: String? = null,
    val fixedInVersionCode: Int? = null,
    val playStoreRequired: Boolean? = null
)

data class RetornoMensagemUsuarioV2(
    val titulo: String? = null,
    val mensagem: String? = null,
    val proximaAcao: String? = null
)

const val CHAMADO_SCHEMA_VERSION_V2 = 2

const val TIPO_PACOTE_CHAMADO_USUARIO = "CHAMADO_USUARIO"
const val TIPO_PACOTE_COMPLEMENTO_USUARIO = "COMPLEMENTO_USUARIO"
const val TIPO_PACOTE_RETORNO_CHAMADO = "RETORNO_CHAMADO"
const val TIPO_PACOTE_PREENCHIMENTO_RETORNO = "PREENCHIMENTO_RETORNO_CHAMADO"

const val ORIGEM_APP_MOBILE = "APP_MOBILE"
const val ORIGEM_APP_DESKTOP = "APP_DESKTOP"
const val DESTINO_APP_MOBILE = "APP_MOBILE"
const val DESTINO_APP_DESKTOP = "APP_DESKTOP"
const val DESTINO_AMBOS = "AMBOS"
