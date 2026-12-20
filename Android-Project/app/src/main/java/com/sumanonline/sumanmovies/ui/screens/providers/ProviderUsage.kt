package com.sumanonline.sumanmovies.ui.screens.providers

import android.content.Context

internal class ProviderUsage(context: Context) {
    private val prefs = context.getSharedPreferences("provider_usage", Context.MODE_PRIVATE)
    val ranking = ProviderRanking(prefs.all)

    fun recordProvider(id: String) = increment("provider:$id")

    fun recordFilter(filter: String) {
        if (filter != "All") increment("filter:$filter")
    }

    // Clicks run on the main thread. apply updates memory immediately and writes asynchronously.
    private fun increment(key: String) {
        val count = prefs.getLong(key, 0L)
        if (count < Long.MAX_VALUE) prefs.edit().putLong(key, count + 1).apply()
    }
}

internal class ProviderRanking(private val counts: Map<String, *>) {
    private fun count(key: String) = counts[key] as? Long ?: 0L

    // Stable sorting preserves the catalog order for ties and first-time users.
    fun <T> providers(items: List<T>, id: (T) -> String): List<T> =
        items.sortedByDescending { count("provider:${id(it)}") }

    fun filters(categories: List<String>): List<String> =
        listOf("All") + categories.sortedByDescending { count("filter:$it") }
}
