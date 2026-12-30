package com.geminids.live.astronomy

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class HorizontalCoord(
    val azimuthDeg: Double,
    val altitudeDeg: Double
)

data class Star(
    val name: String,
    val raDeg: Double,
    val decDeg: Double,
    val mag: Double,
    val constellation: String
)

data class Constellation(
    val name: String,
    val stars: List<Star>,
    val edges: List<Pair<Int, Int>>
)

data class ForecastSlot(
    val label: String,
    val utcMillis: Long,
    val radiantAlt: Double,
    val radiantAz: Double,
    val idealZhr: Double,
    val expectedRate: Int,
    val optimumAlt: Double,
    val optimumAz: Double
)

data class SkySnapshot(
    val utcMillis: Long,
    val radiant: HorizontalCoord,
    val optimum: HorizontalCoord,
    val idealZhr: Int,
    val expectedRate: Int,
    val isRadiantVisible: Boolean,
    val peakTimeLabel: String,
    val moonPhaseNote: String
)

object SkyMath {
    const val DEFAULT_LAT = 19.0302730
    const val DEFAULT_LON = 72.8880788
    val IST_ZONE: ZoneId = ZoneId.of("Asia/Kolkata")

    // Geminids radiant near Castor (J2000): RA 7h 28m = 112.0 deg, Dec +33.0 deg
    const val GEMINIDS_RA_DEG = 112.0
    const val GEMINIDS_DEC_DEG = 33.0

    // Peak night window: Dec 13, 2026 19:00 IST -> Dec 14, 2026 06:00 IST
    val PEAK_START_UTC_MS: Long = ZonedDateTime.of(
        LocalDateTime.of(2026, 12, 13, 19, 0),
        IST_ZONE
    ).toInstant().toEpochMilli()

    val PEAK_END_UTC_MS: Long = ZonedDateTime.of(
        LocalDateTime.of(2026, 12, 14, 6, 0),
        IST_ZONE
    ).toInstant().toEpochMilli()

    val PEAK_BEST_UTC_MS: Long = ZonedDateTime.of(
        LocalDateTime.of(2026, 12, 14, 2, 0),
        IST_ZONE
    ).toInstant().toEpochMilli()

    fun degToRad(d: Double): Double = d * PI / 180.0
    fun radToDeg(r: Double): Double = r * 180.0 / PI

    fun normalize360(deg: Double): Double {
        var x = deg % 360.0
        if (x < 0.0) x += 360.0
        return x
    }

    fun shortestAngleDiff(targetDeg: Double, currentDeg: Double): Double {
        var diff = (targetDeg - currentDeg + 540.0) % 360.0 - 180.0
        if (diff < -180.0) diff += 360.0
        return diff
    }

    fun angularSeparationDeg(a: HorizontalCoord, b: HorizontalCoord): Double {
        val alt1 = degToRad(a.altitudeDeg)
        val alt2 = degToRad(b.altitudeDeg)
        val daz = degToRad(a.azimuthDeg - b.azimuthDeg)
        val cosSep = (sin(alt1) * sin(alt2) + cos(alt1) * cos(alt2) * cos(daz))
            .coerceIn(-1.0, 1.0)
        return radToDeg(acos(cosSep))
    }

    private fun julianDay(utcMillis: Long): Double {
        return utcMillis / 86400000.0 + 2440587.5
    }

    private fun gmstDegrees(utcMillis: Long): Double {
        val jd = julianDay(utcMillis)
        val d = jd - 2451545.0
        return normalize360(280.46061837 + 360.98564736629 * d)
    }

    fun equatorialToHorizontal(
        raDeg: Double,
        decDeg: Double,
        latDeg: Double,
        lonDeg: Double,
        utcMillis: Long
    ): HorizontalCoord {
        val lstDeg = normalize360(gmstDegrees(utcMillis) + lonDeg)
        val haRad = degToRad(normalize360(lstDeg - raDeg))
        val decRad = degToRad(decDeg)
        val latRad = degToRad(latDeg)

        val sinAlt = (sin(decRad) * sin(latRad) + cos(decRad) * cos(latRad) * cos(haRad))
            .coerceIn(-1.0, 1.0)
        val altRad = asin(sinAlt)
        val cosAlt = cos(altRad).coerceAtLeast(1e-6)

        val sinAz = -cos(decRad) * sin(haRad) / cosAlt
        val cosAz = (sin(decRad) - sin(altRad) * sin(latRad)) / (cosAlt * cos(latRad).coerceAtLeast(1e-6))
        val azDeg = normalize360(radToDeg(atan2(sinAz, cosAz)))
        val altDeg = radToDeg(altRad)
        return HorizontalCoord(azDeg, altDeg)
    }

