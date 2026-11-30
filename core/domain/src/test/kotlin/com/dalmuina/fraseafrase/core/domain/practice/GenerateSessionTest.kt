package com.dalmuina.fraseafrase.core.domain.practice

import com.dalmuina.fraseafrase.core.domain.catalog.CatalogLoadResult
import com.dalmuina.fraseafrase.core.domain.catalog.CatalogPhrase
import com.dalmuina.fraseafrase.core.domain.catalog.CefrLevel
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import com.dalmuina.fraseafrase.core.domain.catalog.PhraseSource
import com.dalmuina.fraseafrase.core.domain.purchases.Entitlements
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.settings.AppliedSettings
import com.dalmuina.fraseafrase.core.domain.settings.UserSettings
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.BatchSize
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.Level
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.PhraseId
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.Streak
import com.dalmuina.fraseafrase.core.testing.FakeCatalogRepository
import com.dalmuina.fraseafrase.core.testing.FakeEntitlementRepository
import com.dalmuina.fraseafrase.core.testing.FakePracticeRepository
import com.dalmuina.fraseafrase.core.testing.FakeSettingsRepository
import com.dalmuina.fraseafrase.core.testing.FakeSourceFilterRepository
import com.dalmuina.fraseafrase.core.testing.aCatalogPhrase
import com.dalmuina.fraseafrase.core.testing.aGenerateSession
import com.dalmuina.fraseafrase.core.testing.aPhraseProgress
import com.dalmuina.fraseafrase.core.testing.anAnswerHistory
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

// Generación de sesión en un único paso (spec: practice-batch, "Generar sesión avanza el contador y compone";
// ADR-0017).
class GenerateSessionTest {

    private val targetLocale = LanguageTag("pt-PT")

    private fun generateSession(
        practice: FakePracticeRepository,
        catalogIds: List<String>,
        settingsRepository: FakeSettingsRepository = FakeSettingsRepository(UserSettings.DEFAULT),
    ) = aGenerateSession(
        practiceRepository = practice,
        catalogRepository = FakeCatalogRepository(CatalogLoadResult.Loaded(catalogIds.map { aCatalogPhrase(id = it) })),
        settingsRepository = settingsRepository,
    )

    // Scenario: Generar sesión incrementa el contador y compone en un paso (spec: practice-batch)
    @Test
    fun `given the counter at 9 and a phrase due at session 10 when generating then the counter becomes 10`() =
        runTest {
            // Given: tanda completa de A, contador de sesiones en 9, y P pendiente a partir de la sesión 10
            val progress = listOf(
                aPhraseProgress(id = "A", answeredInBatch = true),
                aPhraseProgress(id = "P", level = Level(1), dueAtSession = 10),
            )
            val practice = FakePracticeRepository(
                PracticeSnapshot(
                    progress = progress,
                    activeBatch = ActiveBatch(order = listOf(PhraseId("A")), capacity = BatchSize(20)),
                    sessionCount = 9,
                ),
            )

            // When
            val result = generateSession(practice, catalogIds = listOf("A", "P")).invoke(targetLocale)

            // Then: el contador pasa a 10, disponible sin otra lectura adicional
            practice.read().sessionCount shouldBe 10

            // Then: la tanda siguiente ya está compuesta con la sesión 10 como actual, e incluye a P
            val created = result.shouldBeInstanceOf<ActiveBatchResult.Created>()
            created.batch.entries.map { it.id.value } shouldContain "P"
            val order = practice.read().activeBatch?.order?.map { it.value }
            order.shouldNotBeNull() shouldContain "P"
        }

    // Scenario: Generar sesión no cambia el registro (spec: spaced-repetition)
    @Test
    fun `given an answered phrase when generating a session that includes it then its history does not change`() =
        runTest {
            // Given: P answered and missed at session 6, 2 sessions in a row, due at session 7
            val history = anAnswerHistory(6, consecutiveSessions = 2, lastMissSession = 6)
            val practice = FakePracticeRepository(
                PracticeSnapshot(
                    progress = listOf(
                        aPhraseProgress(id = "P", answeredInBatch = true, dueAtSession = 7)
                            .copy(answerHistory = history),
                    ),
                    activeBatch = ActiveBatch(order = listOf(PhraseId("P")), capacity = BatchSize(20)),
                    sessionCount = 6,
                ),
            )

            // When
            val result = generateSession(practice, catalogIds = listOf("P")).invoke(targetLocale)

            // Then
            val created = result.shouldBeInstanceOf<ActiveBatchResult.Created>()
            created.batch.entries.map { it.id.value } shouldContain "P"
            practice.read().sessionCount shouldBe 7
            practice.read().progress.single().answerHistory shouldBe history
        }

