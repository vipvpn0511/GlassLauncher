package com.mobileali.glasslauncher

import android.content.Intent
import android.content.pm.ResolveInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.asImageBitmap
import android.graphics.drawable.Drawable
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.ui.text.input.TextFieldValue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class LaunchApp(val label: String, val packageName: String, val icon: Drawable)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.rgb(5, 8, 22)
        window.decorView.systemUiVisibility = android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        val pm = packageManager
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val launchApps = pm.queryIntentActivities(query, 0)
            .map { LaunchApp(it.loadLabel(pm).toString(), it.activityInfo.packageName, it.loadIcon(pm)) }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase(Locale.getDefault()) }
        setContent { GlassHome(launchApps) { app ->
            val intent = pm.getLaunchIntentForPackage(app.packageName)
            if (intent != null) startActivity(intent)
        } }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GlassHome(apps: List<LaunchApp>, launch: (LaunchApp) -> Unit) {
    var selected by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf(TextFieldValue("")) }
    var showAll by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var glass by remember { mutableFloatStateOf(0.16f) }
    val filtered = remember(apps, query.text) {
        apps.filter { it.label.contains(query.text, ignoreCase = true) }
    }
    val current = filtered.getOrNull(selected.coerceIn(0, (filtered.size - 1).coerceAtLeast(0)))
    val context = LocalContext.current
    val time = remember { SimpleDateFormat("HH:mm", Locale("fa", "IR")) }
    val date = remember { SimpleDateFormat("EEEE d MMMM", Locale("fa", "IR")) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) { now = System.currentTimeMillis(); kotlinx.coroutines.delay(30_000) }
    }
    val scale by animateFloatAsState(if (showAll) 0.96f else 1f, tween(280, easing = FastOutSlowInEasing), label = "orbScale")

    BoxWithConstraints(Modifier.fillMaxSize().background(
        Brush.linearGradient(listOf(Color(0xFF050816), Color(0xFF101A3A), Color(0xFF080D25)))
    )) {
        Box(Modifier.fillMaxSize().background(
            Brush.radialGradient(listOf(Color(0x5530DCE8), Color.Transparent))
        ))
        Box(Modifier.fillMaxSize().background(
            Brush.radialGradient(listOf(Color(0x557E55E8), Color.Transparent))
        ))
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                IconButton(onClick = { showSettings = true }) { Icon(Icons.Default.Settings, "تنظیمات", tint = Color.White.copy(.8f)) }
            }
            Text(time.format(Date(now)), color = Color.White, fontSize = 54.sp, fontWeight = FontWeight.SemiBold)
            Text(date.format(Date(now)), color = Color.White.copy(.68f), fontSize = 14.sp)
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.sizeIn(maxWidth = maxWidth * .82f, maxHeight = maxWidth * .82f)
                    .aspectRatio(1f).scale(scale)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Color.White.copy(.25f), Color(0x2238D8E8), Color(0x223D2B80), Color(0x181A3158))))
                    .border(1.3.dp, Brush.linearGradient(listOf(Color.White.copy(.82f), Color(0x6686EFFF), Color.White.copy(.2f))), CircleShape)
                    .pointerInput(filtered.size) {
                        detectHorizontalDragGestures { _, drag ->
                            if (kotlin.math.abs(drag) > 18 && filtered.isNotEmpty()) selected = (selected + if (drag < 0) 1 else -1).coerceIn(0, filtered.lastIndex)
                        }
                    }
                    .clickable { current?.let(launch) },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    if (current != null) {
                        AppIcon(current.icon, Modifier.size(72.dp))
                        Spacer(Modifier.height(12.dp))
                        Text(current.label, color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 1)
                        Text("برای اجرا لمس کنید", color = Color.White.copy(.55f), fontSize = 11.sp)
                    } else {
                        Icon(Icons.Default.Apps, null, tint = Color.White, modifier = Modifier.size(64.dp))
                        Text("برنامه‌ای پیدا نشد", color = Color.White)
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            LazyRow(
                Modifier.fillMaxWidth().padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(apps.take(4)) { app ->
                    Surface(
                        color = Color.White.copy(glass),
                        shape = RoundedCornerShape(28.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(.35f)),
                        modifier = Modifier.width(72.dp).height(58.dp).clickable { launch(app) }
                    ) {
                        Box(contentAlignment = Alignment.Center) { AppIcon(app.icon, Modifier.size(29.dp)) }
                    }
                }
            }
            OutlinedTextField(
                value = query, onValueChange = { query = it; selected = 0 },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("جستجوی برنامه…", color = Color.White.copy(.48f)) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = Color.White.copy(.7f)) },
                singleLine = true,
                shape = RoundedCornerShape(30.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                    focusedBorderColor = Color.White.copy(.6f), unfocusedBorderColor = Color.White.copy(.28f),
                    cursorColor = Color(0xFF70EAF0), focusedContainerColor = Color.White.copy(glass),
                    unfocusedContainerColor = Color.White.copy(glass)
                )
            )
            TextButton(onClick = { showAll = true }) { Text("همه برنامه‌ها  ·  ${apps.size}", color = Color.White.copy(.72f)) }
        }
        if (showAll) {
            Surface(Modifier.fillMaxSize(), color = Color(0xEE080E24)) {
                Column(Modifier.fillMaxSize().statusBarsPadding().padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("برنامه‌ها", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { showAll = false }) { Text("بازگشت") }
                    }
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it; selected = 0 },
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 18.dp),
                        placeholder = { Text("نام برنامه را جستجو کنید", color = Color.White.copy(.48f)) },
                        leadingIcon = { Icon(Icons.Default.Search, null, tint = Color.White.copy(.7f)) },
                        singleLine = true,
                        shape = RoundedCornerShape(26.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                            focusedBorderColor = Color.White.copy(.6f), unfocusedBorderColor = Color.White.copy(.24f),
                            cursorColor = Color(0xFF70EAF0),
                            focusedContainerColor = Color.White.copy(glass),
                            unfocusedContainerColor = Color.White.copy(glass)
                        )
                    )
                    if (filtered.isEmpty()) {
                        Box(Modifier.fillMaxWidth().padding(top = 36.dp), contentAlignment = Alignment.Center) {
                            Text("برنامه‌ای پیدا نشد", color = Color.White.copy(.65f))
                        }
                    }
                    LazyVerticalGrid(columns = GridCells.Adaptive(76.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        gridItems(filtered) { app ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { launch(app); showAll = false }.padding(6.dp)) {
                                AppIcon(app.icon, Modifier.size(42.dp))
                                Text(app.label, color = Color.White, fontSize = 11.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
        if (showSettings) {
            AlertDialog(
                onDismissRequest = { showSettings = false },
                title = { Text("تنظیمات لانچر") },
                text = { Column {
                    Text("غلظت شیشه")
                    Slider(value = glass, onValueChange = { glass = it }, valueRange = .05f.. .38f)
                    Text("نسخه پایه؛ تنظیمات بیشتر در مرحله بعد اضافه می‌شود.")
                } },
                confirmButton = { TextButton(onClick = { showSettings = false }) { Text("بستن") } }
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
