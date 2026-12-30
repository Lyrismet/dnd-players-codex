package com.lyrismet.incadent.feature.campaign.presentation.sheet

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DeleteDataTest {
    private fun canDelete(
        name: String,
        typed: String,
    ) = CampaignSheetState.DeleteData(name, typed).canDelete

    @Test
    fun `the name may be typed without the signs a keyboard hides`() {
        assertTrue(canDelete("Пример · Тени над бродом", "Пример Тени над бродом"))
        assertTrue(canDelete("Пример · Тени над бродом", " Пример · Тени над бродом "))
    }

    @Test
    fun `another name or an empty one deletes nothing`() {
        assertFalse(canDelete("Пример · Тени над бродом", "Пример"))
        assertFalse(canDelete("Море", "море"))
        assertFalse(canDelete("***", ""))
        assertFalse(canDelete("***", "---"))
    }

    @Test
    fun `a name of signs alone is typed as it is`() = assertTrue(canDelete("***", "***"))
}
