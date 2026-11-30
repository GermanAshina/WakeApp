// MainActivity.kt
package com.german.wakeapp

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.german.wakeapp.ui.theme.*
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin

const val ADMOB_REWARDED_TEST_ID = "ca-app-pub-3940256099942544/5224354917"
const val ADMOB_REWARDED_MONEDAS_TIENDA_REAL_ID = "ca-app-pub-1219684092719163/5455336103"

object AppPalette {
    var isLight by mutableStateOf(false)
    var accent by mutableStateOf(ThemeCatalog.DEFAULT_ACCENT)
    var isDefaultTheme by mutableStateOf(true)
    fun applyTheme(theme: AppTheme) {
        accent = theme.primary
        isDefaultTheme = theme.id == ThemeCatalog.DEFAULT_ID
    }
}

private fun themed(base: Color, fraction: Float): Color =
    if (AppPalette.isLight || AppPalette.isDefaultTheme) base else lerp(base, AppPalette.accent, fraction)

private val DarkBaseBg             = Color(0xFF0B1220)
private val DarkBaseSurface        = Color(0xFF141C2E)
private val DarkBaseSurfaceVariant = Color(0xFF1E2A42)

val CleanBg: Color get() = if (AppPalette.isLight) Color(0xFFFFFFFF) else themed(DarkBaseBg, 0.06f)
val CleanSurface: Color get() = if (AppPalette.isLight) Color(0xFFF2F2F2) else themed(DarkBaseSurface, 0.10f)
val CleanSurfaceVariant: Color get() = if (AppPalette.isLight) Color(0xFFE2E2E2) else themed(DarkBaseSurfaceVariant, 0.14f)
val CleanText: Color get() = if (AppPalette.isLight) Color(0xFF111111) else Color(0xFFFFFFFF)
val CleanTextDim: Color get() = if (AppPalette.isLight) Color(0xFF6B6B6B) else Color(0xFF9AA6BC)
val WakeBlue: Color get() = AppPalette.accent
val WakeRed = Color(0xFFFF5252)
val OnBgText = Color(0xFFFFFFFF)

fun wakeAppGradient(): Brush = Brush.verticalGradient(
    listOf(CleanBg, WakeBlue.copy(alpha = 0.10f), Color(0xFF08080A))
)

class ShopPurchaseManager(context: Context) {
    private val prefs = context.getSharedPreferences("wakeapp_shop_purchases", Context.MODE_PRIVATE)

    fun isOwned(itemId: String): Boolean = prefs.getBoolean("owned_$itemId", false)

    fun setOwned(itemId: String, owned: Boolean = true) {
        prefs.edit().putBoolean("owned_$itemId", owned).apply()
    }

    fun getAllOwned(): Set<String> =
        setOf("infinite_alarms", "extra_rounds", "extra_colors").filter { isOwned(it) }.toSet()

    fun hasInfiniteAlarms(): Boolean = isOwned("infinite_alarms")
    fun hasExtraRounds(): Boolean = isOwned("extra_rounds")
    fun hasExtraColors(): Boolean = isOwned("extra_colors")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MobileAds.initialize(this)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            if (!alarmManager.canScheduleExactAlarms()) {
                try {
                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply { data = Uri.parse("package:$packageName") }
                    startActivity(intent)
                } catch (_: Exception) {}
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 200)
            }
        }

        setContent {
            val settingsManager = remember { SettingsManager(this@MainActivity) }
            val profileManager = remember { ProfileManager(this@MainActivity) }
            remember {
                AppPalette.isLight = settingsManager.isLightMode()
                AppPalette.applyTheme(ThemeManager(this@MainActivity).getActive())
                AppLang.language = settingsManager.getLanguage()
                if (profileManager.getName().isBlank()) {
                    val fallbackName = settingsManager.getUserName().ifBlank {
                        getSharedPreferences("wakeapp_profile_prefs", Context.MODE_PRIVATE).getString("user_name", "") ?: ""
                    }
                    if (fallbackName.isNotBlank()) profileManager.setName(fallbackName.trim())
                }
                true
            }

            WakeAppTheme(darkTheme = !AppPalette.isLight, accent = if (AppPalette.isDefaultTheme) null else AppPalette.accent) {
                Surface(modifier = Modifier.fillMaxSize(), color = CleanBg) {
                    var isOnboarded by remember { mutableStateOf(settingsManager.isOnboardingCompleted()) }

                    if (!isOnboarded) {
                        OnboardingScreen(
                            settingsManager = settingsManager,
                            onComplete = {
                                val savedName = settingsManager.getUserName().ifBlank {
                                    getSharedPreferences("wakeapp_profile_prefs", Context.MODE_PRIVATE).getString("user_name", "") ?: ""
                                }.trim()
                                if (savedName.isNotBlank()) profileManager.setName(savedName)
                                getSharedPreferences("wakeapp_profile_prefs", Context.MODE_PRIVATE).edit().putString("user_name", profileManager.getName()).apply()
                                isOnboarded = true
                            }
                        )
                    } else {
                        MainScreen()
                    }
                }
            }
        }
    }
}

@Composable
fun OnboardingDarkBlueBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(wakeAppGradient()),
        content = content
    )
}

@Composable
fun BannerPruebaAdMob(modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier.fillMaxWidth().height(54.dp).padding(horizontal = 12.dp, vertical = 2.dp),
        factory = { context ->
            AdView(context).apply {
                setAdSize(AdSize.BANNER)
                adUnitId = "ca-app-pub-3940256099942544/6300978111"
                loadAd(AdRequest.Builder().build())
            }
        }
    )
}

fun loadAndShowRewardedAd(
    activity: android.app.Activity,
    adUnitId: String = ADMOB_REWARDED_TEST_ID,
    fixedRewardAmount: Int = 50,
    onLoadingStateChange: ((Boolean) -> Unit)? = null,
    onRewardEarned: (Int) -> Unit
) {
    onLoadingStateChange?.invoke(true)
    val adRequest = AdRequest.Builder().build()

    RewardedAd.load(activity, adUnitId, adRequest, object : RewardedAdLoadCallback() {
        override fun onAdFailedToLoad(adError: LoadAdError) {
            onLoadingStateChange?.invoke(false)
            Toast.makeText(activity, "No se pudo cargar el anuncio ahora mismo. Inténtalo de nuevo.", Toast.LENGTH_SHORT).show()
        }
        override fun onAdLoaded(rewardedAd: RewardedAd) {
            onLoadingStateChange?.invoke(false)
            rewardedAd.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    Toast.makeText(activity, "Error al mostrar el anuncio.", Toast.LENGTH_SHORT).show()
                }
            }
            rewardedAd.show(activity) { _ ->
                onRewardEarned(fixedRewardAmount)
                Toast.makeText(activity, "+$fixedRewardAmount 🪙 conseguidos por ver el anuncio", Toast.LENGTH_SHORT).show()
            }
        }
    })
}

data class AlarmItem(
    val id: Long = System.currentTimeMillis(),
    val hour: Int,
    val minute: Int,
    var isEnabled: Boolean = true,
    val challengeTypes: List<String> = listOf("MATH"),
    val difficulty: String = "MEDIUM",
    val rounds: Int = 1,
    val xpBoost: Boolean = false,
    val soundUri: String? = null,
    val soundName: String? = null,
    val colorHex: String = "DEFAULT",
    val label: String? = null
)

data class RewardInfo(
    val xpGained: Int, val levelUp: Boolean, val oldLevel: Int, val newLevel: Int,
    val achievements: List<RewardAchievement> = emptyList(), val bonusLevels: Int = 0, val bonusPoints: Int = 0
)

fun challengeAccent(type: String): Color = CleanText
fun challengeEmoji(type: String): String = ChallengeCatalog.byId(type).emoji
fun challengeTitle(type: String): String = tr(ChallengeCatalog.label(type))

private fun challengeExplanationText(typeId: String): String = when (typeId) {
    "MATH" -> "Resuelve la operación matemática que aparece en pantalla para demostrar que ya estás despierto y silenciar la alarma."
    "TEXT" -> "Escribe exactamente la frase que se muestra en pantalla respetando los caracteres pedidos para completar el reto."
    "TRACING" -> "Traza con el dedo sobre la figura guía en pantalla hasta cubrir el porcentaje requerido con precisión."
    "QR_CODE" -> "Escanea cualquier código QR con la cámara del móvil para completar este minijuego.\n\nRECOMENDACIÓN: Coloca el QR fuera de la cama para obligarte a levantar el cuerpo."
    else -> "Completa el desafío mostrado en pantalla para avanzar."
}

@Composable
private fun ChallengeExclamationBadge(
    isExpanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(18.dp)
            .clip(CircleShape)
            .background(if (isExpanded) WakeBlue else WakeBlue.copy(alpha = 0.16f))
            .border(1.dp, WakeBlue.copy(alpha = 0.55f), CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "?",
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            color = if (isExpanded) Color.White else WakeBlue,
            lineHeight = 11.sp
        )
    }
}

@Composable
private fun ChallengeDropdownPanel(
    challengeType: ChallengeType?,
    onClose: () -> Unit
) {
    AnimatedVisibility(
        visible = challengeType != null,
        enter = expandVertically(animationSpec = tween(180)) + fadeIn(animationSpec = tween(160)),
        exit = shrinkVertically(animationSpec = tween(160)) + fadeOut(animationSpec = tween(140))
    ) {
        val current = challengeType ?: return@AnimatedVisibility
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(CleanSurfaceVariant.copy(alpha = 0.65f))
                .border(1.dp, CleanSurfaceVariant, RoundedCornerShape(12.dp))
                .padding(12.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${current.emoji} ${tr(current.label)}",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = CleanText
                    )
                    Text(
                        text = "✕",
                        fontSize = 12.sp,
                        color = CleanTextDim,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onClose() }
                            .padding(horizontal = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = challengeExplanationText(current.id),
                    fontSize = 12.sp,
                    color = CleanTextDim,
                    lineHeight = 17.sp
                )
            }
        }
    }
}

@Composable
private fun ChallengeSelectorWithDropdown(
    selectedId: String,
    expandedType: ChallengeType?,
    onSelect: (String) -> Unit,
    onToggleInspect: (ChallengeType) -> Unit,
    onCloseInspect: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(ChallengeCatalog.all, key = { it.id }) { type ->
                val isSelected = selectedId == type.id
                val isExpanded = expandedType?.id == type.id
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) CleanText else CleanSurfaceVariant)
                        .clickable { onSelect(type.id) }
                        .padding(start = 11.dp, end = 7.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${type.emoji} ${tr(type.label)}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isSelected) CleanBg else CleanText
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    ChallengeExclamationBadge(
                        isExpanded = isExpanded,
                        onClick = { onToggleInspect(type) }
                    )
                }
            }
        }
        ChallengeDropdownPanel(
            challengeType = expandedType,
            onClose = onCloseInspect
        )
    }
}

