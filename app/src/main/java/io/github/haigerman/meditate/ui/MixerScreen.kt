package io.github.haigerman.meditate.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.haigerman.meditate.audio.sounds.BinauralParams
import io.github.haigerman.meditate.data.MixRepository
import io.github.haigerman.meditate.data.MixState
import io.github.haigerman.meditate.data.SoundItem
import kotlinx.coroutines.delay
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

private val timerOptions = listOf(0, 10, 20, 30, 45, 60, 90)

@Composable
fun MixerScreen(onPlayPause: () -> Unit) {
    val state by MixRepository.state.collectAsStateWithLifecycle()

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Night, DeepTeal))),
    ) {
        Column(Modifier.fillMaxSize()) {
            Header(Modifier.statusBarsPadding())
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(state.sounds.filter { it.id != MixState.BINAURAL_ID }, key = { it.id }) { item ->
                    SoundCard(
                        item = item,
                        on = state.isOn(item.id),
                        volume = state.volume(item.id),
                        onToggle = { MixRepository.toggle(item.id) },
                        onVolume = { MixRepository.setVolume(item.id, it) },
                    )
                }
                item(key = MixState.BINAURAL_ID) { BinauralCard(state) }
                item(key = "credits") { CreditsSection() }
            }
            BottomPanel(state, onPlayPause, Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun Header(modifier: Modifier = Modifier) {
    Column(modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 8.dp)) {
        Text("Meditate", fontSize = 30.sp, fontWeight = FontWeight.Light, color = MaterialTheme.colorScheme.onSurface)
        Text(
            "Wähle die Klänge für deine Mischung",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SoundCard(
    item: SoundItem,
    on: Boolean,
    volume: Float,
    onToggle: () -> Unit,
    onVolume: (Float) -> Unit,
) {
    val bg by animateColorAsState(if (on) CardOn else Card.copy(alpha = 0.7f), label = "bg")
    Surface(
        color = bg,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onToggle),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (on) Sand.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.06f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(item.emoji, fontSize = 22.sp)
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(item.title, fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurface)
                    Text(item.subtitle, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = on,
                    onCheckedChange = { onToggle() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Night,
                        checkedTrackColor = Sand,
                    ),
                )
            }
            AnimatedVisibility(
                visible = on,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                    Text("🔈", fontSize = 13.sp)
                    Slider(
                        value = volume,
                        onValueChange = onVolume,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = Sand,
                            activeTrackColor = Sand,
                            inactiveTrackColor = Color.White.copy(alpha = 0.15f),
                        ),
                    )
                    Text("🔊", fontSize = 13.sp)
                }
            }
        }
    }
}

/** Schieber-Position 0..1 ↔ Differenz in Hz, logarithmisch – so ist der Delta-/Theta-Bereich fein einstellbar. */
private fun beatFromPos(p: Float) =
    BinauralParams.MIN_BEAT * (BinauralParams.MAX_BEAT / BinauralParams.MIN_BEAT).pow(p)

private fun posFromBeat(b: Float) =
    ln(b / BinauralParams.MIN_BEAT) / ln(BinauralParams.MAX_BEAT / BinauralParams.MIN_BEAT)

private fun roundBeat(b: Float) = if (b < 10f) (b * 10f).roundToInt() / 10f else b.roundToInt().toFloat()

private fun brainwave(beat: Float) = when {
    beat < 4f -> "Delta · Tiefschlaf"
    beat < 8f -> "Theta · tiefe Entspannung"
    beat < 13f -> "Alpha · entspannt wach"
    else -> "Beta · aktiv, wach"
}

private data class BinauralPreset(val label: String, val carrier: Float, val beat: Float)

private val binauralPresets = listOf(
    BinauralPreset("Einschlafen", 200f, 3f),
    BinauralPreset("Meditation", 200f, 6f),
    BinauralPreset("Entspannen", 250f, 10f),
)

