# Retenção de excedentes, horas extras por categoria e conciliação com a folha — design

Chamado: CHM-20261130-3F748AF8 (SUPORTE, 1.2.40). Tamanho: **projeto** (várias fatias, cada uma um PR pequeno).
Fecha também C-07 (card da Home × Banco) e dá base para C-23 do `plano-correcoes.md`.

## 1. Intenção e porquê

Hoje, com `excedenteJornadaNaoContabilizaBanco = true`, o app **descarta** o que passa de `jornadaMaximaDiariaMinutos` (10h) e presume que a folha paga. Em 15/10/2026 isso fez o app divergir do banco oficial do SIDIA em +01h48, e o dono não tinha como saber para onde essas horas foram. O dono quer:

1. nenhuma hora trabalhada some do controle: o excedente fica **retido**, depois **conciliado** (pago, devolvido ao banco ou pendente);
2. conciliar app × extrato do banco × contracheque, calculando a divergência sozinho;
3. que isso aconteça de forma automática nos próximos dias, sem novo chamado.

Decisão do dono neste chamado: escopo **completo** (retenção, conciliação, limites por categoria diurna/noturna, hora noturna reduzida, histórico salarial), entregue em fatias mescláveis conforme o fluxo do projeto.

## 2. Evidências (conferidas por conta)

| Dia | App | SIDIA | Observação |
|---|---|---|---|
| 14/10 | +00h10, banco 05h31 | +00h02 (ev. 109) +00h08 (ev. 110), 05h31 | bate |
| 15/10 | +01h48, banco 07h19 | +01h48 (110 diurno) +01h48 (111 noturno), 09h07 | falta +01h48 |
| 16/10 | −01h19, banco 06h00 | −01h29 (303), 07h38 | app deu 10 min de tolerância que a empresa não deu: −00h10 |

- 15/10: jornada 08h12, teto 10h ⇒ 1h48 por categoria. 08:23–12:27 e 13:38–00:33; 12h26 diurnas − 8h12 = 4h14 extras diurnas; 22:00–00:33 = 2h33 noturnas físicas = ~2h55 convertidas (52min30s). Cada categoria passa de 1h48, então os dois limites travam em 1h48: 3h36 ao banco, 3h33 a pagar (hipótese do relatório).
- Ajuste líquido: +01h48 − 00h10 = **+01h38** (banco 06h00 → 07h38).
- 16/10: o débito da empresa (1h29) = 8h12 − 6h43 (horas **reais**, sem tolerância). Em 14/10 a empresa deu 2 min de tolerância com intervalo de 1h02; em 16/10 não deu 10 min com 1h10. **Hipótese a verificar (fatia 0):** o limite da empresa é 5 min (padrão `toleranciaRetornoIntervaloMinutos = 5`) e a versão do dono está com valor maior (o app tolerou 10 e 11 min).
- A regra de limites separados por categoria é **hipótese não confirmada** (o relatório diz isso). O valor estimado coincidir com o do contracheque não a confirma (os valores reais ficam só no relatório do chamado, fora do repositório).

## 3. Objetivos

- **G1** Preservar marcações originais; separar horário real de horário considerado (já é assim: `horaEfetiva` × `hora`).
- **G2** Classificar horas em normal, extra diurna, extra noturna (domingo/feriado já existem como tipo de dia; entram como categoria só quando configurados).
- **G3** Hora noturna reduzida configurável (início, fim, fator), guardando duração física e convertida.
- **G4** Limite diário global (padrão atual) **ou** por categoria, configurável por versão de jornada (vigência).
- **G5** Excedente nunca descartado: vira "retido" visível no dia, no Histórico e no relatório.
- **G6** Conciliação: informar eventos do extrato oficial e pagamento do contracheque; app calcula divergência; restituição ao banco via ajuste rastreável.
- **G7** Tolerância de intervalo registrada à parte, com opção de reverter na conciliação.
- **G8** Histórico salarial (salário, divisor, adicional, vigência) para simular valor; sempre rotulado como estimativa.
- **G9** Idempotência e auditoria: o mesmo lançamento nunca é pago/restituído/conciliado duas vezes; todo movimento tem origem, competência e justificativa.

