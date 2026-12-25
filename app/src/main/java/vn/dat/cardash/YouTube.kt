package vn.dat.cardash

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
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
    var khiToanManHinh: () -> Unit = {}

    @SuppressLint("SetJavaScriptEnabled")
    fun mo(url: String = TRANG_CHU) {
        val w = web ?: WebView(ctx).apply {
            // Không để wrap_content: khi đó WebView tính 100vh = 0 và video cao bằng 0
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            setBackgroundColor(Color.BLACK)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            webChromeClient = object : WebChromeClient() {
                // Nút phóng to của chính YouTube: thoát kiểu toàn màn hình của trang, đổi sang bố cục video to của launcher
                override fun onShowCustomView(v: View, tra: CustomViewCallback) { tra.onCustomViewHidden(); khiToanManHinh() }
            }
            webViewClient = object : WebViewClient() {
                // Chỉ đi trong YouTube / Google; không để trang tự nhảy sang nơi khác hoặc mở app ngoài
                override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest): Boolean {
                    if (!r.isForMainFrame) return false
                    val h = r.url.host ?: return true
                    val duoc = r.url.scheme == "https" && CHO_PHEP.any { h == it || h.endsWith(".$it") }
                    return !duoc
                }
                // Máy thiếu RAM, Android tắt tiến trình trang web: bỏ trang đi, giữ launcher sống
                override fun onRenderProcessGone(v: WebView, d: RenderProcessGoneDetail): Boolean {
                    if (web === v) { web = null; trang = Trang() }
                    v.destroy()
                    return true
                }
            }
        }.also { web = it }
        w.loadUrl(url)
    }

    /**
     * Đọc trạng thái trang và (khi [gon]) cho video lấp đầy khung, ẩn phần còn lại của trang.
     * Chưa có hình (lỗi, bị đòi đăng nhập) thì để nguyên trang cho người dùng đọc được thông báo.
     */
    fun capNhat(gon: Boolean) {
        val w = web ?: return
        w.evaluateJavascript("($JS_DOC)($gon)") { kq ->
            val j = try { JSONObject(JSONTokener(kq).nextValue() as String) } catch (_: Exception) { return@evaluateJavascript }
            val t = Trang(
                // Lúc trang đang tải, tiêu đề chỉ là "YouTube": chưa phải tên video
                j.optBoolean("xem"), j.optString("ten").takeIf { it != "YouTube" } ?: "", j.optString("kenh"),
                j.optDouble("giay", 0.0).toFloat(), j.optDouble("dai", 0.0).toFloat(), j.optBoolean("phat"),
            )
            trang = t
            val u = j.optString("url")
            if (t.dangXem && t.ten.isNotBlank() && u != urlLuu) { urlLuu = u; Prefs.datVideoCu(ctx, u, t.ten) }
        }
    }

    private fun js(s: String) { web?.evaluateJavascript("(function(){var v=document.querySelector('video');$s})()", null) }
    fun phatDung() = js("if(v){v.paused?v.play():v.pause()}")
    fun phat() = js("if(v)v.play()")
    fun dung() = js("if(v)v.pause()")

    /** Vừa đổi cỡ khung: báo cho trang vẽ lại, và nếu video đang chạy mà bị khựng (dừng hoặc đứng hình) thì cho chạy tiếp. */
    fun doiCo() {
        if (!trang.dangPhat) return
        js(
            "if(!v)return;var k=function(){return v.getVideoPlaybackQuality?v.getVideoPlaybackQuality().totalVideoFrames:-1};" +
                "setTimeout(function(){window.dispatchEvent(new Event('resize'));if(v.paused)v.play()},400);" +
                "setTimeout(function(){var f=k(),t=v.currentTime;setTimeout(function(){if(v.paused)v.play();" +
                "else if(f>=0&&k()==f&&v.currentTime>t+0.5)v.currentTime=v.currentTime+0.05},1200)},1200)",
        )
    }
    fun tua(ti: Float) = js("if(v&&v.duration)v.currentTime=v.duration*$ti")
    fun truoc() = js("if(v&&v.currentTime>5)v.currentTime=0;else history.back()")
    fun sau() = js(
        // Nút "video tiếp" của trình phát trước; không có thì mở video gợi ý đầu tiên, bấm không ăn thì đi thẳng tới địa chỉ đó
        "var cu=location.href,b=document.querySelector('button[aria-label^=\"Next\" i],button[aria-label*=\"tiếp theo\" i]');" +
            "var c=new URLSearchParams(location.search).get('v');" +
            "var a=[].slice.call(document.querySelectorAll('a[href*=\"/watch?v=\"]')).filter(function(x){return x.href.indexOf(c)<0})[0];" +
            "if(b&&!b.disabled)b.click();else if(a)a.click();" +
            "if(a){var h=a.href;setTimeout(function(){if(location.href==cu)location.href=h},2000)}",
    )

    /** Đóng hẳn, trả RAM cho máy. */
    fun dongHan() { web?.let { it.loadUrl("about:blank"); it.destroy() }; web = null; trang = Trang() }

    companion object {
        const val TRANG_CHU = "https://m.youtube.com/?hl=vi&gl=VN"
        private val CHO_PHEP = listOf("youtube.com", "youtu.be", "google.com", "google.com.vn") +
            // chỉ bản chạy máy ảo mới mở được http, dùng để thử video
            if (android.security.NetworkSecurityPolicy.getInstance().isCleartextTrafficPermitted) listOf("localhost") else emptyList()
        private val JS_DOC = """function(gon){
          var xem=location.pathname=='/watch', v=document.querySelector('video'), h=document.documentElement;
          if(!document.getElementById('ad-css')){var s=document.createElement('style');s.id='ad-css';s.textContent=
            'html.ad-gon,html.ad-gon body{overflow:hidden!important;background:#000!important;min-height:100vh!important}'+
            '.ad-an{display:none!important}'+
            '.ad-cha{transform:none!important;filter:none!important;contain:none!important;overflow:visible!important;position:static!important;margin:0!important;padding:0!important}'+
            '.ad-khung{position:fixed!important;top:0!important;left:0!important;right:0!important;bottom:0!important;width:100%!important;height:100%!important;max-width:none!important;max-height:none!important;margin:0!important;padding:0!important;transform:none!important;z-index:99999!important;background:#000!important}'+
            '.ad-khung #player,.ad-khung #movie_player,.ad-khung .html5-video-container{width:100%!important;height:100%!important;padding:0!important}'+
            '.ad-khung video{width:100%!important;height:100%!important;top:0!important;left:0!important;object-fit:contain!important}';
            (document.head||h).appendChild(s)}
          var bat=xem&&gon&&!!v&&v.readyState>0, doi=bat!=h.classList.contains('ad-gon');
          h.classList.toggle('ad-gon',bat);
          if(doi||bat){
            var giu=[],khung=null;
            if(bat){for(var t=v.parentElement;t&&t!=document.body;t=t.parentElement)if(t.id=='player-container-id'||t.id=='player'||t.id=='movie_player'||t.classList.contains('player-container'))khung=t;khung=khung||v.parentElement;
              for(var e=khung;e&&e!=document.body;e=e.parentElement)giu.push(e)}
            if(doi||!khung.classList.contains('ad-khung'))['ad-khung','ad-cha','ad-an'].forEach(function(c){
              [].slice.call(document.querySelectorAll('.'+c)).forEach(function(x){x.classList.remove(c)})});
            giu.forEach(function(e){e.classList.add(e==khung?'ad-khung':'ad-cha');
              [].slice.call(e.parentElement.children).forEach(function(x){if(x!=e&&!/^(SCRIPT|STYLE|LINK)${'$'}/.test(x.tagName))x.classList.add('ad-an')})});
          }
          if(doi)window.dispatchEvent(new Event('resize'));
          var k=document.querySelector('ytm-slim-owner-renderer .slim-owner-channel-name, .slim-owner-channel-name, .ytm-channel-name');
          return JSON.stringify({xem:xem&&!!v,url:location.href,
            ten:document.title.replace(/^\(\d+\)\s*/,'').replace(/\s*-\s*YouTube$/,''),
            kenh:k?k.textContent.trim():'',giay:v?v.currentTime:0,dai:v&&isFinite(v.duration)?v.duration:0,phat:!!v&&!v.paused&&!v.ended});
        }""".replace("\n", " ")
    }
}
