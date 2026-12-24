package vn.dat.cardash

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject
import org.json.JSONTokener

/** YouTube (trang m.youtube.com) trong khung phải. Chỉ tạo khi anh bấm xem, để lúc mới nổ máy nhẹ RAM. */
class YouTube(private val ctx: Context) {
    data class Trang(
        val dangXem: Boolean = false, val ten: String = "", val kenh: String = "",
        val giay: Float = 0f, val dai: Float = 0f, val dangPhat: Boolean = false,
    )

    var web by mutableStateOf<WebView?>(null); private set
    var trang by mutableStateOf(Trang()); private set
    private var urlLuu = ""

    @SuppressLint("SetJavaScriptEnabled")
    fun mo(url: String = TRANG_CHU) {
        val w = web ?: WebView(ctx).apply {
            setBackgroundColor(Color.BLACK)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                // Chỉ đi trong YouTube / Google; không để trang tự nhảy sang nơi khác hoặc mở app ngoài
                override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest): Boolean {
                    if (!r.isForMainFrame) return false
                    val h = r.url.host ?: return true
                    val duoc = r.url.scheme == "https" && CHO_PHEP.any { h == it || h.endsWith(".$it") }
                    return !duoc
                }
            }
        }.also { web = it }
        w.loadUrl(url)
    }

    /** Đọc trạng thái trang và (khi [gon]) cho video lấp đầy khung, ẩn phần còn lại của trang. */
    fun capNhat(gon: Boolean) {
        val w = web ?: return
        w.evaluateJavascript("($JS_DOC)($gon)") { kq ->
            val j = try { JSONObject(JSONTokener(kq).nextValue() as String) } catch (_: Exception) { return@evaluateJavascript }
            val t = Trang(
                j.optBoolean("xem"), j.optString("ten"), j.optString("kenh"),
                j.optDouble("giay", 0.0).toFloat(), j.optDouble("dai", 0.0).toFloat(), j.optBoolean("phat"),
            )
            trang = t
            val u = j.optString("url")
            if (t.dangXem && t.ten.isNotBlank() && u != urlLuu) { urlLuu = u; Prefs.datVideoCu(ctx, u, t.ten) }
        }
    }

    private fun js(s: String) { web?.evaluateJavascript("(function(){var v=document.querySelector('video');$s})()", null) }
    fun phatDung() = js("if(v){v.paused?v.play():v.pause()}")
    fun dung() = js("if(v)v.pause()")
    fun tua(ti: Float) = js("if(v&&v.duration)v.currentTime=v.duration*$ti")
    fun truoc() = js("if(v&&v.currentTime>5)v.currentTime=0;else history.back()")
    fun sau() = js(
        "var b=document.querySelector('button[aria-label^=\"Next\"],button[aria-label*=\"tiếp theo\"]');if(b){b.click();return}" +
            "var c=new URLSearchParams(location.search).get('v');" +
            "var a=[].slice.call(document.querySelectorAll('a[href*=\"/watch?v=\"]')).filter(function(x){return x.href.indexOf(c)<0})[0];if(a)a.click()",
    )

    /** Đóng hẳn, trả RAM cho máy. */
    fun dongHan() { web?.let { it.loadUrl("about:blank"); it.destroy() }; web = null; trang = Trang() }

    companion object {
        const val TRANG_CHU = "https://m.youtube.com/?hl=vi&gl=VN"
        private val CHO_PHEP = listOf("youtube.com", "youtu.be", "google.com", "google.com.vn")
        private val JS_DOC = """function(gon){
          var xem=location.pathname=='/watch', v=document.querySelector('video'), h=document.documentElement;
          if(!document.getElementById('ad-css')){var s=document.createElement('style');s.id='ad-css';s.textContent=
            'html.ad-gon,html.ad-gon body{overflow:hidden!important;background:#000!important}'+
            'html.ad-gon ytm-mobile-topbar-renderer,html.ad-gon ytm-pivot-bar-renderer,html.ad-gon .mobile-topbar-header{display:none!important}'+
            'html.ad-gon #player-container-id,html.ad-gon .player-container{position:fixed!important;top:0!important;left:0!important;width:100vw!important;height:100vh!important;margin:0!important;padding:0!important;z-index:99999!important;background:#000!important}'+
            'html.ad-gon #player,html.ad-gon #movie_player,html.ad-gon .html5-video-container{width:100%!important;height:100%!important;padding:0!important}'+
            'html.ad-gon video{width:100vw!important;height:100vh!important;top:0!important;left:0!important;object-fit:contain!important}';
            (document.head||h).appendChild(s)}
          var doi=(xem&&gon)!=h.classList.contains('ad-gon');
          h.classList.toggle('ad-gon',xem&&gon);
          if(doi)window.dispatchEvent(new Event('resize'));
          var k=document.querySelector('ytm-slim-owner-renderer .slim-owner-channel-name, .slim-owner-channel-name, .ytm-channel-name');
          return JSON.stringify({xem:xem&&!!v,url:location.href,
            ten:document.title.replace(/^\(\d+\)\s*/,'').replace(/\s*-\s*YouTube$/,''),
            kenh:k?k.textContent.trim():'',giay:v?v.currentTime:0,dai:v&&isFinite(v.duration)?v.duration:0,phat:!!v&&!v.paused&&!v.ended});
        }""".replace("\n", " ")
    }
}
