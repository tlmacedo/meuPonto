#!/usr/bin/env bash

# -------------------------------------------------
# build_and_run.sh - Builda, roda testes e abre o app
# -------------------------------------------------
set -euo pipefail

# Entra na pasta raiz do projeto para garantir que o ./gradlew seja encontrado
PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$PROJECT_ROOT"

echo "⏳ Limpando, rodando testes unitários e instalando o app (Debug)..."
./gradlew clean :app:testDebugUnitTest :app:installDebug

echo "🚀 Iniciando o aplicativo no dispositivo / emulador..."
# O applicationId no debug tem o sufixo .debug
adb shell am start -n "br.com.tlmacedo.meuponto.debug/br.com.tlmacedo.meuponto.presentation.MainActivity" -a android.intent.action.MAIN -c android.intent.category.LAUNCHER

echo "✅ Concluído!"
