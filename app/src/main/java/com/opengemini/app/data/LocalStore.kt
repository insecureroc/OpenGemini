package com.opengemini.app.data

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class LocalStore(context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val storage = File(context.filesDir, "opengemini_data.json")

    fun load(): AppStateSnapshot {
        if (!storage.exists()) return AppStateSnapshot()
        return runCatching {
            val content = storage.readText()
            if (content.isBlank()) AppStateSnapshot()
            else json.decodeFromString<AppStateSnapshot>(content)
        }.getOrDefault(AppStateSnapshot())
    }

    fun save(snapshot: AppStateSnapshot) {
        runCatching {
            val encoded = json.encodeToString(snapshot)
            val temp = File(storage.parentFile, "opengemini_data.tmp")
            temp.writeText(encoded)
            if (!temp.renameTo(storage)) {
                storage.writeText(encoded)
                temp.delete()
            }
        }
    }
}
