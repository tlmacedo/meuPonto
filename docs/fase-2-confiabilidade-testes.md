# Fase 2 — Confiabilidade e Testes

Status geral: 🟡 Iniciada

## Checklist

| Item | Status | Próxima ação |
|---|---:|---|
| 2.1 — Cobertura mínima dos UseCases de cálculo | 🟡 Em andamento | Começar por AusenciaRegras e calcularResultadoAusenciaDia. |
| 2.2 — Teste de migration do banco | ⏳ Pendente | Auditar migrations e adicionar testes. |
| 2.3 — Eliminar chamadas de banco na main thread | ⏳ Pendente | Auditar DAOs, repositories e use cases. |
| 2.4 — Remover dead I/O no loop de banco de horas | ⏳ Pendente | Verificar buscas redundantes. |
| 2.5 — Paginação na tela de histórico | ⏳ Pendente | Migrar histórico para Paging. |

## Ordem recomendada

1. 2.1B — AusenciaRegras
2. 2.1C — calcularResultadoAusenciaDia
3. 2.1D — completar ObterResumoDiaCompletoUseCaseTest
4. 2.1E — completar CalcularBancoHorasUseCaseTest
5. 2.1F — fechar PontoIntervaloMapper

## Critério de sucesso

- Cobertura dos use cases críticos >= 80%.
- Migrations cobertas por teste.
- Nenhuma migration destrutiva.
- Nenhum alerta de Room/main thread.
- Banco de horas sem I/O redundante.
- Histórico preparado para grande volume.
