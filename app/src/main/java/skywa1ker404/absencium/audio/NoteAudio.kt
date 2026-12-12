package skywa1ker404.absencium.audio

import android.media.MediaPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The recording that is loaded: its file and whether it is playing right now. */
data class NoteAudioState(val file: String, val playing: Boolean)

/**
 * One player for the recordings inside notes, kept at app level so a recording keeps playing when reading is minimised and the
 * miniplayer can pause or resume it. Only one recording is loaded at a time. Everything stays on this phone.
 */
class NoteAudio {
    private var player: MediaPlayer? = null
    private val _state = MutableStateFlow<NoteAudioState?>(null)
    val state: StateFlow<NoteAudioState?> = _state.asStateFlow()

    /** Plays [file] from the start, or pauses / resumes it when it is already the loaded recording. */
    fun toggle(file: String) {
        val current = _state.value
        if (current != null && current.file == file) {
            if (current.playing) pause() else resume()
            return
        }
        stop()
        val mp = runCatching {
            MediaPlayer().apply {
                setDataSource(file)
                prepare()
                setOnCompletionListener { stop() }
                start()
            }
        }.getOrNull() ?: return
        player = mp
        _state.value = NoteAudioState(file, true)
    }

    fun pause() {
        val current = _state.value ?: return
        runCatching { player?.pause() }
        _state.value = current.copy(playing = false)
    }

    fun resume() {
        val current = _state.value ?: return
        runCatching { player?.start() }
        _state.value = current.copy(playing = true)
    }

    /** Pauses or resumes whatever is loaded, for the miniplayer button. */
    fun togglePlayback() {
        val current = _state.value ?: return
        if (current.playing) pause() else resume()
    }

    fun stop() {
        runCatching { player?.release() }
        player = null
        _state.value = null
    }
}
