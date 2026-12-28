package studio.chessreview.app.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import studio.chessreview.app.R
import kotlin.random.Random

/**
 * Board-sound player (move / capture / castle / check / promote / select /
 * illegal), mapped to the usual board-sound events. The move, capture and
 * castling clips are real wooden-piece recordings from PyChess
 * (GPL-3.0; mov2/capture2/castle, trimmed and levelled for this app) and
 * the check clip is from the Lichess "sfx" sound theme by Enigmahack
 * (AGPL-3.0-or-later; see THIRD_PARTY_NOTICES.md, LICENSE and AGPL-3.0.txt).
 * Promote reuses the check clip, select is the move knock quieter, and the
 * illegal-move thud is synthesized for this project (res/raw/board_illegal.wav).
 * WAV clips for move/capture/castle avoid MP3 decoder delay so the knock
 * lands with the piece instead of after it.
 */
class BoardSoundPlayer(context: Context) {

    enum class Kind { SELECT, MOVE, CAPTURE, CASTLE, CHECK, PROMOTE, ILLEGAL }

    private val pool: SoundPool
    private val soundIds = mutableMapOf<Kind, Int>()
    private val loadedIds = mutableSetOf<Int>()

    @Volatile
    private var released = false

    @Volatile
    var enabled: Boolean = true

    init {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        pool = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(attributes)
            .build()
        pool.setOnLoadCompleteListener { _, soundId, _ -> loadedIds += soundId }
        val appContext = context.applicationContext
        val moveId = pool.load(appContext, R.raw.board_move, 1)
        val checkId = pool.load(appContext, R.raw.board_check, 1)
        soundIds[Kind.MOVE] = moveId
        soundIds[Kind.SELECT] = moveId
        soundIds[Kind.CAPTURE] = pool.load(appContext, R.raw.board_capture, 1)
        soundIds[Kind.CASTLE] = pool.load(appContext, R.raw.board_castle, 1)
        soundIds[Kind.CHECK] = checkId
        soundIds[Kind.PROMOTE] = checkId
        soundIds[Kind.ILLEGAL] = pool.load(appContext, R.raw.board_illegal, 1)
    }

    fun play(kind: Kind) {
        if (!enabled || released) return
        val id = soundIds[kind] ?: return
        if (id == 0 || id !in loadedIds) return
        val volume = if (kind == Kind.SELECT) 0.4f else 1f
        // A little pitch variation stops repeated knocks sounding looped.
        val rate = when (kind) {
            Kind.MOVE, Kind.CAPTURE, Kind.SELECT -> 0.97f + Random.nextFloat() * 0.06f
            Kind.CHECK, Kind.PROMOTE -> 0.99f + Random.nextFloat() * 0.02f
            Kind.CASTLE, Kind.ILLEGAL -> 1f
        }
        try {
            pool.play(id, volume, volume, 0, 0, rate)
        } catch (_: Exception) {
            // Audio is best-effort; never let a sound failure break the UI.
        }
    }

    fun release() {
        released = true
        try {
            pool.release()
        } catch (_: Exception) {
        }
    }
}
