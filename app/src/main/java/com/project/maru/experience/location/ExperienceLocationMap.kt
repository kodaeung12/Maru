package com.project.maru.experience.location

import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.view.View
import android.view.ViewTreeObserver
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.core.view.isVisible
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.project.maru.R
import kotlin.math.roundToInt

private const val MAP_LATITUDE = "experience_map_latitude"
private const val MAP_LONGITUDE = "experience_map_longitude"

internal fun Intent.putExperienceMapCoordinates(point: EventCoordinates) {
    putExtra(MAP_LATITUDE, point.latitude)
    putExtra(MAP_LONGITUDE, point.longitude)
}

internal fun Intent.experienceMapCoordinates(): EventCoordinates? =
    EventCoordinates.fromApi(
        getDoubleExtra(MAP_LATITUDE, Double.NaN).toString(),
        getDoubleExtra(MAP_LONGITUDE, Double.NaN).toString()
    )

internal fun Context.hasMapNetwork(): Boolean {
    val manager = getSystemService(ConnectivityManager::class.java)
    return manager.getNetworkCapabilities(manager.activeNetwork)
        ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
}

internal fun GoogleMap.showExperienceLocation(context: Context, point: EventCoordinates, title: String?, place: String?) {
    val eventLocation = LatLng(point.latitude, point.longitude)
    val option = MarkerOptions()
    option.position(eventLocation)
    option.title(title)
    option.snippet(place)
    val marker = requireNotNull(ContextCompat.getDrawable(context, R.drawable.ic_experience_map_marker))
    val density = context.resources.displayMetrics.density
    val bitmap = BitmapDescriptorFactory.fromBitmap(
        marker.toBitmap((31 * density).roundToInt(), (41 * density).roundToInt())
    )
    option.icon(bitmap)
    option.anchor(0.5f, 1f)
    addMarker(option)
    val cameraUpdate = CameraUpdateFactory.newLatLngZoom(eventLocation, 16f)
    moveCamera(cameraUpdate)
}

internal fun bindExperienceLocationPreview(activity: AppCompatActivity, title: String, place: String) {
    val point = activity.intent.experienceMapCoordinates() ?: return

    val section = activity.findViewById<View>(R.id.experienceLocationPreview)
    val host = section.findViewById<FrameLayout>(R.id.experienceLocationPreviewHost)
    val open = section.findViewById<View>(R.id.buttonOpenExperienceLocation)
    section.isVisible = true
    var opening = false
    val openMap = View.OnClickListener {
        if (!opening && activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            opening = true
            activity.startActivity(ExperienceLocationActivity.intent(activity, title, place, point))
        }
    }
    open.setOnClickListener(openMap)
    section.findViewById<View>(R.id.buttonOpenExperienceLocationPreview).setOnClickListener(openMap)
    var previewMap: GoogleMap? = null
    val hideUnavailable = Runnable { section.isVisible = false }
    val visible = Rect()
    val listener = object : ViewTreeObserver.OnPreDrawListener {
        override fun onPreDraw(): Boolean {
            if (host.isShown && host.getGlobalVisibleRect(visible) && visible.height() >= host.height / 2) {
                if (activity.supportFragmentManager.isStateSaved) return true
                host.viewTreeObserver.removeOnPreDrawListener(this)
                val fragments = activity.supportFragmentManager
                val mapFragment = fragments.findFragmentById(host.id) as? SupportMapFragment
                    ?: SupportMapFragment.newInstance().also {
                        fragments.beginTransaction().add(host.id, it).commitNow()
                    }
                host.postDelayed(hideUnavailable, 15_000)
                mapFragment.getMapAsync { map ->
                    if (activity.isFinishing || activity.isDestroyed) return@getMapAsync
                    previewMap = map
                    map.uiSettings.setAllGesturesEnabled(false)
                    map.uiSettings.isMapToolbarEnabled = false
                    map.showExperienceLocation(activity, point, title, place)
                    map.setOnMapLoadedCallback {
                        if (!activity.hasMapNetwork()) return@setOnMapLoadedCallback
                        host.removeCallbacks(hideUnavailable)
                        section.isVisible = true
                    }
                }
            }
            return true
        }
    }
    host.viewTreeObserver.addOnPreDrawListener(listener)
    activity.lifecycle.addObserver(object : DefaultLifecycleObserver {
        override fun onResume(owner: LifecycleOwner) {
            opening = false
        }

        override fun onDestroy(owner: LifecycleOwner) {
            host.removeCallbacks(hideUnavailable)
            previewMap?.setOnMapLoadedCallback(null)
            if (host.viewTreeObserver.isAlive) host.viewTreeObserver.removeOnPreDrawListener(listener)
        }
    })
}
