# C-88 — Idiomas pt-BR e en-US (desenho)

Status: aguardando aprovação do dono.

## Decisões do dono (2026-12-25)
- Idioma **segue o aparelho**, com opção de troca em Aparência.
- Primeira entrega: telas, diálogos, notificações, widget e mensagens de erro. **PDFs ficam em português.**
- O inglês só aparece **quando estiver completo** (entra no último PR).

## Tamanho medido
Os textos fixos são bem mais que os ~518 anotados em 2026-12-19: uma busca estrita acha cerca de **2.000** (1.750 na
apresentação, 146 no domínio, 100 em dados); uma busca larga passa de 7.000, com muito ruído. São estimativas por
expressão regular; a catraca do PR 1 dá a contagem real. Há ainda 62 usos de `Locale` fixo em pt-BR (59 arquivos),
49 de `pluralizar`, ~130 descrições em modelos do domínio e ~139 erros criados no domínio.

## Arquitetura
- **Textos:** `values/strings.xml` (pt-BR, padrão) e `values-en/strings.xml`. Os arquivos podem ser divididos por
  assunto (`strings_backup.xml`, …). Aparelho em qualquer outro idioma continua em pt-BR.
- **Troca de idioma:** o tema é o `android:Theme.Material` e a `MainActivity` é `FragmentActivity`, então não usamos
  `AppCompatDelegate`. No Android 13+ usa-se `LocaleManager`; do 8 ao 12, a escolha fica nas preferências e o contexto é
  embrulhado em `attachBaseContext` (Application e Activity). Workers, notificações e widget usam o mesmo embrulho.
- **Domínio sem Android:** `domain/` não passa a conhecer `R`. Descrições de enum são mapeadas para `R.string` em
  funções da apresentação. Falhas que chegam ao usuário passam a carregar um código (tipo selado ou enum) que a
  apresentação traduz; a mensagem em português continua como texto de reserva até todas serem migradas.
- **Formatos:** datas, números e moeda usam o `Locale` do app; a moeda continua sendo real (R$). `pluralizar` vira `plurals`.

## O que não se traduz
Padrões de OCR, importação do Ponto Fácil, formatos de backup e exportação, chaves, textos gravados no banco ou
comparados pela lógica, logs e o PDF. Dados digitados pela pessoa nunca mudam.

## Em aberto (perguntar antes do plano do último PR)
- Catálogo remoto de mensagens (`meuponto-splash`, inclusive o tom sarcástico): traduzir ou manter só em português.
- Histórico de alterações e textos longos de Ajuda e Guia: traduzir tudo ou só Ajuda e Guia.

## Entregas (PRs pequenos, nada muda na tela até o último)
1. Catraca `tools/check_textos.sh` (como a `check_icones.sh`): conta os textos fixos por arquivo e impede novos.
2. Extração por assunto: Backup, Configurações, componentes, Home, Histórico, Chamados, Férias e Ausências,
   demais telas, notificações e widget. Critério: `verifyRoborazziDebug` sem nenhuma diferença.
3. Descrições e erros do domínio.
4. Formatos por `Locale` e `plurals`.
5. `values-en`, seletor em Aparência (mockup antes) e conferência a 360dp com fonte 2.0× nos dois idiomas.

O onboarding vem depois e já nasce com os textos em `strings.xml`.
