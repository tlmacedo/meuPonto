# Task 0.4 - relatório

Referência: imagens Roborazzi são VERSIONADAS (app/src/test/snapshots, 157 PNGs); não regravadas. Baseline `:app:verifyRoborazziDebug --tests '*CapturaTest'` passou limpo antes de mexer.

## Padrões considerados
- MensagemCentral (Ciclo) : só 1 arquivo, 2 usos; PROMOVIDO como MensagemCentralComAcao (reutilizável por qualquer tela com erro+ação).
- MensagemValidacao (Ciclo, 3 usos) == MensagemFalha (Ajustes, 2 usos): corpo idêntico; PROMOVIDO como MensagemErroAnunciada.
- LinhaPeriodo (Ciclo) vs LinhaFeriasSemCiclo (Hub): parecidas, mas Ciclo tem semântica/descanso; descartado (parametrizar mudaria corpo).
- CartaoOrientacaoAdmissao / CartaoDicaPontoDeCorte (Hub): cores/espaçamentos diferentes, 1 uso cada; descartado.
- EstadoVazio (Documentos) / HomeDaySearchMessage / EmptyState existente: layouts distintos, 1 uso; descartado (EmptyState já existe).
- Diálogos de confirmação (TextButton heightIn 48): sem estrutura comum suficiente; descartado.
- SecaoAvisosEmBreve, LinhaResumo, SeloEstado: 1 uso; descartado.

## Verificação
- compile + verifyRoborazziDebug --tests '*CapturaTest' --rerun-tasks: OK, 0 diffs.
- Uma rodada com a suíte inteira + verify teve 2 OOM (heap) em capturas e, em outra, 2 diffs em DocumentosFeriasCapturaTest/previa_tablet* (pré-visualização de PDF, não tocada); reexecuções isoladas e completas passaram (flaky sob carga).
- `:app:testDebugUnitTest` completo: BUILD SUCCESSFUL.
- check_tokens OK; check_tamanho OK, allowlist de CicloFeriasScreen 719 -> 695.
