package com.jimbo.fit.core.database

import androidx.room.migration.Migration

const val JIMBO_DATABASE_VERSION = 1

/**
 * Explicit migrations only. Never enable destructive migration in production:
 * workout history, body records and attendance events must survive upgrades.
 *
 * Phase 1 ships the initial schema, so there are no migrations yet. Every future
 * schema change MUST add a tested Migration here and bump JIMBO_DATABASE_VERSION.
 */
val ALL_MIGRATIONS: Array<Migration> = emptyArray()
