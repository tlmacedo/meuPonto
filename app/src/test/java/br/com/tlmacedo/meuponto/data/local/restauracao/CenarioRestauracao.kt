package br.com.tlmacedo.meuponto.data.local.restauracao

import java.io.File
import java.nio.file.Files
import java.nio.file.LinkOption
import java.security.MessageDigest

internal fun sha256De(arquivo: File): String =
    MessageDigest.getInstance("SHA-256").digest(arquivo.readBytes()).joinToString("") { "%02x".format(it) }

/** Caminho relativo → SHA-256 do arquivo, ou "pasta". As pastas entram para uma pasta vazia movida não passar despercebida. */
internal fun retratoDe(raiz: File): Map<String, String> =
    raiz.walkTopDown().onEnter { !Files.isSymbolicLink(it.toPath()) }.filter { it != raiz }.associate {
        it.relativeTo(raiz).path to when {
            Files.isSymbolicLink(it.toPath()) -> "link"
            Files.isDirectory(it.toPath(), LinkOption.NOFOLLOW_LINKS) -> "pasta"
            else -> sha256De(it)
        }
    }.toSortedMap()
