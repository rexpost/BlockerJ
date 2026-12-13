package ir.focus.lock

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.icu.text.SimpleDateFormat
import android.icu.util.ULocale
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Date

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(Modifier.fillMaxSize()) { Box(Modifier.safeDrawingPadding()) { content() } }
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AppTheme { Home() } }
    }
}

private fun hm(min: Int) = "%02d:%02d".format(min / 60, min % 60)
private fun date(t: Long) = SimpleDateFormat("yyyy/MM/dd HH:mm", ULocale("fa_IR@calendar=persian")).format(Date(t))

@Composable
fun Home() {
    val ctx = LocalContext.current
    var rules by remember { mutableStateOf(Store.rules(ctx)) }
    var adding by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<Rule?>(null) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(1000); now = System.currentTimeMillis() } }
    pending?.let { p ->
        ConfirmFlow(p, { pending = null }) { rules = rules + p; Store.save(ctx, rules); pending = null }
        return
    }
    Column(Modifier.padding(16.dp)) {
        val enabled = remember(now) {
            Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
                ?.contains(ctx.packageName) == true
        }
        if (!enabled) {
            Text("برای مسدودسازی، سرویس دسترس‌پذیری «BlockerJ» را روشن کنید. این سرویس اپ و آدرس سایت باز را می‌خواند و چیزی ارسال نمی‌کند.")
            Button({ ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }) { Text("فعال‌سازی") }
        }
        Button({ adding = true }, Modifier.fillMaxWidth()) { Text("+ قانون جدید") }
        LazyColumn { items(rules, key = { it.id }) { r ->
            RuleCard(r, now)
        } }
    }
    if (adding) AddDialog({ adding = false }) { pending = it; adding = false }
}

@Composable
fun RuleCard(r: Rule, now: Long) {
    val ctx = LocalContext.current
    Card(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Column(Modifier.padding(12.dp)) {
            Text(r.name, style = MaterialTheme.typography.titleMedium)
            when (r.type) {
                QUOTA -> {
                    val used = Store.usedMs(ctx, r) / 60_000
                    val f = (Store.usedMs(ctx, r) / (r.limit * 60_000f)).coerceIn(0f, 1f)
                    val color = if (f > .9f) Color(0xFFD32F2F) else if (f > .7f) Color(0xFFF9A825) else Color(0xFF2E7D32)
                    Text("سهمیه " + listOf("روزانه", "هفتگی", "ماهانه")[r.period])
                    LinearProgressIndicator(progress = { f }, modifier = Modifier.fillMaxWidth(), color = color)
                    Text("استفاده‌شده: ${hm(used.toInt())}  |  مانده: ${hm((r.limit - used).toInt().coerceAtLeast(0))}")
                }
                WINDOW -> {
                    val m = Store.minuteNow()
                    val on = Store.blocked(ctx, r)
                    val len = (r.to - r.from + 1440) % 1440
                    Text("مسدود هر روز از ${hm(r.from)} تا ${hm(r.to)}")
                    if (on) LinearProgressIndicator(progress = { ((m - r.from + 1440) % 1440) / len.toFloat() }, modifier = Modifier.fillMaxWidth())
                    Text(if (on) "باز شدن تا ${hm((r.to - m + 1440) % 1440)} دیگر" else "شروع تا ${hm((r.from - m + 1440) % 1440)} دیگر")
                }
                else -> {
                    val left = ((r.until - now) / 60_000).coerceAtLeast(0)
                    Text(if (left > 0) "مسدود تا ${date(r.until)}\nمانده: ${left / 1440} روز و ${hm((left % 1440).toInt())}" else "پایان یافته")
                }
            }
        }
    }
}

private fun apps(c: Context): List<Pair<String, String>> {
    val pm = c.packageManager
    return pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
        .filter { it.first != c.packageName && it.first != "com.android.settings" && !it.first.contains("dialer") }
        .distinctBy { it.first }.sortedBy { it.second }
}

