package com.sumanonline.sumanmovies.tv.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.sumanonline.sumanmovies.tv.data.models.StreamingServer

class ServerSelectionManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("sumanmovies_server_prefs", Context.MODE_PRIVATE)

    fun hasSavedSelection(mediaId: String): Boolean {
        return !prefs.getString("server_$mediaId", null).isNullOrBlank()
    }

    fun getSelectedServer(mediaId: String): StreamingServer {
        val saved = prefs.getString("server_$mediaId", null) ?: return StreamingServer.MOVIEBOX
        return StreamingServer.fromId(saved)
    }

    fun setSelectedServer(mediaId: String, server: StreamingServer) {
        prefs.edit().putString("server_$mediaId", server.id).apply()
    }

    fun clearSelection(mediaId: String) {
        prefs.edit().remove("server_$mediaId").apply()
    }

    fun getAllSelections(): Map<String, String> {
        val result = mutableMapOf<String, String>()
        for ((key, value) in prefs.all) {
            if (key.startsWith("server_") && value is String && value.isNotBlank()) {
                result[key.removePrefix("server_")] = value
            }
        }
        return result
    }

    fun setSelectedServerId(mediaId: String, serverId: String) {
        prefs.edit().putString("server_$mediaId", serverId).apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }
}
