package com.example.eventia

import com.example.eventia.data.remote.ApiErrorParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiErrorParserTest {

    @Test
    fun parseRaw_401_unauthenticated_returnsCorrectFields() {
        val body = """{"code":"UNAUTHENTICATED","message":"No autenticado.","fields":{}}"""
        val result = ApiErrorParser.parseRaw(401, body)
        assertEquals(401, result.httpCode)
        assertEquals("UNAUTHENTICATED", result.code)
        assertEquals("No autenticado.", result.message)
        assertTrue(result.fieldErrors.isEmpty())
    }

    @Test
    fun parseRaw_409_eventFull_returnsCorrectCode() {
        val body = """{"code":"EVENT_FULL","message":"No hay cupos disponibles.","fields":{}}"""
        val result = ApiErrorParser.parseRaw(409, body)
        assertEquals(409, result.httpCode)
        assertEquals("EVENT_FULL", result.code)
        assertEquals("No hay cupos disponibles.", result.message)
    }

    @Test
    fun parseRaw_422_validationError_withArrayField_parsesFirstMessage() {
        val body = """{"code":"VALIDATION_ERROR","message":"Datos invalidos.","fields":{"email":["El correo ya existe."],"password":"La contrasena es obligatoria."}}"""
        val result = ApiErrorParser.parseRaw(422, body)
        assertEquals("VALIDATION_ERROR", result.code)
        assertEquals("El correo ya existe.", result.fieldErrors["email"])
        assertEquals("La contrasena es obligatoria.", result.fieldErrors["password"])
    }

    @Test
    fun parseRaw_422_validationError_withStringField_parsesString() {
        val body = """{"code":"VALIDATION_ERROR","message":"Error.","fields":{"name":"El nombre es requerido."}}"""
        val result = ApiErrorParser.parseRaw(422, body)
        assertEquals("El nombre es requerido.", result.fieldErrors["name"])
    }

    @Test
    fun parseRaw_500_nullBody_returnsEmptyError() {
        val result = ApiErrorParser.parseRaw(500, null)
        assertEquals(500, result.httpCode)
        assertNull(result.code)
        assertNull(result.message)
        assertTrue(result.fieldErrors.isEmpty())
    }

    @Test
    fun parseRaw_500_emptyBody_returnsEmptyError() {
        val result = ApiErrorParser.parseRaw(500, "")
        assertEquals(500, result.httpCode)
        assertNull(result.code)
        assertNull(result.message)
    }

    @Test
    fun parseRaw_invalidJson_returnsEmptyError() {
        val result = ApiErrorParser.parseRaw(400, "not-json-at-all")
        assertEquals(400, result.httpCode)
        assertNull(result.code)
        assertNull(result.message)
        assertTrue(result.fieldErrors.isEmpty())
    }
}