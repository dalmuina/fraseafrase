package com.dalmuina.fraseafrase.core.data.di

import javax.inject.Qualifier

/**
 * Qualifier of the `CoroutineScope` that lives as long as the app, for work that must outlive its caller. Its provider
 * lives in `:app`, the only module that knows the implementations (ADR-0010).
 */
@Qualifier
@Retention(AnnotationRetention.RUNTIME)
annotation class ApplicationScope
