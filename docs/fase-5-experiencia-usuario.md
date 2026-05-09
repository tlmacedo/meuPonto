# Fase 5 — Experiência do Usuário

Status geral: ⏳ Pendente

## Checklist

| Item | Status | Observação |
|---|---:|---|
| 5.1 — Painel de configurações unificado | ⏳ Pendente | Reorganizar Settings em seções claras. |
| 5.2 — Indicadores na HomeScreen | ✅ OK | Banners de ciclo, feriado, ausência e alertas de inconsistência implementados. |
| 5.3 — ResumoCard com barra única | ✅ OK | ResumoProgressBar multi-segmento com escala de horas implementada. |
| 5.4 — Ausências exibidas no dia correto | ✅ OK | Limpeza de estado em selecionarData() garante paridade visual. |
| 5.5 — Exportação LGPD completa | ⏳ Pendente | ZIP com dados e comprovantes. |

## 5.4 — Ausências no dia correto

Antes de carregar a nova data, limpar no HomeViewModel:
- pontosHoje
- ausenciasDoDia
- ausenciaDoDia
- feriadosDoDia
- resumoDiaCompleto

## Critério de sucesso

- Configurações mais organizadas.
- Home mais informativa.
- Resumo mais claro.
- Ausências corretas por data.
- Exportação pronta para LGPD.

---

## Ajuste visual registrado — intervalo real x considerado

Status: ✅ Implementado no componente visual de intervalo.

Regra de exibição:

| Situação | Exibição |
|---|---|
| Sem tolerância aplicada | Almoço 01h 00min |
| Com tolerância aplicada | ~~01h 16min~~ Almoço 01h 00min |

A UI deve preservar o tempo real para auditoria visual, mas destacar o tempo considerado usado no cálculo.
