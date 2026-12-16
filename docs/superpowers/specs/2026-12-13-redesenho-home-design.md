# Redesenho da Home (variação A)

Data: 2026-12-13 · Estado: aprovada pelo dono em 2026-12-13.
Mockups (só locais): `docs/mockups/home/` — `home-proposta.png` (base), `variacao-a-icones.png`,
`contador-intervalo.png`, `resumo-tamanhos.png`,
`relogio-opcoes.png` (B), `relogio-edicao.png` (ajuste direto), `marcador-dia-anterior.png`,
`anuncio-outras.png` (3).

## Intenção

Hoje o resumo e o botão tomam quase metade da primeira tela e cada batida ocupa muito espaço. O redesenho
põe os registros do dia à vista, o botão ao alcance do polegar e mantém o contador ao vivo.

**Objetivos:** um dia completo (4 batidas) visível sem rolar em telefone com fonte normal; botão de ponto
fixo embaixo; contador segundo a segundo mantido; nenhuma informação de batida perdida; um só visual.

**Entra também (pedido na revisão da especificação):** relógio e ajuste de hora no modal de registrar
ponto, relógio das boas-vindas e marcador de registro em outro dia.

**Fora do escopo:** regra de cálculo, saldo, tolerância, previsão e regra de exibição do contador de
intervalo (decisão do dono: fica como está); Histórico e demais telas; widget; Wear; barra superior e
barra inferior (ficam como hoje).

**Seria um fracasso:** sumir com alguma ação ou informação de batida; o contador perder os segundos;
texto cortado a 360dp com fonte 2.0×.

## Restrições

- Tokens do tema; sem literais de cor ou raio (`tools/check_tokens.sh`); limite de 500 linhas por arquivo.
- Valem todos os temas (claro, escuro, Premium, Darkula, AMOLED). Os mockups mostram só o Escuro 1.
- Acessibilidade: área de toque ≥ 48dp; fonte 2.0× a 360dp sem corte; animações desligáveis.
- Dois painéis (≥ 840dp) continuam.

## Abordagens

1. **Fatias substituindo no lugar (escolhida):** PRs pequenos, cada um deixa a master funcionando. Durante
   o intervalo entre eles a Home mistura desenho novo e antigo.
2. **Home nova atrás de uma opção:** nada muda até ficar pronta, mas duplica código e testes.
3. **Um PR único:** sem mistura, mas grande para revisar e contra a regra de incrementos do projeto.

## Decisões do dono

- **Variação A, ícones discretos:** câmera, pino e balão ao lado do horário **só avisam**. Comprovante,
  localização, observação, editar e excluir abrem pelo **⋮ de cada batida**.
- **Só o visual Material 3 fica.** Painel de Embarque, Extrato Bancário e Carteira de Trabalho são
  removidos.
- **Resumo minimizado mostra só a barra de progresso do dia** (sem horas trabalhadas e sem banco).
- **Relógio em dígitos grandes (opção B)** no modal e nas boas-vindas, com **ajuste direto no modal**.
- **Marcador** que identifica registro para o dia anterior, e não para o dia atual.
- **Anúncio acima do botão de ponto.** A propaganda está desligada hoje
  (`PROPAGANDA_HABILITADA = false`); vale para quando for religada.

## Desenho

### Ordem na tela
Barra superior → banner de ciclo → data → cartão de justificativa → resumo → avisos e banners da lista →
registros do dia → **anúncio** (quando houver) → **ação fixa** → barra inferior. O banner de ciclo e o
cartão de justificativa ficam onde estão hoje; avisos (férias, feriado, ausência, inconsistências, dias sem
registro) e cartões de previsão continuam, na mesma ordem.

### Data
Uma linha: `‹  [calendário] Hoje · seg, 12 out  ›`. Outro dia: `Sex, 11 dez`; fora do ano corrente, com o
ano. O leitor de tela fala a data por extenso. Resolve C-57.

### Resumo (três tamanhos, alternados pela seta, como hoje; a preferência salva vale)
- **Expandido:** rótulo, número grande, barra, e três valores (trabalhado × jornada, saldo, banco);
  compartilhar e alfinete. Linhas atuais de classificação do dia, abono/total computado e horas retidas
  continuam quando se aplicam.
- **Resumido:** número grande, barra, saldo e banco em uma linha.
- **Minimizado:** barra de progresso com a escala de horas; nenhum valor. Sem jornada no dia, não há barra
  (como hoje).

Seta, alfinete e compartilhar continuam nos três tamanhos, como hoje.

**Número grande** (expandido e resumido):

