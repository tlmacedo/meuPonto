# Diagnóstico de Startup da Home — Fase 1 / Item 1.4.2

> Última atualização: 2026-05-10
> Escopo: validação inicial de abertura da Home em dispositivo físico.

## Objetivo

Validar se a tela inicial do app abre abaixo de 2 segundos, conforme item 1.4.2 do roadmap de finalização.

## Ambiente medido

| Item | Valor |
|---|---|
| Dispositivo | SM_S948B |
| Tipo | Dispositivo físico |
| Build | Release minificado |
| Assinatura | Debug keystore local, apenas para diagnóstico |
| APK | app-release-unsigned.apk assinado localmente com apksigner |
| R8/minify | Ativo |
| Shrink resources | Ativo |

## Resultado do build

| Validação | Resultado |
|---|---|
| ./gradlew :app:testDebugUnitTest --stacktrace | BUILD SUCCESSFUL |
| ./gradlew :app:assembleDebug --stacktrace | BUILD SUCCESSFUL |
| ./gradlew :app:assembleRelease --stacktrace | BUILD SUCCESSFUL |
| Instalação release assinado local | Sucesso |
| APK release minificado | Aproximadamente 26 MB |

## Medições cold start

Comando usado:

    adb shell am force-stop br.com.tlmacedo.meuponto
    adb shell am start -W -n br.com.tlmacedo.meuponto/.presentation.MainActivity

| Execução | LaunchState | TotalTime | WaitTime |
|---:|---|---:|---:|
| 1 | COLD | 334 ms | 336 ms |
| 2 | COLD | 128 ms | 129 ms |
| 3 | COLD | 171 ms | 172 ms |
| 4 | COLD | 130 ms | 131 ms |
| 5 | COLD | 173 ms | 177 ms |

## Conclusão

O release minificado abriu bem abaixo da meta de 2 segundos no dispositivo físico testado.

O pior tempo medido foi 334 ms.

## Ressalva

O dispositivo usado, SM_S948B, não representa um aparelho entry-level. Portanto, para o item 1.4.2, o status correto é parcial avançado:

- validado em dispositivo físico forte;
- release minificado funcionando;
- sem crash, ANR ou exceção relevante no logcat;
- pendente repetir em dispositivo/emulador entry-level antes de marcar como concluído total.

## Próxima validação recomendada

Repetir o mesmo teste em um dispositivo/emulador mais fraco, preferencialmente com:

- pouca RAM;
- armazenamento mais lento;
- Android suportado mínimo ou próximo dele;
- app instalado limpo;
- 5 execuções cold start;
- coleta de TotalTime, WaitTime e logcat.

## Comando de referência

    adb uninstall br.com.tlmacedo.meuponto
    adb install -r <apk-release-assinado-localmente.apk>

    for i in 1 2 3 4 5; do
      adb shell am force-stop br.com.tlmacedo.meuponto
      sleep 1
      adb shell am start -W -n br.com.tlmacedo.meuponto/.presentation.MainActivity
    done


## Decisão de fechamento da Fase 1

Para a Fase 1, a validação local disponível foi considerada suficiente para fechar o escopo de código/performance inicial:

- release minificado instalado;
- R8/shrink ativos;
- pior cold start medido: 334 ms;
- sem evidência de crash/ANR no dispositivo físico disponível.

A validação em dispositivo/emulador entry-level permanece como pendência pré-release/pós-setup de ambiente, pois o ambiente atual não possui AVD configurado nem dispositivo entry-level disponível.


## Medições cold start adicionais — release assinado local

Comando usado:

    adb uninstall br.com.tlmacedo.meuponto || true
    adb install -r app/build/outputs/apk/release/app-release.apk

    for i in 1 2 3 4 5; do
      adb shell am force-stop br.com.tlmacedo.meuponto
      sleep 1
      adb shell am start -W -n br.com.tlmacedo.meuponto/.presentation.MainActivity
    done

| Execução | LaunchState | TotalTime | WaitTime |
|---:|---|---:|---:|
| 1 | COLD | 469 ms | 471 ms |
| 2 | COLD | 183 ms | 185 ms |
| 3 | COLD | 159 ms | 163 ms |
| 4 | COLD | 145 ms | 146 ms |
| 5 | COLD | 140 ms | 140 ms |

## Decisão de fechamento local

Para o escopo local da Fase 1, o item `1.4.2` foi considerado concluído localmente:

- release assinado/minificado gerado com sucesso;
- instalação local concluída;
- 5 cold starts executados;
- pior `TotalTime`: 469 ms;
- meta de 2s cumprida com ampla margem no dispositivo físico disponível.

Ressalva: o dispositivo `SM_S948B` não representa um entry-level. A repetição em aparelho/emulador entry-level permanece recomendada como checklist de QA pré-release, não como bloqueio de código da Fase 1.
