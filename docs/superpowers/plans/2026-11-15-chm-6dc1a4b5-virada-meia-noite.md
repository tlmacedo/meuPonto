# CHM-20261114-6DC1A4B5 — turno que cruza a meia-noite

Origem: chamado do dono (15/10: 08:23–12:27, 13:38–00:33 do dia 16; Home mostrava 14h59, cards somam 15h10).

## Achado
- Ponto 1192 gravado com horaConsiderada 13:38; o mapper de intervalos deriva 13:27 na hora.
- Home/widget/Wear somam o "Trabalhado" por `CalculoResumoVisualDiaUseCase` (hora considerada GRAVADA); os cards usam `IntervaloPonto` (derivada). Duas fontes da verdade.
- Causa de a tolerância não ter sido gravada em 15/10: não reproduzida (testes via `invoke` passam).
- Ordenação `data`+`hora` em Recalcular/ValidarIntegridade/Orquestrar lembretes ignora a data real do ponto da madrugada (defeito latente).

## Decisões do dono
- Competência manda: o ponto das 00:33 é o ÚLTIMO do dia 15/10. Chave de ordem = (data, dataHora, id) — equivalente a "24:33", sem coluna nova nem migração.
- Mostrar marcação "+1 dia" no ponto que passou da meia-noite (derivada de dataReal != data).

## Tarefas (TDD, uma de cada vez)
1. Fonte única: nova `horasTrabalhadasPorIntervalosMinutos` soma `IntervaloPonto` (Home, widget, Wear); `horasTrabalhadasVisualMinutos` (por pontos) fica só como fallback.
2. Ordenar por (data, dataHora, id) nos 3 pontos com o defeito.
3. `EditarPontoUseCase`: buscar pontos pela competência do ponto, não pela data real.
4. Marcador "+1 dia" derivado, exibido na saída do card de intervalo (`formatarHoraSaidaComDia`).
5. Registrar em log quando o recálculo não for Sucesso (registro e edição de ponto).

Validação: testes JVM, aparelho com backup antes/restaurar depois, conferir 15/10 = 15h10.
