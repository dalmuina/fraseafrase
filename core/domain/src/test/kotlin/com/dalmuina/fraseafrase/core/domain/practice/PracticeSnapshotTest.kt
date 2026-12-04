package com.dalmuina.fraseafrase.core.domain.practice

import com.dalmuina.fraseafrase.core.domain.spacedrepetition.BatchSize
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.Level
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.PhraseId
import com.dalmuina.fraseafrase.core.testing.aPhraseProgress
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class PracticeSnapshotTest {

    private val inBatch = aPhraseProgress(id = "A", level = Level(3), dueAtSession = 8)
    private val current = aPhraseProgress(id = "B", level = Level(2)).copy(revision = 2)
    private val outsideBatch = aPhraseProgress(id = "C", level = Level(4))

    private val snapshot = PracticeSnapshot(
        progress = listOf(inBatch, current, outsideBatch),
        activeBatch = ActiveBatch(order = listOf(PhraseId("B"), PhraseId("A")), capacity = BatchSize(10)),
        sessionCount = 7,
        batchOutcome = BatchOutcome(hits = 1),
    )

    private val revisions = listOf("A", "B", "C").associate { PhraseId(it) to 2 }

    // Scenario: La frase sustituida de la tanda activa aparece como nueva (spec: practice-batch)
    @Test
    fun `given replaced phrases when restarting them then only the outdated batch entries restart`() {
        // When
        val restarted = snapshot.restartingReplaced(revisions)

        // Then
        restarted shouldBe snapshot.copy(progress = listOf(inBatch.restartedAt(2), current, outsideBatch))
    }

    // Design D3: restarting is idempotent
    @Test
    fun `given an already restarted snapshot when restarting again then nothing changes`() {
        // Given
        val restarted = snapshot.restartingReplaced(revisions)

        // When / Then
        restarted.restartingReplaced(revisions) shouldBe restarted
    }

    // Design D3: without an active batch there is nothing to restart
    @Test
    fun `given no active batch when restarting replaced phrases then nothing changes`() {
        // Given
        val withoutBatch = snapshot.copy(activeBatch = null)

        // When / Then
        withoutBatch.restartingReplaced(revisions) shouldBe withoutBatch
    }
}
