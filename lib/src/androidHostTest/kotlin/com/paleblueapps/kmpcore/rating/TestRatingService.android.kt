package com.paleblueapps.kmpcore.rating

import androidx.activity.ComponentActivity

internal actual fun TestRatingService(): BaseTestRatingService = object : BaseTestRatingService() {
    override fun bind(activity: ComponentActivity) = Unit
}
