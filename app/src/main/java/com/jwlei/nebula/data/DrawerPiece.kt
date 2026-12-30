package com.jwlei.nebula.data

import kotlinx.serialization.Serializable

// Nebula: what stands down the app drawer, for its order (ui/DrawerStack).
@Serializable
enum class DrawerPiece { SEARCH, TABS, APPS, DOCK }
