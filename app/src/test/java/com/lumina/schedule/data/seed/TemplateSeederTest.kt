package com.lumina.schedule.data.seed

import com.lumina.schedule.data.local.entity.ScheduleRole
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TemplateSeederTest {

    @Test
    fun allEightCuratedTemplatesHaveValidSlotsAndInBoundsSessions() {
        val today = LocalDate.of(2026, 3, 18)
        for (templateId in ScheduleTemplateId.entries) {
            val bundle = TemplateSeeder.buildTemplateBundle(templateId, today)
            assertTrue("Time slots should not be empty for $templateId", bundle.timeSlots.isNotEmpty())
            assertTrue("Courses should not be empty for $templateId", bundle.courses.isNotEmpty())

            val validSlotIndices = bundle.timeSlots.map { it.slotIndex }.toSet()
            for (spec in bundle.courses) {
                assertTrue(spec.course.name.isNotBlank())
                assertTrue(spec.sessions.isNotEmpty())
                for (session in spec.sessions) {
                    assertTrue(session.dayOfWeek in 1..7)
                    assertTrue(
                        "startSlot ${session.startSlot} out of bounds for $templateId",
                        session.startSlot in validSlotIndices
                    )
                    assertTrue(
                        "endSlot ${session.endSlot} out of bounds for $templateId",
                        session.endSlot in validSlotIndices
                    )
                    assertTrue(session.endSlot >= session.startSlot)
                }
            }
        }
    }

    @Test
    fun quickSubjectsExistForEveryRole() {
        for (role in ScheduleRole.entries) {
            assertTrue(TemplateSeeder.quickSubjectsForRole(role).size >= 8)
        }
    }
}
