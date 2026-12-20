package app.hilal

import android.app.Activity
import android.content.Intent
import android.hardware.GeomagneticField
import android.net.Uri
import androidx.compose.runtime.collectAsState
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(26.dp), Color.White, 0.10f)
            .padding(18.dp),
        content = content,
    )
}

@Composable
internal fun GlassPill(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .glass(RoundedCornerShape(50), Color.White, 0.12f)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 15.sp, color = Color.White)
    }
}

/** A selectable glass row; shows a tick when [selected]. */
@Composable
internal fun SelectRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(18.dp), Color.White, if (selected) 0.22f else 0.07f)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, fontSize = 17.sp, color = Color.White)
        if (selected) Text("✓", fontSize = 17.sp, color = Color.White)
    }
}

@Composable
internal fun prayerName(key: String): String = stringResource(prayerRes(key))

// ----------------------------------------------------------------- Today

private fun statusRes(s: LoadStatus): Int = when (s) {
    LoadStatus.LOADING -> R.string.loading
    LoadStatus.NEED_INTERNET -> R.string.need_internet
    LoadStatus.READY -> R.string.no_times
}

@Composable
fun TodayScreen(vm: HilalVM) {
    val now by produceState(LocalDateTime.now(Alarms.ZONE)) {
        while (true) {
            value = LocalDateTime.now(Alarms.ZONE)
            delay(1000)
        }
    }
    val today = now.toLocalDate()
    val todayDay = vm.days.firstOrNull { it.date == today }
    val next = nextPrayer(vm.days, now)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text(vm.city.display, fontSize = 16.sp, color = Color.White.copy(alpha = 0.6f))
        Text(
            today.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", vm.locale)),
            fontSize = 22.sp,
            color = Color.White,
        )
        Text(todayDay?.hijri ?: "", fontSize = 15.sp, color = Color.White.copy(alpha = 0.6f))
        if (!vm.exactAlarms || !vm.notifOn) {
            PermissionCard(vm)
        }

        Spacer(Modifier.height(18.dp))

        GlassCard {
            if (next == null) {
                Text(stringResource(statusRes(vm.status)), fontSize = 16.sp, color = Color.White)
            } else {
                Text(
                    stringResource(R.string.next_prayer, prayerName(next.name), next.time),
                    fontSize = 16.sp,
                    color = Color.White.copy(alpha = 0.8f),
                )
                // Duration.toMinutesPart()/toSecondsPart() need API 31; compute manually for Android 11.
                val total = Duration.between(now, next.at).seconds.coerceAtLeast(0L)
                Text(
                    String.format(java.util.Locale.ENGLISH, "%02d:%02d:%02d", total / 3600, (total % 3600) / 60, total % 60),
                    fontSize = 46.sp,
                    fontWeight = FontWeight.Light,
                    color = Color.White,
                )
            }
        }

        Spacer(Modifier.height(18.dp))
        todayDay?.let { day ->
            for (name in PRAYERS + "Sunrise") {
                TimeRow(prayerName(name), day.times[name] ?: "--:--", highlight = next?.name == name)
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

/** Shows what is stopping prayer alarms from ringing on time, with a button to fix it. */
@Composable
private fun PermissionCard(vm: HilalVM) {
    val ctx = LocalContext.current
    GlassCard {
        if (!vm.exactAlarms) {
            Text(stringResource(R.string.exact_title), fontSize = 16.sp, color = Color.White)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.exact_body), fontSize = 13.sp, color = Color.White.copy(alpha = 0.7f))
            Spacer(Modifier.height(10.dp))
            GlassPill(stringResource(R.string.exact_button), Modifier.fillMaxWidth()) {
                ctx.startActivity(
                    Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}"))
                )
            }
        }
        if (!vm.notifOn) {
            if (!vm.exactAlarms) Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.notif_off_body), fontSize = 13.sp, color = Color.White.copy(alpha = 0.7f))
            Spacer(Modifier.height(10.dp))
            GlassPill(stringResource(R.string.notif_button), Modifier.fillMaxWidth()) {
                ctx.startActivity(
                    Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                )
            }
        }
    }
}

@Composable
private fun TimeRow(label: String, time: String, highlight: Boolean) {
    Row(
        Modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(20.dp), Color.White, if (highlight) 0.22f else 0.07f)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, fontSize = 17.sp, color = Color.White)
        Text(time, fontSize = 17.sp, color = Color.White, fontWeight = FontWeight.Light)
    }
}

// ----------------------------------------------------------------- Calendar

