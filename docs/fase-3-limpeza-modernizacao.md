# Fase 3 — Limpeza e Modernização

Status geral: ✅ Concluída

## Checklist

| Item | Status | Observação |
|---|---:|---|
| 3.1 — Campos de foto/OCR/backup/localização | ✅ OK | Toggles controlam comportamento real em RegistrarPontoUseCase e HomeViewModel. |
| 3.2 — Remover subTipoFolga deprecated | ✅ OK | Migration_44_45 remove a coluna; campo removido de AusenciaEntity. DB v44→45. |
| 3.3 — Consolidar banco de horas | ✅ OK | `CalcularBancoHorasUseCase` agora injeta `VersaoJornadaRepository` como fonte de verdade para zeramento. |
| 3.4 — Ciclos de banco para todos os períodos | ✅ OK | `calcularProximoCiclo` corrigido para suportar dias, semanas, meses e anos. |
| 3.5 — Eliminar hardcoded colors | ✅ OK | `AppColors` criado com tokens semânticos adaptativos; constantes nomeadas adicionadas ao `Color.kt`; `Color(0xFF...)` removidos dos componentes. |
| 1.3B — Remover campos legados de intervalo | ✅ OK | Migration_45_46 remove `intervaloMinimoMinutos` e `toleranciaIntervaloMaisMinutos` de `horarios_dia_semana`; campos marcados `@Ignore` na entity. DB v45→46. |

## Critério de sucesso

- Campos mortos reduzidos.
- Flags passam a controlar comportamento real.
- Schema mais limpo.
- Fontes de verdade consolidadas.
- Zero Color(0x...) fora do tema.
