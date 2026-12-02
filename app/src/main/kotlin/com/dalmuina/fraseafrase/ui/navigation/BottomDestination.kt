package com.dalmuina.fraseafrase.ui.navigation

/**
 * Destinos de la barra de navegación inferior (design.md - Decisions, "Barra de navegación
 * inferior en `:app`"). Solo `:app` conoce las tres features (ADR-0010). Es un `enum` para que
 * `rememberSaveable` lo guarde sin `Saver` (fix-navigation-saveable, design D2).
 */
enum class BottomDestination {
    Practice,
    Progress,
    Settings,
}
