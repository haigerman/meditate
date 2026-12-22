package io.github.haigerman.meditate.audio.sounds

import io.github.haigerman.meditate.audio.dsp.TWO_PI
import kotlin.math.exp
import kotlin.math.sin

/** Von der Oberfläche gesetzte Einstellungen; der Audio-Thread liest sie laufend. */
class BinauralParams {
    /** Trägerfrequenz (Mitte zwischen linkem und rechtem Ton) in Hz. */
    @Volatile
    var carrier = DEFAULT_CARRIER

    /** Frequenzunterschied zwischen links und rechts = wahrgenommener Schlag in Hz. */
    @Volatile
    var beat = DEFAULT_BEAT

    companion object {
        const val MIN_CARRIER = 100f
        const val MAX_CARRIER = 600f
        const val DEFAULT_CARRIER = 200f
        const val MIN_BEAT = 0.5f
        const val MAX_BEAT = 30f
        const val DEFAULT_BEAT = 6f
    }
}

/**
 * Binaurale Schwebung: links ein Sinus mit `Träger − Differenz/2`, rechts mit
 * `Träger + Differenz/2`. Das Gehirn nimmt die Differenz als langsames Pulsieren wahr –
 * das funktioniert nur mit Kopfhörern, weil jedes Ohr nur seinen Ton hören darf.
 * Änderungen an den Reglern gleiten weich, damit nichts knackt.
 */
class BinauralBeat(private val sr: Int, private val params: BinauralParams) : SoundGenerator {
    private var phaseL = 0.0
    private var phaseR = 0.0
    private var carrier = params.carrier.toDouble()
    private var beat = params.beat.toDouble()

    // Gleiten mit ca. 0,3 s Zeitkonstante
    private val glide = 1.0 - exp(-1.0 / (0.3 * sr))

    override fun render(left: FloatArray, right: FloatArray, frames: Int) {
        val targetCarrier = params.carrier.toDouble()
        val targetBeat = params.beat.toDouble()
        for (i in 0 until frames) {
            carrier += (targetCarrier - carrier) * glide
            beat += (targetBeat - beat) * glide
            phaseL += TWO_PI * (carrier - beat / 2) / sr
            phaseR += TWO_PI * (carrier + beat / 2) / sr
            if (phaseL > TWO_PI) phaseL -= TWO_PI
            if (phaseR > TWO_PI) phaseR -= TWO_PI
            left[i] = sin(phaseL).toFloat() * LEVEL
            right[i] = sin(phaseR).toFloat() * LEVEL
        }
    }

    private companion object {
        // reine Sinustöne wirken lauter als Geräusche gleicher Energie – daher eher leise
        const val LEVEL = 0.06f
    }
}
