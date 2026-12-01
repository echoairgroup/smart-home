package com.echoairgroup.haven

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.echoairgroup.haven.ui.HavenApp
import com.echoairgroup.haven.ui.theme.HavenTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HavenTheme {
                HavenApp()
            }
        }
    }
}
