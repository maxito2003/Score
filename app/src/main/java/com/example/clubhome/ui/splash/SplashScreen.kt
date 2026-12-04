package com.example.clubhome.ui.splash

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.clubhome.R
import com.example.clubhome.data.remote.SupabaseClientManager
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onSplashFinished: (String) -> Unit
) {
    LaunchedEffect(Unit) {
        var destination = "welcome"
        try {
            SupabaseClientManager.client.auth.awaitInitialization()
            val currentUser = SupabaseClientManager.client.auth.currentUserOrNull()
            if (currentUser != null) {
                destination = "home"
            }
        } catch (_: Exception) {
        }

        delay(300L)
        onSplashFinished(destination)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.splash_background),
            contentDescription = "Pantalla de inicio Score",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}
