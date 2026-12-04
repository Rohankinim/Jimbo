package com.jimbo.fit.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.jimbo.fit.core.design.JimboTheme
import com.jimbo.fit.core.navigation.JimboRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            JimboTheme {
                JimboRoot()
            }
        }
    }
}
