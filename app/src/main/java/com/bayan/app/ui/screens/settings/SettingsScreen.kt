package com.bayan.app.ui.screens.settings

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bayan.app.ui.theme.*

private val CALCULATION_METHODS = listOf(
    2 to "هيئة أمريكا الشمالية الإسلامية",
    3 to "رابطة العالم الإسلامي",
    4 to "أم القرى (مكة المكرمة)",
    5 to "الهيئة المصرية للمساحة والفلك",
    1 to "الجامعة الإسلامية بكراتشي",
)

private val NOTIFICATION_OFFSETS = listOf(
    0  to "عند الأذان",
    5  to "قبل ٥ دقائق",
    10 to "قبل ١٠ دقائق",
    15 to "قبل ١٥ دقيقة",
)

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenQibla: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val reciters by viewModel.reciters.collectAsStateWithLifecycle()
    val recitersLoading by viewModel.recitersLoading.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showPermRationale    by remember { mutableStateOf(false) }
    var showCalcDialog       by remember { mutableStateOf(false) }
    var showReciterDialog    by remember { mutableStateOf(false) }
    var showOffsetDialog     by remember { mutableStateOf(false) }
    var showExactAlarmWarning by remember { mutableStateOf(false) }
    var showClearCacheDialog by remember { mutableStateOf(false) }
    var showDarkModeDialog  by remember { mutableStateOf(false) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setPrayerNotifications(true)
        } else {
            showPermRationale = true
        }
    }
    LaunchedEffect(Unit) { viewModel.loadReciters() }

    fun toggleNotifications(enable: Boolean) {
        if (!enable) { viewModel.setPrayerNotifications(false); return }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.setPrayerNotifications(true)
        }
    }

    // ── Dialogs ───────────────────────────────────────────────────────────
    if (showPermRationale) {
        AlertDialog(
            onDismissRequest = { showPermRationale = false },
            title = { Text("إذن الإشعارات", fontFamily = TajawalFamily, fontWeight = FontWeight.Bold, color = Primary) },
            text  = { Text("يحتاج التطبيق إلى إذن الإشعارات لتذكيرك بمواقيت الصلاة.", fontFamily = TajawalFamily, color = Primary) },
            confirmButton = {
                TextButton(onClick = {
                    showPermRationale = false
                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    })
                }) { Text("فتح الإعدادات", fontFamily = TajawalFamily, color = Accent) }
            },
            dismissButton = {
                TextButton(onClick = { showPermRationale = false }) { Text("إلغاء", fontFamily = TajawalFamily, color = MutedFg) }
            },
            containerColor = CardColor,
        )
    }

    if (showExactAlarmWarning) {
        AlertDialog(
            onDismissRequest = { showExactAlarmWarning = false },
            title = { Text("تنبيهات دقيقة", fontFamily = TajawalFamily, fontWeight = FontWeight.Bold, color = Primary) },
            text  = { Text("قد لا تعمل تنبيهات الصلاة بدقة لأن التطبيق لا يملك إذن التنبيهات الدقيقة. يمكنك تفعيلها من إعدادات النظام.", fontFamily = TajawalFamily, color = Primary) },
            confirmButton = {
                TextButton(onClick = {
                    showExactAlarmWarning = false
                    context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    })
                }) { Text("فتح الإعدادات", fontFamily = TajawalFamily, color = Accent) }
            },
            dismissButton = {
                TextButton(onClick = { showExactAlarmWarning = false }) { Text("إلغاء", fontFamily = TajawalFamily, color = MutedFg) }
            },
            containerColor = CardColor,
        )
    }

    if (showClearCacheDialog) {
        AlertDialog(
            onDismissRequest = { showClearCacheDialog = false },
            title = { Text("مسح ذاكرة التخزين المؤقت", fontFamily = TajawalFamily, fontWeight = FontWeight.Bold, color = Primary) },
            text  = { Text("هل أنت متأكد من مسح ذاكرة التخزين المؤقت؟ سيتم إعادة تحميل البيانات من الإنترنت.", fontFamily = TajawalFamily, color = Primary) },
            confirmButton = {
                TextButton(onClick = {
                    showClearCacheDialog = false
                    viewModel.clearCache()
                }) { Text("مسح", fontFamily = TajawalFamily, color = Destructive) }
            },
            dismissButton = {
                TextButton(onClick = { showClearCacheDialog = false }) { Text("إلغاء", fontFamily = TajawalFamily, color = MutedFg) }
            },
            containerColor = CardColor,
        )
    }

    if (showCalcDialog) {
        AlertDialog(
            onDismissRequest = { showCalcDialog = false },
            title = { Text("طريقة الحساب", fontFamily = TajawalFamily, fontWeight = FontWeight.Bold, color = Primary, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth()) },
            text = {
                Column {
                    CALCULATION_METHODS.forEach { (id, name) ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { viewModel.setCalculationMethod(id); showCalcDialog = false }.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            RadioButton(selected = settings.calculationMethod == id, onClick = { viewModel.setCalculationMethod(id); showCalcDialog = false },
                                colors = RadioButtonDefaults.colors(selectedColor = Accent, unselectedColor = MutedFg))
                            Text(name, fontFamily = TajawalFamily, fontSize = 14.sp, color = if (settings.calculationMethod == id) Primary else MutedFg, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCalcDialog = false }) { Text("إغلاق", fontFamily = TajawalFamily, color = Accent) }
            },
            containerColor = CardColor,
        )
    }

    if (showReciterDialog) {
        AlertDialog(
            onDismissRequest = { showReciterDialog = false },
            title = { Text("القارئ الافتراضي", fontFamily = TajawalFamily, fontWeight = FontWeight.Bold, color = Primary, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth()) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    reciters.forEach { reciter ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { viewModel.setDefaultReciter(reciter.identifier); showReciterDialog = false }.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            RadioButton(selected = settings.defaultReciterId == reciter.identifier, onClick = { viewModel.setDefaultReciter(reciter.identifier); showReciterDialog = false },
                                colors = RadioButtonDefaults.colors(selectedColor = Accent, unselectedColor = MutedFg))
                            Text(reciter.name, fontFamily = TajawalFamily, fontSize = 14.sp, color = if (settings.defaultReciterId == reciter.identifier) Primary else MutedFg, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showReciterDialog = false }) { Text("إغلاق", fontFamily = TajawalFamily, color = Accent) }
            },
            containerColor = CardColor,
        )
    }

    if (showOffsetDialog) {
        AlertDialog(
            onDismissRequest = { showOffsetDialog = false },
            title = { Text("وقت التنبيه", fontFamily = TajawalFamily, fontWeight = FontWeight.Bold, color = Primary, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth()) },
            text = {
                Column {
                    NOTIFICATION_OFFSETS.forEach { (minutes, label) ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { viewModel.setNotificationOffset(minutes); showOffsetDialog = false }.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            RadioButton(selected = settings.notificationOffsetMinutes == minutes, onClick = { viewModel.setNotificationOffset(minutes); showOffsetDialog = false },
                                colors = RadioButtonDefaults.colors(selectedColor = Accent, unselectedColor = MutedFg))
                            Text(label, fontFamily = TajawalFamily, fontSize = 14.sp, color = if (settings.notificationOffsetMinutes == minutes) Primary else MutedFg, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showOffsetDialog = false }) { Text("إغلاق", fontFamily = TajawalFamily, color = Accent) }
            },
            containerColor = CardColor,
        )
    }

    if (showDarkModeDialog) {
        val darkModeOptions = listOf(0 to "تلقائي (حسب النظام)", 1 to "فاتح", 2 to "داكن")
        AlertDialog(
            onDismissRequest = { showDarkModeDialog = false },
            title = { Text("المظهر", fontFamily = TajawalFamily, fontWeight = FontWeight.Bold, color = Primary, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth()) },
            text = {
                Column {
                    darkModeOptions.forEach { (mode, label) ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { viewModel.setDarkMode(mode); showDarkModeDialog = false }.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            RadioButton(selected = settings.darkMode == mode, onClick = { viewModel.setDarkMode(mode); showDarkModeDialog = false },
                                colors = RadioButtonDefaults.colors(selectedColor = Accent, unselectedColor = MutedFg))
                            Text(label, fontFamily = TajawalFamily, fontSize = 14.sp, color = if (settings.darkMode == mode) Primary else MutedFg, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDarkModeDialog = false }) { Text("إغلاق", fontFamily = TajawalFamily, color = Accent) }
            },
            containerColor = CardColor,
        )
    }

    // ── Main layout ───────────────────────────────────────────────────────
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    Column(Modifier.fillMaxSize().background(Background)) {
        // Top bar
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp).padding(top = 42.dp, bottom = 6.dp)) {
                IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = Primary)
                }
                Text(
                    "الإعدادات",
                    fontFamily = TajawalFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize   = 16.sp,
                    color      = Primary,
                    textAlign  = TextAlign.Right,
                    modifier   = Modifier.align(Alignment.CenterEnd).padding(end = 12.dp),
                )
            }
        }
        HorizontalDivider(color = BorderColor)

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Spacer(Modifier.height(16.dp))

            // ── Section: الإشعارات ─────────────────────────────────────────
            SectionLabel("الإشعارات")
            SettingsCard {
                // Notifications toggle row
                IconSettingsRow(
                    icon     = Icons.Default.Notifications,
                    title    = "إشعارات الصلاة",
                    subtitle = "تنبيه عند دخول وقت الصلاة",
                ) {
                    Switch(
                        checked         = settings.prayerNotifications,
                        onCheckedChange = { toggleNotifications(it) },
                        colors          = SwitchDefaults.colors(
                            checkedThumbColor  = Primary,
                            checkedTrackColor  = Accent,
                        ),
                    )
                }
                if (settings.prayerNotifications) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !viewModel.canScheduleExactAlarms) {
                        SettingsDivider()
                        Row(
                            Modifier.fillMaxWidth().clickable { showExactAlarmWarning = true }.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = Accent, modifier = Modifier.size(18.dp))
                            Text("قد تتأخر التنبيهات — اضغط للتفاصيل", fontFamily = TajawalFamily, fontSize = 12.sp, color = Accent, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                        }
                    }
                    SettingsDivider()
                    // Notification offset row
                    val offsetLabel = NOTIFICATION_OFFSETS.firstOrNull { it.first == settings.notificationOffsetMinutes }?.second ?: "عند الأذان"
                    IconSettingsRow(
                        icon     = Icons.Default.AccessTime,
                        title    = "وقت التنبيه",
                        subtitle = offsetLabel,
                        onClick  = { showOffsetDialog = true },
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = MutedFg, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Spacer(Modifier.height(20.dp))

            // ── Section: مواقيت الصلاة ─────────────────────────────────────
            SectionLabel("مواقيت الصلاة")
            SettingsCard {
                val calcLabel = CALCULATION_METHODS.firstOrNull { it.first == settings.calculationMethod }?.second ?: ""
                IconSettingsRow(
                    icon     = Icons.Default.Calculate,
                    title    = "طريقة الحساب",
                    subtitle = calcLabel,
                    onClick  = { showCalcDialog = true },
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = MutedFg, modifier = Modifier.size(18.dp))
                }
                SettingsDivider()
                IconSettingsRow(
                    icon     = Icons.Default.Explore,
                    title    = "اتجاه القبلة",
                    subtitle = "استخدام البوصلة لتحديد اتجاه الكعبة",
                    onClick  = onOpenQibla,
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = MutedFg, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.height(20.dp))

            // ── Section: القرآن الكريم ─────────────────────────────────────
            SectionLabel("القرآن الكريم")
            SettingsCard {
                val reciterLabel = reciters.firstOrNull { it.identifier == settings.defaultReciterId }?.name
                    ?: if (recitersLoading) "جاري تحميل القراء" else "اختر القارئ"
                IconSettingsRow(
                    icon     = Icons.Default.Person,
                    title    = "القارئ الافتراضي",
                    subtitle = reciterLabel,
                    onClick  = { showReciterDialog = true },
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = MutedFg, modifier = Modifier.size(18.dp))
                }
                SettingsDivider()
                // Font size stepper
                IconSettingsRow(
                    icon     = Icons.Default.TextFields,
                    title    = "حجم الخط",
                    subtitle = "${settings.quranFontSizeSp} نقطة",
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (settings.quranFontSizeSp > 16) Secondary else BorderColor)
                                .clickable(enabled = settings.quranFontSizeSp > 16) {
                                    viewModel.setQuranFontSize(settings.quranFontSizeSp - 1)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("−", fontFamily = TajawalFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = if (settings.quranFontSizeSp > 16) Primary else MutedFg)
                        }
                        Text(
                            settings.quranFontSizeSp.toString(),
                            fontFamily = TajawalFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize   = 16.sp,
                            color      = Primary,
                            modifier   = Modifier.widthIn(min = 24.dp),
                            textAlign  = TextAlign.Center,
                        )
                        Box(
                            Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (settings.quranFontSizeSp < 32) Secondary else BorderColor)
                                .clickable(enabled = settings.quranFontSizeSp < 32) {
                                    viewModel.setQuranFontSize(settings.quranFontSizeSp + 1)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("+", fontFamily = TajawalFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = if (settings.quranFontSizeSp < 32) Primary else MutedFg)
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))

            // ── Section: المظهر ──────────────────────────────────────────────
            SectionLabel("المظهر")
            SettingsCard {
                val darkModeLabel = when (settings.darkMode) {
                    1 -> "فاتح"
                    2 -> "داكن"
                    else -> "تلقائي (حسب النظام)"
                }
                IconSettingsRow(
                    icon     = Icons.Default.DarkMode,
                    title    = "الوضع المظلم",
                    subtitle = darkModeLabel,
                    onClick  = { showDarkModeDialog = true },
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = MutedFg, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.height(20.dp))

            // ── Section: التطبيق ───────────────────────────────────────────
            SectionLabel("التطبيق")
            SettingsCard {
                IconSettingsRow(
                    icon     = Icons.Default.DeleteOutline,
                    title    = "مسح البيانات المؤقتة",
                    subtitle = "حذف بيانات القرآن المحفوظة",
                    onClick  = { showClearCacheDialog = true },
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = MutedFg, modifier = Modifier.size(18.dp))
                }
                SettingsDivider()
                IconSettingsRow(
                    icon     = Icons.Default.Info,
                    title    = "عن التطبيق",
                    subtitle = "بيان v1.0.0 - رفيقك الإسلامي الرقمي",
                ) {}
            }

            Spacer(Modifier.height(40.dp))
        }
    }
    }
}

