package com.german.wakeapp

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.Image

private enum class ProfileMetricIcon {
    AVATAR, UPGRADE, THEME, CALENDAR
}

@Composable
private fun BackArrowIcon(tint: Color = CleanText) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val stroke = 2.1.dp.toPx()
        val midY = size.height / 2f
        val leftX = size.width * 0.22f
        val rightX = size.width * 0.78f
        val headOffset = size.width * 0.24f

        drawLine(
            color = tint,
            start = Offset(leftX, midY),
            end = Offset(rightX, midY),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        val headPath = Path().apply {
            moveTo(leftX + headOffset, midY - headOffset)
            lineTo(leftX, midY)
            lineTo(leftX + headOffset, midY + headOffset)
        }
        drawPath(
            path = headPath,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun EditPencilIcon(tint: Color = CleanText) {
    Canvas(modifier = Modifier.size(15.dp)) {
        val stroke = 1.8.dp.toPx()
        val body = Path().apply {
            moveTo(size.width * 0.22f, size.height * 0.78f)
            lineTo(size.width * 0.28f, size.height * 0.52f)
            lineTo(size.width * 0.68f, size.height * 0.14f)
            lineTo(size.width * 0.84f, size.height * 0.30f)
            lineTo(size.width * 0.44f, size.height * 0.70f)
            close()
        }
        drawPath(
            path = body,
            color = tint,
            style = Stroke(width = stroke, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun ProfileCustomIcon(type: ProfileMetricIcon, tint: Color = CleanText) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val s = 1.8.dp.toPx()
        when (type) {
            ProfileMetricIcon.AVATAR -> {
                drawCircle(
                    color = tint,
                    radius = size.minDimension * 0.20f,
                    center = Offset(size.width * 0.5f, size.height * 0.33f),
                    style = Stroke(width = s)
                )
                val shoulders = Path().apply {
                    moveTo(size.width * 0.18f, size.height * 0.84f)
                    quadraticTo(
                        size.width * 0.5f,
                        size.height * 0.54f,
                        size.width * 0.82f,
                        size.height * 0.84f
                    )
                }
                drawPath(
                    path = shoulders,
                    color = tint,
                    style = Stroke(width = s, cap = StrokeCap.Round)
                )
            }
            ProfileMetricIcon.UPGRADE -> {
                val bolt = Path().apply {
                    moveTo(size.width * 0.58f, size.height * 0.12f)
                    lineTo(size.width * 0.24f, size.height * 0.56f)
                    lineTo(size.width * 0.50f, size.height * 0.56f)
                    lineTo(size.width * 0.42f, size.height * 0.88f)
                    lineTo(size.width * 0.76f, size.height * 0.44f)
                    lineTo(size.width * 0.50f, size.height * 0.44f)
                    close()
                }
                drawPath(
                    path = bolt,
                    color = tint,
                    style = Stroke(width = s, join = StrokeJoin.Round)
                )
            }
            ProfileMetricIcon.THEME -> {
                drawCircle(
                    color = tint,
                    radius = size.minDimension * 0.38f,
                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                    style = Stroke(width = s)
                )
                drawCircle(
                    color = tint,
                    radius = size.minDimension * 0.08f,
                    center = Offset(size.width * 0.38f, size.height * 0.38f)
                )
                drawCircle(
                    color = tint,
                    radius = size.minDimension * 0.08f,
                    center = Offset(size.width * 0.62f, size.height * 0.38f)
                )
                drawCircle(
                    color = tint,
                    radius = size.minDimension * 0.08f,
                    center = Offset(size.width * 0.38f, size.height * 0.62f)
                )
            }
            ProfileMetricIcon.CALENDAR -> {
                val top = size.height * 0.22f
                val boxSize = Size(size.width * 0.72f, size.height * 0.60f)
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(size.width * 0.14f, top),
                    size = boxSize,
                    cornerRadius = CornerRadius(3.dp.toPx()),
                    style = Stroke(width = s)
                )
                drawLine(
                    color = tint,
                    start = Offset(size.width * 0.14f, top + size.height * 0.20f),
                    end = Offset(size.width * 0.86f, top + size.height * 0.20f),
                    strokeWidth = s
                )
                drawLine(
                    color = tint,
                    start = Offset(size.width * 0.34f, size.height * 0.12f),
                    end = Offset(size.width * 0.34f, top + size.height * 0.04f),
                    strokeWidth = s,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(size.width * 0.66f, size.height * 0.12f),
                    end = Offset(size.width * 0.66f, top + size.height * 0.04f),
                    strokeWidth = s,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
fun ProfileScreen(
    profileManager: ProfileManager,
    streakManager: StreakManager,
    ownedShopItems: Set<String>,
    themeManager: ThemeManager,
    equippedAvatarId: String,
    points: Int,
    level: Int,
    streak: Int,
    onClose: () -> Unit,
    onEquipAvatar: (String) -> Unit,
    onOpenShop: () -> Unit
) {
    var showAvatarSelector by remember { mutableStateOf(false) }
    var showCalendar by remember { mutableStateOf(false) }
    var editingName by remember { mutableStateOf(false) }

    var displayName by remember { mutableStateOf(profileManager.getName().ifBlank { "WakeApp User" }) }

    val equippedAvatar = ProfileCatalog.byId(equippedAvatarId) ?: ProfileCatalog.byId("avatar_0")
    val activeTheme = themeManager.getActive()
    val unlockedAvatarsCount = ProfileCatalog.avatars.count { profileManager.isUnlocked(it.id) }
    val ownedUpgradesCount = ownedShopItems.size
    val unlockedThemesCount = ThemeCatalog.all.count { themeManager.isUnlocked(it.id) }

    androidx.activity.compose.BackHandler(enabled = true) { onClose() }

    OnboardingDarkBlueBackground {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 16.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "profile_top_bar") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(CleanSurface)
                            .border(1.dp, CleanSurfaceVariant, CircleShape)
                            .clickable { onClose() },
                        contentAlignment = Alignment.Center
                    ) {
                        BackArrowIcon(tint = CleanText)
                    }
                    Text("Perfil", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = CleanText)
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(CleanSurface)
                            .border(1.dp, CleanSurfaceVariant, CircleShape)
                            .clickable { editingName = true },
                        contentAlignment = Alignment.Center
                    ) {
                        EditPencilIcon(tint = CleanText)
                    }
                }
            }

            item(key = "profile_identity_card") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(CleanSurface)
                        .border(1.dp, CleanSurfaceVariant, RoundedCornerShape(24.dp))
                        .padding(24.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            AnonymousAvatar(
                                size = 98,
                                equippedAvatarId = equippedAvatarId,
                                modifier = Modifier.border(2.dp, WakeBlue.copy(alpha = 0.7f), CircleShape),
                                onClick = { showAvatarSelector = true }
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(WakeBlue)
                                    .border(2.dp, CleanSurface, RoundedCornerShape(50))
                                    .padding(horizontal = 9.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "Nv.$level",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = displayName,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold,
                            color = CleanText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(CleanSurfaceVariant)
                                    .clickable { showAvatarSelector = true }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ProfileCustomIcon(type = ProfileMetricIcon.AVATAR, tint = CleanText)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = equippedAvatar?.name ?: "Por defecto",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = CleanText
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(CleanSurfaceVariant)
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = "$points monedas",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CleanText
                                )
                            }
                        }
                    }
                }
            }

            item(key = "profile_collection_summary") {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Text(
                        text = "ESTADO DE COLECCIÓN",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = CleanTextDim,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(CleanSurface)
                            .border(1.dp, CleanSurfaceVariant, RoundedCornerShape(20.dp))
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            ProfileWardrobeLine(
                                iconType = ProfileMetricIcon.AVATAR,
                                title = "Avatares desbloqueados",
                                value = "$unlockedAvatarsCount / ${ProfileCatalog.avatars.size}"
                            )
                            HorizontalDivider(color = CleanSurfaceVariant.copy(alpha = 0.55f))
                            ProfileWardrobeLine(
                                iconType = ProfileMetricIcon.UPGRADE,
                                title = "Mejoras activas",
                                value = "$ownedUpgradesCount / 3"
                            )
                            HorizontalDivider(color = CleanSurfaceVariant.copy(alpha = 0.55f))
                            ProfileWardrobeLine(
                                iconType = ProfileMetricIcon.THEME,
                                title = "Tema actual",
                                value = "${activeTheme.name} ($unlockedThemesCount/${ThemeCatalog.all.size})"
                            )
                        }
                    }
                }
            }

            item(key = "profile_actions") {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { showCalendar = true },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CleanSurface, contentColor = CleanText),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ProfileCustomIcon(type = ProfileMetricIcon.CALENDAR, tint = CleanText)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Calendario de despertares", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }
                    }

                    Button(
                        onClick = onOpenShop,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = WakeBlue, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Ir a la Tienda", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }
    }

    if (showAvatarSelector) {
        ProfileAvatarSelectorDialog(
            profileManager = profileManager,
            equippedAvatarId = equippedAvatarId,
            onEquipAvatar = onEquipAvatar,
            onOpenShop = {
                showAvatarSelector = false
                onOpenShop()
            },
            onDismiss = { showAvatarSelector = false }
        )
    }

    if (editingName) {
        var draftName by remember { mutableStateOf(profileManager.getName()) }
        AlertDialog(
            onDismissRequest = { editingName = false },
            containerColor = CleanSurface,
            title = { Text("Nombre de perfil", color = CleanText, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { if (it.length <= 18) draftName = it },
                    placeholder = { Text("WakeApp User", color = CleanTextDim) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = WakeBlue,
                        unfocusedBorderColor = CleanSurfaceVariant,
                        focusedTextColor = CleanText,
                        unfocusedTextColor = CleanText,
                        cursorColor = WakeBlue
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleanName = draftName.trim()
                        profileManager.setName(cleanName)
                        displayName = cleanName.ifBlank { "WakeApp User" }
                        editingName = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WakeBlue, contentColor = Color.White)
                ) {
                    Text("Guardar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingName = false }) {
                    Text("Cancelar", color = CleanTextDim)
                }
            }
        )
    }

    if (showCalendar) {
        StreakCalendarDialog(streak = streak, onDismiss = { showCalendar = false })
    }
}

