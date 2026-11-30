package com.fitgoblin

import org.junit.Assert.*
import org.junit.Test

class SavedFoodTest {
    @Test fun wholeMealKeepsMissingMacrosUnknown() {
        val food = listOf(
            HealthEntry(day = 1, recordedAt = 1, kind = HealthKind.Food, amount = 300.0, note = "Rice", protein = 10.0, carbs = 40.0),
            HealthEntry(day = 1, recordedAt = 2, kind = HealthKind.Food, amount = 200.0, note = "Egg", protein = 5.0, fat = 7.0),
        )
        val meal = savedMealFrom(food)
        assertEquals(500.0, meal.calories, 0.001)
        assertEquals(15.0, meal.protein!!, 0.001)
        assertNull(meal.carbs)
        assertNull(meal.fat)
    }
}
