package com.paleblueapps.kmpcore.rating

import com.paleblueapps.kmpcore.preferencesmanager.BasePreferencesManager
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class)
class RatingServiceTest {

    @Test
    fun `snooze shorter than a day is honoured`() = runTest {
        val service = TestRatingService()
        service.configure(
            ratingDialogConfig = DialogConfig.RATE_US,
            feedbackDialogConfig = DialogConfig.FEEDBACK,
            snoozeDuration = 12.hours,
            minActionsNeededForAskingReview = 0,
        )

        service.startRatingFlow { }
        service.startRatingFlow { }

        assertEquals(
            listOf(DialogConfig.RATE_US.title, DialogConfig.FEEDBACK.title),
            service.shownDialogTitles,
        )
    }

    @Test
    fun `prompt is shown again once the snooze has elapsed`() = runTest {
        val service = TestRatingService()
        service.configure(
            ratingDialogConfig = DialogConfig.RATE_US,
            feedbackDialogConfig = DialogConfig.FEEDBACK,
            snoozeDuration = 1.days,
            minActionsNeededForAskingReview = 0,
        )
        service.preferences.putLong(
            key = "last_prompt_for_review_millis",
            value = (Clock.System.now() - 2.days).toEpochMilliseconds(),
        )

        service.startRatingFlow { }

        assertEquals(
            listOf(DialogConfig.RATE_US.title, DialogConfig.FEEDBACK.title),
            service.shownDialogTitles,
        )
    }

    @Test
    fun `prompt waits for the configured number of actions`() = runTest {
        val service = TestRatingService()
        service.configure(
            ratingDialogConfig = DialogConfig.RATE_US,
            feedbackDialogConfig = DialogConfig.FEEDBACK,
            snoozeDuration = 180.days,
            minActionsNeededForAskingReview = 3,
        )

        repeat(2) { service.logUserAction() }
        service.startRatingFlow { }
        assertEquals(emptyList(), service.shownDialogTitles)

        service.logUserAction()
        service.startRatingFlow { }
        assertEquals(DialogConfig.RATE_US.title, service.shownDialogTitles.first())
    }
}

/** Per platform, because Android's [RatingService] has an extra member to implement. */
internal expect fun TestRatingService(): BaseTestRatingService

internal abstract class BaseTestRatingService : RealRatingService() {

    val preferences = InMemoryPreferences()
    val shownDialogTitles = mutableListOf<String>()

    override val preferencesManager: BasePreferencesManager get() = preferences

    override suspend fun showDialog(config: DialogConfig): DialogResult {
        shownDialogTitles += config.title
        return DialogResult.Negative
    }
}

internal class InMemoryPreferences : BasePreferencesManager {

    private val values = mutableMapOf<String, Any>()

    override suspend fun getBoolean(key: String) = values[key] as Boolean?
    override suspend fun putBoolean(key: String, value: Boolean) { values[key] = value }
    override suspend fun removeBoolean(key: String) { values.remove(key) }

    override suspend fun getInt(key: String) = values[key] as Int?
    override suspend fun putInt(key: String, value: Int) { values[key] = value }
    override suspend fun removeInt(key: String) { values.remove(key) }

    override suspend fun getString(key: String) = values[key] as String?
    override suspend fun putString(key: String, value: String) { values[key] = value }
    override suspend fun removeString(key: String) { values.remove(key) }

    override suspend fun getLong(key: String) = values[key] as Long?
    override suspend fun putLong(key: String, value: Long) { values[key] = value }
    override suspend fun removeLong(key: String) { values.remove(key) }

    override suspend fun getFloat(key: String) = values[key] as Float?
    override suspend fun putFloat(key: String, value: Float) { values[key] = value }
    override suspend fun removeFloat(key: String) { values.remove(key) }

    override suspend fun getDouble(key: String) = values[key] as Double?
    override suspend fun putDouble(key: String, value: Double) { values[key] = value }
    override suspend fun removeDouble(key: String) { values.remove(key) }

    override suspend fun <T> putObject(serializer: SerializationStrategy<T>, key: String, value: T) {
        values[key] = Json.encodeToString(serializer, value)
    }

    override suspend fun <T> getObject(deserializer: DeserializationStrategy<T>, key: String): T? =
        (values[key] as String?)?.let { Json.decodeFromString(deserializer, it) }

    override suspend fun removeObject(key: String) { values.remove(key) }

    override suspend fun clear() { values.clear() }
}