@Composable
fun CalendarScreen(vm: HilalVM) {
    val month = vm.calMonth
    val rows = vm.days.filter { YearMonth.from(it.date) == month }.sortedBy { it.date }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            GlassPill("‹") { vm.shiftMonth(-1) }
            Text(
                month.format(DateTimeFormatter.ofPattern("MMMM yyyy", vm.locale)),
                fontSize = 20.sp,
                color = Color.White,
            )
            GlassPill("›") { vm.shiftMonth(1) }
        }
        Spacer(Modifier.height(12.dp))

        if (rows.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.calendar_empty), color = Color.White.copy(alpha = 0.5f))
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(rows, key = { it.date.toString() }) { d ->
                    GlassCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                d.date.format(DateTimeFormatter.ofPattern("EEE d", vm.locale)),
                                fontSize = 16.sp,
                                color = Color.White,
                            )
                            Text(d.hijri, fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f))
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            for (name in PRAYERS) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(prayerName(name), fontSize = 11.sp, color = Color.White.copy(alpha = 0.6f))
                                    Text(d.times[name] ?: "--:--", fontSize = 14.sp, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------- Qibla


@Composable
fun QiblaScreen(vm: HilalVM) {
    val ctx = LocalContext.current
    var heading by remember { mutableStateOf(0f) }
    var hasCompass by remember { mutableStateOf(true) }
    val hasLocation = vm.lat != 0.0
    // Magnetic north differs from true north by the local declination; the Qibla bearing is from true north.
    val declination = if (hasLocation) {
        GeomagneticField(vm.lat.toFloat(), vm.lng.toFloat(), 0f, System.currentTimeMillis()).declination
    } else {
        0f
    }

    DisposableEffect(declination) {
        val sm = ctx.getSystemService(SensorManager::class.java)
        // Prefer the fused rotation sensor; fall back to accelerometer + magnetometer when it is missing.
        val rotation = sm?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accel = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val mag = sm?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        hasCompass = rotation != null || (accel != null && mag != null)

        val r = FloatArray(9)
        val o = FloatArray(3)
        var gravity: FloatArray? = null
        var geo: FloatArray? = null
        var smoothed = Float.NaN
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                if (rotation != null) {
                    if (e.sensor.type != Sensor.TYPE_ROTATION_VECTOR) return
                    SensorManager.getRotationMatrixFromVector(r, e.values)
                } else {
                    when (e.sensor.type) {
                        Sensor.TYPE_ACCELEROMETER -> gravity = e.values.clone()
                        Sensor.TYPE_MAGNETIC_FIELD -> geo = e.values.clone()
                        else -> return
                    }
                    val g = gravity ?: return
                    val m = geo ?: return
                    if (!SensorManager.getRotationMatrix(r, null, g, m)) return
                }
                SensorManager.getOrientation(r, o)
                val target = ((Math.toDegrees(o[0].toDouble()).toFloat() + declination) % 360f + 360f) % 360f
                // Smooth the needle along the shortest way round the circle, so it does not jitter.
                smoothed = if (smoothed.isNaN()) {
                    target
                } else {
                    val diff = ((target - smoothed + 540f) % 360f) - 180f
                    ((smoothed + diff * 0.25f) % 360f + 360f) % 360f
                }
                heading = smoothed
            }
            override fun onAccuracyChanged(s: Sensor?, accuracy: Int) {}
        }
        val delay = SensorManager.SENSOR_DELAY_UI
        if (sm != null) {
            if (rotation != null) {
                sm.registerListener(listener, rotation, delay)
            } else if (accel != null && mag != null) {
                sm.registerListener(listener, accel, delay)
                sm.registerListener(listener, mag, delay)
            }
        }
        onDispose { sm?.unregisterListener(listener) }
    }

    val qibla = if (hasLocation) qiblaBearing(vm.lat, vm.lng).toFloat() else 0f

    Column(
        Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.qibla_title), fontSize = 22.sp, color = Color.White)
        Text(
            if (hasLocation) stringResource(R.string.qibla_status, qibla.roundToInt().toString(), vm.city.display)
            else stringResource(R.string.qibla_connect),
            fontSize = 14.sp,
            color = Color.White.copy(alpha = 0.6f),
        )
        Spacer(Modifier.height(24.dp))
        Canvas(Modifier.size(280.dp)) {
            val c = center
            val rad = size.minDimension / 2f
            drawCircle(Color.White.copy(alpha = 0.08f), radius = rad, center = c)
            drawCircle(Color.White.copy(alpha = 0.3f), radius = rad, center = c, style = Stroke(2.dp.toPx()))
            rotate(degrees = qibla - heading, pivot = c) {
                drawLine(
                    Color.White,
                    start = c,
                    end = Offset(c.x, c.y - rad * 0.8f),
                    strokeWidth = 6.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
            drawCircle(Color.White, radius = 7.dp.toPx(), center = c)
        }
        Spacer(Modifier.height(16.dp))
        Text(
            if (hasCompass) stringResource(R.string.qibla_hint) else stringResource(R.string.qibla_no_sensor),
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            color = Color.White.copy(alpha = 0.5f),
        )
    }
}

