package com.movieshelf.app.ui.shaker

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.movieshelf.app.data.model.Movie
import com.movieshelf.app.ui.components.BottomTab
import com.movieshelf.app.ui.components.BrandLabel
import com.movieshelf.app.ui.components.MovieShelfBottomBar
import com.movieshelf.app.ui.components.MsGhostButton
import com.movieshelf.app.ui.components.MsPrimaryButton
import com.movieshelf.app.ui.components.MsTextButton
import com.movieshelf.app.ui.components.PosterPlaceholder
import com.movieshelf.app.ui.theme.MsAmber
import com.movieshelf.app.ui.theme.MsBg
import com.movieshelf.app.ui.theme.MsBgElevated
import com.movieshelf.app.ui.theme.MsDanger
import com.movieshelf.app.ui.theme.MsInk
import com.movieshelf.app.ui.theme.MsInkSoft
import com.movieshelf.app.ui.theme.MsLine
import com.movieshelf.app.ui.theme.MsTeal
import com.movieshelf.app.ui.theme.Outfit
import com.movieshelf.app.ui.theme.SpaceGrotesk
import kotlinx.coroutines.launch

/**
 * Movie Shaker — akcelerometr + losowy film z TMDb + dodanie na półkę.
 */
@Composable
fun ShakerScreen(
    viewModel: ShakerViewModel,
    onBack: () -> Unit,
    onOpenShelf: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenDetail: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val addedToShelf by viewModel.addedToShelf.collectAsState()
    // Przesunięcie kuli w animacji potrząsania
    val shakeOffset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    // Akcelerometr działa tylko, gdy ten ekran jest otwarty (jak useEffect z return)
    DisposableEffect(Unit) {
        viewModel.startListening()
        onDispose { viewModel.stopListening() }
    }

    LaunchedEffect(Unit) {
        // Po dodaniu na półkę otwiera szczegóły filmu
        viewModel.addedMovieId.collect { id ->
            onOpenDetail(id)
        }
    }

    // Delikatne pulsowanie kuli
    val pulse = rememberInfiniteTransition(label = "orbPulse")
    val pulseScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
        label = "pulseScale"
    )

    // Kula przesuwa się kilka razy w lewo i w prawo
    fun playShakeAnimation() {
        scope.launch {
            repeat(4) { i ->
                shakeOffset.animateTo(if (i % 2 == 0) -10f else 10f, tween(60))
            }
            shakeOffset.animateTo(0f, tween(60))
        }
    }

    // Losowanie po kliknięciu kuli lub przycisku
    fun runShake() {
        playShakeAnimation()
        viewModel.shake()
    }

    LaunchedEffect(Unit) {
        // Potrząśnięcie telefonem: ViewModel już losuje, tu tylko animacja
        viewModel.shakeEvents.collect {
            playShakeAnimation()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(MsAmber.copy(alpha = 0.16f), MsBg),
                    radius = 700f
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .padding(bottom = 78.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                MsTextButton(text = "← Wróć", onClick = onBack)
            }

            Spacer(modifier = Modifier.height(12.dp))
            BrandLabel()
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Movie Shaker",
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                color = MsInk
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (viewModel.accelerometerAvailable) {
                    "Potrząśnij telefonem — wylosujemy film z TMDb."
                } else {
                    "Brak akcelerometru — użyj przycisku lub tapnij orb."
                },
                fontFamily = Outfit,
                fontSize = 14.sp,
                color = MsInkSoft,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            )

            Spacer(modifier = Modifier.height(28.dp))

            Box(
                modifier = Modifier
                    .size(140.dp)
                    .graphicsLayer {
                        translationX = shakeOffset.value
                        rotationZ = shakeOffset.value * 0.6f
                    }
                    .scale(pulseScale)
                    .shadow(16.dp, CircleShape, ambientColor = MsAmber.copy(0.2f), spotColor = MsAmber.copy(0.2f))
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color.White, Color(0xFFFFE8C2))))
                    .border(1.dp, Color(0xFFF0D4A8), CircleShape)
                    .clickable { runShake() },
                contentAlignment = Alignment.Center
            ) {
                Text("⟳", fontSize = 40.sp, color = MsAmber)
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "lub tapnij orb / przycisk, żeby wylosować",
                fontFamily = Outfit,
                fontSize = 12.sp,
                color = MsInkSoft
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Wynik losowania: ładowanie, film, błąd albo brak sieci
            when (val state = uiState) {
                ShakerUiState.Idle -> Unit

                ShakerUiState.Loading -> {
                    CircularProgressIndicator(color = MsAmber)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Losuję film z TMDb…",
                        fontFamily = Outfit,
                        color = MsInkSoft,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }

                is ShakerUiState.Success -> {
                    PickedMovieCard(movie = state.movie)
                    Spacer(modifier = Modifier.height(10.dp))
                    if (addedToShelf) {
                        Text(
                            text = "Dodano do półki",
                            fontFamily = Outfit,
                            fontWeight = FontWeight.SemiBold,
                            color = MsTeal,
                            fontSize = 13.sp
                        )
                    } else {
                        MsGhostButton(
                            text = "Dodaj do półki",
                            onClick = viewModel::addPickedToShelf,
                            modifier = Modifier.fillMaxWidth(0.85f)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                is ShakerUiState.Error -> {
                    Text(
                        text = state.message,
                        fontFamily = Outfit,
                        color = MsDanger,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }

                ShakerUiState.NoConnection -> {
                    Text(
                        text = "Brak połączenia — Shaker potrzebuje internetu do TMDb.",
                        fontFamily = Outfit,
                        color = MsInkSoft,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }

            MsPrimaryButton(
                text = "Wylosuj teraz",
                onClick = { runShake() },
                modifier = Modifier.fillMaxWidth(0.7f)
            )
        }

        MovieShelfBottomBar(
            active = BottomTab.SHAKER,
            onShelf = onOpenShelf,
            onShaker = {},
            onAdd = onOpenSearch,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

/** Karta z wylosowanym filmem */
@Composable
private fun PickedMovieCard(movie: Movie) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MsBgElevated, RoundedCornerShape(18.dp))
            .border(1.dp, MsLine, RoundedCornerShape(18.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val url = movie.posterUrl()
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = movie.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(44.dp)
                    .height(62.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MsLine)
            )
        } else {
            PosterPlaceholder(styleIndex = movie.tmdbId % 6, width = 44.dp, height = 62.dp)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "NA DZIŚ WIECZÓR",
                fontFamily = Outfit,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                letterSpacing = 0.8.sp,
                color = MsTeal
            )
            Text(
                text = movie.title,
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                color = MsInk,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            movie.year?.let { year ->
                Text(
                    text = year,
                    fontFamily = Outfit,
                    fontSize = 13.sp,
                    color = MsInkSoft
                )
            }
        }
    }
}