## 4. Não objetivos e anti-objetivos

- **Não** ligar a regra por categoria para ninguém por padrão; **não** alterar saldos antigos sem prévia e confirmação do dono (RF14).
- **Não** tratar a coincidência financeira como confirmação da regra da empresa; texto da UI diz "simulação".
- **Não** importar PDF de extrato/contracheque nesta entrega (digitação assistida apenas). Importação fica como evolução.
- **Não** recalcular horas já baixadas em folha: o app não "baixa" nada sozinho.
- Anti-objetivo: o app mostrar dois saldos diferentes para o mesmo dia (card × banco, como C-07) — a retenção deve eliminar isso.

## 5. Restrições do código atual (lido)

- O teto vive em dois lugares com o mesmo `coerceAtMost`: `CalcularSaldoDiaUseCase.invoke` (flag + `jornadaMaximaDiariaMinutos`) e `ObterResumoDiaCompletoUseCase` (~l.456). A Home usa um caminho sem teto (C-07). Qualquer mudança precisa passar por **um** ponto único.
- Banco = `CalcularBancoHorasUseCase` soma dias + `AjusteSaldo` (tipos em `TipoAjusteSaldo`; marcadores de zeramento são tratados à parte). Reaproveitar `AjusteSaldo` para a restituição evita mexer nos calculadores do banco.
- Tolerância do intervalo: `toIntervalosPonto` (`PontoIntervaloMapper`), flags `temAjusteTolerancia` e `toleranciaAplicadaPrimeiroIntervalo`.
- Banco Room na versão 77; migração nova é aditiva e vai em `MIGRATION_77_78` etc., com schema exportado. Backup copia o banco inteiro, então tabelas novas entram sozinhas.
- Não existe nenhum conceito de hora noturna hoje (só `MapaEstilo` menciona "noturno", sem relação).

## 6. Abordagens consideradas

1. **Retenção derivada + movimentos de conciliação gravados (escolhida).** O excedente de cada dia é *calculado* a partir dos pontos e da versão (função pura, sem gravar). Só as **decisões** (pago, restituído, pendente, tolerância revertida) são gravadas, uma linha por movimento com chave de idempotência. Pendente = derivado − decidido. Editar um ponto antigo muda o derivado e o app sinaliza divergência em vez de reescrever histórico. Menos duplicidade, reprocessamento seguro.
2. **Tabela de retenção materializada por dia.** Fácil de consultar, mas duplica o cálculo, exige reprocessar ao editar ponto e é a principal fonte de ajuste duplicado (RF12/RF13).
3. **Só ajustes manuais (`AjusteSaldo`).** Mínimo, mas repete o problema do descarte: horas não ficam classificadas nem auditáveis.

Escolha: 1. O dono escolheu o escopo completo; a abordagem é decisão técnica nossa.

## 7. Design

### 7.1 Domínio puro (fatia 1)

`ClassificarHorasDiaUseCase` (puro, sem repositório): entrada = intervalos considerados do dia + `VersaoJornada` + carga do dia; saída `HorasDiaClassificadas`:
- `trabalhadoFisicoMin`, `trabalhadoConvertidoMin` (noturno × fator);
- `normaisMin`, `extraDiurnaMin`, `extraNoturnaConvertidaMin` e `extraNoturnaFisicaMin`;
- `limiteGlobalMin`, `limitePorCategoriaMin`;
- `bancoDiurnoMin`, `bancoNoturnoMin`, `retidoDiurnoMin`, `retidoNoturnoMin`.

Regras: a carga obrigatória é consumida primeiro pelas horas diurnas (confere com 4h14 de 15/10); turno que cruza a meia-noite pertence à **data da entrada** (já é como o app opera) e é fatiado no corte noturno; hora noturna só converte no período configurado; limite por categoria = `jornadaMaxima − carga` quando modo `POR_CATEGORIA`, e limite único quando `GLOBAL`.

### 7.2 Configuração por versão (fatia 2)

