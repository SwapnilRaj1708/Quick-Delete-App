package com.example.swipedeletegallery

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.swipedeletegallery.ui.App
import com.example.swipedeletegallery.ui.theme.SwipeDeleteGalleryTheme
import com.example.swipedeletegallery.worker.FlushMovesWorker

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            SwipeDeleteGalleryTheme {
                App()
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // Best-effort: if the app is backgrounded/killed, attempt to flush queued moves.
        FlushMovesWorker.schedule(this)
    }
}
