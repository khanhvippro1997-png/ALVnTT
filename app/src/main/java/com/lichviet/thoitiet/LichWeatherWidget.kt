package com.lichviet.thoitiet

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider

class LichWeatherWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = context.getSharedPreferences("lich_viet_prefs", Context.MODE_PRIVATE)
        val today = LunarCalendarHelper.getTodaySolar()
        val lunar = LunarCalendarHelper.convertSolar2Lunar(today.first, today.second, today.third)

        val loc = prefs.getString("w_loc", "Vĩnh Long") ?: "Vĩnh Long"
        val temp = prefs.getInt("w_temp", 30)
        val cond = prefs.getString("w_cond", "Nắng nhẹ") ?: "Nắng nhẹ"
        val solar = prefs.getString("w_solar", "${today.first}/${today.second}/${today.third}")
            ?: "${today.first}/${today.second}/${today.third}"
        val lunarText = prefs.getString("w_lunar", "Âm ${lunar.day}/${lunar.month} (${lunar.canChiDay})")
            ?: "Âm ${lunar.day}/${lunar.month}"

        provideContent {
            WidgetContent(
                loc = loc,
                temp = temp,
                cond = cond,
                solar = solar,
                lunarText = lunarText
            )
        }
    }
}

@Composable
private fun WidgetContent(
    loc: String,
    temp: Int,
    cond: String,
    solar: String,
    lunarText: String
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(20.dp)
            .background(ColorProvider(Color(0xFF0F2942)))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = loc,
                    style = TextStyle(
                        color = ColorProvider(Color.White),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = cond,
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFB3E5FC)),
                        fontSize = 12.sp
                    )
                )
            }
            Text(
                text = "${temp}°C",
                style = TextStyle(
                    color = ColorProvider(Color.White),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }

        Spacer(GlanceModifier.height(8.dp))

        Text(
            text = "Dương: $solar  •  $lunarText",
            style = TextStyle(
                color = ColorProvider(Color(0xFFFFE082)),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        )
    }
}

class LichWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LichWeatherWidget()
}
