# Roteiro de teste no aparelho — CHM-20261130-3F748AF8 (retenção de excedentes e conciliação)

Código das fatias 1 a 7 já está na master (#159 a #165, banco na versão 80). Este roteiro fecha a pendência de aparelho.
Regra do projeto: **backup antes, restaurar depois, conferir hashes** (ver CLAUDE.md, "Aparelho do usuário").
Pacote de debug: `br.com.tlmacedo.meuponto.debug`. Simulação e a seção "Horas extras e noturno" só existem em build **debug**.

## 0. Preparação
1. `adb devices` (precisa listar o aparelho como `device`; se `unauthorized`, aceitar a depuração USB no celular).
2. `git checkout master && git pull`, `./gradlew :app:assembleDebug` (JDK 21).
3. Backup: `am force-stop $PKG`, depois
   `adb exec-out run-as $PKG tar -cf - databases files > docs/export_meu_ponto/backup_AAAAMMDD.tar` (≈350 MB).
   Guardar `sha256` de `meuponto.db` e `meuponto.db-wal` (hash do arquivo; o aparelho não tem `sqlite3`).
   Anotar também a contagem de arquivos em `files`.
4. `adb install -r app/build/outputs/apk/debug/app-debug.apk` (sempre por cima; nunca desinstalar).

## 1. Migrações (77→78→79→80)
- Abrir o app: não pode travar nem pedir reinstalação. `adb logcat -d | grep -i -E "migration|room"` sem erro.
- Conferir `user_version` = 80 (pelo log/`db_manage.sh`) e que Home, Histórico e Férias abrem com os dados de sempre.
- Contagem de pontos antes × depois igual.

## 2. Retido na Home e no Histórico (fatia 3)
- Abrir o dia **15/10** (jornada 08h12, teto 10h): o card mostra banco/saldo **+01h48** e a linha **"Retido" 05h10 (310 min)** no modo padrão (GLOBAL). O card e o banco usam o mesmo teto.
- Dias abaixo do teto: **sem** linha de retido. Feriado/ausência: sem retido indevido.
- Histórico do mesmo dia mostra o retido igual ao da Home.
- (Debug) Configurações > Jornada > versão > "Horas extras e noturno": trocar para POR_CATEGORIA e conferir que o retido de 15/10 muda e volta ao padrão ao reverter. **Deixar GLOBAL no fim.**

## 3. Conciliação (fatias 4 e 5) — roteiro do chamado
Caminho: Configurações > Relatórios > Conciliação.
1. Lista de dias com retido pendente aparece, com filtro de período e rolagem.
2. Abrir **15/10**: extrato oficial da empresa **216 min (105+111)**. Prévia mostra restituir **+01h48** ao banco e manter o resto pendente. Aplicar.
3. Abrir **16/10**: prévia da tolerância revertida **−00h10**. Aplicar.
4. Esperado: ajuste líquido **+01h38** e **banco 07h38** (era 06h00).
5. **Repetir** a mesma conciliação: não duplica ajuste (banco continua 07h38).
6. Reverter um movimento: o diálogo mostra o resumo do que será desfeito; ao confirmar, o banco volta ao valor anterior; reaplicar funciona.
7. Os ajustes criados pela conciliação **não** podem ser editados/excluídos por fora (botões de ajuste ocultos/bloqueados nesses casos).
8. Erros: sem emprego ativo e sem retido pendente mostram mensagem clara, sem travar.

## 4. Reprocessamento (fatia 7)
- Conciliação > "Reprocessar período": escolher um período (≤ 366 dias) que inclua 15/10 e 16/10 já conciliados.
- Esperado: dias onde o retido atual difere do já decidido aparecem em duas classes (**"A regra vigente retém menos do que você decidiu"** em destaque; **"Retido maior que o decidido (pode ser decisão incompleta)"** neutro). Tocar num dia abre a conciliação dele. Nada é gravado só de consultar.
- Período de 367+ dias ou De > Até: mensagem de erro, botão desabilitado.
- Trocar o período durante o cálculo não mistura resultados.

## 5. Simulação (fatia 6, só debug)
- Em um dia com retido/PAGO, o bloco "Simulação (estimativa)" aparece com o aviso de premissa; com salário do cargo ausente pede o salário. Digitar o valor do contracheque mostra a **diferença** e o texto de que nada foi alterado.
- Em build **release** o bloco não aparece (conferir se possível com `assembleRelease` assinado de teste).

## 6. Acessibilidade e layout
- 360dp (`adb shell wm size 360x800`, depois `wm size reset`) com **fonte 2.0×** (`settings put system font_scale 2.0`, **devolver o valor original**): Conciliação, lista, diálogo de Reverter, Reprocessamento e o bloco de simulação sem texto cortado, botões ≥ 48dp, teclado não cobre o campo.
- Gesto de voltar fecha dia/reprocessamento antes de sair da tela. TalkBack lê o status (carregando/erro/vazio/contagem).

## 7. Restaurar e conferir (obrigatório)
1. `am force-stop $PKG`; `run-as $PKG sh -c 'rm -rf databases files'`; `adb shell "run-as $PKG tar -xf -" < backup_AAAAMMDD.tar`.
2. Conferir: hashes de `meuponto.db`/`-wal` **iguais** aos do passo 0 e contagem de `files` igual. Se diferir, **parar e avisar**.
3. Devolver `font_scale` e `wm size` originais.

## 8. Depois do teste (fecha o chamado)
- Registrar o resultado (data, aparelho, o que passou/falhou) em `plano-correcoes.md` (C-07 OK) e no `PLANEJAMENTO.md`; apagar spec/plano grandes conforme a regra do projeto.
- **Fatia 0 (dados reais do dono):** só depois de confirmar que +01h48 (15/10) e −00h10 (16/10) **ainda não** foram lançados e qual é `toleranciaRetornoIntervaloMinutos` (5 da empresa × 10 do app), aplicar a conciliação **nos dados reais**, sem restaurar o backup depois.
- Retorno do chamado (`PREENCHIMENTO_RETORNO_CHAMADO`), versão alvo = próxima publicação; notas de lançamento só quando o dono avisar que vai publicar.
- Pendência de decisão: C-44 (regra da simulação).
