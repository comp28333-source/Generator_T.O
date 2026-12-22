package com.blik.generatorto

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate

object GenStorage {
    private const val PREFS_NAME = "generator_to_prefs"
    private const val KEY_MODEL = "gen_model_v1"
    private const val KEY_TO_DEDUP = "to_notif_dedup_v1"
    private const val KEY_FUEL_DEDUP = "fuel_notif_dedup_v1"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun loadModel(context: Context): GenModel {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_MODEL, null) ?: return defaultModel()
        return try {
            json.decodeFromString<GenModel>(raw)
        } catch (_: Exception) {
            defaultModel()
        }
    }

    fun saveModel(context: Context, model: GenModel) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_MODEL, json.encodeToString(model)).apply()
    }

    fun defaultModel(): GenModel {
        val today = LocalDate.now().toString()
        return GenModel(toDate = today, fuelDate = today)
    }

    fun shouldSendToNotif(context: Context, dedupKey: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_TO_DEDUP, null) != dedupKey
    }

    fun markToNotifSent(context: Context, dedupKey: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_TO_DEDUP, dedupKey).apply()
    }

    fun shouldSendFuelNotif(context: Context, dedupKey: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_FUEL_DEDUP, null) != dedupKey
    }

    fun markFuelNotifSent(context: Context, dedupKey: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_FUEL_DEDUP, dedupKey).apply()
    }
}
