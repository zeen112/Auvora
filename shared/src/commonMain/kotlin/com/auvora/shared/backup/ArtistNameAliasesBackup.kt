package com.auvora.shared.backup

import com.auvora.shared.constants.ArtistNameAliasesJsonKey
import com.auvora.shared.settings.ArtistNameAliases
import com.auvora.shared.settings.PortableSetting
import com.auvora.shared.settings.PortableSettings
import com.auvora.shared.settings.SettingType
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

fun PortableSettings?.withLegacyArtistNameAliases(serialized: String): PortableSettings {
    val aliases = ArtistNameAliases.deserialize(serialized)
    val settings = this ?: PortableSettings(entries = emptyList())
    return settings.copy(
        entries =
            settings.entries.filterNot { it.key == ArtistNameAliasesJsonKey } +
                PortableSetting(ArtistNameAliasesJsonKey, SettingType.STRING, Json.encodeToString(aliases)),
    )
}
