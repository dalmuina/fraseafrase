package com.dalmuina.fraseafrase.feature.settings

import com.dalmuina.fraseafrase.core.domain.catalog.CefrLevel
import com.dalmuina.fraseafrase.core.domain.catalog.LanguageTag
import com.dalmuina.fraseafrase.core.domain.catalog.PhraseSource
import com.dalmuina.fraseafrase.core.domain.purchases.Entitlements
import com.dalmuina.fraseafrase.core.domain.purchases.Pack
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.purchases.PackRepository
import com.dalmuina.fraseafrase.core.domain.reminder.StudyReminder
import com.dalmuina.fraseafrase.core.domain.reminder.StudyReminderRepository
import com.dalmuina.fraseafrase.core.domain.settings.SourceFilterOption
import com.dalmuina.fraseafrase.core.domain.settings.UserSettings
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.BatchSize
import com.dalmuina.fraseafrase.core.testing.FakeDeviceLocaleProvider
import com.dalmuina.fraseafrase.core.testing.FakeEntitlementRepository
import com.dalmuina.fraseafrase.core.testing.FakePackRepository
import com.dalmuina.fraseafrase.core.testing.FakeReminderNotifier
import com.dalmuina.fraseafrase.core.testing.FakeSettingsRepository
import com.dalmuina.fraseafrase.core.testing.FakeSourceFilterRepository
import com.dalmuina.fraseafrase.core.testing.FakeStudyReminderRepository
import com.dalmuina.fraseafrase.core.testing.MainDispatcherExtension
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalTime

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @JvmField
    @RegisterExtension
    val mainDispatcher = MainDispatcherExtension(StandardTestDispatcher())

    // Scenario: Se muestran los ajustes guardados (spec: settings-screen)
    @Test
    fun `given settings stored when the screen opens then the ui state shows them`() = runTest {
        // Given: un nivel CEFR B1 y N igual a 25 guardados
        val repository = FakeSettingsRepository(UserSettings(CefrLevel.B1, BatchSize(25)))

        // When: el usuario abre la pantalla de ajustes
        val viewModel = settingsViewModel(repository)
        advanceUntilIdle()

        // Then: la pantalla muestra el nivel CEFR B1 y N igual a 25
        val state = viewModel.uiState.value.shouldBeInstanceOf<SettingsUiState.Loaded>()
        state.cefrLevel shouldBe CefrLevel.B1
        state.batchSizeText shouldBe "25"
        state.isBatchSizeValid shouldBe true
    }

    // Scenario: Se muestran los ajustes guardados, con el idioma destino (spec: settings-screen)
    @Test
    fun `given an active target locale and available languages when the screen opens then the ui state shows them`() =
        runTest {
            // Given: pt-PT como idioma destino activo con en-GB también disponible
            val repository = FakeSettingsRepository(UserSettings(CefrLevel.B1, BatchSize(25)))

            // When: el usuario abre la pantalla de ajustes
            val viewModel = settingsViewModel(
                repository,
                availableTargetLocales = listOf(LanguageTag("pt-PT"), LanguageTag("en-GB")),
            )
            advanceUntilIdle()

            // Then: la pantalla muestra pt-PT como idioma destino activo y ambos idiomas como disponibles
            val state = viewModel.uiState.value.shouldBeInstanceOf<SettingsUiState.Loaded>()
            state.activeTargetLocale shouldBe LanguageTag("pt-PT")
            state.availableTargetLocales shouldBe listOf(LanguageTag("pt-PT"), LanguageTag("en-GB"))
        }

    // Scenario: Cambiar de idioma destino muestra sus propios ajustes (spec: settings-screen)
    @Test
    fun `given settings per locale when a different language is selected then the shown cefr and batch size update`() =
        runTest {
            // Given: pt-PT activo con CEFR B1/N=25, y en-GB con CEFR A2/N=10
            val repository = FakeSettingsRepository(UserSettings(CefrLevel.B1, BatchSize(25)))
            repository.save(LanguageTag("en-GB"), UserSettings(CefrLevel.A2, BatchSize(10)))
            val viewModel = settingsViewModel(
                repository,
                availableTargetLocales = listOf(LanguageTag("pt-PT"), LanguageTag("en-GB")),
            )
            advanceUntilIdle()

            // When: el usuario elige en-GB en el desplegable
            viewModel.onAction(SettingsAction.SelectLanguage(LanguageTag("en-GB")))
            advanceUntilIdle()

            // Then: la pantalla muestra el nivel CEFR A2 y N igual a 10
            val state = viewModel.uiState.value.shouldBeInstanceOf<SettingsUiState.Loaded>()
            state.activeTargetLocale shouldBe LanguageTag("en-GB")
            state.cefrLevel shouldBe CefrLevel.A2
            state.batchSizeText shouldBe "10"
        }

    // Scenario: Elegir un idioma destino lo activa sin salir de ajustes (spec: settings-screen, "Elegir un idioma
    // destino lo activa de inmediato")
    @Test
    fun `given an active target locale when a different language is selected then it is activated immediately`() =
        runTest {
            // Given: la pantalla de ajustes abierta con pt-PT como idioma destino activo
            val repository = FakeSettingsRepository(UserSettings(CefrLevel.A1, BatchSize(20)))
            val viewModel = settingsViewModel(
                repository,
                availableTargetLocales = listOf(LanguageTag("pt-PT"), LanguageTag("en-GB")),
            )
            advanceUntilIdle()

            // When: el usuario elige en-GB en el desplegable
            viewModel.onAction(SettingsAction.SelectLanguage(LanguageTag("en-GB")))
            advanceUntilIdle()

            // Then: una lectura posterior del idioma destino activo devuelve en-GB, sin ninguna acción adicional
            repository.activeTargetLocale() shouldBe LanguageTag("en-GB")
        }

    // Scenario: El desplegable de destino excluye el idioma de origen (spec: settings-screen)
    @Test
    fun `given the device in es-ES when the screen opens then the target options exclude the source language`() =
        runTest {
            // Given: pt-PT, es-ES y en-GB disponibles y el dispositivo en es-ES
            val repository = FakeSettingsRepository(UserSettings(CefrLevel.A1, BatchSize(20)))

            // When: el usuario abre la pantalla de ajustes
            val viewModel = settingsViewModel(
                repository,
                availableTargetLocales = listOf(LanguageTag("pt-PT"), LanguageTag("es-ES"), LanguageTag("en-GB")),
            )
            advanceUntilIdle()

            // Then: las opciones son pt-PT y en-GB
            val state = viewModel.uiState.value.shouldBeInstanceOf<SettingsUiState.Loaded>()
            state.availableTargetLocales shouldBe listOf(LanguageTag("pt-PT"), LanguageTag("en-GB"))
        }

    // Scenario: Elegir un idioma que ha pasado a ser el origen recarga las opciones sin cerrar la app
    @Test
    fun `given the device changed to the chosen language when selecting it then options reload and active is kept`() =
        runTest {
            // Given: ajustes abiertos con el dispositivo en es-ES y pt-PT activo
            val repository = FakeSettingsRepository(UserSettings(CefrLevel.A1, BatchSize(20)))
            val device = FakeDeviceLocaleProvider(LanguageTag("es-ES"))
            val viewModel = settingsViewModel(
                repository,
                availableTargetLocales = listOf(LanguageTag("pt-PT"), LanguageTag("es-ES"), LanguageTag("en-GB")),
                deviceLocale = device,
            )
            advanceUntilIdle()
            device.locale = LanguageTag("en-GB")

            // When: el usuario elige en-GB, que ya es el origen
            viewModel.onAction(SettingsAction.SelectLanguage(LanguageTag("en-GB")))
            advanceUntilIdle()

            // Then: no lanza, el destino activo sigue en pt-PT y las opciones son pt-PT y es-ES
            val state = viewModel.uiState.value.shouldBeInstanceOf<SettingsUiState.Loaded>()
            state.activeTargetLocale shouldBe LanguageTag("pt-PT")
            state.availableTargetLocales shouldBe listOf(LanguageTag("pt-PT"), LanguageTag("es-ES"))
            repository.activeTargetLocale() shouldBe LanguageTag("pt-PT")
        }

    // Scenario: Elegir un nivel CEFR de la lista (spec: settings-screen)
    @Test
    fun `given a cefr level selected action when dispatched then the ui state shows the new level`() = runTest {
        // Given: la pantalla de ajustes abierta con nivel CEFR A1
        val repository = FakeSettingsRepository(UserSettings(CefrLevel.A1, BatchSize(20)))
        val viewModel = settingsViewModel(repository)
        advanceUntilIdle()

        // When: el usuario elige el nivel B1
        viewModel.onAction(SettingsAction.SelectCefrLevel(CefrLevel.B1))

        // Then: la pantalla muestra B1 como nivel CEFR seleccionado
        val state = viewModel.uiState.value.shouldBeInstanceOf<SettingsUiState.Loaded>()
        state.cefrLevel shouldBe CefrLevel.B1
    }

    // Scenarios: N fuera de rango impide guardar / N no numérico impide guardar (spec: settings-screen)
    @Test
    fun `given an invalid batch size text when changed then the ui state is invalid and it is not autosaved`() =
        runTest {
            // Given: la pantalla de ajustes abierta con N igual a 20 guardado
            val repository = FakeSettingsRepository(UserSettings(CefrLevel.A1, BatchSize(20)))
            val viewModel = settingsViewModel(repository)
            advanceUntilIdle()

            // When: el usuario escribe 31 como tamaño de tanda
            viewModel.onAction(SettingsAction.ChangeBatchSizeText("31"))
            advanceUntilIdle()

            // Then: la pantalla indica que el valor no es válido y los ajustes persistidos siguen en N igual a 20
            var state = viewModel.uiState.value.shouldBeInstanceOf<SettingsUiState.Loaded>()
            state.batchSizeText shouldBe "31"
            state.isBatchSizeValid shouldBe false
            repository.settings() shouldBe UserSettings(CefrLevel.A1, BatchSize(20))

            // When: el usuario escribe "veinte" como tamaño de tanda
            viewModel.onAction(SettingsAction.ChangeBatchSizeText("veinte"))
            advanceUntilIdle()

            // Then: la pantalla indica que el valor no es válido y los ajustes persistidos siguen en N igual a 20
            state = viewModel.uiState.value.shouldBeInstanceOf<SettingsUiState.Loaded>()
            state.batchSizeText shouldBe "veinte"
            state.isBatchSizeValid shouldBe false
            repository.settings() shouldBe UserSettings(CefrLevel.A1, BatchSize(20))
        }

    // Scenario: N dentro de rango permite guardar (spec: settings-screen, "Guardado de los ajustes editados")
    @Test
    fun `given a batch size text in range when changed then a later read reflects it immediately`() = runTest {
        // Given: la pantalla de ajustes abierta
        val repository = FakeSettingsRepository(UserSettings(CefrLevel.A1, BatchSize(20)))
        val viewModel = settingsViewModel(repository)
        advanceUntilIdle()

        // When: el usuario escribe 25 como tamaño de tanda
        viewModel.onAction(SettingsAction.ChangeBatchSizeText("25"))
        advanceUntilIdle()

        // Then: la pantalla lo refleja y una lectura posterior de los ajustes devuelve N igual a 25
        val state = viewModel.uiState.value.shouldBeInstanceOf<SettingsUiState.Loaded>()
        state.batchSizeText shouldBe "25"
        state.isBatchSizeValid shouldBe true
        repository.settings() shouldBe UserSettings(CefrLevel.A1, BatchSize(25))
    }

    // Scenario: Guardar persiste el nuevo nivel CEFR y N (spec: settings-screen, "Guardado de los ajustes editados")
    @Test
    fun `given a valid cefr level and batch size chosen when changed then a later read reflects them`() =
        runTest {
            // Given: la pantalla de ajustes abierta con nivel CEFR A1 y N igual a 20 guardados
            val repository = FakeSettingsRepository(UserSettings(CefrLevel.A1, BatchSize(20)))
            val viewModel = settingsViewModel(repository)
            advanceUntilIdle()

            // When: el usuario elige el nivel B2 y escribe 15 como tamaño de tanda
            viewModel.onAction(SettingsAction.SelectCefrLevel(CefrLevel.B2))
            viewModel.onAction(SettingsAction.ChangeBatchSizeText("15"))
            advanceUntilIdle()

            // Then: una lectura posterior de los ajustes devuelve el nivel CEFR B2 y N igual a 15, sin que el
            // usuario confirme ningún guardado
            repository.settings() shouldBe UserSettings(CefrLevel.B2, BatchSize(15))
        }

    // Scenario: Guardar tras cambiar de idioma destino persiste en el idioma destino elegido (spec: settings-screen)
    @Test
    fun `given a different target locale selected when cefr and batch size change then they persist for that locale`() =
        runTest {
            // Given: pt-PT activo con A1/20 por defecto, y en-GB disponible
            val repository = FakeSettingsRepository(UserSettings(CefrLevel.A1, BatchSize(20)))
            val viewModel = settingsViewModel(
                repository,
                availableTargetLocales = listOf(LanguageTag("pt-PT"), LanguageTag("en-GB")),
            )
            advanceUntilIdle()

            // When: el usuario elige en-GB, el nivel B2 y escribe 15 como tamaño de tanda
            viewModel.onAction(SettingsAction.SelectLanguage(LanguageTag("en-GB")))
            advanceUntilIdle()
            viewModel.onAction(SettingsAction.SelectCefrLevel(CefrLevel.B2))
            viewModel.onAction(SettingsAction.ChangeBatchSizeText("15"))
            advanceUntilIdle()

            // Then: una lectura posterior de en-GB devuelve B2/15, pt-PT no cambia y en-GB pasa a ser el activo
            repository.settings(LanguageTag("en-GB")) shouldBe UserSettings(CefrLevel.B2, BatchSize(15))
            repository.settings(LanguageTag("pt-PT")) shouldBe UserSettings(CefrLevel.A1, BatchSize(20))
            repository.activeTargetLocale() shouldBe LanguageTag("en-GB")
        }

    // Scenario: Con un paquete desbloqueado aparece la sección, parte de estado (spec: settings-screen)
    @Test
    fun `given an unlocked pack when the screen opens then the ui state shows the source options`() = runTest {
        // Given: el paquete p1 desbloqueado y un filtro sin exclusiones
        // When: el usuario abre la pantalla de ajustes
        val viewModel = settingsViewModelWithUnlockedPack(FakeSourceFilterRepository())
        advanceUntilIdle()

        // Then: la base y p1 aparecen activadas
        val state = viewModel.uiState.value.shouldBeInstanceOf<SettingsUiState.Loaded>()
        state.sourceOptions shouldBe listOf(
            SourceFilterOption(PhraseSource.Base, packName = null, isActive = true, canDeactivate = true),
            SourceFilterOption(P1, packName = "Viajes", isActive = true, canDeactivate = true),
        )
    }

    // Scenario: Desactivar la base (spec: settings-screen)
    @Test
    fun `given base and pack active when the base is deactivated then it is excluded and the pack is locked on`() =
        runTest {
            // Given: la base y p1 activadas
            val sourceFilter = FakeSourceFilterRepository()
            val viewModel = settingsViewModelWithUnlockedPack(sourceFilter)
            advanceUntilIdle()

            // When: el usuario desactiva la base
            viewModel.onAction(SettingsAction.ToggleSource(PhraseSource.Base, active = false))
            advanceUntilIdle()

            // Then: la base queda desactivada, p1 activada sin poder desactivarse y la base excluida
            val state = viewModel.uiState.value.shouldBeInstanceOf<SettingsUiState.Loaded>()
            state.sourceOptions shouldBe listOf(
                SourceFilterOption(PhraseSource.Base, packName = null, isActive = false, canDeactivate = true),
                SourceFilterOption(P1, packName = "Viajes", isActive = true, canDeactivate = false),
            )
            sourceFilter.excludedSources() shouldBe setOf(PhraseSource.Base)
        }

    // Scenario: Volver a activar la base (spec: settings-screen)
    @Test
    fun `given the base deactivated when it is activated again then nothing is excluded`() = runTest {
        // Given: la base desactivada y p1 activada
        val sourceFilter = FakeSourceFilterRepository(setOf(PhraseSource.Base))
        val viewModel = settingsViewModelWithUnlockedPack(sourceFilter)
        advanceUntilIdle()

        // When: el usuario activa la base
        viewModel.onAction(SettingsAction.ToggleSource(PhraseSource.Base, active = true))
        advanceUntilIdle()

        // Then: ambas quedan activadas y desactivables, sin exclusiones guardadas
        val state = viewModel.uiState.value.shouldBeInstanceOf<SettingsUiState.Loaded>()
        state.sourceOptions shouldBe listOf(
            SourceFilterOption(PhraseSource.Base, packName = null, isActive = true, canDeactivate = true),
            SourceFilterOption(P1, packName = "Viajes", isActive = true, canDeactivate = true),
        )
        sourceFilter.excludedSources() shouldBe emptySet()
    }

    // Scenario: Con un paquete desbloqueado aparece la sección, al volver a entrar (spec: settings-screen)
    @Test
    fun `given the screen loaded without packs when one is unlocked and it resumes then its options appear`() =
        runTest {
            // Given: ajustes cargados sin paquetes desbloqueados
            val sources = sourceFakesWithPack()
            val viewModel = settingsViewModel(
                FakeSettingsRepository(UserSettings(CefrLevel.B1, BatchSize(25))),
                sources = sources,
            )
            advanceUntilIdle()

            // When: se desbloquea p1 y el usuario vuelve a entrar en ajustes
            sources.entitlements.setEntitlements(P1_UNLOCKED)
            viewModel.onAction(SettingsAction.Resume)
            advanceUntilIdle()

            // Then: la base y p1 aparecen activadas
            val state = viewModel.uiState.value.shouldBeInstanceOf<SettingsUiState.Loaded>()
            state.sourceOptions shouldBe listOf(
                SourceFilterOption(PhraseSource.Base, packName = null, isActive = true, canDeactivate = true),
                SourceFilterOption(P1, packName = "Viajes", isActive = true, canDeactivate = true),
            )
        }

    // Scenario: Sin paquetes desbloqueados no hay sección, tras un reembolso (spec: settings-screen)
    @Test
    fun `given an unlocked pack shown when it is refunded and the screen resumes then only the base remains`() =
        runTest {
            // Given: ajustes cargados con p1 desbloqueado
            val sources = sourceFakesWithPack(P1_UNLOCKED)
            val viewModel = settingsViewModel(
                FakeSettingsRepository(UserSettings(CefrLevel.B1, BatchSize(25))),
                sources = sources,
            )
            advanceUntilIdle()

            // When: se reembolsa p1 y el usuario vuelve a entrar en ajustes
            sources.entitlements.setEntitlements(Entitlements.NONE)
            viewModel.onAction(SettingsAction.Resume)
            advanceUntilIdle()

            // Then: solo queda la base, así que la sección no se muestra
            val state = viewModel.uiState.value.shouldBeInstanceOf<SettingsUiState.Loaded>()
            state.sourceOptions shouldBe listOf(
                SourceFilterOption(PhraseSource.Base, packName = null, isActive = true, canDeactivate = false),
            )
        }

    // Scenario: Con un paquete desbloqueado aparece la sección, sin pisar la edición en curso (spec: settings-screen)
    @Test
    fun `given an invalid batch size being edited when the screen resumes then the text is kept`() = runTest {
        // Given: un texto de N no válido en edición
        val viewModel = settingsViewModel(FakeSettingsRepository(UserSettings(CefrLevel.B1, BatchSize(25))))
        advanceUntilIdle()
        viewModel.onAction(SettingsAction.ChangeBatchSizeText("5"))

        // When: el usuario vuelve a entrar en ajustes
        viewModel.onAction(SettingsAction.Resume)
        advanceUntilIdle()

        // Then: el texto sigue en edición y marcado como no válido
        val state = viewModel.uiState.value.shouldBeInstanceOf<SettingsUiState.Loaded>()
        state.batchSizeText shouldBe "5"
        state.isBatchSizeValid shouldBe false
    }

    // Scenario: Con un paquete desbloqueado aparece la sección, con la carga inicial en curso (spec: settings-screen)
    @Test
    fun `given the initial load in progress when a pack is unlocked and it resumes then its options appear`() =
        runTest {
            // Given: la carga inicial detenida después de haber leído los derechos, todavía sin paquetes
            val gate = CompletableDeferred<Unit>()
            var packReads = 0
            val entitlements = FakeEntitlementRepository()
            val viewModel = settingsViewModel(
                FakeSettingsRepository(UserSettings(CefrLevel.B1, BatchSize(25))),
                sources = SourceFakes(
                    packs = object : PackRepository {
                        override suspend fun packs(): List<Pack> {
                            if (packReads++ == 0) gate.await()
                            return listOf(Pack(PackId("p1"), "Viajes"))
                        }
                    },
                    entitlements = entitlements,
                ),
            )
            advanceUntilIdle()

            // When: se desbloquea p1, llega Resume y después termina la carga inicial
            entitlements.setEntitlements(P1_UNLOCKED)
            viewModel.onAction(SettingsAction.Resume)
            advanceUntilIdle()
            gate.complete(Unit)
            advanceUntilIdle()

            // Then: la pantalla no se queda con las fuentes obsoletas
            val state = viewModel.uiState.value.shouldBeInstanceOf<SettingsUiState.Loaded>()
            state.sourceOptions.map { it.source } shouldBe listOf(PhraseSource.Base, P1)
        }

    // Scenario: Registro vacío (spec: settings-screen)
    @Test
    fun `given an empty pack registry when the screen opens then the pack store is not offered`() = runTest {
        // Given: un registro de paquetes vacío
        val repository = FakeSettingsRepository(UserSettings(CefrLevel.B1, BatchSize(25)))

        // When: el usuario abre la pantalla de ajustes
        val viewModel = settingsViewModel(repository, sources = SourceFakes(packs = FakePackRepository()))
        advanceUntilIdle()

        // Then: la tienda de paquetes no se ofrece
        val state = viewModel.uiState.value.shouldBeInstanceOf<SettingsUiState.Loaded>()
        state.showPackStore shouldBe false
    }

    // Scenario: Registro con paquetes (spec: settings-screen)
    @Test
    fun `given a registered pack not unlocked when the screen opens then the pack store is offered`() = runTest {
        // Given: el registro con p1, sin ningún paquete desbloqueado
        val repository = FakeSettingsRepository(UserSettings(CefrLevel.B1, BatchSize(25)))

        // When: el usuario abre la pantalla de ajustes
        val viewModel = settingsViewModel(repository, sources = sourceFakesWithPack())
        advanceUntilIdle()

        // Then: la tienda de paquetes se ofrece
        val state = viewModel.uiState.value.shouldBeInstanceOf<SettingsUiState.Loaded>()
        state.showPackStore shouldBe true
    }

    // Scenario: Activar muestra la hora (spec: settings-screen)
    @Test
    fun `given a never configured reminder when it is enabled then it shows and stores 20 00`() = runTest {
        // Given: la pantalla de ajustes con el recordatorio desactivado, nunca configurado
        val reminders = FakeStudyReminderRepository()
        val viewModel = reminderViewModel(reminders)
        advanceUntilIdle()

        // When: el usuario activa el interruptor
        viewModel.onAction(SettingsAction.ToggleReminder(true))
        advanceUntilIdle()

        // Then: la pantalla muestra las 20:00 y queda guardado como activado a esa hora
        val expected = StudyReminder(enabled = true, time = LocalTime.of(20, 0))
        viewModel.loaded().reminder shouldBe expected
        reminders.reminder() shouldBe expected
    }

    // Scenario: Aceptar una hora nueva (spec: settings-screen)
    @Test
    fun `given a reminder at 20 00 when a new time is chosen then it shows and stores the new time`() = runTest {
        // Given: el recordatorio activado a las 20:00
        val reminders = FakeStudyReminderRepository(StudyReminder(enabled = true, time = LocalTime.of(20, 0)))
        val viewModel = reminderViewModel(reminders)
        advanceUntilIdle()

        // When: el usuario elige las 07:30
        viewModel.onAction(SettingsAction.ChangeReminderTime(LocalTime.of(7, 30)))
        advanceUntilIdle()

        // Then: la pantalla muestra 07:30 y queda guardada esa hora
        viewModel.loaded().reminder shouldBe MORNING_REMINDER
        reminders.reminder() shouldBe MORNING_REMINDER
    }

    // Scenario: Cambiar de idioma destino no cambia el recordatorio (spec: settings-screen)
    @Test
    fun `given a reminder at 07 30 when another target language is selected then the reminder is kept`() = runTest {
        // Given: el recordatorio activado a las 07:30 y dos idiomas destino disponibles
        val viewModel = settingsViewModel(
            FakeSettingsRepository(),
            availableTargetLocales = listOf(LanguageTag("pt-PT"), LanguageTag("en-GB")),
            reminders = ReminderFakes(FakeStudyReminderRepository(MORNING_REMINDER)),
        )
        advanceUntilIdle()

        // When: el usuario elige otro idioma destino
        viewModel.onAction(SettingsAction.SelectLanguage(LanguageTag("en-GB")))
        advanceUntilIdle()

        // Then: el recordatorio sigue activado a las 07:30
        viewModel.loaded().reminder shouldBe MORNING_REMINDER
    }

    // Scenario: Desactivar conserva la hora (spec: study-reminder)
    @Test
    fun `given a reminder at 07 30 when it is disabled then a later read keeps the time`() = runTest {
        // Given: el recordatorio activado a las 07:30
        val reminders = FakeStudyReminderRepository(MORNING_REMINDER)
        val viewModel = reminderViewModel(reminders)
        advanceUntilIdle()

        // When: el usuario lo desactiva
        viewModel.onAction(SettingsAction.ToggleReminder(false))
        advanceUntilIdle()

        // Then: una lectura posterior devuelve desactivado y 07:30
        val expected = StudyReminder(enabled = false, time = LocalTime.of(7, 30))
        viewModel.loaded().reminder shouldBe expected
        reminders.reminder() shouldBe expected
    }

    // Scenario: Recordatorio desactivado sin aviso (spec: settings-screen)
    @Test
    fun `given a disabled reminder and blocked notifications when the screen opens then there is no warning`() =
        runTest {
            // Given: el recordatorio desactivado y las notificaciones bloqueadas
            // When: el usuario abre la pantalla de ajustes
            val viewModel = reminderViewModel(
                FakeStudyReminderRepository(),
                FakeReminderNotifier(allowed = false),
            )
            advanceUntilIdle()

            // Then: no hay aviso
            viewModel.loaded().notificationsBlocked shouldBe false
        }

    // Scenario: Volver con las notificaciones permitidas (spec: settings-screen)
    @Test
    fun `given the blocked warning when notifications are allowed and it resumes then the warning goes away`() =
        runTest {
            // Given: el recordatorio activado con las notificaciones bloqueadas
            val notifier = FakeReminderNotifier(allowed = false)
            val viewModel = reminderViewModel(FakeStudyReminderRepository(MORNING_REMINDER), notifier)
            advanceUntilIdle()
            viewModel.loaded().notificationsBlocked shouldBe true

            // When: el usuario las permite en los ajustes del sistema y vuelve a la app
            notifier.allowed = true
            viewModel.onAction(SettingsAction.Resume)
            advanceUntilIdle()

            // Then: el aviso desaparece y el recordatorio sigue activado
            viewModel.loaded().notificationsBlocked shouldBe false
            viewModel.loaded().reminder shouldBe MORNING_REMINDER
        }

    // Scenario: Permiso denegado (spec: settings-screen): activar con las notificaciones bloqueadas avisa
    @Test
    fun `given blocked notifications when the reminder is enabled then the warning appears`() = runTest {
        // Given: el recordatorio desactivado y las notificaciones bloqueadas
        val viewModel = reminderViewModel(FakeStudyReminderRepository(), FakeReminderNotifier(allowed = false))
        advanceUntilIdle()

        // When: el usuario activa el recordatorio
        viewModel.onAction(SettingsAction.ToggleReminder(true))
        advanceUntilIdle()

        // Then: sigue activado y aparece el aviso
        viewModel.loaded().reminder.enabled shouldBe true
        viewModel.loaded().notificationsBlocked shouldBe true
    }

    // Scenario: Activar muestra la hora (spec: settings-screen), con el guardado todavía en curso (design D7)
    @Test
    fun `given a save in progress when the screen resumes then the reminder stays enabled`() = runTest {
        // Given: un guardado que no termina
        val gate = CompletableDeferred<Unit>()
        val stored = FakeStudyReminderRepository()
        val viewModel = reminderViewModel(
            object : StudyReminderRepository by stored {
                override suspend fun save(reminder: StudyReminder) {
                    gate.await()
                    stored.save(reminder)
                }
            },
        )
        advanceUntilIdle()

        // When: el usuario activa el recordatorio y la pantalla envía Resume antes de que se guarde
        viewModel.onAction(SettingsAction.ToggleReminder(true))
        viewModel.onAction(SettingsAction.Resume)
        advanceUntilIdle()

        // Then: el interruptor sigue activado
        viewModel.loaded().reminder.enabled shouldBe true
        gate.complete(Unit)
    }

    private fun reminderViewModel(
        reminders: StudyReminderRepository,
        notifier: FakeReminderNotifier = FakeReminderNotifier(),
    ): SettingsViewModel =
        settingsViewModel(FakeSettingsRepository(), reminders = ReminderFakes(reminders, notifier))

    private fun SettingsViewModel.loaded(): SettingsUiState.Loaded =
        uiState.value.shouldBeInstanceOf<SettingsUiState.Loaded>()

    private fun sourceFakesWithPack(entitlements: Entitlements = Entitlements.NONE): SourceFakes = SourceFakes(
        packs = FakePackRepository(listOf(Pack(PackId("p1"), "Viajes"))),
        entitlements = FakeEntitlementRepository(entitlements),
    )

    private fun settingsViewModelWithUnlockedPack(sourceFilter: FakeSourceFilterRepository): SettingsViewModel =
        settingsViewModel(
            FakeSettingsRepository(UserSettings(CefrLevel.B1, BatchSize(25))),
            sources = SourceFakes(
                packs = FakePackRepository(listOf(Pack(PackId("p1"), "Viajes"))),
                entitlements = FakeEntitlementRepository(P1_UNLOCKED),
                filter = sourceFilter,
            ),
        )

    private companion object {
        val MORNING_REMINDER = StudyReminder(enabled = true, time = LocalTime.of(7, 30))
        val P1 = PhraseSource.Pack(PackId("p1"))
        val P1_UNLOCKED = Entitlements(unlocked = setOf(PackId("p1")), pending = emptySet())
    }
}
