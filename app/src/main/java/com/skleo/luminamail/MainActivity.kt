package com.skleo.luminamail

import android.os.Bundle
import android.os.Build
import android.Manifest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF25243A)
private val Muted = Color(0xFF77768D)
private val Lilac = Color(0xFF8978D8)
private val Ice = Color(0xFFEAF2FF)
private val Canvas = Color(0xFFF7F6FC)

class MainActivity : FragmentActivity() {
    private lateinit var lockManager: com.skleo.luminamail.security.AppLockManager
    private val appLocked = mutableStateOf(false)
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.skleo.luminamail.notifications.NotificationChannels.create(this)
        lockManager = com.skleo.luminamail.security.AppLockManager(this)
        appLocked.value = lockManager.shouldLockAtStartup()
        setContent { LuminaMailApp(appLocked, lockManager) }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onResume() {
        super.onResume()
        if (::lockManager.isInitialized && lockManager.onAppForegrounded()) {
            appLocked.value = true
        }
    }

    override fun onStop() {
        if (::lockManager.isInitialized && lockManager.onAppBackgrounded()) {
            appLocked.value = true
        }
        super.onStop()
    }
}

@Composable
fun LuminaMailApp(appLocked: androidx.compose.runtime.MutableState<Boolean>, lockManager: com.skleo.luminamail.security.AppLockManager) {
    var selectedTab by remember { mutableStateOf("Входящие") }
    val context = LocalContext.current
    val hostActivity = context as? android.app.Activity
    LaunchedEffect(appLocked.value, lockManager.blockScreenshots) {
        hostActivity?.window?.let { window ->
            if (appLocked.value || lockManager.blockScreenshots) window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
            else window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
    var selectedTheme by remember { mutableStateOf(context.getSharedPreferences("lumina_ui", android.content.Context.MODE_PRIVATE).getString("theme", "Aurora") ?: "Aurora") }
    val themeColors = mapOf(
        "Aurora" to Triple(Color(0xFF8978D8), Color(0xFFF7F6FC), Color(0xFF25243A)),
        "Midnight" to Triple(Color(0xFFB7A8FF), Color(0xFF171725), Color(0xFFF3F0FF)),
        "Pearl" to Triple(Color(0xFF8A83A8), Color(0xFFFAF9F6), Color(0xFF34313F)),
        "Ocean" to Triple(Color(0xFF438FAE), Color(0xFFF0F8FC), Color(0xFF203746)),
        "Sakura" to Triple(Color(0xFFC17C9C), Color(0xFFFFF5F8), Color(0xFF49313D)),
        "Emerald" to Triple(Color(0xFF438F78), Color(0xFFF1F8F4), Color(0xFF263B34))
    )
    val palette = themeColors[selectedTheme] ?: themeColors.getValue("Aurora")
    val dark = selectedTheme == "Midnight"
    var draftTo by remember { mutableStateOf("") }
    var draftSubject by remember { mutableStateOf("") }
    var draftBody by remember { mutableStateOf("") }
    val bg = palette.second
    val fg = palette.third
    MaterialTheme(
        colorScheme = if (dark) darkColorScheme(primary = palette.first, background = bg, surface = Color(0xFF242337))
                     else lightColorScheme(primary = palette.first, background = bg, surface = Color.White)
    ) {
        Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = bg,
            topBar = {
                Column(Modifier.background(bg).padding(horizontal = 20.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("LuminaMail", color = fg, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                            Text("Ваша почта. В одном пространстве.", color = Muted, fontSize = 12.sp)
                        }
                        Image(
                            painter = painterResource(com.skleo.luminamail.R.drawable.lumina_mascot),
                            contentDescription = "Маскот Lumina",
                            modifier = Modifier.size(64.dp),
                            contentScale = ContentScale.Fit
                        )
                        Spacer(Modifier.width(8.dp))
                        IconButton(onClick = { selectedTab = "Настройки" }) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Настройки", tint = fg)
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Surface(shape = RoundedCornerShape(18.dp), color = if (dark) Color(0xFF29283D) else Color.White, tonalElevation = 1.dp) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Search, null, tint = Muted)
                            Spacer(Modifier.width(10.dp))
                            Text("Поиск по всей почте", color = Muted)
                        }
                    }
                }
            },
            floatingActionButton = {
                FloatingActionButton(onClick = { selectedTab = "Новое письмо" }, containerColor = Lilac, contentColor = Color.White) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Написать письмо")
                }
            },
            bottomBar = {
                NavigationBar(containerColor = if (dark) Color(0xFF222135) else Color.White) {
                    listOf("Почта" to Icons.Rounded.Inbox, "Папки" to Icons.Rounded.Folder, "Lumina AI" to Icons.Rounded.AutoAwesome, "Настройки" to Icons.Rounded.Settings).forEach { (label, icon) ->
                        NavigationBarItem(
                            selected = selectedTab == label || (label == "Почта" && selectedTab == "Входящие"),
                            onClick = { selectedTab = if (label == "Почта") "Входящие" else label },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label, fontSize = 10.sp) }
                        )
                    }
                }
            }
        ) { padding ->
            when (selectedTab) {
                "Настройки" -> SettingsScreen(selectedTheme, { selectedTheme = it; context.getSharedPreferences("lumina_ui", android.content.Context.MODE_PRIVATE).edit().putString("theme", it).apply() }, { selectedTab = "Добавить аккаунт" }, { selectedTab = "Аккаунты" }, Modifier.padding(padding), onSecurity = { selectedTab = "Безопасность" })
                "Безопасность" -> SecuritySettingsScreen(Modifier.padding(padding), lockManager)
                "Добавить аккаунт" -> AccountSetupScreen(Modifier.padding(padding))
                "Папки" -> FoldersScreen(Modifier.padding(padding)) { selectedTab = it }
                "Lumina AI" -> AiScreen(Modifier.padding(padding))
                "Новое письмо" -> ComposeScreen(Modifier.padding(padding), draftTo, draftSubject, draftBody,
                    onDraftConsumed = { draftTo = ""; draftSubject = ""; draftBody = "" })
                "Аккаунты" -> AccountsScreen(Modifier.padding(padding))
                else -> if (selectedTab.startsWith("Письмо:")) {
                    MailDetailScreen(
                        selectedTab.removePrefix("Письмо:"), Modifier.padding(padding),
                        onReply = { sender, subject ->
                            draftTo = sender.substringAfter('<', sender).substringBefore('>').takeIf { it.contains('@') } ?: sender
                            draftSubject = if (subject.startsWith("Re:", true)) subject else "Re: $subject"
                            draftBody = "\\n\\n---\\nОтвет на письмо"
                            selectedTab = "Новое письмо"
                        },
                        onForward = { subject, body ->
                            draftSubject = if (subject.startsWith("Fwd:", true)) subject else "Fwd: $subject"
                            draftBody = "\\n\\n--- Пересланное сообщение ---\\n$body"
                            selectedTab = "Новое письмо"
                        }
                    )
                } else {
                    InboxScreen(selectedTab, fg, dark, Modifier.padding(padding), onOpenMessage = { selectedTab = "Письмо:$it" })
                }
            }
        }
        if (appLocked.value) {
            AppUnlockScreen(lockManager = lockManager, onUnlocked = {
                lockManager.markUnlocked()
                appLocked.value = false
            })
        }
        }
    }
}

