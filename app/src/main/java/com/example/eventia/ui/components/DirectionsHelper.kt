package com.example.eventia.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.eventia.ui.screens.map.MapViewModel

/**
 * Resultado de intentar abrir indicaciones en una aplicación de mapas externa.
 */
sealed interface DirectionsResult {
    /** La aplicación de mapas se abrió correctamente. */
    data object Success : DirectionsResult

    /** No hay ninguna aplicación capaz de abrir el Intent de mapas. */
    data object NoApp : DirectionsResult

    /** No hay coordenadas válidas ni dirección disponible para construir la URI. */
    data object NoLocationAvailable : DirectionsResult
}

/**
 * Construye la cadena de URI geo: para abrir en una aplicación de mapas.
 *
 * Esta función es pura (sin dependencias de Android) y puede ser probada en JVM.
 *
 * @return Cadena URI lista para parsear, o null si no hay datos suficientes.
 */
internal fun buildDirectionsUriString(
    lat: Double?,
    lng: Double?,
    name: String?,
    address: String?
): String? = when {
    MapViewModel.hasValidCoordinates(lat, lng) -> {
        // Usamos la codificación manual para evitar depender de Uri.encode en JVM tests
        val label = if (!name.isNullOrBlank()) name.uriEncoded() else "Destino"
        "geo:$lat,$lng?q=$lat,$lng($label)"
    }
    !address.isNullOrBlank() -> {
        "geo:0,0?q=${address.uriEncoded()}"
    }
    else -> null
}

/** Codificación URL sencilla compatible con JVM puro (sin android.net.Uri). */
private fun String.uriEncoded(): String =
    java.net.URLEncoder.encode(this, "UTF-8").replace("+", "%20")

/**
 * Intenta abrir una aplicación de mapas externa con las indicaciones hacia el lugar indicado.
 *
 * Prioridad:
 * 1. Coordenadas (lat, lng) válidas → URI `geo:lat,lng?q=lat,lng(nombre)`
 * 2. Dirección de texto → URI `geo:0,0?q=dirección`
 * 3. Sin datos → [DirectionsResult.NoLocationAvailable]
 *
 * @param context Contexto de la actividad o composable.
 * @param lat Latitud del lugar (puede ser null).
 * @param lng Longitud del lugar (puede ser null).
 * @param name Nombre del lugar, usado como etiqueta en el marcador (puede ser null).
 * @param address Dirección textual del lugar, usada como respaldo (puede ser null).
 * @return [DirectionsResult] indicando el resultado de la operación.
 */
fun openDirections(
    context: Context,
    lat: Double?,
    lng: Double?,
    name: String?,
    address: String?
): DirectionsResult {
    val uriString = buildDirectionsUriString(lat, lng, name, address)
        ?: return DirectionsResult.NoLocationAvailable

    val uri = Uri.parse(uriString)

    return try {
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            // Sugerimos Google Maps, pero cualquier app de mapas puede responder
            setPackage("com.google.android.apps.maps")
        }

        // Si Google Maps no está instalado, intentar con cualquier app disponible
        val resolvedIntent = if (context.packageManager.resolveActivity(intent, 0) != null) {
            intent
        } else {
            Intent(Intent.ACTION_VIEW, uri)
        }

        context.startActivity(resolvedIntent)
        DirectionsResult.Success
    } catch (_: ActivityNotFoundException) {
        DirectionsResult.NoApp
    }
}
