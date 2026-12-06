package com.gatobolso.incus_admin.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class AppThemeMode(val label: String) {
    SYSTEM("Seguir al sistema (por defecto)"),
    LIGHT("Claro"),
    DARK("Oscuro")
}
