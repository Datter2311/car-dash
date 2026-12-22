package vn.dat.cardash

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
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
import android.widget.RemoteViews

/** Trạng thái bài đang phát, do MediaListenerService cập nhật. */
object NhacState {
    @Volatile var ten: String = ""
    @Volatile var nghiSi: String = ""
    @Volatile var goi: String = ""
    @Volatile var dangPhat: Boolean = false

    fun coQuyen(ctx: Context): Boolean {
        val s = Settings.Secure.getString(ctx.contentResolver, "enabled_notification_listeners") ?: return false
        return s.contains(ComponentName(ctx, MediaListenerService::class.java).flattenToString())
    }

    fun phien(ctx: Context): MediaController? = try {
        val msm = ctx.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
        val ds = msm.getActiveSessions(ComponentName(ctx, MediaListenerService::class.java))
        ds.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: ds.firstOrNull()
    } catch (e: SecurityException) {
        null
    }

    fun docTu(ctx: Context, c: MediaController?) {
        if (c == null) {
            ten = ""; nghiSi = ""; goi = ""; dangPhat = false
        } else {
            val md = c.metadata
            ten = md?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: ""
            nghiSi = md?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: md?.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: ""
            goi = c.packageName
            dangPhat = c.playbackState?.state == PlaybackState.STATE_PLAYING
        }
        MusicWidget.capNhatTatCa(ctx)
    }
}

/** Dịch vụ nghe phiên phát nhạc (cần cấp "Quyền truy cập thông báo"). Không đọc nội dung tin nhắn. */
class MediaListenerService : NotificationListenerService() {
    private val handler = Handler(Looper.getMainLooper())
    private var msm: MediaSessionManager? = null
    private val dangTheoDoi = mutableListOf<MediaController>()

    private val goiLai = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = lamMoi()
        override fun onMetadataChanged(metadata: MediaMetadata?) = lamMoi()
        override fun onSessionDestroyed() = ganLai(null)
    }

    private val doiPhien = MediaSessionManager.OnActiveSessionsChangedListener { ganLai(it) }

    override fun onListenerConnected() {
        msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
        try {
            msm?.addOnActiveSessionsChangedListener(doiPhien, ComponentName(this, MediaListenerService::class.java), handler)
        } catch (_: SecurityException) {
        }
        ganLai(null)
    }

    override fun onListenerDisconnected() {
        try { msm?.removeOnActiveSessionsChangedListener(doiPhien) } catch (_: Exception) {}
        dangTheoDoi.forEach { it.unregisterCallback(goiLai) }
        dangTheoDoi.clear()
    }

    private fun ganLai(ds: List<MediaController>?) {
        dangTheoDoi.forEach { it.unregisterCallback(goiLai) }
        dangTheoDoi.clear()
        val list = ds ?: try {
            msm?.getActiveSessions(ComponentName(this, MediaListenerService::class.java)) ?: emptyList()
        } catch (_: SecurityException) {
            emptyList()
        }
        list.forEach { it.registerCallback(goiLai, handler); dangTheoDoi.add(it) }
        lamMoi()
    }

    private fun lamMoi() {
        val c = dangTheoDoi.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: dangTheoDoi.firstOrNull()
        NhacState.docTu(this, c)
    }
}

class MusicActionReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val c = NhacState.phien(ctx)
        if (c != null) {
            val tc = c.transportControls
            when (intent.action) {
                TRUOC -> tc.skipToPrevious()
                SAU -> tc.skipToNext()
                PHAT -> if (c.playbackState?.state == PlaybackState.STATE_PLAYING) tc.pause() else tc.play()
            }
        } else {
            // Chưa cấp quyền: gửi phím media như nút trên vô lăng
            val ma = when (intent.action) {
                TRUOC -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
                SAU -> KeyEvent.KEYCODE_MEDIA_NEXT
                else -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
            }
            val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val t = SystemClock.uptimeMillis()
            am.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_DOWN, ma, 0))
            am.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_UP, ma, 0))
        }
    }

    companion object {
        const val TRUOC = "vn.dat.cardash.TRUOC"
        const val PHAT = "vn.dat.cardash.PHAT"
        const val SAU = "vn.dat.cardash.SAU"
    }
}

class MusicWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        if (NhacState.coQuyen(ctx)) NhacState.phien(ctx)?.let { NhacState.docTu(ctx, it); return }
        ids.forEach { ve(ctx, mgr, it) }
    }

    companion object {
        fun capNhatTatCa(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            mgr.getAppWidgetIds(ComponentName(ctx, MusicWidget::class.java)).forEach { ve(ctx, mgr, it) }
        }

        private fun yeuCau(ctx: Context, hanhDong: String, ma: Int) = PendingIntent.getBroadcast(
            ctx, ma, Intent(ctx, MusicActionReceiver::class.java).setAction(hanhDong),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        private fun ve(ctx: Context, mgr: AppWidgetManager, id: Int) {
            val v = RemoteViews(ctx.packageName, R.layout.w_music)
            val coBai = NhacState.ten.isNotBlank()
            if (coBai) {
                v.setTextViewText(R.id.nhac_ten, NhacState.ten)
                val app = UngDung.ten(ctx, NhacState.goi)
                v.setTextViewText(R.id.nhac_phu, listOf(NhacState.nghiSi, app).filter { it.isNotBlank() }.joinToString(" · "))
                UngDung.icon(ctx, NhacState.goi, 96)?.let { v.setImageViewBitmap(R.id.nhac_icon, it) }
            } else {
                v.setTextViewText(R.id.nhac_ten, "Chưa phát nhạc")
                v.setTextViewText(
                    R.id.nhac_phu,
                    if (NhacState.coQuyen(ctx)) "Mở Spotify, YouTube hoặc app nhạc" else "Mở Car Dash để cấp quyền hiện tên bài",
                )
                v.setImageViewResource(R.id.nhac_icon, R.drawable.ic_music)
            }
            v.setImageViewResource(R.id.nut_phat, if (NhacState.dangPhat) R.drawable.ic_pause else R.drawable.ic_play)
            v.setOnClickPendingIntent(R.id.nut_truoc, yeuCau(ctx, MusicActionReceiver.TRUOC, 301))
            v.setOnClickPendingIntent(R.id.nut_phat, yeuCau(ctx, MusicActionReceiver.PHAT, 302))
            v.setOnClickPendingIntent(R.id.nut_sau, yeuCau(ctx, MusicActionReceiver.SAU, 303))

            // Chạm vào tên bài: mở app đang phát, nếu không có thì mở Car Dash
            val mo = (if (NhacState.goi.isNotBlank()) UngDung.moIntent(ctx, NhacState.goi) else null)
                ?: Intent(ctx, DashboardActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            v.setOnClickPendingIntent(
                R.id.nhac_chu,
                PendingIntent.getActivity(ctx, 304, mo, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
            )
            mgr.updateAppWidget(id, v)
        }
    }
}
