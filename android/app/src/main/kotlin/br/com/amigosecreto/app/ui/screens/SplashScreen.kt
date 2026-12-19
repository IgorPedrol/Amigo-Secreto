package br.com.amigosecreto.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.amigosecreto.app.R
import br.com.amigosecreto.app.ui.theme.HunterGreen
import br.com.amigosecreto.app.ui.theme.SageLeaf
import br.com.amigosecreto.app.ui.theme.WarmCream
import kotlinx.coroutines.delay

/**
 * Tela de abertura (Splash) rápida e original do NoPeek - Secret Santa.
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(850)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HunterGreen),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .clip(CircleShape)
                    .background(WarmCream.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                    contentDescription = "Ícone NoPeek",
                    modifier = Modifier.size(104.dp)
                )
            }

            Spacer(Modifier.height(20.dp))

            Text(
                text = "NoPeek",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                color = WarmCream
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = "Secret Santa",
                style = MaterialTheme.typography.titleMedium,
                color = SageLeaf,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(Modifier.height(32.dp))

            CircularProgressIndicator(
                modifier = Modifier.size(26.dp),
                strokeWidth = 2.5.dp,
                color = WarmCream.copy(alpha = 0.85f),
                trackColor = WarmCream.copy(alpha = 0.2f)
            )
        }
    }
}
