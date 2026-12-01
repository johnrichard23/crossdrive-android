package com.crossdrivemissions.crossdrive.features.events

import com.crossdrivemissions.crossdrive.components.CDIcon

/**
 * Maps server role/cover icon keys into local CDIcon assets (matches iOS EventIcon.swift).
 */
object EventIcon {
    fun forKey(key: String?): CDIcon =
        when (key) {
            "kids" -> CDIcon.Bible
            "film" -> CDIcon.Video
            "logistics" -> CDIcon.MapPin
            "boat" -> CDIcon.Boat
            "meals", "cooking" -> CDIcon.Meals
            "stay" -> CDIcon.Stay
            "van" -> CDIcon.Van
            "health" -> CDIcon.Health
            else -> CDIcon.People
        }
}
