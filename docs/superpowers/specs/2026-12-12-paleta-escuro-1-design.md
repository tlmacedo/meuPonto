# Paleta "Escuro 1" no tema escuro (app mobile e Desktop de chamados) — desenho

Aprovado pelo dono em 2026-12-12: vale para os dois apps; o azul primário do tema escuro passa a ser o Verde Lanterna.
Só o tema escuro; o claro não muda.

## Paleta (fonte: texto colado pelo dono)
| Papel | Valor | Observação |
|---|---|---|
| Fundo / superfícies | `#15171C` (Preto Cadeado) | ~60% da tela |
| Texto e contornos | `#E6DCC8` (Pergaminho) | ~30% |
| Destaque (primário) | `#3BE38B` (Verde Lanterna) | botão principal e foco |
| Destaque em hover/pressionado | `#6EE19D` | |
| Concluído / saldo positivo | `#78C8C4` (verde-água) | sai do verde do primário para não competir |

O dono decidiu seguir o 60/30/10 (2026-12-12): o Lanterna fica no botão principal e no foco; texto, ícones e data
da Home usam Pergaminho (`acentoSecundario()`). Erro (vermelho) e aviso (âmbar) não mudam.

**Decisões de 2026-12-13:** o Escuro Premium (padrão do onboarding) também usa o Escuro 1; a linha do tempo deixa de
usar o Lanterna em chip, conector e pausa; o Painel de Embarque segue o tema escolhido. Claro, Darkula e Amoled não mudam.

## App mobile (`presentation/theme`)
- Trocar só tokens: `DarkPrimary`, `DarkBackground`, `DarkSurface*`, `DarkOnSurface*`, `DarkSecondary`/`DarkSuccess`/`DarkEntradaColor`
  (para o verde-água) e os containers do `SidiaDarkColorScheme` (`Theme.kt`); nada de `Color(0x…)` solto (`tools/check_tokens.sh`).
- `onPrimary` escuro sobre `#3BE38B` (contraste ≥ 4,5:1); conferir `onSecondary` sobre `#78C8C4`.
- O botão Registrar Entrada usa `BotaoEntradaFundo` (verde escuro com texto branco): decidir na revisão se vira o primário
  (texto escuro) para ser "o botão principal".
- Regravar as capturas Roborazzi do tema escuro (Home, Histórico, Conciliação, etc.).

## Validação visual (obrigatória antes do PR)
Revisar a Home e as telas novas (Conciliação, Reprocessamento, Simulação) com os princípios do `taste-skill`
que valem para app: um só sistema (um par de botões, um estilo de card, uma escala de raio), contraste de texto,
alvos de toque ≥ 48dp, bordas esquerda/direita iguais, nada cortado (hoje "Entrad" aparece cortado em
`entrada_aberta_blocos_telefone`), 360dp com fonte 2.0×, e cor com critério (hoje as métricas do resumo usam azul,
verde, roxo e âmbar sem regra). As ferramentas do skill (gate, `consistency.mjs`) são para páginas web e não rodam
em Compose; a validação é por capturas Roborazzi e teste no aparelho (com backup).

## Desktop de chamados (`../MeuPontoChamados-Desktop`, Compose Desktop)
Repositório e PR próprios, depois do app: mesmos tokens no tema escuro do Desktop.

## Fora do escopo
Tema claro, ícone do app, notificações, Wear.