data class AlarmColor(val id: String, val name: String, val color: Color)
object AlarmColorCatalog {
    const val FREE_COUNT = 2
    val all = listOf(
        AlarmColor("DEFAULT", "Azul", WakeBlue), AlarmColor("RED", "Rojo", WakeRed),
        AlarmColor("ORANGE", "Naranja", Color(0xFFFF9800)), AlarmColor("YELLOW", "Amarillo", Color(0xFFFFD600)),
        AlarmColor("GREEN", "Verde", Color(0xFF4CAF50)), AlarmColor("TEAL", "Turquesa", Color(0xFF00BFA5)),
        AlarmColor("CYAN", "Cian", Color(0xFF00E5FF)), AlarmColor("PURPLE", "Morado", Color(0xFFAB47BC)),
        AlarmColor("PINK", "Rosa", Color(0xFFFF4081)), AlarmColor("INDIGO", "Índigo", Color(0xFF5C6BC0))
    )
    fun byId(id: String): Color = all.firstOrNull { it.id == id }?.color ?: WakeBlue
}

fun getAlarmColor(colorHex: String, defaultAccent: Color): Color = AlarmColorCatalog.byId(colorHex)

@Composable
fun ColorWheelLockedCircle(size: Int, onClick: () -> Unit) {
    val rainbowColors = remember {
        listOf(Color(0xFFFF1744), Color(0xFFFF9100), Color(0xFFFFEA00), Color(0xFF00E676), Color(0xFF00E5FF), Color(0xFF2979FF), Color(0xFFD500F9), Color(0xFFFF1744))
    }
    Box(modifier = Modifier.size(size.dp).clip(CircleShape).border(1.5.dp, CleanText.copy(alpha = 0.55f), CircleShape).clickable { onClick() }, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(brush = Brush.sweepGradient(colors = rainbowColors))
            drawCircle(color = Color.Black.copy(alpha = 0.42f))
        }
        Text("🔒", fontSize = 13.sp)
    }
}

@Composable
fun ColorPickerRow(selectedId: String, allUnlocked: Boolean, circleSize: Int, onSelect: (String) -> Unit, onLockedClick: (() -> Unit)? = null) {
    val visibleColors = remember(allUnlocked) { if (allUnlocked) AlarmColorCatalog.all else AlarmColorCatalog.all.take(AlarmColorCatalog.FREE_COUNT) }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        items(visibleColors, key = { it.id }) { c ->
            val isSelected = selectedId == c.id
            Box(modifier = Modifier.size(circleSize.dp).clip(CircleShape).background(c.color).border(if (isSelected) 2.5.dp else 1.dp, if (isSelected) CleanText else CleanText.copy(alpha = 0.15f), CircleShape).clickable { onSelect(c.id) })
        }
        if (!allUnlocked) {
            item(key = "more_colors_wheel_lock") { ColorWheelLockedCircle(size = circleSize, onClick = { onLockedClick?.invoke() }) }
        }
    }
}

private fun queryDisplayName(context: Context, uri: Uri): String {
    var name = tr("Sonido personalizado")
    try {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) name = cursor.getString(idx) ?: name
        }
    } catch (_: Exception) {}
    return name
}

enum class AppSection(val label: String, val emoji: String) {
    ALARMS("Alarmas", "⏰"), PROGRESS("Progreso", "📊"), SHOP("Tienda", "🛒"), CUSTOMIZATION("Ajustes", "⚙️")
}

@Composable
fun AnimatedBackground() {
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val backgroundRes = when {
        hour in 6..17 -> R.drawable.fondo_base_dia
        hour in 18..19 -> R.drawable.fondo_base_tarde
        else -> R.drawable.fondo_base_noche
    }
    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = backgroundRes),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
    }
}

@Composable
fun AnonymousAvatar(
    size: Int = 40,
    equippedAvatarId: String? = null,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val avatarPrefs = remember { context.getSharedPreferences("wakeapp_jpg_avatars", Context.MODE_PRIVATE) }
    val equippedId = equippedAvatarId ?: (avatarPrefs.getString("equipped_avatar", "avatar_0") ?: "avatar_0")
    val resName = when (equippedId) {
        "avatar_0" -> "avatar0"
        else -> equippedId.removePrefix("avatar_").let { "avatar$it" }
    }
    val resId = remember(resName) { context.resources.getIdentifier(resName, "drawable", context.packageName) }

    Box(
        modifier = modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(CleanSurface)
            .border(1.dp, CleanSurfaceVariant, CircleShape)
            .clickable(enabled = onClick != null) { onClick?.invoke() },
        contentAlignment = Alignment.Center
    ) {
        if (resId != 0) Image(painter = painterResource(id = resId), contentDescription = "Avatar", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        else Text("👤", fontSize = (size * 0.45f).sp)
    }
}

@Composable
fun MainHeader(level: Int, xp: Int, equippedAvatarId: String, onProfileClick: () -> Unit, onProClick: () -> Unit) {
    val xpNeeded = StreakManager.xpForLevel(level)
    val xpProgress = (xp.toFloat() / xpNeeded).coerceIn(0f, 1f)

    Column(modifier = Modifier.fillMaxWidth().background(CleanBg.copy(alpha = 0.90f)).statusBarsPadding().padding(horizontal = 16.dp, vertical = 6.dp)) {
        Row(modifier = Modifier.fillMaxWidth().height(52.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            AnonymousAvatar(size = 38, equippedAvatarId = equippedAvatarId, onClick = onProfileClick)
            Text("WakeApp", fontSize = 20.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.SansSerif, color = CleanText, letterSpacing = 0.5.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            Box(modifier = Modifier.clip(RoundedCornerShape(50)).border(1.dp, CleanSurfaceVariant, RoundedCornerShape(50)).clickable { onProClick() }.padding(horizontal = 12.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
                Text("PRO", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CleanTextDim, letterSpacing = 1.sp)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Nivel $level", fontSize = 11.sp, color = CleanTextDim, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.width(12.dp))
            LinearProgressIndicator(progress = { xpProgress }, modifier = Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(2.dp)), color = CleanText, trackColor = CleanSurfaceVariant)
            Spacer(modifier = Modifier.width(12.dp))
            Text("$xp/$xpNeeded", fontSize = 10.sp, color = CleanTextDim, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun MainIntroClock(
    modifier: Modifier = Modifier,
    color: Color = CleanText,
    accent: Color = WakeBlue
) {
    val infinite = rememberInfiniteTransition(label = "main_intro_clock")
    val hourRotation by infinite.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(24000, easing = LinearEasing), RepeatMode.Restart),
        label = "h_rot"
    )
    val minuteRotation by infinite.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Restart),
        label = "m_rot"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.92f, targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val glowAlpha by infinite.animateFloat(
        initialValue = 0.20f, targetValue = 0.55f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow_alpha"
    )

    Box(modifier = modifier.size(140.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize().scale(pulse)) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            val strokeWidth = 2.4.dp.toPx()

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = glowAlpha), Color.Transparent),
                    center = center, radius = radius * 1.4f
                ),
                radius = radius * 1.4f, center = center
            )

            drawCircle(
                color = color.copy(alpha = 0.85f),
                radius = radius, center = center,
                style = Stroke(width = strokeWidth)
            )

            for (i in 0 until 12) {
                val angle = Math.toRadians((i * 30).toDouble())
                val isQuarter = i % 3 == 0
                val inner = radius * if (isQuarter) 0.82f else 0.88f
                val outer = radius * 0.95f
                val start = Offset(
                    center.x + (cos(angle) * inner).toFloat(),
                    center.y + (sin(angle) * inner).toFloat()
                )
                val end = Offset(
                    center.x + (cos(angle) * outer).toFloat(),
                    center.y + (sin(angle) * outer).toFloat()
                )
                drawLine(
                    color = color.copy(alpha = if (isQuarter) 0.9f else 0.45f),
                    start = start, end = end,
                    strokeWidth = if (isQuarter) strokeWidth * 1.4f else strokeWidth * 0.8f,
                    cap = StrokeCap.Round
                )
            }

            val hourAngle = Math.toRadians((hourRotation - 90).toDouble())
            val hourEnd = Offset(
                center.x + (cos(hourAngle) * radius * 0.42f).toFloat(),
                center.y + (sin(hourAngle) * radius * 0.42f).toFloat()
            )
            drawLine(color = color, start = center, end = hourEnd, strokeWidth = strokeWidth * 2.2f, cap = StrokeCap.Round)

            val minAngle = Math.toRadians((minuteRotation - 90).toDouble())
            val minEnd = Offset(
                center.x + (cos(minAngle) * radius * 0.68f).toFloat(),
                center.y + (sin(minAngle) * radius * 0.68f).toFloat()
            )
            drawLine(color = accent, start = center, end = minEnd, strokeWidth = strokeWidth * 1.6f, cap = StrokeCap.Round)

            drawCircle(color = accent, radius = strokeWidth * 1.6f, center = center)
        }
    }
}

@Composable
fun WakeIntroAnimation(onFinished: () -> Unit) {
    var logoVisible by remember { mutableStateOf(false) }
    var subtitleVisible by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    val logoScale by animateFloatAsState(if (logoVisible) 1f else 0.4f, tween(1200, easing = FastOutSlowInEasing), label = "intro_logo_scale")
    val subtitle = "Preparando tu WakeApp..."

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(900, easing = FastOutSlowInEasing),
        label = "intro_progress"
    )

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(200); logoVisible = true
        kotlinx.coroutines.delay(700); subtitleVisible = true
        kotlinx.coroutines.delay(600); progress = 1f
        kotlinx.coroutines.delay(900); onFinished()
    }

    Box(
        modifier = Modifier.fillMaxSize().background(wakeAppGradient()),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp)
        ) {
            MainIntroClock(
                modifier = Modifier.scale(logoScale),
                color = CleanText,
                accent = WakeBlue
            )
            Spacer(modifier = Modifier.height(36.dp))
            AnimatedVisibility(visible = subtitleVisible, enter = fadeIn(tween(600))) {
                Text(subtitle, fontSize = 14.sp, color = CleanTextDim, textAlign = TextAlign.Center)
            }
            Spacer(modifier = Modifier.height(28.dp))
            Box(modifier = Modifier.width(180.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(CleanSurfaceVariant)) {
                Box(modifier = Modifier.fillMaxWidth(animatedProgress.coerceIn(0f, 1f)).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(WakeBlue))
            }
        }
    }
}

