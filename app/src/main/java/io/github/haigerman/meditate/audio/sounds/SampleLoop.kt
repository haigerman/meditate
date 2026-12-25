package io.github.haigerman.meditate.audio.sounds

import io.github.haigerman.meditate.audio.Pcm
import io.github.haigerman.meditate.audio.SampleProvider
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Spielt eine Aufnahme als nahtlose Endlosschleife: Die letzten [crossfade] Sekunden
 * werden mit gleichbleibender Leistung (cos/sin) in den Anfang übergeblendet, danach
 * läuft die Wiedergabe direkt hinter dem Überblendbereich weiter. So gibt es weder
 * einen Sprung noch eine Lautstärkedelle an der Nahtstelle.
 *
 * [trimStart]/[trimEnd] schneiden zusätzlich ein paar Millisekunden am Dateianfang
 * und -ende ab (MP3-Kodierer füllen dort mit Stille auf).
 */
class SampleLoop(
    private val sr: Int,
    private val samples: SampleProvider,
    private val name: String,
    private val crossfade: Float = 3f,
    private val trimStart: Float = 0.1f,
    private val trimEnd: Float = 0.1f,
) : SoundGenerator {
    private var pcm: Pcm? = null
    private var a = 0          // Schleifenanfang (Frame)
    private var b = 0          // Schleifenende (Frame)
    private var xf = 0         // Überblendlänge in Frames
    private var pos = 0

    /** Länge einer Runde in Sekunden (nur für Tests), 0 solange nicht geladen. */
    internal val loopSeconds: Float get() = if (pcm == null) 0f else (b - a - xf).toFloat() / sr

    private fun start(p: Pcm) {
        val frames = p.data.size / 2
        a = (trimStart * sr).toInt().coerceIn(0, frames / 4)
        b = (frames - (trimEnd * sr).toInt()).coerceAtLeast(a + 2)
        xf = (crossfade * sr).toInt().coerceAtMost((b - a) / 3)
        pos = a + xf
        pcm = p
    }

    override fun render(left: FloatArray, right: FloatArray, frames: Int) {
        val p = pcm ?: samples.get(name)?.also { start(it) }
        if (p == null) {
            left.fill(0f, 0, frames); right.fill(0f, 0, frames)
            return
        }
        val d = p.data
        val xfStart = b - xf
        for (i in 0 until frames) {
            var l = d[pos * 2] * SCALE
            var r = d[pos * 2 + 1] * SCALE
            if (pos >= xfStart) {
                val k = pos - xfStart            // 0 … xf-1
                val t = (k + 0.5f) / xf * (PI.toFloat() / 2)
                val out = cos(t)
                val inn = sin(t)
                val h = a + k
                l = l * out + d[h * 2] * SCALE * inn
                r = r * out + d[h * 2 + 1] * SCALE * inn
            }
            left[i] = l
            right[i] = r
            pos++
            if (pos >= b) pos = a + xf
        }
    }

    private companion object {
        const val SCALE = 1f / 32768f
    }
}
