package com.kreativekoala.lullabyhaven.audio

import android.content.Context

/** Keeps the last mix across process death so bedtime does not start from an empty mixer. */
interface MixStore {
    fun load(): Map<SoundKind, Float>
    fun save(levels: Map<SoundKind, Float>)

    companion object {
        /** "KIND=level;KIND=level" */
        fun encode(levels: Map<SoundKind, Float>): String =
            levels.entries.joinToString(";") { (k, v) -> "${k.name}=$v" }

        /** Unknown kinds and unparsable values are dropped; levels are clamped like the mixer does. */
        fun decode(raw: String?): Map<SoundKind, Float> {
            if (raw.isNullOrBlank()) return emptyMap()
            var state = MixerState()
            for (part in raw.split(';')) {
                val (name, value) = part.split('=', limit = 2).takeIf { it.size == 2 } ?: continue
                val kind = runCatching { SoundKind.valueOf(name.trim()) }.getOrNull() ?: continue
                val level = value.trim().toFloatOrNull()?.takeIf { it.isFinite() } ?: continue
                state = state.withLevel(kind, level)
            }
            return state.levels
        }
    }
}

class PrefsMixStore(context: Context) : MixStore {
    private val prefs = context.getSharedPreferences("lullaby_haven_mix", Context.MODE_PRIVATE)
    override fun load() = MixStore.decode(prefs.getString(KEY, null))
    override fun save(levels: Map<SoundKind, Float>) { prefs.edit().putString(KEY, MixStore.encode(levels)).apply() }

    private companion object { const val KEY = "levels" }
}
