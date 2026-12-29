package studio.chessreview.app.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import studio.chessreview.app.R
import kotlin.random.Random

/**
 * Board-sound player (move / capture / castle / check / promote / select /
 * illegal), mapped to the usual board-sound events (move-self / capture /
 * castle / move-check / promote). Every bundled clip is cut from one CC0
 * recording of real chess pieces being set down on a board (see
 * THIRD_PARTY_NOTICES.md); `android/scripts/generate-board-sounds.py`
 * reproduces the cuts and mixes. Most events have two or more variants,
 * chosen at random without repeating the previous take, so stepping
 * through a game does not replay one identical knock. WAV clips avoid MP3
 * decoder delay so the knock lands with the piece instead of after it.
 */
class BoardSoundPlayer(context: Context) {

    enum class Kind { SELECT, MOVE, CAPTURE, CASTLE, CHECK, PROMOTE, ILLEGAL }

    private val pool: SoundPool
    private val soundIds = mutableMapOf<Kind, List<Int>>()
    private val loadedIds = mutableSetOf<Int>()
    private val lastPlayedId = mutableMapOf<Kind, Int>()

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
        fun load(kind: Kind, vararg resources: Int) {
            soundIds[kind] = resources.map { pool.load(appContext, it, 1) }
        }
        load(
            Kind.MOVE,
            R.raw.board_move,
            R.raw.board_move_2,
            R.raw.board_move_3,
            R.raw.board_move_4
        )
        load(Kind.SELECT, R.raw.board_select, R.raw.board_select_2)
        load(Kind.CAPTURE, R.raw.board_capture, R.raw.board_capture_2)
        load(Kind.CASTLE, R.raw.board_castle, R.raw.board_castle_2)
        load(Kind.CHECK, R.raw.board_check, R.raw.board_check_2)
        load(Kind.PROMOTE, R.raw.board_promote, R.raw.board_promote_2)
        load(Kind.ILLEGAL, R.raw.board_illegal)
    }

    fun play(kind: Kind) {
        if (!enabled || released) return
        val available = soundIds[kind].orEmpty().filter { it != 0 && it in loadedIds }
        if (available.isEmpty()) return

        // Rotate through the real takes and avoid playing the same one twice
        // in a row. This matters most while stepping through a review.
        val previousId = lastPlayedId[kind]
        val choices = if (available.size > 1 && previousId != null) {
            available.filter { it != previousId }
        } else {
            available
        }
        val id = choices[Random.nextInt(choices.size)]
        lastPlayedId[kind] = id

        // The select clips are already quiet; keep the special cues from
        // jumping out of the mix. Very small pitch variation keeps repeated
        // takes natural without turning the wooden knocks into effects.
        val volume = when (kind) {
            Kind.SELECT -> 0.85f
            Kind.CHECK -> 0.92f
            Kind.ILLEGAL -> 0.9f
            else -> 1f
        }
        val rate = when (kind) {
            Kind.MOVE, Kind.CAPTURE, Kind.SELECT -> 0.985f + Random.nextFloat() * 0.03f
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
