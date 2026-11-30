package com.fitgoblin

import com.google.gson.GsonBuilder
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.time.LocalDate
import java.time.ZoneId

internal const val MAX_BACKUP_BYTES = 16 * 1024 * 1024
private val backupGson = GsonBuilder().serializeNulls().create()

internal fun encodeBackup(records: Records): String {
    requireNotNull(records.profile)
    val root = JsonObject().apply {
        addProperty("format", "fitgoblin-backup")
        addProperty("version", 1)
        add("records", backupGson.toJsonTree(records))
    }
    return backupGson.toJson(root).also { require(it.toByteArray(Charsets.UTF_8).size <= MAX_BACKUP_BYTES) }
}

private fun checkFields(obj: JsonObject, spec: Map<String, String>) {
    spec.forEach { (name, description) ->
        require(obj.has(name)) { "Missing field" }
        val value = obj.get(name)
        if (value.isJsonNull && description.endsWith('?')) return@forEach
        require(value.isJsonPrimitive) { "Invalid field" }
        val primitive = value.asJsonPrimitive
        when (description.removeSuffix("?")) {
            "string" -> require(primitive.isString && primitive.asString.length <= 4096)
            "bool" -> require(primitive.isBoolean)
            "number" -> require(primitive.isNumber && primitive.asDouble.isFinite())
            "int" -> {
                require(primitive.isNumber)
                primitive.asBigDecimal.toBigIntegerExact().intValueExact()
            }
            "long" -> {
                require(primitive.isNumber)
                primitive.asBigDecimal.toBigIntegerExact().longValueExact()
            }
            else -> error("Unknown field type")
        }
    }
}

private fun checkArray(root: JsonObject, name: String, spec: Map<String, String>): List<JsonElement> {
    require(root.has(name) && root.get(name).isJsonArray)
    val list = root.getAsJsonArray(name).toList()
    require(list.size <= 200_000)
    list.forEach { require(it.isJsonObject); checkFields(it.asJsonObject, spec) }
    return list
}

internal fun decodeBackup(text: String): Records {
    require(text.toByteArray(Charsets.UTF_8).size <= MAX_BACKUP_BYTES)
    val root = JsonParser.parseString(text).asJsonObject
    checkFields(root, mapOf("format" to "string", "version" to "int"))
    require(root.get("format").asString == "fitgoblin-backup" && root.get("version").asInt == 1)
    val obj = root.getAsJsonObject("records")
    val profile = obj.getAsJsonObject("profile")
    checkFields(profile, mapOf("id" to "int", "name" to "string", "imperial" to "bool", "trackWeight" to "bool",
        "goalKg" to "number?", "waterTargetMl" to "int?", "calorieTargetKcal" to "int?", "heightCm" to "number?",
        "ageYears" to "int?", "estimateSex" to "string?", "activityLevel" to "string?", "cyclingSpeedKmh" to "number?", "defaultBikeKind" to "string?"))
    val common = mapOf("id" to "long", "day" to "long", "recordedAt" to "long")
    checkArray(obj, "weights", common + mapOf("kg" to "number", "zoneId" to "string", "notes" to "string"))
    checkArray(obj, "water", common + mapOf("milliliters" to "int"))
    checkArray(obj, "activities", common + mapOf("kind" to "string", "minutes" to "int", "notes" to "string", "distanceKm" to "number?", "speedKmh" to "number?"))
    checkArray(obj, "health", common + mapOf("kind" to "string", "amount" to "number", "note" to "string", "protein" to "number?", "carbs" to "number?", "fat" to "number?"))
    checkArray(obj, "savedFoods", mapOf("id" to "long", "name" to "string", "calories" to "number", "protein" to "number?", "carbs" to "number?", "fat" to "number?"))
    val records = backupGson.fromJson(obj, Records::class.java)
    require(records.profile?.id == 1)
    fun ids(ids: List<Long>) { require(ids.all { it > 0 } && ids.distinct().size == ids.size) }
    ids(records.weights.map { it.id }); ids(records.water.map { it.id }); ids(records.activities.map { it.id })
    ids(records.health.map { it.id }); ids(records.savedFoods.map { it.id })
    fun day(value: Long) { LocalDate.ofEpochDay(value) }
    records.weights.forEach { day(it.day); require(it.kg > 0); ZoneId.of(it.zoneId) }
    records.water.forEach { day(it.day); require(it.milliliters > 0) }
    records.activities.forEach { day(it.day); requireNotNull(it.kind); require(it.minutes in 0..1440); require(it.distanceKm == null || it.distanceKm > 0); require(it.speedKmh == null || it.speedKmh in 1.0..100.0) }
    records.health.forEach { day(it.day); requireNotNull(it.kind); require(it.amount >= 0); require(listOfNotNull(it.protein, it.carbs, it.fat).all { v -> v >= 0 }) }
    records.savedFoods.forEach { require(it.name.isNotBlank() && it.calories >= 0); require(listOfNotNull(it.protein, it.carbs, it.fat).all { v -> v >= 0 }) }
    return records
}