@Composable
fun AddDialog(close: () -> Unit, add: (Rule) -> Unit) {
    val ctx = LocalContext.current
    val all = remember { apps(ctx) }
    var site by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var app by remember { mutableStateOf<Pair<String, String>?>(null) }
    var type by remember { mutableIntStateOf(QUOTA) }
    var minutes by remember { mutableStateOf("180") }
    var period by remember { mutableIntStateOf(0) }
    var from by remember { mutableIntStateOf(22 * 60) }
    var to by remember { mutableIntStateOf(7 * 60) }
    var until by remember { mutableLongStateOf(0L) }

    @Composable fun chips(labels: List<String>, sel: Int, pick: (Int) -> Unit) = Row {
        labels.forEachIndexed { i, s -> FilterChip(sel == i, { pick(i) }, { Text(s) }, Modifier.padding(end = 4.dp)) }
    }
    fun time(init: Int, done: (Int) -> Unit) =
        TimePickerDialog(ctx, { _, h, m -> done(h * 60 + m) }, init / 60, init % 60, true).show()

    val domain = query.trim().lowercase().substringAfter("://").substringBefore('/').removePrefix("www.")
    val valid = (if (site) "." in domain else app != null) && when (type) {
        QUOTA -> (minutes.toIntOrNull() ?: 0) > 0
        WINDOW -> from != to
        else -> until > System.currentTimeMillis()
    }
    AlertDialog(
        onDismissRequest = close,
        dismissButton = { TextButton(close) { Text("انصراف") } },
        confirmButton = {
            TextButton({
                add(Rule(System.currentTimeMillis(), if (site) domain else app!!.first, if (site) domain else app!!.second,
                    site, type, minutes.toIntOrNull() ?: 0, period, from, to, until))
            }, enabled = valid) { Text("ذخیره") }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                chips(listOf("اپ", "سایت"), if (site) 1 else 0) { site = it == 1; query = ""; app = null }
                OutlinedTextField(query, { query = it; app = null }, label = { Text(if (site) "دامنه، مثل instagram.com" else "جستجوی اپ") })
                if (!site) {
                    if (app != null) Text("انتخاب شد: ${app!!.second}")
                    else all.filter { it.second.contains(query, true) }.take(6).forEach {
                        Text(it.second, Modifier.fillMaxWidth().clickable { app = it }.padding(10.dp))
                    }
                }
                chips(listOf("سهمیه", "بازه", "تا تاریخ"), type) { type = it }
                when (type) {
                    QUOTA -> {
                        OutlinedTextField(minutes, { minutes = it }, label = { Text("دقیقه مجاز") })
                        chips(listOf("روز", "هفته", "ماه"), period) { period = it }
                    }
                    WINDOW -> Row {
                        TextButton({ time(from) { from = it } }) { Text("از ${hm(from)}") }
                        TextButton({ time(to) { to = it } }) { Text("تا ${hm(to)}") }
                    }
                    else -> TextButton({
                        val c = Calendar.getInstance()
                        DatePickerDialog(ctx, { _, y, mo, d ->
                            TimePickerDialog(ctx, { _, h, m ->
                                c.set(y, mo, d, h, m, 0); until = c.timeInMillis
                            }, 23, 59, true).show()
                        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
                    }) { Text(if (until == 0L) "انتخاب تاریخ و ساعت" else date(until)) }
                }
            }
        }
    )
}

@Composable
fun ConfirmFlow(r: Rule, cancel: () -> Unit, done: () -> Unit) {
    var step by remember { mutableIntStateOf(0) }
    var checked by remember { mutableStateOf(false) }
    var typed by remember { mutableStateOf("") }
    var wait by remember { mutableIntStateOf(10) }
    BackHandler { cancel() }
    LaunchedEffect(step) { if (step == 3) while (wait > 0) { delay(1000); wait-- } }
    val what = when (r.type) {
        QUOTA -> "بعد از ${r.limit} دقیقه در هر " + listOf("روز", "هفته", "ماه")[r.period]
        WINDOW -> "هر روز از ${hm(r.from)} تا ${hm(r.to)}"
        else -> "تا ${date(r.until)}"
    }
    when (step) {
        0 -> AlertDialog(cancel,
            confirmButton = { TextButton({ step = 1 }) { Text("بله، ادامه") } },
            dismissButton = { TextButton(cancel) { Text("نه") } },
            title = { Text("مطمئنی؟ (۱ از ۴)") },
            text = { Text("${r.name} مسدود می‌شود: $what") })
        1 -> Column(Modifier.fillMaxSize().padding(24.dp)) {
            Button({ step = 2 }, enabled = checked) { Text("مرحله بعد") }
            Spacer(Modifier.height(32.dp))
            Text("(۲ از ۴) این قانون قابل ویرایش یا حذف نیست. تنها راه، حذف کل برنامه BlockerJ است.")
            Row {
                Checkbox(checked, { checked = it })
                Text("متوجه شدم و قبول دارم")
            }
            TextButton(cancel) { Text("انصراف") }
        }
        2 -> AlertDialog(cancel,
            confirmButton = {
                TextButton({ step = 3 }, enabled = typed.trim().replace('ك', 'ک') == "قفل کن") { Text("تأیید") }
            },
            dismissButton = { TextButton(cancel) { Text("انصراف") } },
            title = { Text("(۳ از ۴) بنویس: قفل کن") },
            text = { OutlinedTextField(typed, { typed = it }) })
        else -> Column(Modifier.fillMaxSize().padding(24.dp), Arrangement.SpaceBetween) {
            Text("(۴ از ۴) آخرین فرصت\n${r.name}: $what", style = MaterialTheme.typography.headlineSmall)
            Column {
                OutlinedButton(cancel, Modifier.fillMaxWidth()) { Text("پشیمان شدم") }
                Spacer(Modifier.height(16.dp))
                Button(done, Modifier.fillMaxWidth(), enabled = wait == 0) {
                    Text(if (wait > 0) "صبر کن: $wait" else "قفلش کن")
                }
            }
        }
    }
}