@Composable
fun InboxScreen(tab: String, fg: Color, dark: Boolean, modifier: Modifier = Modifier, onOpenMessage: (String) -> Unit = {}) {
    val context = LocalContext.current
    val dao = remember(context) { com.skleo.luminamail.data.LuminaMailDatabase.get(context).mailDao() }
    val messages by dao.observeAllMessages().collectAsState(initial = emptyList())
    val accounts by dao.observeAccounts().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var filter by remember { mutableStateOf("Все") }
    var query by remember { mutableStateOf("") }

    val filteredMessages = messages.filter { mail ->
        query.isBlank() || listOf(mail.sender, mail.subject, mail.snippet, mail.body).any { it.contains(query, ignoreCase = true) }
    }
    val visibleMessages = when {
        tab == "Избранное" || filter == "Важные" -> filteredMessages.filter { it.starred }
        tab == "Непрочитанные" || filter == "Непрочитанные" -> filteredMessages.filter { it.unread }
        tab == "Отправленные" -> filteredMessages.filter { it.folder.equals("SENT", true) || it.folder.contains("Отправ", true) }
        tab == "Архив" -> filteredMessages.filter { it.folder.contains("ARCHIVE", true) || it.folder.contains("Архив", true) }
        tab == "Корзина" -> filteredMessages.filter { it.folder.equals("TRASH", true) || it.folder.contains("Корзин", true) }
        else -> if (tab == "Входящие" || tab == "Почта") filteredMessages.filter { (it.folder.equals("INBOX", true) || it.folder.contains("Входящие", true)) && !it.folder.equals("TRASH", true) && !it.folder.equals("ARCHIVE", true) } else filteredMessages.filter { it.folder.equals(tab, true) }
    }

    Column(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp),
            singleLine = true, placeholder = { Text("Поиск по отправителю, теме и тексту") },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            trailingIcon = { if (query.isNotBlank()) IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, "Очистить") } }
        )
        Surface(shape = RoundedCornerShape(24.dp), color = if (dark) Color(0xFF29263F) else Color(0xFFEFEAFF), modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 8.dp)) {
            Row(Modifier.fillMaxWidth().height(116.dp).padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Письма под присмотром", color = fg, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("Lumina уже здесь. Новые сообщения будут ждать тебя в одном месте.", color = Muted, fontSize = 11.sp, lineHeight = 15.sp)
                }
                Image(painter = painterResource(com.skleo.luminamail.R.drawable.lumina_mascot), contentDescription = "Lumina держит конверт", modifier = Modifier.width(112.dp).fillMaxHeight(), contentScale = ContentScale.Fit)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
            Text(tab, color = fg, fontSize = 21.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("${accounts.size} аккаунт(ов)", color = Muted, fontSize = 12.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 10.dp)) {
            listOf("Все", "Непрочитанные", "Важные").forEach { label ->
                val selected = filter == label
                Surface(color = if (selected) Lilac.copy(alpha = .16f) else if (dark) Color(0xFF29283D) else Color.White, shape = RoundedCornerShape(50), modifier = Modifier.clickable { filter = label }) {
                    Text(label, Modifier.padding(horizontal = 13.dp, vertical = 8.dp), color = if (selected) Lilac else Muted, fontSize = 12.sp)
                }
            }
        }
        if (accounts.isEmpty()) {
            Column(Modifier.fillMaxWidth().weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Image(painterResource(com.skleo.luminamail.R.drawable.lumina_mascot), contentDescription = "Lumina с конвертом", modifier = Modifier.size(156.dp), contentScale = ContentScale.Fit)
                Text("Пока здесь тихо", color = fg, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                Text("Подключи почтовый аккаунт, и письма появятся здесь.", color = Muted, fontSize = 13.sp)
            }
        } else if (visibleMessages.isEmpty()) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Text("Писем пока нет. Синхронизация проверит почту автоматически.", color = Muted, fontSize = 13.sp)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(bottom = 90.dp)) {
                items(visibleMessages, key = { it.id }) { mail ->
                    val avatarColor = when (mail.sender.firstOrNull()?.lowercaseChar()?.code?.rem(4)) {
                        0 -> Color(0xFFE9DFFF); 1 -> Color(0xFFDCEBFF); 2 -> Color(0xFFFFE9D7); else -> Color(0xFFDDF3EC)
                    }
                    Surface(shape = RoundedCornerShape(20.dp), color = if (dark) Color(0xFF242337) else Color.White, tonalElevation = if (mail.unread) 2.dp else 0.dp, modifier = Modifier.fillMaxWidth().clickable { scope.launch { dao.setUnread(mail.id, false) }; onOpenMessage(mail.id) }) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(44.dp).clip(CircleShape).background(avatarColor), contentAlignment = Alignment.Center) {
                                Text(mail.sender.trim().firstOrNull()?.uppercase() ?: "?", color = Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(mail.sender, color = fg, fontWeight = if (mail.unread) FontWeight.Bold else FontWeight.Medium, modifier = Modifier.weight(1f), maxLines = 1)
                                    Text(formatMailTime(mail.receivedAt), color = Muted, fontSize = 11.sp)
                                }
                                Text(mail.subject.ifBlank { "Без темы" }, color = fg, fontWeight = if (mail.unread) FontWeight.SemiBold else FontWeight.Normal, fontSize = 14.sp, maxLines = 1)
                                Text(mail.snippet, color = Muted, fontSize = 12.sp, maxLines = 1)
                            }
                            IconButton(onClick = { scope.launch { dao.setStarred(mail.id, !mail.starred) } }) {
                                Icon(if (mail.starred) Icons.Rounded.Star else Icons.Rounded.StarBorder, contentDescription = "Избранное", tint = if (mail.starred) Lilac else Muted)
                            }
                            if (mail.unread) Box(Modifier.size(7.dp).clip(CircleShape).background(Lilac))
                        }
                    }
                }
            }
        }
    }
}

private fun formatMailTime(timestamp: Long): String {
    if (timestamp <= 0L) return ""
    val received = java.util.Date(timestamp)
    val pattern = if (java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.getDefault()).format(received) == java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.getDefault()).format(java.util.Date())) "HH:mm" else "dd.MM"
    return java.text.SimpleDateFormat(pattern, java.util.Locale.getDefault()).format(received)
}

@Composable
fun FoldersScreen(modifier: Modifier = Modifier, onSelectFolder: (String) -> Unit = {}) {
    val context = LocalContext.current
    val dao = remember(context) { com.skleo.luminamail.data.LuminaMailDatabase.get(context).mailDao() }
    val messages by dao.observeAllMessages().collectAsState(initial = emptyList())
    val actualFolders = messages.map { it.folder }.filter { it.isNotBlank() }.distinct().sorted()
    val shortcuts = listOf("Входящие", "Избранное", "Непрочитанные", "DRAFTS", "SENT", "ARCHIVE", "TRASH")
    Column(modifier.fillMaxSize().padding(20.dp)) {
        Text("Папки", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        shortcuts.forEach { name ->
            ListItem(
                headlineContent = { Text(mapOf("DRAFTS" to "Черновики", "SENT" to "Отправленные", "ARCHIVE" to "Архив", "TRASH" to "Корзина")[name] ?: name) },
                leadingContent = { Icon(when (name) { "Избранное" -> Icons.Rounded.Star; "Непрочитанные" -> Icons.Rounded.MarkEmailUnread; "DRAFTS" -> Icons.Rounded.EditNote; "SENT" -> Icons.Rounded.Send; "ARCHIVE" -> Icons.Rounded.Archive; "TRASH" -> Icons.Rounded.Delete; else -> Icons.Rounded.Inbox }, null, tint = Lilac) },
                modifier = Modifier.clickable { onSelectFolder(name) }
            )
        }
        if (actualFolders.isNotEmpty()) {
            Text("Папки сервера", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
            actualFolders.forEach { name ->
                ListItem(
                    headlineContent = { Text(name) },
                    supportingContent = { Text("${messages.count { it.folder == name }} писем", color = Muted) },
                    leadingContent = { Icon(Icons.Rounded.Folder, null, tint = Lilac) },
                    modifier = Modifier.clickable { onSelectFolder(name) }
                )
            }
        }
    }
}

@Composable
fun SettingsScreen(theme: String, onTheme: (String) -> Unit, onAddAccount: () -> Unit, onManageAccounts: () -> Unit, modifier: Modifier = Modifier, onSecurity: () -> Unit = {}) {
    Column(modifier.padding(20.dp)) {
        Text("Настройки", fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        ListItem(headlineContent = { Text("Аккаунты") }, supportingContent = { Text("Google · Яндекс · IMAP · POP3") }, leadingContent = { Icon(Icons.Rounded.AccountCircle, null) }, modifier = Modifier.clickable(onClick = onAddAccount))
        OutlinedButton(onClick = onAddAccount, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(8.dp)); Text("Добавить почтовый аккаунт") }
        OutlinedButton(onClick = onManageAccounts, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Rounded.ManageAccounts, null); Spacer(Modifier.width(8.dp)); Text("Управление аккаунтами") }
        ListItem(headlineContent = { Text("Уведомления") }, supportingContent = { Text("Звуки, вибрация, тихие часы, приоритеты") }, leadingContent = { Icon(Icons.Rounded.Notifications, null) })
        ListItem(headlineContent = { Text("Безопасность приложения") }, supportingContent = { Text("PIN-код и разблокировка отпечатком пальца") }, leadingContent = { Icon(Icons.Rounded.Shield, null) }, modifier = Modifier.clickable(onClick = onSecurity))
        Text("Оформление", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 12.dp))
        Text("Шесть палитр LuminaMail", color = Muted, fontSize = 12.sp)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Aurora", "Midnight", "Pearl", "Ocean", "Sakura", "Emerald").forEach { name ->
                val colors = mapOf("Aurora" to Color(0xFF8978D8), "Midnight" to Color(0xFFB7A8FF), "Pearl" to Color(0xFF8A83A8), "Ocean" to Color(0xFF438FAE), "Sakura" to Color(0xFFC17C9C), "Emerald" to Color(0xFF438F78))
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onTheme(name) }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(18.dp).clip(CircleShape).background(colors.getValue(name)))
                    Spacer(Modifier.width(10.dp)); Text(name, modifier = Modifier.weight(1f)); if (theme == name) Icon(Icons.Rounded.CheckCircle, null, tint = colors.getValue(name))
                }
            }
        }
        ListItem(headlineContent = { Text("Lumina Assistant") }, supportingContent = { Text("Гибридный ИИ: облачные и локальные модели") }, leadingContent = { Icon(Icons.Rounded.AutoAwesome, null) })
        Text("Google/Яндекс: вход через системный браузер с OAuth 2.0 и PKCE. Для подключения нужен Client ID и разрешённый redirect URI. Push через FCM пока не настроен; фоновая синхронизация работает через WorkManager.", color = Muted, fontSize = 12.sp)
    }
}


