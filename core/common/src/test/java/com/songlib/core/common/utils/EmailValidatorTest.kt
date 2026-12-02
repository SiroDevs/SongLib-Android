package com.songlib.core.common.utils

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmailValidatorTest {
    @Test
    fun acceptsDeliverableLookingEmail() {
        assertTrue(EmailValidator.isValid("member+choir@songlib.app"))
    }

    @Test
    fun rejectsMalformedAndPlaceholderEmails() {
        listOf(
            "",
            "songlib.app",
            "member@",
            ".member@songlib.app",
            "member..name@songlib.app",
            "test@example.com",
            "member@example.org",
            "member@songlib.test",
        ).forEach { email ->
            assertFalse(EmailValidator.isValid(email))
        }
    }
}
