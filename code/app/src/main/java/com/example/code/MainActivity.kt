package com.example.code

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.compose.runtime.remember
import com.example.code.classes.AppState
import com.example.code.ui.theme.CodeTheme

/**
 * The app's only Activity. Creates the shared [AppState] and shows every screen through
 * [CampsiteNavController]. It also starts the app-wide background jobs: drawing due lotteries
 * ([ForegroundLotteryDrawEffect]), lottery notifications ([LotteryNotificationEffect]), and
 * moving finished stays to Past Campsites ([ReservationHistoryEffect]).
 *
 * isTestMode: set to true in UI tests so the Activity shows nothing and the test can call
 * setContent itself with mock databases.
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 */
@RequiresApi(Build.VERSION_CODES.O)
class MainActivity : ComponentActivity() {
    companion object {
        var isTestMode = false
    }

    /**
     * Draws edge to edge and sets up the app's content (skipped in test mode).
     *
     * I Used Opus 5.5 to document this function
     * Prompt: "Can you document this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param savedInstanceState Android's saved state (not used directly)
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (!isTestMode) {
            setContent {
                CodeTheme {
                    val appState = remember { AppState() }
                    ForegroundLotteryDrawEffect(appState, lifecycle)
                    LotteryNotificationEffect(appState)
                    ReservationHistoryEffect(appState)
                    CampsiteNavController(appState)
                }
            }
        }
    }
}
