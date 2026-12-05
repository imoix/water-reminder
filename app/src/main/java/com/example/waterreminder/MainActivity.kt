package com.example.waterreminder

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.waterreminder.ui.theme.WaterReminderTheme
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

val LocalBackdrop = compositionLocalOf<Backdrop?> { null }

class MainActivity : ComponentActivity() {
    private var resumeTick by mutableIntStateOf(0)

    private val notificationPermission = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
        Reminders.scheduleNext(applicationContext)
        val store = Store(applicationContext)
        setContent {
            WaterReminderTheme { WaterApp(store, resumeTick) }
        }
    }

    override fun onResume() {
        super.onResume()
        resumeTick++
    }
}

@Composable
fun WaterApp(store: Store, tick: Int) {
    val context = LocalContext.current
    var profile by remember { mutableStateOf(store.loadProfile()) }
    var glasses by remember(tick) { mutableIntStateOf(store.glassesToday()) }
    var editing by remember { mutableStateOf(false) }
    val week = remember(glasses, tick) { store.lastDays(7) }

    val backdrop = rememberLayerBackdrop {
        drawRect(Color(0xFF0B1B3A))
        drawContent()
    }

    Box(Modifier.fillMaxSize()) {
        // Фон, который "видит" стекло: градиент и цветные пятна
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0B1B3A), Color(0xFF0E6BA8), Color(0xFF1B2A49))
                    )
                )
        ) {
            Box(
                Modifier
                    .offset(x = (-60).dp, y = 120.dp)
                    .size(320.dp)
                    .background(
                        Brush.radialGradient(listOf(Color(0x9938BDF8), Color.Transparent)),
                        CircleShape
                    )
            )
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 80.dp, y = 60.dp)
                    .size(360.dp)
                    .background(
                        Brush.radialGradient(listOf(Color(0x99A78BFA), Color.Transparent)),
                        CircleShape
                    )
            )
        }

        CompositionLocalProvider(LocalBackdrop provides backdrop) {
            val p = profile
            if (p == null || editing) {
                ProfileScreen(initial = p) { saved ->
                    store.saveProfile(saved)
                    profile = saved
                    editing = false
                    WaterWidget.updateAll(context)
                }
            } else {
                MainScreen(
                    profile = p,
                    glasses = glasses,
                    week = week,
                    onChange = {
                        glasses = it.coerceAtLeast(0)
                        store.setGlassesToday(glasses)
                        WaterWidget.updateAll(context)
                    },
                    onEdit = { editing = true }
                )
            }
        }
    }
}

@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    val backdrop = LocalBackdrop.current
    val base = if (backdrop != null) {
        modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                blur(8f.dp.toPx())
                lens(8f.dp.toPx(), 16f.dp.toPx())
            },
            onDrawSurface = {
                drawRect(Color.White.copy(alpha = 0.12f))
            }
        )
    } else {
        modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0x33FFFFFF), Color(0x14FFFFFF))))
            .border(1.dp, Brush.verticalGradient(listOf(Color(0x66FFFFFF), Color(0x1AFFFFFF))), shape)
    }
    Column(modifier = base.padding(20.dp), content = content)
}

@Composable
fun ProgressRing(progress: Float, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 18.dp.toPx()
            val topLeft = Offset(stroke / 2, stroke / 2)
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = Color(0x26FFFFFF), startAngle = 0f, sweepAngle = 360f, useCenter = false,
                topLeft = topLeft, size = arcSize, style = Stroke(stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = Color(0xFF7DD3FC), startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f), useCenter = false,
                topLeft = topLeft, size = arcSize, style = Stroke(stroke, cap = StrokeCap.Round)
            )
        }
        content()
    }
}

