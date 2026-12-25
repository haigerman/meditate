package io.github.haigerman.meditate

import io.github.haigerman.meditate.audio.Pcm
import io.github.haigerman.meditate.audio.SampleProvider
import io.github.haigerman.meditate.audio.sounds.SampleLoop
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

class SampleLoopTest {
    private val sr = 48000

    /** Testsignal mit hartem Sprung zwischen Ende und Anfang – den muss die Schleife glätten. */
    private fun pcm(seconds: Int): Pcm {
        val n = sr * seconds
        val d = ShortArray(n * 2)
        val rng = java.util.Random(1)
        for (i in 0 until n) {
            val ramp = i.toFloat() / n                       // Pegel wächst bis zum Ende
            val v = (sin(i * 0.05) * 3000 * (0.3 + ramp) + rng.nextGaussian() * 300).toInt()
            d[i * 2] = v.toShort(); d[i * 2 + 1] = (-v).toShort()
        }
        return Pcm(d, sr)
    }

    @Test
    fun nahtstelleOhneSprungUndOhneLautstaerkeloch() {
        val p = pcm(20)
        val loop = SampleLoop(sr, SampleProvider { p }, "x", crossfade = 3f)
        val l = FloatArray(sr * 60)
        val r = FloatArray(sr * 60)
        loop.render(l, r, l.size)
        val loopLen = loop.loopSeconds
        assertTrue("Schleife $loopLen s", loopLen in 16f..17f)

        // größter Sprung zwischen zwei Samples – an der Naht nicht größer als sonst
        var maxStep = 0f
        for (i in 1 until l.size) maxStep = maxOf(maxStep, abs(l[i] - l[i - 1]))
        val typical = 0.05f * 3000 * 1.3f / 32768f + 6 * 300f / 32768f
        assertTrue("Sprung $maxStep", maxStep < typical * 1.5f)

        // kein Signal-Ausfall: RMS je 0,5 s bleibt über einem Mindestpegel
        val win = sr / 2
        var minRms = Float.MAX_VALUE
        for (s in 0 until l.size - win step win) {
            var sum = 0.0
            for (i in s until s + win) sum += l[i] * l[i]
            minRms = minOf(minRms, sqrt(sum / win).toFloat())
        }
        assertTrue("min RMS $minRms", minRms > 0.02f)
    }
}
