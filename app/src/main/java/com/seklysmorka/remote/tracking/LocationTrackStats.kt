package com.seklysmorka.remote.tracking

import android.location.Location
import com.seklysmorka.remote.data.entities.LocationTrackPoint
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class LocationTrackSummary(
    val points: Int,
    val startAt: Long?,
    val endAt: Long?,
    val distanceMeters: Float,
    val maxSpeedMetersPerSecond: Float?,
    val first: LocationTrackPoint?,
    val last: LocationTrackPoint?
) {
    val hasRoute: Boolean = points >= 2
}

object LocationTrackStats {
    private const val MAX_ACCURACY_METERS = 100f

    fun clean(points: List<LocationTrackPoint>): List<LocationTrackPoint> {
        return points
            .asSequence()
            .filter { it.latitude in -90.0..90.0 && it.longitude in -180.0..180.0 }
            .filter { it.accuracy <= MAX_ACCURACY_METERS }
            .sortedBy { it.timestamp }
            .toList()
    }

    fun summarize(points: List<LocationTrackPoint>): LocationTrackSummary {
        val cleaned = clean(points)
        var distanceMeters = 0f
        var previous: LocationTrackPoint? = null
        val scratch = FloatArray(1)

        cleaned.forEach { point ->
            val prev = previous
            if (prev != null) {
                Location.distanceBetween(
                    prev.latitude,
                    prev.longitude,
                    point.latitude,
                    point.longitude,
                    scratch
                )
                distanceMeters += scratch[0]
            }
            previous = point
        }

        return LocationTrackSummary(
            points = cleaned.size,
            startAt = cleaned.firstOrNull()?.timestamp,
            endAt = cleaned.lastOrNull()?.timestamp,
            distanceMeters = distanceMeters,
            maxSpeedMetersPerSecond = cleaned.mapNotNull { it.speed }.maxOrNull(),
            first = cleaned.firstOrNull(),
            last = cleaned.lastOrNull()
        )
    }

    fun formatForSms(points: List<LocationTrackPoint>): String {
        val summary = summarize(points)
        if (summary.points == 0 || summary.first == null || summary.last == null) {
            return "Today route: no location points recorded"
        }

        return buildString {
            append("Today route\n")
            append("Points: ${summary.points}\n")
            append("Distance: ${formatDistance(summary.distanceMeters)}\n")
            summary.startAt?.let { append("First: ${formatTime(it)}\n") }
            summary.endAt?.let { append("Last: ${formatTime(it)}\n") }
            summary.maxSpeedMetersPerSecond?.let { append("Max speed: ${formatSpeed(it)}\n") }
            append("Last location: https://maps.google.com/?q=${summary.last.latitude},${summary.last.longitude}")
        }
    }

    fun formatForScreen(points: List<LocationTrackPoint>): String {
        val summary = summarize(points)
        if (summary.points == 0) return "No route points for this day"

        return buildString {
            append("Points: ${summary.points}")
            append("  •  Distance: ${formatDistance(summary.distanceMeters)}")
            summary.startAt?.let { append("\nFirst: ${formatTime(it)}") }
            summary.endAt?.let { append("  •  Last: ${formatTime(it)}") }
            summary.maxSpeedMetersPerSecond?.let { append("\nMax speed: ${formatSpeed(it)}") }
        }
    }

    private fun formatDistance(distanceMeters: Float): String {
        return if (distanceMeters >= 1000f) {
            "%.2f km".format(Locale.US, distanceMeters / 1000f)
        } else {
            "${distanceMeters.roundToInt()} m"
        }
    }

    private fun formatSpeed(metersPerSecond: Float): String {
        return "%.1f km/h".format(Locale.US, metersPerSecond * 3.6f)
    }

    private fun formatTime(timestamp: Long): String {
        return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))
    }
}