// ── Reusable components ───────────────────────────────────────────────────────

@Composable
fun SectionLabel(title: String) {
    Text(
        title,
        fontFamily = TajawalFamily,
        fontWeight = FontWeight.Bold,
        fontSize   = 13.sp,
        color      = Accent,
        textAlign  = TextAlign.Right,
        modifier   = Modifier.fillMaxWidth().padding(bottom = 8.dp),
    )
}

@Composable
fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(16.dp),
        colors   = CardDefaults.cardColors(containerColor = CardColor),
        border   = BorderStroke(1.dp, BorderColor),
        content  = { Column(content = content) },
    )
}

@Composable
fun SettingsDivider() {
    HorizontalDivider(
        color     = BorderColor,
        thickness = 0.5.dp,
        modifier  = Modifier.padding(horizontal = 16.dp),
    )
}

@Composable
fun IconSettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(Secondary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Primary, modifier = Modifier.size(18.dp))
        }

        Column(
            Modifier.weight(1f),
            horizontalAlignment = Alignment.End,
        ) {
            Text(
                title,
                fontFamily = TajawalFamily,
                fontWeight = FontWeight.Bold,
                fontSize   = 15.sp,
                color      = Primary,
                textAlign  = TextAlign.Right,
                modifier   = Modifier.fillMaxWidth(),
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    fontFamily = TajawalFamily,
                    fontSize   = 12.sp,
                    color      = MutedFg,
                    textAlign  = TextAlign.Right,
                    modifier   = Modifier.fillMaxWidth(),
                )
            }
        }

        // Trailing content
        trailing()
    }
}
