package com.lichviet.thoitiet

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

data class LunarDateInfo(
    val day: Int,
    val month: Int,
    val year: Int,
    val isLeap: Boolean,
    val canChiDay: String,
    val canChiMonth: String,
    val canChiYear: String,
    val hoangDaoHours: String,
    val holidayName: String?
)

data class HolidayItem(
    val name: String,
    val dateLabel: String,
    val isLunar: Boolean,
    val day: Int,
    val month: Int,
    val description: String
)

object LunarCalendarHelper {
    private val CAN = listOf("Giáp", "Ất", "Bính", "Đinh", "Mậu", "Kỷ", "Canh", "Tân", "Nhâm", "Quý")
    private val CHI = listOf("Tý", "Sửu", "Dần", "Mão", "Thìn", "Tỵ", "Ngọ", "Mùi", "Thân", "Dậu", "Tuất", "Hợi")
    private val HOANG_DAO_BY_CHI = mapOf(
        0 to "Tý, Sửu, Mão, Ngọ, Thân, Dậu",
        6 to "Tý, Sửu, Mão, Ngọ, Thân, Dậu",
        1 to "Dần, Mão, Tỵ, Thân, Tuất, Hợi",
        7 to "Dần, Mão, Tỵ, Thân, Tuất, Hợi",
        2 to "Tý, Sửu, Thìn, Tỵ, Mùi, Tuất",
        8 to "Tý, Sửu, Thìn, Tỵ, Mùi, Tuất",
        3 to "Tý, Dần, Mão, Ngọ, Mùi, Dậu",
        9 to "Tý, Dần, Mão, Ngọ, Mùi, Dậu",
        4 to "Dần, Thìn, Tỵ, Thân, Dậu, Hợi",
        10 to "Dần, Thìn, Tỵ, Thân, Dậu, Hợi",
        5 to "Sửu, Thìn, Ngọ, Mùi, Tuất, Hợi",
        11 to "Sửu, Thìn, Ngọ, Mùi, Tuất, Hợi"
    )

    val DEFAULT_HOLIDAYS = listOf(
        HolidayItem("Tết Dương Lịch", "01/01 Dương lịch", false, 1, 1, "Ngày đầu năm mới theo Dương lịch"),
        HolidayItem("Tết Nguyên Đán", "01/01 Âm lịch", true, 1, 1, "Tết cổ truyền lớn nhất của dân tộc Việt Nam"),
        HolidayItem("Rằm Tháng Giêng", "15/01 Âm lịch", true, 15, 1, "Tết Nguyên Tiêu, lễ cúng đầu năm"),
        HolidayItem("Giỗ Tổ Hùng Vương", "10/03 Âm lịch", true, 10, 3, "Quốc giỗ tưởng nhớ các Vua Hùng dựng nước"),
        HolidayItem("Giải phóng miền Nam", "30/04 Dương lịch", false, 30, 4, "Ngày Thống nhất đất nước"),
        HolidayItem("Quốc tế Lao động", "01/05 Dương lịch", false, 1, 5, "Ngày kỷ niệm phong trào công nhân"),
        HolidayItem("Lễ Vu Lan", "15/07 Âm lịch", true, 15, 7, "Mùa báo hiếu cha mẹ"),
        HolidayItem("Quốc Khánh Việt Nam", "02/09 Dương lịch", false, 2, 9, "Kỷ niệm ngày Chủ tịch Hồ Chí Minh đọc Tuyên ngôn Độc lập"),
        HolidayItem("Tết Trung Thu", "15/08 Âm lịch", true, 15, 8, "Tết trông trăng, Tết thiếu nhi"),
        HolidayItem("Ông Công Ông Táo", "23/12 Âm lịch", true, 23, 12, "Tiễn Táo Quân chầu trời")
    )

    private fun jdFromDate(dd: Int, mm: Int, yy: Int): Int {
        val a = (14 - mm) / 12
        val y = yy + 4800 - a
        val m = mm + 12 * a - 3
        var jd = dd + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
        if (jd < 2299161) {
            jd = dd + (153 * m + 2) / 5 + 365 * y + y / 4 - 32083
        }
        return jd
    }

    private fun getNewMoonDay(k: Int, timeZone: Double): Int {
        val t = k / 1236.85
        val t2 = t * t
        val t3 = t2 * t
        val dr = PI / 180.0
        var jd1 = 2415020.75933 + 29.53058868 * k + 0.0001178 * t2 - 0.000000155 * t3
        jd1 += 0.00033 * sin((166.56 + 132.87 * t - 0.009173 * t2) * dr)
        val m = 359.2242 + 29.10535608 * k - 0.0000333 * t2 - 0.00000347 * t3
        val mpr = 306.0253 + 385.81691806 * k + 0.0107306 * t2 + 0.00001236 * t3
        val f = 21.2964 + 390.67050646 * k - 0.0016528 * t2 - 0.00000239 * t3
        var c1 = (0.1734 - 0.000393 * t) * sin(m * dr) + 0.0021 * sin(2 * dr * m)
        c1 = c1 - 0.4068 * sin(mpr * dr) + 0.0161 * sin(dr * 2 * mpr)
        c1 -= 0.0004 * sin(dr * 3 * mpr)
        c1 = c1 + 0.0104 * sin(dr * 2 * f) - 0.0051 * sin(dr * (m + mpr))
        c1 = c1 - 0.0074 * sin(dr * (m - mpr)) + 0.0004 * sin(dr * (2 * f + m))
        c1 = c1 - 0.0004 * sin(dr * (2 * f - m)) - 0.0006 * sin(dr * (2 * f + mpr))
        c1 = c1 + 0.0010 * sin(dr * (2 * f - mpr)) + 0.0005 * sin(dr * (2 * mpr + m))
        val deltat = if (t < -11) {
            0.001 + 0.000839 * t + 0.0002261 * t2 - 0.00000845 * t3 - 0.000000081 * t * t3
        } else {
            -0.000278 + 0.000265 * t + 0.000262 * t2
        }
        val jdNew = jd1 + c1 - deltat
        return floor(jdNew + 0.5 + timeZone / 24.0).toInt()
    }

