package secrets

import java.io.File

private val dotenv: Map<String, String> by lazy {
    val file = File(".env")
    if (!file.exists()) emptyMap()
    else file.readLines().mapNotNull { line ->
        val trimmed = line.trim()
        if (trimmed.isEmpty() || trimmed.startsWith("#")) {
            null
        } else {
            trimmed.substringBefore('=').trim() to trimmed.substringAfter('=', "").trim()
        }
    }.toMap()
}

fun secret(name: String): String =
    System.getenv(name)?.takeIf { it.isNotBlank() } ?: dotenv[name].orEmpty()