/** The wilaya list: the first 10, with Show more / Show less at the bottom. */
@Composable
internal fun CityList(selected: Int, onPick: (Int) -> Unit) {
    var all by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val shown = if (all) CITIES else CITIES.take(10)
        shown.forEachIndexed { i, c ->
            SelectRow(c.display, selected = i == selected) { onPick(i) }
        }
        GlassPill(stringResource(if (all) R.string.show_less else R.string.show_more), Modifier.fillMaxWidth()) {
            all = !all
        }
    }
}

/** A sound choice with a one-click test button beside it. */
@Composable
internal fun SoundRow(label: String, selected: Boolean, testLabel: String, onSelect: () -> Unit, onTest: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier
                .weight(1f)
                .glass(RoundedCornerShape(18.dp), Color.White, if (selected) 0.22f else 0.07f)
                .clickable(onClick = onSelect)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, fontSize = 17.sp, color = Color.White)
            if (selected) Text("✓", fontSize = 17.sp, color = Color.White)
        }
        Spacer(Modifier.width(8.dp))
        GlassPill("▶ $testLabel", onClick = onTest)
    }
}

// ----------------------------------------------------------------- Settings

private val ErrorColor = Color(0xFFFF8A80)

@Composable
fun SettingsScreen(vm: HilalVM) {
    val ctx = LocalContext.current
    val playFailed by Adhan.failed.collectAsState()
    var url by remember(vm.adhanUrl) { mutableStateOf(vm.adhanUrl) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importCustom(uri)
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(stringResource(R.string.settings_language), fontSize = 20.sp, color = Color.White)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Lang.OPTIONS.forEach { (code, name) ->
                val selected = vm.lang == code
                Box(
                    Modifier
                        .weight(1f)
                        .glass(RoundedCornerShape(50), Color.White, if (selected) 0.22f else 0.07f)
                        .clickable {
                            if (!selected) {
                                vm.setLanguage(code)
                                (ctx as? Activity)?.recreate()
                            }
                        }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(name, fontSize = 15.sp, color = Color.White)
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Text(stringResource(R.string.settings_city), fontSize = 20.sp, color = Color.White)
        Spacer(Modifier.height(10.dp))
        CityList(selected = vm.cityIndex, onPick = { vm.selectCity(it) })

        Spacer(Modifier.height(18.dp))
        Text(stringResource(R.string.settings_sound), fontSize = 20.sp, color = Color.White)
        Spacer(Modifier.height(10.dp))
        GlassPill(stringResource(R.string.settings_import), Modifier.fillMaxWidth()) {
            picker.launch(arrayOf("audio/*"))
        }
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ADHAN_PRESETS.forEach { p ->
                val id = "preset:${p.id}"
                SoundRow(
                    label = stringResource(p.label),
                    selected = vm.adhanChoice == id,
                    testLabel = stringResource(R.string.test),
                    onSelect = { vm.chooseAdhan(id) },
                    onTest = { Adhan.preview(ctx.applicationContext, id) },
                )
            }
            if (vm.hasCustom) {
                SoundRow(
                    label = stringResource(R.string.settings_custom),
                    selected = vm.adhanChoice == "custom",
                    testLabel = stringResource(R.string.test),
                    onSelect = { vm.chooseAdhan("custom") },
                    onTest = { Adhan.preview(ctx.applicationContext, "custom") },
                )
            }
        }

        if (vm.importFailed) {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.import_error), fontSize = 13.sp, color = ErrorColor)
        }
        if (playFailed) {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.adhan_error), fontSize = 13.sp, color = ErrorColor)
        }

        Spacer(Modifier.height(18.dp))
        Text(stringResource(R.string.settings_adhan), fontSize = 14.sp, color = Color.White)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(
                value = url,
                onValueChange = { url = it },
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                cursorBrush = SolidColor(Color.White),
                modifier = Modifier
                    .weight(1f)
                    .glass(RoundedCornerShape(16.dp), Color.White, 0.08f)
                    .padding(12.dp),
            )
            Spacer(Modifier.width(8.dp))
            GlassPill(stringResource(R.string.save)) { vm.saveAdhan(url) }
        }
        if (vm.urlInvalid) {
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.url_error), fontSize = 13.sp, color = ErrorColor)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlassPill(stringResource(R.string.test)) {
                val clean = url.trim()
                if (clean.isEmpty() || clean.startsWith("http://") || clean.startsWith("https://")) {
                    Adhan.preview(ctx.applicationContext, vm.adhanChoice, clean)
                } else {
                    vm.saveAdhan(url) // not a web address: this shows the link error
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.settings_adhan_note),
            fontSize = 12.sp,
            color = Color.White.copy(alpha = 0.5f),
        )
    }
}
