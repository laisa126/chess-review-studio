package studio.chessreview.app.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import studio.chessreview.app.R

/**
 * Board-sound player (move / capture / castle / check / promote / select /
 * illegal). The move, capture and check clips are real wooden-piece
 * recordings from the Lichess "sfx" sound theme by Enigmahack
 * (AGPL-3.0-or-later; lila public/sound/sfx — see THIRD_PARTY_NOTICES.md
 * and AGPL-3.0.txt). Castling replays the move tok twice, select is the
 * move tok quieter, and the illegal-move thud is synthesized for this
 * project (res/raw/board_illegal.wav). Short clips in res/raw, so
 * playback is instant and works offline.
 */
class BoardSoundPlayer(context: Context) {

    enum class Kind { SELECT, MOVE, CAPTURE, CASTLE, CHECK, PROMOTE, ILLEGAL }

    private val pool: SoundPool
    private val soundIds = mutableMapOf<Kind, Int>()
    private val loadedIds = mutableSetOf<Int>()
    private val handler = Handler(Looper.getMainLooper())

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
            .setMaxStreams(4)
            .setAudioAttributes(attributes)
            .build()
        pool.setOnLoadCompleteListener { _, soundId, _ -> loadedIds += soundId }
        val appContext = context.applicationContext
        val moveId = pool.load(appContext, R.raw.board_move, 1)
        soundIds[Kind.MOVE] = moveId
        soundIds[Kind.CASTLE] = moveId
        soundIds[Kind.SELECT] = moveId
        soundIds[Kind.CAPTURE] = pool.load(appContext, R.raw.board_capture, 1)
        soundIds[Kind.CHECK] = pool.load(appContext, R.raw.board_check, 1)
        soundIds[Kind.PROMOTE] = pool.load(appContext, R.raw.board_promote, 1)
        soundIds[Kind.ILLEGAL] = pool.load(appContext, R.raw.board_illegal, 1)
    }

    fun play(kind: Kind) {
        if (!enabled || released) return
        val id = soundIds[kind] ?: return
        if (id == 0 || id !in loadedIds) return
        val volume = if (kind == Kind.SELECT) 0.45f else 1f
        try {
            pool.play(id, volume, volume, 0, 0, 1f)
            if (kind == Kind.CASTLE) {
                handler.postDelayed({
                    if (enabled && !released && id in loadedIds) {
                        try {
                            pool.play(id, 1f, 1f, 0, 0, 1f)
                        } catch (_: Exception) {
                        }
                    }
                }, 140)
            }
        } catch (_: Exception) {
            // Audio is best-effort; never let a sound failure break the UI.
        }
    }

    fun release() {
        released = true
        handler.removeCallbacksAndMessages(null)
        try {
            pool.release()
        } catch (_: Exception) {
        }
    }
}
