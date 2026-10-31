package com.seklysmorka.remote.ui

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.preference.PreferenceManager
import com.seklysmorka.remote.R
import com.seklysmorka.remote.SeklysMorkaApp
import com.seklysmorka.remote.data.entities.LocationTrackPoint
import com.seklysmorka.remote.databinding.FragmentLocationHistoryBinding
import com.seklysmorka.remote.tracking.LocationTrackStats
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.util.Calendar

class LocationHistoryFragment : Fragment() {
    private var _binding: FragmentLocationHistoryBinding? = null
    private val binding get() = _binding!!
    private lateinit var app: SeklysMorkaApp

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appContext = requireContext().applicationContext
        Configuration.getInstance().load(appContext, PreferenceManager.getDefaultSharedPreferences(appContext))
        Configuration.getInstance().userAgentValue = appContext.packageName
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLocationHistoryBinding.inflate(inflater, container, false)
        app = requireActivity().application as SeklysMorkaApp
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        activity?.title = getString(R.string.location_history)
        setupMap()
        observeTodayRoute()
    }

    override fun onResume() {
        super.onResume()
        _binding?.mapView?.onResume()
    }

    override fun onPause() {
        _binding?.mapView?.onPause()
        super.onPause()
    }

    override fun onDestroyView() {
        binding.mapView.onDetach()
        _binding = null
        super.onDestroyView()
    }

    private fun setupMap() {
        binding.mapView.apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            minZoomLevel = 3.0
            maxZoomLevel = 20.0
            controller.setZoom(6.0)
            controller.setCenter(GeoPoint(55.1694, 23.8813)) // Lithuania fallback while empty.
        }
    }

    private fun observeTodayRoute() {
        val (start, end) = todayRangeMillis()
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                app.database.locationTrackDao()
                    .getBetweenFlow(start, end)
                    .collectLatest { points -> renderRoute(points) }
            }
        }
    }

    private fun renderRoute(rawPoints: List<LocationTrackPoint>) {
        val points = LocationTrackStats.clean(rawPoints)
        binding.textRouteStats.text = LocationTrackStats.formatForScreen(points)
        binding.textEmptyRoute.isVisible = points.isEmpty()

        binding.mapView.overlays.clear()
        if (points.isEmpty()) {
            binding.mapView.invalidate()
            return
        }

        val geoPoints = points.map { GeoPoint(it.latitude, it.longitude) }
        if (geoPoints.size >= 2) {
            binding.mapView.overlays.add(
                Polyline(binding.mapView).apply {
                    setPoints(geoPoints)
                    outlinePaint.color = Color.rgb(33, 150, 243)
                    outlinePaint.strokeWidth = 8f
                    title = getString(R.string.location_history_route_title)
                }
            )
        }

        addMarker(geoPoints.first(), getString(R.string.location_history_start), Color.rgb(46, 125, 50))
        if (geoPoints.last() != geoPoints.first()) {
            addMarker(geoPoints.last(), getString(R.string.location_history_end), Color.rgb(198, 40, 40))
        }

        zoomToRoute(geoPoints)
        binding.mapView.invalidate()
    }

    private fun addMarker(point: GeoPoint, title: String, color: Int) {
        val marker = Marker(binding.mapView).apply {
            position = point
            this.title = title
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            icon?.setTint(color)
        }
        binding.mapView.overlays.add(marker)
    }

    private fun zoomToRoute(points: List<GeoPoint>) {
        if (points.size == 1) {
            binding.mapView.controller.setZoom(16.0)
            binding.mapView.controller.setCenter(points.first())
            return
        }

        val north = points.maxOf { it.latitude }
        val south = points.minOf { it.latitude }
        val east = points.maxOf { it.longitude }
        val west = points.minOf { it.longitude }
        val box = BoundingBox(north, east, south, west)
        binding.mapView.post {
            runCatching { binding.mapView.zoomToBoundingBox(box, true, 96) }
        }
    }

    private fun todayRangeMillis(): Pair<Long, Long> {
        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val end = start.clone() as Calendar
        end.add(Calendar.DAY_OF_YEAR, 1)
        end.add(Calendar.MILLISECOND, -1)
        return start.timeInMillis to end.timeInMillis
    }
}
