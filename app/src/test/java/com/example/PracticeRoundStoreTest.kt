package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.PracticeRoundStore
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class PracticeRoundStoreTest {
    @Test fun renamePreservesRandomOrderRoundAndScopedCursorsWithoutTouchingOtherBanks() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("round-rename", Context.MODE_PRIVATE)
        prefs.edit().clear().putInt("practice_question_id_A_random_all_", 3)
            .putInt("practice_question_id_A_sequential_errors_单选题", 4)
            .putInt("practice_question_id_A_other_random_all_", 17).commit()
        val store = PracticeRoundStore(prefs)
        store.restart("A")
        store.answered("A", 3)
        prefs.edit().also { store.moveBank("A", "新名称", it) }.apply()
        val restored = PracticeRoundStore(prefs)
        assertEquals("A", restored.shuffleIdentity("新名称"))
        assertTrue(restored.shouldRestore("新名称", 3))
        assertFalse(restored.shouldRestore("新名称", 4))
        assertEquals(3, prefs.getInt("practice_question_id_新名称_random_all_", -1))
        assertEquals(4, prefs.getInt("practice_question_id_新名称_sequential_errors_单选题", -1))
        assertEquals(17, prefs.getInt("practice_question_id_A_other_random_all_", -1))
        assertFalse(prefs.contains("practice_question_id_A_random_all_"))
    }

    @Test fun resetSurvivesRecreationAndOnlyRestoresCurrentRoundAnswers() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("round-test", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val store = PracticeRoundStore(prefs)
        assertTrue(store.shouldRestore("A", 3))
        store.restart("A")
        assertFalse(PracticeRoundStore(prefs).shouldRestore("A", 3))
        store.answered("A", 3)
        val recreated = PracticeRoundStore(prefs)
        assertTrue(recreated.shouldRestore("A", 3))
        assertFalse(recreated.shouldRestore("A", 4))
        assertTrue(recreated.shouldRestore("B", 3))
        assertEquals(1, recreated.generation())
        recreated.restart("A")
        assertFalse(PracticeRoundStore(prefs).shouldRestore("A", 3))
        assertEquals(2, PracticeRoundStore(prefs).generation())
    }
}
