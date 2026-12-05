package com.auvora.shared.db

fun interface OfflineSongAvailability {
    suspend fun songIds(): Set<String>
}
