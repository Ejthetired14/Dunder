package com.agoria.app.core.llm

import com.agoria.app.core.ModelSpec
import com.agoria.app.core.ProviderSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LlmClientTest {

    // -------------------------------------------------------- shouldTryNextModel

    @Test fun shouldTryNextModel_retriesOn429() {
        assertTrue(shouldTryNextModel(429))
    }

    @Test fun shouldTryNextModel_retriesOn402() {
        assertTrue(shouldTryNextModel(402))
    }

    @Test fun shouldTryNextModel_retriesOn400() {
        assertTrue(shouldTryNextModel(400))
    }

    @Test fun shouldTryNextModel_retriesOn404() {
        assertTrue(shouldTryNextModel(404))
    }

    @Test fun shouldTryNextModel_retriesOn422() {
        assertTrue(shouldTryNextModel(422))
    }

    @Test fun shouldTryNextModel_stopsOn401() {
        assertFalse(shouldTryNextModel(401))
    }

    @Test fun shouldTryNextModel_stopsOn403() {
        assertFalse(shouldTryNextModel(403))
    }

    @Test fun shouldTryNextModel_stopsOn500() {
        assertFalse(shouldTryNextModel(500))
    }

    @Test fun shouldTryNextModel_stopsOnNull() {
        assertFalse(shouldTryNextModel(null))
    }

    @Test fun shouldTryNextModel_stopsOnUnknownCode() {
        assertFalse(shouldTryNextModel(418))
    }

    // -------------------------------------------------------- describeFailure

    @Test fun describeFailure_returnsNoProvidersCalledWhenEmpty() {
        assertEquals("No providers were called.", describeFailure(emptyList()))
    }

    @Test fun describeFailure_returnsNoProviderSucceededWhenAllOk() {
        val attempts = listOf(
            ProviderAttempt("kilo", "Kilo Code Gateway", "kilo-auto/free", true, null, 120, 200),
        )
        assertEquals("No provider succeeded.", describeFailure(attempts))
    }

    @Test fun describeFailure_mixedAttempts_returnsOnlyFailureMessages() {
        val attempts = listOf(
            ProviderAttempt("kilo", "Kilo Code Gateway", "kilo-auto/free", true, null, 120, 200),
            ProviderAttempt("groq", "Groq", "openai/gpt-oss-120b", false, "Missing API key", 0, null),
            ProviderAttempt("openrouter", "OpenRouter", "openrouter/free", false, "HTTP 429: rate limited", 0, 429),
        )
        val result = describeFailure(attempts)
        assertTrue(result.contains("Missing API key"))
        assertTrue(result.contains("HTTP 429: rate limited"))
        // successful attempt is not included
        assertFalse(result.contains("kilo"))
    }

    @Test fun describeFailure_deduplicatesMessages() {
        val attempts = listOf(
            ProviderAttempt("kilo", "Kilo Code Gateway", "kilo-auto/free", false, "Missing API key", 0, null),
            ProviderAttempt("groq", "Groq", "openai/gpt-oss-120b", false, "Missing API key", 0, null),
            ProviderAttempt("openrouter", "OpenRouter", "openrouter/free", false, "Missing API key", 0, null),
        )
        val result = describeFailure(attempts)
        assertEquals(1, result.split("Missing API key").size - 1)
    }

    @Test fun describeFailure_truncatesUnder800Chars() {
        val longError = "x".repeat(2000)
        val attempts = listOf(
            ProviderAttempt("kilo", "Kilo Code Gateway", "kilo-auto/free", false, longError, 0, null),
        )
        val result = describeFailure(attempts)
        assertTrue("result length was ${result.length}", result.length <= 800)
    }

    // -------------------------------------------------------- parseRetryAfterMillis

    @Test fun parseRetryAfterMillis_parsesSeconds() {
        assertEquals(2_000L, parseRetryAfterMillis("2"))
        assertEquals(0L, parseRetryAfterMillis(" 0 "))
    }

    @Test fun parseRetryAfterMillis_returnsNullWhenMissingOrInvalid() {
        assertEquals(null, parseRetryAfterMillis(null))
        assertEquals(null, parseRetryAfterMillis(""))
        assertEquals(null, parseRetryAfterMillis("soon"))
        assertEquals(null, parseRetryAfterMillis("-5"))
    }

    @Test fun parseRetryAfterMillis_capsLongDelayAt60Seconds() {
        assertEquals(60_000L, parseRetryAfterMillis("3600"))
    }

    // -------------------------------------------------------- buildModelFallbacks

    private val testSpec = ProviderSpec(
        id = "test",
        name = "Test Provider",
        baseUrl = "https://example.test/v1",
        keyRequired = false,
        keyLabel = "",
        keyHint = "",
        docsUrl = "",
        freeNote = "",
        models = listOf(ModelSpec("m1"), ModelSpec("m2")),
        defaultModel = "m1",
    )

    @Test fun buildModelFallbacks_startsWithConfiguredModelThenCatalogOrder() {
        assertEquals(
            listOf("m2", "m1"),
            buildModelFallbacks(testSpec, "m2"),
        )
    }

    @Test fun buildModelFallbacks_doesNotDuplicateConfiguredModel() {
        assertEquals(
            listOf("m1", "m2"),
            buildModelFallbacks(testSpec, "m1"),
        )
    }

    @Test fun buildModelFallbacks_includesDefaultWhenNotInModels() {
        val spec = testSpec.copy(models = listOf(ModelSpec("m2")), defaultModel = "default-model")
        assertEquals(
            listOf("custom", "m2", "default-model"),
            buildModelFallbacks(spec, "custom"),
        )
    }

    @Test fun buildModelFallbacks_usesCatalogWhenConfiguredModelBlank() {
        assertEquals(listOf("m1", "m2"), buildModelFallbacks(testSpec, ""))
    }

    @Test fun describeFailure_noKeyMaterialAdded() {
        val attempts = listOf(
            ProviderAttempt("groq", "Groq", "openai/gpt-oss-120b", false, "HTTP 401: unauthorized", 0, 401),
            ProviderAttempt("gemini", "Google Gemini", "gemini-2.5-flash", false, "HTTP 403: forbidden", 0, 403),
        )
        val result = describeFailure(attempts)
        // describeFailure must not introduce any key-like material of its own.
        assertFalse(result.contains("sk-"))
        assertFalse(result.contains("AIza"))
        assertFalse(result.contains("Bearer"))
    }
}
