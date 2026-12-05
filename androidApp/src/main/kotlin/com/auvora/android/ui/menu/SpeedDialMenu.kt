package com.auvora.android.ui.menu

import androidx.compose.runtime.Composable
import com.auvora.shared.db.MusicDatabase
import com.auvora.shared.model.YTItem
import com.auvora.shared.ui.menu.SpeedDialToggle
import org.koin.compose.koinInject
import com.auvora.shared.ui.menu.rememberSpeedDialToggle as rememberSharedSpeedDialToggle

@Composable
internal fun rememberSpeedDialToggle(item: YTItem): SpeedDialToggle = rememberSharedSpeedDialToggle(item, koinInject<MusicDatabase>())
