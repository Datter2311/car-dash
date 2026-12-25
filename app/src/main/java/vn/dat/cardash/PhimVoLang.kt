package vn.dat.cardash

import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Cho nút vô lăng / nút media điều khiển video YouTube trong launcher.
 * Trang web trong WebView không tự đăng ký với Android, nên phím bài tới / bài trước / dừng không biết gửi về đâu.
 */
class PhimVoLang(ctx: Context, private val yt: YouTube) {
    private val phien = MediaSession(ctx, "AutoDrive").apply {
        setCallback(object : MediaSession.Callback() {
            override fun onMediaButtonEvent(i: Intent): Boolean {
                @Suppress("DEPRECATION")
                val k: KeyEvent? = i.getParcelableExtra(Intent.EXTRA_KEY_EVENT)
                if (k?.action == KeyEvent.ACTION_DOWN) ghi(k.keyCode)
                return super.onMediaButtonEvent(i)
            }
            override fun onPlay() = yt.phat()
            override fun onPause() = yt.dung()
            override fun onStop() = yt.dung()
            override fun onSkipToNext() = yt.sau()
            override fun onSkipToPrevious() = yt.truoc()
            override fun onSeekTo(ms: Long) { val d = yt.trang.dai; if (d > 0) yt.tua(ms / 1000f / d) }
        })
    }
    private var tenCu = ""

    fun capNhat(t: YouTube.Trang) {
        phien.isActive = t.dangXem
        if (!t.dangXem) return
        phien.setPlaybackState(
            PlaybackState.Builder()
                .setActions(
                    PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_STOP or
                        PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SKIP_TO_PREVIOUS or PlaybackState.ACTION_SEEK_TO,
                )
                .setState(if (t.dangPhat) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED, (t.giay * 1000).toLong(), 1f, SystemClock.elapsedRealtime())
                .build(),
        )
        if (tenCu != t.ten + t.dai) {
            tenCu = t.ten + t.dai
            phien.setMetadata(
                MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, t.ten).putString(MediaMetadata.METADATA_KEY_ARTIST, t.kenh)
                    .putLong(MediaMetadata.METADATA_KEY_DURATION, (t.dai * 1000).toLong()).build(),
            )
        }
    }

    /** Phím tới thẳng launcher khi nó đang ở trước mặt. true = đã xử lý. */
    fun phim(e: KeyEvent): Boolean {
        if (!yt.trang.dangXem || (NhacState.dangPhat && !yt.trang.dangPhat)) return false   // đang nghe app nhạc khác thì để app đó nhận
        val lam: () -> Unit = when (e.keyCode) {
            KeyEvent.KEYCODE_MEDIA_NEXT -> yt::sau
            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> yt::truoc
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_HEADSETHOOK -> yt::phatDung
            KeyEvent.KEYCODE_MEDIA_PLAY -> yt::phat
            KeyEvent.KEYCODE_MEDIA_PAUSE, KeyEvent.KEYCODE_MEDIA_STOP -> yt::dung
            else -> return false
        }
        if (e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0) lam()
        return true
    }

    fun dong() { phien.isActive = false; phien.release() }

    companion object {
        /** Phím cuối cùng nhận được, hiện ở Cài đặt để biết vô lăng gửi gì. */
        var cuoi by mutableStateOf(""); private set
        fun ghi(ma: Int) {
            cuoi = KeyEvent.keyCodeToString(ma).removePrefix("KEYCODE_") + " ($ma)"
            Log.i("AutoDrive", "Phím nhận được: $cuoi")
        }
    }
}
