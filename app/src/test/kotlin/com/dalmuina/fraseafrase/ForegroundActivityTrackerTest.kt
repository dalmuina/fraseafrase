package com.dalmuina.fraseafrase

import android.app.Activity
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import org.junit.jupiter.api.Test

class ForegroundActivityTrackerTest {

    private val tracker = ForegroundActivityTracker()

    // Scenario: "Compra sin pantalla en primer plano"
    @Test
    fun `given no activity resumed when asking current then it is null`() {
        tracker.current() shouldBe null
    }

    // Scenario: "Compra sin pantalla en primer plano"
    @Test
    fun `given an activity resumed when asking current then it is returned`() {
        val activity = mockk<Activity>()

        tracker.onActivityResumed(activity)

        tracker.current() shouldBe activity
    }

    // Scenario: "Compra sin pantalla en primer plano"
    @Test
    fun `given a resumed activity when it is paused then current is null`() {
        val activity = mockk<Activity>()
        tracker.onActivityResumed(activity)

        tracker.onActivityPaused(activity)

        tracker.current() shouldBe null
    }

    // Scenario: "Compra sin pantalla en primer plano"
    @Test
    fun `given a resumed activity when another one is paused then the first stays current`() {
        val first = mockk<Activity>()
        val other = mockk<Activity>()
        tracker.onActivityResumed(first)

        tracker.onActivityPaused(other)

        tracker.current() shouldBe first
    }
}
