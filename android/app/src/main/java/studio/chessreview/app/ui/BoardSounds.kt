package studio.chessreview.app.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import studio.chessreview.app.R

/**
 * Tiny synthesized board-sound player (move / capture / castle / check /
 * promote / select / illegal), modelled on the local-WAV SoundPool setup
 * used by public Compose chess-review apps (e.g. Pha4tom/ChessLens) but
 * with sounds synthesized for this project. Sounds are short generated
 * WAVs in res/raw, so playback is instant and works offline.
 */
class BoardSoundPlayer(context: Context) {

    enum class Kind { SELECT, MOVE, CAPTURE, CASTLE, CHECK, PROMOTE, ILLEGAL }

    private val pool: SoundPool
    private val soundIds = mutableMapOf<Kind, Int>()
    private val loadedIds = mutableSetOf<Int>()

    @Volatile
    var enabled: Boolean = true

    init {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        pool = SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(attributes)
            .build()
        pool.setOnLoadCompleteListener { _, soundId, _ -> loadedIds += soundId }
        val appContext = context.applicationContext
        soundIds[Kind.SELECT] = pool.load(appContext, R.raw.board_select, 1)
        soundIds[Kind.MOVE] = pool.load(appContext, R.raw.board_move, 1)
        soundIds[Kind.CAPTURE] = pool.load(appContext, R.raw.board_capture, 1)
        soundIds[Kind.CASTLE] = pool.load(appContext, R.raw.board_castle, 1)
        soundIds[Kind.CHECK] = pool.load(appContext, R.raw.board_check, 1)
        soundIds[Kind.PROMOTE] = pool.load(appContext, R.raw.board_promote, 1)
        soundIds[Kind.ILLEGAL] = pool.load(appContext, R.raw.board_illegal, 1)
    }

    fun play(kind: Kind) {
        if (!enabled) return
        val id = soundIds[kind] ?: return
        if (id == 0 || id !in loadedIds) return
        try {
            pool.play(id, 1f, 1f, 0, 0, 1f)
        } catch (_: Exception) {
            // Audio is best-effort; never let a sound failure break the UI.
        }
    }

    fun release() {
        try {
            pool.release()
        } catch (_: Exception) {
        }
    }
}
