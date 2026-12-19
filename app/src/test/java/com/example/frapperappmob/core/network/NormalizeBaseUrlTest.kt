package com.example.frapperappmob.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NormalizeBaseUrlTest {
    @Test
    fun trimsAndDropsTrailingSlashes() {
        assertEquals("https://frapper.example.com", normalizeBaseUrl("  https://frapper.example.com//  "))
    }

    @Test
    fun keepsPathAndPort() {
        assertEquals("https://host:8443/frapper", normalizeBaseUrl("https://host:8443/frapper/"))
    }

    @Test
    fun lowercasesScheme() {
        assertEquals("https://host", normalizeBaseUrl("HTTPS://host"))
    }

    @Test
    fun rejectsHttpAndGarbage() {
        assertNull(normalizeBaseUrl("http://frapper.example.com"))
        assertNull(normalizeBaseUrl("frapper.example.com"))
        assertNull(normalizeBaseUrl("https://"))
        assertNull(normalizeBaseUrl(""))
        assertNull(normalizeBaseUrl("https://host/?a=1"))
    }
}