    // Scenario: Generar sesión reinicia el desglose para la tanda siguiente (spec: practice-session)
    @Test
    fun `given a completed batch outcome when generating session then the batch outcome resets to zero`() =
        runTest {
            // Given: tanda completa de A con un desglose de 2 aciertos y 1 fallo acumulado
            val progress = listOf(aPhraseProgress(id = "A", answeredInBatch = true))
            val practice = FakePracticeRepository(
                PracticeSnapshot(
                    progress = progress,
                    activeBatch = ActiveBatch(order = listOf(PhraseId("A")), capacity = BatchSize(20)),
                    sessionCount = 9,
                    batchOutcome = BatchOutcome(hits = 2, misses = 1, levelUps = 0),
                ),
            )

            // When
            generateSession(practice, catalogIds = listOf("A")).invoke(targetLocale)

            // Then: el desglose de la tanda anterior no se arrastra a la siguiente
            practice.read().batchOutcome shouldBe BatchOutcome(hits = 0, misses = 0, levelUps = 0)
        }

    // Scenario: Generar sesión registra sus ajustes aplicados (spec: practice-persistence, "Registro de los
    // ajustes aplicados al componer")
    @Test
    fun `given saved settings when generating a session then it records them as applied`() = runTest {
        // Given: B1/N15 guardados para el idioma destino, con material B1 pendiente disponible
        val settingsRepository = FakeSettingsRepository(UserSettings(CefrLevel.B1, BatchSize(15)))
        val practice = FakePracticeRepository(
            PracticeSnapshot(
                progress = listOf(aPhraseProgress(id = "A", level = Level(1), dueAtSession = 0)),
                activeBatch = ActiveBatch(order = listOf(PhraseId("A")), capacity = BatchSize(15)),
                sessionCount = 0,
            ),
        )
        val useCase = aGenerateSession(
            practiceRepository = practice,
            catalogRepository = FakeCatalogRepository(
                CatalogLoadResult.Loaded(listOf(aCatalogPhrase(id = "A", level = CefrLevel.B1))),
            ),
            settingsRepository = settingsRepository,
        )

        // When
        useCase.invoke(targetLocale)

        // Then
        settingsRepository.appliedSettings(targetLocale) shouldBe baseApplied(CefrLevel.B1, 15)
    }

    private val packId = PackId("p1")
    private val pack = PhraseSource.Pack(packId)

    private fun unlockedPack() = FakeEntitlementRepository(Entitlements(unlocked = setOf(packId), pending = emptySet()))

    private fun a1Settings() = FakeSettingsRepository(UserSettings(CefrLevel.A1, BatchSize(10)))

    private fun generateWithSources(
        practice: FakePracticeRepository,
        phrases: List<CatalogPhrase>,
        entitlements: FakeEntitlementRepository = FakeEntitlementRepository(),
        excluded: Set<PhraseSource> = emptySet(),
        settingsRepository: FakeSettingsRepository = a1Settings(),
    ) = aGenerateSession(
        practiceRepository = practice,
        catalogRepository = FakeCatalogRepository(CatalogLoadResult.Loaded(phrases)),
        settingsRepository = settingsRepository,
        entitlementRepository = entitlements,
        sourceFilterRepository = FakeSourceFilterRepository(excluded),
    )

    private fun basePhrase(id: String) = aCatalogPhrase(id = id, catalogSource = PhraseSource.Base)

    private fun packPhrase(id: String) = aCatalogPhrase(id = id, catalogSource = pack)

    private fun ActiveBatchResult.entries() = shouldBeInstanceOf<ActiveBatchResult.Created>().batch.entries

    private fun ActiveBatchResult.ids() = entries().map { it.id.value }

    // Scenario: Una frase de un paquete bloqueado no entra (spec: practice-batch)
    @Test
    fun `given new phrases of the base and a locked pack when generating then only the base one enters`() = runTest {
        // Given
        val phrases = listOf(basePhrase("base-1"), packPhrase("pack-1"))

        // When
        val result = generateWithSources(FakePracticeRepository(), phrases).invoke(targetLocale)

        // Then
        result.ids() shouldBe listOf("base-1")
    }

