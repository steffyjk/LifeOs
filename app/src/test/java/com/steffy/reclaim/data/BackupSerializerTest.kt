package com.steffy.reclaim.data

import com.steffy.reclaim.data.coach.BackupData
import com.steffy.reclaim.data.coach.BackupFormatException
import com.steffy.reclaim.data.coach.BackupSerializer
import com.steffy.reclaim.database.DailyHealthLogEntity
import com.steffy.reclaim.database.HealthCoachProfileEntity
import com.steffy.reclaim.database.MealEntryEntity
import com.steffy.reclaim.database.WeightEntryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupSerializerTest {

    @Test
    fun v7SerializeAndParseRoundTrip() {
        val profile = HealthCoachProfileEntity(
            onboardingCompleted = true,
            name = "Sam",
            sex = "FEMALE",
            age = 29,
            heightCm = 160.0,
            startingWeightKg = 75.0,
            currentWeightKg = 72.0,
            targetWeightKg = 62.0,
            durationMonths = 5,
            journeyStartEpochDay = 20_700L,
            dietType = "PURE_VEG",
            mealPattern = "THREE_CLEAN_MEALS",
            foodEnvironment = "HOME_COOKED",
            activityLevel = "LIGHT",
            jointFilter = "LOW_IMPACT",
            wakeTime = "06:30",
            sleepTime = "22:45",
            wakeMinutes = 390,
            sleepMinutes = 1365,
            cutoutsCsv = "ZERO_SUGAR",
            coachStyle = "CALM",
            dailyCalories = 1400,
            dailyProteinG = 90,
            dailyWaterMl = 2750,
            dailyStepsTarget = 8500,
            dailySleepHours = 7.5,
            weeklyOnPlateDays = 6,
            paceKgPerWeek = 0.6,
        )
        val log = DailyHealthLogEntity(
            epochDay = 20_783L,
            stepsCount = 9000,
            waterMl = 2500,
            breakfastDone = true,
            lunchDone = true,
            dinnerDone = false,
            mealNotes = "Dal roti",
            sleepHours = 7.5,
            workoutDone = true,
            sugarFree = true,
            noJunk = true,
            noLateEating = false,
            submittedAt = 1_700_000_000_000L,
            moodScore = 4,
            nightNote = "Good day",
            highProteinDone = true,
            isLocked = true,
        )
        val data = BackupData(
            schemaVersion = 7,
            profile = profile,
            logs = listOf(log),
            weights = listOf(WeightEntryEntity("w1", 72.0, 1_700_000_000_000L, 1_700_000_000_000L)),
            mealEntries = listOf(
                MealEntryEntity("m1", 20_783L, 1, "f_001", "Roti", "1 roti", 2.0, 208, 6.0, 40.0, 3.0, 123L),
            ),
        )
        val json = BackupSerializer.serialize(data, 1_700_000_000_000L)
        val parsed = BackupSerializer.parse(json)
        assertEquals(7, parsed.schemaVersion)
        assertNotNull(parsed.profile)
        assertEquals(390, parsed.profile!!.wakeMinutes)
        assertEquals(1365, parsed.profile.sleepMinutes)
        assertTrue(parsed.logs.single().highProteinDone)
        assertTrue(parsed.logs.single().isLocked)
        assertEquals(1, parsed.mealEntries.size)
        assertEquals(72.0, parsed.weights.single().weightKg, 0.001)
    }

    @Test
    fun v4BackupImportsWithDefaultNewColumns() {
        val v4 = """
            {
              "schemaVersion": 4,
              "appId": "com.steffy.reclaim",
              "healthCoachProfile": {
                "onboardingCompleted": true, "name": "A", "sex": "MALE", "age": 30,
                "heightCm": 175.0, "startingWeightKg": 90.0, "currentWeightKg": 88.0,
                "targetWeightKg": 75.0, "durationMonths": 4, "journeyStartEpochDay": 20700,
                "dietType": "PURE_VEG", "mealPattern": "THREE_CLEAN_MEALS",
                "foodEnvironment": "HOME_COOKED", "activityLevel": "LIGHT",
                "jointFilter": "STANDARD", "wakeTime": "07:15", "sleepTime": "23:15",
                "cutoutsCsv": "ZERO_SUGAR", "coachStyle": "DIRECT",
                "dailyCalories": 1600, "dailyProteinG": 95, "dailyWaterMl": 3000,
                "dailyStepsTarget": 8500, "dailySleepHours": 7.5, "weeklyOnPlateDays": 6,
                "paceKgPerWeek": 0.75
              },
              "dailyHealthLogs": [
                {"epochDay": 20710, "stepsCount": 1000, "waterMl": 500, "breakfastDone": false,
                 "lunchDone": false, "dinnerDone": false, "mealNotes": "", "sleepHours": 7.0,
                 "workoutDone": false, "sugarFree": false, "noJunk": false, "noLateEating": false,
                 "submittedAt": null, "moodScore": 4, "nightNote": ""}
              ],
              "weightEntries": [
                {"id": "w", "weightKg": 88.0, "recordedAt": 1700000000000, "createdAt": 1700000000000}
              ]
            }
        """.trimIndent()
        val parsed = BackupSerializer.parse(v4)
        assertEquals(4, parsed.schemaVersion)
        assertEquals(7 * 60 + 15, parsed.profile!!.wakeMinutes)
        assertEquals(23 * 60 + 15, parsed.profile.sleepMinutes)
        assertTrue(parsed.logs.single().highProteinDone.not())
        assertTrue(parsed.logs.single().isLocked.not())
        assertEquals(1, parsed.weights.size)
    }

    @Test(expected = BackupFormatException::class)
    fun rejectsForeignAppBackup() {
        BackupSerializer.parse("""{"schemaVersion":4,"appId":"com.other.app"}""")
    }
}
