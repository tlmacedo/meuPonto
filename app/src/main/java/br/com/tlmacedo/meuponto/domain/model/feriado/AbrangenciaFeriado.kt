// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/model/feriado/AbrangenciaFeriado.kt
package br.com.tlmacedo.meuponto.domain.model.feriado

/**
 * Define a abrangência/escopo de aplicação de um feriado.
 *
 * Não tem texto próprio: a tela usa `rotuloAbrangencia` (a descrição antiga não tinha leitor e saiu no C-88).
 *
 * @author Thiago
 * @since 3.0.0
 */
enum class AbrangenciaFeriado {
    /**
     * Feriado aplicado globalmente a todos os empregos.
     */
    GLOBAL,

    /**
     * Feriado aplicado apenas a empregos específicos.
     */
    EMPREGO_ESPECIFICO;
}
