# Fase 4 — Completude de Funcionalidades

Status geral: ⏳ Pendente

## Checklist

| Item | Status | Observação |
|---|---:|---|
| 4.1 — Chamados/Suporte | ⏳ Pendente | Métodos com TODO precisam implementação real. |
| 4.2 — Biometria | ⏳ Pendente | Campo existe, falta fluxo completo. |
| 4.3 — OCR automático conectado ao toggle | ✅ OK | OCR existe e respeita fotoRegistrarPontoOcr. |
| 4.4 — Validação de comprovante por OCR | ✅ OK | Implementado com triplo-check (Data, Nome, CNPJ) via fotoValidarComprovante. |
| 4.5 — Sincronização em nuvem com fila | ⏳ Pendente | Falta worker drenando fila. |
| 4.6 — Notificações de ciclo e banco negativo | ⏳ Pendente | Persistência/worker pendentes. |
| 4.7 — Zeramento semanal/período RH | ✅ OK | `CalcularBancoHorasUseCase` aplica zeramento semanal (por `primeiroDiaSemana`) e por período RH (`diaInicioFechamentoRH`) a cada virada de limite. |

## Critério de sucesso

- TODOs críticos removidos.
- Toggles controlam comportamento real.
- OCR vira fluxo de produto.
- Sync/backup têm fila e worker.
- Notificações funcionam com persistência.
- Zeramento de banco respeita configuração.

---

## Correção registrada — rota do gerenciador de comprovantes

Status: ✅ Corrigido.

Foi garantido que a rota `comprovantes_manager` esteja registrada no `MeuPontoNavHost`.

Motivo: existia chamada de navegação para `MeuPontoDestinations.COMPROVANTES_MANAGER`, mas o destino não estava disponível no grafo ativo, causando crash ao abrir o gerenciador de comprovantes.

