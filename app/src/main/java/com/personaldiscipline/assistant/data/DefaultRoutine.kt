package com.personaldiscipline.assistant.data

object DefaultRoutine {
    const val EARLY_MORNING = "Early Morning"
    const val AFTER_SCHOOL = "After School"
    const val EVENING = "Evening"
    const val NIGHT = "Night"

    val tasks = listOf(
        TaskDefinition(title = "Wake Up", section = EARLY_MORNING, scheduledTime = "04:00", sortOrder = 0, category = "Routine"),
        TaskDefinition(title = "Water + Garlic", section = EARLY_MORNING, sortOrder = 1, category = "Health"),
        TaskDefinition(title = "Tahajjud + Stretching", section = EARLY_MORNING, sortOrder = 2, category = "Prayer"),
        TaskDefinition(title = "Holy Quran Recitation", section = EARLY_MORNING, sortOrder = 3, category = "Spiritual"),
        TaskDefinition(title = "Fajr Prayer", section = EARLY_MORNING, sortOrder = 4, category = "Prayer"),
        TaskDefinition(title = "Healthy Milkshake", section = EARLY_MORNING, sortOrder = 5, category = "Nutrition"),
        TaskDefinition(title = "Meditation", section = EARLY_MORNING, sortOrder = 6, category = "Wellbeing"),
        TaskDefinition(title = "Brush Teeth", section = EARLY_MORNING, sortOrder = 7, category = "Personal care"),
        TaskDefinition(title = "Morning Wazaif", section = EARLY_MORNING, sortOrder = 8, category = "Spiritual"),
        TaskDefinition(title = "Breakfast", section = EARLY_MORNING, sortOrder = 9, category = "Nutrition"),
        TaskDefinition(title = "Face Wash + Miswak", section = EARLY_MORNING, sortOrder = 10, category = "Personal care"),
        TaskDefinition(title = "Get Ready for School", section = EARLY_MORNING, sortOrder = 11, category = "Routine"),
        TaskDefinition(title = "Zuhr Prayer", section = AFTER_SCHOOL, sortOrder = 12, category = "Prayer"),
        TaskDefinition(title = "Lunch", section = AFTER_SCHOOL, sortOrder = 13, category = "Nutrition"),
        TaskDefinition(title = "Surah Al-Fath", section = AFTER_SCHOOL, sortOrder = 14, category = "Spiritual"),
        TaskDefinition(title = "Afternoon Sleep", description = "1.5 hours or more", section = AFTER_SCHOOL, sortOrder = 15, category = "Wellbeing", durationMinutes = 90),
        TaskDefinition(title = "Asr Prayer + Evening Wazaif", section = EVENING, sortOrder = 16, category = "Prayer"),
        TaskDefinition(title = "Prepare for Gym + Pre-Workout Shake", section = EVENING, sortOrder = 17, category = "Fitness"),
        TaskDefinition(title = "Gym Workout", section = EVENING, sortOrder = 18, category = "Fitness"),
        TaskDefinition(title = "Maghrib Prayer", section = EVENING, sortOrder = 19, category = "Prayer"),
        TaskDefinition(title = "Surah Al-Waqiah", section = EVENING, sortOrder = 20, category = "Spiritual"),
        TaskDefinition(title = "Post-Workout Meal", description = "2 boiled eggs", section = EVENING, sortOrder = 21, category = "Nutrition"),
        TaskDefinition(title = "Healthy Meal", section = EVENING, sortOrder = 22, category = "Nutrition"),
        TaskDefinition(title = "Isha Prayer", section = NIGHT, sortOrder = 23, category = "Prayer"),
        TaskDefinition(title = "Surah Al-Mulk", section = NIGHT, sortOrder = 24, category = "Spiritual"),
        TaskDefinition(title = "Sleep", section = NIGHT, scheduledTime = "21:00", sortOrder = 25, category = "Wellbeing")
    )

    val sections = listOf(EARLY_MORNING, AFTER_SCHOOL, EVENING, NIGHT)
}

data class TrainingDay(val day: Int, val title: String, val restDay: Boolean)

object TrainingSplit {
    val days = listOf(
        TrainingDay(1, "(A) Upper Body — V-Taper Focus", false),
        TrainingDay(2, "(A) Lower Body & Abs", false),
        TrainingDay(3, "Rest and Recovery Checklist", true),
        TrainingDay(4, "(B) Upper Body — Width, Shape & Forearms", false),
        TrainingDay(5, "(B) Lower Body & Core", false),
        TrainingDay(6, "Rest and Recovery Checklist", true),
        TrainingDay(7, "Rest and Recovery Checklist", true)
    )
}
