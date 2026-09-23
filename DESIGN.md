---
name: MeuPonto
description: Registro de ponto e banco de horas para trabalhadores CLT — visual padrão Material 3, com um visual alternativo opcional (Painel de Embarque) selecionável pelo usuário.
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
  sm: "6dp"
  md: "14dp"
  lg: "24dp"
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
    rounded: "{rounded.md}"
    padding: "16dp"
---

# Design System: MeuPonto

## Overview

**Creative North Star: "O relatório que qualquer um entende de relance"**

MeuPonto é um app Android nativo (Jetpack Compose + Material 3) para registro de ponto e cálculo de banco de horas sob regras CLT. O visual padrão — **Material 3 Moderno** — não usa metáfora decorativa: a confiança do produto vem da hierarquia tipográfica clara, do contraste correto em qualquer tamanho de fonte, e de um único acento de marca (azul) usado com moderação. Isso foi uma decisão explícita do usuário/product owner após uma primeira rodada explorar um visual "painel de embarque de aeroporto" (dígitos mecânicos animados) que se mostrou pouco legível em zoom/fonte grande — a lição carrega como restrição de acessibilidade, não só de gosto.

O app também suporta um **segundo visual opcional**, selecionável em Configurações → Aparência → "Visual do app": **Painel de Embarque**. Ele não é um sistema de design paralelo completo — é uma pele aplicada a um pequeno conjunto de componentes da tela Home (resumo do dia, ação de bater ponto, lista de batidas), atrás de uma `CompositionLocal` (`LocalVisualStyle`) que cada componente consulta para escolher entre a renderização padrão e a alternativa. Ver a seção **Visual alternativo: Painel de Embarque** no final deste documento.

**Key Characteristics:**
- Um único acento de marca (azul #3059E3), nunca decoração por decoração.
- Tipografia 100% do sistema (Roboto/Material Type Scale) no visual padrão — nenhuma face customizada, nenhum componente de largura fixa que quebre com fonte grande.
- Verde/vermelho reservados exclusivamente para o significado semântico de entrada/saída e saldo positivo/negativo.
- Claro e escuro são esquemas de cor completos e testados, não um "escuro = inverter cores".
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

## Layout

Compose com `ResponsiveLayout`/`LocalAdaptiveInfo` próprios do projeto: padding horizontal de tela, breakpoints de fonte grande (`isLargeFont`, `isVeryLargeFont`) e layout empilhado (`isStackedLayout`) já existentes são reaproveitados por todos os componentes — nenhum componente novo ignora essas flags. Navegação: barra de navegação Material padrão em largura compacta; regra de navegação adaptativa para tablets já existente no projeto não foi alterada nesta rodada.

## Elevation & Depth

Elevação por tonalidade Material (Material 3 puro): superfícies mais "próximas" usam um tom de superfície ligeiramente mais claro, não sombra. Cards usam `CardDefaults.cardElevation` padrão do Material 3 (sombra sutil, 2dp) apenas quando fazem sentido sobre o fundo.

### Named Rules
**A Regra da Sombra Contida.** Sombras existem apenas em `Card`/`Button` do Material 3 com seus valores padrão; nenhum componente usa `Modifier.shadow` customizado com cor artificial no visual padrão.

## Shapes

Cantos arredondados generosos e consistentes: 14dp para cards de conteúdo, 24dp para o botão de ação primária (FAB/botão grande), 6dp para elementos compactos (chips, badges). Nenhum recorte anguloso ou `clip-path` decorativo.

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
- Barra/top bar Material 3 padrão do projeto (`MeuPontoTopBar`, `MeuPontoBottomBar`) — não alterada nesta rodada.

## Do's and Don'ts

### Do:
- **Do** usar sempre `MaterialTheme.colorScheme.*` e `MaterialTheme.typography.*` em vez de valores fixos, para herdar tema e escala de fonte corretamente.
- **Do** manter verde/vermelho reservados ao significado de entrada/saída e saldo positivo/negativo — nunca usar como decoração.
- **Do** verificar qualquer novo componente numérico crítico (saldo, contador, horário) em fonte grande do sistema antes de considerar pronto.

### Don't:
- **Don't** introduzir uma segunda face de exibição customizada no visual padrão (Material 3 Moderno) — isso é exclusivo do visual opcional Painel de Embarque.
- **Don't** usar roxo (`appColors.purple`) fora do contexto legado em que já existia antes desta rodada; não é um token do sistema atual.
- **Don't** adicionar uma borda colorida de 1px+ em cards/list items como decoração — se um componente precisa de um indicador de status, use cor no ícone/texto, não uma barra lateral.

---

## Visual alternativo: Painel de Embarque

Este NÃO é um segundo DESIGN.md — é uma pele opcional aplicada componente a componente, atrás de `LocalVisualStyle` (`br.com.tlmacedo.meuponto.presentation.theme.AppVisualStyle`). Hoje cobre: `ResumoCard` (métricas do dia), `ProximoPontoCard` (ação de bater ponto) e `PontoItem` (linha de uma batida registrada) — todos em `presentation/components/`. As demais telas do app sempre usam o visual Material 3 Moderno, independentemente da escolha do usuário.

**Thesis:** bater ponto como um painel de partidas de aeroporto/rodoviária — dígitos que "viram" mecanicamente (`SplitFlapChar`/`SplitFlapRow` em `presentation/components/painel/SplitFlap.kt`), sobre a caixa escura do instrumento físico, com âmbar como cor de sinalização.

**Paleta própria (fixa, independente de tema claro/escuro):**
- `PainelCaixa` (#1C1E1F) / `PainelCaixaClara` (#26282A): fundo do "instrumento".
- `PainelMarfim` (#F2E8D5) / `PainelMarfimApagado` (#8A8577): texto sobre a caixa.
- `PainelAmbar` (#F0A93B): sinalização, divergências.
- `PainelVerde` / `PainelVermelho`: entrada/saída, calibrados para contraste ≥4.5:1 sobre `PainelCaixa` (ver `Color.kt`).

**Tipografia própria:** família Archivo variável, self-hosted (`res/font/archivo_variable.ttf`, `PainelFontFamily`/`PainelDigitFontFamily` em `Type.kt`), usada apenas dentro dos componentes acima — nunca na `Typography` global do `MaterialTheme`.

**Limitações conhecidas (não resolvidas nesta rodada, documentadas para a próxima):**
- Os dígitos `SplitFlapChar` usam dimensões fixas em dp e não escalam com a configuração de fonte grande do sistema — aceitável porque este visual é opt-in, mas deve ser corrigido antes de qualquer consideração de torná-lo padrão novamente.
- `ProximoPontoCard` no visual Painel mostra o relógio corrente (HH:mm:ss), não o horário previsto da próxima batida — uma simplificação da ideia original, não uma previsão real.
- Métricas de "Trabalhado"/"Banco" no `ResumoCard` renderizam cada caractere (incluindo "h"/"min") como uma régua separada, o que fica visualmente denso; uma iteração futura pode reformatar para menos caracteres animados.

### Named Rule
**A Regra do Vocabulário Fechado.** Dentro do visual Painel de Embarque, apenas âmbar/marfim/verde-sinal/vermelho-sinal são cores válidas — nenhuma cor herdada do tema (ex. roxo) deve vazar para dentro de um componente estilizado como painel.
