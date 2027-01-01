# App de medição da C-122

Mede, fora do Meu Ponto, se o desenho "preparar com o app aberto, aplicar na abertura" se sustenta. Projeto Gradle próprio,
pacote `br.com.tlmacedo.medicaoc122`, dados sintéticos e sem permissão de internet. Não entra no build do Meu Ponto e é
apagado no fechamento da C-122. Resultados: [RESULTADOS.md](RESULTADOS.md).

## Compilar e rodar no emulador

Da raiz do repositório, com JDK 21 e `ANDROID_HOME` definidos:

```bash
./gradlew -p tools/medicao-c122 :app:assembleDebug
tools/medicao-c122/rodar.sh emulator-5580                 # todas as etapas comuns
tools/medicao-c122/rodar.sh emulator-5580 disco troca     # só algumas (a troca precisa de "dados" antes)
```

Os dados brutos ficam em `tools/medicao-c122/coleta/` (fora do git). Cada execução cria arquivos com serial, data e hora:
`resultado-*.jsonl` (só as linhas novas), `terminal-*.txt` e, na `corrida`, `corrida-*.jsonl`. Nada é regravado.

## Medição da P18

`p18.py` recusa aparelho físico. Precisa de oito cópias do app em `app/build/p18/`: `base.apk` (sem sufixo) e uma por sufixo `ctl`, `c4`, `c5n`,
`c5a`, `c5m`, `c5d` e `c6`, compiladas com `-Psufixo=<sufixo>` e copiadas de `app/build/outputs/apk/debug/app-debug.apk`.

```bash
python3 -I tools/medicao-c122/p18.py emulator-5582 perda 5          # casos 1 a 3
python3 -I tools/medicao-c122/p18.py emulator-5582 espera 5         # caso 4, em espera depois de retry
python3 -I tools/medicao-c122/p18.py emulator-5582 periodos 8 120   # casos 4 a 6, período de 120 s (900 = real)
python3 -I tools/medicao-c122/p18.py emulator-5582 restos           # desinstala as cópias
```

## Medição da P18 revista

`p18_revista.py` também recusa aparelho físico. Precisa das nove cópias `app/build/p18r/p1.apk` a `p9.apk`, geradas numa chamada só com
`:app:assembleDebug -Pcopias=9` e copiadas de `app/build/outputs/apk/p<n>/debug/app-p<n>-debug.apk`.

```bash
python3 -I tools/medicao-c122/p18_revista.py emulator-5582 a 20     # etapas: a, b1, b2, c, d, e, f (o número é o n pedido)
tools/medicao-c122/empurrar_api36.sh emulator-5580 &                # só na API 36, se o sistema segurar os trabalhos; encerre com kill
python3 -I tools/medicao-c122/p18_revista.py emulator-5582 restos   # desinstala as cópias
```

Se o roteiro for morto no meio, encerre também o `adb logcat` que ele deixou.

## Medição curta da P18

`p18_curta.py` mede a regra da revisão 11 (um `UPDATE` por processo, 10 s depois da tela) e recusa aparelho físico. Precisa de 16 cópias, `app/build/p18c/p1.apk` a `p16.apk`, geradas
com `:app:assembleDebug -Pcopias=16` e copiadas como na medição anterior. Na API 36, ele mesmo liga e desliga o empurrão e grava quando.

```bash
python3 -I tools/medicao-c122/p18_curta.py emulator-5582 f          # etapas: e, f, b1, b2, g, h, i (n da spec se omitido)
python3 -I tools/medicao-c122/contar_curta.py tools/medicao-c122/coleta/p18c-*   # contagens, direto das coletas
python3 -I tools/medicao-c122/p18_curta.py emulator-5582 restos     # desinstala as cópias
```

## Rodar no aparelho do dono

O aparelho tem dados reais. O app de medição não alcança os dados do Meu Ponto, mas siga a ordem:

1. Confirme com o dono. Precisa de 2 GB livres, tela desbloqueada e cerca de 15 minutos sem usar o aparelho.
2. **Backup antes**, com o Meu Ponto parado (`<pacote>` é o do dia a dia, por exemplo `br.com.tlmacedo.meuponto.debug`):
   ```bash
   adb -s <serial> shell am force-stop <pacote>
   adb -s <serial> exec-out run-as <pacote> tar -cf - databases files no_backup > ~/backup-meuponto.tar
   ```
   O arquivo tem dados reais: grave fora do repositório, como acima. Confira se o tar abre e anote os hashes de `meuponto.db` e `meuponto.db-wal`.
3. Rode. O roteiro recusa aparelho físico sem a variável:
   ```bash
   APARELHO_FISICO=sim tools/medicao-c122/rodar.sh <serial>
   ```
   As etapas apertam o botão início e abrem a gaveta de notificações. **`troca-fria` reinicia o aparelho a cada volta:** só
   com o aceite do dono; `RODADAS="1 2"` diminui as voltas, e é preciso desbloquear a tela depois de cada reinício.
4. M7, só leitura: `adb -s <serial> shell run-as <pacote> ls -laR files no_backup databases`.
5. Remova **só** o app de medição: `adb -s <serial> uninstall br.com.tlmacedo.medicaoc122`.
6. Abra o Meu Ponto e confira. Restaure o backup só se algo mudou fora do uso normal.

O roteiro nunca toca em outro pacote. Não o edite enquanto ele roda: o bash lê o arquivo aos poucos.

## Emulador que não liga (Mac Intel de 12ª geração)

A imagem API 36.1 entra em pânico no início (`invalid opcode` em `delay_halt_tpause`) porque o processador anuncia
instruções que o emulador não repassa. Contorno: iniciar com `-no-snapshot -show-kernel`, copiar a linha
`Command line:` do kernel e repetir com ela mais `clearcpuid=517,515,516` em `-qemu -append "<linha>"`.
