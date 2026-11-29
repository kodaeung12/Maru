package com.project.maru.experience.location

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.project.maru.R
import com.project.maru.databinding.ActivityExperienceLocationBinding

class ExperienceLocationActivity : AppCompatActivity(), OnMapReadyCallback {
    private lateinit var binding: ActivityExperienceLocationBinding
    private lateinit var mMap: GoogleMap
    private val showMapError = Runnable { binding.textExperienceLocationError.isVisible = true }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent.experienceMapCoordinates() == null) {
            finish()
            return
        }

        enableEdgeToEdge()
        binding = ActivityExperienceLocationBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        binding.buttonBackExperienceLocation.setOnClickListener { finish() }
        binding.textExperienceLocationTitle.text = intent.getStringExtra(TITLE)
        binding.textExperienceLocationPlace.text = intent.getStringExtra(PLACE)

        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.experienceLocationHost) as SupportMapFragment
        binding.root.postDelayed(showMapError, 15_000)
        mapFragment.getMapAsync(this)
    }

    override fun onMapReady(googleMap: GoogleMap) {
        if (isFinishing || isDestroyed) return
        mMap = googleMap
        val point = intent.experienceMapCoordinates() ?: return
        mMap.showExperienceLocation(this, point, binding.textExperienceLocationTitle.text.toString(), binding.textExperienceLocationPlace.text.toString())

        val controls = findViewById<View>(R.id.experienceMapZoomControls)
        findViewById<View>(R.id.buttonExperienceZoomIn).setOnClickListener {
            mMap.animateCamera(CameraUpdateFactory.zoomIn())
        }
        findViewById<View>(R.id.buttonExperienceZoomOut).setOnClickListener {
            mMap.animateCamera(CameraUpdateFactory.zoomOut())
        }
        mMap.setOnMapLoadedCallback {
            if (!hasMapNetwork()) return@setOnMapLoadedCallback
            binding.root.removeCallbacks(showMapError)
            binding.textExperienceLocationError.isVisible = false
            controls.isVisible = true
        }
    }

    override fun onDestroy() {
        if (::binding.isInitialized) binding.root.removeCallbacks(showMapError)
        if (::mMap.isInitialized) mMap.setOnMapLoadedCallback(null)
        super.onDestroy()
    }

    companion object {
        private const val TITLE = "experience_location_title"
        private const val PLACE = "experience_location_place"

        internal fun intent(context: Context, title: String, place: String, point: EventCoordinates) =
            Intent(context, ExperienceLocationActivity::class.java).apply {
                putExtra(TITLE, title)
                putExtra(PLACE, place)
                putExperienceMapCoordinates(point)
            }
    }
}
