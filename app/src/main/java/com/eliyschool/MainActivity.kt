package com.eliyschool

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.eliyschool.notifications.AppVisibility
import com.eliyschool.notifications.MessageNotifier
import com.eliyschool.ui.KamerApp
import com.eliyschool.ui.sound.LocalSoundFx
import com.eliyschool.ui.sound.SoundFx
import com.eliyschool.ui.viewmodel.KamerViewModel

class MainActivity : ComponentActivity() {

    private val appContainer by lazy { AppContainer(applicationContext) }
    private val kamerViewModel: KamerViewModel by viewModels {
        KamerViewModel.Factory(appContainer)
    }
    private lateinit var soundFx: SoundFx

    private var pendingDeepLink by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Draw behind the system bars; KamerApp pads its sticky header/footer so nothing hides
        // the clock, battery or notification icons, and sets their colour to match the theme.
        enableEdgeToEdge()
        soundFx = SoundFx(this)
        MessageNotifier.createChannel(this)
        MessageNotifier.schedule(this)
        pendingDeepLink = intent?.data
        setContent {
            CompositionLocalProvider(LocalSoundFx provides soundFx) {
                KamerApp(
                    viewModel = kamerViewModel,
                    pendingDeepLink = pendingDeepLink,
                    onDeepLinkConsumed = { pendingDeepLink = null }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        AppVisibility.foreground = true
        kamerViewModel.checkMessagesNow()
    }

    override fun onStop() {
        AppVisibility.foreground = false
        super.onStop()
    }

    override fun onDestroy() {
        soundFx.release()
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingDeepLink = intent.data
    }
}
