package com.example.eventia.data.remote

import com.example.eventia.data.remote.dto.ApiErrorDto
import com.google.gson.Gson
import com.google.gson.JsonElement
import retrofit2.HttpException

data class ParsedApiError(
    val httpCode: Int,
    val code: String?,
    val message: String?,
    val fieldErrors: Map<String, String>
)

object ApiErrorParser {
    private val gson = Gson()

    fun parse(exception: HttpException): ParsedApiError {
        val rawBody = try {
            exception.response()?.errorBody()?.string()
        } catch (_: Exception) {
            null
        }
        return parseRaw(httpCode = exception.code(), rawBody = rawBody)
    }

    internal fun parseRaw(httpCode: Int, rawBody: String?): ParsedApiError {
        if (rawBody.isNullOrBlank()) {
            return ParsedApiError(
                httpCode = httpCode,
                code = null,
                message = null,
                fieldErrors = emptyMap()
            )
        }

        return try {
            val dto = gson.fromJson(rawBody, ApiErrorDto::class.java)
            val mappedFields = dto?.fields?.mapValues { (_, element) ->
                extractFieldMessage(element)
            }?.filterValues { it.isNotBlank() }.orEmpty()

            ParsedApiError(
                httpCode = httpCode,
                code = dto?.code,
                message = dto?.message,
                fieldErrors = mappedFields
            )
        } catch (_: Exception) {
            ParsedApiError(
                httpCode = httpCode,
                code = null,
                message = null,
                fieldErrors = emptyMap()
            )
        }
    }

    private fun extractFieldMessage(element: JsonElement): String {
        return when {
            element.isJsonPrimitive -> element.asString
            element.isJsonArray && element.asJsonArray.size() > 0 ->
                element.asJsonArray[0].asString
            else -> ""
        }
    }
}
