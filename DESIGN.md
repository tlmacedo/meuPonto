---
name: MeuPonto
description: Registro de ponto e banco de horas para trabalhadores CLT — Material 3 Expressive próprio, com visual alternativo opcional (Painel de Embarque).
colors:
  primary: "#3059E3"
  primary-container: "#E4EAFF"
  on-primary-container: "#1B2E73"
  secondary-success: "#0F9D74"
  secondary-container: "#DCF3EA"
  neutral-bg: "#F7F8FA"
  neutral-surface: "#FFFFFF"
  neutral-surface-variant: "#EEF1F5"
  neutral-text: "#181C25"
  neutral-text-variant: "#5B6472"
  entrada: "#10B981"
  saida: "#EF4444"
  error: "#DC3545"
typography:
  display:
    fontFamily: "Roboto, sans-serif"
    fontSize: "57sp"
    fontWeight: 400
    lineHeight: "64sp"
  headline:
    fontFamily: "Roboto, sans-serif"
    fontSize: "32sp"
    fontWeight: 700
    lineHeight: "40sp"
  title:
    fontFamily: "Roboto, sans-serif"
    fontSize: "22sp"
    fontWeight: 700
    lineHeight: "28sp"
  body:
    fontFamily: "Roboto, sans-serif"
    fontSize: "16sp"
    fontWeight: 400
    lineHeight: "24sp"
    letterSpacing: "0.5sp"
  label:
    fontFamily: "Roboto, sans-serif"
    fontSize: "14sp"
    fontWeight: 500
    lineHeight: "20sp"
rounded:
  sm: "8dp"
  md: "12dp"
  lg: "20dp"
  xl: "28dp"
spacing:
  sm: "8dp"
  md: "16dp"
  lg: "24dp"
components:
  button-primary:
    backgroundColor: "{colors.primary}"
    textColor: "#FFFFFF"
    rounded: "{rounded.lg}"
    padding: "16dp 24dp"
  card:
    backgroundColor: "{colors.neutral-surface}"
    textColor: "{colors.neutral-text}"
    rounded: "{rounded.lg}"
    padding: "16dp"
---

# Design System: MeuPonto

## Overview

**Creative North Star: "O relatório que qualquer um entende de relance"**

MeuPonto é um app Android nativo (Jetpack Compose + Material 3) para registro de ponto e cálculo de banco de horas sob regras CLT. O visual padrão — **Material 3 Expressive próprio** — não usa metáfora decorativa: a confiança do produto vem da hierarquia tipográfica clara, do contraste correto em qualquer tamanho de fonte, e de um único acento de marca (azul) usado com moderação. Isso foi uma decisão explícita do usuário/product owner após uma primeira rodada explorar um visual "painel de embarque de aeroporto" (dígitos mecânicos animados) que se mostrou pouco legível em zoom/fonte grande — a lição carrega como restrição de acessibilidade, não só de gosto.

O app também suporta um **segundo visual opcional**, selecionável em Configurações → Aparência → "Visual do app": **Painel de Embarque**. Ele não é um sistema de design paralelo completo — é uma pele aplicada a um pequeno conjunto de componentes da tela Home (resumo do dia, ação de bater ponto, lista de batidas), atrás de uma `CompositionLocal` (`LocalVisualStyle`) que cada componente consulta para escolher entre a renderização padrão e a alternativa. Ver a seção **Visual alternativo: Painel de Embarque** no final deste documento.

