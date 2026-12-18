package com.example.data.local

import com.example.domain.model.LegacySummary
import com.example.domain.model.LifeState
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

object LifeJsonCodec {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val lifeAdapter = moshi.adapter(LifeState::class.java)
    private val legacyAdapter = moshi.adapter(LegacySummary::class.java)

    fun encodeLife(state: LifeState): String = lifeAdapter.toJson(state)
    fun decodeLife(json: String): LifeState? = runCatching { lifeAdapter.fromJson(json) }.getOrNull()

    fun encodeLegacy(summary: LegacySummary): String = legacyAdapter.toJson(summary)
    fun decodeLegacy(json: String): LegacySummary? = runCatching { legacyAdapter.fromJson(json) }.getOrNull()
}