| Situação | Rótulo | Número | Ao lado |
|---|---|---|---|
| Turno aberto hoje | Trabalhando há | `HH:MM:SS` do turno | desde 08:02 |
| Intervalo aberto (regra atual de exibição) | Em intervalo há | `HH:MM:SS` | saiu às 10:30 |
| Demais dias com batidas | Trabalhado | `08h 30min` | `faltam 04h 36min` ou `jornada completa` |
| Sem batidas, dia com jornada | Jornada de hoje (ou do dia) | `08h 00min` | |
| Ausência, feriado e demais status | o título e valor que o status do dia já usa hoje | | |

O texto ao lado vem do saldo do dia já calculado (negativo: faltam; senão: completa). Sem jornada ou com
abono, não aparece.

A barra continua representando a jornada do dia.

### Ação fixa
Barra acima da navegação: **"+"** (abre o menu atual: ausência, feriado, ajuste de saldo) e o **botão de
ponto** com rótulo e hora `HH:MM:SS`. Entrada usa o primário no Escuro 1 e o verde atual nos demais; Saída
fica vermelha. Desabilitado: mostra "Indisponível". Em dia passado (registro manual, que já existe), o botão
diz para onde vai o registro: `no dia 11/10`. Em dia futuro, férias ou falta continua desabilitado. O mini botão flutuante que aparecia ao rolar deixa de existir. O alfinete passa a
valer só para o resumo. Em dois painéis, a barra fica no pé do painel esquerdo. Em altura compacta
(telefone deitado) o botão continua rolando ao lado do resumo, como hoje. Com fonte muito grande
(`isVeryLargeFont`) o resumo não fica fixo, mesmo com o alfinete ligado: rola com a lista, para a barra
não tomar a tela. Fonte grande: o rótulo quebra em
duas linhas e a barra cresce. O anúncio fica logo acima dela, com 8dp de respiro, só na Home.

A meta de "4 batidas sem rolar" vale para telefone em pé, fonte normal, resumo resumido ou minimizado, nas
duas visões, sem contar o anúncio.

### Modal de registrar ponto
- **Relógio:** dígitos grandes, sem plaquinhas. Tocar no horário abre o ajuste atual, para digitar.
- **Ajuste direto** no próprio cartão: `−` e `+` (1 minuto), `−5 min`, `Agora`, `+5 min`. Passar da
  meia-noite não marca "Do dia seguinte" sozinho (a regra de data não muda).
  **Decisão de 2026-12-14:** o ajuste nem dá a volta: `−` e `+` param em 00:00 e 23:59, e `Agora` só vale
  quando hoje é o dia da batida. O botão de confirmar ocupa a largura toda; "Cancelar" sai (fecha pelo X).
- **Marcador de outro dia:** quando o dia do registro não é hoje, faixa em cor de aviso no alto
  (`Registro do dia anterior · Jornada de domingo, 11/10 · não é de hoje`; mais antigo:
  `Registro de outro dia`) e o botão de confirmar leva a data (`Confirmar saída de 11/10`).
- **"Do dia seguinte":** continua; marcado, mostra a data real da batida.
- Comprovante, NSR, observação e localização não mudam.
- **Boas-vindas:** o mesmo relógio em dígitos grandes, sem botões.

### Batidas (as duas visões)
Cada batida mostra: horário, tipo, NSR (quando habilitado), ícones de câmera/pino/balão (só os que
existirem), marca de OCR no horário e no NSR, marca de editado manualmente, indicação de saída em outro dia,
horário real riscado quando a tolerância muda o considerado, e o **⋮**.

**⋮:** Editar, Excluir, Ver comprovante, Ver localização, **Ver observação** (os três últimos só quando
existem). Menu suspenso, como hoje. "Ver observação" é novo no menu; o texto da observação deixa de
aparecer solto na linha do tempo.

- **Linha do tempo:** uma linha por batida, marcador pequeno contornado; entre elas, uma linha fina com a
  duração do turno ou do intervalo.
- **Blocos:** um cartão por turno (número, duração, Entrada e Saída lado a lado; empilhadas com fonte
  grande). Entre turnos, uma linha de intervalo.
- **Turno aberto:** `HH:MM:SS em andamento` em verde-água no Escuro 1 (o âmbar fica para aviso), e a saída
  prevista quando houver.
- **Intervalo:** tipo (Almoço, Café, saída rápida) e duração. Quando real ≠ considerado:
  `Almoço · 01:12 riscado → 01:00 · tolerância`. O intervalo em andamento continua também na lista, com
  segundos, porque o resumo pode estar minimizado. Resolve C-58.

