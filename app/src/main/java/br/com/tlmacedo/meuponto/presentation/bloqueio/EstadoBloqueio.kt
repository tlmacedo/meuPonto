package br.com.tlmacedo.meuponto.presentation.bloqueio

/** Situação do app no processo atual (C-100). */
enum class EstadoBloqueio {
    /** A preferência ainda não foi lida: nada pode ser mostrado. */
    CARREGANDO,
    ABERTO,
    BLOQUEADO
}
