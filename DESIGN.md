---
name: MeuPonto
description: Registro de ponto e banco de horas para trabalhadores CLT — direção "A, claro e arejado" (Material 3 próprio).
colors:
  primary: "#3059E3"
  primary-dark: "#3BE38B"
  primary-container: "#E4EAFF"
  on-primary-container: "#1B2E73"
  secondary-success: "#0F9D74"
  secondary-success-dark: "#78C8C4"
  secondary-container: "#DCF3EA"
  neutral-bg: "#F7F8FA"
  neutral-bg-dark: "#15171C"
  neutral-surface: "#FFFFFF"
  neutral-surface-dark: "#15171C"
  neutral-surface-variant: "#EEF1F5"
  neutral-surface-variant-dark: "#23262D"
  neutral-text: "#181C25"
  neutral-text-dark: "#E6DCC8"
  neutral-text-variant: "#5B6472"
  neutral-text-variant-dark: "#A9A18F"
  entrada: "#10B981"
  entrada-dark: "#34D399"
  saida: "#EF4444"
  saida-dark: "#F87171"
  error: "#DC3545"
  error-dark: "#F87171"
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
  xs: "4dp"
  sm: "8dp"
  md: "12dp"
  base: "16dp"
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
    rounded: "{rounded.base}"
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

MeuPonto é um app Android nativo (Jetpack Compose + Material 3) para registro de ponto e cálculo de banco de horas sob regras CLT. É um produto do tipo **Operate**: legibilidade e velocidade pesam mais que expressão. Uma pessoa abre o app em poucos segundos, bate o ponto e confere o saldo; o visual existe para tirar atrito disso, não para decorar.

**Direção visual escolhida pelo dono: "A, claro e arejado".**

