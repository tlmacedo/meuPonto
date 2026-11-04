# Task 0.2 — relatório

Status: DONE_WITH_CONCERNS. Commit 35a084a5 (branch feat/fase0-base), só DESIGN.md e PRODUCT.md.

## Resumo do diff

DESIGN.md (reescrito inteiro, 226 -> ~290 linhas)
- Overview: direção "A, claro e arejado" (azul #3059E3, cartões 20dp/folhas 28dp, um botão em destaque, escuro como variante, Painel de Embarque só na Home).
- Frontmatter: tokens de cor com pares escuro, escala de raios completa (4/8/12/16/20/28).
- Cores conferidas contra Color.kt/Theme.kt/AppColors.kt: primário, secundário, neutros claro/escuro, entrada/saída, erro, contornos, AppColors (positive/negative/warning/info), botões sólidos de ponto.
- Tipografia conferida contra Type.kt (todas as 15 escalas; FontFamily.Default).
- Raios conferidos contra MeuPontoTokens.kt e AppShapes (Theme.kt:267-273).
- Layout: paddings e flags conferidos contra ResponsiveLayout.kt (16/24/32dp, 1,3x/1,6x/2,0x, larguras 560/720/1200).
- Navegação: MeuPontoBottomBar continua sem uso (só a definição existe).
- Nova seção "Padrão de fluxo de tela": 7 artefatos do spec e limite de 500 linhas por arquivo de tela/ViewModel, com uma linha de justificativa.
- Removidas referências a "ondas" do roadmap e ao "Material 3 Expressive próprio"; Regra do Estado Neutro (verde não é aviso) acrescentada.

PRODUCT.md (reescrito)
- Paleta verde removida; Brand Commitments agora aponta a direção A.
- Seção nova Business Model: Premium por assinatura (gratuito: tema claro/escuro, 1 emprego, registrar ponto, histórico, ausências exceto férias; Premium: férias e todo o resto).
- Wear OS no lançamento, offline-first, CLT citados.
- Banco Room v76 (MeuPontoDatabase.kt `version = 76`; 75 schemas em app/schemas, de 2 a 76).
- Telas: 59 telas navegáveis (59 `composable(`: 58 em MeuPontoNavHost + 1 em RootNavGraph); 56 arquivos *Screen.kt em presentation (inclui placeholders); 57 ViewModels.
- Versões: Kotlin 2.1.0, Room 2.6.1, minSdk 26, targetSdk 36 (o texto antigo dizia Kotlin 2.0 e target 35).

## Preocupações

1. As ferramentas de leitura devolveram DESIGN.md/PRODUCT.md antigos truncados/embaralhados; por isso reescrevi os dois arquivos do zero a partir do código e do que foi legível. Trechos que não consegui ler (Principle 5 e 6 do PRODUCT, parte de Motion/Shapes) foram reconstruídos; o dono deve conferir o diff, principalmente o princípio 5 (Free/Premium) e o 6 (acessibilidade).
2. Divergência de contagem: o spec fala em ~54 telas; o código tem 59 destinos e 56 arquivos *Screen.kt. O PRODUCT usa 59 (destinos reais). Vale ajustar o spec.
3. Home ainda fora do limite de 500 linhas: HomeViewModel 3.245, HomeUiState 1.000, HomeScreen 991. O DESIGN diz que a Home é referência de fluxo mas registra essa dívida.
4. `warningColor()` em SemanticThemeColors usa `colorScheme.tertiary`, que no tema claro padrão é cinza (#5B6472), não âmbar; documentei como "cor de aviso" sem afirmar matiz. Pode merecer revisão.
5. Estatísticas dos temas Premium/Darkula/AMOLED não foram reconferidas valor a valor (só os temas claro/escuro padrão).
6. impeccable document/init não foram executados (skills interativas), conforme decisão do controlador; Step 4 (aprovação) pulado: o dono revisa no PR.
7. O IDE acusa avisos de markdownlint (listas sem linha em branco) no DESIGN.md; não afetam o conteúdo.
