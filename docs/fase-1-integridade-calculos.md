# Fase 1 — Integridade de Cálculos

Status geral: ✅ Concluída funcionalmente

## Checklist

| Item | Status | Resultado |
|---|---:|---|
| 1.1 — Mapear tolerância de intervalo corretamente | ✅ OK | VersaoJornada passou a governar intervalo mínimo e tolerância. |
| 1.2 — Corrigir CompensacaoBanco no banco de horas | ✅ OK | Compensação sem ponto debita corretamente o banco. |
| 1.3 — Fonte única para intervalo | 🟡 Parcial OK | Fonte funcional centralizada em VersaoJornada. Migration física fica pendente. |
| 1.4 — Comentário obrigatório em hora extra | ✅ OK | Regra implementada no RegistrarPontoUseCase. |
| 1.5 — Feriados por UF/Município | ✅ OK | Nacional, estadual e municipal respeitam abrangência. |

## Extras concluídos

- Inconsistências/status do dia ajustados.
- Dia atual com quantidade ímpar não gera pendência.
- Jornada menor que 8h usa intervalo mínimo aplicável de 15min.
- Saldo negativo é INFO.
- Declaração/abono parcial entra no saldo e banco sem virar hora trabalhada real.

## Dívida controlada

1.3B — Migration Room:
- remover HorarioDiaSemanaEntity.intervaloMinimoMinutos
- remover HorarioDiaSemanaEntity.toleranciaIntervaloMaisMinutos
- atualizar domínio, mapper e testes de migration

## Critério atual

- testDebugUnitTest passando
- assembleDebug passando
- regras críticas protegidas por testes
