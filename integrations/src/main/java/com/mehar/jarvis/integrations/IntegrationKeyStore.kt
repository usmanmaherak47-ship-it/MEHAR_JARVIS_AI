package com.mehar.jarvis.integrations

import com.mehar.jarvis.core.security.SecureKeyStore

/**
 * Google API key format validation. Keys are trimmed and validated before storage so malformed
 * values fail early with a clear message. The value itself is never logged or included in errors.
 *
 * Google AI Studio has issued new "authorization" keys starting with `AQ.` by default for all
 * keys created since 28 May 2026. Older standard keys start with `AIza`. Google's documentation
 * says not to rely on the prefix alone, so Gemini accepts both forms and only applies basic
 * sanity checks (length, no whitespace, URL-safe characters).
 */
object ApiKeyFormat {
    private val ALLOWED_KEY_CHARS = Regex("^[A-Za-z0-9._~+/=-]{20,512}$")

    fun normalizeAndValidate(
        rawInput: String,
        label: String,
        allowAiStudioAuthKey: Boolean = false
    ): Result<String> {
        val clean = rawInput.trim()
        if (clean.isEmpty()) {
            return Result.failure(IllegalArgumentException("$label is required."))
        }
        if (clean.any { it.isWhitespace() }) {
            return Result.failure(IllegalArgumentException("$label must not contain spaces or line breaks."))
        }
        if (!ALLOWED_KEY_CHARS.matches(clean)) {
            return Result.failure(
                IllegalArgumentException(
                    "$label looks incomplete or invalid. Copy the full key again from Google AI Studio and paste it."
                )
            )
        }
        val isStandardKey = clean.startsWith("AIza")
        val isAiStudioAuthKey = clean.startsWith("AQ.")
        if (!isStandardKey && !(allowAiStudioAuthKey && isAiStudioAuthKey)) {
            val expected = if (allowAiStudioAuthKey) "AIza… or AQ.…" else "AIza…"
            return Result.failure(
                IllegalArgumentException("$label must be a Google API key beginning with $expected")
            )
        }
        return Result.success(clean)
    }
}

/**
 * Encrypted store for integration credentials backed by [SecureKeyStore]. Never falls back to
 * plaintext preferences and never logs credential values.
 */
class IntegrationKeyStore(private val store: SecureKeyStore) {

    fun getGeminiApiKey(): String? = read(KEY_GEMINI_API_KEY)?.takeIf { it.isNotBlank() }

    fun hasGeminiApiKey(): Boolean = getGeminiApiKey() != null

    fun saveGeminiApiKey(rawInput: String): Result<Unit> =
        save(KEY_GEMINI_API_KEY, rawInput, "Gemini API key", allowAiStudioAuthKey = true)

    fun clearGeminiApiKey(): Boolean = clear(KEY_GEMINI_API_KEY)

    fun getYouTubeApiKey(): String? = read(KEY_YOUTUBE_API_KEY)?.takeIf { it.isNotBlank() }

    fun hasYouTubeApiKey(): Boolean = getYouTubeApiKey() != null

    fun saveYouTubeApiKey(rawInput: String): Result<Unit> =
        save(KEY_YOUTUBE_API_KEY, rawInput, "YouTube API key")

    fun clearYouTubeApiKey(): Boolean = clear(KEY_YOUTUBE_API_KEY)

    private fun save(
        key: String,
        rawInput: String,
        label: String,
        allowAiStudioAuthKey: Boolean = false
    ): Result<Unit> {
        val normalized = ApiKeyFormat.normalizeAndValidate(rawInput, label, allowAiStudioAuthKey)
            .getOrElse { return Result.failure(it) }
        val written = runCatching { store.putString(key, normalized) }.getOrDefault(false)
        if (!written || read(key) != normalized) {
            return Result.failure(IllegalStateException("Secure storage unavailable. $label was not saved."))
        }
        return Result.success(Unit)
    }

    private fun clear(key: String): Boolean {
        runCatching { store.remove(key) }
        return read(key) == null
    }

    private fun read(key: String): String? = runCatching { store.getString(key) }.getOrNull()

    companion object {
        const val KEY_GEMINI_API_KEY = "integration_gemini_api_key_v1"
        const val KEY_YOUTUBE_API_KEY = "integration_youtube_api_key_v1"
    }
}
