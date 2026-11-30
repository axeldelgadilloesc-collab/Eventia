package com.example.eventia

import com.example.eventia.ui.components.buildDirectionsUriString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas unitarias para la lógica pura de construcción de URI de indicaciones.
 *
 * Se prueba [buildDirectionsUriString] directamente porque es una función pura
 * (sin dependencias de Android), ejecutable en la JVM sin emulador ni Robolectric.
 * El comportamiento de [openDirections] (startActivity, Intent) queda cubierto
 * por las pruebas de instrumentación o por prueba manual en el emulador.
 */
class DirectionsHelperTest {

    @Test
    fun `returns null when lat lng and address are all null`() {
        val result = buildDirectionsUriString(
            lat = null, lng = null,
            name = "Lugar sin datos", address = null
        )
        assertNull(result)
    }

    @Test
    fun `returns null when lat lng are null and address is blank`() {
        val result = buildDirectionsUriString(
            lat = null, lng = null,
            name = "Lugar sin datos", address = "   "
        )
        assertNull(result)
    }

    @Test
    fun `returns geo uri with coords when lat lng are valid`() {
        val result = buildDirectionsUriString(
            lat = -17.3935, lng = -66.1571,
            name = "Teatro Municipal", address = "Av. Heroínas 123"
        )
        assertNotNull(result)
        // Debe usar las coordenadas reales, no geo:0,0
        assertTrue(
            "URI esperada con coordenadas reales, obtenida: $result",
            result!!.startsWith("geo:-17.3935,-66.1571")
        )
        // Debe incluir la etiqueta del nombre
        assertTrue(
            "URI debe incluir el nombre codificado, obtenida: $result",
            result.contains("Teatro")
        )
    }

    @Test
    fun `returns geo 0 0 q uri when coords are null but address exists`() {
        val result = buildDirectionsUriString(
            lat = null, lng = null,
            name = "Cancha Barrial", address = "Av. América 456"
        )
        assertNotNull(result)
        assertTrue(
            "URI esperada con dirección, obtenida: $result",
            result!!.startsWith("geo:0,0?q=")
        )
        // La dirección debe estar codificada en la URI
        assertTrue(
            "URI debe contener parte de la dirección, obtenida: $result",
            result.contains("456") || result.contains("Am")
        )
    }

    @Test
    fun `returns geo 0 0 q uri when coords are zero zero (invalid)`() {
        val result = buildDirectionsUriString(
            lat = 0.0, lng = 0.0,
            name = "Lugar en mar", address = "Dirección alternativa"
        )
        assertNotNull(result)
        // 0.0, 0.0 no son coordenadas válidas → debe caer al fallback con dirección
        assertTrue(
            "URI esperada con fallback de dirección, obtenida: $result",
            result!!.startsWith("geo:0,0?q=")
        )
    }

    @Test
    fun `returns geo uri with Destino label when name is blank`() {
        val result = buildDirectionsUriString(
            lat = -17.3935, lng = -66.1571,
            name = "   ", address = null
        )
        assertNotNull(result)
        assertTrue(
            "URI debe contener etiqueta 'Destino', obtenida: $result",
            result!!.contains("Destino")
        )
    }

    @Test
    fun `returns null when coords are out of range and address is null`() {
        val result = buildDirectionsUriString(
            lat = 95.0, lng = -66.1571,
            name = "Lugar inválido", address = null
        )
        // Coordenadas fuera de rango no son válidas y no hay dirección fallback
        assertNull(result)
    }
}

