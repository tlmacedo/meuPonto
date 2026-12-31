#!/usr/bin/env bash
# Roda as medições da C-122. Uso: ./rodar.sh <serial> [etapa...]
# Etapas: disco partida banco reinicio dados troca troca-fria preparo portao limpar. Sem etapa, roda todas menos troca-fria.
source "$(dirname "${BASH_SOURCE[0]}")/comum.sh"
shift
ETAPAS="${*:-disco partida banco reinicio dados troca preparo portao limpar}"

instalar() {
  a install -r "$AQUI/app/build/outputs/apk/debug/app-debug.apk" >/dev/null
  a shell pm grant $PKG android.permission.POST_NOTIFICATIONS 2>/dev/null
}

pid() { a shell pidof $PKG | tr -d '\r'; }

# Espera o processo sair. Nunca usa force-stop: ele cancela tarefas e alarmes.
esperar_sair() { for _ in $(seq 30); do [ -z "$(pid)" ] && return 0; sleep 0.5; done; echo "ERRO: processo não saiu" >&2; return 1; }

# Mata em segundo plano, como o sistema faria.
matar() { a shell input keyevent HOME; sleep 2; a shell am kill $PKG; esperar_sair; }

medir_e_sair() { medir "$@" --ez sair true; esperar_sair; }

contar() { resultado | grep -c "\"medicao\":\"$1\""; }

# esperar_linhas <medicao> <total> <limite_s>
esperar_linhas() {
  for _ in $(seq "$3"); do [ "$(contar "$1")" -ge "$2" ] && return 0; sleep 1; done
  echo "ERRO: esperava $2 linhas de $1, há $(contar "$1")" >&2; return 1
}

etapa_disco() { for m in m1 m2 m3; do medir $m; done; }

etapa_partida() {
  a shell am force-stop $PKG
  for _ in 1 2 3; do medir_e_sair m6 60; done
}

etapa_banco() { medir m10; medir s15; }

etapa_reinicio() {
  a shell am force-stop $PKG
  for forma in startActivity+exit startActivity+kill alarme+exit; do
    local antes; antes=$(contar M5)
    a logcat -b all -c
    a shell am start -n $PKG/.TelaMedicao --es medicao m5 --es forma "$forma" --ei voltas 20 >/dev/null
    if ! esperar_linhas M5 $((antes + 20)) 90; then
      a logcat -d | grep -iE 'background activity|BAL_|Abort.*background' | tail -5
    fi
    echo "$forma: $(( $(contar M5) - antes )) de 20 voltas reabriram sozinhas"
    a logcat -b events -d | grep -E "am_proc_(start|died)|am_kill" | grep $PKG > "$AQUI/coleta/m5-eventos-$forma.txt"
    a shell am force-stop $PKG
    a shell run-as $PKG rm -f no_backup/medicao/m5
  done
}

etapa_dados() { a shell am force-stop $PKG; medir_e_sair m4-gerar 600 --ei arquivos "${ARQUIVOS:-2000}" --ei kb "${KB:-200}"; }

# troca <versão do banco que entra>: repõe o pacote, encerra e abre de novo, medindo dentro de attachBaseContext.
troca() {
  local antes; antes=$(contar M4)
  medir_e_sair m4-repor 200 --ei versao "$1" || return 1
  if [ "${2:-}" = fria ]; then
    a reboot; sleep 5; a wait-for-device
    until [ "$(a shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ]; do sleep 2; done
    sleep 25
    a shell input keyevent 82
  fi
  a shell am start -W -n $PKG/.TelaMedicao | grep -E 'TotalTime|LaunchState' | tr -d '\r' | paste -sd' ' -
  esperar_linhas M4 $((antes + 1)) 60
  sleep 1
}
etapa_troca() { for v in 2 1; do for _ in 1 2 3 4 5; do troca $v; done; done; }
etapa_troca-fria() { for v in 2 1; do for _ in ${RODADAS:-1 2 3 4 5}; do troca $v fria; done; done; }

etapa_preparo() { medir m8 900; }

etapa_portao() {
  for estado in pronto aplicando; do
    a shell am force-stop $PKG
    medir m9-agendar 30
    medir fechar-portao 30 --es estado $estado
    local antes; antes=$(contar M9)
    matar
    echo "[$estado] esperando o WorkManager iniciar o processo sozinho"
    # Duas tarefas, duas respostas "retry" cada: prova a repetição.
    esperar_linhas M9 $((antes + 4)) 240
    a shell dumpsys jobscheduler $PKG | grep -E "JOB #|Required|RUNNABLE" | head -6
    medir m9-estado 30
    a shell am start -W -n $PKG/.TelaComHilt >/dev/null; sleep 2
    # Reabre o portão e mata: a próxima partida, pela tarefa, precisa executar de verdade.
    medir abrir-portao 30
    antes=$(contar M9)
    matar
    esperar_linhas M9 $((antes + 2)) 300
    medir m9-estado 30
    medir m9-cancelar 30
  done
  # Partida por alarme, com o portão fechado.
  a shell cmd notification list | head -0
  medir fechar-portao 30 --es estado aplicando
  local antes; antes=$(contar M12-alarme)
  medir_e_sair m12-alarme 30
  a shell input keyevent HOME
  esperar_linhas M12-alarme $((antes + 1)) 90
  a shell dumpsys notification --noredact | grep -E "NotificationRecord.*$PKG|android.title=.*Restaura" | head
}

etapa_limpar() { medir limpar 60; }

mkdir -p "$AQUI/coleta"
instalar
for e in $ETAPAS; do
  echo "== $e ($(date +%H:%M:%S))"
  "etapa_$e"
done
resultado > "$AQUI/coleta/resultado-$SERIAL.jsonl"
echo "Resultados em $AQUI/coleta/resultado-$SERIAL.jsonl"
