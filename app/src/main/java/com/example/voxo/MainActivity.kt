package com.example.voxo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.voxo.navigation.AppNavigation
import com.example.voxo.screen.TalkieScreen
import com.example.voxo.ui.theme.VoxoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VoxoTheme {
//                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
//                    TalkieScreen(modifier = Modifier.padding(innerPadding))
//                }
                AppNavigation()

        }
    }
    }
}