@Composable
fun MainScreen() {
    val context = LocalContext.current
    val streakManager = remember { StreakManager(context) }
    val alarmRepository = remember { AlarmRepository(context) }
    val achievementManager = remember { AchievementManager(context) }
    val settingsManager = remember { SettingsManager(context) }
    val profileManager = remember { ProfileManager(context) }
    val themeManager = remember { ThemeManager(context) }
    val shopPurchaseManager = remember { ShopPurchaseManager(context) }
    val avatarPrefs = remember { context.getSharedPreferences("wakeapp_jpg_avatars", Context.MODE_PRIVATE) }

    val onboardingPrefs = remember { context.getSharedPreferences("wakeapp_onboarding_prefs", Context.MODE_PRIVATE) }
    var currentStreak by remember { mutableIntStateOf(streakManager.getStreak()) }
    var points by remember { mutableIntStateOf(streakManager.getPoints()) }
    var currentLevel by remember { mutableIntStateOf(streakManager.getLevel()) }
    var currentXp by remember { mutableIntStateOf(streakManager.getXp()) }
    var alarms by remember { mutableStateOf(alarmRepository.loadAll()) }
    var ownedShopItems by remember { mutableStateOf(shopPurchaseManager.getAllOwned()) }

    var equippedAvatarId by remember {
        mutableStateOf(
            avatarPrefs.getString("equipped_avatar", null)
                ?: profileManager.getEquipped(ProfileCategory.AVATAR)
        )
    }

    val hasInfiniteAlarms = "infinite_alarms" in ownedShopItems
    val hasExtraRounds = "extra_rounds" in ownedShopItems
    val hasExtraColors = "extra_colors" in ownedShopItems

    var showTimePicker by remember { mutableStateOf(false) }
    var editingAlarm by remember { mutableStateOf<AlarmItem?>(null) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var showRewardsDialog by remember { mutableStateOf(false) }
    var showAlarmLimitDialog by remember { mutableStateOf(false) }
    var showProfileScreen by remember { mutableStateOf(false) }

    var alarmPendingDelete by remember { mutableStateOf<AlarmItem?>(null) }
    var selectedChallengeType by remember { mutableStateOf("MATH") }
    var selectedDifficulty by remember { mutableStateOf("MEDIUM") }
    var selectedRounds by remember { mutableIntStateOf(1) }
    var selectedColor by remember { mutableStateOf("DEFAULT") }
    var pendingSoundUri by remember { mutableStateOf<String?>(null) }
    var pendingSoundName by remember { mutableStateOf<String?>(null) }

    var currentSection by remember { mutableStateOf(AppSection.ALARMS) }
    var rewardDialog by remember { mutableStateOf<RewardInfo?>(null) }
    var purchasedItemAnimation by remember { mutableStateOf<ShopItem?>(null) }
    var isLoadingRewardedAd by remember { mutableStateOf(false) }

    var showIntroAnimation by remember {
        mutableStateOf(!onboardingPrefs.getBoolean("intro_shown_in_main", false))
    }

    val activity = context as? android.app.Activity
    LaunchedEffect(AppPalette.isLight, activity) {
        activity?.window?.let { w ->
            val controller = WindowCompat.getInsetsController(w, w.decorView)
            controller.isAppearanceLightStatusBars = AppPalette.isLight
            controller.isAppearanceLightNavigationBars = AppPalette.isLight
        }
    }

    LaunchedEffect(Unit) { alarms.filter { it.isEnabled }.forEach { scheduleAlarm(context, it) } }
    LaunchedEffect(alarms) { alarmRepository.saveAll(alarms) }
    LaunchedEffect(Unit) { profileManager.refreshAutoUnlocks() }

    LaunchedEffect(Unit) {
        AlarmStateHolder.restoreIfNeeded(context)
        if (AlarmStateHolder.isRinging) {
            val intent = Intent(context, ChallengeActivity::class.java).apply {
                putStringArrayListExtra("CHALLENGE_TYPES", ArrayList(AlarmStateHolder.lastChallengeTypes))
                putExtra("CHALLENGE_TYPE", AlarmStateHolder.lastChallengeTypes.firstOrNull() ?: "MATH")
                putExtra("DIFFICULTY", AlarmStateHolder.lastDifficulty); putExtra("ROUNDS", AlarmStateHolder.lastRounds)
                putExtra("XP_BOOST", AlarmStateHolder.lastXpBoost); putExtra("FROM_SERVICE", true)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            context.startActivity(intent)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                AlarmStateHolder.restoreIfNeeded(context)
                if (AlarmStateHolder.isRinging) {
                    val intent = Intent(context, ChallengeActivity::class.java).apply {
                        putStringArrayListExtra("CHALLENGE_TYPES", ArrayList(AlarmStateHolder.lastChallengeTypes))
                        putExtra("CHALLENGE_TYPE", AlarmStateHolder.lastChallengeTypes.firstOrNull() ?: "MATH")
                        putExtra("DIFFICULTY", AlarmStateHolder.lastDifficulty); putExtra("ROUNDS", AlarmStateHolder.lastRounds)
                        putExtra("XP_BOOST", AlarmStateHolder.lastXpBoost); putExtra("FROM_SERVICE", true)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    }
                    context.startActivity(intent)
                }
                currentStreak = streakManager.getStreak(); points = streakManager.getPoints()
                currentLevel = streakManager.getLevel(); currentXp = streakManager.getXp()
                ownedShopItems = shopPurchaseManager.getAllOwned()
                equippedAvatarId = avatarPrefs.getString("equipped_avatar", null)
                    ?: profileManager.getEquipped(ProfileCategory.AVATAR)

                profileManager.updateBestStreak(); profileManager.refreshAutoUnlocks()

                achievementManager.checkPointsAchievement(points).let { newAch ->
                    if (newAch.isNotEmpty()) {
                        rewardDialog = RewardInfo(0, false, currentLevel, currentLevel, newAch.map { RewardAchievement(it.id, it.title, it.emoji, it.rewardPoints) }, 0, newAch.sumOf { it.rewardPoints })
                    }
                }
                streakManager.consumePendingReward()?.let { data ->
                    rewardDialog = RewardInfo(data.xp, data.levelUp, data.oldLevel, data.newLevel, data.achievements, data.bonusLevels, data.bonusPoints)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val soundPickerLauncher = rememberLauncherForActivityResult(contract = ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: SecurityException) {}
            pendingSoundUri = uri.toString(); pendingSoundName = queryDisplayName(context, uri)
        }
    }

    fun performDelete(alarm: AlarmItem) { cancelAlarm(context, alarm); alarms = alarms.filter { it.id != alarm.id } }
    fun requestDelete(alarm: AlarmItem) { if (settingsManager.isConfirmDeleteEnabled()) alarmPendingDelete = alarm else performDelete(alarm) }

    if (showProfileScreen) {
        ProfileScreen(
            profileManager = profileManager,
            streakManager = streakManager,
            ownedShopItems = ownedShopItems,
            themeManager = themeManager,
            equippedAvatarId = equippedAvatarId,
            points = points,
            level = currentLevel,
            streak = currentStreak,
            onClose = {
                equippedAvatarId = avatarPrefs.getString("equipped_avatar", null)
                    ?: profileManager.getEquipped(ProfileCategory.AVATAR)
                showProfileScreen = false
            },
            onEquipAvatar = { avatarId ->
                profileManager.setEquipped(ProfileCategory.AVATAR, avatarId)
                avatarPrefs.edit().putString("equipped_avatar", avatarId).apply()
                equippedAvatarId = avatarId
                Toast.makeText(context, "Avatar equipado", Toast.LENGTH_SHORT).show()
            },
            onOpenShop = {
                equippedAvatarId = avatarPrefs.getString("equipped_avatar", null)
                    ?: profileManager.getEquipped(ProfileCategory.AVATAR)
                showProfileScreen = false
                currentSection = AppSection.SHOP
            }
        )
        return
    }

    if (showIntroAnimation) {
        WakeIntroAnimation(onFinished = {
            onboardingPrefs.edit().putBoolean("intro_shown_in_main", true).apply()
            showIntroAnimation = false
        })
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedBackground()
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                MainHeader(
                    level = currentLevel,
                    xp = currentXp,
                    equippedAvatarId = equippedAvatarId,
                    onProfileClick = { showProfileScreen = true },
                    onProClick = { currentSection = AppSection.CUSTOMIZATION }
                )
            },
            bottomBar = {
                Column(modifier = Modifier.fillMaxWidth().background(CleanBg).navigationBarsPadding()) {
                    WakeBottomBar(current = currentSection, onSelect = { currentSection = it })
                }
            },
            floatingActionButton = {
                if (currentSection == AppSection.ALARMS) {
                    FloatingActionButton(
                        onClick = {
                            if (alarms.size >= 4 && !hasInfiniteAlarms) showAlarmLimitDialog = true
                            else {
                                val defaultDiff = onboardingPrefs.getString("default_difficulty", null) ?: settingsManager.getDefaultDifficulty()
                                pendingSoundUri = null; pendingSoundName = null; selectedRounds = 1; selectedChallengeType = "MATH"; selectedColor = "DEFAULT"; selectedDifficulty = defaultDiff; showTimePicker = true
                            }
                        },
                        containerColor = CleanText, contentColor = CleanBg, shape = CircleShape,
                        modifier = Modifier.padding(bottom = 8.dp).size(54.dp)
                    ) { Text("+", fontSize = 26.sp, fontWeight = FontWeight.Normal) }
                }
            },
            floatingActionButtonPosition = FabPosition.Start
        ) { paddingValues ->
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
                AnimatedContent(targetState = currentSection, transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(200)) }, label = "section_transition") { section ->
                    when (section) {
                        AppSection.ALARMS -> AlarmsSection(alarms, onToggle = { alarm, enabled -> alarms = alarms.map { if (it.id == alarm.id) it.copy(isEnabled = enabled) else it }; if (enabled) scheduleAlarm(context, alarm.copy(isEnabled = true)) else cancelAlarm(context, alarm) }, onDelete = { requestDelete(it) }, onEdit = { editingAlarm = it })
                        AppSection.PROGRESS -> ProgressSection(context, currentStreak, points, currentLevel, currentXp)
                        AppSection.SHOP -> ShopSection(
                            points = points,
                            ownedItemIds = ownedShopItems,
                            profileManager = profileManager,
                            themeManager = themeManager,
                            equippedAvatarId = equippedAvatarId,
                            isLoadingAd = isLoadingRewardedAd,
                            onWatchRewardedAd = {
                                val act = context as? android.app.Activity
                                if (act != null && !isLoadingRewardedAd) {
                                    loadAndShowRewardedAd(act, ADMOB_REWARDED_TEST_ID, 10000, { isLoadingRewardedAd = it }) { earnedCoins ->
                                        streakManager.addPoints(earnedCoins)
                                        points = streakManager.getPoints()
                                    }
                                }
                            },
                            onBuyItem = { shopItem ->
                                if (!shopPurchaseManager.isOwned(shopItem.id) && streakManager.spendPoints(shopItem.price)) {
                                    shopPurchaseManager.setOwned(shopItem.id, true)
                                    ownedShopItems = shopPurchaseManager.getAllOwned()
                                    points = streakManager.getPoints()
                                    achievementManager.checkShopBuyer()
                                    purchasedItemAnimation = shopItem
                                }
                            },
                            onBuyAvatar = { avatar ->
                                val req = avatar.requirement as? UnlockRequirement.Purchase ?: return@ShopSection
                                if (!profileManager.isUnlocked(avatar.id) && streakManager.spendPoints(req.price)) {
                                    profileManager.unlock(avatar.id)
                                    points = streakManager.getPoints()
                                    achievementManager.checkShopBuyer()
                                    purchasedItemAnimation = ShopItem(
                                        id = avatar.id,
                                        title = avatar.name,
                                        description = "Avatar desbloqueado para equipar en tu perfil.",
                                        price = req.price,
                                        emoji = avatar.previewEmoji
                                    )
                                }
                            },
                            onEquipAvatar = { avatarId ->
                                profileManager.setEquipped(ProfileCategory.AVATAR, avatarId)
                                avatarPrefs.edit().putString("equipped_avatar", avatarId).apply()
                                equippedAvatarId = avatarId
                                Toast.makeText(context, "Avatar equipado", Toast.LENGTH_SHORT).show()
                            },
                            onBuyTheme = { theme ->
                                if (!themeManager.isUnlocked(theme.id) && streakManager.spendPoints(theme.price)) {
                                    themeManager.unlock(theme.id)
                                    themeManager.setActive(theme.id)
                                    AppPalette.applyTheme(theme)
                                    points = streakManager.getPoints()
                                    achievementManager.checkShopBuyer()
                                    purchasedItemAnimation = ShopItem(
                                        id = theme.id,
                                        title = theme.name,
                                        description = "Tema activado en tu app.",
                                        price = theme.price,
                                        emoji = theme.emoji
                                    )
                                }
                            }
                        )
                        AppSection.CUSTOMIZATION -> {
                            SettingsPersonalizationScreen(
                                settingsManager = settingsManager,
                                profileManager = profileManager,
                                streakManager = streakManager,
                                onNavigateToShop = { currentSection = AppSection.SHOP }
                            )
                        }
                    }
                }

                val initialHourForPicker = remember(showTimePicker) { if (onboardingPrefs.contains("habitual_hour")) onboardingPrefs.getInt("habitual_hour", 7) else 7 }
                val initialMinuteForPicker = remember(showTimePicker) { if (onboardingPrefs.contains("habitual_minute")) onboardingPrefs.getInt("habitual_minute", 0) else 0 }

                if (showTimePicker) {
                    CustomTimePickerDialog(
                        initialHourForPicker, initialMinuteForPicker, onDismiss = { showTimePicker = false },
                        onConfirm = { hour, minute, label ->
                            val finalTypes = List(selectedRounds) { selectedChallengeType }
                            val newAlarm = AlarmItem(hour = hour, minute = minute, isEnabled = true, challengeTypes = finalTypes, difficulty = selectedDifficulty, rounds = finalTypes.size, soundUri = pendingSoundUri, soundName = pendingSoundName, colorHex = selectedColor, label = label)
                            alarms = (alarms + newAlarm).sortedBy { it.hour * 60 + it.minute }
                            scheduleAlarm(context, newAlarm); profileManager.incrementAlarmsCreated(); showTimePicker = false; pendingSoundUri = null; pendingSoundName = null
                        },
                        selectedChallengeType, { selectedChallengeType = it }, selectedDifficulty, { selectedDifficulty = it }, selectedRounds, { selectedRounds = it },
                        pendingSoundName, { soundPickerLauncher.launch(arrayOf("audio/*")) }, { pendingSoundUri = null; pendingSoundName = null }, selectedColor, { selectedColor = it }, hasExtraRounds = hasExtraRounds, hasExtraColors = hasExtraColors, onGoToShop = { showTimePicker = false; currentSection = AppSection.SHOP }
                    )
                }
                editingAlarm?.let { alarmToEdit ->
                    EditAlarmDialog(alarmToEdit, onDismiss = { editingAlarm = null }, onSave = { updatedAlarm ->
                        alarms = alarms.map { if (it.id == updatedAlarm.id) updatedAlarm else it }.sortedBy { it.hour * 60 + it.minute }
                        cancelAlarm(context, alarmToEdit); if (updatedAlarm.isEnabled) scheduleAlarm(context, updatedAlarm); editingAlarm = null
                    }, onDelete = { val alarmToRemove = alarmToEdit; editingAlarm = null; requestDelete(alarmToRemove) }, hasExtraRounds = hasExtraRounds, hasExtraColors = hasExtraColors, onGoToShop = { editingAlarm = null; currentSection = AppSection.SHOP })
                }
                if (showInfoDialog) InfoDialog { showInfoDialog = false }
                if (showRewardsDialog) LevelRewardsDialog { showRewardsDialog = false }
                if (showAlarmLimitDialog) {
                    AlertDialog(
                        onDismissRequest = { showAlarmLimitDialog = false }, containerColor = CleanSurface,
                        title = { Text("Límite alcanzado", color = CleanText, fontWeight = FontWeight.SemiBold) },
                        text = { Text("Has alcanzado el límite de 4 alarmas. Ve a la Tienda y compra 'Alarmas Infinitas'.", color = CleanTextDim) },
                        confirmButton = { Button(onClick = { showAlarmLimitDialog = false; currentSection = AppSection.SHOP }, colors = ButtonDefaults.buttonColors(containerColor = CleanText, contentColor = CleanBg)) { Text("Ir a la Tienda", fontWeight = FontWeight.SemiBold) } },
                        dismissButton = { TextButton(onClick = { showAlarmLimitDialog = false }) { Text("Cancelar", color = CleanTextDim) } }
                    )
                }
                alarmPendingDelete?.let { alarm ->
                    val timeFormatted = String.format("%02d:%02d", alarm.hour, alarm.minute)
                    AlertDialog(
                        onDismissRequest = { alarmPendingDelete = null }, containerColor = CleanSurface,
                        title = { Text("Eliminar alarma", color = CleanText, fontWeight = FontWeight.SemiBold) },
                        text = { Text("¿Seguro que quieres eliminar la alarma de las $timeFormatted" + (if (!alarm.label.isNullOrBlank()) " (${alarm.label})" else "") + "?", color = CleanTextDim) },
                        confirmButton = { Button(onClick = { performDelete(alarm); alarmPendingDelete = null }, colors = ButtonDefaults.buttonColors(containerColor = WakeRed)) { Text("Eliminar", color = Color.White, fontWeight = FontWeight.SemiBold) } },
                        dismissButton = { TextButton(onClick = { alarmPendingDelete = null }) { Text("Cancelar", color = CleanTextDim) } }
                    )
                }
                purchasedItemAnimation?.let { boughtItem ->
                    PurchaseSuccessAnimationOverlay(
                        item = boughtItem,
                        onDismiss = { purchasedItemAnimation = null }
                    )
                }
                rewardDialog?.let { info ->
                    if (info.achievements.isNotEmpty()) AchievementUnlockedOverlay(info, onDismiss = { currentLevel = streakManager.getLevel(); currentXp = streakManager.getXp(); points = streakManager.getPoints(); currentStreak = streakManager.getStreak(); rewardDialog = null })
                    else XpRewardDialog(info, onDismiss = { rewardDialog = null })
                }
            }
        }
    }
}

