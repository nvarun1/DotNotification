/*
 * Dot Notification
 * Festivals.kt: Dates of festivals (Diwali, Holi, Eid and more) for the festival skies.
 *
 * Author:    Nikhil Kumar Varun
 * GitHub:    https://github.com/nvarun1
 * LinkedIn:  https://www.linkedin.com/in/nikhil-kumar-varun/
 * Created:   2026
 *
 * Copyright (c) 2026 Nikhil Kumar Varun. All rights reserved.
 * Made with love in India.
 */

package com.nikhilvarun.dotnotification.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.sin

/**
 * Festival days, worked out on the phone for any year, with no internet and no table to update.
 *
 * Diwali, Holi and Navratri follow the Hindu lunar calendar and Eid the Islamic one, so their
 * dates move every year. They come from the moon's phases (Meeus, *Astronomical Algorithms*,
 * ch. 49, accurate to minutes) and the months they fall in:
 *  - **Navratri** starts the day after the new moon that begins Ashvin, the lunar month in which
 *    the sun enters Libra (about 17 October). It runs nine nights to Dussehra, with a day to spare.
 *  - **Diwali** is the new moon that ends Ashvin: the evening it falls on, with Dhanteras before
 *    and Bhai Dooj after.
 *  - **Holi** is the day after the full moon of Phalguna, the lunar month in which the sun enters
 *    Pisces (about 14 March). Going by the month the sun enters keeps leap months right.
 *  - **Eid al-Fitr and Eid al-Adha** use the arithmetic Islamic calendar. The real date waits on
 *    the moon being sighted, which can be a day or two later, so the window is a little wider.
 *  - **Christmas** runs from 20 December to New Year's Day.
 * Dates are worked out in Indian time, the festivals' home; each shows for a few days around it.
 */
object Festivals {