@Composable
fun SecuritySettingsScreen(modifier: Modifier = Modifier, lockManager: com.skleo.luminamail.security.AppLockManager) {
    val context = LocalContext.current
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var currentPin by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var enabled by remember { mutableStateOf(lockManager.isEnabled) }
    var biometric by remember { mutableStateOf(lockManager.biometricEnabled) }
    var timeoutSeconds by remember { mutableIntStateOf(lockManager.autoLockTimeoutSeconds) }
    var hidePreviews by remember { mutableStateOf(lockManager.hideNotificationPreviews) }
    var blockScreenshots by remember { mutableStateOf(lockManager.blockScreenshots) }
    val biometricAvailable = remember(context) {
        androidx.biometric.BiometricManager.from(context).canAuthenticate(
            androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG or
                androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
        ) == androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS
    }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Защита LuminaMail", fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Text("PIN-код защищает почту при открытии приложения и после возвращения из фона. PIN хранится только в виде криптографического хеша.", color = Muted, fontSize = 13.sp)
        if (!enabled) {
            OutlinedTextField(pin, { pin = it.filter(Char::isDigit).take(12); status = "" }, label = { Text("Новый PIN (6–12 цифр)") }, modifier = Modifier.fillMaxWidth(), singleLine = true, visualTransformation = PasswordVisualTransformation(), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
            OutlinedTextField(confirmPin, { confirmPin = it.filter(Char::isDigit).take(12); status = "" }, label = { Text("Повторите PIN") }, modifier = Modifier.fillMaxWidth(), singleLine = true, visualTransformation = PasswordVisualTransformation(), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
            Button(onClick = {
                if (pin.length !in 6..12) status = "PIN должен содержать от 6 до 12 цифр."
                else if (pin != confirmPin) status = "PIN-коды не совпадают."
                else runCatching { lockManager.setPin(pin.toCharArray()); enabled = true; pin = ""; confirmPin = ""; status = "Защита включена." }.onFailure { status = it.message ?: "Не удалось включить защиту." }
            }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Rounded.Lock, null); Spacer(Modifier.width(8.dp)); Text("Включить защиту PIN-кодом") }
        } else {
            ListItem(headlineContent = { Text("Защита PIN-кодом включена") }, supportingContent = { Text("При сворачивании приложение будет блокироваться") }, leadingContent = { Icon(Icons.Rounded.Lock, null, tint = Lilac) })
            OutlinedTextField(currentPin, { currentPin = it.filter(Char::isDigit).take(12); status = "" }, label = { Text("Текущий PIN для изменения настроек защиты") }, modifier = Modifier.fillMaxWidth(), singleLine = true, visualTransformation = PasswordVisualTransformation(), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
            OutlinedTextField(pin, { pin = it.filter(Char::isDigit).take(12); status = "" }, label = { Text("Новый PIN (оставьте пустым, чтобы не менять)") }, modifier = Modifier.fillMaxWidth(), singleLine = true, visualTransformation = PasswordVisualTransformation(), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
            OutlinedTextField(confirmPin, { confirmPin = it.filter(Char::isDigit).take(12); status = "" }, label = { Text("Повтор нового PIN") }, modifier = Modifier.fillMaxWidth(), singleLine = true, visualTransformation = PasswordVisualTransformation(), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
            Button(onClick = {
                if (pin.isBlank()) status = "Введите новый PIN."
                else if (pin.length !in 6..12 || pin != confirmPin) status = "Проверьте длину и совпадение PIN-кодов."
                else {
                    val currentValid = lockManager.verifyPin(currentPin.toCharArray())
                    currentPin = ""
                    if (!currentValid) status = "Текущий PIN неверен или временно заблокирован."
                    else runCatching { lockManager.setPin(pin.toCharArray()); pin = ""; confirmPin = ""; status = "PIN-код обновлён." }.onFailure { status = it.message ?: "Ошибка обновления PIN." }
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("Изменить PIN") }
            if (biometricAvailable) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Разблокировка биометрией", fontWeight = FontWeight.SemiBold)
                        Text("Отпечаток пальца или системная биометрия", color = Muted, fontSize = 12.sp)
                    }
                    Switch(checked = biometric, onCheckedChange = { biometric = it; lockManager.setBiometricEnabled(it) })
                }
            } else {
                Text("Биометрия недоступна на устройстве или не настроена. PIN-код продолжит работать.", color = Muted, fontSize = 12.sp)
            }
            TextButton(onClick = {
                val currentValid = lockManager.verifyPin(currentPin.toCharArray())
                currentPin = ""
                if (currentValid) {
                    lockManager.disable(); enabled = false; biometric = false; pin = ""; confirmPin = ""; status = "Защита отключена."
                } else status = "Для отключения защиты введите правильный текущий PIN выше."
            }) { Text("Отключить защиту") }
        }
        Text("Автоблокировка", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
        Text("Через какое время после сворачивания LuminaMail запросит PIN или биометрию.", color = Muted, fontSize = 12.sp)
        listOf(0 to "Сразу", 30 to "Через 30 секунд", 60 to "Через 1 минуту", 300 to "Через 5 минут").forEach { (seconds, title) ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { timeoutSeconds = seconds; lockManager.setAutoLockTimeoutSeconds(seconds) }.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = timeoutSeconds == seconds, onClick = { timeoutSeconds = seconds; lockManager.setAutoLockTimeoutSeconds(seconds) })
                Text(title, modifier = Modifier.padding(start = 8.dp))
            }
        }
        Divider()
        Text("Конфиденциальность", fontWeight = FontWeight.SemiBold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Скрывать содержимое уведомлений", fontWeight = FontWeight.Medium)
                Text("В уведомлениях будет только надпись «Новое письмо» без отправителя и темы.", color = Muted, fontSize = 11.sp)
            }
            Switch(checked = hidePreviews, onCheckedChange = {
                hidePreviews = it
                lockManager.setHideNotificationPreviews(it)
                if (it) com.skleo.luminamail.notifications.NotificationChannels.redactExistingNewMailNotifications(context)
            })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Запретить снимки экрана", fontWeight = FontWeight.Medium)
                Text("Блокирует скриншоты и запись экрана для всего приложения.", color = Muted, fontSize = 11.sp)
            }
            Switch(checked = blockScreenshots, onCheckedChange = {
                blockScreenshots = it
                lockManager.setBlockScreenshots(it)
                (context as? android.app.Activity)?.window?.let { window ->
                    if (it) window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
                    else window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
                }
            })
        }
        if (status.isNotBlank()) Text(status, color = Lilac, fontSize = 13.sp)
        Text("Важно: для доступа по отпечатку на устройстве должна быть настроена системная блокировка экрана и зарегистрирован отпечаток.", color = Muted, fontSize = 11.sp)
    }
}

