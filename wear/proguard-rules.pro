# Regras ProGuard/R8 do módulo Wear OS.
#
# Minificação está desativada em release (isMinifyEnabled = false), então
# este arquivo hoje não remove nada — existe só porque
# `wear/build.gradle.kts` já referencia "proguard-rules.pro" em
# `buildTypes.release`, e o arquivo precisa existir para o build resolver
# esse caminho sem erro.
