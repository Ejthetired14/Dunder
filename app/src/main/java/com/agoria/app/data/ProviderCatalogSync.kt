package com.agoria.app.data

import com.agoria.app.core.ProviderCatalog
import com.agoria.app.util.Time

/**
 * Keeps the installed providers aligned with [ProviderCatalog]: rows for providers that no
 * longer exist in the catalog are removed, and missing ones are inserted with catalog defaults.
 * Existing rows are never mutated, so user-configured keys, enabled state, priority and model
 * survive upgrades.
 */
suspend fun syncProviderCatalog(db: AppDatabase) {
    val existing = db.providerDao().getAll().associateBy { it.id }
    existing.keys
        .filter { ProviderCatalog.byId[it] == null }
        .forEach { db.providerDao().delete(it) }

    val now = Time.now()
    ProviderCatalog.all.forEach { spec ->
        if (existing[spec.id] == null) {
            db.providerDao().insert(
                ProviderEntity(
                    id = spec.id,
                    enabled = spec.id in ProviderCatalog.defaultEnabledIds,
                    priority = ProviderCatalog.defaultPriority(spec.id),
                    model = spec.defaultModel,
                    apiKeyEnc = null,
                    extra = null,
                    lastStatus = "untested",
                    lastLatencyMs = null,
                    lastError = null,
                    updatedAt = now,
                ),
            )
        }
    }
}