### Dia sem registro
Sem os três cartões zerados e sem o ícone grande: resumo (jornada e banco) e uma frase. Hoje: "Nenhum
registro hoje. Toque em Registrar entrada para começar." e o atalho "Registrar ausência". Outros dias:
"Nenhum registro neste dia."

### Remoção dos outros visuais
Saem no PR 1: as três opções em Aparência → "Visual do app" (a seção deixa de existir), suas variantes de
componentes, as cores do Extrato e da Carteira, capturas e testes correspondentes e o `PontoItem.kt` sem uso.
Saem no PR 2: `SplitFlap`, `PainelBox`, cores `Painel*`, fonte Archivo (se nada mais a usar) e a seção do
Painel no `DESIGN.md`. Quem tinha um deles escolhido passa a ver o
Material 3, sem aviso e sem migração de banco.

## Decisões de quem escreveu (o dono deve conferir)

- Seta, alfinete e compartilhar continuam nos três tamanhos (os mockups mostram só parte dos ícones).
- Texto `faltam…` / `jornada completa` vale também em dia passado.
- Resumo não fixa com fonte muito grande; em telefone deitado o botão rola, como hoje.
- `−` e `+` do ajuste direto mudam 1 minuto.
- Anúncio: o dono escolheu acima do botão (a recomendação era no alto, abaixo da data, longe do toque).
  Antes de religar a propaganda, conferir a política do AdMob sobre anúncio perto de controles.

## PR 3: decisões de 2026-12-14 (modelo aprovado pelo dono)

- "% da jornada", "Jornada do Dia" e a escala de horas saem do expandido e do resumido; a escala fica no minimizado.
- O tipo do dia só aparece quando não é "Dia Útil", junto do rótulo (`Trabalhado · Folga Semanal`).
- Com fonte muito grande o ícone de calendário some (tocar na data ainda abre o calendário).
- "Ontem" e "Amanhã" continuam, no formato do "Hoje" (`Ontem · dom, 11 out`).
- Intervalo aberto sem contador pela regra atual: o resumo mostra "Trabalhado … faltam …".
- Fixar, compartilhar e a seta: 48dp, nos três tamanhos.

Plano: (1) `RotuloData` com teste; (2) `DestaqueResumo` com teste; (3) `ResumoCard` novo nos três tamanhos,
removendo os componentes que sobram; (4) data na Home; (5) capturas antes × depois, lint, catracas e
aparelho.

## PR 4: decisões de 2026-12-14 (modelo aprovado pelo dono)

- Dia passado: o botão mostra só `no dia 09/10` no lugar do relógio (com o ano, se não for o corrente).
- Telefone deitado: o botão segue rolando junto do resumo, e o "+" e o mini botão continuam como antes. Em pé, o
  mini botão deixa de existir.
- "+" neutro à esquerda do botão; o menu abre à esquerda, acima da barra.
- A barra usa o respiro simples da tela (16dp), um pouco mais larga que os cartões: com o recuo deles, a 360dp
  o rótulo e o relógio não cabiam.

## PR 5: decisões de 2026-12-15 (modelo aprovado pelo dono)

- Entrega em dois PRs: o PR 5 faz só a linha do tempo e o menu ⋮ com "Ver observação"; os blocos e a linha de intervalo ficam no PR 6.
- Um ⋮ por batida nas duas visões. Indicadores: comprovante, localização, balão (observação) e "editado"; ✦ de OCR no horário e no NSR.
- Fica fora do PR 5 e entra no PLANEJAMENTO: melhorar telas e implementação do registro por OCR (foto na hora ou comprovante da galeria).
- A previsão (turnos previstos) usa as mesmas linhas, tracejadas.

## Entrega (cada item é um PR, nesta ordem)

1. Remover os três visuais (o Material 3 não muda).
2. Relógio do modal e das boas-vindas, ajuste direto e marcador de outro dia.
3. Data em uma linha e resumo novo.
4. Ação fixa (botão, "+", marcador no botão e posição do anúncio).
5. Linha do tempo nova e menu com "Ver observação".
6. Blocos novos e linha de intervalo; dia sem registro.

Cada PR: capturas Roborazzi antes × depois mostradas ao dono antes do merge, testes JVM, teste no aparelho
com backup, e `DESIGN.md` atualizado junto. Nota de versão só quando o dono avisar que vai publicar.

## Fica a cargo de quem constrói

Nomes e divisão de arquivos, espaçamentos dentro da escala do tema, ícones Material equivalentes aos dos
mockups e as animações (seguindo `MotionSpecs`).
