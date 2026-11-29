package com.project.maru

import android.os.SystemClock
import android.widget.TextView
import androidx.navigation.fragment.NavHostFragment
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onData
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.project.maru.experience.ExperiencePeriod
import com.project.maru.experience.data.ExperienceCandidateCache
import com.project.maru.experience.list.ExperienceCategory
import com.project.maru.experience.matchesSearch
import com.project.maru.experience.recommendation.HomeExperienceRecommendationStore
import com.project.maru.experience.recommendation.RecentExperienceStore
import java.time.YearMonth
import org.hamcrest.Matchers.equalTo
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExperienceLiveListInstrumentedTest {
    @Test
    fun showsResultCountAfterLiveSeoulApiLoad() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("liveSeoulApi") == "true")
        assumeTrue(BuildConfig.SEOUL_API_KEY.isNotBlank())

        ActivityScenario.launch(HomeActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val host = activity.supportFragmentManager.findFragmentById(R.id.nav_host) as NavHostFragment
                host.navController.navigate(R.id.experienceFragment)
            }
            val deadline = SystemClock.elapsedRealtime() + 20_000
            var ready = false
            while (!ready && SystemClock.elapsedRealtime() < deadline) {
                scenario.onActivity { activity ->
                    val count = activity.findViewById<RecyclerView>(R.id.recyclerExperience).adapter?.itemCount ?: 0
                    val status = activity.findViewById<TextView>(R.id.textSearchStatus)
                    ready = count > 0 && status.text.toString() == activity.getString(R.string.search_count, count)
                }
                if (!ready) SystemClock.sleep(100)
            }
            assertTrue("Seoul API request did not finish before the timeout", ready)
            onView(withId(R.id.textSearchStatus)).check(matches(isDisplayed()))
        }
    }

    @Test
    fun homeCategoryReopensLiveListAndCombinesSearchFilters() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("liveSeoulApi") == "true")
        assumeTrue(BuildConfig.SEOUL_API_KEY.isNotBlank())

        ActivityScenario.launch(HomeActivity::class.java).use {
            onView(withId(R.id.catCulture)).perform(click())
            onView(withId(R.id.btnBack)).perform(click())
            onView(withId(R.id.catCulture)).perform(click())

            val deadline = SystemClock.elapsedRealtime() + 30_000
            while (ExperienceCandidateCache.completed == null && SystemClock.elapsedRealtime() < deadline) {
                SystemClock.sleep(100)
            }
            val events = requireNotNull(ExperienceCandidateCache.completed)
            val month = ExperiencePeriod.monthOf(YearMonth.from(ExperiencePeriod.todayInSeoul()))
            val event = requireNotNull(events.firstOrNull {
                ExperienceCategory.CULTURE.matches(it) && it.region.isNotBlank() && month.includes(it)
            }) { "이번 달 서울시 API에 문화·예술 행사가 있어야 합니다." }

            onView(withId(R.id.editSearch)).perform(replaceText(event.title), closeSoftKeyboard())
            it.onActivity { activity ->
                assertTrue(activity.findViewById<android.view.View>(R.id.filterRegion).performClick())
            }
            onView(withText("지역 선택")).inRoot(isDialog()).check(matches(isDisplayed()))
            onData(equalTo(event.region)).inRoot(isDialog()).perform(click())
            it.onActivity { activity ->
                assertTrue(activity.findViewById<android.view.View>(R.id.filterPeriod).performClick())
            }
            onView(withText(R.string.experience_period_title)).inRoot(isDialog()).check(matches(isDisplayed()))
            onData(equalTo("이번 달")).inRoot(isDialog()).perform(click())

            it.onActivity { activity ->
                val expected = events.count {
                    it.region == event.region && ExperienceCategory.CULTURE.matches(it) &&
                        month.includes(it) && it.matchesSearch(event.title)
                }
                val list = activity.findViewById<RecyclerView>(R.id.recyclerExperience)
                assertTrue("검색과 세 필터를 함께 적용해야 합니다.", expected > 0 && list.adapter?.itemCount == expected)
            }
            it.onActivity { activity -> activity.findViewById<android.view.View>(R.id.btnBack).performClick() }
            onView(withId(R.id.catCulture)).check(matches(isDisplayed()))
            val homeDeadline = SystemClock.elapsedRealtime() + 10_000
            var openedRecommendation = false
            while (!openedRecommendation && SystemClock.elapsedRealtime() < homeDeadline) {
                it.onActivity { activity ->
                    val row = activity.findViewById<android.widget.LinearLayout>(R.id.layoutHomeExperienceRecommendations)
                    for (index in 0 until row.childCount) {
                        val card = row.getChildAt(index)
                        if (card.visibility == android.view.View.VISIBLE &&
                            card.findViewById<TextView>(R.id.textHomeRecommendedTitle) != null) {
                            openedRecommendation = card.performClick()
                            break
                        }
                    }
                }
                if (!openedRecommendation) SystemClock.sleep(100)
            }
            assertTrue("홈 추천 카드에서 상세 화면을 열어야 합니다.", openedRecommendation)
            val detailDeadline = SystemClock.elapsedRealtime() + 10_000
            val instrumentation = InstrumentationRegistry.getInstrumentation()
            var similarVisible = false
            while (!similarVisible && SystemClock.elapsedRealtime() < detailDeadline) {
                instrumentation.runOnMainSync {
                    val detail = ActivityLifecycleMonitorRegistry.getInstance()
                        .getActivitiesInStage(Stage.RESUMED).firstOrNull() as? DetailActivity
                    similarVisible = detail?.findViewById<android.view.View>(R.id.detailRecommendationSection)
                        ?.visibility == android.view.View.VISIBLE
                }
                if (!similarVisible) SystemClock.sleep(100)
            }
            assertTrue("홈 추천으로 연 상세 화면에 유사 행사가 표시되어야 합니다.", similarVisible)
            instrumentation.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
            val context = instrumentation.targetContext
            val latestView = requireNotNull(RecentExperienceStore.readRecent(context).firstOrNull()).viewedAt
            val refreshDeadline = SystemClock.elapsedRealtime() + 10_000
            var refreshed = false
            while (!refreshed && SystemClock.elapsedRealtime() < refreshDeadline) {
                val saved = HomeExperienceRecommendationStore.read(context)
                refreshed = saved?.lastView == latestView
                if (!refreshed) SystemClock.sleep(100)
            }
            assertTrue("홈으로 복귀하면 최신 조회 시각으로 추천을 갱신해야 합니다.", refreshed)
        }
    }


    @Test
    fun coldDetailLoadsFirstPageAndOpensSimilarEvent() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("coldDetail") == "true")
        assumeTrue(BuildConfig.SEOUL_API_KEY.isNotBlank())
        assertTrue(ExperienceCandidateCache.candidates.isEmpty())
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val title = "지도 및 추천 진입 검증용 행사"
        val intent = android.content.Intent(context, DetailActivity::class.java)
            .putExtra(DetailActivity.EXTRA_TITLE, title)
            .putExtra(DetailActivity.EXTRA_PLACE, "예술의 전당")
            .putExtra(DetailActivity.EXTRA_CATEGORY, "문화/예술")
            .putExtra(DetailActivity.EXTRA_REGION, "서초구")

        ActivityScenario.launch<DetailActivity>(intent).use { scenario ->
            val deadline = SystemClock.elapsedRealtime() + 25_000
            var opened = false
            while (!opened && SystemClock.elapsedRealtime() < deadline) {
                scenario.onActivity { activity ->
                    val recycler = activity.findViewById<RecyclerView>(R.id.detailRecommendationList)
                    val card = recycler.findViewHolderForAdapterPosition(0)?.itemView
                    opened = card?.performClick() == true
                }
                if (!opened) SystemClock.sleep(100)
            }
            assertTrue("첫 페이지 추천 카드가 표시되고 클릭돼야 합니다.", opened)
            assertTrue("상세 화면의 첫 페이지는 전체 조회 완료본이 아닙니다.", ExperienceCandidateCache.completed == null)
            onView(withId(R.id.textDetailTitle)).check { view, error ->
                if (error != null) throw error
                assertTrue((view as TextView).text.toString() != title)
            }
        }
    }

    @Test
    fun coldOfflineHomeShowsSavedRecommendations() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("offlineHomeRecommendations") == "true")
        assertTrue(ExperienceCandidateCache.candidates.isEmpty())
        ActivityScenario.launch(HomeActivity::class.java).use { scenario ->
            val deadline = SystemClock.elapsedRealtime() + 8_000
            var restored = false
            while (!restored && SystemClock.elapsedRealtime() < deadline) {
                scenario.onActivity { activity ->
                    val row = activity.findViewById<android.widget.LinearLayout>(R.id.layoutHomeExperienceRecommendations)
                    restored = (0 until row.childCount).any { index ->
                        val card = row.getChildAt(index)
                        card.visibility == android.view.View.VISIBLE &&
                            card.findViewById<TextView>(R.id.textHomeRecommendedTitle)?.text?.isNotBlank() == true
                    }
                }
                if (!restored) SystemClock.sleep(100)
            }
            assertTrue("네트워크 없이 이전에 저장한 홈 추천을 복원해야 합니다.", restored)
        }
    }

}
