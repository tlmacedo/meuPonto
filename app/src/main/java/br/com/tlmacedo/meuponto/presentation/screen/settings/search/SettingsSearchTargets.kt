package br.com.tlmacedo.meuponto.presentation.screen.settings.search

/**
 * Telas que aceitam navegação contextual a partir da busca de configurações.
 *
 * Opções de Registro (por emprego) não entra aqui — usa seu próprio callback
 * `(Long, String?) -> Unit` porque precisa do empregoId, que este enum não carrega.
 */
enum class SettingsSearchDestination {
    APARENCIA,
    NOTIFICACOES,
    PRIVACIDADE,
    JORNADA,
    BACKUP,
}

/** IDs persistentes usados no índice, nas rotas e nas telas de destino. */
object SettingsSearchTargets {
    const val EMPREGO_EMPRESA = "emprego_empresa"
    const val EMPREGO_GERAL = "emprego_geral"
    const val EMPREGO_JORNADAS = "emprego_jornadas"

    const val APARENCIA_PERSONALIZACAO = "aparencia_personalizacao"
    const val APARENCIA_SPLASH = "aparencia_splash"
    const val APARENCIA_TEMA = "aparencia_tema"
    const val APARENCIA_VISUALIZACAO_TURNO = "aparencia_visualizacao_turno"
    const val APARENCIA_MATERIAL_YOU = "aparencia_material_you"
    const val APARENCIA_ACESSIBILIDADE = "aparencia_acessibilidade"

    const val NOTIFICACOES_GERAL = "notificacoes_geral"
    const val NOTIFICACOES_PERMISSOES = "notificacoes_permissoes"
    const val NOTIFICACOES_PONTO = "notificacoes_ponto"
    const val NOTIFICACOES_BANCO = "notificacoes_banco"
    const val NOTIFICACOES_MENSAGENS = "notificacoes_mensagens"

    const val PRIVACIDADE_PROTECAO = "privacidade_protecao"
    const val PRIVACIDADE_CONTEUDO = "privacidade_conteudo"
    const val PRIVACIDADE_DADOS = "privacidade_dados"

    const val JORNADA_CARGA = "jornada_carga"
    const val JORNADA_INTERVALO = "jornada_intervalo"
    const val JORNADA_TOLERANCIA = "jornada_tolerancia"

    const val BACKUP_NUVEM = "backup_nuvem"
    const val BACKUP_AGENDAMENTO = "backup_agendamento"
    const val BACKUP_LOCAL = "backup_local"
    const val BACKUP_EXPORTAR = "backup_exportar"
    const val BACKUP_MIGRACAO = "backup_migracao"
    const val BACKUP_MANUTENCAO = "backup_manutencao"

    // Opções de Registro (por emprego)
    const val OPCOES_REGISTRO_NSR = "opcoes_registro_nsr"
    const val OPCOES_REGISTRO_LOCALIZACAO = "opcoes_registro_localizacao"
    const val OPCOES_REGISTRO_FOTO = "opcoes_registro_foto"
    const val OPCOES_REGISTRO_COMENTARIOS = "opcoes_registro_comentarios"
    const val OPCOES_REGISTRO_EXIBICAO = "opcoes_registro_exibicao"
}
