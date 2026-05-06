# Fase 3 — Limpeza e Modernização

Status geral: ⏳ Pendente

## Checklist

| Item | Status | Observação |
|---|---:|---|
| 3.1 — Campos de foto/OCR/backup/localização | ⏳ Pendente | Toggles precisam controlar comportamento real. |
| 3.2 — Remover subTipoFolga deprecated | ⏳ Pendente | Exige migration. |
| 3.3 — Consolidar banco de horas | ⏳ Pendente | Fonte deve ser VersaoJornada. |
| 3.4 — Ciclos de banco para todos os períodos | ⏳ Pendente | Dias/semanas/anos ainda precisam ser lidos. |
| 3.5 — Eliminar hardcoded colors | ⏳ Pendente | Substituir Color(0x...) por tokens de tema. |
| 1.3B — Remover campos legados de intervalo | ⏳ Pendente | Fazer após testes de migration da Fase 2. |

## Critério de sucesso

- Campos mortos reduzidos.
- Flags passam a controlar comportamento real.
- Schema mais limpo.
- Fontes de verdade consolidadas.
- Zero Color(0x...) fora do tema.
