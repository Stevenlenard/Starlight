package com.example.starlightblue.screens.splash

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.starlightblue.database.DatabaseHelper
import com.example.starlightblue.theme.AppColors
import com.example.starlightblue.theme.StarlightBlueTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun SplashScreen(onNavigateToDashboard: () -> Unit) {
    val context = LocalContext.current

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val dbHelper = DatabaseHelper.getInstance(context)
            dbHelper.readableDatabase
            dbHelper.seedSampleDataIfNeeded(context)
        }
        delay(1800)
        onNavigateToDashboard()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        AppColors.MidnightNavy,
                        AppColors.DeepSapphire
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(130.dp)
                    .scale(scale)
                    .shadow(elevation = 28.dp, shape = RoundedCornerShape(28.dp), spotColor = AppColors.ElectricBlue)
                    .clip(RoundedCornerShape(28.dp))
                    .background(AppColors.DeepSapphire)
                    .border(2.dp, AppColors.StarlightBlue, RoundedCornerShape(28.dp)),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = "file:///android_asset/images/starlight_logo.png",
                    contentDescription = "Starlight Logo",
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                        .clip(RoundedCornerShape(22.dp))
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                text = "Starlight",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            AppColors.PureWhite,
                            AppColors.StarlightBlue,
                            AppColors.IceBlue
                        )
                    )
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Your Life, Beautifully Organized.",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = AppColors.IceBlue.copy(alpha = 0.8f),
                    letterSpacing = 0.5.sp
                )
            )

            Spacer(modifier = Modifier.height(40.dp))

            CircularProgressIndicator(
                modifier = Modifier.size(32.dp),
                color = AppColors.StarlightBlue,
                strokeWidth = 3.dp
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SplashScreenPreview() {
    StarlightBlueTheme {
        SplashScreen(onNavigateToDashboard = {})
    }
}
