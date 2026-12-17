package com.movieshelf.app.ui.edit

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.movieshelf.app.data.model.MovieStatus
import com.movieshelf.app.ui.components.BrandLabel
import com.movieshelf.app.ui.components.MsDangerButton
import com.movieshelf.app.ui.components.MsTextButton
import com.movieshelf.app.ui.components.ScreenTitle
import com.movieshelf.app.ui.theme.MsAmber
import com.movieshelf.app.ui.theme.MsBg
import com.movieshelf.app.ui.theme.MsBgElevated
import com.movieshelf.app.ui.theme.MsDanger
import com.movieshelf.app.ui.theme.MsInk
import com.movieshelf.app.ui.theme.MsInkSoft
import com.movieshelf.app.ui.theme.MsLine
import com.movieshelf.app.ui.theme.MsTeal
import com.movieshelf.app.ui.theme.MsTealSoft
import com.movieshelf.app.ui.theme.Outfit
import com.movieshelf.app.ui.theme.SpaceGrotesk

/** Edycja filmu: status, ocena, notatka, miejsce seansu i usuwanie */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditScreen(
    viewModel: EditViewModel,
    onCancel: () -> Unit,
    onSaved: () -> Unit,
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val movie by viewModel.movie.collectAsState()
    val saved by viewModel.saved.collectAsState()
    val deleted by viewModel.deleted.collectAsState()
    val gpsState by viewModel.gpsState.collectAsState()

    // Po udanym zapisie lub usunięciu zamykamy ekran
    LaunchedEffect(saved) { if (saved) onSaved() }
    LaunchedEffect(deleted) { if (deleted) onDeleted() }

    // Film jeszcze się wczytuje z bazy
    if (movie == null) {
        Column(
            modifier = modifier.fillMaxSize().background(MsBg),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator(color = MsAmber)
        }
        return
    }

    val m = movie!!
    val statuses = listOf("Do obejrzenia", "Obejrzany", "Ulubiony")
    // Pola formularza (jak useState). Trafiają do bazy dopiero po kliknięciu „Zapisz”
    var statusIndex by remember(m.id) {
        mutableIntStateOf(
            when {
                m.isFavorite -> 2
                m.status == MovieStatus.WATCHED -> 1
                else -> 0
            }
        )
    }
    // Film bez oceny zaczyna od 3
    var rating by remember(m.id) {
        mutableFloatStateOf(m.rating.coerceIn(1f, 5f).takeIf { m.rating > 0 } ?: 3f)
    }
    var note by remember(m.id) { mutableStateOf(m.note.orEmpty()) }
    var placeLabel by remember(m.id) { mutableStateOf(m.locationLabel.orEmpty()) }
    var lat by remember(m.id) { mutableStateOf(m.locationLat) }
    var lng by remember(m.id) { mutableStateOf(m.locationLng) }
    var gpsHint by remember(m.id) {
        mutableStateOf(
            when {
                m.locationLat != null && m.locationLng != null ->
                    "%.5f °N, %.5f °E".format(m.locationLat, m.locationLng)
                else -> "Użyj GPS, żeby zapisać miejsce oglądania."
            }
        )
    }

    // Systemowe okno z pytaniem o dostęp do lokalizacji
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.fetchGps()
        } else {
            viewModel.onPermissionDenied()
        }
    }

    // GPS: sukces/błąd aktualizuje pola; brak uprawnień → dialog systemowy
    LaunchedEffect(gpsState) {
        when (val state = gpsState) {
            is GpsUiState.Success -> {
                lat = state.lat
                lng = state.lng
                gpsHint = "%.5f °N, %.5f °E".format(state.lat, state.lng)
                if (placeLabel.isBlank() && !state.label.isNullOrBlank()) {
                    placeLabel = state.label
                }
            }
            is GpsUiState.Error -> {
                gpsHint = state.message
            }
            is GpsUiState.NeedsPermission -> {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
            else -> Unit
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MsBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 28.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MsTextButton(text = "← Anuluj", onClick = onCancel)
            MsTextButton(
                text = "Zapisz",
                onClick = {
                    // KROK 5: zapis całego formularza
                    viewModel.save(statusIndex, rating, note, placeLabel, lat, lng)
                },
                accent = true
            )
        }

        BrandLabel()
        Spacer(modifier = Modifier.height(4.dp))
        ScreenTitle("Edycja")
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = m.title,
            fontFamily = Outfit,
            color = MsInkSoft,
            fontSize = 14.sp
        )
        Spacer(modifier = Modifier.height(16.dp))

        FieldLabel("Status")
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            statuses.forEachIndexed { index, label ->
                val active = index == statusIndex
                Text(
                    text = label,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) MsInk else MsBgElevated)
                        .border(1.dp, if (active) MsInk else MsLine, RoundedCornerShape(12.dp))
                        .clickable { statusIndex = index }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    color = if (active) MsBgElevated else MsInk,
                    fontFamily = Outfit,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        FieldLabel("Ocena (1–5)  ·  ${rating.toInt()}")
        // Suwak oceny od 1 do 5
        Slider(
            value = rating,
            onValueChange = { rating = it },
            valueRange = 1f..5f,
            steps = 3,
            colors = SliderDefaults.colors(
                thumbColor = MsAmber,
                activeTrackColor = MsAmber,
                inactiveTrackColor = MsLine
            )
        )

        Spacer(modifier = Modifier.height(8.dp))
        FieldLabel("Notatka")
        Spacer(modifier = Modifier.height(6.dp))
        TextField(
            value = note,
            onValueChange = { note = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Co zapamiętać po seansie…", color = MsInkSoft) },
            minLines = 3,
            shape = RoundedCornerShape(12.dp),
            colors = textFieldColors()
        )

        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MsTealSoft, RoundedCornerShape(18.dp))
                .border(1.dp, MsTeal.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Lokalizacja seansu",
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = MsInk
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = gpsHint,
                    fontFamily = Outfit,
                    fontSize = 12.sp,
                    color = if (gpsState is GpsUiState.Error) MsDanger else MsInkSoft
                )
            }
            // W trakcie pobierania lokalizacji kółko zamiast przycisku
            if (gpsState is GpsUiState.Loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    color = MsTeal,
                    strokeWidth = 3.dp
                )
            } else {
                Text(
                    text = "Pobierz GPS",
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(MsInk)
                        .clickable { viewModel.fetchGps() }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    color = MsBgElevated,
                    fontFamily = Outfit,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        FieldLabel("Etykieta miejsca")
        Spacer(modifier = Modifier.height(6.dp))
        TextField(
            value = placeLabel,
            onValueChange = { placeLabel = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("np. kanapa w salonie, Helios", color = MsInkSoft) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = textFieldColors()
        )

        Spacer(modifier = Modifier.height(18.dp))
        // KROK 5: usunięcie filmu, od razu i bez pytania o potwierdzenie
        MsDangerButton(text = "Usuń z półki", onClick = viewModel::delete)
    }
}

/** Podpis nad polem formularza */
@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text,
        fontFamily = Outfit,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        color = MsInkSoft
    )
}

/** Wspólne kolory pól tekstowych */
@Composable
private fun textFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = MsBgElevated,
    unfocusedContainerColor = MsBgElevated,
    focusedIndicatorColor = MsAmber,
    unfocusedIndicatorColor = MsLine,
    cursorColor = MsAmber,
    focusedTextColor = MsInk,
    unfocusedTextColor = MsInk
)
