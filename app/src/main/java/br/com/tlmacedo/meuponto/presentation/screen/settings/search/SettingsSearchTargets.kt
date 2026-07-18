package br.com.tlmacedo.meuponto.presentation.screen.settings.search

/** Telas que aceitam navegação contextual a partir da busca de configurações. */
enum class SettingsSearchDestination {
    EMPREGO,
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
    const val APARENCIA_MATERIAL_YOU = "aparencia_material_you"
    const val APARENCIA_ACESSIBILIDADE = "aparencia_acessibilidade"

    const val NOTIFICACOES_GERAL = "notificacoes_geral"
    const val NOTIFICACOES_PERMISSOES = "notificacoes_permissoes"
    const val NOTIFICACOES_PONTO = "notificacoes_ponto"
    const val NOTIFICACOES_BANCO = "notificacoes_banco"

    const val PRIVACIDADE_PROTECAO = "privacidade_protecao"
    const val PRIVACIDADE_CONTEUDO = "privacidade_conteudo"
    const val PRIVACIDADE_DADOS = "privacidade_dados"

    const val JORNADA_CARGA = "jornada_carga"
    const val JORNADA_INTERVALO = "jornada_intervalo"
    const val JORNADA_TOLERANCIA = "jornada_tolerancia"

    const val BACKUP_NUVEM = "backup_nuvem"
    const val BACKUP_LOCAL = "backup_local"
    const val BACKUP_EXPORTAR = "backup_exportar"
    const val BACKUP_MIGRACAO = "backup_migracao"
    const val BACKUP_MANUTENCAO = "backup_manutencao"
}
