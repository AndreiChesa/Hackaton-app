package com.example.wellness_phone.data

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SettingsRepositoryTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: SettingsRepository
    private var installIdsMade = 0

    @Before
    fun setUp() {
        database = inMemoryDatabase()
        repository = SettingsRepository(database.settingsDao(), TEST_CLOCK) { "install-${++installIdsMade}" }
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun firstReadCreatesDefaultsWithOneInstallId() = runBlocking {
        val settings = repository.settings()

        assertEquals(SettingsEntity(installId = "install-1"), settings)
    }

    @Test
    fun headsUpIsOffUntilTheUserTurnsItOn() = runBlocking {
        assertFalse(repository.settings().headsUpEnabled)

        repository.updateSettings { it.copy(headsUpEnabled = true) }

        assertTrue(repository.settings().headsUpEnabled)
    }

    @Test
    fun installIdStaysTheSameAcrossReadsUpdatesAndFlow() = runBlocking {
        val first = repository.settings().installId
        repository.updateSettings { it.copy(installId = "changed", windDownTime = "22:30") }

        assertEquals(first, repository.settings().installId)
        assertEquals(first, repository.observeSettings().first().installId)
    }

    @Test
    fun observeSettingsBeforeAnyReadEmitsThePersistedInstallId() = runBlocking {
        val observed = repository.observeSettings().first().installId

        assertEquals(observed, repository.settings().installId)
    }

    @Test
    fun updatesKeepEarlierChanges() = runBlocking {
        repository.updateSettings { it.copy(windDownTime = "22:30") }
        repository.updateSettings { it.copy(windDownEnabled = false) }

        val settings = repository.settings()

        assertEquals("22:30", settings.windDownTime)
        assertFalse(settings.windDownEnabled)
    }

    @Test
    fun observeSettingsEmitsAgainAfterAnUpdate() = runBlocking {
        val windDownTimes = Channel<String?>(Channel.UNLIMITED)
        val collector = launch { repository.observeSettings().collect { windDownTimes.send(it.windDownTime) } }
        assertNull(withTimeout(TIMEOUT_MILLIS) { windDownTimes.receive() })

        repository.updateSettings { it.copy(windDownTime = "22:30") }

        withTimeout(TIMEOUT_MILLIS) {
            while (windDownTimes.receive() != "22:30") continue
        }
        collector.cancel()
    }

    @Test
    fun bestStreakOnlyGoesUp() = runBlocking {
        repository.raiseBestStreakWeeks(4)
        repository.raiseBestStreakWeeks(2)
        assertEquals(4, repository.settings().bestStreakWeeks)

        repository.updateSettings { it.copy(bestStreakWeeks = 1) }
        assertEquals(4, repository.settings().bestStreakWeeks)

        repository.raiseBestStreakWeeks(5)
        assertEquals(5, repository.settings().bestStreakWeeks)
    }

    @Test
    fun setTaggedAppsReplacesThePreviousSet() = runBlocking {
        repository.setTaggedApps(listOf(TaggedAppEntity("app.a", "A"), TaggedAppEntity("app.b", "B")))
        repository.setTaggedApps(listOf(TaggedAppEntity("app.c", "C")))

        assertEquals(listOf("app.c"), repository.observeTaggedApps().first().map { it.packageName })
    }

    @Test
    fun addInterestTwiceKeepsOneRow() = runBlocking {
        val first = repository.addInterest("sport")
        val second = repository.addInterest("sport")

        assertEquals(first, second)
        assertEquals(listOf("sport"), repository.observeInterests().first().map { it.name })
    }

    @Test
    fun interestCanBeDisabled() = runBlocking {
        val id = repository.addInterest("lectură")

        repository.setInterestEnabled(id, enabled = false)

        assertFalse(repository.observeInterests().first().single().enabled)
    }

    @Test
    fun proposeDoesNotChangeTheBudget() = runBlocking {
        repository.updateSettings { it.copy(dailyBudgetMinutes = 90) }

        val id = repository.proposeBudgetChange(80)

        assertEquals(90, repository.settings().dailyBudgetMinutes)
        val pending = repository.observePendingBudgetChange().first()
        assertEquals(id, pending?.id)
        assertEquals(90, pending?.previousMinutes)
        assertEquals(TEST_NOW.toEpochMilli(), pending?.proposedAtMillis)
    }

    @Test
    fun acceptSetsTheBudgetAndClosesTheProposal() = runBlocking {
        repository.updateSettings { it.copy(dailyBudgetMinutes = 90) }
        val id = repository.proposeBudgetChange(80)

        repository.acceptBudgetChange(id)

        assertEquals(80, repository.settings().dailyBudgetMinutes)
        val latest = repository.observeLatestBudgetChange().first()
        assertEquals(BudgetChangeStatus.ACCEPTED, latest?.status)
        assertEquals(TEST_NOW.toEpochMilli(), latest?.decidedAtMillis)
        assertNull(repository.observePendingBudgetChange().first())
    }

    @Test
    fun declineKeepsTheBudget() = runBlocking {
        repository.updateSettings { it.copy(dailyBudgetMinutes = 90) }
        val id = repository.proposeBudgetChange(80)

        repository.declineBudgetChange(id)

        assertEquals(90, repository.settings().dailyBudgetMinutes)
        assertEquals(BudgetChangeStatus.DECLINED, repository.observeLatestBudgetChange().first()?.status)
        assertNull(repository.observePendingBudgetChange().first())
    }

    @Test
    fun acceptAfterDeclineDoesNotChangeTheBudget() = runBlocking {
        repository.updateSettings { it.copy(dailyBudgetMinutes = 90) }
        val id = repository.proposeBudgetChange(80)

        repository.declineBudgetChange(id)
        repository.acceptBudgetChange(id)

        assertEquals(90, repository.settings().dailyBudgetMinutes)
        assertEquals(BudgetChangeStatus.DECLINED, repository.observeLatestBudgetChange().first()?.status)
    }

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L
    }
}
