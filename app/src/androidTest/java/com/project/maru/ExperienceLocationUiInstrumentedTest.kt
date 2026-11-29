package com.project.maru

import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.view.children
import androidx.recyclerview.widget.RecyclerView
import androidx.navigation.fragment.NavHostFragment
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.UiController
import androidx.test.espresso.ViewAction
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.Visibility
import androidx.test.espresso.matcher.ViewMatchers.isSelected
import androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.SupportMapFragment
import com.project.maru.experience.location.EventCoordinates
import com.project.maru.experience.location.ExperienceLocationActivity
import com.project.maru.experience.location.putExperienceMapCoordinates
import com.project.maru.experience.data.ExperienceCandidateCache
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class ExperienceLocationUiInstrumentedTest {
    @Test fun noCoordinatesKeepsPlaceWithoutMap() {
        ActivityScenario.launch<DetailActivity>(detailIntent()).use {
            onView(withId(R.id.textDetailPlace)).check(matches(withText("서울시청")))
            onView(withId(R.id.experienceLocationPreview))
                .check(matches(withEffectiveVisibility(Visibility.GONE)))
        }
    }

    @Test fun opensLocationAndReturnsToDetail() {
        val intent = detailIntent().apply {
            putExperienceMapCoordinates(requireNotNull(EventCoordinates.fromApi("37.5665", "126.9780")))
        }
        ActivityScenario.launch<DetailActivity>(intent).use {
            onView(withId(R.id.buttonOpenExperienceLocation)).perform(scrollTo(), click())
            onView(withId(R.id.textExperienceLocationTitle)).check(matches(withText("위치 확인 행사")))
            onView(withId(R.id.textExperienceLocationPlace)).check(matches(withText("서울시청")))
            onView(withId(R.id.buttonBackExperienceLocation)).perform(click())
            awaitDetailResume()
            onView(withId(R.id.textDetailPlace)).check(matches(withText("서울시청")))
        }
    }

    @Test fun previewTapAndButtonPreserveExperienceSelection() {
        val intent = detailIntent()
            .putExtra("com.project.maru.EXPERIENCE_DETAIL_SOURCE", R.id.experienceFragment)
            .apply { putExperienceMapCoordinates(requireNotNull(EventCoordinates.fromApi("37.5665", "126.9780"))) }
        ActivityScenario.launch<DetailActivity>(intent).use {
            for (entry in listOf(R.id.buttonOpenExperienceLocationPreview, R.id.buttonOpenExperienceLocation)) {
                onView(withId(entry)).perform(scrollTo(), click())
                onView(withId(R.id.buttonBackExperienceLocation)).perform(click())
                awaitDetailResume()
                onView(withId(R.id.navEvent)).check(matches(isSelected()))
            }
            it.recreate()
            onView(withId(R.id.navEvent)).check(matches(isSelected()))
        }
    }

    @Test fun googlePreviewOpensGoogleMapWithInteractiveZoom() {
        val intent = detailIntent().apply {
            putExtra("com.project.maru.EXPERIENCE_DETAIL_SOURCE", R.id.experienceFragment)
            putExperienceMapCoordinates(requireNotNull(EventCoordinates.fromApi("37.5665", "126.9780")))
        }
        ActivityScenario.launch<DetailActivity>(intent).use {
            onView(withId(R.id.buttonOpenExperienceLocation)).perform(scrollTo())
            awaitPreviewMap(requireNotNull(EventCoordinates.fromApi("37.5665", "126.9780")))
            captureMapForReport("preview")
            scrollStartingOnPreview()
            onView(withId(R.id.buttonOpenExperienceLocation)).perform(waitForPreviewScrollToSettle(), scrollTo(), click())
            awaitGoogleMapState("초기 카메라", requireTiles = false) {
                val camera = it.cameraPosition
                camera.zoom == 16f && kotlin.math.abs(camera.target.latitude - 37.5665) < 0.0001 &&
                    kotlin.math.abs(camera.target.longitude - 126.978) < 0.0001
            }
            awaitGoogleMapState("타일 로딩") { true }
            captureMapForReport("fullscreen")
            onView(withId(R.id.buttonExperienceZoomIn)).perform(click())
            awaitGoogleMapState { it.cameraPosition.zoom >= 16.99f }
            onView(withId(R.id.buttonExperienceZoomOut)).perform(click())
            awaitGoogleMapState { kotlin.math.abs(it.cameraPosition.zoom - 16f) < 0.01f }
            dragMap()
            awaitGoogleMapState { kotlin.math.abs(it.cameraPosition.target.longitude - 126.978) > 0.0001 }
            pinchMap(expand = true)
            awaitGoogleMapState { it.cameraPosition.zoom > 16.5f }
            SystemClock.sleep(500)
            pinchMap(expand = false)
            awaitGoogleMapState { it.cameraPosition.zoom < 16.5f }
            onView(withId(R.id.buttonBackExperienceLocation)).perform(click())
            awaitDetailResume()
        }
    }

    @Test fun liveSeoulEventOpensBothGoogleMaps() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("liveSeoulApi") == "true")
        ActivityScenario.launch(HomeActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val host = activity.supportFragmentManager.findFragmentById(R.id.nav_host) as NavHostFragment
                host.navController.navigate(R.id.experienceFragment)
            }
            val deadline = SystemClock.uptimeMillis() + 30_000
            var event = ExperienceCandidateCache.completed?.firstOrNull { it.coordinates != null }
            while (event == null && SystemClock.uptimeMillis() < deadline) {
                SystemClock.sleep(100)
                event = ExperienceCandidateCache.completed?.firstOrNull { it.coordinates != null }
            }
            val selected = requireNotNull(event) { "서울시 API에서 좌표가 있는 행사를 찾지 못했습니다." }
            val point = requireNotNull(selected.coordinates)
            scenario.onActivity { it.findViewById<EditText>(R.id.editSearch).setText(selected.title) }
            var opened = false
            val cardDeadline = SystemClock.uptimeMillis() + 5_000
            while (!opened && SystemClock.uptimeMillis() < cardDeadline) {
                scenario.onActivity { activity ->
                    val list = activity.findViewById<RecyclerView>(R.id.recyclerExperience)
                    val card = list.children.firstOrNull {
                        it.findViewById<TextView>(R.id.textTitle)?.text?.toString() == selected.title
                    }
                    opened = card?.performClick() == true
                }
                if (!opened) SystemClock.sleep(100)
            }
            assertTrue("검색 결과의 행사 카드를 열어야 합니다.", opened)
            awaitDetailResume()
            onView(withId(R.id.textDetailTitle)).check(matches(withText(selected.title)))
            onView(withId(R.id.buttonOpenExperienceLocation)).perform(scrollTo())
            awaitPreviewMap(point)
            captureMapForReport("live-preview")
            onView(withId(R.id.buttonOpenExperienceLocation)).perform(click())
            awaitGoogleMapState {
                kotlin.math.abs(it.cameraPosition.target.latitude - point.latitude) < 0.0001 &&
                    kotlin.math.abs(it.cameraPosition.target.longitude - point.longitude) < 0.0001
            }
            captureMapForReport("live-fullscreen")
            onView(withId(R.id.buttonBackExperienceLocation)).perform(click())
            awaitDetailResume()
        }
    }

    @Test fun unavailableNetworkKeepsDetailAndShowsFullMapError() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("offlineMap") == "true")
        val point = requireNotNull(EventCoordinates.fromApi("35.1179", "129.0917"))
        val intent = detailIntent().apply { putExperienceMapCoordinates(point) }
        ActivityScenario.launch<DetailActivity>(intent).use {
            onView(withId(R.id.buttonOpenExperienceLocation)).perform(scrollTo())
            SystemClock.sleep(16_000)
            onView(withId(R.id.experienceLocationPreview)).check(matches(withEffectiveVisibility(Visibility.GONE)))
            onView(withId(R.id.textDetailPlace)).check(matches(withText("서울시청")))
        }
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val fullMap = ExperienceLocationActivity.intent(context, "위치 확인 행사", "테스트 장소", point)
        ActivityScenario.launch<ExperienceLocationActivity>(fullMap).use {
            SystemClock.sleep(16_000)
            onView(withId(R.id.textExperienceLocationError)).check(matches(withEffectiveVisibility(Visibility.VISIBLE)))
        }
    }

    private fun dragMap() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        lateinit var start: FloatArray
        lateinit var end: FloatArray
        instrumentation.runOnMainSync {
            val activity = ActivityLifecycleMonitorRegistry.getInstance()
                .getActivitiesInStage(Stage.RESUMED).single()
            val host = activity.findViewById<View>(R.id.experienceLocationHost)
            start = mapTouchPoint(host, 0.30f)
            end = mapTouchPoint(host, 0.70f)
        }
        drag(start, end[0], end[1])
    }

    private fun drag(start: FloatArray, endX: Float, endY: Float) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val downTime = SystemClock.uptimeMillis()
        for (step in 0..20) {
            val action = when (step) {
                0 -> MotionEvent.ACTION_DOWN
                20 -> MotionEvent.ACTION_UP
                else -> MotionEvent.ACTION_MOVE
            }
            val x = start[0] + (endX - start[0]) * step / 20
            val y = start[1] + (endY - start[1]) * step / 20
            val event = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), action, x, y, 0)
            event.source = InputDevice.SOURCE_TOUCHSCREEN
            instrumentation.sendPointerSync(event)
            event.recycle()
            SystemClock.sleep(16)
        }
    }
    private fun pinchMap(expand: Boolean) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        lateinit var center: FloatArray
        instrumentation.runOnMainSync {
            val activity = ActivityLifecycleMonitorRegistry.getInstance()
                .getActivitiesInStage(Stage.RESUMED).single()
            center = mapTouchPoint(activity.findViewById(R.id.experienceLocationHost), 0.5f)
        }
        val downTime = SystemClock.uptimeMillis()
        val fingers = Array(2) { index ->
            MotionEvent.PointerProperties().apply {
                id = index
                toolType = MotionEvent.TOOL_TYPE_FINGER
            }
        }
        fun send(action: Int, count: Int, gap: Float) {
            val points = Array(count) { index ->
                MotionEvent.PointerCoords().apply {
                    x = center[0] + if (index == 0) -gap else gap
                    y = center[1]
                    pressure = 1f
                    size = 1f
                }
            }
            val event = MotionEvent.obtain(
                downTime, SystemClock.uptimeMillis(), action, count, fingers, points,
                0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0
            )
            try {
                instrumentation.sendPointerSync(event)
            } finally {
                event.recycle()
            }
        }

        val start = if (expand) 60f else 180f
        val end = if (expand) 180f else 60f
        send(MotionEvent.ACTION_DOWN, 1, start)
        send(MotionEvent.ACTION_POINTER_DOWN or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT), 2, start)
        for (step in 1..20) {
            SystemClock.sleep(16)
            send(MotionEvent.ACTION_MOVE, 2, start + (end - start) * step / 20)
        }
        send(MotionEvent.ACTION_POINTER_UP or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT), 2, end)
        send(MotionEvent.ACTION_UP, 1, end)
    }

    private fun mapTouchPoint(view: View, horizontalFraction: Float): FloatArray {
        val origin = IntArray(2)
        view.getLocationOnScreen(origin)
        return floatArrayOf(origin[0] + view.width * horizontalFraction, origin[1] + view.height * 0.65f)
    }

    private fun captureMapForReport(name: String) {
        if (InstrumentationRegistry.getArguments().getString("captureGoogleMaps") != "true") return
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        SystemClock.sleep(400)
        val screenshot = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        val directory = requireNotNull(instrumentation.targetContext.getExternalFilesDir(null))
        File(directory, "maru-google-$name.png").outputStream().use {
            screenshot.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        screenshot.recycle()
    }

    private fun waitForPreviewScrollToSettle(): ViewAction = object : ViewAction {
        override fun getConstraints() = withEffectiveVisibility(Visibility.VISIBLE)

        override fun getDescription() = "wait for the detail scroll to settle"

        override fun perform(uiController: UiController, view: View) {
            val scroll = generateSequence(view.parent) { it.parent }.filterIsInstance<ScrollView>().first()
            val deadline = SystemClock.uptimeMillis() + 4_000
            var unchanged = 0
            while (unchanged < 3 && SystemClock.uptimeMillis() < deadline) {
                val position = scroll.scrollY
                uiController.loopMainThreadForAtLeast(75)
                unchanged = if (scroll.scrollY == position) unchanged + 1 else 0
            }
            assertTrue("상세 스크롤이 멈춰야 합니다.", unchanged == 3)
        }
    }

    private fun awaitGoogleMapState(
        condition: String = "Google 지도 카메라 상태",
        requireTiles: Boolean = true,
        matchesState: (GoogleMap) -> Boolean
    ) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val start = SystemClock.uptimeMillis()
        val deadline = start + 18_000
        var lastState: Pair<Boolean, Boolean>? = null
        while (SystemClock.uptimeMillis() < deadline) {
            val result = LinkedBlockingQueue<Pair<Boolean, Boolean>>()
            instrumentation.runOnMainSync {
                val activity = ActivityLifecycleMonitorRegistry.getInstance()
                    .getActivitiesInStage(Stage.RESUMED).firstOrNull() as? ExperienceLocationActivity
                val fragment = activity?.supportFragmentManager
                    ?.findFragmentById(R.id.experienceLocationHost) as? SupportMapFragment
                val tilesLoaded = activity?.findViewById<View>(R.id.experienceMapZoomControls)?.visibility == View.VISIBLE
                fragment?.getMapAsync { result.offer(matchesState(it) to tilesLoaded) }
            }
            val state = result.poll(500, TimeUnit.MILLISECONDS)
            if (state != null) {
                lastState = state
                if (state.first && (!requireTiles || state.second)) {
                    if (condition != "Google 지도 카메라 상태") {
                        android.util.Log.i("MaruMapTest", "$condition: ${SystemClock.uptimeMillis() - start}ms")
                    }
                    return
                }
            }
            SystemClock.sleep(100)
        }
        throw AssertionError("$condition 대기 시간 초과 (카메라 조건/타일 완료: $lastState)")
    }

    private fun scrollStartingOnPreview() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        var originalScroll = 0
        lateinit var touch: FloatArray
        lateinit var scrollView: ScrollView
        instrumentation.runOnMainSync {
            val detail = ActivityLifecycleMonitorRegistry.getInstance()
                .getActivitiesInStage(Stage.RESUMED).single()
            val overlay = detail.findViewById<View>(R.id.buttonOpenExperienceLocationPreview)
            scrollView = generateSequence(overlay.parent) { it.parent }.filterIsInstance<ScrollView>().first()
            originalScroll = scrollView.scrollY
            touch = mapTouchPoint(overlay, 0.5f)
        }
        drag(touch, touch[0], touch[1] + 240f)
        instrumentation.waitForIdleSync()
        instrumentation.runOnMainSync {
            assertTrue("미리보기에서 시작한 터치로 상세 화면이 스크롤되어야 합니다.", scrollView.scrollY < originalScroll)
            assertTrue("스크롤 중에는 상세 화면에 머물러야 합니다.",
                ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).single() is DetailActivity)
        }
    }

    private fun awaitPreviewMap(point: EventCoordinates) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val deadline = SystemClock.uptimeMillis() + 18_000
        while (SystemClock.uptimeMillis() < deadline) {
            val result = LinkedBlockingQueue<Boolean>()
            instrumentation.runOnMainSync {
                val detail = ActivityLifecycleMonitorRegistry.getInstance()
                    .getActivitiesInStage(Stage.RESUMED).firstOrNull() as? DetailActivity
                val fragment = detail?.supportFragmentManager
                    ?.findFragmentById(R.id.experienceLocationPreviewHost) as? SupportMapFragment
                if (fragment == null) result.offer(false)
                else fragment.getMapAsync { map ->
                    val camera = map.cameraPosition
                    val configured = camera.zoom == 16f &&
                        kotlin.math.abs(camera.target.latitude - point.latitude) < 0.0001 &&
                        kotlin.math.abs(camera.target.longitude - point.longitude) < 0.0001 &&
                        !map.uiSettings.isScrollGesturesEnabled && !map.uiSettings.isZoomGesturesEnabled
                    if (!configured) result.offer(false)
                    else map.snapshot { bitmap ->
                        val colors = if (bitmap == null) emptySet() else buildSet {
                            for (row in 1..6) {
                                for (column in 1..9) {
                                    add(bitmap.getPixel(bitmap.width * column / 10, bitmap.height * row / 10))
                                }
                            }
                        }
                        bitmap?.recycle()
                        result.offer(colors.size >= 6)
                    }
                }
            }
            if (result.poll(500, TimeUnit.MILLISECONDS) == true) return
            SystemClock.sleep(100)
        }
        throw AssertionError("Google 미리보기 좌표 또는 제스처 설정을 확인하지 못했습니다.")
    }

    private fun awaitDetailResume() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val deadline = SystemClock.uptimeMillis() + 5_000
        var resumed = false
        while (!resumed && SystemClock.uptimeMillis() < deadline) {
            instrumentation.runOnMainSync {
                resumed = ActivityLifecycleMonitorRegistry.getInstance()
                    .getActivitiesInStage(Stage.RESUMED).any { it is DetailActivity }
            }
            if (!resumed) SystemClock.sleep(50)
        }
        assertTrue("행사 상세 화면으로 복귀해야 합니다.", resumed)
    }

    private fun detailIntent() = Intent(ApplicationProvider.getApplicationContext(), DetailActivity::class.java)
        .putExtra(DetailActivity.EXTRA_TITLE, "위치 확인 행사")
        .putExtra(DetailActivity.EXTRA_PLACE, "서울시청")
}