    private fun getSunLongitude(jdn: Int, timeZone: Double): Int {
        val t = (jdn - 2451545.5 - timeZone / 24.0) / 36525.0
        val t2 = t * t
        val dr = PI / 180.0
        val m = 357.52910 + 35999.05030 * t - 0.0001559 * t2 - 0.00000048 * t * t2
        val l0 = 280.46645 + 36000.76983 * t + 0.0003032 * t2
        var dl = (1.914600 - 0.004817 * t - 0.000014 * t2) * sin(dr * m)
        dl += (0.019993 - 0.000101 * t) * sin(dr * 2 * m) + 0.000290 * sin(dr * 3 * m)
        var l = l0 + dl
        l *= dr
        l -= PI * 2 * floor(l / (PI * 2))
        return floor(l / PI * 6).toInt()
    }

    private fun getLunarMonth11(yy: Int, timeZone: Double): Int {
        val off = jdFromDate(31, 12, yy) - 2415021
        val k = floor(off / 29.530588853).toInt()
        var nm = getNewMoonDay(k, timeZone)
        val sunLong = getSunLongitude(nm, timeZone)
        if (sunLong >= 9) {
            nm = getNewMoonDay(k - 1, timeZone)
        }
        return nm
    }

    private fun getLeapMonthOffset(a11: Int, timeZone: Double): Int {
        val k = floor((a11 - 2415021.076998695) / 29.530588853 + 0.5).toInt()
        var last: Int
        var i = 1
        var arc = getSunLongitude(getNewMoonDay(k + i, timeZone), timeZone)
        do {
            last = arc
            i++
            arc = getSunLongitude(getNewMoonDay(k + i, timeZone), timeZone)
        } while (arc != last && i < 14)
        return i - 1
    }

    fun convertSolar2Lunar(dd: Int, mm: Int, yy: Int, timeZone: Double = 7.0): LunarDateInfo {
        val dayNumber = jdFromDate(dd, mm, yy)
        val k = floor((dayNumber - 2415021.076998695) / 29.530588853).toInt()
        var monthStart = getNewMoonDay(k + 1, timeZone)
        if (monthStart > dayNumber) {
            monthStart = getNewMoonDay(k, timeZone)
        }
        var a11 = getLunarMonth11(yy, timeZone)
        var b11 = a11
        var lunarYear: Int
        if (a11 >= monthStart) {
            lunarYear = yy
            a11 = getLunarMonth11(yy - 1, timeZone)
        } else {
            lunarYear = yy + 1
            b11 = getLunarMonth11(yy + 1, timeZone)
        }
        val lunarDay = dayNumber - monthStart + 1
        val diff = floor((monthStart - a11) / 29.0).toInt()
        var lunarLeap = false
        var lunarMonth = diff + 11
        if (b11 - a11 > 365) {
            val leapMonthDiff = getLeapMonthOffset(a11, timeZone)
            if (diff >= leapMonthDiff) {
                lunarMonth = diff + 10
                if (diff == leapMonthDiff) {
                    lunarLeap = true
                }
            }
        }
        if (lunarMonth > 12) lunarMonth -= 12
        if (lunarMonth >= 11 && diff < 4) lunarYear -= 1

        val canDay = CAN[(dayNumber + 9) % 10]
        val chiDayIndex = (dayNumber + 1) % 12
        val chiDay = CHI[chiDayIndex]
        val canYear = CAN[(lunarYear + 6) % 10]
        val chiYear = CHI[(lunarYear + 8) % 12]
        val canMonth = CAN[(lunarYear * 12 + lunarMonth + 3) % 10]
        val chiMonth = CHI[(lunarMonth + 1) % 12]

        val holiday = DEFAULT_HOLIDAYS.firstOrNull {
            if (it.isLunar) (it.day == lunarDay && it.month == lunarMonth)
            else (it.day == dd && it.month == mm)
        }?.name

        return LunarDateInfo(
            day = lunarDay,
            month = lunarMonth,
            year = lunarYear,
            isLeap = lunarLeap,
            canChiDay = "$canDay $chiDay",
            canChiMonth = "$canMonth $chiMonth",
            canChiYear = "$canYear $chiYear",
            hoangDaoHours = HOANG_DAO_BY_CHI[chiDayIndex] ?: "",
            holidayName = holiday
        )
    }

    fun getTodaySolar(): Triple<Int, Int, Int> {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("GMT+7"))
        return Triple(
            cal.get(Calendar.DAY_OF_MONTH),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.YEAR)
        )
    }
}