@Composable
fun PurchaseSuccessAnimationOverlay(item: ShopItem, onDismiss: () -> Unit) {
    var visible by remember { mutableStateOf(false) }

    val badgeScale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.35f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "purchase_badge_scale"
    )

    val infinite = rememberInfiniteTransition(label = "purchase_glow_loop")
    val ringScale by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "purchase_ring_scale"
    )
    val ringAlpha by infinite.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "purchase_ring_alpha"
    )

    LaunchedEffect(item.id) {
        visible = true
    }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(CleanSurface)
                .border(1.dp, WakeBlue.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
                .padding(28.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(modifier = Modifier.size(112.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize().scale(ringScale)) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(WakeBlue.copy(alpha = ringAlpha), Color.Transparent),
                                center = Offset(size.width / 2f, size.height / 2f),
                                radius = size.minDimension / 2f
                            )
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(82.dp)
                            .scale(badgeScale)
                            .clip(CircleShape)
                            .background(WakeBlue.copy(alpha = 0.16f))
                            .border(2.dp, WakeBlue, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(item.emoji, fontSize = 38.sp)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "COMPRA COMPLETADA",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = WakeBlue,
                    letterSpacing = 1.8.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = item.title,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = CleanText,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = item.description,
                    fontSize = 13.sp,
                    color = CleanTextDim,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(CleanSurfaceVariant)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "✓ Activado · -${item.price} 🪙",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CleanText
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CleanText, contentColor = CleanBg),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("¡Genial!", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                }
            }
        }
    }
}

@Composable
fun EditAlarmDialog(alarm: AlarmItem, onDismiss: () -> Unit, onSave: (AlarmItem) -> Unit, onDelete: () -> Unit, hasExtraRounds: Boolean, hasExtraColors: Boolean, onGoToShop: (() -> Unit)? = null) {
    var hour by remember { mutableIntStateOf(alarm.hour) }
    var minute by remember { mutableIntStateOf(alarm.minute) }
    var color by remember { mutableStateOf(alarm.colorHex) }
    var rounds by remember { mutableIntStateOf(alarm.rounds) }
    var label by remember { mutableStateOf(alarm.label ?: "") }
    var selectedType by remember { mutableStateOf(alarm.challengeTypes.firstOrNull() ?: "MATH") }
    var selectedDifficulty by remember { mutableStateOf(alarm.difficulty) }
    var expandedChallenge by remember { mutableStateOf<ChallengeType?>(null) }
    val maxRounds = if (hasExtraRounds) 10 else 4

    Dialog(onDismissRequest = onDismiss) {
        Card(colors = CardDefaults.cardColors(containerColor = CleanSurface), shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth().border(1.dp, CleanSurfaceVariant, RoundedCornerShape(22.dp))) {
            Column(modifier = Modifier.padding(22.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Editar Alarma", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = CleanText)
                    Box(modifier = Modifier.size(30.dp).clip(CircleShape).background(CleanSurfaceVariant).clickable { onDismiss() }, contentAlignment = Alignment.Center) { Text("✕", color = CleanTextDim, fontSize = 14.sp) }
                }
                Spacer(modifier = Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    NumberPicker(hour, 0..23) { hour = it }
                    Text(":", fontSize = 30.sp, fontWeight = FontWeight.Light, color = CleanTextDim, modifier = Modifier.padding(horizontal = 8.dp))
                    NumberPicker(minute, 0..59) { minute = it }
                }
                Spacer(modifier = Modifier.height(20.dp))
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("¿Para qué es esta alarma?") }, placeholder = { Text("Trabajo, Instituto, Gym...", color = CleanTextDim) }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CleanText, unfocusedBorderColor = CleanSurfaceVariant, focusedTextColor = CleanText, unfocusedTextColor = CleanText, focusedLabelColor = CleanText, unfocusedLabelColor = CleanTextDim, cursorColor = WakeBlue), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(20.dp))
                Text("Minijuego", fontSize = 12.sp, color = CleanTextDim, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.Start))
                Spacer(modifier = Modifier.height(8.dp))
                ChallengeSelectorWithDropdown(
                    selectedId = selectedType,
                    expandedType = expandedChallenge,
                    onSelect = { selectedType = it },
                    onToggleInspect = { clicked ->
                        expandedChallenge = if (expandedChallenge?.id == clicked.id) null else clicked
                    },
                    onCloseInspect = { expandedChallenge = null }
                )
                Spacer(modifier = Modifier.height(20.dp))
                Text("Rondas", fontSize = 12.sp, color = CleanTextDim, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.Start))
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    items((1..maxRounds).toList()) { r -> FilterChip(selected = rounds == r, onClick = { rounds = r }, label = { Text("$r", fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CleanText, selectedLabelColor = CleanBg, containerColor = CleanSurfaceVariant, labelColor = CleanText), border = null) }
                    if (!hasExtraRounds) { item(key = "more_rounds_lock") { FilterChip(selected = false, onClick = { onGoToShop?.invoke() }, label = { Text("+4 🔒", fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }, colors = FilterChipDefaults.filterChipColors(containerColor = CleanSurfaceVariant.copy(alpha = 0.7f), labelColor = CleanTextDim), border = null) } }
                }
                if (selectedType != "QR_CODE") {
                    Spacer(modifier = Modifier.height(20.dp))
                    Text("Dificultad", fontSize = 12.sp, color = CleanTextDim, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.Start))
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        items(listOf("EASY", "MEDIUM", "HARD", "EXTREME")) { diff -> FilterChip(selected = selectedDifficulty == diff, onClick = { selectedDifficulty = diff }, label = { Text(diff, fontSize = 13.sp, fontWeight = FontWeight.Medium) }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CleanText, selectedLabelColor = CleanBg, containerColor = CleanSurfaceVariant, labelColor = CleanText), border = null) }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
                Text("Color", fontSize = 12.sp, color = CleanTextDim, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.Start))
                Spacer(modifier = Modifier.height(10.dp))
                ColorPickerRow(selectedId = color, allUnlocked = hasExtraColors, circleSize = 36, onSelect = { color = it }, onLockedClick = { onGoToShop?.invoke() })
                Spacer(modifier = Modifier.height(26.dp))
                Button(onClick = { val finalTypes = List(rounds) { selectedType }; onSave(alarm.copy(hour = hour, minute = minute, colorHex = color, challengeTypes = finalTypes, difficulty = selectedDifficulty, rounds = finalTypes.size, label = label.trim().ifBlank { null })) }, modifier = Modifier.fillMaxWidth().height(50.dp), colors = ButtonDefaults.buttonColors(containerColor = CleanText, contentColor = CleanBg), shape = RoundedCornerShape(14.dp)) { Text("Guardar Cambios", fontWeight = FontWeight.SemiBold, fontSize = 15.sp) }
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = { onDelete() }, modifier = Modifier.fillMaxWidth().height(46.dp)) { Text("Eliminar Alarma", color = WakeRed, fontWeight = FontWeight.SemiBold, fontSize = 14.sp) }
            }
        }
    }
}

