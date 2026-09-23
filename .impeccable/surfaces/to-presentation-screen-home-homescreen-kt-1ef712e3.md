---
version: 1
slug: "to-presentation-screen-home-homescreen-kt-1ef712e3"
primary_target: "app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeScreen.kt"
related_targets: []
---

## Scope & visitor mode

Redesign visual completo do MeuPonto (Android nativo, Jetpack Compose + Material 3). Modo **Operate**: o visitante precisa completar a tarefa (bater ponto, ler saldo) rápido e sem ambiguidade — expressão nunca pode ofuscar estado ou ação. Superfície âncora: `HomeScreen.kt` (fluxo de bater ponto + dashboard do dia), que estabelece o mundo visual para as 59 telas do app.

Audiência: trabalhador CLT brasileiro, uso diário e muitas vezes rápido, confiando no app como prova auditável de jornada. Tarefa: registrar batida, saber saldo do dia/próxima ação, ver divergências. Conteúdo: horário registrado vs. considerado, saldo (hh:mm), status de sincronização, comprovantes pendentes. Constraints: preservar Free/Premium, sistema de responsividade existente, 71 migrações de dados (nenhuma mudança de schema), acessibilidade padrão Android (contraste, toque 48dp, Dynamic Type).

## Direction contract

**THESIS:** Bater ponto é um painel de partidas de rodoviária/aeroporto — cada batida é uma linha mecânica que vira (split-flap) para se confirmar, e o saldo do dia é um contador que também vira dígito a dígito. Recusa o padrão de categoria (cards arredondados pastel, gráfico degradê, dashboard fintech genérico).

**OWN-WORLD:** Fundo carvão/grafite (`#1C1E1F`-ish, a caixa do painel), caracteres marfim/âmbar (`#F2E8D5` texto, `#E8A33D` acento âmbar de sinalização/alerta), verde-sinal contido para saldo positivo, vermelho-sinal contido para divergência/negativo. Tipografia: face mono/grotesca tabular para números e horários (as "réguas" do flap), grotesca neutra para rótulos e prosa. Grade de linhas finas horizontais imitando as costuras do painel físico; sem sombras soltas — elevação por tonalidade Material (superficie mais clara = "painel" mais perto da câmera). Componentes Material 3 (botões, FAB, snackbar, bottom sheet) mantidos, mas skinnados com essa grade e paleta — nunca substituídos por controles inventados.

**STORY:** O usuário abre o app e vê imediatamente a "próxima batida" e o saldo do dia lado a lado, como duas linhas de um painel de partidas. Toca no botão de bater ponto (a "tecla" do painel); a linha vira com uma animação mecânica curta confirmando o registro; o contador de saldo do dia vira para o novo valor. Rolando, vê as batidas do dia como linhas de partida (hora registrada | considerada | status), e diveregências acendem em âmbar.

**FIRST VIEWPORT:** Topo: barra com contexto ativo (emprego/vínculo atual). Logo abaixo, uma faixa "painel" dividida em duas metades: esquerda = "PRÓXIMA BATIDA" com horário previsto em dígitos flap; direita = "SALDO DO DIA" em dígitos flap com sinal (+/-) colorido. Abaixo, o botão primário de bater ponto ocupa a largura como uma tecla física do painel (não um FAB flutuante genérico). Abaixo dele, lista das batidas do dia como linhas de painel (hora | tipo | status), com divisórias finas horizontais. Nenhum gráfico de área/pizza nesta tela — isso fica em Gráficos.

**FORM:** Direção 6 da lista própria (Painel de Embarque / split-flap), atribuída pelo script; concorrentes do catálogo (calendário vintage, void de console, scroller demoscene, drum machine, origami, tensegridade) avaliados e recusados por identificação de audiência e clareza de produto mais fracas para um app de ponto/CLT brasileiro. Seed key: `407dbc01`.

**FINISH:** unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance.

## Unresolved decisions

- Extensão da grade "flap" para telas densas (Configurações, formulários) deve recuar para painéis calmos — validar visualmente na revisão de acabamento.
- Nome/logo do app: liberdade total foi concedida, mas nenhuma mudança de nome/ícone será feita nesta rodada — apenas sistema visual (paleta/tipografia/componentes). Revisitar como decisão separada se o usuário quiser.