@Composable
private fun BinauralCard(state: MixState) {
    val id = MixState.BINAURAL_ID
    val on = state.isOn(id)
    val bg by animateColorAsState(if (on) CardOn else Card.copy(alpha = 0.7f), label = "bg")
    Surface(
        color = bg,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { MixRepository.toggle(id) },
            ) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (on) Sand.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.06f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("🎧", fontSize = 22.sp)
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Binaural", fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "${state.binauralCarrier.roundToInt()} Hz · ${fmtHz(state.binauralBeat)} Schwebung",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = on,
                    onCheckedChange = { MixRepository.toggle(id) },
                    colors = SwitchDefaults.colors(checkedThumbColor = Night, checkedTrackColor = Sand),
                )
            }

            Spacer(Modifier.height(8.dp))
            LabeledSlider(
                label = "Trägerfrequenz",
                value = "${state.binauralCarrier.roundToInt()} Hz",
                position = (state.binauralCarrier - BinauralParams.MIN_CARRIER) /
                    (BinauralParams.MAX_CARRIER - BinauralParams.MIN_CARRIER),
                onChange = { p ->
                    val c = BinauralParams.MIN_CARRIER + p * (BinauralParams.MAX_CARRIER - BinauralParams.MIN_CARRIER)
                    MixRepository.setBinaural((c / 5f).roundToInt() * 5f, state.binauralBeat)
                },
            )
            LabeledSlider(
                label = "Differenz",
                value = "${fmtHz(state.binauralBeat)} · ${brainwave(state.binauralBeat)}",
                position = posFromBeat(state.binauralBeat),
                onChange = { p -> MixRepository.setBinaural(state.binauralCarrier, roundBeat(beatFromPos(p))) },
            )
            LabeledSlider(
                label = "Lautstärke",
                value = "${(state.volume(id) * 100).roundToInt()} %",
                position = state.volume(id),
                onChange = { MixRepository.setVolume(id, it) },
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                binauralPresets.forEach { p ->
                    val selected = state.binauralCarrier == p.carrier && state.binauralBeat == p.beat
                    FilterChip(
                        selected = selected,
                        onClick = { MixRepository.setBinaural(p.carrier, p.beat) },
                        label = { Text(p.label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Sand,
                            selectedLabelColor = Night,
                        ),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            HintLine("😴", "Einschlafen", "Delta 1–4 Hz Differenz, z. B. 3 Hz bei 200–250 Hz Träger")
            HintLine("🧘", "Tiefe Entspannung, Meditation", "Theta 4–8 Hz, z. B. 6 Hz bei ca. 200 Hz")
            HintLine("🌿", "Entspannt & wach", "Alpha 8–12 Hz, z. B. 10 Hz bei 200–400 Hz")
            Text(
                "Träger am besten zwischen 200 und 400 Hz (deutlich unter 1000 Hz), " +
                    "Differenz unter 30 Hz – darüber hört man zwei getrennte Töne. " +
                    "Wirkt nur mit Kopfhörern, leise einstellen. " +
                    "Die Studienlage ist noch dünn, die Wirkung ist individuell.",
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

private fun fmtHz(b: Float): String {
    val r = roundBeat(b)
    return if (r == r.roundToInt().toFloat()) "${r.roundToInt()} Hz" else "${"%.1f".format(r).replace('.', ',')} Hz"
}

@Composable
private fun LabeledSlider(label: String, value: String, position: Float, onChange: (Float) -> Unit) {
    Column(Modifier.padding(top = 2.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
            Text(value, fontSize = 13.sp, color = Sand)
        }
        Slider(
            value = position.coerceIn(0f, 1f),
            onValueChange = onChange,
            colors = SliderDefaults.colors(
                thumbColor = Sand,
                activeTrackColor = Sand,
                inactiveTrackColor = Color.White.copy(alpha = 0.15f),
            ),
        )
    }
}

@Composable
private fun HintLine(emoji: String, title: String, text: String) {
    Row(Modifier.padding(vertical = 2.dp)) {
        Text(emoji, fontSize = 13.sp, modifier = Modifier.width(24.dp))
        Column {
            Text(title, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
            Text(text, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private data class Credit(val sound: String, val title: String, val author: String, val url: String, val license: String, val changes: String)

private val credits = listOf(
    Credit(
        "🦜 Regenwald", "Daintree Rainforrest Birds 4.wav", "digifishmusic",
        "https://freesound.org/s/38562/", "Attribution 4.0 (CC BY 4.0)",
        "Geändert: gekürzt, gefiltert, lauter gemacht, als nahtlose Schleife überblendet.",
    ),
    Credit(
        "💧 Wasser", "mountain stream", "piermic",
        "https://freesound.org/s/376192/", "CC0 (gemeinfrei)",
        "Gefiltert und lautstärkeangepasst.",
    ),
    Credit(
        "🌲 Wald", "bird song", "f1tz",
        "https://freesound.org/s/795995/", "CC0 (gemeinfrei)",
        "Gekürzt, gefiltert, lauter gemacht.",
    ),
)

private const val CC_BY_URL = "https://creativecommons.org/licenses/by/4.0/"

@Composable
private fun CreditsSection() {
    var open by remember { mutableStateOf(false) }
    val uri = LocalUriHandler.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            if (open) "Quellen & Lizenzen ▴" else "Quellen & Lizenzen ▾",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable { open = !open }
                .padding(horizontal = 12.dp, vertical = 8.dp),
        )
        AnimatedVisibility(
            visible = open,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Surface(
                color = Card.copy(alpha = 0.7f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    credits.forEach { c ->
                        Column {
                            Text(c.sound, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                "„${c.title}“ von ${c.author}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                c.url,
                                fontSize = 12.sp,
                                color = Mist,
                                modifier = Modifier.clickable { uri.openUri(c.url) },
                            )
                            Text(
                                "Lizenz: ${c.license}",
                                fontSize = 12.sp,
                                color = if (c.license.startsWith("Attribution")) Mist else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = if (c.license.startsWith("Attribution")) Modifier.clickable { uri.openUri(CC_BY_URL) } else Modifier,
                            )
                            Text(c.changes, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f))
                        }
                    }
                    Text(
                        "Alle übrigen Klänge werden live in der App erzeugt.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomPanel(state: MixState, onPlayPause: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .background(Night.copy(alpha = 0.85f))
            .padding(top = 12.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "Schlaf-Timer",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 4.dp),
        ) {
            items(timerOptions) { m ->
                FilterChip(
                    selected = state.timerMinutes == m,
                    onClick = { MixRepository.setTimer(m) },
                    label = { Text(if (m == 0) "Aus" else "$m Min") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Sand.copy(alpha = 0.25f),
                        selectedLabelColor = Sand,
                    ),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        PlayButton(playing = state.playing, onClick = onPlayPause)
        Spacer(Modifier.height(8.dp))
        TimerText(state)
    }
}

@Composable
private fun TimerText(state: MixState) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.timerEndsAt, state.playing) {
        while (state.playing && state.timerEndsAt > 0) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    val text = when {
        state.playing && state.timerEndsAt > 0 -> {
            val rem = ((state.timerEndsAt - now) / 1000).coerceAtLeast(0)
            "Endet in %d:%02d".format(rem / 60, rem % 60)
        }
        state.playing -> "Läuft endlos"
        state.enabled.isEmpty() -> "Wähle mindestens einen Klang"
        else -> "Tippe zum Starten"
    }
    Text(text, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun PlayButton(playing: Boolean, onClick: () -> Unit) {
    val breath = rememberInfiniteTransition(label = "breath")
    // langsames "Atmen" (4 s ein, 4 s aus), solange die Wiedergabe läuft
    val pulse by breath.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4000), RepeatMode.Reverse),
        label = "pulse",
    )
    Box(
        Modifier
            .size(96.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2
            if (playing) {
                drawCircle(Mist.copy(alpha = 0.10f + 0.12f * pulse), radius = r * (0.82f + 0.18f * pulse))
            }
            drawCircle(Sand, radius = r * 0.68f)
            drawCircle(Sand.copy(alpha = 0.4f), radius = r * 0.78f, style = Stroke(width = 2.dp.toPx()))
            val c = center
            if (playing) {
                val w = r * 0.12f
                val h = r * 0.46f
                drawRoundRect(
                    Night, topLeft = Offset(c.x - w * 1.9f, c.y - h / 2),
                    size = androidx.compose.ui.geometry.Size(w * 1.2f, h),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(w / 2),
                )
                drawRoundRect(
                    Night, topLeft = Offset(c.x + w * 0.7f, c.y - h / 2),
                    size = androidx.compose.ui.geometry.Size(w * 1.2f, h),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(w / 2),
                )
            } else {
                val s = r * 0.42f
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(c.x - s * 0.45f, c.y - s * 0.6f)
                    lineTo(c.x + s * 0.65f, c.y)
                    lineTo(c.x - s * 0.45f, c.y + s * 0.6f)
                    close()
                }
                drawPath(path, Night)
            }
        }
    }
}
