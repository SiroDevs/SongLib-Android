package com.songlib.core.common.utils

// Validates sign-in email addresses before they are sent to the server.
object EmailValidator {
    private val emailPattern = Regex(
        "^[A-Za-z0-9.!#\$%&'*+/=?^_`{|}~-]+@" +
            "[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?" +
            "(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)+$",
    )
    private val reservedDomains = setOf("example.com", "example.net", "example.org")
    private val reservedTopLevelDomains = setOf("example", "invalid", "localhost", "test")

    fun isValid(email: String): Boolean {
        val normalizedEmail = email.trim()
        val emailParts = normalizedEmail.split('@')
        if (normalizedEmail.length !in 3..254 || emailParts.size != 2) return false

        val localPart = emailParts.first()
        val domain = emailParts.last().lowercase()
        if (localPart.length !in 1..64 || localPart.startsWith('.') || localPart.endsWith('.')) {
            return false
        }
        if (localPart.contains("..") || !emailPattern.matches(normalizedEmail)) return false

        val topLevelDomain = domain.substringAfterLast('.')
        return domain !in reservedDomains && topLevelDomain !in reservedTopLevelDomains
    }
}
