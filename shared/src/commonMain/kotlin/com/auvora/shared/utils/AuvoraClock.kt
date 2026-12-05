package com.auvora.shared.utils

import kotlin.time.Clock

object AuvoraClock {
    fun nowMs(): Long = Clock.System.now().toEpochMilliseconds()
}
