package com.lichviet.thoitiet

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar

data class CityWeather(
    val name: String,
    val temp: Int,
    val condition: String,
    val humidity: Int,
    val wind: String,
    val uv: String,
    val gradientColors: List<Color>,
    val hourly: List<Pair<String, Int>>
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var isDark by remember { mutableStateOf(false) }
            val colorScheme = if (isDark) darkColorScheme(
                primary = Color(0xFFFFB4AB),
                secondary = Color(0xFF90CAF9)
            ) else lightColorScheme(
                primary = Color(0xFFB71C1C),
                secondary = Color(0xFF0277BD),
                background = Color(0xFFF6F7FB)
            )

            MaterialTheme(colorScheme = colorScheme) {
                LichVietApp(isDark = isDark, onToggleDark = { isDark = !isDark })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LichVietApp(isDark: Boolean, onToggleDark: () -> Unit) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val cities = remember {
        listOf(
            CityWeather("Vĩnh Long", 31, "Nắng nhẹ, gió mát", 72, "12 km/h", "Cao (8)",
                listOf(Color(0xFF0288D1), Color(0xFF26C6DA)),
                listOf("09:00" to 28, "12:00" to 32, "15:00" to 31, "18:00" to 28, "21:00" to 26)),
            CityWeather("TP. Hồ Chí Minh", 33, "Nắng ấm", 68, "14 km/h", "Rất cao (9)",
                listOf(Color(0xFFEF6C00), Color(0xFFFFA726)),
                listOf("09:00" to 30, "12:00" to 34, "15:00" to 33, "18:00" to 29, "21:00" to 27)),
            CityWeather("Hà Nội", 24, "Trời dịu mát, nhiều mây", 78, "10 km/h", "Trung bình (4)",
                listOf(Color(0xFF3949AB), Color(0xFF5C6BC0)),
                listOf("09:00" to 22, "12:00" to 25, "15:00" to 24, "18:00" to 21, "21:00" to 19)),
            CityWeather("Đà Nẵng", 28, "Nắng đẹp ven biển", 74, "16 km/h", "Cao (7)",
                listOf(Color(0xFF00897B), Color(0xFF4DB6AC)),
                listOf("09:00" to 26, "12:00" to 29, "15:00" to 28, "18:00" to 25, "21:00" to 24)),
            CityWeather("Đà Lạt", 19, "Se lạnh, sương nhẹ", 85, "8 km/h", "Thấp (3)",
                listOf(Color(0xFF2E7D32), Color(0xFF66BB6A)),
                listOf("09:00" to 17, "12:00" to 21, "15:00" to 19, "18:00" to 15, "21:00" to 14))
        )
    }
    var selectedCity by remember { mutableStateOf(cities[0]) }
    val today = remember { LunarCalendarHelper.getTodaySolar() }
    val todayLunar = remember { LunarCalendarHelper.convertSolar2Lunar(today.first, today.second, today.third) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Lịch Việt & Thời Tiết", fontWeight = FontWeight.Bold, fontSize = 19.sp)
                        Text("Hôm nay: ${today.first}/${today.second}/${today.third}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                actions = {
                    IconButton(onClick = onToggleDark) {
                        Icon(if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode, contentDescription = "Đổi giao diện")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Rounded.WbSunny, null) },
                    label = { Text("Hôm nay") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Rounded.CalendarMonth, null) },
                    label = { Text("Lịch Tháng") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Rounded.Celebration, null) },
                    label = { Text("Ngày Lễ") }
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (selectedTab) {
                0 -> TodayScreen(cities, selectedCity, { selectedCity = it }, today, todayLunar)
                1 -> MonthCalendarScreen(today)
                2 -> HolidaysScreen()
            }
        }
    }
}

