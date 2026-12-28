# C-88 — Idiomas pt-BR e en-US (desenho)

Status: **aprovada pelo dono em 2026-12-27**, com o princípio e as mudanças abaixo.

## Princípio (dono, 2026-12-27)
Idioma escolhido vale para **o app inteiro**: en-US deixa tudo em inglês dos Estados Unidos; pt-BR deixa tudo em
português do Brasil. Vale para telas, diálogos, erros, notificações, widget, mensagens enviadas ao relógio, sugestões
prontas e **documentos gerados** (PDF do espelho e dos relatórios, CSV, texto de "Compartilhar o dia").

**Exceções (só duas):**
- **Texto digitado pela pessoa** (observação, justificativa, descrição, nome, comentário): fica no banco e aparece
  exatamente como foi escrito. Sugestão pronta escolhida pela pessoa conta como texto dela: é gravada no idioma em que
  foi escolhida.
- **Logs e mensagens técnicas internas** (`Timber`, `require`/`check`, diagnóstico): ficam em português, marcadas no
  código com `textoTecnico`. Não são feitas para a pessoa ler.

Isto substitui a regra anterior de "PDF sempre em português".

## Decisões do dono
- 2026-12-25: o idioma **segue o aparelho**, com opção de troca em Aparência. O inglês só aparece **quando estiver
  completo**.
- 2026-12-27: documentos gerados saem no idioma do app. Os cabeçalhos e rótulos do CSV mudam com o idioma; planilha
  de terceiros que dependa do nome das colunas precisa ser refeita ao trocar de idioma (nada no app lê o CSV de volta).
- 2026-12-27: textos que o app escreve e grava passam a ser gravados como **código com argumentos** e traduzidos ao
  mostrar (frente 1 abaixo).
- 2026-12-27: notificações têm os dois idiomas, no catálogo remoto e na cópia embutida (frente 2).
- 2026-12-27: erro inesperado sem frase própria continua mostrando o texto cru da exceção até a frente 3.

## Leitura do planejador (a confirmar com o dono)
- Aparelho em qualquer idioma que não seja inglês continua em pt-BR.
- Ajuda, Guia e Histórico de alterações são texto do app: pelo princípio, são traduzidos. A forma de traduzir os
  textos longos fica para o plano da entrega 5.
- "Só aparece quando estiver completo" mais "o app inteiro": o en-US só fica visível depois das frentes 1 e 2
  abaixo. A frente 3 pode vir depois (até lá, erro inesperado pode mostrar texto técnico).
- O pacote e o histórico de chamado enviados ao suporte não têm idioma decidido (pergunta do plano da frente 1).

## Tamanho medido
Catraca `tools/check_textos.sh` (master `ed951d02`): 2.400 textos fixos em 262 arquivos, 1.805 fora de
`presentation/`. O gerador do PDF do espelho está fora da contagem (33 textos) e entra nela quando for migrado. Há
ainda 62 usos de `Locale` fixo em pt-BR (59 arquivos) e 49 de `pluralizar`.

## Arquitetura
- **Textos:** `values/strings*.xml` (pt-BR, padrão) e `values-en/`, divididos por assunto.
- **Troca de idioma:** o tema é o `android:Theme.Material` e a `MainActivity` é `FragmentActivity`, então não usamos
  `AppCompatDelegate`. No Android 13+ usa-se `LocaleManager`; do 8 ao 12, a escolha fica nas preferências e o contexto é
  embrulhado em `attachBaseContext` (Application e Activity). Workers, notificações e widget usam o mesmo embrulho.
- **Domínio sem Android:** `domain/` não conhece `R`. O domínio devolve uma **chave com argumentos**; a frase é
  resolvida fora dele. Rótulos de enum são mapeados para `R.string` fora do domínio. Quem monta um documento dentro
  do domínio (PDF, CSV, compartilhamento) recebe uma porta que resolve a chave no idioma do app.
- **Sem frase de reserva:** cada assunto migra inteiro num PR (literal sai, chave e recurso entram). Não há texto em
  português guardado no código "até migrar tudo".
- **Formatos:** datas, números e duração usam o `Locale` do app; a moeda continua sendo real (R$). `pluralizar` vira
  `plurals`.

## O que não se traduz (não é texto para a pessoa)
Padrões de OCR e de importação do Ponto Fácil, chaves e formatos de backup e exportação, nomes de pasta na nuvem,
prefixos de protocolo de chamados, nomes próprios e logs. O que a pessoa digitou nunca muda.

## Frentes seguintes (cada uma com plano próprio)
1. **Textos gravados pelo app** (auditoria, histórico do chamado, observações e motivos automáticos): gravar código
   com argumentos e traduzir ao mostrar; registro antigo é convertido quando a frase for reconhecida, senão fica como
   está. Exige migração do banco e revisão adversária.
2. **Notificações nos dois idiomas:** catálogo remoto (`meuponto-splash`) e cópia embutida (288 textos). No fim da série.
3. **Erros com código:** troca do texto cru de exceção por frases amigáveis, aprovadas pelo dono.

## Entregas (PRs pequenos; em português nada muda na tela até o último)
1. Catraca `tools/check_textos.sh`. **Feita.**
2. Extração por assunto nas telas, notificações e widget. **Em andamento** (faltam onboarding e sobras).
3. Textos de domínio e dados, inclusive documentos gerados e mensagens ao relógio:
   `docs/superpowers/plans/2026-12-27-c88-textos-dominio-dados.md`.
4. Formatos por `Locale` e `plurals`.
5. `values-en`, seletor em Aparência (mockup antes) e conferência a 360dp com fonte 2.0× nos dois idiomas, inclusive
   PDF, CSV, compartilhamento e relógio.

O onboarding vem depois e já nasce com os textos em `strings.xml`.