@Composable
fun LevelRewardsDialog(onDismiss: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, containerColor = CleanSurface, title = { Text("Recompensas de Nivel", color = CleanText, fontWeight = FontWeight.SemiBold) }, text = {
        Column {
            Text("Sube de nivel completando desafíos para ganar recompensas directas. Las monedas (🪙) solo se obtienen al desbloquear Logros:", fontSize = 13.5.sp, color = CleanTextDim, lineHeight = 19.sp)
            Spacer(modifier = Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(CleanSurfaceVariant).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("⚡", fontSize = 20.sp); Spacer(modifier = Modifier.width(12.dp))
                Column { Text("Puntos de Energía", color = CleanText, fontWeight = FontWeight.SemiBold, fontSize = 14.sp); Text("Gana +50 🪙 por cada nivel alcanzado.", color = CleanTextDim, fontSize = 12.sp) }
            }
        }
    }, confirmButton = { TextButton(onClick = onDismiss) { Text("Entendido", color = CleanText, fontWeight = FontWeight.SemiBold) } })
}

@Composable
fun XpRewardDialog(info: RewardInfo, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = { }) {
        Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(CleanSurface).border(1.dp, CleanSurfaceVariant, RoundedCornerShape(22.dp)).padding(28.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (info.levelUp) "🎉" else "⭐", fontSize = 48.sp)
                Spacer(modifier = Modifier.height(14.dp))
                Text(if (info.levelUp) "NIVEL ALCANZADO" else "DESAFÍO COMPLETADO", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = CleanTextDim, letterSpacing = 1.6.sp, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(12.dp))
                Text("+${info.xpGained} XP", fontSize = 34.sp, fontWeight = FontWeight.SemiBold, color = CleanText)
                Spacer(modifier = Modifier.height(26.dp))
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().height(50.dp), colors = ButtonDefaults.buttonColors(containerColor = CleanText, contentColor = CleanBg), shape = RoundedCornerShape(14.dp)) { Text("Continuar", fontWeight = FontWeight.SemiBold, fontSize = 15.sp) }
            }
        }
    }
}

