package com.lichviet.thoitiet

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.launch
import java.util.Calendar

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var isDark by remember { mutableStateOf(false) }
            val colorScheme = if (isDark) {
                darkColorScheme(
                    primary = Color(0xFFFFB4AB),
                    secondary = Color(0xFF90CAF9)
                )
            } else {
                lightColorScheme(
                    primary = Color(0xFFB71C1C),
                    secondary = Color(0xFF0277BD),
                    background = Color(0xFFF6F7FB)
                )
            }

            MaterialTheme(colorScheme = colorScheme) {
                LichVietApp(isDark = isDark, onToggleDark = { isDark = !isDark })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LichVietApp(isDark: Boolean, onToggleDark: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }

    val today = remember { LunarCalendarHelper.getTodaySolar() }
    val todayLunar = remember { LunarCalendarHelper.convertSolar2Lunar(today.first, today.second, today.third) }

    var weather by remember {
        mutableStateOf(
            LiveWeatherData(
                locationName = "Vĩnh Long",
                tempC = 30,
                condition = "Đang tải thời tiết...",
                humidity = 75,
                windKmh = 10,
                isGps = false,
                gradientColors = listOf(Color(0xFF0288D1), Color(0xFF26C6DA)),
                hourly = listOf("09:00" to 28, "12:00" to 32, "15:00" to 31, "18:00" to 28, "21:00" to 26)
            )
        )
    }
    var isLoadingWeather by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    fun syncWidgetAndSave(data: LiveWeatherData) {
        val solarStr = "${today.first}/${today.second}/${today.third}"
        val lunarStr = "Âm ${todayLunar.day}/${todayLunar.month} (${todayLunar.canChiDay})"
        WeatherLocationService.saveWidgetSnapshot(
            context = context,
            locationName = data.locationName,
            tempC = data.tempC,
            condition = data.condition,
            solarText = solarStr,
            lunarText = lunarStr
        )
        scope.launch {
            runCatching { LichWeatherWidget().updateAll(context) }
        }
    }

    fun loadCity(name: String, lat: Double, lon: Double, isGps: Boolean) {
        scope.launch {
            isLoadingWeather = true
            statusMessage = null
            runCatching {
                WeatherLocationService.fetchWeather(lat, lon, name, isGps)
            }.onSuccess { fetched ->
                weather = fetched
                syncWidgetAndSave(fetched)
            }.onFailure {
                statusMessage = "Không tải được thời tiết mạng, kiểm tra kết nối Internet."
            }
            isLoadingWeather = false
        }
    }

    fun scanGpsNow() {
        scope.launch {
            isLoadingWeather = true
            statusMessage = "Đang quét vị trí GPS..."
            val coords = WeatherLocationService.getCurrentGpsCoordinates(context)
            if (coords != null) {
                val placeName = WeatherLocationService.resolveLocationName(context, coords.first, coords.second)
                loadCity(placeName, coords.first, coords.second, isGps = true)
            } else {
                isLoadingWeather = false
                statusMessage = "Không lấy được tọa độ GPS. Hãy bật Vị trí (GPS) trên máy hoặc chọn tỉnh thành."
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            scanGpsNow()
        } else {
            statusMessage = "Bạn chưa cấp quyền vị trí. Vẫn có thể chọn tỉnh thành thủ công."
        }
    }

    fun requestGpsWithPermission() {
        val fineOk = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarseOk = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (fineOk || coarseOk) {
            scanGpsNow()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(Unit) {
        val firstCity = WeatherLocationService.PRESET_CITIES.first()
        loadCity(firstCity.first, firstCity.second, firstCity.third, isGps = false)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Lịch Việt & Thời Tiết", fontWeight = FontWeight.Bold, fontSize = 19.sp)
                        Text(
                            "Hôm nay: ${today.first}/${today.second}/${today.third} • Âm ${todayLunar.day}/${todayLunar.month}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { requestGpsWithPermission() }) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = "Quét GPS")
                    }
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
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Rounded.Settings, null) },
                    label = { Text("Cài đặt") }
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (selectedTab) {
                0 -> TodayScreen(
                    weather = weather,
                    isLoading = isLoadingWeather,
                    statusMessage = statusMessage,
                    today = today,
                    lunar = todayLunar,
                    onScanGps = { requestGpsWithPermission() },
                    onPickCity = { name, lat, lon -> loadCity(name, lat, lon, isGps = false) }
                )
                1 -> MonthCalendarScreen(today)
                2 -> HolidaysScreen()
                3 -> SettingsScreen(
                    isDark = isDark,
                    onToggleDark = onToggleDark,
                    currentLocation = weather.locationName,
                    onScanGps = { requestGpsWithPermission() },
                    onRefreshWidget = {
                        syncWidgetAndSave(weather)
                        statusMessage = "Đã đồng bộ dữ liệu ra Widget màn hình chính."
                        selectedTab = 0
                    }
                )
            }
        }
    }
}

@Composable
fun TodayScreen(
    weather: LiveWeatherData,
    isLoading: Boolean,
    statusMessage: String?,
    today: Triple<Int, Int, Int>,
    lunar: LunarDateInfo,
    onScanGps: () -> Unit,
    onPickCity: (String, Double, Double) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onScanGps,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Quét GPS")
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(WeatherLocationService.PRESET_CITIES) { (cityName, lat, lon) ->
                        FilterChip(
                            selected = !weather.isGps && weather.locationName == cityName,
                            onClick = { onPickCity(cityName, lat, lon) },
                            label = { Text(cityName) }
                        )
                    }
                }
            }
        }

        if (statusMessage != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = statusMessage,
                        modifier = Modifier.padding(12.dp),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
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
                        .background(Brush.linearGradient(weather.gradientColors))
                        .padding(20.dp)
                        .fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (weather.isGps) "GPS • ${weather.locationName}" else weather.locationName,
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isLoading) "Đang cập nhật..." else weather.condition,
                                    color = Color.White.copy(alpha = 0.92f),
                                    fontSize = 14.sp
                                )
                            }
                            Text(
                                text = "${weather.tempC}°",
                                color = Color.White,
                                fontSize = 48.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Độ ẩm: ${weather.humidity}%", color = Color.White, fontSize = 13.sp)
                            Text("Gió: ${weather.windKmh} km/h", color = Color.White, fontSize = 13.sp)
                            Text("Nguồn: Open-Meteo", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                        }

                        if (weather.hourly.isNotEmpty()) {
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                weather.hourly.forEach { (hour, temp) ->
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
    val firstDayOfWeek = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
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

@Composable
fun SettingsScreen(
    isDark: Boolean,
    onToggleDark: () -> Unit,
    currentLocation: String,
    onScanGps: () -> Unit,
    onRefreshWidget: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Cài đặt ứng dụng", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }

        item {
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Giao diện tối (Dark Mode)", fontWeight = FontWeight.Bold)
                        Text("Giảm chói mắt vào ban đêm", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = isDark, onCheckedChange = { onToggleDark() })
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Vị trí & Quyền GPS", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text("Địa điểm hiện tại: $currentLocation", fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = onScanGps) {
                        Icon(Icons.Rounded.MyLocation, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Cấp quyền & Quét GPS ngay")
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Widget màn hình chính", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Cách thêm: Nhấn giữ vùng trống trên màn hình chính điện thoại -> chọn Tiện ích / Widget -> tìm \"Lịch Việt & Thời Tiết\" và kéo ra màn hình.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = onRefreshWidget) {
                        Icon(Icons.Rounded.Widgets, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Đẩy dữ liệu mới ra Widget")
                    }
                }
            }
        }
    }
}