    /**
     * Optimal sky patch to look for long, bright Geminid trails:
     * ~45 deg away from radiant, biased toward zenith/comfort altitude (35..65 deg)
     * so observer avoids city horizon haze and neck strain.
     */
    fun computeOptimumViewing(radiant: HorizontalCoord): HorizontalCoord {
        if (radiant.altitudeDeg < 5.0) {
            return HorizontalCoord(
                azimuthDeg = normalize360(radiant.azimuthDeg),
                altitudeDeg = 35.0
            )
        }
        val offsetAz = if (radiant.azimuthDeg < 180.0) {
            // Radiant rising in East: look slightly South-East or South higher up
            normalize360(radiant.azimuthDeg + 42.0)
        } else {
            // Radiant setting in West: look slightly North-West or South-West
            normalize360(radiant.azimuthDeg - 42.0)
        }
        val idealAlt = (radiant.altitudeDeg - 14.0).coerceIn(36.0, 62.0)
        return HorizontalCoord(offsetAz, idealAlt)
    }

    fun bortleVisibilityFactor(bortle: Int): Double {
        return when (bortle.coerceIn(1, 9)) {
            1 -> 1.00
            2 -> 0.90
            3 -> 0.78
            4 -> 0.65
            5 -> 0.50
            6 -> 0.36
            7 -> 0.25
            8 -> 0.17
            else -> 0.12
        }
    }

    fun computeSnapshot(
        latDeg: Double,
        lonDeg: Double,
        utcMillis: Long,
        bortle: Int
    ): SkySnapshot {
        val radiant = equatorialToHorizontal(GEMINIDS_RA_DEG, GEMINIDS_DEC_DEG, latDeg, lonDeg, utcMillis)
        val optimum = computeOptimumViewing(radiant)

        // Base Geminid ZHR peaks near 150/hr on Dec 14 ~02:00 IST
        val hoursFromPeak = abs(utcMillis - PEAK_BEST_UTC_MS) / 3_600_000.0
        val activityEnvelope = when {
            hoursFromPeak <= 12.0 -> 1.0 - 0.025 * hoursFromPeak
            hoursFromPeak <= 48.0 -> (0.7 - (hoursFromPeak - 12.0) * 0.012).coerceAtLeast(0.25)
            else -> 0.85 // preview simulation factor when outside peak week
        }
        val sinAlt = sin(degToRad(radiant.altitudeDeg.coerceAtLeast(0.0)))
        val idealZhr = if (radiant.altitudeDeg > 0.0) {
            (150.0 * activityEnvelope * sinAlt).roundToInt().coerceAtLeast(0)
        } else 0

        val expected = (idealZhr * bortleVisibilityFactor(bortle)).roundToInt()

        return SkySnapshot(
            utcMillis = utcMillis,
            radiant = radiant,
            optimum = optimum,
            idealZhr = idealZhr,
            expectedRate = expected,
            isRadiantVisible = radiant.altitudeDeg > 2.0,
            peakTimeLabel = "01:30 – 03:30 IST",
            moonPhaseNote = "Dec 13–14 · Dark sky after 22:00"
        )
    }

    fun buildPeakNightForecast(latDeg: Double, lonDeg: Double, bortle: Int): List<ForecastSlot> {
        val slots = mutableListOf<ForecastSlot>()
        val start = ZonedDateTime.of(LocalDateTime.of(2026, 12, 13, 19, 0), IST_ZONE)
        for (h in 0..11) {
            val zdt = start.plusHours(h.toLong())
            val ms = zdt.toInstant().toEpochMilli()
            val snap = computeSnapshot(latDeg, lonDeg, ms, bortle)
            val label = String.format("%02d:00", zdt.hour)
            slots.add(
                ForecastSlot(
                    label = label,
                    utcMillis = ms,
                    radiantAlt = snap.radiant.altitudeDeg,
                    radiantAz = snap.radiant.azimuthDeg,
                    idealZhr = snap.idealZhr.toDouble(),
                    expectedRate = snap.expectedRate,
                    optimumAlt = snap.optimum.altitudeDeg,
                    optimumAz = snap.optimum.azimuthDeg
                )
            )
        }
        return slots
    }

    fun formatIstTime(utcMillis: Long): String {
        val zdt = Instant.ofEpochMilli(utcMillis).atZone(IST_ZONE)
        val hour = zdt.hour
        val min = zdt.minute
        return String.format("%02d:%02d IST", hour, min)
    }

    fun compassCardinal(azimuthDeg: Double): String {
        val dirs = arrayOf(
            "N", "NNE", "NE", "ENE",
            "E", "ESE", "SE", "SSE",
            "S", "SSW", "SW", "WSW",
            "W", "WNW", "NW", "NNW"
        )
        val idx = ((normalize360(azimuthDeg) + 11.25) / 22.5).toInt() % 16
        return dirs[idx]
    }

    fun distanceToTarget(phoneAz: Double, phoneAlt: Double, target: HorizontalCoord): Double {
        return angularSeparationDeg(
            HorizontalCoord(phoneAz, phoneAlt),
            target
        )
    }

