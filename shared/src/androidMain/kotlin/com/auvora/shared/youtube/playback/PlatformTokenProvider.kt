package com.auvora.shared.youtube.playback

import com.auvora.innertubex.extraction.TokenProvider

@Suppress("FunctionName")
actual fun PlatformTokenProvider(): TokenProvider = AndroidTokenProvider(AndroidContextProvider.applicationContext)
