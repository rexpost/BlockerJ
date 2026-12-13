package ir.focus.lock

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class BlockActivity : ComponentActivity() {
    private fun home() {
        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = home()
        })
        val name = intent.getStringExtra("name")
        val browser = intent.getStringExtra("browser")
        setContent {
            AppTheme {
                Column(Modifier.fillMaxSize().padding(32.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                    Text("⛔", style = MaterialTheme.typography.displayLarge)
                    Text("$name مسدود است", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(24.dp))
                    Button({ home() }) { Text("بازگشت به خانه") }
                    if (browser != null) TextButton({
                        runCatching {
                            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")).setPackage(browser))
                        }
                        finish()
                    }) { Text("باز کردن صفحه امن در مرورگر") }
                }
            }
        }
    }
}