    fun bearingLabel(deltaDeg: Double): String {
        val absD = abs(deltaDeg).roundToInt()
        return when {
            absD <= 5 -> "ON AZ"
            deltaDeg > 0 -> "R ${absD}°"
            else -> "L ${absD}°"
        }
    }

    fun elevationLabel(deltaDeg: Double): String {
        val absD = abs(deltaDeg).roundToInt()
        return when {
            absD <= 5 -> "ON ALT"
            deltaDeg > 0 -> "UP ${absD}°"
            else -> "DN ${absD}°"
        }
    }

    // Major winter constellations visible around the Geminids radiant (RA ~4h..8h, Dec -20°..+50°)
    val constellations: List<Constellation> = listOf(
        Constellation(
            name = "Gemini",
            stars = listOf(
                Star("Castor", 113.65, 31.89, 1.58, "Gemini"),
                Star("Pollux", 116.33, 28.03, 1.14, "Gemini"),
                Star("Alhena", 99.43, 16.40, 1.93, "Gemini"),
                Star("Wasat", 110.03, 21.98, 3.53, "Gemini"),
                Star("Mebsuta", 100.98, 25.13, 2.98, "Gemini"),
                Star("Tejat", 95.74, 22.51, 2.88, "Gemini"),
                Star("Mekbuda", 105.62, 20.57, 4.00, "Gemini")
            ),
            edges = listOf(
                0 to 1, 0 to 4, 4 to 5, 1 to 3, 3 to 6, 6 to 2, 3 to 2
            )
        ),
        Constellation(
            name = "Orion",
            stars = listOf(
                Star("Betelgeuse", 88.79, 7.41, 0.42, "Orion"),
                Star("Bellatrix", 81.28, 6.35, 1.64, "Orion"),
                Star("Alnitak", 85.19, -1.94, 1.77, "Orion"),
                Star("Alnilam", 84.05, -1.20, 1.69, "Orion"),
                Star("Mintaka", 83.00, -0.30, 2.23, "Orion"),
                Star("Saiph", 86.94, -9.67, 2.09, "Orion"),
                Star("Rigel", 78.63, -8.20, 0.13, "Orion")
            ),
            edges = listOf(
                0 to 1, 0 to 2, 1 to 4, 2 to 3, 3 to 4, 2 to 5, 4 to 6, 5 to 6
            )
        ),
        Constellation(
            name = "Taurus",
            stars = listOf(
                Star("Aldebaran", 68.98, 16.51, 0.85, "Taurus"),
                Star("Elnath", 81.57, 28.61, 1.65, "Taurus"),
                Star("Zeta Tau", 84.41, 21.14, 3.00, "Taurus"),
                Star("Gamma Tau", 64.95, 15.63, 3.65, "Taurus"),
                Star("Epsilon Tau", 67.15, 19.18, 3.53, "Taurus")
            ),
            edges = listOf(
                0 to 3, 3 to 4, 4 to 1, 0 to 2
            )
        ),
        Constellation(
            name = "Auriga",
            stars = listOf(
                Star("Capella", 79.17, 46.00, 0.08, "Auriga"),
                Star("Menkalinan", 89.88, 44.95, 1.90, "Auriga"),
                Star("Theta Aur", 89.93, 37.21, 2.62, "Auriga"),
                Star("Elnath", 81.57, 28.61, 1.65, "Auriga"),
                Star("Iota Aur", 74.25, 33.17, 2.69, "Auriga")
            ),
            edges = listOf(
                0 to 1, 1 to 2, 2 to 3, 3 to 4, 4 to 0
            )
        ),
        Constellation(
            name = "Canis Major",
            stars = listOf(
                Star("Sirius", 101.29, -16.72, -1.46, "Canis Major"),
                Star("Mirzam", 95.67, -17.96, 1.98, "Canis Major"),
                Star("Adhara", 104.66, -28.97, 1.50, "Canis Major"),
                Star("Wezen", 107.10, -26.39, 1.84, "Canis Major")
            ),
            edges = listOf(
                1 to 0, 0 to 3, 3 to 2
            )
        ),
        Constellation(
            name = "Canis Minor",
            stars = listOf(
                Star("Procyon", 114.83, 5.22, 0.34, "Canis Minor"),
                Star("Gomeisa", 111.79, 8.29, 2.89, "Canis Minor")
            ),
            edges = listOf(0 to 1)
        )
    )

    // Extra background stars for realistic planetarium sky dome
    val ambientStars: List<Pair<Double, Double>> by lazy {
        val list = mutableListOf<Pair<Double, Double>>()
        var seed = 13142026L
        fun nextRand(): Double {
            seed = (seed * 6364136223846793005L + 1442695040888963407L)
            return ((seed ushr 11) and 0x1FFFFFL).toDouble() / 0x200000L.toDouble()
        }
        repeat(160) {
            val ra = nextRand() * 360.0
            val dec = (nextRand() * 140.0) - 55.0
            list.add(ra to dec)
        }
        list
    }
}
