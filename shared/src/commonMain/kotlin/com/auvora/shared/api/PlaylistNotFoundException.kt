package com.auvora.shared.api

class PlaylistNotFoundException(
    val playlistId: String,
) : Exception()
