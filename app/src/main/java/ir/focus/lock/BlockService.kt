package ir.focus.lock

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.Intent
import android.os.*
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast

class BlockService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private var last = 0L
    private val hosts = HashMap<String, String>()
    private val urlBars = mapOf(
        "com.android.chrome" to "url_bar",
        "com.brave.browser" to "url_bar",
        "com.microsoft.emmx" to "url_bar",
        "org.mozilla.firefox" to "mozac_browser_toolbar_url_view",
        "com.sec.android.app.sbrowser" to "location_bar_edit_text"
    )
    private val tick = object : Runnable {
        override fun run() { scan(); handler.postDelayed(this, 1000) }
    }

    override fun onServiceConnected() {
        last = SystemClock.elapsedRealtime()
        handler.removeCallbacks(tick)
        handler.post(tick)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}
    override fun onDestroy() { handler.removeCallbacks(tick); super.onDestroy() }

    private fun hasSwitch(n: AccessibilityNodeInfo): Boolean =
        n.isCheckable || (0 until n.childCount).any { i -> n.getChild(i)?.let { hasSwitch(it) } == true }

    private fun scan() {
        val now = SystemClock.elapsedRealtime()
        val delta = (now - last).coerceAtMost(2000)
        last = now
        if (!getSystemService(PowerManager::class.java).isInteractive ||
            getSystemService(KeyguardManager::class.java).isKeyguardLocked) return
        val root = rootInActiveWindow ?: return
        val pkg = root.packageName?.toString() ?: return
        urlBars[pkg]?.let { id ->
            val bar = root.findAccessibilityNodeInfosByViewId("$pkg:id/$id").firstOrNull()
            if (bar != null && !bar.isFocused) {
                hosts[pkg] = bar.text?.toString().orEmpty().substringAfter("://")
                    .substringBefore('/').substringBefore('?').lowercase().removePrefix("www.")
            }
        }
        // while a rule is in force, leave the screen holding BlockerJ's on/off switch
        if (("settings" in pkg || "accessibility" in pkg) &&
            Store.rules(this).any { it.type != UNTIL || System.currentTimeMillis() < it.until } &&
            root.findAccessibilityNodeInfosByText("BlockerJ").isNotEmpty() && hasSwitch(root)) {
            performGlobalAction(GLOBAL_ACTION_HOME)
            return
        }
        val host = hosts[pkg].orEmpty()
        val matching = Store.rules(this).filter {
            if (it.site) host == it.target || host.endsWith("." + it.target) else it.target == pkg
        }
        val hit = matching.firstOrNull { Store.blocked(this, it) }
        if (hit != null) {
            startActivity(Intent(this, BlockActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                .putExtra("name", hit.name)
                .putExtra("browser", if (hit.site) pkg else null))
            return
        }
        matching.filter { it.type == QUOTA }.forEach { r ->
            val before = r.limit * 60_000L - Store.usedMs(this, r)
            Store.addUsage(this, r, delta)
            listOf(15, 5).forEach { m ->
                if (before > m * 60_000L && before - delta <= m * 60_000L)
                    Toast.makeText(this, "$m دقیقه از سهمیه ${r.name} مانده", Toast.LENGTH_LONG).show()
            }
        }
    }
}