@Composable
fun WakeBottomBar(current: AppSection, onSelect: (AppSection) -> Unit) {
    Surface(color = Color.Transparent, tonalElevation = 0.dp, shadowElevation = 0.dp) {
        Row(modifier = Modifier.fillMaxWidth().height(64.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            AppSection.entries.forEach { section ->
                val selected = section == current
                val color = if (selected) CleanText else CleanTextDim
                val stroke = if (selected) 2.2.dp else 1.7.dp
                Column(modifier = Modifier.weight(1f).fillMaxHeight().clickable { onSelect(section) }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Canvas(modifier = Modifier.size(26.dp)) {
                        val w = size.width; val h = size.height; val s = stroke.toPx()
                        when (section) {
                            AppSection.ALARMS -> {
                                drawCircle(color = color, radius = w / 2.4f, style = Stroke(width = s))
                                drawLine(color = color, start = Offset(w/2, h/2 - w/5), end = Offset(w/2, h/2), strokeWidth = s, cap = StrokeCap.Round)
                                drawLine(color = color, start = Offset(w/2, h/2), end = Offset(w/2 + w/5, h/2), strokeWidth = s, cap = StrokeCap.Round)
                                drawLine(color = color, start = Offset(w*0.2f, h*0.15f), end = Offset(w*0.35f, h*0.25f), strokeWidth = s, cap = StrokeCap.Round)
                                drawLine(color = color, start = Offset(w*0.8f, h*0.15f), end = Offset(w*0.65f, h*0.25f), strokeWidth = s, cap = StrokeCap.Round)
                            }
                            AppSection.PROGRESS -> {
                                drawLine(color = color, start = Offset(w*0.2f, h*0.88f), end = Offset(w*0.2f, h*0.48f), strokeWidth = s * 1.15f, cap = StrokeCap.Round)
                                drawLine(color = color, start = Offset(w*0.5f, h*0.88f), end = Offset(w*0.5f, h*0.18f), strokeWidth = s * 1.15f, cap = StrokeCap.Round)
                                drawLine(color = color, start = Offset(w*0.8f, h*0.88f), end = Offset(w*0.8f, h*0.58f), strokeWidth = s * 1.15f, cap = StrokeCap.Round)
                            }
                            AppSection.SHOP -> {
                                drawRoundRect(color = color, topLeft = Offset(w*0.15f, h*0.36f), size = Size(w*0.7f, h*0.5f), cornerRadius = CornerRadius(4.dp.toPx()), style = Stroke(width = s))
                                drawArc(color = color, startAngle = 180f, sweepAngle = 180f, useCenter = false, topLeft = Offset(w*0.3f, h*0.12f), size = Size(w*0.4f, h*0.38f), style = Stroke(width = s, cap = StrokeCap.Round))
                            }
                            AppSection.CUSTOMIZATION -> {
                                drawCircle(color = color, radius = w * 0.35f, style = Stroke(width = s))
                                drawCircle(color = color, radius = w * 0.12f, style = Stroke(width = s))
                                for (i in 0 until 8) {
                                    val angle = Math.PI * i / 4
                                    val startX = w/2 + (w * 0.35f) * kotlin.math.cos(angle).toFloat()
                                    val startY = h/2 + (w * 0.35f) * kotlin.math.sin(angle).toFloat()
                                    val endX = w/2 + (w * 0.5f) * kotlin.math.cos(angle).toFloat()
                                    val endY = h/2 + (w * 0.5f) * kotlin.math.sin(angle).toFloat()
                                    drawLine(color = color, start = Offset(startX, startY), end = Offset(endX, endY), strokeWidth = s, cap = StrokeCap.Round)
                                }
                            }
                        }
                    }
                    if (selected) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(section.label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
fun AlarmsSection(alarms: List<AlarmItem>, onToggle: (AlarmItem, Boolean) -> Unit, onDelete: (AlarmItem) -> Unit, onEdit: (AlarmItem) -> Unit) {
    if (alarms.isEmpty()) EmptyState()
    else {
        LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 110.dp)) {
            items(alarms, key = { it.id }) { alarm -> AlarmCard(alarm = alarm, onToggle = { enabled -> onToggle(alarm, enabled) }, onDelete = { onDelete(alarm) }, onClick = { onEdit(alarm) }) }
        }
    }
}

@Composable
fun EmptyState() {
    Box(
        modifier = Modifier.fillMaxSize().padding(bottom = 80.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(modifier = Modifier.size(56.dp)) {
                drawCircle(color = CleanTextDim.copy(alpha = 0.4f), radius = size.width / 2.5f, style = Stroke(width = 2.dp.toPx()))
                drawLine(
                    color = CleanTextDim.copy(alpha = 0.4f),
                    start = Offset(size.width / 2f, size.height / 2f),
                    end = Offset(size.width / 2f, size.height / 3.2f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = CleanTextDim.copy(alpha = 0.4f),
                    start = Offset(size.width / 2f, size.height / 2f),
                    end = Offset(size.width / 1.6f, size.height / 2f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "No hay alarmas",
                color = CleanText,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Pulsa el botón + para empezar",
                color = CleanTextDim,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun AlarmChallengeCornerBadge(
    challengeType: String,
    accentColor: Color,
    isEnabled: Boolean
) {
    val iconTint = if (isEnabled) accentColor else CleanTextDim
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(iconTint.copy(alpha = 0.14f))
            .border(1.dp, iconTint.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(18.dp)) {
            val s = 1.65.dp.toPx()
            val w = size.width
            val h = size.height

            when (challengeType) {
                "QR_CODE" -> {
                    val m = w * 0.34f
                    val gap = w * 0.12f
                    // Esquinas QR
                    drawRect(
                        color = iconTint,
                        topLeft = Offset(0f, 0f),
                        size = Size(m, m),
                        style = Stroke(width = s)
                    )
                    drawRect(
                        color = iconTint,
                        topLeft = Offset(w - m, 0f),
                        size = Size(m, m),
                        style = Stroke(width = s)
                    )
                    drawRect(
                        color = iconTint,
                        topLeft = Offset(0f, h - m),
                        size = Size(m, m),
                        style = Stroke(width = s)
                    )
                    // Centro y módulos inferiores
                    drawRect(
                        color = iconTint,
                        topLeft = Offset(m + gap, m + gap),
                        size = Size(w * 0.16f, h * 0.16f)
                    )
                    drawRect(
                        color = iconTint,
                        topLeft = Offset(w - m, h - m),
                        size = Size(m * 0.52f, m * 0.52f)
                    )
                    drawRect(
                        color = iconTint,
                        topLeft = Offset(w - m * 0.45f, h - m * 0.45f),
                        size = Size(m * 0.45f, m * 0.45f)
                    )
                }

                "TRACING" -> {
                    // Curva guía para delinear + trazo marcado
                    val guidePath = Path().apply {
                        moveTo(w * 0.12f, h * 0.72f)
                        cubicTo(w * 0.28f, h * 0.14f, w * 0.55f, h * 0.88f, w * 0.88f, h * 0.28f)
                    }
                    drawPath(
                        path = guidePath,
                        color = iconTint,
                        style = Stroke(width = s * 1.15f, cap = StrokeCap.Round)
                    )
                    drawCircle(
                        color = iconTint,
                        radius = w * 0.11f,
                        center = Offset(w * 0.88f, h * 0.28f)
                    )
                }

                "TEXT" -> {
                    // Hoja/líneas de escritura
                    drawRoundRect(
                        color = iconTint,
                        topLeft = Offset(w * 0.14f, h * 0.12f),
                        size = Size(w * 0.72f, h * 0.76f),
                        cornerRadius = CornerRadius(2.5.dp.toPx()),
                        style = Stroke(width = s)
                    )
                    drawLine(
                        color = iconTint,
                        start = Offset(w * 0.28f, h * 0.36f),
                        end = Offset(w * 0.72f, h * 0.36f),
                        strokeWidth = s,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = iconTint,
                        start = Offset(w * 0.28f, h * 0.54f),
                        end = Offset(w * 0.72f, h * 0.54f),
                        strokeWidth = s,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = iconTint,
                        start = Offset(w * 0.28f, h * 0.70f),
                        end = Offset(w * 0.56f, h * 0.70f),
                        strokeWidth = s,
                        cap = StrokeCap.Round
                    )
                }

                else -> {
                    // MATH: cuadrícula / símbolos matemáticos (+ / =)
                    drawRoundRect(
                        color = iconTint,
                        topLeft = Offset(w * 0.12f, h * 0.12f),
                        size = Size(w * 0.76f, h * 0.76f),
                        cornerRadius = CornerRadius(3.dp.toPx()),
                        style = Stroke(width = s)
                    )
                    // Signo + arriba-izq
                    drawLine(
                        color = iconTint,
                        start = Offset(w * 0.24f, h * 0.34f),
                        end = Offset(w * 0.42f, h * 0.34f),
                        strokeWidth = s,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = iconTint,
                        start = Offset(w * 0.33f, h * 0.25f),
                        end = Offset(w * 0.33f, h * 0.43f),
                        strokeWidth = s,
                        cap = StrokeCap.Round
                    )
                    // Signo = abajo-der
                    drawLine(
                        color = iconTint,
                        start = Offset(w * 0.56f, h * 0.62f),
                        end = Offset(w * 0.76f, h * 0.62f),
                        strokeWidth = s,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = iconTint,
                        start = Offset(w * 0.56f, h * 0.74f),
                        end = Offset(w * 0.76f, h * 0.74f),
                        strokeWidth = s,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

@Composable
fun AlarmCard(alarm: AlarmItem, onToggle: (Boolean) -> Unit, onDelete: () -> Unit, onClick: () -> Unit) {
    val accentColor = getAlarmColor(alarm.colorHex, WakeBlue)
    val timeFormatted = String.format("%02d:%02d", alarm.hour, alarm.minute)
    val firstType = alarm.challengeTypes.firstOrNull() ?: "MATH"
    val typeLabel = remember(alarm.challengeTypes, AppLang.language) { challengeTitle(firstType) }
    Card(modifier = Modifier.fillMaxWidth().border(1.dp, CleanSurfaceVariant.copy(alpha = 0.7f), RoundedCornerShape(18.dp)).clickable { onClick() }, colors = CardDefaults.cardColors(containerColor = CleanSurface.copy(alpha = 0.94f)), shape = RoundedCornerShape(18.dp)) {
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Box(modifier = Modifier.width(4.dp).fillMaxHeight().background(if (alarm.isEnabled) accentColor else CleanSurfaceVariant))
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.Top) {
                AlarmChallengeCornerBadge(
                    challengeType = firstType,
                    accentColor = accentColor,
                    isEnabled = alarm.isEnabled
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = timeFormatted, fontSize = 38.sp, fontWeight = FontWeight.Light, color = if (alarm.isEnabled) CleanText else CleanTextDim, letterSpacing = (-1).sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val metaText = if (firstType == "QR_CODE") typeLabel else "$typeLabel · ${alarm.difficulty}"
                        Text(metaText, fontSize = 12.5.sp, color = CleanTextDim, fontWeight = FontWeight.Medium)
                        if (alarm.rounds > 1) Text(" · ${alarm.rounds} ${tr("rondas")}", fontSize = 12.5.sp, color = CleanTextDim)
                    }
                    if (!alarm.label.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("🏷 ${alarm.label}", fontSize = 12.5.sp, color = CleanText, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (!alarm.soundName.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text("🎵 ${alarm.soundName}", fontSize = 12.sp, color = CleanTextDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Switch(checked = alarm.isEnabled, onCheckedChange = onToggle, colors = SwitchDefaults.colors(checkedThumbColor = CleanBg, checkedTrackColor = CleanText, uncheckedThumbColor = CleanTextDim, uncheckedTrackColor = CleanSurfaceVariant))
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(modifier = Modifier.size(32.dp).clip(CircleShape).clickable { onDelete() }, contentAlignment = Alignment.Center) { Text("🗑", fontSize = 16.sp) }
                }
            }
        }
    }
}

private enum class AchRarity(val label: String, val emoji: String, val color: Color, val glow: Color) {
    COMMON("Común", "⚪", Color(0xFF9EA7B0), Color(0xFFB8C0C8)), RARE("Raro", "🔵", Color(0xFF6B8EAE), Color(0xFF8AA8C4)),
    EPIC("Épico", "🟣", Color(0xFF8B739E), Color(0xFFA790BA)), LEGENDARY("Legendario", "🟡", Color(0xFFB5945B), Color(0xFFCCB07C))
}

private fun rarityOf(required: Int): AchRarity = when { required >= 100 -> AchRarity.LEGENDARY; required >= 30 -> AchRarity.EPIC; required >= 10 -> AchRarity.RARE; else -> AchRarity.COMMON }

@Composable
fun AchievementIngot(achievement: Achievement, unlocked: Boolean, progress: Int) {
    val isActuallyUnlocked = unlocked || (progress >= achievement.required)
    val rarity = rarityOf(achievement.required)
    val accent = rarity.color
    val progressFraction = (progress.toFloat() / achievement.required.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(targetValue = if (isActuallyUnlocked) 1f else progressFraction, animationSpec = tween(650, easing = FastOutSlowInEasing), label = "progress_${achievement.id}")

    Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (isActuallyUnlocked) CleanSurface else CleanSurface.copy(alpha = 0.72f)).border(1.dp, if (isActuallyUnlocked) accent.copy(alpha = 0.45f) else CleanSurfaceVariant, RoundedCornerShape(16.dp))) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(if (isActuallyUnlocked) accent.copy(alpha = 0.14f) else CleanSurfaceVariant).border(1.dp, if (isActuallyUnlocked) accent.copy(alpha = 0.35f) else Color.Transparent, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) { Text(if (isActuallyUnlocked) achievement.emoji else "🔒", fontSize = if (isActuallyUnlocked) 22.sp else 17.sp) }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(achievement.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = if (isActuallyUnlocked) CleanText else CleanTextDim, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(if (isActuallyUnlocked) accent.copy(alpha = 0.14f) else CleanSurfaceVariant).padding(horizontal = 7.dp, vertical = 2.dp)) { Text("${rarity.emoji} ${rarity.label}", fontSize = 10.sp, fontWeight = FontWeight.Medium, color = if (isActuallyUnlocked) accent else CleanTextDim) }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(achievement.description, fontSize = 12.5.sp, color = CleanTextDim, lineHeight = 17.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(modifier = Modifier.height(10.dp))
                if (isActuallyUnlocked) { Row(verticalAlignment = Alignment.CenterVertically) { Text("✓", color = accent, fontSize = 13.sp, fontWeight = FontWeight.Bold); Spacer(modifier = Modifier.width(5.dp)); Text("Completado", color = accent, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) } }
                else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(CleanSurfaceVariant)) { Box(modifier = Modifier.fillMaxWidth(animatedProgress).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(CleanText.copy(alpha = 0.65f))) }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("$progress/${achievement.required}", fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = CleanTextDim)
                    }
                }
            }
        }
    }
}

@Composable
fun ProgressSection(context: Context, streak: Int, points: Int, level: Int, xp: Int) {
    val achievementManager = remember { AchievementManager(context) }
    val xpNeeded = StreakManager.xpForLevel(level)
    val totalAch = AchievementCatalog.all.size
    val unlockedCount = remember(streak, points) { AchievementCatalog.all.count { achievementManager.isUnlocked(it.id) } }
    val unlockedFraction = if (totalAch > 0) unlockedCount.toFloat() / totalAch else 0f

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 56.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Text("Tu Progreso", fontSize = 26.sp, fontWeight = FontWeight.SemiBold, color = OnBgText, letterSpacing = (-0.5).sp) }
        item {
            Card(modifier = Modifier.fillMaxWidth().border(1.dp, CleanSurfaceVariant, RoundedCornerShape(18.dp)), colors = CardDefaults.cardColors(containerColor = CleanSurface), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(20.dp)) {
                    ProfileStatRow("Nivel", "$level"); HorizontalDivider(color = CleanSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.padding(vertical = 12.dp))
                    ProfileStatRow("XP", "$xp / $xpNeeded"); HorizontalDivider(color = CleanSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.padding(vertical = 12.dp))
                    ProfileStatRow("Días Distintos", "$streak ${tr("días")}"); HorizontalDivider(color = CleanSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.padding(vertical = 12.dp))
                    ProfileStatRow("Puntos de Energía", "$points")
                }
            }
        }
        item {
            Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(CleanSurface).border(1.dp, CleanSurfaceVariant, RoundedCornerShape(18.dp)).padding(18.dp)) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(CleanSurfaceVariant), contentAlignment = Alignment.Center) { Text("🏆", fontSize = 18.sp) }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) { Text("LOGROS", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = CleanTextDim, letterSpacing = 1.6.sp); Spacer(modifier = Modifier.height(2.dp)); Text("$unlockedCount de $totalAch desbloqueados", fontSize = 13.sp, color = CleanText) }
                        Text("${(unlockedFraction * 100).toInt()}%", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = CleanText)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(CleanSurfaceVariant)) { Box(modifier = Modifier.fillMaxWidth(unlockedFraction).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(CleanText)) }
                }
            }
        }
        items(AchievementCatalog.all, key = { it.id }) { ach ->
            AchievementIngot(ach, achievementManager.isUnlocked(ach.id), achievementManager.getProgress(ach, streak, points))
        }
    }
}

@Composable
fun ProfileStatRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = CleanTextDim, fontSize = 14.5.sp)
        Text(value, color = CleanText, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
    }
}

@Composable
fun InfoDialog(onDismiss: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, containerColor = CleanSurface, title = { Text("¿Qué es WakeApp?", color = CleanText, fontWeight = FontWeight.SemiBold) }, text = { Text("WakeApp es tu despertador inteligente. En lugar de un simple botón, cada alarma te lanza desafíos mentales o físicos que debes superar para desactivarla.", fontSize = 14.sp, color = CleanTextDim, lineHeight = 20.sp) }, confirmButton = { TextButton(onClick = onDismiss) { Text("Entendido", color = CleanText, fontWeight = FontWeight.SemiBold) } })
}

