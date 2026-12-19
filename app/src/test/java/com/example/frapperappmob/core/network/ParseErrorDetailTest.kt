package com.example.frapperappmob.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ParseErrorDetailTest {
    @Test
    fun stringDetail() {
        assertEquals("Invalid credentials", parseErrorDetail("""{"detail":"Invalid credentials"}"""))
    }

    @Test
    fun listDetailTakesFirstMessage() {
        val body = """{"detail":[{"loc":["body"],"msg":"target_mask length must match"},{"msg":"second"}]}"""
        assertEquals("target_mask length must match", parseErrorDetail(body))
    }

    @Test
    fun missingOrInvalid() {
        assertNull(parseErrorDetail(null))
        assertNull(parseErrorDetail("<html>Bad gateway</html>"))
        assertNull(parseErrorDetail("""{"error":"x"}"""))
        assertNull(parseErrorDetail("""{"detail":[]}"""))
    }
}