@Composable
private fun ProfileWardrobeLine(iconType: ProfileMetricIcon, title: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(CleanSurfaceVariant.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                ProfileCustomIcon(type = iconType, tint = CleanText)
            }
            Spacer(modifier = Modifier.width(11.dp))
            Text(title, fontSize = 13.5.sp, color = CleanTextDim)
        }
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = CleanText)
    }
}

@Composable
private fun ProfileAvatarSelectorDialog(
    profileManager: ProfileManager,
    equippedAvatarId: String,
    onEquipAvatar: (String) -> Unit,
    onOpenShop: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val avatars = ProfileCatalog.avatars

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = CleanSurface),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Avatares", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = CleanText)
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(CleanSurfaceVariant)
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("✕", color = CleanTextDim, fontSize = 14.sp)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                LazyColumn(
                    modifier = Modifier.heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(avatars, key = { it.id }) { avatar ->
                        val unlocked = profileManager.isUnlocked(avatar.id)
                        val equipped = avatar.id == equippedAvatarId
                        val resName = if (avatar.renderKey.startsWith("drawable:")) {
                            avatar.renderKey.removePrefix("drawable:")
                        } else {
                            "avatar0"
                        }
                        val resId = remember(resName) {
                            context.resources.getIdentifier(resName, "drawable", context.packageName)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (equipped) WakeBlue.copy(alpha = 0.14f)
                                    else CleanSurfaceVariant.copy(alpha = 0.55f)
                                )
                                .border(
                                    1.dp,
                                    if (equipped) WakeBlue.copy(alpha = 0.55f) else Color.Transparent,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable(enabled = unlocked) {
                                    onEquipAvatar(avatar.id)
                                    onDismiss()
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(listOf(avatar.primaryColor, avatar.secondaryColor))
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
                                    ProfileCustomIcon(type = ProfileMetricIcon.AVATAR, tint = Color.White)
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = avatar.name,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (unlocked) CleanText else CleanTextDim,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (unlocked) "Disponible" else "Bloqueado en Tienda",
                                    fontSize = 11.5.sp,
                                    color = CleanTextDim
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            if (equipped) {
                                Text("✓", color = WakeBlue, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            } else if (!unlocked) {
                                Text("🔒", fontSize = 14.sp)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                TextButton(
                    onClick = onOpenShop,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Ver más avatares en la Tienda", color = WakeBlue, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}