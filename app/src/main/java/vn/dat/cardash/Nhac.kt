package vn.dat.cardash

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.view.KeyEvent

/** Bài đang phát, do MediaListenerService cập nhật. Chỉ đọc media, không đọc nội dung tin nhắn. */
object NhacState {
    @Volatile var ten = ""
    @Volatile var nghiSi = ""
    @Volatile var goi = ""
    @Volatile var dangPhat = false
    @Volatile var anh: Bitmap? = null
    @Volatile var dai = 0L               // độ dài bài, ms
    @Volatile private var viTri = 0L     // vị trí lúc cập nhật gần nhất
    @Volatile private var luc = 0L

    fun dangO(): Long = if (dangPhat && luc > 0) viTri + (SystemClock.elapsedRealtime() - luc) else viTri
    fun tua(ctx: Context, ms: Long) { phien(ctx)?.transportControls?.seekTo(ms) }
    @Volatile var ban = 0L   // tăng mỗi lần đổi, để Compose nhận biết

    fun coQuyen(ctx: Context): Boolean {
        val s = Settings.Secure.getString(ctx.contentResolver, "enabled_notification_listeners") ?: return false
        return s.contains(ComponentName(ctx, MediaListenerService::class.java).flattenToString())
    }
    fun phien(ctx: Context): MediaController? = try {
        val msm = ctx.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
        val ds = msm.getActiveSessions(ComponentName(ctx, MediaListenerService::class.java)).filter { it.packageName != ctx.packageName }
        ds.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: ds.firstOrNull()
    } catch (e: SecurityException) { null }

    fun docTu(c: MediaController?) {
        if (c == null) { ten=""; nghiSi=""; goi=""; dangPhat=false; anh=null; dai=0; viTri=0; luc=0 }
        else {
            val md = c.metadata
            ten = md?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: ""
            nghiSi = md?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: md?.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: ""
            goi = c.packageName
            anh = md?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: md?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            dai = md?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
            val ps = c.playbackState
            viTri = ps?.position ?: 0L
            luc = ps?.lastPositionUpdateTime ?: 0L
            dangPhat = ps?.state == PlaybackState.STATE_PLAYING
        }
        ban++
    }
    fun docNgay(ctx: Context) { if (coQuyen(ctx)) docTu(phien(ctx)) }
}

class MediaListenerService : NotificationListenerService() {
    private val handler = Handler(Looper.getMainLooper())
    private var msm: MediaSessionManager? = null
    private val theoDoi = mutableListOf<MediaController>()
    private val cb = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(s: PlaybackState?) = lamMoi()
        override fun onMetadataChanged(m: MediaMetadata?) = lamMoi()
        override fun onSessionDestroyed() = gan(null)
    }
    private val doi = MediaSessionManager.OnActiveSessionsChangedListener { gan(it) }
    override fun onListenerConnected() {
        msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
        try { msm?.addOnActiveSessionsChangedListener(doi, ComponentName(this, MediaListenerService::class.java), handler) } catch (_: SecurityException) {}
        gan(null)
    }
    override fun onListenerDisconnected() {
        try { msm?.removeOnActiveSessionsChangedListener(doi) } catch (_: Exception) {}
        theoDoi.forEach { it.unregisterCallback(cb) }; theoDoi.clear()
    }
    private fun gan(ds: List<MediaController>?) {
        theoDoi.forEach { it.unregisterCallback(cb) }; theoDoi.clear()
        val list = ds ?: try { msm?.getActiveSessions(ComponentName(this, MediaListenerService::class.java)) ?: emptyList() } catch (_: SecurityException) { emptyList() }
        // Bỏ phiên của chính launcher (video YouTube trong khung), nó có thẻ điều khiển riêng
        list.filter { it.packageName != packageName }.forEach { it.registerCallback(cb, handler); theoDoi.add(it) }; lamMoi()
    }
    private fun lamMoi() {
        val c = theoDoi.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: theoDoi.firstOrNull()
        NhacState.docTu(c)
    }
}

class MusicActionReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val c = NhacState.phien(ctx)
        if (c != null) {
            val tc = c.transportControls
            when (intent.action) {
                TRUOC -> tc.skipToPrevious(); SAU -> tc.skipToNext()
                PHAT -> if (c.playbackState?.state == PlaybackState.STATE_PLAYING) tc.pause() else tc.play()
            }
        } else {
            val ma = when (intent.action) { TRUOC -> KeyEvent.KEYCODE_MEDIA_PREVIOUS; SAU -> KeyEvent.KEYCODE_MEDIA_NEXT; else -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE }
            val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val t = SystemClock.uptimeMillis()
            am.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_DOWN, ma, 0))
            am.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_UP, ma, 0))
        }
        NhacState.ban++
    }
    companion object { const val TRUOC="vn.dat.cardash.TRUOC"; const val PHAT="vn.dat.cardash.PHAT"; const val SAU="vn.dat.cardash.SAU" }
}
