# Roteiro seguro de teste no aparelho — PR #90 (backup e restauração com documento de férias)

Objetivo: confirmar que a classificação de `documentos_ferias` no backup não quebra backup nem restauração, e que os documentos (aviso em foto, recibo em PDF) sobrevivem ao ciclo backup → apagar → restaurar.

Regra de ouro: o app do dia a dia tem dados reais. Este roteiro **não mexe nele**.

## Caminho recomendado: build debug lado a lado

O build debug tem outro `applicationId` (`br.com.tlmacedo.meuponto.debug`), ou seja, **outro app, com dados separados**. O app do dia a dia fica intacto.

1. **Backup de segurança do app real (só leitura):** no app do dia a dia, Configurações > Backup > backup completo, e copie o arquivo para o Mac ou a nuvem. (Não é obrigatório para este caminho, mas é o seguro de vida.)
2. **Gerar e instalar o build debug da branch do PR:**
   - `cd /Volumes/Development/apps/MeusPontos/MeuPonto/.claude/worktrees/fase0-base`
   - `export JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home`
   - `./gradlew :app:assembleDebug`
   - `adb install -r app/build/outputs/apk/debug/app-debug.apk`
3. **Dados de teste:** abra o app debug. Restaure nele o backup completo do passo 1 (ou crie um emprego e um ciclo de férias de teste).
4. **Anexar documentos:** em Férias, abra um ciclo com férias lançadas e anexe (a) o aviso por foto e (b) o recibo em PDF.
5. **Backup completo no app debug** (Configurações > Backup > backup completo). Anote o nome do arquivo.
6. **Apagar os dados do app debug:** Configurações do Android > Apps > MeuPonto (debug) > Armazenamento > Limpar dados. (Só do app debug.)
7. **Restaurar:** abra o app debug, restaure o backup do passo 5.
8. **Conferir:** os dois documentos aparecem no ciclo de férias, abrem (foto e PDF), podem ser compartilhados e excluídos.
9. **Backup automático:** com os dados restaurados, confirme que o backup automático roda uma vez e não repete sem mudança (a impressão digital muda uma única vez, porque `documentos_ferias` passou a contar).

Se algum item falhar: não use o app do dia a dia com essa versão; me conte o passo e a mensagem.

## Caminho alternativo (não recomendado): instalar por cima no app real

Só com backup completo feito antes, e instalando **por cima** (`adb install -r`), nunca desinstalando. Para build release/ReleaseDebug veja o cabeçalho de `tools/db_manage.sh` (backup do banco e das imagens via ADB: `./tools/db_manage.sh backup`).

## Resultado esperado

- Passos 7 e 8 sem perda de documentos.
- Nenhum erro de "tabela não classificada" ou falha de backup.
- O PR #90 pode então ser mesclado.
