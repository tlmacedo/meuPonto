// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/onboarding/OnboardingDiasTextos.kt
package br.com.tlmacedo.meuponto.presentation.screen.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloCurtoRes
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.DiaSemana

/*
 * Nome do dia da semana no onboarding (C-88, PR 31). Fica neste vizinho porque `OnboardingScreen.kt` está no
 * teto de tamanho e não pode ganhar imports. O onboarding lia `DiaSemana.descricao` (texto GRAVADO, em português
 * fixo) e `descricaoCurta`; agora lê os mesmos rótulos das outras telas, que seguem o idioma do app.
 */

/** Nome completo do dia ("Segunda-feira"), no idioma do app. */
@Composable
internal fun DiaSemana.nomeNoIdioma(): String = stringResource(rotuloRes())

/** Abreviação de três letras do dia ("Seg"), no idioma do app. */
@Composable
internal fun DiaSemana.abreviacaoNoIdioma(): String = stringResource(rotuloCurtoRes())

/** Abreviação de cada dia, já resolvida, para quem monta frase fora de função `@Composable` (resumo da escala). */
@Composable
internal fun abreviacoesDosDias(): Map<DiaSemana, String> = DiaSemana.entries.associateWith { it.abreviacaoNoIdioma() }