@Composable
fun CustomTimePickerDialog(
    initialHour: Int, initialMinute: Int, onDismiss: () -> Unit, onConfirm: (Int, Int, String?) -> Unit,
    selectedChallengeType: String, onChallengeTypeSelected: (String) -> Unit, selectedDifficulty: String, onDifficultySelected: (String) -> Unit,
    selectedRounds: Int, onRoundsChange: (Int) -> Unit, soundName: String?, onPickSound: () -> Unit, onClearSound: () -> Unit,
    selectedColor: String, onColorSelected: (String) -> Unit, hasExtraRounds: Boolean, hasExtraColors: Boolean, onGoToShop: (() -> Unit)? = null
) {
    var selectedHour by remember { mutableIntStateOf(initialHour) }
    var selectedMinute by remember { mutableIntStateOf(initialMinute) }
    var alarmLabel by remember { mutableStateOf("") }
    var expandedChallenge by remember { mutableStateOf<ChallengeType?>(null) }
    val maxRounds = if (hasExtraRounds) 10 else 4

    AlertDialog(
        onDismissRequest = onDismiss, containerColor = CleanSurface,
        title = { Text("Nueva Alarma", color = CleanText, fontWeight = FontWeight.SemiBold, fontSize = 20.sp) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.verticalScroll(rememberScrollState())) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    NumberPicker(selectedHour, 0..23) { selectedHour = it }
                    Text(":", fontSize = 30.sp, fontWeight = FontWeight.Light, color = CleanTextDim, modifier = Modifier.padding(horizontal = 8.dp))
                    NumberPicker(selectedMinute, 0..59) { selectedMinute = it }
                }
                Spacer(modifier = Modifier.height(18.dp))
                OutlinedTextField(value = alarmLabel, onValueChange = { alarmLabel = it }, label = { Text("¿Para qué es esta alarma?") }, placeholder = { Text("Trabajo, Instituto, Gym...", color = CleanTextDim) }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CleanText, unfocusedBorderColor = CleanSurfaceVariant, focusedTextColor = CleanText, unfocusedTextColor = CleanText, focusedLabelColor = CleanText, unfocusedLabelColor = CleanTextDim, cursorColor = WakeBlue), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(20.dp))
                Text("Minijuego", fontSize = 12.sp, color = CleanTextDim, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.Start))
                Spacer(modifier = Modifier.height(8.dp))
                ChallengeSelectorWithDropdown(
                    selectedId = selectedChallengeType,
                    expandedType = expandedChallenge,
                    onSelect = onChallengeTypeSelected,
                    onToggleInspect = { clicked ->
                        expandedChallenge = if (expandedChallenge?.id == clicked.id) null else clicked
                    },
                    onCloseInspect = { expandedChallenge = null }
                )
                Spacer(modifier = Modifier.height(20.dp))
                Text("Rondas", fontSize = 12.sp, color = CleanTextDim, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.Start))
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    items((1..maxRounds).toList()) { r -> FilterChip(selected = selectedRounds == r, onClick = { onRoundsChange(r) }, label = { Text("$r", fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CleanText, selectedLabelColor = CleanBg, containerColor = CleanSurfaceVariant, labelColor = CleanText), border = null) }
                    if (!hasExtraRounds) { item(key = "more_rounds_lock") { FilterChip(selected = false, onClick = { onGoToShop?.invoke() }, label = { Text("+4 🔒", fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }, colors = FilterChipDefaults.filterChipColors(containerColor = CleanSurfaceVariant.copy(alpha = 0.7f), labelColor = CleanTextDim), border = null) } }
                }
                if (selectedChallengeType != "QR_CODE") {
                    Spacer(modifier = Modifier.height(20.dp))
                    Text("Dificultad", fontSize = 12.sp, color = CleanTextDim, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.Start))
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        items(listOf("EASY", "MEDIUM", "HARD", "EXTREME")) { diff -> FilterChip(selected = selectedDifficulty == diff, onClick = { onDifficultySelected(diff) }, label = { Text(diff, fontSize = 13.sp, fontWeight = FontWeight.Medium) }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CleanText, selectedLabelColor = CleanBg, containerColor = CleanSurfaceVariant, labelColor = CleanText), border = null) }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
                Text("Color de la Alarma", fontSize = 12.sp, color = CleanTextDim, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.Start))
                Spacer(modifier = Modifier.height(10.dp))
                ColorPickerRow(selectedId = selectedColor, allUnlocked = hasExtraColors, circleSize = 38, onSelect = onColorSelected, onLockedClick = { onGoToShop?.invoke() })
                Spacer(modifier = Modifier.height(20.dp))
                Text("Sonido", fontSize = 12.sp, color = CleanTextDim, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.Start))
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(CleanSurfaceVariant).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (soundName != null) "🎵" else "🔔", fontSize = 18.sp); Spacer(modifier = Modifier.width(12.dp))
                    Text(soundName ?: "Predeterminado", fontSize = 14.sp, color = CleanText, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (soundName != null) { Box(modifier = Modifier.size(24.dp).clickable { onClearSound() }, contentAlignment = Alignment.Center) { Text("✕", color = CleanTextDim, fontSize = 13.sp) } }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(onClick = onPickSound, modifier = Modifier.fillMaxWidth().height(46.dp), colors = ButtonDefaults.buttonColors(containerColor = CleanSurfaceVariant), shape = RoundedCornerShape(12.dp)) { Text("Elegir archivo de audio", color = CleanText, fontSize = 13.5.sp) }
            }
        },
        confirmButton = { Button(onClick = { onConfirm(selectedHour, selectedMinute, alarmLabel.trim().ifBlank { null }) }, colors = ButtonDefaults.buttonColors(containerColor = CleanText, contentColor = CleanBg), shape = RoundedCornerShape(12.dp)) { Text("Guardar Alarma", fontWeight = FontWeight.SemiBold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", color = CleanTextDim) } }
    )
}

@Composable
fun NumberPicker(value: Int, range: IntRange, step: Int = 1, onValueChange: (Int) -> Unit) {
    val items = remember(range, step) { range.filter { it % step == 0 } }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = items.indexOf(value).coerceAtLeast(0))
    val itemHeight = 48.dp; val visibleItems = 3; val boxHeight = itemHeight * visibleItems; val verticalPadding = (boxHeight - itemHeight) / 2
    LaunchedEffect(listState) {
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
            layoutInfo.visibleItemsInfo.minByOrNull { info -> kotlin.math.abs((info.offset + info.size / 2) - viewportCenter) }?.index
        }.collect { centeredIndex ->
            if (centeredIndex != null && centeredIndex in items.indices) { val newValue = items[centeredIndex]; if (newValue != value) onValueChange(newValue) }
        }
    }
    Box(modifier = Modifier.height(boxHeight).width(80.dp), contentAlignment = Alignment.Center) {
        LazyColumn(state = listState, horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = verticalPadding), flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)) {
            items(items) { item ->
                val isSelected = item == value
                Box(modifier = Modifier.height(itemHeight).fillMaxWidth(), contentAlignment = Alignment.Center) { Text(String.format("%02d", item), fontSize = if (isSelected) 32.sp else 20.sp, fontWeight = if (isSelected) FontWeight.Normal else FontWeight.Light, color = if (isSelected) CleanText else CleanTextDim, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
            }
        }
    }
}

@Composable
fun AchievementUnlockedOverlay(info: RewardInfo, onDismiss: () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { try { val resId = context.resources.getIdentifier("achievement_se", "raw", context.packageName); if (resId != 0) { val mediaPlayer = MediaPlayer.create(context, resId); mediaPlayer.start(); mediaPlayer.setOnCompletionListener { it.release() } } } catch (_: Exception) {} }
    var queue by remember { mutableStateOf(info.achievements.toList()) }
    val current = queue.firstOrNull()
    if (current == null) { LaunchedEffect(Unit) { onDismiss() }; return }
    Dialog(onDismissRequest = { }) {
        Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(CleanSurface).border(1.dp, CleanSurfaceVariant, RoundedCornerShape(22.dp)).padding(28.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(current.emoji, fontSize = 52.sp)
                Spacer(modifier = Modifier.height(14.dp))
                Text("LOGRO DESBLOQUEADO", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = CleanTextDim, letterSpacing = 1.6.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Text(current.title, fontSize = 21.sp, fontWeight = FontWeight.SemiBold, color = CleanText, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(20.dp))
                Text("+1 NIVEL", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = CleanText)
                Spacer(modifier = Modifier.height(6.dp))
                Text("+${current.rewardPoints} ${tr("PUNTOS")}", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = CleanTextDim)
                Spacer(modifier = Modifier.height(26.dp))
                Button(onClick = { if (queue.size > 1) { queue = queue.drop(1) } else { onDismiss() } }, modifier = Modifier.fillMaxWidth().height(50.dp), colors = ButtonDefaults.buttonColors(containerColor = CleanText, contentColor = CleanBg), shape = RoundedCornerShape(14.dp)) { Text(if (queue.size > 1) "Siguiente" else "Continuar", fontWeight = FontWeight.SemiBold, fontSize = 15.sp) }
            }
        }
    }
}

fun scheduleAlarm(context: Context, alarm: AlarmItem) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val types = if (alarm.challengeTypes.isNotEmpty()) alarm.challengeTypes else listOf("MATH")
    val intent = Intent(context, AlarmReceiver::class.java).apply {
        putStringArrayListExtra("CHALLENGE_TYPES", ArrayList(types))
        putExtra("CHALLENGE_TYPE", types.firstOrNull() ?: "MATH"); putExtra("DIFFICULTY", alarm.difficulty)
        putExtra("ROUNDS", alarm.rounds); putExtra("XP_BOOST", alarm.xpBoost)
        putExtra("SOUND_URI", alarm.soundUri); putExtra("SOUND_NAME", alarm.soundName); putExtra("ALARM_LABEL", alarm.label)
    }
    val pendingIntent = PendingIntent.getBroadcast(context, alarm.id.toInt(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    val calendar = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, alarm.hour); set(Calendar.MINUTE, alarm.minute)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        if (before(Calendar.getInstance())) add(Calendar.DAY_OF_YEAR, 1)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
        try { context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply { data = Uri.parse("package:${context.packageName}"); addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }) } catch (_: Exception) {}
        try { alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent) } catch (_: Exception) {}
        return
    }
    try { alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(calendar.timeInMillis, pendingIntent), pendingIntent) } catch (e: SecurityException) { e.printStackTrace(); try { alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent) } catch (_: Exception) {} }
}

fun cancelAlarm(context: Context, alarm: AlarmItem) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val intent = Intent(context, AlarmReceiver::class.java)
    val pendingIntent = PendingIntent.getBroadcast(context, alarm.id.toInt(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    alarmManager.cancel(pendingIntent)
}

data class ShopItem(val id: String, val title: String, val description: String, val price: Int, val emoji: String)

private enum class ShopCategory(val title: String, val emoji: String) {
    ALL("Todo", "✨"),
    UPGRADES("Mejoras", "⚡"),
    AVATARS("Avatares", "🖼️"),
    THEMES("Temas", "🎨")
}

@Composable
private fun ShopSectionBanner(title: String, emoji: String, countText: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, fontSize = 16.sp)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title.uppercase(),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = CleanTextDim,
                letterSpacing = 1.4.sp
            )
        }
        Text(
            text = countText,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = CleanTextDim
        )
    }
}

