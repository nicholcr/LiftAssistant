package com.example.liftassistant.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** How the v5 migration turns old flexible-slot labels into tags. */
class SlotTagMigrationTest {
    private val tags = LiftAssistantDatabase.DEFAULT_CATEGORIES
        .mapIndexed { index, name -> index + 1 to name }
        .toMap() + (100 to "Machine")

    private fun named(label: String) = tagIdsNamedBy(label, tags).map { tags.getValue(it) }.toSet()

    @Test
    fun labelsLikeNicksRoutinesGetTheirTag() {
        assertEquals(setOf("Pull"), named("Pull accessory"))
        assertEquals(setOf("Push"), named("Push accessory"))
        assertEquals(setOf("Biceps"), named("Bicep accessory"))
        assertEquals(setOf("Shoulders"), named("Shoulder accessory "))
        assertEquals(setOf("Hamstrings"), named("Hamstring Exercise"))
        assertEquals(setOf("Quads"), named("Quad Exercise"))
        assertEquals(setOf("Calves"), named("Calves"))
    }

    @Test
    fun aLabelCanNameSeveralTagsOrNone() {
        assertEquals(setOf("Chest", "Triceps"), named("Chest/Triceps"))
        assertEquals(setOf("Machine"), named("machines"))
        assertEquals(emptySet<String>(), named("Upper accessory"))
    }
}