`VersaoJornada` ganha colunas aditivas (migração 77→78, defaults que preservam o comportamento atual): `modoLimiteExcedente` (`GLOBAL` padrão | `POR_CATEGORIA`), `noturnoInicioMin` (22:00), `noturnoFimMin` (05:00), `fatorHoraNoturna` (52,5/60), `toleranciaIntervaloMaxMin` já existe como `toleranciaRetornoIntervaloMinutos`. Tela `EditarVersao` ganha seção "Horas extras e noturno" com texto: "regra por categoria é hipótese; ative só se o extrato da empresa confirmar". Mudar o modo vale a partir da vigência da versão.

### 7.3 Ponto único do teto e retenção visível (fatia 3)

Os dois `coerceAtMost` passam a chamar o classificador. Em `GLOBAL` o resultado numérico fica idêntico ao de hoje (teste de regressão com as fixtures atuais). Novo campo `retidoMinutos` em `SaldoDia`/`ResumoDiaCompleto`. A Home e o Histórico mostram "Retido 05h10 · aguardando conciliação"; o card passa a usar o mesmo valor do banco (fecha C-07).

### 7.4 Conciliação (fatia 4)

Tabelas novas (migração 78→79): 
- `extrato_oficial_evento` (empregoId, data, codigoEvento, descricao, minutosCredito, minutosDebito, saldoOficialMin?, statusOficial, criadoEm);
- `conciliacao_movimento` (id, empregoId, dataReferencia, categoria, tipo `PAGO|RESTITUIDO|PENDENTE|TOLERANCIA_REVERTIDA`, minutos, chaveIdempotencia **única**, extratoEventoId?, competencia?, justificativa, ajusteSaldoId?, criadoEm, revertidoEm?).

Casos de uso: `RegistrarExtratoOficialUseCase`, `CalcularDivergenciaDiaUseCase` (app derivado × extrato), `ConciliarExcedenteUseCase` (prévia → confirmação), `ReverterConciliacaoUseCase`. Restituir cria um `AjusteSaldo` de tipo novo `CONCILIACAO_EXCEDENTE` ligado ao movimento; reverter cria o ajuste inverso e carimba `revertidoEm` (nada é apagado). A chave de idempotência (`empregoId|data|categoria|tipo|origem`) faz reimportar/reprocessar o mesmo lançamento ser inofensivo.

### 7.5 Tela de conciliação (fatia 5)

Entrada: Configurações → Banco de horas → "Conciliação". Lista dias com retido ou divergência; ao abrir um dia, o usuário informa os eventos do extrato; o app mostra app × SIDIA × diferença e propõe ajuste; botão "Aplicar" abre prévia (antes → depois do banco) e confirma. Dia 15/10 e 16/10 do dono viram o roteiro de aceite.

### 7.6 Pagamento e salário (fatia 6)

**Reaproveita o histórico salarial que já existe** (`ObterSalarioVigenteUseCase`: cargo + ajustes com vigência, incluindo reajuste retroativo). **Não** cria tabela de salário. Faltam só `divisorHoraMensal` (200) e os adicionais de HE (50%) e noturno (20%), que entram como colunas aditivas na versão de jornada (mesma migração da fatia 2 ou uma própria, conforme o tamanho). Simulador: `salário(data) / divisor × (1 + adicional) × horas pagas`. Rótulo "Simulação" fixo; a diferença contra o valor informado do contracheque vira divergência, nunca baixa automática. Sem cargo na data, pede o salário ao usuário (mesmo padrão das férias).

### 7.7 Reprocessamento seguro (fatia 7)

Alterar regra/versão ou editar ponto antigo roda um "reprocessar com prévia": mostra dias cujo derivado mudou frente aos movimentos gravados, em lista, e só gera ajuste após confirmação. Nunca altera movimento existente.

## 8. Fatias e ordem (cada uma = 1 PR pequeno, master sempre funcionando)