@Composable
private fun ShopAdCard(isLoadingAd: Boolean, onWatchRewardedAd: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        CleanSurface,
                        WakeBlue.copy(alpha = 0.16f),
                        CleanSurface
                    )
                )
            )
            .border(1.dp, WakeBlue.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .padding(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(WakeBlue.copy(alpha = 0.18f))
                    .border(1.dp, WakeBlue.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("🎁", fontSize = 24.sp)
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Anuncio de recompensa",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = CleanText
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Mira un vídeo corto y suma monedas extra.",
                    fontSize = 12.sp,
                    color = CleanTextDim,
                    lineHeight = 16.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onWatchRewardedAd,
                    enabled = !isLoadingAd,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WakeBlue,
                        contentColor = Color.White,
                        disabledContainerColor = CleanSurfaceVariant,
                        disabledContentColor = CleanTextDim
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    modifier = Modifier.height(38.dp)
                ) {
                    Text(
                        text = if (isLoadingAd) "Cargando anuncio..." else "▶  Ver anuncio",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ShopUpgradeCard(
    item: ShopItem,
    isOwned: Boolean,
    points: Int,
    onBuyItem: (ShopItem) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CleanSurface)
            .border(
                1.dp,
                if (isOwned) WakeBlue.copy(alpha = 0.4f) else CleanSurfaceVariant,
                RoundedCornerShape(18.dp)
            )
            .padding(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(CleanSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(item.emoji, fontSize = 24.sp)
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.title, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = CleanText)
                Spacer(modifier = Modifier.height(2.dp))
                Text(item.description, fontSize = 12.sp, color = CleanTextDim, lineHeight = 16.sp)
            }
            Spacer(modifier = Modifier.width(10.dp))
            if (isOwned) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(WakeBlue.copy(alpha = 0.16f))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("✓ Activo", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = WakeBlue)
                }
            } else {
                Button(
                    onClick = { onBuyItem(item) },
                    enabled = points >= item.price,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CleanText,
                        contentColor = CleanBg,
                        disabledContainerColor = CleanSurfaceVariant,
                        disabledContentColor = CleanTextDim
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text("${item.price} 🪙", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ShopAvatarCard(
    avatar: ProfileItem,
    unlocked: Boolean,
    isEquipped: Boolean,
    points: Int,
    onBuyAvatar: (ProfileItem) -> Unit,
    onEquipAvatar: (String) -> Unit
) {
    val context = LocalContext.current
    val price = (avatar.requirement as? UnlockRequirement.Purchase)?.price ?: 0
    val resName = if (avatar.id == "avatar_0") "avatar0" else "avatar${avatar.id.removePrefix("avatar_")}"
    val resId = remember(resName) { context.resources.getIdentifier(resName, "drawable", context.packageName) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CleanSurface)
            .border(
                1.dp,
                if (isEquipped) WakeBlue else CleanSurfaceVariant,
                RoundedCornerShape(18.dp)
            )
            .padding(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(CleanSurfaceVariant)
                    .border(
                        1.5.dp,
                        if (isEquipped) WakeBlue else avatar.primaryColor.copy(alpha = 0.5f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (resId != 0) {
                    Image(
                        painter = painterResource(id = resId),
                        contentDescription = avatar.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(avatar.previewEmoji, fontSize = 24.sp)
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(avatar.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = CleanText)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = when {
                        isEquipped -> "Equipado en tu perfil"
                        unlocked -> "Listo para equipar"
                        avatar.requirement is UnlockRequirement.Free -> "Incluido"
                        else -> "Avatar de colección"
                    },
                    fontSize = 12.sp,
                    color = CleanTextDim
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            when {
                isEquipped -> {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(WakeBlue.copy(alpha = 0.16f))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("✓ Equipado", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = WakeBlue)
                    }
                }
                unlocked -> {
                    Button(
                        onClick = { onEquipAvatar(avatar.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = WakeBlue, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text("Equipar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                else -> {
                    Button(
                        onClick = { onBuyAvatar(avatar) },
                        enabled = points >= price,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CleanText,
                            contentColor = CleanBg,
                            disabledContainerColor = CleanSurfaceVariant,
                            disabledContentColor = CleanTextDim
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text("$price 🪙", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopThemeCard(
    theme: AppTheme,
    unlocked: Boolean,
    isActive: Boolean,
    points: Int,
    onApplyTheme: (AppTheme) -> Unit,
    onBuyTheme: (AppTheme) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CleanSurface)
            .border(
                1.dp,
                if (isActive) theme.primary else CleanSurfaceVariant,
                RoundedCornerShape(18.dp)
            )
            .padding(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(theme.primary, theme.primary.copy(alpha = 0.45f))
                        )
                    )
                    .border(1.5.dp, CleanText.copy(alpha = 0.2f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(theme.emoji, fontSize = 18.sp)
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(theme.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = CleanText)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = when {
                        isActive -> "Tema aplicado ahora mismo"
                        unlocked -> "Desbloqueado"
                        else -> "Estilo visual de acento"
                    },
                    fontSize = 12.sp,
                    color = CleanTextDim
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            when {
                isActive -> {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(theme.primary.copy(alpha = 0.2f))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("✓ Activo", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (theme.primary == CleanText) WakeBlue else theme.primary)
                    }
                }
                unlocked -> {
                    Button(
                        onClick = { onApplyTheme(theme) },
                        colors = ButtonDefaults.buttonColors(containerColor = WakeBlue, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text("Aplicar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                else -> {
                    Button(
                        onClick = { onBuyTheme(theme) },
                        enabled = points >= theme.price,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CleanText,
                            contentColor = CleanBg,
                            disabledContainerColor = CleanSurfaceVariant,
                            disabledContentColor = CleanTextDim
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text("${theme.price} 🪙", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ShopSection(
    points: Int,
    ownedItemIds: Set<String>,
    profileManager: ProfileManager,
    themeManager: ThemeManager,
    equippedAvatarId: String,
    isLoadingAd: Boolean,
    onWatchRewardedAd: () -> Unit,
    onBuyItem: (ShopItem) -> Unit,
    onBuyAvatar: (ProfileItem) -> Unit,
    onEquipAvatar: (String) -> Unit,
    onBuyTheme: (AppTheme) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(ShopCategory.ALL) }

    val shopItems = remember {
        listOf(
            ShopItem("infinite_alarms", "Alarmas Infinitas", "Crea todas las alarmas que quieras sin límite de 4.", 500, "⏰"),
            ShopItem("extra_rounds", "Rondas Extra", "Amplía el límite de rondas por alarma hasta 10.", 400, "🔁"),
            ShopItem("extra_colors", "Colores Desbloqueados", "Desbloquea toda la paleta de colores de alarma.", 300, "🎨")
        )
    }

    val totalCatalogItems = shopItems.size + ProfileCatalog.avatars.size + ThemeCatalog.all.size
    val unlockedCatalogItems = shopItems.count { it.id in ownedItemIds } +
            ProfileCatalog.avatars.count { profileManager.isUnlocked(it.id) } +
            ThemeCatalog.all.count { themeManager.isUnlocked(it.id) }
    val collectionFraction = if (totalCatalogItems > 0) {
        (unlockedCatalogItems.toFloat() / totalCatalogItems).coerceIn(0f, 1f)
    } else 0f

    val activeThemeId = themeManager.getActive().id

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 20.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "shop_header") {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tienda",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = OnBgText,
                        letterSpacing = (-0.5).sp
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(CleanSurface)
                            .border(1.dp, CleanSurfaceVariant, RoundedCornerShape(50))
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "🪙  $points",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = CleanText
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(CleanSurface.copy(alpha = 0.88f))
                        .border(1.dp, CleanSurfaceVariant, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Colección desbloqueada",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = CleanTextDim
                            )
                            Text(
                                text = "$unlockedCatalogItems / $totalCatalogItems",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = CleanText
                            )
                        }
                        Spacer(modifier = Modifier.height(7.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(CleanSurfaceVariant)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(collectionFraction)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(WakeBlue)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(ShopCategory.entries, key = { it.name }) { cat ->
                        val selected = selectedCategory == cat
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) CleanText else CleanSurface)
                                .border(
                                    1.dp,
                                    if (selected) CleanText else CleanSurfaceVariant,
                                    RoundedCornerShape(50)
                                )
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "${cat.emoji} ${cat.title}",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) CleanBg else CleanText
                            )
                        }
                    }
                }
            }
        }

        if (selectedCategory == ShopCategory.ALL || selectedCategory == ShopCategory.UPGRADES) {
            item(key = "upgrades_banner") {
                ShopSectionBanner(
                    title = "Mejoras",
                    emoji = "⚡",
                    countText = "${shopItems.count { it.id in ownedItemIds }}/${shopItems.size}"
                )
            }
            item(key = "daily_ad_card") {
                ShopAdCard(isLoadingAd = isLoadingAd, onWatchRewardedAd = onWatchRewardedAd)
            }
            items(shopItems, key = { "upgrade_${it.id}" }) { item ->
                ShopUpgradeCard(
                    item = item,
                    isOwned = item.id in ownedItemIds,
                    points = points,
                    onBuyItem = onBuyItem
                )
            }
        }

        if (selectedCategory == ShopCategory.ALL || selectedCategory == ShopCategory.AVATARS) {
            item(key = "avatars_banner") {
                ShopSectionBanner(
                    title = "Avatares",
                    emoji = "🖼️",
                    countText = "${ProfileCatalog.avatars.count { profileManager.isUnlocked(it.id) }}/${ProfileCatalog.avatars.size}"
                )
            }
            items(ProfileCatalog.avatars, key = { "avatar_${it.id}" }) { avatar ->
                ShopAvatarCard(
                    avatar = avatar,
                    unlocked = profileManager.isUnlocked(avatar.id),
                    isEquipped = equippedAvatarId == avatar.id,
                    points = points,
                    onBuyAvatar = onBuyAvatar,
                    onEquipAvatar = onEquipAvatar
                )
            }
        }

        if (selectedCategory == ShopCategory.ALL || selectedCategory == ShopCategory.THEMES) {
            item(key = "themes_banner") {
                ShopSectionBanner(
                    title = "Temas",
                    emoji = "🎨",
                    countText = "${ThemeCatalog.all.count { themeManager.isUnlocked(it.id) }}/${ThemeCatalog.all.size}"
                )
            }
            items(ThemeCatalog.all, key = { "theme_${it.id}" }) { theme ->
                ShopThemeCard(
                    theme = theme,
                    unlocked = themeManager.isUnlocked(theme.id),
                    isActive = activeThemeId == theme.id,
                    points = points,
                    onApplyTheme = { chosen ->
                        themeManager.setActive(chosen.id)
                        AppPalette.applyTheme(chosen)
                    },
                    onBuyTheme = onBuyTheme
                )
            }
        }
    }
}