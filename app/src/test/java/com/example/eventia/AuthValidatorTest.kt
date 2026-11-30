package com.example.eventia

import com.example.eventia.domain.validation.AuthValidator
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AuthValidatorTest {

    // ---- validateName ----

    @Test
    fun validateName_valid_returnsNull() {
        assertNull(AuthValidator.validateName("Juan Perez"))
    }

    @Test
    fun validateName_empty_returnsError() {
        assertNotNull(AuthValidator.validateName(""))
    }

    @Test
    fun validateName_onlySpaces_returnsError() {
        assertNotNull(AuthValidator.validateName("   "))
    }

    // ---- validateEmail ----

    @Test
    fun validateEmail_valid_returnsNull() {
        assertNull(AuthValidator.validateEmail("user@example.com"))
    }

    @Test
    fun validateEmail_empty_returnsError() {
        assertNotNull(AuthValidator.validateEmail(""))
    }

    @Test
    fun validateEmail_missingAt_returnsError() {
        assertNotNull(AuthValidator.validateEmail("userexample.com"))
    }

    @Test
    fun validateEmail_missingDomain_returnsError() {
        assertNotNull(AuthValidator.validateEmail("user@"))
    }

    @Test
    fun validateEmail_shortTld_returnsError() {
        assertNotNull(AuthValidator.validateEmail("user@domain.c"))
    }

    // ---- validatePassword ----

    @Test
    fun validatePassword_valid_returnsNull() {
        assertNull(AuthValidator.validatePassword("password123"))
    }

    @Test
    fun validatePassword_exactly8_returnsNull() {
        assertNull(AuthValidator.validatePassword("12345678"))
    }

    @Test
    fun validatePassword_empty_returnsError() {
        assertNotNull(AuthValidator.validatePassword(""))
    }

    @Test
    fun validatePassword_tooShort_returnsError() {
        assertNotNull(AuthValidator.validatePassword("1234567"))
    }
}