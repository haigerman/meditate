package io.github.haigerman.meditate

import io.github.haigerman.meditate.audio.sounds.BinauralBeat
import io.github.haigerman.meditate.audio.sounds.BinauralParams
import org.junit.Assert.assertEquals
import org.junit.Test

class BinauralBeatTest {
    private fun frequency(buf: FloatArray, sr: Int): Double {
        var crossings = 0
        for (i in 1 until buf.size) if (buf[i - 1] < 0f && buf[i] >= 0f) crossings++
        return crossings.toDouble() * sr / buf.size
    }

    @Test
    fun linksUndRechtsUmDieDifferenzVersetzt() {
        val sr = 48000
        val params = BinauralParams().apply { carrier = 200f; beat = 6f }
        val gen = BinauralBeat(sr, params)
        val l = FloatArray(sr * 10)
        val r = FloatArray(sr * 10)
        gen.render(l, r, l.size)
        assertEquals(197.0, frequency(l, sr), 0.3)
        assertEquals(203.0, frequency(r, sr), 0.3)
    }

    @Test
    fun gleitetWeichZuNeuenWerten() {
        val sr = 48000
        val params = BinauralParams().apply { carrier = 200f; beat = 6f }
        val gen = BinauralBeat(sr, params)
        val l = FloatArray(sr)
        val r = FloatArray(sr)
        gen.render(l, r, sr)
        params.carrier = 400f
        params.beat = 2f
        gen.render(l, r, sr) // Gleitphase
        var maxStep = 0f
        // kein Sprung größer als ein Sinusschritt bei 400 Hz erlaubt
        for (i in 1 until sr) maxStep = maxOf(maxStep, kotlin.math.abs(l[i] - l[i - 1]))
        assert(maxStep < 0.06f * 2 * Math.PI.toFloat() * 410 / sr * 1.1f)
        val l2 = FloatArray(sr * 10)
        val r2 = FloatArray(sr * 10)
        gen.render(l2, r2, l2.size)
        assertEquals(399.0, frequency(l2, sr), 0.3)
        assertEquals(401.0, frequency(r2, sr), 0.3)
    }
}
