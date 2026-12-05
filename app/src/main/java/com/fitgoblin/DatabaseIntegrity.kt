package com.fitgoblin

internal fun verifyDatabaseIntegrity(database: FitGoblinDatabase) {
    database.openHelper.readableDatabase.query("PRAGMA quick_check(1)").use { cursor ->
        check(cursor.moveToFirst() && cursor.getString(0) == "ok" && !cursor.moveToNext()) {
            "Local database integrity check failed"
        }
    }
}