| # | Fatia | Ligada por | Risco |
|---|---|---|---|
| 0 | Dados do dono: lançar +01h48 (15/10) e −00h10 (16/10) por ajuste manual e conferir a tolerância configurada (5 × 10 min). **Sem código**, depende da confirmação do dono de que ainda não foram lançados. | — | baixo |
| 1 | Classificador puro + testes das fixtures 14/15/16-10 | nada (não usado) | baixo |
| 2 | Configuração na versão (migração 77→78) + UI | modo `GLOBAL` padrão | médio (banco) |
| 3 | Ponto único do teto + retido visível + fim do C-07 | modo `GLOBAL` = igual a hoje | alto (cálculo) |
| 4 | Conciliação: tabelas, casos de uso, ajuste rastreável | sem UI | alto (banco/saldo) |
| 5 | Tela de conciliação e prévia | item de menu | médio |
| 6 | Simulação de pagamento (reusa histórico de cargo; divisor/adicionais na versão) e contracheque | só simulação | médio |
| 7 | Reprocessamento com prévia | sob confirmação | médio |

Fatias 3 e 4 mexem em cálculo de saldo e banco: revisão com `/code-review:code-review` **e** `/pr-review-toolkit:review-pr`, subagente Sonnet para a revisão de cálculo.

## 9. Critérios de aceite

1. `GLOBAL`: 14/10 = +00h10, banco 05h31; 15/10 = +01h48; 16/10 = −01h19 (idêntico ao app de hoje, zero regressão).
2. `POR_CATEGORIA` com jornada 08h12 e teto 10h: 15/10 classifica 04h14 extra diurna + 02h33 noturna física (≈02h55 convertida); banco 03h36; retido 03h33; banco do dia 09h07 após conciliar.
3. Conciliação aplica +01h48 (15/10) e −00h10 (16/10), líquido +01h38; banco em 16/10 = 07h38. Repetir a conciliação não altera nada.
4. Pagamento parcial, restituição parcial/total, pendência mantida, reverter: cada um com teste.
5. Hora física e convertida aparecem separadas; simulação mostra 03h33 pagas e o valor estimado (com salário fictício de R$ 6.000,00, divisor 200 e 50%: R$ 159,75 de extras e R$ 17,50 de adicional noturno), rotulada "estimativa".
6. Nenhum minuto fora de {banco, retido pendente, pago, restituído}: teste de conservação (soma = bruto − normal).
7. Cenários adicionais: jornada abaixo da carga; entre carga e 10h; >10h diurna; >10h com noturno; virada de dia; só noturna; tolerância concedida/negada; mudança de regra com vigência futura; alteração salarial retroativa; reimportação do mesmo lançamento.
8. Validação no aparelho com backup antes e restauração depois (regra do projeto), inclusive 360dp com fonte 2.0×.

## 10. Riscos

- **Regra da empresa não confirmada:** mitigação = padrão `GLOBAL`, rótulos de hipótese, nada automático.
- **Dois lugares do teto:** a fatia 3 os une; teste de regressão antes e depois.
- **Migração de banco:** aditiva, com schema exportado e teste de migração; backup do aparelho antes.
- **Pós-meia-noite e horário de verão:** fatiamento noturno testado em turno que cruza 00:00; fuso do dono (Boa Vista) sem horário de verão, mas a lógica usa `LocalDateTime` como o resto do app.
- **Wear OS e widget** consomem saldo: conferir que o saldo exibido não muda em `GLOBAL`.

## 11. Deixado ao construtor

Nomes finais de classes e colunas, textos da UI, layout da tela de conciliação (seguir o tema existente), ordem interna dos casos de uso, e se `extrato_oficial_evento` aceita colar texto do extrato (evolução).

## 12. Calls que fiz (marcadas para o dono conferir)

- Retenção **derivada**, não materializada (seção 6).
- Restituição via `AjusteSaldo` com tipo novo, não via tabela própria no cálculo do banco.
- Fatia 0 sem código, antes de qualquer PR, porque o dono precisa do acerto já.
- Importação de PDF fora do escopo.
- Salário: reaproveitar `ObterSalarioVigenteUseCase`, sem tabela nova (conferido no código depois da primeira versão deste spec).
- Escopo completo confirmado pelo dono, com implementação por partes (uma fatia por PR).
- O carregamento da carga obrigatória pelas horas diurnas primeiro (confere com os números de 15/10; precisa de confirmação com mais dias do extrato).