@Composable
fun TodayScreen(
    cities: List<CityWeather>,
    selectedCity: CityWeather,
    onSelectCity: (CityWeather) -> Unit,
    today: Triple<Int, Int, Int>,
    lunar: LunarDateInfo
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(cities) { city ->
                    FilterChip(
                        selected = city.name == selectedCity.name,
                        onClick = { onSelectCity(city) },
                        label = { Text(city.name) }
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .background(Brush.linearGradient(selectedCity.gradientColors))
                        .padding(20.dp)
                        .fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(selectedCity.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                Text(selectedCity.condition, color = Color.White.copy(alpha = 0.9f), fontSize = 14.sp)
                            }
                            Text("${selectedCity.temp}°", color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Độ ẩm: ${selectedCity.humidity}%", color = Color.White, fontSize = 13.sp)
                            Text("Gió: ${selectedCity.wind}", color = Color.White, fontSize = 13.sp)
                            Text("UV: ${selectedCity.uv}", color = Color.White, fontSize = 13.sp)
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            selectedCity.hourly.forEach { (hour, temp) ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(hour, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                                    Text("$temp°", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("DƯƠNG LỊCH", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            Text("Ngày ${today.first}", fontSize = 36.sp, fontWeight = FontWeight.ExtraBold)
                            Text("Tháng ${today.second} năm ${today.third}", fontSize = 15.sp)
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("ÂM LỊCH", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                Text("${lunar.day}/${lunar.month}", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                Text("Năm ${lunar.canChiYear}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                    Text("• Ngày ${lunar.canChiDay} — Tháng ${lunar.canChiMonth}", fontSize = 14.sp)
                    Spacer(Modifier.height(4.dp))
                    Text("• Giờ Hoàng Đạo: ${lunar.hoangDaoHours}", fontSize = 14.sp)
                    if (lunar.holidayName != null) {
                        Spacer(Modifier.height(8.dp))
                        AssistChip(
                            onClick = {},
                            label = { Text("Sự kiện: ${lunar.holidayName}", fontWeight = FontWeight.Bold) },
                            leadingIcon = { Icon(Icons.Rounded.Star, null) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MonthCalendarScreen(today: Triple<Int, Int, Int>) {
    var viewMonth by remember { mutableIntStateOf(today.second) }
    var viewYear by remember { mutableIntStateOf(today.third) }
    var selectedDay by remember { mutableIntStateOf(today.first) }

    val cal = Calendar.getInstance().apply { set(viewYear, viewMonth - 1, 1) }
    val firstDayOfWeek = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7 // T2 = 0 .. CN = 6
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val selectedLunar = LunarCalendarHelper.convertSolar2Lunar(selectedDay, viewMonth, viewYear)

    Column(modifier = Modifier.padding(16.dp).fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                if (viewMonth == 1) { viewMonth = 12; viewYear-- } else viewMonth--
                selectedDay = 1
            }) { Icon(Icons.Rounded.ChevronLeft, null) }
            Text("Tháng $viewMonth / $viewYear", fontSize = 19.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = {
                if (viewMonth == 12) { viewMonth = 1; viewYear++ } else viewMonth++
                selectedDay = 1
            }) { Icon(Icons.Rounded.ChevronRight, null) }
        }

        val weekLabels = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
        Row(modifier = Modifier.fillMaxWidth()) {
            weekLabels.forEachIndexed { idx, label ->
                Text(
                    label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold,
                    color = if (idx == 6) Color(0xFFD32F2F) else MaterialTheme.colorScheme.onSurface
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        val totalCells = firstDayOfWeek + daysInMonth
        val rows = (totalCells + 6) / 7
        for (r in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (c in 0 until 7) {
                    val cellIndex = r * 7 + c
                    val dayNum = cellIndex - firstDayOfWeek + 1
                    if (dayNum in 1..daysInMonth) {
                        val lunar = LunarCalendarHelper.convertSolar2Lunar(dayNum, viewMonth, viewYear)
                        val isSelected = dayNum == selectedDay
                        val isSpecial = lunar.day == 1 || lunar.day == 15 || lunar.holidayName != null
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(2.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                .clickable { selectedDay = dayNum }
                                .padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "$dayNum",
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else if (c == 6) Color(0xFFD32F2F) else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                if (lunar.day == 1) "${lunar.day}/${lunar.month}" else "${lunar.day}",
                                fontSize = 10.sp,
                                color = if (isSelected) Color.White.copy(alpha = 0.9f)
                                else if (isSpecial) Color(0xFFD32F2F)
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "Dương lịch: $selectedDay/$viewMonth/$viewYear  •  Âm lịch: ${selectedLunar.day}/${selectedLunar.month}/${selectedLunar.year}",
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text("Ngày ${selectedLunar.canChiDay}, tháng ${selectedLunar.canChiMonth}, năm ${selectedLunar.canChiYear}", fontSize = 13.sp)
                Text("Giờ Hoàng Đạo: ${selectedLunar.hoangDaoHours}", fontSize = 13.sp)
                if (selectedLunar.holidayName != null) {
                    Text("Lễ: ${selectedLunar.holidayName}", color = Color(0xFFD32F2F), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
fun HolidaysScreen() {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Ngày Lễ & Tết Việt Nam", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
        }
        items(LunarCalendarHelper.DEFAULT_HOLIDAYS) { item ->
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (item.isLunar) Color(0xFFFFEBEE) else Color(0xFFE3F2FD)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (item.isLunar) "Âm" else "Dương",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (item.isLunar) Color(0xFFC62828) else Color(0xFF1565C0)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(item.dateLabel, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                        Text(item.description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