    // Scenario: Una pendiente de un paquete bloqueado no entra (spec: practice-batch)
    @Test
    fun `given pending phrases of the base and a locked pack when generating then only the base one enters`() =
        runTest {
            // Given
            val progress = listOf("base-1", "pack-1").map {
                aPhraseProgress(id = it, level = Level(1), dueAtSession = 0)
            }
            val practice = FakePracticeRepository(
                PracticeSnapshot(progress = progress, activeBatch = null, sessionCount = 0),
            )
            val phrases = listOf(basePhrase("base-1"), packPhrase("pack-1"))

            // When
            val result = generateWithSources(practice, phrases).invoke(targetLocale)

            // Then
            result.ids() shouldBe listOf("base-1")
        }

    // Scenario: Una frase de una fuente excluida no entra (spec: practice-batch)
    @Test
    fun `given the base excluded when generating then only the pack phrase enters`() = runTest {
        // Given
        val useCase = generateWithSources(
            FakePracticeRepository(),
            listOf(basePhrase("base-1"), packPhrase("pack-1")),
            entitlements = unlockedPack(),
            excluded = setOf(PhraseSource.Base),
        )

        // When
        val result = useCase.invoke(targetLocale)

        // Then
        result.ids() shouldBe listOf("pack-1")
    }

    // Scenario: Las nuevas de un paquete desbloqueado entran después de las de la base (spec: practice-batch)
    @Test
    fun `given an unlocked pack when generating then its new phrases come after the base ones`() = runTest {
        // Given
        val phrases = listOf(basePhrase("base-1"), basePhrase("base-2"), packPhrase("pack-1"), packPhrase("pack-2"))

        // When
        val result = generateWithSources(FakePracticeRepository(), phrases, unlockedPack()).invoke(targetLocale)

        // Then
        result.ids() shouldBe listOf("base-1", "base-2", "pack-1", "pack-2")
    }

    // Scenario: El progreso de un paquete reembolsado no se borra (spec: practice-batch)
    @Test
    fun `given progress of a refunded pack when generating then it stays untouched and out of the batch`() = runTest {
        // Given
        val refunded = aPhraseProgress(id = "pack-1", level = Level(3), streak = Streak(1), dueAtSession = 8)
        val practice = FakePracticeRepository(
            PracticeSnapshot(progress = listOf(refunded), activeBatch = null, sessionCount = 7),
        )
        val phrases = listOf(basePhrase("base-1"), packPhrase("pack-1"))

        // When
        val result = generateWithSources(practice, phrases).invoke(targetLocale)

        // Then
        result.ids() shouldBe listOf("base-1")
        practice.read().progress.single { it.id.value == "pack-1" } shouldBe refunded
    }

    // Scenario: Al recuperar el derecho la frase vuelve con su progreso (spec: practice-batch)
    @Test
    fun `given the entitlement recovered when generating then the phrase returns with its progress`() = runTest {
        // Given: current session 8 once generated
        val recovered = aPhraseProgress(id = "pack-1", level = Level(3), streak = Streak(1), dueAtSession = 8)
        val practice = FakePracticeRepository(
            PracticeSnapshot(progress = listOf(recovered), activeBatch = null, sessionCount = 7),
        )

        // When
        val result = generateWithSources(practice, listOf(packPhrase("pack-1")), unlockedPack()).invoke(targetLocale)

        // Then
        val entry = result.entries().single()
        entry.id.value shouldBe "pack-1"
        entry.level shouldBe Level(3)
        entry.streak shouldBe Streak(1)
        entry.dueAtSession shouldBe 8
    }

    // Scenario: Generar sesión registra sus fuentes efectivas (spec: practice-persistence)
    @Test
    fun `given an unlocked pack when generating then the effective sources are recorded as applied`() = runTest {
        // Given
        val settingsRepository = a1Settings()
        val useCase = generateWithSources(
            FakePracticeRepository(),
            listOf(basePhrase("base-1"), packPhrase("pack-1")),
            entitlements = unlockedPack(),
            settingsRepository = settingsRepository,
        )

        // When
        useCase.invoke(targetLocale)

        // Then
        settingsRepository.appliedSettings(targetLocale)?.sources shouldBe setOf(PhraseSource.Base, pack)
    }

    private fun baseApplied(level: CefrLevel, size: Int) =
        AppliedSettings(UserSettings(level, BatchSize(size)), setOf(PhraseSource.Base))
}
