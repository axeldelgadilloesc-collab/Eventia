package com.example.eventia.domain.validation

object AuthValidator {

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    const val MIN_PASSWORD_LENGTH = 8

    fun validateName(name: String): String? {
        return if (name.trim().isEmpty()) {
            "Ingresa tu nombre."
        } else {
            null
        }
    }

    fun validateEmail(email: String): String? {
        val trimmed = email.trim()
        return when {
            trimmed.isEmpty() -> "Ingresa tu correo electronico."
            !EMAIL_REGEX.matches(trimmed) -> "Ingresa un correo electronico valido."
            else -> null
        }
    }

    fun validatePassword(password: String): String? {
        return when {
            password.isEmpty() -> "Ingresa tu contrasena."
            password.length < MIN_PASSWORD_LENGTH ->
                "La contrasena debe tener al menos $MIN_PASSWORD_LENGTH caracteres."
            else -> null
        }
    }
}