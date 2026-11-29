package com.project.maru

import android.content.ContextWrapper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.project.maru.experience.location.EventCoordinates
import com.project.maru.experience.Experience
import com.project.maru.experience.recommendation.HomeExperienceRecommendationState
import com.project.maru.experience.recommendation.HomeExperienceRecommendationStore
import com.project.maru.experience.recommendation.RecentExperienceStore
import java.time.LocalDate
import java.util.UUID
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeExperienceRecommendationStoreInstrumentedTest {
    private val app = InstrumentationRegistry.getInstrumentation().targetContext
    private val file = "home_recommend_test_${UUID.randomUUID()}"
    private val context = object : ContextWrapper(app) {
        override fun getSharedPreferences(name: String, mode: Int) = app.getSharedPreferences(file, mode)
    }

    @After fun removeTestSnapshot() {
        app.deleteSharedPreferences(file)
    }

    @Test fun restoresBasicAndPersonalizedSnapshots() {
        assertNull(HomeExperienceRecommendationStore.read(context))
        val date = LocalDate.of(2026, 12, 20)
        val event = Experience("공예 체험", "시청", date.toString(), "체험",
            imageUrl = "https://example.com/event.png", targetAge = "6세", region = "중구",
            startDate = date, endDate = date, coordinates = EventCoordinates.fromApi("37.5665", "126.9780"), feeLabel = "무료")
        for (personalized in listOf(false, true)) {
            val state = HomeExperienceRecommendationState(personalized, listOf(event))
            HomeExperienceRecommendationStore.write(context, state, 100)
            assertEquals(HomeExperienceRecommendationStore.Saved(state, 100), HomeExperienceRecommendationStore.read(context))
        }
    }

    @Test fun readsLegacyJsonAndKeepsDatesAndCoordinates() {
        val legacy = """
            {"personalized":true,"lastView":100,"events":[
              {"title":"공예 체험","location":"시청","date":"2026-12-20","category":"체험",
               "imageUrl":"","targetAge":"6세","region":"중구","startDate":"2026-12-20",
               "endDate":"2026-12-21","fee":"무료","lat":37.5665,"lng":126.9780}
            ]}
        """.trimIndent()
        context.getSharedPreferences("home_experience_recommendations", 0)
            .edit().putString("last_recommendations", legacy).apply()
        val saved = requireNotNull(HomeExperienceRecommendationStore.read(context))
        val event = saved.state.events.single()
        assertEquals(100L, saved.lastView)
        assertEquals(LocalDate.of(2026, 12, 20), event.startDate)
        assertEquals(LocalDate.of(2026, 12, 21), event.endDate)
        assertEquals(EventCoordinates.fromApi("37.5665", "126.9780"), event.coordinates)
        assertEquals("무료", event.feeLabel)
        assertNull(event.imageUrl)

        val history = listOf(RecentExperienceStore.ViewedExperience(event.copy(title = "다른 행사"), 100))
        assertEquals(saved.state, saved.restore(history, LocalDate.of(2026, 12, 20)))
        assertNull(saved.restore(history, LocalDate.of(2026, 12, 22)))
    }

    @Test fun readsLegacyRecentJsonAndMovesDuplicateToFront() {
        val legacy = """
            [null,{"title":"먼저 본 행사","location":"시청","date":"2026-12-20","category":"체험","viewedAt":200},
            {"title":"다시 볼 행사","location":"시청","date":"2026-12-20","category":"체험","viewedAt":100}]
        """.trimIndent()
        context.getSharedPreferences("recent_experiences", 0).edit().putString("history", legacy).apply()
        val before = RecentExperienceStore.readRecent(context)
        assertEquals(listOf(200L, 100L), before.map { it.viewedAt })
        RecentExperienceStore.recordView(context, before.last().experience)
        assertEquals(before.asReversed().map { it.experience }, RecentExperienceStore.readRecent(context).map { it.experience })
    }

}
