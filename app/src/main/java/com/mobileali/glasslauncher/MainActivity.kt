package com.mobileali.glasslauncher

import android.content.Intent
import android.content.IntentFilter
import android.content.BroadcastReceiver
import android.provider.Settings
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class LaunchApp(val label: String, val packageName: String, val icon: Drawable)

private val Ink = Color(0xFF202A3A)
private val MutedInk = Color(0xFF778397)
private val Silver = Color(0xFFB8C2D0)
private val GlassWhite = Color(0xBFFFFFFF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.rgb(239, 243, 248)
        window.decorView.systemUiVisibility =
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
            android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
            android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        val pm = packageManager
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val launchApps = pm.queryIntentActivities(query, 0)
            .map { LaunchApp(it.loadLabel(pm).toString(), it.activityInfo.packageName, it.loadIcon(pm)) }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase(Locale.getDefault()) }

        setContent {
            MaterialTheme {
                GlassHome(launchApps) { app ->
                    pm.getLaunchIntentForPackage(app.packageName)?.let(::startActivity)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GlassHome(apps: List<LaunchApp>, launch: (LaunchApp) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("glass_launcher", android.content.Context.MODE_PRIVATE) }
    var selected by remember { mutableIntStateOf(0) }
    var battery by remember { mutableIntStateOf(100) }
    DisposableEffect(context) {
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: android.content.Context?, intent: Intent?) {
                val level = intent?.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1) ?: -1
                val scale = intent?.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, -1) ?: -1
                if (level >= 0 && scale > 0) battery = (level * 100) / scale
            }
        }
        context.registerReceiver(receiver, filter)
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }
    var query by remember { mutableStateOf(TextFieldValue("")) }
    var showAll by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    val music = MusicSessionBridge.snapshot
    var glass by remember { mutableFloatStateOf(prefs.getFloat("glass_alpha", 0.52f)) }
    val filtered = remember(apps, query.text) {
        apps.filter { it.label.contains(query.text, ignoreCase = true) }
    }
    val current = filtered.getOrNull(selected.coerceIn(0, (filtered.size - 1).coerceAtLeast(0)))
    val time = remember { SimpleDateFormat("HH:mm", Locale("fa", "IR")) }
    val date = remember { SimpleDateFormat("EEEE d MMMM", Locale("fa", "IR")) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            kotlinx.coroutines.delay(30_000)
        }
    }
    val scale by animateFloatAsState(
        targetValue = if (showAll) 0.97f else 1f,
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "orbScale"
    )

    BoxWithConstraints(
        Modifier.fillMaxSize().background(
            Brush.linearGradient(listOf(Color(0xFFF7F9FC), Color(0xFFE9EEF5), Color(0xFFF4F6FA)))
        )
    ) {
        val orbSize = maxWidth * .72f
        Box(
            Modifier.size(maxWidth * 1.15f).align(Alignment.TopCenter).offset(y = (-maxWidth * .42f))
                .background(Brush.radialGradient(listOf(Color(0x55FFFFFF), Color.Transparent)))
        )
        Box(
            Modifier.size(maxWidth * .9f).align(Alignment.BottomEnd).offset(x = maxWidth * .35f, y = maxWidth * .2f)
                .background(Brush.radialGradient(listOf(Color(0x337F9AB8), Color.Transparent)))
        )

        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("GLASS", color = MutedInk.copy(.75f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 3.sp)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { showSettings = true }, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Default.Settings, contentDescription = "تنظیمات", tint = MutedInk, modifier = Modifier.size(19.dp))
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(time.format(Date(now)), color = Ink, fontSize = 58.sp, fontWeight = FontWeight.Light, letterSpacing = (-2).sp)
            Text(date.format(Date(now)), color = MutedInk, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(.58f))
                    .border(1.dp, Color.White, RoundedCornerShape(18.dp))
                    .padding(horizontal = 11.dp, vertical = 5.dp)
            ) {
                Text("باتری", color = MutedInk, fontSize = 10.sp)
                Spacer(Modifier.width(6.dp))
                Text("$battery٪", color = Ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.weight(1f))

            Box(
                Modifier.size(orbSize)
                    .aspectRatio(1f).scale(scale).clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Color.White.copy(.96f), Color(0xDDE7EDF5), Color(0x99D7E0EA), Color(0x66FFFFFF))
                        )
                    )
                    .border(
                        1.5.dp,
                        Brush.linearGradient(listOf(Color.White, Color(0xFFB9C5D3), Color.White.copy(.75f))),
                        CircleShape
                    )
                    .pointerInput(filtered.size) {
                        detectHorizontalDragGestures { _, drag ->
                            if (kotlin.math.abs(drag) > 18 && filtered.isNotEmpty()) {
                                selected = (selected + if (drag < 0) 1 else -1).coerceIn(0, filtered.lastIndex)
                            }
                        }
                    }
                    .clickable { current?.let(launch) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.fillMaxSize(.88f).clip(CircleShape)
                        .border(1.dp, Color.White.copy(.8f), CircleShape)
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    if (music.available) {
                        if (music.artwork != null) {
                            Image(music.artwork.asImageBitmap(), contentDescription = "کاور آهنگ",
                                modifier = Modifier.size(76.dp).clip(CircleShape).border(1.dp, Color.White, CircleShape))
                        } else {
                            Icon(Icons.Default.MusicNote, null, tint = Ink, modifier = Modifier.size(52.dp))
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(music.title.ifBlank { "در حال پخش" }, color = Ink, fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 1)
                        Text(music.artist, color = MutedInk, fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 1)
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            IconButton(onClick = { MusicSessionBridge.previous() }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Default.SkipPrevious, "قبلی", tint = Ink)
                            }
                            IconButton(onClick = { MusicSessionBridge.toggle() }, modifier = Modifier.size(40.dp)) {
                                Icon(if (music.playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    if (music.playing) "مکث" else "پخش", tint = Ink, modifier = Modifier.size(27.dp))
                            }
                            IconButton(onClick = { MusicSessionBridge.next() }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Default.SkipNext, "بعدی", tint = Ink)
                            }
                        }
                    } else {
                        Icon(Icons.Default.MusicNote, null, tint = MutedInk, modifier = Modifier.size(42.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("Music Orb", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Medium)
                        Text("برای فعال‌سازی کنترل موسیقی لمس کنید", color = MutedInk, fontSize = 10.sp, textAlign = TextAlign.Center)
                        TextButton(onClick = {
                            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }) { Text("فعال‌سازی دسترسی", color = MutedInk, fontSize = 11.sp) }
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            LazyRow(
                Modifier.fillMaxWidth().padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(apps.take(4)) { app ->
                    Surface(
                        color = Color.White.copy(glass),
                        shape = CircleShape,
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(.95f)),
                        shadowElevation = 5.dp,
                        modifier = Modifier.size(54.dp).clickable { launch(app) }
                    ) {
                        Box(contentAlignment = Alignment.Center) { AppIcon(app.icon, Modifier.size(27.dp)) }
                    }
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it; selected = 0 },
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                placeholder = { Text("جستجو", color = MutedInk.copy(.8f), fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = MutedInk, modifier = Modifier.size(19.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Ink, unfocusedTextColor = Ink,
                    focusedBorderColor = Silver, unfocusedBorderColor = Color.White,
                    cursorColor = Ink,
                    focusedContainerColor = GlassWhite.copy(.82f),
                    unfocusedContainerColor = GlassWhite.copy(.72f)
                )
            )
            TextButton(onClick = { showAll = true }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) {
                Text("همه برنامه‌ها  ·  ${apps.size}", color = MutedInk, fontSize = 12.sp)
            }
        }

        if (showAll) {
            Surface(Modifier.fillMaxSize(), color = Color(0xFFF2F5F9)) {
                Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("برنامه‌ها", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { showAll = false }) { Text("بازگشت", color = MutedInk) }
                    }
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it; selected = 0 },
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 16.dp),
                        placeholder = { Text("جستجوی برنامه", color = MutedInk) },
                        leadingIcon = { Icon(Icons.Default.Search, null, tint = MutedInk) },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Ink, unfocusedTextColor = Ink,
                            focusedBorderColor = Silver, unfocusedBorderColor = Color.White,
                            cursorColor = Ink, focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White
                        )
                    )
                    if (filtered.isEmpty()) {
                        Box(Modifier.fillMaxWidth().padding(top = 36.dp), contentAlignment = Alignment.Center) {
                            Text("برنامه‌ای پیدا نشد", color = MutedInk)
                        }
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(76.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        gridItems(filtered) { app ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable { launch(app); showAll = false }.padding(6.dp)
                            ) {
                                AppIcon(app.icon, Modifier.size(42.dp))
                                Text(app.label, color = Ink, fontSize = 11.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        if (showSettings) {
            AlertDialog(
                onDismissRequest = { showSettings = false },
                containerColor = Color(0xFFF7F9FC),
                titleContentColor = Ink,
                textContentColor = MutedInk,
                title = { Text("شخصی‌سازی") },
                text = {
                    Column {
                        Text("شفافیت شیشه")
                        Slider(value = glass, onValueChange = { glass = it; prefs.edit().putFloat("glass_alpha", it).apply() }, valueRange = .25f.. .85f)
                        Text("طراحی خلوت با رنگ روشن و نقره‌ای", fontSize = 12.sp)
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showSettings = false }) { Text("تمام") }
                }
            )
        }
    }
}

@Composable
private fun AppIcon(drawable: Drawable, modifier: Modifier = Modifier) {
    val bitmap = remember(drawable) {
        val bmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, 96, 96)
        drawable.draw(canvas)
        bmp.asImageBitmap()
    }
    Image(bitmap, contentDescription = null, modifier = modifier, contentScale = ContentScale.Fit)
}