@Composable
fun AppUnlockScreen(lockManager: com.skleo.luminamail.security.AppLockManager, onUnlocked: () -> Unit) {
    val context = LocalContext.current
    val activity = context as? androidx.fragment.app.FragmentActivity
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var biometricStarted by remember { mutableStateOf(false) }
    val biometricAvailable = remember(context) {
        androidx.biometric.BiometricManager.from(context).canAuthenticate(
            androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG or
                androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
        ) == androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS
    }
    fun launchBiometric() {
        if (activity == null) { error = "Биометрическая проверка недоступна."; return }
        val prompt = androidx.biometric.BiometricPrompt(activity, object : androidx.biometric.BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: androidx.biometric.BiometricPrompt.AuthenticationResult) { onUnlocked() }
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) { error = errString.toString() }
            override fun onAuthenticationFailed() { error = "Отпечаток не распознан. Попробуйте ещё раз или введите PIN." }
        })
        val info = androidx.biometric.BiometricPrompt.PromptInfo.Builder()
            .setTitle("Разблокировать LuminaMail")
            .setSubtitle("Подтвердите личность")
            .setAllowedAuthenticators(androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG or androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL)
            .build()
        prompt.authenticate(info)
    }
    LaunchedEffect(lockManager.biometricEnabled, biometricAvailable) {
        if (lockManager.biometricEnabled && biometricAvailable && !biometricStarted) { biometricStarted = true; launchBiometric() }
    }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF211D3A), Color(0xFF514477)))), contentAlignment = Alignment.Center) {
        Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Image(painterResource(com.skleo.luminamail.R.drawable.lumina_mascot), "Lumina", Modifier.size(150.dp), contentScale = ContentScale.Fit)
            Text("LuminaMail заблокирован", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("Введите PIN-код для доступа к почте", color = Color(0xFFE0D9F5), fontSize = 13.sp)
            OutlinedTextField(pin, { pin = it.filter(Char::isDigit).take(12); error = "" }, label = { Text("PIN-код") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.NumberPassword), modifier = Modifier.fillMaxWidth())
            Button(onClick = {
                if (lockManager.verifyPin(pin.toCharArray())) { pin = ""; onUnlocked() }
                else { pin = ""; error = if (lockManager.remainingLockoutMs > 0L) "Слишком много попыток. Повторите через ${((lockManager.remainingLockoutMs + 999) / 1000)} сек." else "Неверный PIN-код." }
            }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Rounded.LockOpen, null); Spacer(Modifier.width(8.dp)); Text("Разблокировать") }
            if (lockManager.biometricEnabled && biometricAvailable) OutlinedButton(onClick = { launchBiometric() }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Rounded.Fingerprint, null); Spacer(Modifier.width(8.dp)); Text("Отпечаток пальца") }
            if (error.isNotBlank()) Text(error, color = Color(0xFFFFC5CB), fontSize = 12.sp)
        }
    }
}

@Composable
fun AccountsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val dao = remember(context) { com.skleo.luminamail.data.LuminaMailDatabase.get(context).mailDao() }
    val accounts by dao.observeAccounts().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var deleting by remember { mutableStateOf<com.skleo.luminamail.data.MailAccountEntity?>(null) }
    var status by remember { mutableStateOf("") }

    Column(modifier.fillMaxSize().padding(20.dp)) {
        Text("Почтовые аккаунты", fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("Подключённые адреса и локальное управление.", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))
        if (accounts.isEmpty()) {
            Text("Нет подключённых аккаунтов.", color = Muted)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(accounts, key = { it.id }) { account ->
                    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Email, null, tint = Lilac, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(account.email, fontWeight = FontWeight.SemiBold)
                                Text("${account.provider} · ${account.incomingProtocol}", color = Muted, fontSize = 11.sp)
                            }
                            IconButton(onClick = { com.skleo.luminamail.sync.MailSyncScheduler.syncNow(context, account.id); status = "Синхронизация запущена для ${account.email}." }) {
                                Icon(Icons.Rounded.Sync, contentDescription = "Синхронизировать", tint = Lilac)
                            }
                            Switch(checked = account.syncEnabled, onCheckedChange = { enabled ->
                                scope.launch {
                                    dao.setSyncEnabled(account.id, enabled)
                                    if (enabled) com.skleo.luminamail.sync.MailSyncScheduler.schedulePeriodic(context, account.id)
                                    else com.skleo.luminamail.sync.MailSyncScheduler.cancel(context, account.id)
                                }
                            })
                            IconButton(onClick = { deleting = account }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Удалить аккаунт", tint = Color(0xFFB65D75))
                            }
                        }
                    }
                }
            }
        }
        if (status.isNotBlank()) Text(status, color = Muted, fontSize = 12.sp)
    }

    deleting?.let { account ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Удалить аккаунт?") },
            text = { Text("Будут удалены ${account.email}, его локальные письма и сохранённые учётные данные с этого устройства.") },
            confirmButton = {
                TextButton(onClick = {
                    deleting = null
                    scope.launch {
                        runCatching { com.skleo.luminamail.domain.MailAccountRepository(context).removeAccount(account.id) }
                            .onSuccess { status = "Аккаунт удалён." }
                            .onFailure { status = "Не удалось удалить аккаунт." }
                    }
                }) { Text("Удалить", color = Color(0xFFB65D75)) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Отмена") } }
        )
    }
}

private suspend fun updateRemoteMailFlags(
    context: android.content.Context,
    mail: com.skleo.luminamail.data.MailMessageEntity,
    unread: Boolean? = null,
    starred: Boolean? = null
): Boolean {
    val dao = com.skleo.luminamail.data.LuminaMailDatabase.get(context).mailDao()
    val saved = dao.getAccount(mail.accountId) ?: return false
    val account = com.skleo.luminamail.data.AccountConfig(
        id = saved.id, email = saved.email, displayName = saved.displayName,
        provider = runCatching { com.skleo.luminamail.data.AccountProvider.valueOf(saved.provider) }.getOrDefault(com.skleo.luminamail.data.AccountProvider.IMAP),
        incomingProtocol = runCatching { com.skleo.luminamail.data.IncomingProtocol.valueOf(saved.incomingProtocol) }.getOrDefault(com.skleo.luminamail.data.IncomingProtocol.IMAP),
        incomingHost = saved.incomingHost, incomingPort = saved.incomingPort,
        outgoingHost = saved.outgoingHost, outgoingPort = saved.outgoingPort,
        tlsRequired = saved.tlsRequired, syncEnabled = saved.syncEnabled
    )
    val transport = com.skleo.luminamail.mail.JavaMailTransport(
        com.skleo.luminamail.security.CredentialVault(context), context
    )
    val synced = runCatching { transport.updateRemoteFlags(account, mail.folder, mail.id, unread, starred) }.getOrDefault(false)
    if (!synced && account.incomingProtocol == com.skleo.luminamail.data.IncomingProtocol.IMAP) {
        dao.enqueuePendingOperation(com.skleo.luminamail.data.MailPendingOperationEntity(
            id = java.util.UUID.randomUUID().toString(),
            accountId = mail.accountId,
            messageId = mail.id,
            folder = mail.folder,
            operation = "FLAGS",
            unread = unread,
            starred = starred
        ))
    }
    return synced
}

