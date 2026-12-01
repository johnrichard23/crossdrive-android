package com.crossdrivemissions.crossdrive.models

import java.net.URLEncoder
import java.nio.charset.StandardCharsets

data class EventLocation(
    val name: String,
    val area: String?,
    val latitude: Double,
    val longitude: Double,
) {
    val caption: String
        get() =
            listOfNotNull(name, area)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .joinToString(", ")

    val geoUri: String
        get() {
            val encodedName =
                URLEncoder.encode(name, StandardCharsets.UTF_8.name()).replace("+", "%20")
            return "geo:$latitude,$longitude?q=$latitude,$longitude($encodedName)"
        }
}
