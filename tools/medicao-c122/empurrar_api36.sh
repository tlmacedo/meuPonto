#!/bin/bash
# P18 revista, só no emulador da API 36: o JobScheduler segura trabalhos já prontos para rodar em grupo. Com os dois mínimos em 1, e um deles
# trocado a cada poucos segundos, ele reavalia a fila e solta o que está pronto. Não força trabalho nenhum: as condições continuam valendo.
# Uso: empurrar_api36.sh emulator-<porta>   (rodar em segundo plano; ao terminar, desfaz o ajuste)
case "${1:-}" in emulator-*) ;; *) echo "Só emulador." >&2; exit 1 ;; esac
A="${ANDROID_HOME:-$HOME/Library/Android/sdk}/platform-tools/adb -s $1"
desfazer() {
  for k in min_ready_cpu_only_jobs_count min_ready_non_active_jobs_count; do $A shell device_config delete jobscheduler $k; done
  exit 0
}
trap desfazer INT TERM HUP
$A shell device_config put jobscheduler min_ready_non_active_jobs_count 1
while :; do
  for v in 2 1; do $A shell device_config put jobscheduler min_ready_cpu_only_jobs_count $v; sleep 2 & wait $!; done
done