**Key Characteristics:**
- Um único acento de marca (azul #3059E3), nunca decoração por decoração.
- Tipografia 100% do sistema (Roboto/Material Type Scale) no visual padrão — nenhuma face customizada, nenhum componente de largura fixa que quebre com fonte grande.
- Verde/vermelho reservados exclusivamente para o significado semântico de entrada/saída e saldo positivo/negativo.
- Claro e escuro são esquemas de cor completos e testados, não um "escuro = inverter cores".
- Movimento orientado a continuidade: cada animação liga causa e efeito (de onde veio, para onde foi).
- **Visual e tema são eixos independentes**: o usuário escolhe claro/escuro E qual "pele" de componente quer, separadamente.

## Colors

Paleta restrita: neutros frios (cinza-azulado) como base, um único azul confiante como acento, verde/vermelho reservados ao significado de entrada/saída.

### Primary
- **Azul Confiante** (#3059E3 claro / #7C94FF escuro): ação primária — botão de bater ponto, links, seleção ativa, FAB. Usado com moderação; nunca como cor de fundo de tela inteira.

### Secondary
- **Verde Banco de Horas** (#0F9D74 claro / #34D399 escuro): sucesso, saldo positivo, confirmações.

### Neutral
- **Fundo** (#F7F8FA claro / #10131A escuro): fundo de tela.
- **Superfície** (#FFFFFF claro / #171B24 escuro): cards e superfícies elevadas.
- **Superfície variante** (#EEF1F5 claro / #232834 escuro): divisores, fundos secundários.
- **Texto principal** (#181C25 claro / #F0F2F5 escuro).
- **Texto secundário** (#5B6472 claro / #9AA3B2 escuro).

### Cores de Ponto (fixas, independentes de tema)
- **Entrada** (#10B981): ícone, texto e fundo suave de batidas de entrada.
- **Saída** (#EF4444): idem para saída.

### Named Rules
**A Regra do Acento Único.** O azul primário nunca cobre mais que um elemento de destaque por tela (um botão, um FAB, um estado selecionado). Nunca é usado como fundo de card ou de seção inteira.

## Typography

**Face:** Roboto (padrão do sistema Android) em toda a hierarquia — display, headline, title, body, label. Nenhuma face customizada é carregada no visual padrão.

**Character:** neutra, técnica, feita para ser lida rápido e escalar corretamente com o tamanho de fonte do sistema (Configurações de Acessibilidade do Android). Nenhum componente de UI usa dimensões de caractere fixas.

### Hierarchy
- **Display** (400, 57sp, 64sp): não usado nas telas atuais (reservado para uso futuro).
- **Headline** (700, 32sp/28sp/24sp): títulos de tela.
- **Title** (700/500, 22sp/16sp/14sp): títulos de card, valores em destaque (ex.: saldo do dia).
- **Body** (400, 16sp/14sp/12sp): texto corrido, descrições.
- **Label** (500, 14sp/12sp/11sp): rótulos de campo, chips, badges.

### Named Rules
**A Regra da Fonte do Sistema.** Nenhum valor numérico crítico (saldo, horário, contador) é renderizado em um componente de tamanho fixo em dp — sempre `Text` com `MaterialTheme.typography`, para herdar a escala de fonte do sistema.

**A Regra do Numeral Fixo.** Horários, durações e saldos que mudam ao vivo ou se alinham em colunas usam `TextStyle.tabular()` (numerais de largura fixa), para o valor não "dançar" a cada segundo. No Resumo do Dia, os modos são: minimizado (só a barra com marcadores), resumido (linhas empilhadas, rótulo curto "Banco") e expandido (três cartões lado a lado, de mesma altura, com valores alinhados na base; rótulo "Banco de horas"). Só com fonte grande ou área estreita o expandido empilha.

## Layout

Compose com `ResponsiveLayout`/`LocalAdaptiveInfo` próprios do projeto: padding de tela, breakpoints de fonte grande (`isLargeFont`, `isVeryLargeFont`) e layout empilhado (`isStackedLayout`) são reaproveitados por todos os componentes — nenhum componente novo ignora essas flags.

- **`TelaAdaptativa`:** envolve o `ThemedScaffold`. O padding horizontal/vertical de `AdaptiveInfo` e os insets já vêm do `ThemedScaffold`; a `TelaAdaptativa` só acrescenta o conteúdo centralizado com largura máxima `contentMaxWidth(TipoConteudo)`: Formulário 560dp, Lista 720dp, Painel 1200dp.
- **Colunas (`AdaptiveInfo.columns`):** 1 (largura compacta, ou fonte ≥ 1.6×), 2 (largura média) e 3 (largura expandida).
- **`PainelListaDetalhe`:** dois painéis (lista e detalhe) a partir de 840dp, desde que a fonte não seja ≥ 1.6×; caso contrário, os painéis ficam empilhados.
- **Teto global de 840dp:** o limite em `MainActivity` permanece até a onda 5 do roadmap, quando todas as telas usarem `TelaAdaptativa`; nesse momento ele sai.

Navegação: sem barra inferior em uso hoje; a navegação parte da Home por callbacks e as telas usam `MeuPontoTopBar` (ver **Navigation** em Components).

## Motion & Leitura por OCR

O movimento liga causa e efeito: mostra de onde veio e para onde foi, e nunca decora. A assinatura do app é o painel de partidas (`SplitFlapRow`): todo horário que muda por ação do usuário ou por leitura de foto "vira" dígito a dígito.

- **Três springs** (`MotionSpecs`): `Rapido` (amortecimento 0.9 / rigidez 1500), `Padrao` (0.85 / 400) e `Expressivo` (0.75 / 300).
- **Entrada escalonada:** 40ms de atraso por item, e só os 8 primeiros animam.
- **Feedback de toque:** o item pressionado encolhe a 97%.
- **Três perfis de navegação** (`Transicoes`, aplicados no único `NavHost`): *Hierárquico* (a tela entra deslizando 30% da largura com fade; a anterior recua em paralaxe de −15%), *Modal* (sobe 25% com spring expressivo; o fundo recua a alfa 0.6; rotas modais: `CHAMADO_CREATE`, `EDIT_PONTO`, `NOVA_AUSENCIA`, `EDITAR_AUSENCIA`, `NOVO_FERIADO`, `EDITAR_FERIADO` e `EDITAR_EMPREGO`) e *Instantâneo* (cross-fade de 150ms; usado de Onboarding para Home).
- **Voltar preditivo:** no API 34+ o gesto de voltar do sistema já conduz as transições de saída Hierárquica e Modal (o `NavHost` do Navigation Compose 2.8.5 usa `PredictiveBackHandler` com `seekTo`, e o manifesto liga `android:enableOnBackInvokedCallback`). Ainda falta verificar em aparelho: iniciar, cancelar e confirmar o gesto.
- **Shared elements:** nenhum está ativo hoje; um candidato (chamado → detalhe, onda 4) depende do aval do usuário sobre a fluidez.
- **Animações desligadas:** `rememberAnimacoesDesligadas()` (Configurações do Android) faz toda animação virar estado final imediato — as transições de navegação viram troca instantânea, e efeitos contínuos e sequências com `delay` ficam estáticos.

- **Leitura do comprovante:** enquanto o OCR roda, `VarreduraOcr` (linha sólida de 2dp varrendo a foto + selo "Lendo o comprovante…") substitui o spinner; ao terminar, o horário vira no painel e o NSR ganha o ícone de "extraído". Se a leitura falha, o aviso aparece dentro do cartão da foto (nunca só em snackbar, que fica atrás do diálogo).
- **Copy honesta:** só diz "Lemos o horário e o NSR da foto" quando o OCR está habilitado para o emprego.
- **Confirmação:** vibração `Confirm` quando um ponto é salvo; nada de celebração visual em ação de rotina.
- **Ritmo vertical dos modais:** um único espaçamento entre blocos (12dp; 8dp em altura curta). Alvos de toque de ícone com 48dp.

## Elevation & Depth

Profundidade por **degraus tonais de superfície** e **borda fina de 1dp**, nunca por brilho: superfícies em camadas (`surface`, `surfaceContainer*`), sombra neutra e suave (1–2dp) só nos temas claros, nenhuma sombra nos escuros. Todos os temas (Claro, Escuro, Claro/Escuro Premium, Darkula, AMOLED) definem os papéis `surfaceContainerLowest…Highest`, `errorContainer` e `tertiaryContainer` para que qualquer componente Material padrão caia na mesma paleta.

Os temas Premium mantêm identidade por tons azul-marinho (escuro) ou azul-gelo (claro) e uma vinheta vertical quase imperceptível no fundo (poucos pontos de luminosidade); cards e ícones são sólidos.

### Named Rules
**A Regra da Profundidade Tonal.** São permitidas superfícies em camadas (`surfaceContainer*`) e formas que se transformam (o raio e o tamanho de uma superfície mudam para ligar causa e efeito). Continuam proibidos degradê decorativo (`radialGradient` incluso) e sombra colorida (`ambientColor`/`spotColor`) em cards, tiles de ícone, botões de ação e barras. Degradê só existe em gráficos de área e na vinheta do fundo Premium.
**A Regra do Tom Neutro.** `surfaceTint` é igual ao `surface` em todos os temas (nenhum diálogo ou superfície elevada ganha matiz azul); diálogos e folhas usam `surfaceContainerHigh`. Os papéis `primaryContainer` e `secondaryContainer` dos temas escuros são discretos (azul e verde de baixa saturação) para que blocos de destaque não virem faixas de cor sólida. Mapas seguem o tema (estilo noturno em tema escuro).
**A Regra da Sombra Contida.** Sombras existem apenas neutras, ≤2dp, e nunca em tema escuro.

## Shapes

Escala única de cantos, definida em `Shapes` do `MaterialTheme` e aplicada em todas as telas: **4 · 8 · 12 · 16 · 20 · 28 · pílula**. Cards e superfícies principais 20dp; tiles e cartões internos 16dp; chips e campos 12dp; folhas e diálogos 28dp. Não introduzir novos raios fora dessa escala. Fonte única: `MeuPontoTokens.Raio` (pílula = `CircleShape`); `tools/check_tokens.sh` barra cor/raio fixos novos (`Color(0x…)` e `RoundedCornerShape(N.dp)` fora do tema, com catraca em `tools/tokens_allowlist.txt`).

## Components

### Buttons
- **Shape:** 24dp (ação primária de tela cheia), pill/circle para FAB.
- **Primary:** fundo `colors.primary`, texto branco, padding 16dp vertical / 24dp horizontal.
- **Ação de bater ponto:** gradiente sutil de duas paradas na cor do sinal (entrada=verde, saída=vermelho), não um botão Material genérico — é o componente de maior peso visual da tela Home.

### Cards
- **Corner Style:** 14dp.
- **Background:** `colors.neutral-surface`.
- **Shadow Strategy:** elevação Material padrão (2dp) ou nenhuma, conforme contraste com o fundo.
- **Border:** 1dp `outline` a 14% de opacidade quando a superfície precisa de borda para separar de outro card claro.

### Navigation
- Sem barra inferior em uso hoje: `MeuPontoBottomBar`/`BottomNavItem` existem no código mas estão sem uso. A navegação parte da Home por callbacks; a top bar é `MeuPontoTopBar`.
- Transições entre telas: ver os três perfis de navegação na seção **Motion & Leitura por OCR**.

### Divergências conhecidas (a resolver na Onda 1 — Home)
Pontos em que as descrições de componentes acima divergem das regras do documento; serão acertados quando a Home for migrada.
- **Ação de bater ponto:** descrita com gradiente sutil de duas paradas, enquanto A Regra da Profundidade Tonal e os Don'ts proíbem degradê decorativo em botões.
- **Raios de Buttons (24dp) e Cards (14dp):** fora da escala 4·8·12·16·20·28·pílula, que a seção Shapes define como única.

## Do's and Don'ts

### Do:
- **Do** usar sempre `MaterialTheme.colorScheme.*` e `MaterialTheme.typography.*` em vez de valores fixos, para herdar tema e escala de fonte corretamente.
- **Do** manter verde/vermelho reservados ao significado de entrada/saída e saldo positivo/negativo — nunca usar como decoração.
- **Do** verificar qualquer novo componente numérico crítico (saldo, contador, horário) em fonte grande do sistema antes de considerar pronto.
- **Do** testar toda tela em fonte 2.0×, tablet retrato/paisagem e com animações do sistema desligadas.

### Don't:
- **Don't** usar degradê, brilho ou sombra colorida em cards, botões ou barras (ver A Regra da Profundidade Tonal).
- **Don't** animar sem causa e efeito, ou deixar animação contínua ornamental.
- **Don't** definir raios fora da escala 4·8·12·16·20·28·pílula.
- **Don't** usar uma cor de borda diferente por tile (o acento vive no ícone e no valor, a borda é sempre neutra).
- **Don't** introduzir uma segunda face de exibição customizada no visual padrão (Material 3 Expressive próprio) — isso é exclusivo do visual opcional Painel de Embarque.
- **Don't** usar roxo (`appColors.purple`) fora do contexto legado em que já existia antes desta rodada; não é um token do sistema atual.
- **Don't** adicionar uma borda colorida de 1px+ em cards/list items como decoração — se um componente precisa de um indicador de status, use cor no ícone/texto, não uma barra lateral.

---

## Visual alternativo: Painel de Embarque

Este NÃO é um segundo DESIGN.md — é uma pele opcional aplicada componente a componente, atrás de `LocalVisualStyle` (`br.com.tlmacedo.meuponto.presentation.theme.AppVisualStyle`). Hoje cobre: `ResumoCard` (métricas do dia), `ProximoPontoCard` (ação de bater ponto) e `PontoItem` (linha de uma batida registrada) — todos em `presentation/components/`. As demais telas do app sempre usam o visual Material 3 Expressive próprio, independentemente da escolha do usuário.

**Thesis:** bater ponto como um painel de partidas de aeroporto/rodoviária — dígitos que "viram" mecanicamente (`SplitFlapChar`/`SplitFlapRow` em `presentation/components/painel/SplitFlap.kt`), sobre a caixa escura do instrumento físico, com âmbar como cor de sinalização.

**Paleta (acompanha o tema claro/escuro; não há mais caixa preta fixa):**
- `PainelCaixa` / `PainelCaixaClara`: superfícies tonais do tema (caixa do instrumento e azulejo de cada régua).
- `PainelMarfim` / `PainelMarfimApagado`: `onSurface` / `onSurfaceVariant` do tema.
- `PainelAmbar`: sinalização e divergências (âmbar claro no escuro, âmbar profundo no claro).
- `PainelVerde` / `PainelVermelho`: entrada/saída, calibrados para contraste ≥4.5:1 sobre `PainelCaixa` (ver `Color.kt`).

**Tipografia própria:** família Archivo variável, self-hosted (`res/font/archivo_variable.ttf`, `PainelFontFamily`/`PainelDigitFontFamily` em `Type.kt`), usada apenas dentro dos componentes acima — nunca na `Typography` global do `MaterialTheme`.

**Limitações conhecidas (não resolvidas nesta rodada, documentadas para a próxima):**
- (Resolvido) `SplitFlapRow` agora escala as réguas com a fonte do sistema (até 2x), limitado pela largura disponível, e é lido pelo leitor de tela como um único texto. Ainda não foi verificado em dispositivo com fonte grande.
- `ProximoPontoCard` no visual Painel mostra o relógio corrente (HH:mm:ss), não o horário previsto da próxima batida — uma simplificação da ideia original, não uma previsão real.
- (Resolvido) No `SplitFlapRow`, só dígitos, sinal e ":" são réguas; as unidades "h" e "min" são texto pequeno ao lado. As réguas usam azulejo `PainelCaixaClara` sobre a caixa e as métricas do Resumo seguem o vocabulário fechado (marfim, verde-sinal, vermelho-sinal, âmbar).

### Named Rule
**A Regra do Vocabulário Fechado.** Dentro do visual Painel de Embarque, apenas âmbar/marfim/verde-sinal/vermelho-sinal são cores válidas — nenhuma cor herdada do tema (ex. roxo) deve vazar para dentro de um componente estilizado como painel.