    /** The festival being celebrated on [cal]'s date, or null. */
    fun today(cal: Calendar = Calendar.getInstance()): Sky? {
        val day = dayNumber(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
        return windows(cal.get(Calendar.YEAR)).firstOrNull { day in it.days }?.sky
    }

    /** The next festival from [cal]'s date (today's included), with its first day, for the Theme screen. */
    fun next(cal: Calendar = Calendar.getInstance()): Pair<Sky, Calendar>? {
        val year = cal.get(Calendar.YEAR)
        val day = dayNumber(year, cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
        val w = (windows(year) + windows(year + 1)).filter { it.days.last >= day }.minByOrNull { it.days.first } ?: return null
        return w.sky to calendarOf(w.main)
    }

    private class Window(val sky: Sky, val days: IntRange, val main: Int)

    /** Every festival window that touches [year], as day numbers (days since 1 Jan 1970). */
    private fun windows(year: Int): List<Window> {
        val out = mutableListOf<Window>()
        for (y in year - 1..year) {
            // Ashvin begins at the last new moon before the sun enters Libra.
            val ashvin = lastPhaseBefore(julianDay(y, 10, 17), full = false)
            val navratri = istDay(ashvin.jd - 0.25) + 1 // the first sunrise after that new moon
            // Nine nights and Dussehra; some years a tithi repeats and Dussehra falls a day later.
            out += Window(Sky.Navratri, navratri..navratri + 10, navratri)
            val diwali = istDay(phaseJd(ashvin.k + 1) - 0.75) // the evening the new moon is in
            out += Window(Sky.Diwali, diwali - 2..diwali + 2, diwali)
            // Phalguna begins at the last new moon before the sun enters Pisces; Holi follows its full moon.
            val phalguna = lastPhaseBefore(julianDay(y, 3, 14), full = false)
            val holi = istDay(phaseJd(phalguna.k + 0.5) - 0.75) + 1
            out += Window(Sky.Holi, holi - 1..holi + 1, holi)
            out += Window(Sky.Christmas, dayNumber(y, 12, 20)..dayNumber(y + 1, 1, 1), dayNumber(y, 12, 25))
        }
        // Islamic years are 11 days shorter, so look at every one that could touch this year.
        val firstHijri = ((year - 622) * 33 / 32)
        for (h in firstHijri - 1..firstHijri + 2) {
            val fitr = hijriDay(h, 10, 1)
            out += Window(Sky.Eid, fitr - 1..fitr + 2, fitr)
            val adha = hijriDay(h, 12, 10)
            out += Window(Sky.Eid, adha - 1..adha + 2, adha)
        }
        return out
    }

    // ---------------------------------------------------------------- Moon phases

    private class Phase(val k: Double, val jd: Double)

    /** The last new (or full) moon before Julian day [jd]. */
    private fun lastPhaseBefore(jd: Double, full: Boolean): Phase {
        var k = floor((jd - 2451550.09766) / 29.530588861) + 1 + (if (full) 0.5 else 0.0)
        while (phaseJd(k) >= jd) k -= 1
        return Phase(k, phaseJd(k))
    }

    /** Julian day of new moon number [k] (counted from January 2000), or full moon at k + 0.5. */
    private fun phaseJd(k: Double): Double {
        val t = k / 1236.85
        val jde = 2451550.09766 + 29.530588861 * k + 0.00015437 * t * t
        val m = rad(2.5534 + 29.10535670 * k)
        val mp = rad(201.5643 + 385.81693528 * k)
        val f = rad(160.7108 + 390.67050284 * k)
        val om = rad(124.7746 - 1.56375588 * k)
        val e = 1 - 0.002516 * t
        val full = k - floor(k) > 0.25
        val c = (if (full) -0.40614 else -0.40720) * sin(mp) +
            (if (full) 0.17302 else 0.17241) * e * sin(m) +
            (if (full) 0.01614 else 0.01608) * sin(2 * mp) +
            (if (full) 0.01043 else 0.01039) * sin(2 * f) +
            (if (full) 0.00734 else 0.00739) * e * sin(mp - m) -
            (if (full) 0.00515 else 0.00514) * e * sin(mp + m) +
            (if (full) 0.00209 else 0.00208) * e * e * sin(2 * m) -
            0.00111 * sin(mp - 2 * f) - 0.00057 * sin(mp + 2 * f) +
            0.00056 * e * sin(2 * mp + m) - 0.00042 * sin(3 * mp) +
            0.00042 * e * sin(m + 2 * f) + 0.00038 * e * sin(m - 2 * f) -
            0.00024 * e * sin(2 * mp - m) - 0.00017 * sin(om)
        return jde + c
    }

    private fun rad(deg: Double) = Math.toRadians(deg % 360.0)

    // ---------------------------------------------------------------- Calendars

    /** The arithmetic Islamic calendar's date as a day number. */
    private fun hijriDay(year: Int, month: Int, day: Int): Int {
        val jd = day + ceil(29.5 * (month - 1)) + (year - 1) * 354 + floor((3 + 11 * year) / 30.0) + 1948439.5 - 1
        return floor(jd + 0.5 - 2440588.0).toInt()
    }

    /** Julian day at 00:00 UTC on a date. */
    private fun julianDay(y: Int, m: Int, d: Int) = dayNumber(y, m, d) + 2440587.5

    /** The date in India (UTC+5:30) at Julian day [jd], as a day number. */
    private fun istDay(jd: Double) = floor(jd - 2440587.5 + 5.5 / 24).toInt()

    /** Days since 1 January 1970 for a calendar date. */
    private fun dayNumber(y: Int, m: Int, d: Int): Int {
        val c = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { clear(); set(y, m - 1, d) }
        return Math.floorDiv(c.timeInMillis, 86_400_000L).toInt()
    }

    private fun calendarOf(day: Int): Calendar {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = day * 86_400_000L }
        return Calendar.getInstance().apply {
            clear()
            set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH))
        }
    }
}