private suspend fun moveRemoteMailToSystemFolder(
    context: android.content.Context,
    mail: com.skleo.luminamail.data.MailMessageEntity,
    kind: com.skleo.luminamail.mail.RemoteFolderResolver.Kind
): Boolean {
    val dao = com.skleo.luminamail.data.LuminaMailDatabase.get(context).mailDao()
    val saved = dao.getAccount(mail.accountId) ?: return false
    val protocol = runCatching { com.skleo.luminamail.data.IncomingProtocol.valueOf(saved.incomingProtocol) }.getOrDefault(com.skleo.luminamail.data.IncomingProtocol.IMAP)
    if (protocol != com.skleo.luminamail.data.IncomingProtocol.IMAP) return false
    val account = com.skleo.luminamail.data.AccountConfig(
        id = saved.id, email = saved.email, displayName = saved.displayName,
        provider = runCatching { com.skleo.luminamail.data.AccountProvider.valueOf(saved.provider) }.getOrDefault(com.skleo.luminamail.data.AccountProvider.IMAP),
        incomingProtocol = protocol, incomingHost = saved.incomingHost, incomingPort = saved.incomingPort,
        outgoingHost = saved.outgoingHost, outgoingPort = saved.outgoingPort, tlsRequired = saved.tlsRequired, syncEnabled = saved.syncEnabled
    )
    val transport = com.skleo.luminamail.mail.JavaMailTransport(com.skleo.luminamail.security.CredentialVault(context), context)
    val destination = runCatching {
        com.skleo.luminamail.mail.RemoteFolderResolver.resolve(kind, transport.fetchFolders(account))?.fullName
    }.getOrNull() ?: return false
    val applied = runCatching { transport.moveRemoteMessage(account, mail.folder, mail.id, destination) }.getOrDefault(false)
    if (!applied) {
        dao.enqueuePendingOperation(com.skleo.luminamail.data.MailPendingOperationEntity(
            id = java.util.UUID.randomUUID().toString(), accountId = mail.accountId, messageId = mail.id,
            folder = mail.folder, operation = "MOVE", destinationFolder = destination
        ))
    }
    return applied
}

@Composable
fun MailDetailScreen(messageId: String, modifier: Modifier = Modifier, onReply: (String, String) -> Unit = { _, _ -> }, onForward: (String, String) -> Unit = { _, _ -> }) {
    val context = LocalContext.current
    val dao = remember(context) { com.skleo.luminamail.data.LuminaMailDatabase.get(context).mailDao() }
    var mail by remember(messageId) { mutableStateOf<com.skleo.luminamail.data.MailMessageEntity?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(messageId) {
        mail = dao.getMessage(messageId)
        mail?.let { current ->
            dao.setUnread(messageId, false)
            runCatching { updateRemoteMailFlags(context, current, unread = false) }
            mail = dao.getMessage(messageId)
        }
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (mail == null) {
            Text("Письмо не найдено или ещё не синхронизировано.", color = Muted)
        } else {
            Text(mail!!.subject.ifBlank { "Без темы" }, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(mail!!.sender, color = Muted, fontSize = 13.sp)
            Text(formatMailTime(mail!!.receivedAt), color = Muted, fontSize = 11.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onReply(mail!!.sender, mail!!.subject) }) {
                    Icon(Icons.Rounded.Reply, null); Spacer(Modifier.width(5.dp)); Text("Ответить")
                }
                OutlinedButton(onClick = { onForward(mail!!.subject, mail!!.body.ifBlank { mail!!.snippet }) }) {
                    Icon(Icons.Rounded.Forward, null); Spacer(Modifier.width(5.dp)); Text("Переслать")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { scope.launch {
                    val next = !mail!!.starred
                    runCatching { updateRemoteMailFlags(context, mail!!, starred = next) }
                    dao.setStarred(messageId, next)
                    mail = dao.getMessage(messageId)
                } }) {
                    Icon(if (mail!!.starred) Icons.Rounded.Star else Icons.Rounded.StarBorder, null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (mail!!.starred) "Убрать из избранного" else "В избранное")
                }
                OutlinedButton(onClick = {
                    scope.launch {
                        val returning = mail!!.folder.equals("ARCHIVE", true)
                        if (!returning) runCatching { moveRemoteMailToSystemFolder(context, mail!!, com.skleo.luminamail.mail.RemoteFolderResolver.Kind.ARCHIVE) }
                        dao.moveMessage(messageId, if (returning) "INBOX" else "ARCHIVE")
                        mail = dao.getMessage(messageId)
                    }
                }) {
                    Icon(Icons.Rounded.Archive, null)
                    Spacer(Modifier.width(5.dp))
                    Text(if (mail!!.folder.equals("ARCHIVE", true)) "Вернуть" else "Архив")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    scope.launch {
                        val restoring = mail!!.folder.equals("TRASH", true)
                        if (!restoring) runCatching { moveRemoteMailToSystemFolder(context, mail!!, com.skleo.luminamail.mail.RemoteFolderResolver.Kind.TRASH) }
                        dao.moveMessage(messageId, if (restoring) "INBOX" else "TRASH")
                        mail = dao.getMessage(messageId)
                    }
                }) {
                    Icon(Icons.Rounded.Delete, null)
                    Spacer(Modifier.width(5.dp))
                    Text(if (mail!!.folder.equals("TRASH", true)) "Восстановить" else "В корзину")
                }
                OutlinedButton(onClick = {
                    scope.launch {
                        runCatching { updateRemoteMailFlags(context, mail!!, unread = true) }
                        dao.setUnread(messageId, true)
                        mail = dao.getMessage(messageId)
                    }
                }) { Text("Пометить непрочитанным") }
            }
            Divider()
            if (mail!!.htmlBody.isNotBlank()) {
                var showPlain by remember(messageId) { mutableStateOf(false) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Формат письма: HTML", color = Muted, fontSize = 11.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = { showPlain = !showPlain }) { Text(if (showPlain) "Показать HTML" else "Текстовая версия") }
                }
                if (showPlain) {
                    Text(mail!!.body.ifBlank { mail!!.snippet }, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
                } else {
                    val safeHtml = remember(mail!!.htmlBody) {
                        val stripped = mail!!.htmlBody
                            .replace(Regex("(?is)<(script|iframe|object|embed|form|base)[^>]*>.*?</\\1\\s*>"), "")
                            .replace(Regex("(?is)<(script|iframe|object|embed|form|base)[^>]*/?>"), "")
                            .replace(Regex("(?i)\\s+on[a-z]+\\s*=\\s*(\"[^\"]*\"|'[^']*'|[^\\s>]+)"), "")
                            .replace(Regex("(?i)javascript\\s*:"), "")
                        """<!doctype html><html><head><meta name=\"viewport\" content=\"width=device-width, initial-scale=1\"><meta http-equiv=\"Content-Security-Policy\" content=\"default-src 'none'; img-src data:; style-src 'unsafe-inline'; font-src 'none'; form-action 'none'; base-uri 'none'\"><style>body{font-family:sans-serif;color:#25243a;overflow-wrap:anywhere}img{max-width:100%;height:auto}table{max-width:100%;border-collapse:collapse}td,th{padding:5px;border:1px solid #ddd}</style></head><body>$stripped</body></html>"""
                    }
                    AndroidView(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 620.dp),
                        factory = { ctx -> android.webkit.WebView(ctx).apply {
                            settings.javaScriptEnabled = false
                            settings.domStorageEnabled = false
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            settings.blockNetworkLoads = true
                            settings.loadsImagesAutomatically = true
                            settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            isVerticalScrollBarEnabled = false
                            setBackgroundColor(android.graphics.Color.TRANSPARENT)
                        } },
                        update = { it.loadDataWithBaseURL(null, safeHtml, "text/html", "UTF-8", null) }
                    )
                }
            } else {
                Text(mail!!.body.ifBlank { mail!!.snippet.ifBlank { "Текст письма не сохранён." } }, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
            }
            if (mail!!.hasAttachments) AttachmentPanel(mail!!, dao, Modifier.fillMaxWidth())
            Text("Папка: ${mail!!.folder}", color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun AttachmentPanel(
    mail: com.skleo.luminamail.data.MailMessageEntity,
    dao: com.skleo.luminamail.data.MailDao,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var attachments by remember(mail.id) { mutableStateOf(emptyList<com.skleo.luminamail.data.MailAttachmentEntity>()) }
    var status by remember(mail.id) { mutableStateOf("") }
    var busyId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(mail.id) { attachments = dao.getAttachments(mail.id) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Вложения", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
        if (attachments.isEmpty()) {
            Text("Сведения о вложениях появятся после синхронизации письма.", color = Muted, fontSize = 12.sp)
        }
        attachments.forEach { attachment ->
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)) {
                Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = Lilac)
                    Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                        Text(attachment.fileName, maxLines = 1, fontWeight = FontWeight.Medium)
                        Text("${attachment.mimeType} · ${if (attachment.sizeBytes > 0) android.text.format.Formatter.formatShortFileSize(context, attachment.sizeBytes) else "размер неизвестен"}", color = Muted, fontSize = 10.sp)
                    }
                    if (busyId == attachment.id) {
                        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    } else if (attachment.downloadedPath != null && java.io.File(attachment.downloadedPath).exists()) {
                        IconButton(onClick = {
                            val file = java.io.File(attachment.downloadedPath)
                            val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                                setDataAndType(uri, attachment.mimeType.ifBlank { "application/octet-stream" })
                                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            runCatching { context.startActivity(android.content.Intent.createChooser(intent, "Открыть вложение")) }
                                .onFailure { status = "Не найдено приложение для открытия этого типа файла." }
                        }) { Icon(Icons.Rounded.OpenInNew, contentDescription = "Открыть вложение") }
                    } else {
                        IconButton(onClick = {
                            scope.launch {
                                busyId = attachment.id; status = ""
                                try {
                                    val accountEntity = dao.getAccount(mail.accountId) ?: error("Аккаунт не найден")
                                    val account = com.skleo.luminamail.data.AccountConfig(
                                        id = accountEntity.id, email = accountEntity.email, displayName = accountEntity.displayName,
                                        provider = runCatching { com.skleo.luminamail.data.AccountProvider.valueOf(accountEntity.provider) }.getOrDefault(com.skleo.luminamail.data.AccountProvider.IMAP),
                                        incomingProtocol = runCatching { com.skleo.luminamail.data.IncomingProtocol.valueOf(accountEntity.incomingProtocol) }.getOrDefault(com.skleo.luminamail.data.IncomingProtocol.IMAP),
                                        incomingHost = accountEntity.incomingHost, incomingPort = accountEntity.incomingPort,
                                        outgoingHost = accountEntity.outgoingHost, outgoingPort = accountEntity.outgoingPort,
                                        tlsRequired = accountEntity.tlsRequired, syncEnabled = accountEntity.syncEnabled
                                    )
                                    val transport = com.skleo.luminamail.mail.JavaMailTransport(com.skleo.luminamail.security.CredentialVault(context), context)
                                    val bytes = transport.downloadAttachment(account, mail.folder, mail.id, attachment.partId)
                                    val dir = java.io.File(context.filesDir, "mail-attachments").apply { mkdirs() }
                                    val safeName = attachment.fileName.replace(Regex("[^A-Za-z0-9._ -]"), "_").take(100).ifBlank { "attachment.bin" }
                                    val target = java.io.File(dir, "${java.util.UUID.nameUUIDFromBytes(attachment.id.toByteArray()).toString().take(12)}_$safeName")
                                    target.outputStream().use { it.write(bytes) }
                                    dao.setAttachmentPath(attachment.id, target.absolutePath)
                                    attachments = dao.getAttachments(mail.id)
                                    status = "Сохранено в защищённое хранилище приложения."
                                } catch (e: Exception) {
                                    status = e.message?.take(180) ?: "Не удалось скачать вложение. Проверьте соединение."
                                } finally { busyId = null }
                            }
                        }) { Icon(Icons.Rounded.Download, contentDescription = "Скачать вложение") }
                    }
                }
            }
        }
        if (status.isNotBlank()) Text(status, color = Muted, fontSize = 11.sp)
    }
}

