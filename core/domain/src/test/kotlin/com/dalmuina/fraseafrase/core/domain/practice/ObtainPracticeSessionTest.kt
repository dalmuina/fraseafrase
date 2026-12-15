package com.dalmuina.fraseafrase.core.domain.practice

import com.dalmuina.fraseafrase.core.domain.catalog.CatalogLoadError
import com.dalmuina.fraseafrase.core.domain.catalog.CatalogLoadResult
import com.dalmuina.fraseafrase.core.domain.catalog.CatalogPhrase
import com.dalmuina.fraseafrase.core.domain.catalog.CefrLevel
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import com.dalmuina.fraseafrase.core.domain.catalog.PhraseSource
import com.dalmuina.fraseafrase.core.domain.purchases.Pack
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.purchases.PackRepository
import com.dalmuina.fraseafrase.core.domain.settings.UserSettings
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.BatchSize
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.Level
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.PhraseId
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.PhraseProgress
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.Streak
import com.dalmuina.fraseafrase.core.testing.FakeCatalogRepository
import com.dalmuina.fraseafrase.core.testing.FakePackRepository
import com.dalmuina.fraseafrase.core.testing.FakePracticeRepository
import com.dalmuina.fraseafrase.core.testing.FakeSettingsRepository
import com.dalmuina.fraseafrase.core.testing.aCatalogPhrase
import com.dalmuina.fraseafrase.core.testing.aPhraseProgress
import com.dalmuina.fraseafrase.core.testing.anAnswerHistory
import com.dalmuina.fraseafrase.core.testing.anObtainActiveBatch
import com.dalmuina.fraseafrase.core.testing.anObtainCatalogPhrases
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class ObtainPracticeSessionTest {

    private val targetLocale = LanguageTag("pt-PT")

    private fun obtainCatalogPhrases(catalog: CatalogLoadResult) =
        anObtainCatalogPhrases(FakeCatalogRepository(catalog))

    private fun useCase(
        practice: FakePracticeRepository,
        catalog: CatalogLoadResult,
        settings: UserSettings = UserSettings.DEFAULT,
        packRepository: PackRepository = FakePackRepository(),
    ) = ObtainPracticeSession(
        obtainActiveBatch = anObtainActiveBatch(
            practiceRepository = practice,
            catalogRepository = FakeCatalogRepository(catalog),
            settingsRepository = FakeSettingsRepository(settings),
        ),
        obtainCatalogPhrases = obtainCatalogPhrases(catalog),
        practiceRepository = practice,
        packRepository = packRepository,
    )

    private fun activeBatch(
        order: List<String>,
        progress: List<PhraseProgress>,
        sessionCount: Int = 0,
    ) = PracticeSnapshot(
        progress = progress,
        activeBatch = ActiveBatch(order = order.map { PhraseId(it) }, capacity = BatchSize(10)),
        sessionCount = sessionCount,
    )

    private fun loaded(vararg phrases: CatalogPhrase) = CatalogLoadResult.Loaded(phrases.toList())

    private suspend fun clearActiveBatch(practice: FakePracticeRepository) {
        practice.transact { snapshot -> PracticeChange(snapshot.copy(activeBatch = null), Unit) }
    }

    private suspend fun itemsOf(progress: List<PhraseProgress>, vararg phrases: CatalogPhrase): List<PracticeItem> =
        itemsWithPacks(FakePackRepository(), progress, *phrases)

    private suspend fun itemsWithPacks(
        packRepository: PackRepository,
        progress: List<PhraseProgress>,
        vararg phrases: CatalogPhrase,
    ): List<PracticeItem> {
        val practice = FakePracticeRepository(activeBatch(progress.map { it.id.value }, progress))
        val result = useCase(practice, loaded(*phrases), packRepository = packRepository).invoke(targetLocale)
        return result.shouldBeInstanceOf<PracticeSessionResult.Ready>().items
    }

    // Scenario: Revelar una frase rusa muestra la transliteración (spec: practice-session)
    // Scenario: Escuchar una frase rusa transliterada reproduce el cirílico (spec: phrase-audio)
    @Test
    fun `given a romanized phrase when opening the session then the item displays it and keeps the target`() = runTest {
        val phrase = aCatalogPhrase(id = "A", target = "Добрый день!").copy(romanization = "Dobryy den'!")

        val item = itemsOf(listOf(aPhraseProgress(id = "A")), phrase).single()

        item.romanization shouldBe "Dobryy den'!"
        item.displayedTarget shouldBe "Dobryy den'!"
        item.target shouldBe "Добрый день!"
    }

    // Scenario: Revelar una frase sin transliteración muestra su texto destino (spec: practice-session)
    @Test
    fun `given a phrase without romanization when opening the session then the item displays the target`() = runTest {
        val item = itemsOf(listOf(aPhraseProgress(id = "A")), aCatalogPhrase(id = "A", target = "Bom dia")).single()

        item.romanization shouldBe null
        item.displayedTarget shouldBe "Bom dia"
    }

    // Scenario: Una frase nunca autoevaluada muestra "Nueva" (spec: phrase-indicators)
    @Test
    fun `given an entry without answer history when opening the session then the item is new`() = runTest {
        val items = itemsOf(listOf(aPhraseProgress(id = "A")), aCatalogPhrase(id = "A"))

        items.single().isNew shouldBe true
    }

    // Scenario: Una frase de nivel 0 autoevaluada en una sesión anterior muestra "sin rango" (spec: phrase-indicators)
    @Test
    fun `given a level 0 entry answered before when opening the session then the item is not new`() = runTest {
        val progress = aPhraseProgress(id = "A", level = Level(0))
            .copy(answerHistory = anAnswerHistory(lastAnsweredSession = 1, lastMissSession = 1))

        val items = itemsOf(listOf(progress), aCatalogPhrase(id = "A"))

        items.single().isNew shouldBe false
    }

    // Scenario: Una frase de paquete muestra "Paquete" (spec: phrase-indicators)
    @Test
    fun `given a pack phrase when opening the session then the item carries the pack source`() = runTest {
        val pack = PhraseSource.Pack(PackId("p1"))

        val items = itemsOf(listOf(aPhraseProgress(id = "A")), aCatalogPhrase(id = "A", catalogSource = pack))

        items.single().catalogSource shouldBe pack
    }

    // Scenario: Una frase de paquete muestra el nombre de su paquete (spec: phrase-indicators)
    @Test
    fun `given a phrase from a registered pack when opening the session then the item carries the pack name`() =
        runTest {
            val packs = FakePackRepository(listOf(Pack(id = PackId("p1"), name = "Viajes")))
            val phrase = aCatalogPhrase(id = "A", catalogSource = PhraseSource.Pack(PackId("p1")))

            val items = itemsWithPacks(packs, listOf(aPhraseProgress(id = "A")), phrase)

            items.single().packName shouldBe "Viajes"
        }

    // Scenario: Paquete sin nombre disponible (spec: phrase-indicators)
    @Test
    fun `given a phrase from an unregistered pack when opening the session then the item carries the pack id`() =
        runTest {
            val phrase = aCatalogPhrase(id = "A", catalogSource = PhraseSource.Pack(PackId("p1")))

            val items = itemsWithPacks(FakePackRepository(), listOf(aPhraseProgress(id = "A")), phrase)

            items.single().packName shouldBe "p1"
        }

    // Scenario: Una frase de la base no muestra marca de origen (spec: phrase-indicators)
    @Test
    fun `given a base phrase and registered packs when opening the session then the item has no pack name`() =
        runTest {
            val packs = FakePackRepository(listOf(Pack(id = PackId("p1"), name = "Viajes")))

            val items = itemsWithPacks(packs, listOf(aPhraseProgress(id = "A")), aCatalogPhrase(id = "A"))

            items.single().packName shouldBe null
        }

    // Scenario: Una frase de la base no muestra marca de origen (spec: phrase-indicators)
    @Test
    fun `given a base phrase when opening the session then the item carries the base source`() = runTest {
        val items = itemsOf(listOf(aPhraseProgress(id = "A")), aCatalogPhrase(id = "A"))

        items.single().catalogSource shouldBe PhraseSource.Base
    }

    // Scenario: Al abrir la práctica se muestra la primera frase en español (spec: practice-session)
    @Test
    fun `given an active batch when opening the session then the first phrase has its source and target texts`() =
        runTest {
            // Given: tanda activa A, B y C en ese orden; A con "Buenos días" y "Bom dia"
            val practice = FakePracticeRepository(
                activeBatch(
                    order = listOf("A", "B", "C"),
                    progress = listOf("A", "B", "C").map { aPhraseProgress(id = it) },
                ),
            )
            val catalog = loaded(
                aCatalogPhrase(id = "A", source = "Buenos días", target = "Bom dia"),
                aCatalogPhrase(id = "B"),
                aCatalogPhrase(id = "C"),
            )

            // When
            val result = useCase(practice, catalog).invoke(targetLocale)

            // Then
            val ready = result.shouldBeInstanceOf<PracticeSessionResult.Ready>()
            ready.items.map { it.id.value } shouldBe listOf("A", "B", "C")
            ready.items.first().source shouldBe "Buenos días"
            ready.items.first().target shouldBe "Bom dia"
        }

    // Scenario: Nivel CEFR visible sin revelar (spec: practice-session)
    @Test
    fun `given a catalog phrase with a cefr level when opening the session then the item carries it`() =
        runTest {
            // Given: tanda activa con una frase A de nivel B1 en el catálogo
            val practice = FakePracticeRepository(
                activeBatch(order = listOf("A"), progress = listOf(aPhraseProgress(id = "A"))),
            )
            val catalog = loaded(aCatalogPhrase(id = "A", level = CefrLevel.B1))

            // When
            val result = useCase(practice, catalog).invoke(targetLocale)

            // Then
            val ready = result.shouldBeInstanceOf<PracticeSessionResult.Ready>()
            ready.items.single().cefrLevel shouldBe CefrLevel.B1
        }

    // Scenario: Insignia visible sin revelar (spec: practice-session)
    @Test
    fun `given a phrase progress with level 3 when opening the session then the item carries that level`() =
        runTest {
            // Given: tanda activa con una frase A cuyo progreso tiene nivel 3
            val practice = FakePracticeRepository(
                activeBatch(
                    order = listOf("A"),
                    progress = listOf(aPhraseProgress(id = "A", level = Level(3), dueAtSession = 5)),
                ),
            )
            val catalog = loaded(aCatalogPhrase(id = "A"))

            // When
            val result = useCase(practice, catalog).invoke(targetLocale)

            // Then
            val ready = result.shouldBeInstanceOf<PracticeSessionResult.Ready>()
            ready.items.single().level shouldBe Level(3)
        }

    // Scenario: Reproducción del audio en el locale de la frase (spec: phrase-audio)
    @Test
    fun `given a catalog phrase with a target locale when read then the practice item carries that locale`() =
        runTest {
            // Given: tanda activa con una frase A cuyo locale de destino es "pt-PT"
            val practice = FakePracticeRepository(
                activeBatch(order = listOf("A"), progress = listOf(aPhraseProgress(id = "A"))),
            )
            val catalog = loaded(aCatalogPhrase(id = "A"))

            // When
            val result = useCase(practice, catalog).invoke(targetLocale)

            // Then
            val ready = result.shouldBeInstanceOf<PracticeSessionResult.Ready>()
            ready.items.single().targetLocale shouldBe LanguageTag("pt-PT")
        }

    // Scenario: Reabrir devuelve la misma tanda (spec: practice-session, Reanudar la tanda activa)
    @Test
    fun `given a saved batch in another order when opening the session then keeps that order and streaks`() = runTest {
        // Given: tanda activa en el orden B, C, A y la racha de C igual a 2
        val practice = FakePracticeRepository(
            activeBatch(
                order = listOf("B", "C", "A"),
                progress = listOf(
                    aPhraseProgress(id = "A"),
                    aPhraseProgress(id = "B"),
                    aPhraseProgress(id = "C", streak = Streak(2), answeredInBatch = true),
                ),
            ),
        )
        val catalog = loaded(aCatalogPhrase(id = "A"), aCatalogPhrase(id = "B"), aCatalogPhrase(id = "C"))

        // When
        val result = useCase(practice, catalog).invoke(targetLocale)

        // Then
        val ready = result.shouldBeInstanceOf<PracticeSessionResult.Ready>()
        ready.items.map { it.id.value } shouldBe listOf("B", "C", "A")
        ready.items[1].streak shouldBe Streak(2)
    }

    // Scenario: Primer uso muestra la primera frase del catálogo (spec: practice-session)
    @Test
    fun `given an empty database when opening the session then the first catalog phrase is shown with streak 0`() =
        runTest {
            // Given: base de datos vacía, quince frases A1, nivel A1, N igual a 20
            val practice = FakePracticeRepository()
            val catalog = loaded(*(1..15).map { aCatalogPhrase(id = "a1-%02d".format(it)) }.toTypedArray())

            // When
            val result = useCase(practice, catalog).invoke(targetLocale)

            // Then
            val ready = result.shouldBeInstanceOf<PracticeSessionResult.Ready>()
            ready.items.first().id.value shouldBe "a1-01"
            ready.items.first().streak shouldBe Streak(0)
        }

    // Scenario: Tanda activa se muestra sin cambios, al margen de otras frases pendientes (spec: practice-session)
    @Test
    fun `given an active batch when opening the session then the same phrases are shown regardless of other phrases`() =
        runTest {
            // Given: tanda activa de cinco frases, y P con dueAtSession futuro fuera de ella
            val batchPhrases = listOf("A", "B", "C", "D", "E")
            val practice = FakePracticeRepository(
                activeBatch(
                    order = batchPhrases,
                    progress = batchPhrases.map { aPhraseProgress(id = it) } +
                        aPhraseProgress(id = "P", level = Level(1), dueAtSession = 5),
                ),
            )
            val catalog = loaded(*(batchPhrases + "P").map { aCatalogPhrase(id = it) }.toTypedArray())

            // When
            val result = useCase(practice, catalog).invoke(targetLocale)

            // Then
            val ready = result.shouldBeInstanceOf<PracticeSessionResult.Ready>()
            ready.items.map { it.id.value } shouldBe batchPhrases
        }

    // Scenario: Catálogo agotado tras cerrar (spec: practice-session)
    @Test
    fun `given a closed batch and an exhausted catalog when opening the session then nothing to practice`() = runTest {
        // Given: tanda de dos frases certificadas, con repaso muy futuro, y catálogo sin frases del nivel elegido (A1)
        val practice = FakePracticeRepository(
            activeBatch(
                order = listOf("A", "B"),
                progress = listOf("A", "B").map {
                    aPhraseProgress(id = it, level = Level(1), streak = Streak(3), dueAtSession = 100)
                },
            ),
        )
        val catalog = loaded(
            aCatalogPhrase(id = "A", level = CefrLevel.B1),
            aCatalogPhrase(id = "B", level = CefrLevel.B1),
        )
        clearActiveBatch(practice)

        // When
        val result = useCase(practice, catalog).invoke(targetLocale)

        // Then
        result shouldBe PracticeSessionResult.NothingToPractice
    }

    // Scenario: Frases con repaso futuro sin tanda (spec: practice-session)
    @Test
    fun `given only future reviews and no active batch when opening the session then shows them`() = runTest {
        // Given: catálogo cuya única frase P tiene nivel 1 con dueAtSession futuro y sin tanda activa
        val practice = FakePracticeRepository(
            PracticeSnapshot(
                progress = listOf(aPhraseProgress(id = "P", level = Level(1), dueAtSession = 5)),
                activeBatch = null,
                sessionCount = 0,
            ),
        )
        val catalog = loaded(aCatalogPhrase(id = "P"))

        // When
        val result = useCase(practice, catalog).invoke(targetLocale)

        // Then
        val ready = result.shouldBeInstanceOf<PracticeSessionResult.Ready>()
        ready.items.map { it.id.value } shouldBe listOf("P")
    }

    // Scenario: Tanda completa tras responder a todas sus frases (spec: practice-batch, Tanda completa)
    @Test
    fun `given three phrases when all of them have been answered then the batch is complete`() = runTest {
        // Given: tanda de tres frases A, B y C, todas ya respondidas
        val practice = FakePracticeRepository(
            activeBatch(
                order = listOf("A", "B", "C"),
                progress = listOf("A", "B", "C").map { aPhraseProgress(id = it, answeredInBatch = true) },
            ),
        )
        val catalog = loaded(aCatalogPhrase(id = "A"), aCatalogPhrase(id = "B"), aCatalogPhrase(id = "C"))

        // When
        val result = useCase(practice, catalog).invoke(targetLocale)

        // Then
        result.shouldBeInstanceOf<PracticeSessionResult.Ready>().isComplete shouldBe true
    }

    // Scenario: Tanda incompleta con una frase sin responder (spec: practice-batch, Tanda completa)
    @Test
    fun `given three phrases when one of them has not been answered then the batch is not complete`() = runTest {
        // Given: tanda de tres frases A, B y C, donde A y B ya fueron respondidas y C no
        val practice = FakePracticeRepository(
            activeBatch(
                order = listOf("A", "B", "C"),
                progress = listOf(
                    aPhraseProgress(id = "A", answeredInBatch = true),
                    aPhraseProgress(id = "B", answeredInBatch = true),
                    aPhraseProgress(id = "C"),
                ),
            ),
        )
        val catalog = loaded(aCatalogPhrase(id = "A"), aCatalogPhrase(id = "B"), aCatalogPhrase(id = "C"))

        // When
        val result = useCase(practice, catalog).invoke(targetLocale)

        // Then
        result.shouldBeInstanceOf<PracticeSessionResult.Ready>().isComplete shouldBe false
    }

    // Scenario: El mensaje muestra el desglose de aciertos, fallos y subidas de nivel (spec: practice-session)
    @Test
    fun `given an active batch with a batch outcome when opening the session then the result exposes it`() =
        runTest {
            // Given: tanda activa con un desglose de 2 aciertos, 1 fallo y 1 subida de nivel ya acumulado
            val practice = FakePracticeRepository(
                activeBatch(order = listOf("A"), progress = listOf(aPhraseProgress(id = "A")))
                    .copy(batchOutcome = BatchOutcome(hits = 2, misses = 1, levelUps = 1)),
            )
            val catalog = loaded(aCatalogPhrase(id = "A"))

            // When
            val result = useCase(practice, catalog).invoke(targetLocale)

            // Then
            val ready = result.shouldBeInstanceOf<PracticeSessionResult.Ready>()
            ready.batchOutcome shouldBe BatchOutcome(hits = 2, misses = 1, levelUps = 1)
        }

    // Scenario: Asset de catálogo ilegible (spec: practice-session, Error de catálogo)
    @Test
    fun `given an unreadable catalog asset when opening the session then returns a catalog failure`() = runTest {
        // Given
        val practice = FakePracticeRepository()

        // When
        val result = useCase(practice, CatalogLoadResult.Failed(CatalogLoadError.AssetUnreadable)).invoke(targetLocale)

        // Then
        result shouldBe PracticeSessionResult.CatalogFailed(CatalogLoadError.AssetUnreadable)
    }

    // Scenario: Documento de catálogo malformado (spec: practice-session, Error de catálogo)
    @Test
    fun `given a malformed catalog document when opening the session then returns a catalog failure`() = runTest {
        // Given
        val practice = FakePracticeRepository()

        // When
        val result = useCase(practice, CatalogLoadResult.Failed(CatalogLoadError.MalformedDocument))
            .invoke(targetLocale)

        // Then
        result shouldBe PracticeSessionResult.CatalogFailed(CatalogLoadError.MalformedDocument)
    }

    // Scenario: Tanda activa sin frases (design.md D1; el escenario no está en la spec)
    @Test
    fun `given an active batch with no entries when opening the session then nothing to practice`() = runTest {
        // Given: tanda activa sin frases
        val practice = FakePracticeRepository(activeBatch(order = emptyList(), progress = emptyList()))
        val catalog = loaded(aCatalogPhrase(id = "A"))

        // When
        val result = useCase(practice, catalog).invoke(targetLocale)

        // Then
        result shouldBe PracticeSessionResult.NothingToPractice
    }

    // Scenario: Frase de la tanda ausente del catálogo (design.md D1; el escenario no está en la spec)
    @Test
    fun `given a batch phrase missing from the catalog when opening the session then fails with its id`() =
        runTest {
            // Given: tanda con las frases A y ghost-phrase, pero el catálogo solo contiene A
            val ids = listOf("A", "ghost-phrase")
            val practice = FakePracticeRepository(
                activeBatch(order = ids, progress = ids.map { aPhraseProgress(id = it) }),
            )
            val catalog = loaded(aCatalogPhrase(id = "A"))

            // When
            val error = shouldThrow<IllegalArgumentException> { useCase(practice, catalog).invoke(targetLocale) }

            // Then
            error.message shouldContain "ghost-phrase"
        }

    // A, B and C in that order; B was practised on revision 1 and the catalog now publishes revision 2
    private fun batchWithReplacedPhrase(answeredInBatch: Boolean = false) = activeBatch(
        order = listOf("A", "B", "C"),
        progress = listOf(
            aPhraseProgress(id = "A", level = Level(1), streak = Streak(1)),
            aPhraseProgress(
                id = "B",
                level = Level(3),
                streak = Streak(2),
                answeredInBatch = answeredInBatch,
                dueAtSession = 12,
            ).copy(answerHistory = anAnswerHistory(lastAnsweredSession = 4, lastMissSession = 2)),
            aPhraseProgress(id = "C", level = Level(2)),
        ),
        sessionCount = 9,
    )

    private val catalogWithReplacedPhrase =
        loaded(aCatalogPhrase(id = "A"), aCatalogPhrase(id = "B").copy(revision = 2), aCatalogPhrase(id = "C"))

    // Scenario: La frase sustituida de la tanda activa aparece como nueva (spec: practice-batch)
    @Test
    fun `given a replaced phrase in the active batch when opening the session then it is shown as new`() = runTest {
        // Given
        val initial = batchWithReplacedPhrase()
        val practice = FakePracticeRepository(initial)

        // When
        val result = useCase(practice, catalogWithReplacedPhrase).invoke(targetLocale)

        // Then
        val items = result.shouldBeInstanceOf<PracticeSessionResult.Ready>().items
        items.map { it.id.value } shouldBe listOf("A", "B", "C")
        items.map { it.level } shouldBe listOf(Level(1), Level(0), Level(2))
        items.map { it.streak } shouldBe listOf(Streak(1), Streak(0), Streak(0))
        items[1].isNew shouldBe true
        val (a, b, c) = initial.progress
        practice.read() shouldBe initial.copy(progress = listOf(a, b.restartedAt(2), c))
    }

    // Scenario: La frase sustituida ya respondida en la tanda sigue respondida (spec: practice-batch)
    @Test
    fun `given an answered replaced phrase when opening the session then it is new and still answered`() = runTest {
        // Given
        val outcome = BatchOutcome(hits = 1, misses = 1, levelUps = 1)
        val practice = FakePracticeRepository(
            batchWithReplacedPhrase(answeredInBatch = true).copy(batchOutcome = outcome),
        )

        // When
        val result = useCase(practice, catalogWithReplacedPhrase).invoke(targetLocale)

        // Then
        val ready = result.shouldBeInstanceOf<PracticeSessionResult.Ready>()
        ready.items[1].isNew shouldBe true
        ready.batchOutcome shouldBe outcome
        val saved = practice.read()
        saved.progress.first { it.id.value == "B" }.answeredInBatch shouldBe true
        saved.batchOutcome shouldBe outcome
    }

    // Design D3: without replaced entries nothing changes
    @Test
    fun `given no replaced phrase when opening the session then the saved snapshot is unchanged`() = runTest {
        // Given
        val initial = batchWithReplacedPhrase()
        val practice = FakePracticeRepository(initial)
        val catalog = loaded(aCatalogPhrase(id = "A"), aCatalogPhrase(id = "B"), aCatalogPhrase(id = "C"))

        // When
        useCase(practice, catalog).invoke(targetLocale)

        // Then
        practice.read() shouldBe initial
    }
}