@Composable
fun WeekCard(days: List<Pair<LocalDate, Int>>, target: Int) {
    GlassCard(Modifier.fillMaxWidth()) {
        Text("Неделя", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth().height(110.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            days.forEach { (date, count) ->
                val fraction = if (target > 0) (count.toFloat() / target).coerceIn(0f, 1f) else 0f
                Column(
                    modifier = Modifier.fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height((70 * fraction).dp.coerceAtLeast(4.dp))
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (fraction >= 1f) Color(0xFF7DD3FC) else Color(0x667DD3FC))
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("ru")),
                        color = Color(0xB3FFFFFF),
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
fun MainScreen(
    profile: Profile,
    glasses: Int,
    week: List<Pair<LocalDate, Int>>,
    onChange: (Int) -> Unit,
    onEdit: () -> Unit
) {
    val target = Hydration.dailyGlasses(profile)
    val normMl = Hydration.dailyNormMl(profile)
    val progress = if (target > 0) glasses.toFloat() / target else 0f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Привет, ${profile.name}", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            TextButton(onClick = onEdit) { Text("Профиль", color = Color(0xFF7DD3FC)) }
        }

        GlassCard(Modifier.fillMaxWidth()) {
            ProgressRing(progress, Modifier.size(220.dp).align(Alignment.CenterHorizontally)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$glasses / $target", color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Bold)
                    Text("стаканов", color = Color(0xB3FFFFFF), fontSize = 14.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "${glasses * profile.glassMl} из $normMl мл",
                color = Color.White,
                fontSize = 16.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = { onChange(glasses + 1) },
                modifier = Modifier.weight(1f).height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF38BDF8), contentColor = Color(0xFF0B1B3A)
                )
            ) { Text("+1 стакан", fontSize = 18.sp, fontWeight = FontWeight.Bold) }

            OutlinedButton(
                onClick = { onChange(glasses - 1) },
                modifier = Modifier.height(56.dp)
            ) { Text("−1", color = Color.White, fontSize = 18.sp) }
        }

        WeekCard(week, target)
    }
}

@Composable
fun ProfileScreen(initial: Profile?, onSave: (Profile) -> Unit) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var age by remember { mutableStateOf(initial?.ageYears?.toString() ?: "") }
    var weight by remember { mutableStateOf(initial?.weightKg?.toString() ?: "") }
    var glass by remember { mutableStateOf((initial?.glassMl ?: 250).toString()) }

    val parsedAge = age.toIntOrNull()
    val parsedWeight = weight.replace(',', '.').toDoubleOrNull()
    val parsedGlass = glass.toIntOrNull()
    val valid = name.isNotBlank() &&
            parsedAge != null && parsedAge in 3..100 &&
            parsedWeight != null && parsedWeight in 10.0..250.0 &&
            parsedGlass != null && parsedGlass in 100..1000

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedBorderColor = Color(0xFF7DD3FC),
        unfocusedBorderColor = Color(0x66FFFFFF),
        focusedLabelColor = Color(0xFF7DD3FC),
        unfocusedLabelColor = Color(0xB3FFFFFF),
        cursorColor = Color(0xFF7DD3FC)
    )
    val numbers = KeyboardOptions(keyboardType = KeyboardType.Number)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Профиль", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)

        GlassCard(Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = name, onValueChange = { name = it },
                label = { Text("Имя") }, singleLine = true, colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = age, onValueChange = { age = it },
                label = { Text("Возраст (лет)") }, singleLine = true,
                keyboardOptions = numbers, colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = weight, onValueChange = { weight = it },
                label = { Text("Вес (кг)") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = fieldColors, modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = glass, onValueChange = { glass = it },
                label = { Text("Размер стакана (мл)") }, singleLine = true,
                keyboardOptions = numbers, colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Button(
            onClick = { onSave(Profile(name.trim(), parsedAge!!, parsedWeight!!, parsedGlass!!)) },
            enabled = valid,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF38BDF8), contentColor = Color(0xFF0B1B3A)
            )
        ) { Text("Сохранить", fontSize = 18.sp, fontWeight = FontWeight.Bold) }
    }
}