@Composable
fun AccountSetupScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var provider by remember { mutableStateOf("Google") }
    var email by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var oauthClientId by remember { mutableStateOf("") }
    var oauthClientSecret by remember { mutableStateOf("") }
    var incomingHost by remember { mutableStateOf("imap.gmail.com") }
    var incomingPort by remember { mutableStateOf("993") }
    var outgoingHost by remember { mutableStateOf("smtp.gmail.com") }
    var outgoingPort by remember { mutableStateOf("465") }
    var saving by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }

    fun selectProvider(value: String) {
        provider = value
        when (value) {
            "Google" -> { incomingHost = "imap.gmail.com"; incomingPort = "993"; outgoingHost = "smtp.gmail.com"; outgoingPort = "465" }
            "Яндекс" -> { incomingHost = "imap.yandex.com"; incomingPort = "993"; outgoingHost = "smtp.yandex.com"; outgoingPort = "465" }
            "POP3" -> { incomingHost = "pop.yandex.com"; incomingPort = "995"; outgoingHost = "smtp.yandex.com"; outgoingPort = "465" }
            else -> { incomingHost = ""; incomingPort = "993"; outgoingHost = ""; outgoingPort = "465" }
        }
        status = ""
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Подключение аккаунта", fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Text("Сначала проверим защищённое соединение. Пароль не попадёт в базу писем.", color = Muted, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Google", "Яндекс", "IMAP", "POP3").forEach { item ->
                if (provider == item) Button(onClick = { selectProvider(item) }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) { Text(item) }
                else OutlinedButton(onClick = { selectProvider(item) }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) { Text(item) }
            }
        }
        OutlinedTextField(email, { email = it.trim(); status = "" }, modifier = Modifier.fillMaxWidth(), label = { Text("Адрес электронной почты") }, singleLine = true, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Email))
        OutlinedTextField(displayName, { displayName = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Имя отправителя (необязательно)") }, singleLine = true)
        if (provider == "Google" || provider == "Яндекс") {
            Text("Подключение через OAuth 2.0", color = Lilac, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(oauthClientId, { oauthClientId = it.trim(); status = "" }, modifier = Modifier.fillMaxWidth(), label = { Text("OAuth Client ID") }, singleLine = true)
            OutlinedTextField(oauthClientSecret, { oauthClientSecret = it; status = "" }, modifier = Modifier.fillMaxWidth(), label = { Text("Client Secret (если выдан)") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
            OutlinedButton(
                enabled = !saving && oauthClientId.isNotBlank(),
                onClick = {
                    val selectedProvider = if (provider == "Google") com.skleo.luminamail.oauth.OAuthProvider.GOOGLE else com.skleo.luminamail.oauth.OAuthProvider.YANDEX
                    val redirect = "com.skleo.luminamail://oauth/callback"
                    runCatching {
                        val request = com.skleo.luminamail.oauth.OAuthPkce.create(selectedProvider, oauthClientId, redirect, loginHint = email.trim())
                        val accountId = java.util.UUID.randomUUID().toString()
                        com.skleo.luminamail.security.CredentialVault(context).savePendingOAuth(
                            com.skleo.luminamail.security.PendingOAuthFlow(
                                provider = selectedProvider, accountId = accountId, clientId = oauthClientId,
                                clientSecret = oauthClientSecret, redirectUri = redirect, state = request.state,
                                codeVerifier = request.verifier, emailHint = email.trim(), displayName = displayName.trim()
                            )
                        )
                        context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(request.authorizationUrl)))
                        status = "Открылся системный браузер. Подтвердите доступ, затем вернитесь в LuminaMail."
                    }.onFailure { status = it.message ?: "Не удалось начать OAuth-подключение." }
                }, modifier = Modifier.fillMaxWidth()
            ) { Icon(Icons.Rounded.OpenInBrowser, null); Spacer(Modifier.width(8.dp)); Text("Войти через $provider") }
            Text("Для работы зарегистрируйте OAuth-приложение у провайдера и укажите redirect URI: com.skleo.luminamail://oauth/callback", color = Muted, fontSize = 11.sp)
            Text("Или используйте пароль приложения ниже, если провайдер его поддерживает.", color = Muted, fontSize = 11.sp)
        }
        OutlinedTextField(password, { password = it; status = "" }, modifier = Modifier.fillMaxWidth(), label = { Text("Пароль приложения") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Password))
        Text("Входящий сервер · TLS", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        OutlinedTextField(incomingHost, { incomingHost = it }, modifier = Modifier.fillMaxWidth(), label = { Text("IMAP/POP3 host") }, singleLine = true)
        OutlinedTextField(incomingPort, { incomingPort = it.filter(Char::isDigit).take(5) }, modifier = Modifier.fillMaxWidth(), label = { Text("Порт") }, singleLine = true, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number))
        Text("Исходящий сервер · SMTP TLS", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        OutlinedTextField(outgoingHost, { outgoingHost = it }, modifier = Modifier.fillMaxWidth(), label = { Text("SMTP host") }, singleLine = true)
        OutlinedTextField(outgoingPort, { outgoingPort = it.filter(Char::isDigit).take(5) }, modifier = Modifier.fillMaxWidth(), label = { Text("Порт") }, singleLine = true, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number))
        Button(
            onClick = {
                val inPort = incomingPort.toIntOrNull()
                val outPort = outgoingPort.toIntOrNull()
                if (email.isBlank() || password.isBlank() || inPort == null || outPort == null || incomingHost.isBlank() || outgoingHost.isBlank()) {
                    status = "Заполните адрес, пароль, серверы и корректные порты."
                } else {
                    saving = true
                    status = "Проверяем подключение…"
                    scope.launch {
                        val protocol = if (provider == "POP3") com.skleo.luminamail.data.IncomingProtocol.POP3 else com.skleo.luminamail.data.IncomingProtocol.IMAP
                        val accountProvider = when (provider) {
                            "Google" -> com.skleo.luminamail.data.AccountProvider.GOOGLE
                            "Яндекс" -> com.skleo.luminamail.data.AccountProvider.YANDEX
                            "POP3" -> com.skleo.luminamail.data.AccountProvider.POP3
                            else -> com.skleo.luminamail.data.AccountProvider.IMAP
                        }
                        val config = com.skleo.luminamail.data.AccountConfig(
                            id = java.util.UUID.randomUUID().toString(), email = email,
                            displayName = displayName.ifBlank { email.substringBefore('@') },
                            provider = accountProvider, incomingProtocol = protocol,
                            incomingHost = incomingHost, incomingPort = inPort,
                            outgoingHost = outgoingHost, outgoingPort = outPort, tlsRequired = true
                        )
                        val result = com.skleo.luminamail.domain.MailAccountRepository(context).addAccount(
                            config, com.skleo.luminamail.mail.MailCredentials(email, password)
                        )
                        saving = false
                        status = when (result) {
                            com.skleo.luminamail.domain.AddAccountResult.Added -> "Аккаунт подключён. Синхронизация запланирована."
                            is com.skleo.luminamail.domain.AddAccountResult.Rejected -> result.reason
                        }
                        if (result == com.skleo.luminamail.domain.AddAccountResult.Added) password = ""
                    }
                }
            },
            enabled = !saving,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (saving) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
            else Icon(Icons.Rounded.Link, null)
            Spacer(Modifier.width(8.dp))
            Text(if (saving) "Подключение…" else "Проверить и добавить аккаунт")
        }
        if (status.isNotBlank()) Text(status, color = if (status.startsWith("Аккаунт подключён")) Color(0xFF26845E) else Muted, fontSize = 12.sp)
        Text("OAuth использует внешний системный браузер, PKCE и проверку state. Не вводите основной пароль, если провайдер рекомендует отдельный пароль приложения.", color = Muted, fontSize = 11.sp)
    }
}

@Composable
fun AiScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val vault = remember(context) { com.skleo.luminamail.security.CredentialVault(context) }
    val scope = rememberCoroutineScope()
    var endpoint by remember { mutableStateOf("https://api.openai.com/v1/chat/completions") }
    var model by remember { mutableStateOf("gpt-4o-mini") }
    var apiKey by remember { mutableStateOf("") }
    var prompt by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Настройте совместимый ИИ-сервис, чтобы начать диалог.") }
    val turns = remember { mutableStateListOf<com.skleo.luminamail.ai.ChatTurn>() }
    LaunchedEffect(Unit) {
        vault.getAiConfig()?.let { endpoint = it.endpoint; model = it.model; apiKey = it.apiKey }
    }
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Lumina Assistant", fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            IconButton(onClick = { showSettings = !showSettings }) { Icon(Icons.Rounded.Settings, "Настройки ИИ") }
        }
        if (showSettings) {
            OutlinedTextField(endpoint, { endpoint = it }, label = { Text("HTTPS endpoint") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(model, { model = it }, label = { Text("Модель") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(apiKey, { apiKey = it }, label = { Text("API-ключ (необязательно для локального шлюза)") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(), singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    runCatching {
                        require(endpoint.startsWith("https://", true)) { "Используйте HTTPS endpoint" }
                        require(model.isNotBlank()) { "Укажите модель" }
                        vault.saveAiConfig(com.skleo.luminamail.security.AiSecureConfig(endpoint.trim(), model.trim(), apiKey.trim()))
                        status = "Настройки ИИ сохранены в зашифрованном хранилище."
                        showSettings = false
                    }.onFailure { status = it.message ?: "Не удалось сохранить настройки" }
                }) { Text("Сохранить") }
                TextButton(onClick = { vault.deleteAiConfig(); apiKey = ""; status = "Ключ ИИ удалён." }) { Text("Удалить ключ") }
            }
        }
        val motion = rememberInfiniteTransition(label = "lumina-mascot")
        val floatOffset by motion.animateFloat(0.98f, 1.02f, infiniteRepeatable(tween(2400), RepeatMode.Reverse), label = "mascot-breath")
        Image(painterResource(com.skleo.luminamail.R.drawable.lumina_mascot), "Lumina", Modifier.fillMaxWidth().height(125.dp).scale(floatOffset), contentScale = ContentScale.Fit)
        Surface(shape = RoundedCornerShape(18.dp), color = Color(0xFFEDE8FF)) {
            Column(Modifier.fillMaxWidth().heightIn(max = 280.dp).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (turns.isEmpty()) Text("Привет! Я Lumina. Могу помочь составить ответ, кратко разобрать текст или подготовить письмо.", color = Color(0xFF51427F))
                turns.forEach { turn ->
                    Surface(shape = RoundedCornerShape(12.dp), color = if (turn.role == "user") Color(0xFFDCD5FF) else Color.White) {
                        Text((if (turn.role == "user") "Вы: " else "Lumina: ") + turn.content, Modifier.fillMaxWidth().padding(10.dp), color = Color(0xFF342D52))
                    }
                }
                if (busy) Text("Lumina думает…", color = Color(0xFF51427F))
            }
        }
        OutlinedTextField(prompt, { prompt = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Сообщение или текст письма для анализа") }, minLines = 3, maxLines = 6)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                enabled = prompt.isNotBlank() && !busy,
                onClick = { prompt = com.skleo.luminamail.ai.AiMailActions.summarize("", "", prompt) },
                modifier = Modifier.weight(1f)
            ) { Text("Краткое резюме") }
            OutlinedButton(
                enabled = prompt.isNotBlank() && !busy,
                onClick = { prompt = com.skleo.luminamail.ai.AiMailActions.draftReply("", "", prompt) },
                modifier = Modifier.weight(1f)
            ) { Text("Черновик ответа") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(enabled = prompt.isNotBlank() && !busy, onClick = {
                val question = prompt.trim(); prompt = ""
                turns.add(com.skleo.luminamail.ai.ChatTurn("user", question)); busy = true
                scope.launch {
                    try {
                        val config = vault.getAiConfig() ?: error("Сначала настройте ИИ-сервис")
                        val answer = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            com.skleo.luminamail.ai.LuminaAiClient(config).reply(turns.toList())
                        }
                        turns.add(com.skleo.luminamail.ai.ChatTurn("assistant", answer)); status = "Ответ получен."
                    } catch (e: Exception) { status = e.message ?: "Ошибка обращения к ИИ" }
                    finally { busy = false }
                }
            }) { Icon(Icons.Rounded.Send, null); Spacer(Modifier.width(6.dp)); Text("Отправить") }
            OutlinedButton(onClick = { turns.clear(); status = "Диалог очищен." }, enabled = !busy) { Text("Очистить") }
        }
        Text(status, color = Muted, fontSize = 11.sp)
        Text("Поддерживаются OpenAI-совместимые HTTPS API. Текст письма передаётся выбранному вами ИИ-провайдеру только после нажатия «Отправить». Не вставляйте конфиденциальные данные, если не доверяете провайдеру. Lumina готовит резюме и черновики, но не отправляет письма и не выполняет действия с аккаунтом.", color = Muted, fontSize = 11.sp)
    }
}

@Composable
fun ComposeScreen(modifier: Modifier = Modifier, initialTo: String = "", initialSubject: String = "", initialBody: String = "", onDraftConsumed: () -> Unit = {}) {
    val context = LocalContext.current
    val dao = remember(context) { com.skleo.luminamail.data.LuminaMailDatabase.get(context).mailDao() }
    val accounts by dao.observeAccounts().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var selectedAccountId by remember { mutableStateOf("") }
    var draftId by remember { mutableStateOf("") }
    var to by remember { mutableStateOf(initialTo) }
    var subject by remember { mutableStateOf(initialSubject) }
    var body by remember { mutableStateOf(initialBody) }
    LaunchedEffect(initialTo, initialSubject, initialBody) {
        if (initialTo.isNotBlank() || initialSubject.isNotBlank() || initialBody.isNotBlank()) {
            to = initialTo; subject = initialSubject; body = initialBody
            onDraftConsumed()
        }
    }
    var sending by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var attachments by remember { mutableStateOf<List<android.net.Uri>>(emptyList()) }
    LaunchedEffect(selectedAccountId, to, subject, body) {
        if (selectedAccountId.isNotBlank() && (to.isNotBlank() || subject.isNotBlank() || body.isNotBlank())) {
            kotlinx.coroutines.delay(900)
            val id = draftId.ifBlank { "draft:$selectedAccountId:${System.currentTimeMillis()}" }.also { draftId = it }
            dao.upsertMessages(listOf(com.skleo.luminamail.data.MailMessageEntity(
                id = id, accountId = selectedAccountId, folder = "DRAFTS", sender = "Черновик", recipients = to,
                subject = subject, snippet = body.take(180), body = body, receivedAt = System.currentTimeMillis(),
                unread = false, starred = false, hasAttachments = attachments.isNotEmpty()
            )))
        }
    }
    val attachmentPicker = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenMultipleDocuments()
    ) { picked ->
        picked.forEach { uri ->
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        }
        attachments = (attachments + picked).distinct().take(10)
    }

    LaunchedEffect(accounts) {
        if (selectedAccountId.isBlank() && accounts.isNotEmpty()) selectedAccountId = accounts.first().id
        if (accounts.none { it.id == selectedAccountId }) selectedAccountId = accounts.firstOrNull()?.id.orEmpty()
    }

    Column(modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Новое письмо", fontSize = 23.sp, fontWeight = FontWeight.Bold)
        if (accounts.isEmpty()) {
            Text("Сначала подключи почтовый аккаунт, чтобы отправлять письма.", color = Muted, fontSize = 13.sp)
        } else {
            Text("Отправить с аккаунта", color = Muted, fontSize = 12.sp)
            var accountMenu by remember { mutableStateOf(false) }
            Box {
                OutlinedButton(onClick = { accountMenu = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(accounts.firstOrNull { it.id == selectedAccountId }?.email ?: "Выбрать аккаунт", modifier = Modifier.weight(1f))
                    Icon(Icons.Rounded.ArrowDropDown, null)
                }
                DropdownMenu(expanded = accountMenu, onDismissRequest = { accountMenu = false }) {
                    accounts.forEach { account ->
                        DropdownMenuItem(text = { Text(account.email) }, onClick = { selectedAccountId = account.id; accountMenu = false })
                    }
                }
            }
            OutlinedTextField(to, { to = it; status = "" }, modifier = Modifier.fillMaxWidth(), label = { Text("Кому (несколько адресов через запятую)") }, singleLine = true, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Email))
            OutlinedTextField(subject, { subject = it; status = "" }, modifier = Modifier.fillMaxWidth(), label = { Text("Тема") }, singleLine = true)
            OutlinedTextField(body, { body = it; status = "" }, modifier = Modifier.fillMaxWidth().weight(1f), label = { Text("Сообщение") }, minLines = 5)
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { attachmentPicker.launch(arrayOf("*/*")) }) {
                    Icon(Icons.Rounded.AttachFile, null); Spacer(Modifier.width(6.dp)); Text("Прикрепить")
                }
                Spacer(Modifier.width(8.dp))
                Text("${attachments.size}/10 файлов", color = Muted, fontSize = 11.sp)
            }
            attachments.forEachIndexed { index, uri ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(uri.lastPathSegment?.substringAfterLast('/') ?: "Вложение ${index + 1}", modifier = Modifier.weight(1f), color = Muted, maxLines = 1)
                    IconButton(onClick = { attachments = attachments.filterIndexed { i, _ -> i != index } }) { Icon(Icons.Rounded.Close, "Убрать вложение") }
                }
            }
            OutlinedButton(onClick = {
                scope.launch {
                    val accountId = selectedAccountId
                    if (accountId.isNotBlank()) {
                        val id = draftId.ifBlank { "draft:$accountId:${System.currentTimeMillis()}" }.also { draftId = it }
                        dao.upsertMessages(listOf(com.skleo.luminamail.data.MailMessageEntity(
                            id, accountId, "DRAFTS", "Черновик", to, subject, body.take(180), body,
                            System.currentTimeMillis(), false, false, attachments.isNotEmpty()
                        )))
                        status = "Черновик сохранён на устройстве."
                    }
                }
            }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Rounded.Save, null); Spacer(Modifier.width(8.dp)); Text("Сохранить черновик") }
            Button(
                onClick = {
                    val recipients = to.split(',', ';', '\n').map { it.trim() }.filter { it.isNotBlank() }
                    val entity = accounts.firstOrNull { it.id == selectedAccountId }
                    if (recipients.isEmpty()) status = "Укажи хотя бы одного получателя."
                    else if (entity == null) status = "Выбери почтовый аккаунт."
                    else {
                        sending = true
                        status = "Отправляем письмо через SMTP…"
                        scope.launch {
                            val config = com.skleo.luminamail.data.AccountConfig(
                                id = entity.id, email = entity.email, displayName = entity.displayName,
                                provider = runCatching { com.skleo.luminamail.data.AccountProvider.valueOf(entity.provider) }.getOrDefault(com.skleo.luminamail.data.AccountProvider.IMAP),
                                incomingProtocol = runCatching { com.skleo.luminamail.data.IncomingProtocol.valueOf(entity.incomingProtocol) }.getOrDefault(com.skleo.luminamail.data.IncomingProtocol.IMAP),
                                incomingHost = entity.incomingHost, incomingPort = entity.incomingPort,
                                outgoingHost = entity.outgoingHost, outgoingPort = entity.outgoingPort,
                                tlsRequired = entity.tlsRequired, syncEnabled = entity.syncEnabled
                            )
                            val transport = com.skleo.luminamail.mail.JavaMailTransport(com.skleo.luminamail.security.CredentialVault(context), context)
                            val result = transport.send(config, com.skleo.luminamail.mail.OutgoingMessage(to = recipients, subject = subject, plainText = body, attachmentUris = attachments.map { it.toString() }))
                            sending = false
                            status = when (result) {
                                com.skleo.luminamail.mail.SendResult.Sent -> "Письмо отправлено."
                                is com.skleo.luminamail.mail.SendResult.Failed -> result.safeMessage
                            }
                            if (result == com.skleo.luminamail.mail.SendResult.Sent) {
                                val sentId = "sent:${entity.id}:${System.currentTimeMillis()}"
                                dao.upsertMessages(listOf(com.skleo.luminamail.data.MailMessageEntity(
                                    id = sentId, accountId = entity.id, folder = "SENT", sender = entity.email,
                                    recipients = recipients.joinToString(", "), subject = subject, snippet = body.take(180),
                                    body = body, receivedAt = System.currentTimeMillis(), unread = false,
                                    starred = false, hasAttachments = attachments.isNotEmpty()
                                )))
                                if (draftId.isNotBlank()) dao.deleteDraft(draftId)
                                draftId = ""; to = ""; subject = ""; body = ""; attachments = emptyList()
                            }
                        }
                    }
                },
                enabled = !sending && accounts.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (sending) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                else Icon(Icons.Rounded.Send, null)
                Spacer(Modifier.width(8.dp))
                Text(if (sending) "Отправка…" else "Отправить")
            }
            if (status.isNotBlank()) Text(status, color = if (status == "Письмо отправлено.") Color(0xFF26845E) else Muted, fontSize = 12.sp)
            Text("Черновик сохраняется локально автоматически. Отправленные письма добавляются в локальную папку «Отправленные». Вложения отправляются через SMTP.", color = Muted, fontSize = 11.sp)
        }
    }
}
