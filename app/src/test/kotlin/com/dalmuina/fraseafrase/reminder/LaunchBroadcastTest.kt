package com.dalmuina.fraseafrase.reminder

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class LaunchBroadcastTest {

    private var finished = 0
    private val logged = mutableListOf<Throwable>()

    // Design D6: the broadcast ends once the work is done
    @Test
    fun `given work that succeeds when launching the broadcast then it finishes once`() = runTest {
        // Given
        val scope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher(testScheduler))

        // When
        launchBroadcast(scope, finish = { finished++ }, logFailure = { logged += it }) {}

        // Then
        finished shouldBe 1
        logged.shouldBeEmpty()
    }

    // Design D6: a failure while delivering must not crash the app
    @Test
    fun `given work that throws when launching the broadcast then it is logged and finishes once`() = runTest {
        // Given
        val scope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher(testScheduler))
        val failure = IOException("unreadable")

        // When
        launchBroadcast(scope, finish = { finished++ }, logFailure = { logged += it }) { throw failure }

        // Then
        finished shouldBe 1
        logged.shouldContainExactly(failure)
    }
}
