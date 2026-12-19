package com.example.data.local

import com.example.domain.engine.SimulationCatalog
import com.example.domain.model.LegacySummary
import com.example.domain.model.LifeState
import com.squareup.moshi.Moshi

object LifeJsonCodec {
    private val moshi: Moshi = Moshi.Builder().build()

    private val lifeAdapter = moshi.adapter(LifeState::class.java)
    private val legacyAdapter = moshi.adapter(LegacySummary::class.java)

    fun encodeLife(state: LifeState): String = lifeAdapter.toJson(state)

    fun decodeLife(json: String): LifeState? = runCatching {
        val decoded = lifeAdapter.fromJson(json) ?: return@runCatching null
        val canonicalCountry = SimulationCatalog.countries.firstOrNull {
            it.code.equals(decoded.country.code, ignoreCase = true)
        }
        if (canonicalCountry != null && decoded.country != canonicalCountry) {
            decoded.copy(country = canonicalCountry)
        } else {
            decoded
        }
    }.getOrNull()

    fun encodeLegacy(summary: LegacySummary): String = legacyAdapter.toJson(summary)
    fun decodeLegacy(json: String): LegacySummary? = runCatching { legacyAdapter.fromJson(json) }.getOrNull()
}