- Fundo claro com bastante respiro; o modo escuro é uma **variante** completa da mesma direção, com paleta própria ("Escuro 1"), não uma segunda identidade.
- Cartões grandes e arredondados (20dp; folhas e diálogos 28dp), separados por degraus tonais de superfície e borda fina, não por sombra pesada.
- **Um botão de ação em destaque por tela** (azul #3059E3 no claro, Verde Lanterna #3BE38B no escuro). Nada mais disputa a atenção com ele.
- Um único acento de marca (azul no claro, Verde Lanterna no escuro); verde e vermelho só para significado (entrada/saída, saldo positivo/negativo).
- Tipografia do sistema (Roboto), que escala corretamente com a fonte do Android.

O app tem um só visual. Os antigos visuais opcionais da Home (Painel de Embarque, Extrato Bancário e Carteira de Trabalho) foram removidos em 2026-12-13.

**Key Characteristics:**
- Um único acento de marca (azul #3059E3 no claro, Verde Lanterna #3BE38B no escuro), nunca decoração por decoração.
- Tipografia 100% do sistema (Roboto / Material Type Scale): nenhuma face customizada, nenhum componente de largura fixa que quebre com fonte grande.
- Verde/vermelho reservados ao significado semântico de entrada/saída e saldo positivo/negativo.
- Claro e escuro são esquemas de cor completos e testados, não "escuro = inverter cores".
- Movimento orientado a continuidade: cada animação liga causa e efeito.

## Colors

Paleta restrita: base neutra (cinza-azulado no claro; Preto Cadeado e Pergaminho no escuro), um único acento (azul no claro, Verde Lanterna no escuro) e verde/vermelho para significado. Fontes de verdade no código: `Color.kt` (valores base), `Theme.kt` (esquemas claro/escuro e `AppShapes`), `AppColors.kt` (tokens semânticos) e `SemanticThemeColors.kt` (saldo, aviso, info).

### Escuro 1 (tema escuro padrão)
Vale para **Escuro**, **Escuro Premium** e o modo "sistema" quando o aparelho está escuro. **Claro, Claro Premium, Darkula e AMOLED não mudam** (Darkula e AMOLED mantêm seus próprios tokens). O widget ainda usa as cores antigas.

| Papel | Valor | Token em `Color.kt` |
| --- | --- | --- |
| Preto Cadeado (fundo e superfície) | #15171C | `Escuro1Fundo` |
| Pergaminho (texto e ícones) | #E6DCC8 | `Escuro1Texto` |
| Pergaminho apagado (texto secundário) | #A9A18F | `Escuro1TextoApagado` |
| Verde Lanterna (destaque) | #3BE38B | `Escuro1Destaque` |
| Verde Lanterna pressionado | #6EE19D | `Escuro1DestaqueHover` |
| Verde-água (concluído e saldo positivo) | #78C8C4 | `Escuro1Concluido` |

Hierarquia **60/30/10**: cerca de 60% Preto Cadeado, 30% Pergaminho e 10% Verde Lanterna. O Lanterna fica no botão principal, nos controles e no foco; texto, ícones e chips de acento que não são a ação principal usam Pergaminho, por `acentoSecundario()` (`SemanticThemeColors.kt`).

### Primary
- **Azul** (#3059E3 claro; `SidiaBlue`): ação primária, a do botão de bater ponto, links, seleção ativa. Container #E4EAFF.
- **Verde Lanterna** (#3BE38B no Escuro 1): mesma função, sob a regra 60/30/10, com conteúdo escuro (#04210F) sobre ele. Container #0F3A26.

### Secondary
- **Verde Banco de Horas** (#0F9D74 claro) / **Verde-água** (#78C8C4 no Escuro 1): saldo positivo e confirmações. Container #DCF3EA claro / #133B3A escuro. O verde-água não compete com o destaque.

### Neutral
- **Fundo** (#F7F8FA claro / #15171C escuro).
- **Superfície** (#FFFFFF claro / #15171C escuro): cartões e superfícies elevadas; no escuro os degraus sobem por `surfaceContainer*` (#111317, #16181D, #191B21, #1D2026, #23262D).
- **Superfície variante** (#EEF1F5 claro / #23262D escuro): divisores e fundos secundários.
- **Texto principal** (#181C25 claro / #E6DCC8 escuro).
- **Texto secundário** (#5B6472 claro / #A9A18F escuro).
- **Contorno** (#C6CCD6 claro / #45484F escuro) e contorno variante (#E0E4EA claro / #2A2D34 escuro).

### Cores de Ponto
- **Entrada** (#10B981 claro / #34D399 escuro) e **Saída** (#EF4444 claro / #F87171 escuro): ícone, texto e fundo suave de batidas. O botão sólido de bater ponto usa fundos mais escuros para ter texto branco legível (`BotaoEntradaFundo` #0D8A64, `BotaoSaidaFundo` #D23B3B). No Escuro 1 a Entrada é a exceção: fundo Verde Lanterna com texto escuro; a Saída segue vermelha com texto branco, e o botão desabilitado usa `onSurfaceVariant` (`conteudoBotaoRegistro`).
- **Erro** (#DC3545 claro / #F87171 escuro).

### Tokens semânticos (`MaterialTheme.appColors`)
`AppColors` entrega pares claro/escuro de `positive` (#22C55E / #34D399), `negative` (#E53935 / #F87171), `warning` (#F59E0B / #FBBF24), `info` (#2196F3 / #60A5FA), além de matizes legados (`purple`, `teal`, `cyan`, `rose`, `indigo`, `amber`) e do conjunto de aviso (`warningContainer`, `onWarningContainer`, `warningAccent`, `warningBlock`). Para saldo, aviso e info use as funções de `SemanticThemeColors.kt` (`saldoColor`, `saldoContainerColor`, `warningColor`, `infoColor`), que resolvem do `colorScheme`.

### Named Rules
**A Regra do Acento Único.** O acento primário (azul no claro, Verde Lanterna no Escuro 1) nunca cobre mais que um elemento de destaque por tela (o botão de ação, ou um estado selecionado). Nunca é fundo de cartão ou de seção inteira.

**A Regra do Estado Neutro.** Avisos e pendências usam cor de aviso ou superfície neutra. Verde não é cor de aviso: fica para saldo positivo e confirmação (nas férias, por exemplo, o estado de atenção é neutro, com aviso em cor de warning).

## Typography

**Face:** Roboto (`FontFamily.Default`, a fonte do sistema Android) em toda a hierarquia, definida em `AppTypography` (`Type.kt`). Nenhuma face customizada na `Typography` global.

**Character:** neutra, técnica, feita para ler rápido e escalar com o tamanho de fonte do sistema. Nenhum componente usa dimensões de caractere fixas.

### Hierarchy
- **Display** (400, 57/45/36sp): reservado, não usado nas telas atuais.
- **Headline** (700/700/600, 32/28/24sp): títulos de tela.
- **Title** (700/500/500, 22/16/14sp): títulos de cartão e valores em destaque (ex.: saldo do dia).
- **Body** (400, 16/14/12sp): texto corrido.
- **Label** (500, 14/12/11sp): rótulos de campo, chips, badges.

### Named Rules
**A Regra da Fonte do Sistema.** Nenhum valor numérico crítico (saldo, horário, contador) é renderizado em componente de tamanho fixo em dp: sempre `Text` com `MaterialTheme.typography`, para herdar a escala de fonte do sistema.

**A Regra do Numeral Fixo.** Horários, durações e saldos que mudam ao vivo ou se alinham em colunas usam `TextStyle.tabular()` (numerais de largura fixa, `tnum`). Os tamanhos do resumo da Home estão em "Data e resumo do dia".

## Layout

Compose com `ResponsiveLayout.kt` / `LocalAdaptiveInfo` próprios do projeto. Os breakpoints de fonte (`isLargeFont` ≥ 1.3×, `isVeryLargeFont` ≥ 1.6×, `isHugeFont` ≥ 2.0×) e de layout (`isStackedLayout`, `isSingleColumnLayout`, `isCompactLayout`) valem para todos os componentes; nenhum componente novo ignora essas flags.

- **Padding de tela** (`screenHorizontalPadding`): 16dp em largura compacta, 24dp em média, 32dp em expandida; encolhe para 12dp (fonte ≥ 1.6×) e 10dp (fonte ≥ 2.0×) em tela compacta.
- **Espaço entre cartões** (`cardSpacing`): 16dp, descendo para 12/10/8dp conforme a fonte cresce.
- **`TelaAdaptativa`:** envolve o `ThemedScaffold` e centraliza o conteúdo com largura máxima por `TipoConteudo` (`contentMaxWidth`): Formulário 560dp, Lista 720dp, Painel 1200dp.
- **Colunas (`AdaptiveInfo.columns`):** 1 (largura compacta, ou fonte ≥ 1.6×), 2 (média) e 3 (expandida).
- **Auxiliares:** `AdaptiveTwoColumnLayout`, `AdaptiveRowOrColumn`, `AdaptiveActionRow` e `AdaptiveMetricGrid` alternam linha/coluna conforme as flags.
- **`PainelListaDetalhe`:** dois painéis (lista e detalhe) a partir de 840dp, desde que a fonte não seja ≥ 1.6×; caso contrário, empilha.
- **Teto global de 840dp:** o limite em `MainActivity` permanece até todas as telas usarem `TelaAdaptativa`; nesse momento ele sai.

Navegação: barra inferior com três abas (Início, Histórico, Configurações) em `ScaffoldNavegacaoPrincipal` / `MeuPontoBottomBar`, visível só nas telas-raiz de cada aba; a escala de fonte da barra para em 1,15×. As telas usam `MeuPontoTopBar`.

## Motion & Leitura por OCR

O movimento liga causa e efeito: mostra de onde veio e para onde foi, e nunca decora.

- **Três springs** (`MotionSpecs`): `Rapido` (amortecimento 0.9 / rigidez 1500), `Padrao` (0.85 / 400) e `Expressivo` (0.75 / 300).
- **Entrada escalonada:** 40ms de atraso por item, e só os 8 primeiros animam.
- **Feedback de toque:** o item pressionado encolhe a 97%.
- **Três perfis de navegação** (`Transicoes`, aplicados no único `NavHost`): *Hierárquico* (a nova tela entra deslizando 30% da largura com fade; a anterior recua em paralaxe de −15%), *Modal* (sobe 25% com spring expressivo; o fundo recua a alfa 0.6; rotas modais: `CHAMADO_CREATE`, `EDIT_PONTO`, `NOVA_AUSENCIA`, `EDITAR_AUSENCIA`, `NOVO_FERIADO`, `EDITAR_FERIADO` e `EDITAR_EMPREGO`) e *Instantâneo* (cross-fade de 150ms; usado de Onboarding para Home).
- **Voltar preditivo:** no API 34+ o gesto de voltar do sistema conduz as transições de saída Hierárquica e Modal (Navigation Compose 2.8.5 com `PredictiveBackHandler`; o manifesto liga `android:enableOnBackInvokedCallback`). Falta verificar em aparelho: iniciar, cancelar e confirmar o gesto.
- **Shared elements:** nenhum ativo hoje.
- **Animações desligadas:** `rememberAnimacoesDesligadas()` (Configurações do Android) faz toda animação virar estado final imediato.
- **Leitura do comprovante:** enquanto o OCR roda, `VarreduraOcr` (linha sólida de 2dp varrendo a foto + selo "Lendo o comprovante…") substitui o spinner; ao terminar, o horário se atualiza e o NSR ganha o ícone de "extraído". Se a leitura falha, o aviso aparece dentro do cartão da foto, nunca só em snackbar.
- **Copy honesta:** só diz "Lemos o horário e o NSR da foto" quando o OCR está habilitado para o emprego.
- **Confirmação:** vibração `Confirm` quando um ponto é salvo; nada de celebração visual em ação de rotina.
- **Ritmo vertical dos modais:** um único espaçamento entre blocos (12dp; 8dp em altura curta). Alvos de toque de ícone com 48dp.

## Elevation & Depth

Profundidade por **degraus tonais de superfície** e **borda fina de 1dp**, nunca por brilho: superfícies em camadas (`surface`, `surfaceContainerLowest…Highest`), sombra neutra e suave (1–2dp) só nos temas claros, nenhuma sombra nos escuros. Todos os temas (Claro, Escuro, Claro/Escuro Premium, Darkula, AMOLED) definem os papéis `surfaceContainer*`, `errorContainer` e `tertiaryContainer`, para que qualquer componente Material padrão caia na mesma paleta.

O Claro Premium mantém identidade por tons azul-gelo e uma vinheta vertical quase imperceptível no fundo. O Escuro Premium usa o mesmo esquema do Escuro 1, com fundo sólido #15171C, cartão #16181D, superfície elevada #1D2026 e borda #2A2D34 (`Escuro1PremiumTokens`). Cartões e ícones são sólidos.

### Named Rules
**A Regra da Profundidade Tonal.** Permitidas: superfícies em camadas e formas que se transformam (raio e tamanho mudam para ligar causa e efeito). Proibidos: degradê decorativo (`radialGradient` incluso) e sombra colorida (`ambientColor`/`spotColor`) em cartões, tiles de ícone, botões de ação e barras. Degradê só existe em gráficos de área e na vinheta do fundo Claro Premium.

**A Regra do Tom Neutro.** `surfaceTint` é igual a `surface` em todos os temas (nenhum diálogo ou superfície elevada ganha matiz do acento); diálogos e folhas usam `surfaceContainerHigh`. Os papéis `primaryContainer` e `secondaryContainer` dos temas escuros são discretos para que blocos de destaque não virem faixas de cor sólida. Mapas seguem o tema.

**A Regra da Sombra Contida.** Sombras existem apenas neutras, ≤2dp, e nunca em tema escuro.

## Shapes

Fonte única: `MeuPontoTokens.Raio` (`MeuPontoTokens.kt`), lida por `MaterialTheme.shapes` (`AppShapes` em `Theme.kt`). Escala fechada: **4 · 8 · 12 · 16 · 20 · 28dp · pílula** (`CircleShape`).

| Token | Valor | Uso |
| --- | --- | --- |
| `Raio.Minimo` | 4dp | detalhes pequenos |
| `Raio.Pequeno` | 8dp | `shapes.extraSmall` |
| `Raio.Medio` | 12dp | `shapes.small` |
| `Raio.Grande` | 16dp | botões de ação |
| `Raio.Card` | 20dp | `shapes.medium` e `large`: cartões grandes da direção A |
| `Raio.Folha` | 28dp | `shapes.extraLarge`: folhas e diálogos |

A catraca `tools/check_tokens.sh` barra novos `Color(0x…)` e `RoundedCornerShape(N.dp)` fora do tema (a dívida antiga fica em `tools/tokens_allowlist.txt`).

## Components

### Buttons
- **Shape:** 16dp (`Raio.Grande`) nos botões de ação; pílula/círculo para FAB.
- **Primary:** fundo `colorScheme.primary`, texto `colorScheme.onPrimary` (branco no claro, #04210F no Escuro 1), padding 16dp vertical / 24dp horizontal. **Um botão primário por tela.**
- **Bater ponto:** fundo sólido de entrada (verde; Verde Lanterna no Escuro 1) ou saída (vermelho), raio 16dp, sem sombra e sem degradê; destaque por superfície tonal e borda de 1dp (`onSurface` a 14%). É o componente de maior peso visual da Home.

### Cards
- **Corner Style:** 20dp (`Raio.Card`).
- **Background:** `colorScheme.surface` (`surfaceContainer*` quando precisa de degrau).
- **Shadow Strategy:** nenhuma, ou elevação neutra de até 2dp no tema claro.
- **Border:** 1dp `outline` a 14% de opacidade quando o cartão precisa se separar de outro claro.
- **Padding:** `AdaptiveInfo.cardPadding` (18dp; encolhe com fonte grande).

### Ícones (padrão C-86, escolhido em 2026-12-19)
- **Conjunto:** Phosphor Regular (traço fino e uniforme). Peso único; o preenchido (Fill) só se o dono aprovar um
  caso, como a aba ativa.
- **Catálogo:** `presentation/theme/icones/IconesApp.kt`, gerado por `tools/gerar_icones.py`. A tela usa o nome do
  conceito (`IconesApp.Ferias`, `IconesApp.BancoHoras`), nunca o ícone direto nem `Icons.*` em tela nova ou
  refeita. Ícone novo: acrescente o conceito no gerador e gere de novo.
  Mapeamento Material → IconesApp em `docs/superpowers/plans/icones-mapeamento.md`; a catraca `tools/check_icones.sh`
  barra novos `Icons.*` (allowlist por arquivo, só desce). Conceitos direcionais espelham em RTL (`autoMirror`).
- **Um ícone por conceito:** o mesmo conceito tem sempre o mesmo ícone, e dois conceitos nunca dividem um ícone.
- **Tamanhos:** 22dp em listas e cabeçalhos de seção, 26dp em atalhos, 20dp nas setas (abrir, expandir, recolher).
- **Cor:** `acentoSecundario()` (Pergaminho no Escuro 1, primário nos outros temas); setas em `onSurfaceVariant`.
  Com fonte muito grande (≥ 1,6×), as listas escondem os ícones.

### Navigation
- Barra inferior de três abas nas telas-raiz (a aba selecionada usa `acentoSecundario()`); top bar é `MeuPontoTopBar`.
- Transições: ver os três perfis na seção **Motion & Leitura por OCR**.

## Padrão de fluxo de tela

Toda tela do app segue a mesma forma. A Home (`presentation/screen/home`) e as Férias (`presentation/screen/ferias/{hub,ciclo,ajustes,documentos}`) são a referência de fluxo, e cada refatoração de tela converge para este contrato. São **7 artefatos** por tela:

1. **`<Tela>UiState`**: estado imutável único, exposto como `StateFlow` e coletado com `collectAsStateWithLifecycle`.
2. **`<Tela>Action`** (intenções do usuário) e **`<Tela>UiEvent`** (efeitos pontuais: navegar, mostrar mensagem), tratados no ViewModel.
3. **`<Tela>ViewModel`** (Hilt): orquestra casos de uso do domínio; sem regra de negócio e sem tipos de Android.
4. **`<Tela>Screen`**: só composição. Recebe estado e callbacks; não busca dados.
5. **Componentes** da tela em arquivos próprios e, quando reutilizáveis, em `presentation/components`.
6. **Estados explícitos** de carregando, vazio, erro e conteúdo, com texto em pt-BR (`LoadingIndicator`, `EmptyState`, `AlertaInlineCard`).
7. **Tokens do tema** para cor, raio, espaço e tipografia (nenhum literal) e `ResponsiveLayout` para tablet e fonte grande.

**Limite de tamanho: 500 linhas por arquivo `.kt` de `presentation/`** (verificado por `tools/check_tamanho_arquivos.sh`). Acima disso divide-se por responsabilidade (estado, ações, efeitos, seções da tela, componentes, mapeadores), movendo o código sem reescrevê-lo. Justificativa: ~500 linhas é o que ainda se lê e revisa de uma vez; acima disso os arquivos viram o gargalo de manutenção que a Home mostra (`HomeViewModel` com 3.245 linhas).

Estado da referência: a camada visual da Home está pronta e o `HomeViewModel` já foi dividido (373 linhas), mas `HomeUiState` (≈1.000) e `HomeScreen` (≈991) ainda passam do limite e entram como tarefa de refatoração própria. A refatoração nunca altera regra de negócio validada (ponto, CLT, saldo, férias, backup).

## Do's and Don'ts

### Do:
- **Do** usar sempre `MaterialTheme.colorScheme.*`, `MaterialTheme.typography.*` e `MeuPontoTokens` em vez de valores fixos, para herdar tema e escala de fonte.
- **Do** manter um único botão de ação em destaque por tela.
- **Do** manter verde/vermelho reservados a entrada/saída e saldo positivo/negativo.
- **Do** verificar qualquer novo componente numérico crítico (saldo, contador, horário) em fonte grande antes de considerar pronto.
- **Do** testar toda tela a 360dp com fonte 2.0×, em tablet retrato/paisagem e com animações do sistema desligadas.

### Don't:
- **Don't** usar degradê, brilho ou sombra colorida em cartões, botões ou barras (ver A Regra da Profundidade Tonal).
- **Don't** animar sem causa e efeito, nem deixar animação contínua ornamental.
- **Don't** definir raios fora da escala 4·8·12·16·20·28·pílula, nem cores com `Color(0x…)` fora do tema.
- **Don't** usar uma cor de borda diferente por tile: o acento vive no ícone e no valor; a borda é sempre neutra.
- **Don't** introduzir uma face de exibição; o app usa só a tipografia do sistema.
- **Don't** usar roxo (`appColors.purple`) em telas novas; não é token do sistema atual.
- **Don't** adicionar borda colorida lateral em cartões/itens de lista como decoração; indicador de status vai em cor no ícone/texto.

---

## Data e resumo do dia (Home)

- **Data em uma linha:** `‹ [calendário] Hoje · seg, 12 out ›`; outro dia `Sex, 9 out` (com o ano fora do corrente). Sem reticências: com fonte muito grande o ícone some e o texto quebra. O leitor de tela fala a data por extenso.
- **Número grande:** turno aberto (`Trabalhado hoje`, total do dia em HH:MM:SS: turnos fechados + o aberto, sem texto ao lado), intervalo aberto (`Em intervalo há`), `Trabalhado` com `faltam X` ou `jornada completa`, ou a jornada quando não há batidas. O tipo do dia só aparece quando não é dia útil.
- **Três tamanhos** (a seta alterna): expandido (número, barra, trabalhado × jornada, saldo, banco), resumido (número, barra, saldo e banco em linha) e minimizado (só a barra com a escala de horas). Valores sem cartões dentro do cartão; ícones com 48dp.

## Barra de ações fixa (Home)

`HomeBarraAcoes` e `BotaoRegistroBarra`.

- **Barra inferior fixa:** o botão "Registrar entrada/saída" (um só primário da tela) fica na base, fora da rolagem, com o menu "+" à esquerda. Em dia passado o texto vira "no dia dd/MM" no lugar da hora.
- **Fixo só o resumo:** o resumo fixo no alto vale apenas para o resumo; o botão não depende mais dele.
- **Deitado:** só em paisagem de telefone resta o mini botão (FAB); em retrato não há FAB.
- **Fonte grande:** a 360dp com 2.0× o rótulo quebra em linhas sem cortar o relógio; alvos com pelo menos 48dp.

## Dia sem registro (Home)

Estado vazio do dia (PR 7 do redesenho), sem ícone grande nem cartão: o resumo (jornada e banco) fica
acima e abaixo dele só vem uma frase centralizada.

- **Hoje:** "Nenhum registro hoje." e, quando dá para registrar, "Toque em Registrar entrada para começar.".
- **Outros dias:** "Nenhum registro neste dia.".
- **Atalho "Registrar ausência"** (botão contornado, 48dp, ícone de nota): só em dia em que se pode registrar
  (hoje ou passado útil, com emprego ativo) e que não é folga nem descanso. Abre o mesmo fluxo do menu "+".
  Folga/dia neutro mostram só a frase. O aviso de pendência do dia passado continua como estava.

## Blocos do dia (Home)

Estilo "Blocos" da visualização de turnos (PR 6 do redesenho). Mesmas peças da linha do tempo
(`IndicadoresDaBatida`, `MenuDaBatida`, `DialogoObservacao`), em outro arranjo:

- **Um cartão por turno** (`CartaoDoTurno`): cabeçalho com "Turno N" à esquerda e a duração à direita
  (`04h 03min`; em andamento, o cronômetro `HH:MM:SS` em verde-água com a borda do cartão também
  verde-água). Não há selo "Concluído/Em andamento".
- **Entrada e Saída lado a lado**, com seta entre elas; com fonte grande em telefone (`empilhar`)
  ficam uma sobre a outra e a seta some. Cada batida tem o seu ⋮ e a linha de indicadores abaixo do
  horário (comprovante, localização, observação, editado, ✦ de OCR).
- **Saída prevista**: par apagado "--:--", sem ⋮ nem indicadores.
- **Intervalo entre turnos**: linha fina centralizada com ícone e texto (`Almoço · 01h 12min → 01h 00min ·
  tolerância`, real riscado quando a tolerância mudou o valor). Intervalo aberto: linha com o contador
  de segundos, no lugar do cartão grande antigo.

## Linha do tempo do dia (Home)

`LinhaDoTempo` (peças) e `IntervaloCardTimeline` (montagem), em `presentation/components/`.

- **Uma linha por batida:** marcador de 30dp contornado (verde = entrada, vermelho = saída; tracejado = previsto), horário, tipo e menu ⋮ (48dp). Quatro batidas cabem sem rolar no telefone em pé.
- **Entre as batidas, uma linha fina:** `04h 03min trabalhados` (verde-água), `Almoço · 01h 12min → 01h 00min · tolerância` (o real riscado só quando a tolerância o mudou) ou o contador `03:24:11 em andamento` / `em intervalo`. O contador usa o mesmo relógio de segundo cheio do resumo.
- **Indicadores à direita do horário:** comprovante, localização, balão de observação e "editado", só os que existirem; ✦ ao lado do horário e do NSR quando vieram da leitura por OCR. Saída depois da meia-noite mostra `00:33 +1`.
- **Menu ⋮:** Editar, Excluir e, só quando existem, Ver comprovante, Ver localização e **Ver observação** (abre um diálogo; o texto não aparece mais solto na lista).
- **Previsão:** "Saída prevista" (e os turnos previstos) usam as mesmas linhas, com marcador tracejado e sem menu.
- **Fio vertical:** cada peça desenha o seu trecho no eixo do marcador; a cor é composta sobre o fundo (sem alfa) para os encontros não escurecerem.

## Relógio do registro

`RelogioDigitos` e `CartaoHorarioPonto` (`presentation/components/relogio/`).

- **Dígitos:** `displayLarge` em negrito, algarismos de largura fixa (`tnum`), lidos como "17 e 31". No modal o número é um botão que abre a digitação; nas boas-vindas é só o relógio.
- **Ajuste direto:** `−` e `+` (1 minuto), `−5 min`, `Agora`, `+5 min`, todos com pelo menos 48dp. Quando o número não cabe entre eles, `−`/`+` descem para baixo do horário; com fonte muito grande, `Agora` ocupa uma linha.
- **Meia-noite:** o ajuste não troca o dia. `−` e `+` param em 00:00 e 23:59 e `Agora` só vale quando hoje é o dia da batida; uma linha manda marcar "Do dia seguinte".
- **Hora lida do comprovante:** linha "Lido do comprovante" com a confiança; some quando a hora é ajustada à mão.
- **Outro dia:** faixa em cor de aviso no alto, dia por extenso no cabeçalho e data no botão de confirmar, que ocupa a largura toda (fechar é pelo X).
