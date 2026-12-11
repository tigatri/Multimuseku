package com.museai.container

import android.annotation.SuppressLint
import androidx.annotation.RequiresApi
import android.app.DownloadManager
import android.content.ContentValues
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Color
import android.widget.FrameLayout
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.webkit.ProfileStore
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.museai.container.ui.MuseAccount
import com.museai.container.ui.MuseUsageQuota
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

class MuseWebViewManager {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var darkModeEnabled = false

    /** Terapkan mode gelap ke semua WebView (halaman muse.ai ikut gelap). */
    fun applyDarkMode(dark: Boolean) {
        darkModeEnabled = dark
        cachedWebViews.values.forEach { applyDarkModeTo(it) }
    }

    private fun applyDarkModeTo(webView: WebView) {
        runCatching {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
                WebSettingsCompat.setAlgorithmicDarkeningAllowed(
                    webView.settings, darkModeEnabled
                )
            }
        }
    }
    private val cachedWebViews = LinkedHashMap<String, WebView>(4, 0.75f, true)
    private val expectedDownloadIds = mutableSetOf<String>()
    private val progressCallbacks = mutableMapOf<String, (Int) -> Unit>()
    private val usageCallbacks = mutableMapOf<String, (MuseUsageQuota, Boolean) -> Unit>()
    private val syncFailedCallbacks = mutableMapOf<String, () -> Unit>()
    private val rendererGoneCallbacks = mutableMapOf<String, () -> Unit>()
    private val identityCallbacks = mutableMapOf<String, (String) -> Unit>()
    private val sessionStatusCallbacks = mutableMapOf<String, (String?, String?, Boolean) -> Unit>()
    private val incomingMessageCallbacks = mutableMapOf<String, (String) -> Unit>()
    private val approvalsCallbacks = mutableMapOf<String, (Int) -> Unit>()
    private val scheduledTasksCallbacks = mutableMapOf<String, (List<String>) -> Unit>()

    fun setAccountEventCallbacks(
        accountId: String,
        onIdentityDetected: (String) -> Unit,
        onSessionStatus: (vmState: String?, vmName: String?, expired: Boolean) -> Unit,
        onIncomingMessage: (String) -> Unit,
        onApprovalsUpdated: (Int) -> Unit,
        onScheduledTasksUpdated: (List<String>) -> Unit
    ) {
        identityCallbacks[accountId] = onIdentityDetected
        sessionStatusCallbacks[accountId] = onSessionStatus
        incomingMessageCallbacks[accountId] = onIncomingMessage
        approvalsCallbacks[accountId] = onApprovalsUpdated
        scheduledTasksCallbacks[accountId] = onScheduledTasksUpdated
    }

    /**
     * Pintasan menu muse.ai (Chats/Search/Settings) dari toolbar aplikasi.
     * Penanda elemen halaman bisa berubah sewaktu-waktu, jadi pencarian
     * berlapis: data-testid persis, lalu aria-label/title, lalu teks tombol
     * yang terlihat di area navigasi. Bila tidak ketemu, pengguna diberi
     * tahu lewat toast, tidak diam saja.
     */
    fun triggerWebAction(accountId: String, action: String): Boolean {
        val webView = cachedWebViews[accountId] ?: return false
        val spec = when (action) {
            "chats" -> Triple(
                listOf("hatch-chat-switcher-trigger"),
                listOf("chats", "chat", "obrolan", "percakapan", "daftar chat", "riwayat chat"),
                "Chats"
            )
            "search" -> Triple(
                listOf("hatch-nav-search"),
                listOf("search", "cari", "pencarian", "search chats", "cari chat"),
                "Search"
            )
            "settings" -> Triple(
                listOf("hatch-dock-more"),
                listOf(
                    "settings", "pengaturan", "more", "lainnya", "menu",
                    "account settings", "pengaturan akun"
                ),
                "Settings"
            )
            // Kompatibilitas: pemanggil lama mengirim data-testid langsung.
            else -> Triple(listOf(action), emptyList(), action)
        }
        val testIdsJson = org.json.JSONArray(spec.first).toString()
        val labelsJson = org.json.JSONArray(spec.second).toString()
        val js = """
            (function(testIds, labels) {
              function visible(el) {
                if (!el || el.disabled) return false;
                var r = el.getBoundingClientRect();
                if (r.width < 4 || r.height < 4) return false;
                var st = window.getComputedStyle(el);
                return st.display !== 'none' && st.visibility !== 'hidden' &&
                  st.opacity !== '0';
              }
              function clickable(el) {
                return el.closest('button, a, [role="button"], [role="tab"], [role="menuitem"]') || el;
              }
              function tryClick(el) {
                if (!visible(el)) return false;
                var target = clickable(el);
                if (!visible(target)) target = el;
                try { target.scrollIntoView({block: 'nearest'}); } catch (e) {}
                target.click();
                return true;
              }
              var i, j, els;
              // 1) data-testid persis (penanda lama)
              for (i = 0; i < testIds.length; i++) {
                els = document.querySelectorAll('[data-testid="' + testIds[i] + '"]');
                for (j = 0; j < els.length; j++) if (tryClick(els[j])) return true;
              }
              // 2) aria-label / title sama persis, lalu mengandung kata kunci
              var labelled = document.querySelectorAll(
                'button[aria-label], a[aria-label], [role="button"][aria-label], ' +
                'button[title], a[title], [role="button"][title]'
              );
              for (i = 0; i < labels.length; i++) {
                for (j = 0; j < labelled.length; j++) {
                  var lab = (labelled[j].getAttribute('aria-label') ||
                    labelled[j].getAttribute('title') || '').trim().toLowerCase();
                  if (lab === labels[i] && tryClick(labelled[j])) return true;
                }
              }
              for (i = 0; i < labels.length; i++) {
                for (j = 0; j < labelled.length; j++) {
                  var lab2 = (labelled[j].getAttribute('aria-label') ||
                    labelled[j].getAttribute('title') || '').trim().toLowerCase();
                  if (lab2 && lab2.indexOf(labels[i]) >= 0 && tryClick(labelled[j])) return true;
                }
              }
              // 3) data-testid mengandung kata kunci
              var withTestId = document.querySelectorAll('[data-testid]');
              for (i = 0; i < labels.length; i++) {
                var key = labels[i].replace(/\s+/g, '-');
                for (j = 0; j < withTestId.length; j++) {
                  var tid = (withTestId[j].getAttribute('data-testid') || '').toLowerCase();
                  if (tid.indexOf(key) >= 0 && tryClick(withTestId[j])) return true;
                }
              }
              // 4) teks tombol terlihat di area navigasi/header/dock
              var navs = document.querySelectorAll(
                'nav, header, aside, footer, [role="navigation"], [role="tablist"]'
              );
              for (i = 0; i < labels.length; i++) {
                for (j = 0; j < navs.length; j++) {
                  var btns = navs[j].querySelectorAll(
                    'button, a, [role="button"], [role="tab"], [role="menuitem"]'
                  );
                  for (var k = 0; k < btns.length; k++) {
                    var txt = (btns[k].innerText || btns[k].textContent || '')
                      .trim().toLowerCase();
                    if (txt === labels[i] && tryClick(btns[k])) return true;
                  }
                }
              }
              return false;
            })($testIdsJson, $labelsJson)
        """.trimIndent()
        webView.post {
            webView.evaluateJavascript(js) { result ->
                if (result != "true") {
                    Toast.makeText(
                        webView.context,
                        "Menu ${spec.third} tidak ditemukan di halaman. " +
                            "Buka manual dari menu muse.ai.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
        return true
    }

    // --- Video layar penuh (WebChromeClient custom view) ---
    private var fullscreenContainer: FrameLayout? = null
    private var fullscreenCallback: WebChromeClient.CustomViewCallback? = null
    private var fullscreenWebView: WebView? = null

    private fun findActivity(context: Context): Activity? {
        var ctx: Context? = context
        while (ctx is ContextWrapper) {
            if (ctx is Activity) return ctx
            ctx = ctx.baseContext
        }
        return ctx as? Activity
    }

    private fun showFullscreenVideo(
        context: Context,
        webView: WebView,
        view: View,
        callback: WebChromeClient.CustomViewCallback?
    ) {
        val activity = findActivity(context)
        if (activity == null) {
            callback?.onCustomViewHidden()
            return
        }
        hideFullscreenVideo()
        val decor = activity.window.decorView as? ViewGroup
        if (decor == null) {
            callback?.onCustomViewHidden()
            return
        }
        val container = FrameLayout(activity).apply {
            setBackgroundColor(Color.BLACK)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            addView(
                view,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            )
        }
        decor.addView(container)
        fullscreenContainer = container
        fullscreenCallback = callback
        fullscreenWebView = webView
        webView.visibility = View.INVISIBLE
    }

    private fun hideFullscreenVideo() {
        val container = fullscreenContainer ?: return
        (container.parent as? ViewGroup)?.removeView(container)
        container.removeAllViews()
        fullscreenContainer = null
        fullscreenWebView?.visibility = View.VISIBLE
        fullscreenWebView = null
        val callback = fullscreenCallback
        fullscreenCallback = null
        runCatching { callback?.onCustomViewHidden() }
    }

    val isMultiProfileSupported: Boolean
        get() = WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)

    val warmAccountIds: Set<String>
        get() = cachedWebViews.keys.toSet()

    val warmCount: Int
        get() = cachedWebViews.size

    fun accountsWithCookies(accountIds: List<String>): Set<String> {
        if (!isMultiProfileSupported) return emptySet()
        val store = ProfileStore.getInstance()
        return buildSet {
            accountIds.forEach { id ->
                val hasCookie = runCatching {
                    store.getProfile(id)?.cookieManager?.hasCookies() == true
                }.getOrDefault(false)
                if (hasCookie) add(id)
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun getOrCreateWebView(
        context: Context,
        account: MuseAccount,
        onProgressChanged: (Int) -> Unit,
        onUsageCaptured: (MuseUsageQuota, isManual: Boolean) -> Unit,
        onUsageSyncFailed: () -> Unit,
        onRendererGone: () -> Unit,
        onShowFileChooser: (
            filePathCallback: ValueCallback<Array<Uri>>,
            fileChooserParams: WebChromeClient.FileChooserParams
        ) -> Boolean
    ): WebView {
        progressCallbacks[account.id] = onProgressChanged
        usageCallbacks[account.id] = onUsageCaptured
        syncFailedCallbacks[account.id] = onUsageSyncFailed
        rendererGoneCallbacks[account.id] = onRendererGone

        cachedWebViews[account.id]?.let { existing ->
            (existing.parent as? ViewGroup)?.removeView(existing)
            applyDarkModeTo(existing)
            existing.post {
                existing.resumeTimers()
                existing.onResume()
                setAccountBackgroundState(account.id, inBackground = false)
                existing.requestLayout()
                existing.invalidate()
                if (existing.url.isNullOrBlank() || existing.url == "about:blank") {
                    existing.loadUrl(account.targetUrl)
                } else {
                    existing.evaluateJavascript("window.__museSyncUsageNow && window.__museSyncUsageNow(false)", null)
                }
            }
            return existing
        }

        evictOldestWarmIfNeeded(exceptId = account.id)

        if (isMultiProfileSupported) {
            ProfileStore.getInstance().getOrCreateProfile(account.id)
        }

        val webView = WebView(context).apply {
            // Assign isolated profile immediately before touching WebSettings or navigation
            configureIsolatedProfile(this, account.id)

            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(0xFF060A07.toInt())
            // Akselerasi hardware untuk pemutar video/audio WebView
            // (manifest juga hardwareAccelerated=true).
            setLayerType(View.LAYER_TYPE_HARDWARE, null)
            isVerticalScrollBarEnabled = true
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS

            addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(v: View) {
                    val wv = v as? WebView ?: return
                    nudgeWebViewPaint(wv)
                }

                override fun onViewDetachedFromWindow(v: View) {
                    (v as? WebView)?.onPause()
                }
            })

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                cacheMode = WebSettings.LOAD_DEFAULT
                allowFileAccess = true
                allowContentAccess = true
                // Pemutar video/audio di halaman: boleh putar tanpa
                // gestur tambahan, gambar dimuat otomatis.
                mediaPlaybackRequiresUserGesture = false
                loadsImagesAutomatically = true
                blockNetworkImage = false
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    safeBrowsingEnabled = true
                }
                useWideViewPort = true
                loadWithOverviewMode = true
                setSupportZoom(true)
                builtInZoomControls = true
                displayZoomControls = false
                // target=_blank / window.open (sering dipakai tombol unduh)
                setSupportMultipleWindows(true)
                javaScriptCanOpenWindowsAutomatically = true
            }
            applyDarkModeTo(this)

            addJavascriptInterface(MuseUsageBridge(account.id), "MuseContainerBridge")
            addJavascriptInterface(
                MuseDownloadBridge(context.applicationContext),
                "MuseDownloadBridge"
            )

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val uri = request?.url ?: return false
                    val scheme = uri.scheme?.lowercase() ?: return false
                    if (scheme == "https" || scheme == "http") {
                        return false
                    }
                    if (scheme == "blob" || scheme == "data") {
                        if (view != null) {
                            startInlineDownload(view, context, uri.toString(), null, null)
                        }
                        return true
                    }
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                    }
                    return true
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    if (view != null && url?.contains("muse.ai", ignoreCase = true) == true) {
                        view.evaluateJavascript(USAGE_OBSERVER_JS, null)
                    }
                }

                override fun onRenderProcessGone(
                    view: WebView?,
                    detail: RenderProcessGoneDetail?
                ): Boolean {
                    destroyWebView(account.id, clearCache = false)
                    rendererGoneCallbacks[account.id]?.invoke()
                    return true
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    progressCallbacks[account.id]?.invoke(newProgress)
                }

                // Video layar penuh: tampilkan custom view di atas
                // jendela aplikasi, sembunyikan lagi saat selesai.
                override fun onShowCustomView(
                    view: View?,
                    callback: CustomViewCallback?
                ) {
                    if (view == null) {
                        callback?.onCustomViewHidden()
                        return
                    }
                    showFullscreenVideo(context, this@apply, view, callback)
                }

                override fun onHideCustomView() {
                    hideFullscreenVideo()
                }

                override fun onCreateWindow(
                    view: WebView?,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: android.os.Message?
                ): Boolean {
                    val mainView = view ?: return false
                    val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                    // Jendela baru (target=_blank / window.open): tangkap
                    // navigasi pertamanya. Unduhan diarahkan ke listener,
                    // halaman biasa dibuka di WebView utama (satu jendela).
                    val popup = WebView(context)
                    configureIsolatedProfile(popup, account.id)
                    popup.settings.javaScriptEnabled = true
                    popup.setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
                        enqueueDownload(
                            context = context,
                            profileId = account.id,
                            webView = mainView,
                            url = url,
                            userAgent = userAgent,
                            contentDisposition = contentDisposition,
                            mimeType = mimetype
                        )
                        popup.destroy()
                    }
                    popup.webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            popupView: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val uri = request?.url ?: return true
                            when (uri.scheme?.lowercase()) {
                                "blob", "data" -> startInlineDownload(
                                    mainView, context, uri.toString(), null, null
                                )
                                "http", "https" -> mainView.loadUrl(uri.toString())
                                else -> runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                }
                            }
                            popup.destroy()
                            return true
                        }
                    }
                    transport.webView = popup
                    resultMsg.sendToTarget()
                    return true
                }

                override fun onShowFileChooser(
                    webView: WebView?,
                    filePathCallback: ValueCallback<Array<Uri>>?,
                    fileChooserParams: FileChooserParams?
                ): Boolean {
                    if (filePathCallback == null || fileChooserParams == null) {
                        return false
                    }
                    return onShowFileChooser(filePathCallback, fileChooserParams)
                }
            }

            setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
                enqueueDownload(
                    context = context,
                    profileId = account.id,
                    webView = this,
                    url = url,
                    userAgent = userAgent,
                    contentDisposition = contentDisposition,
                    mimeType = mimetype
                )
            }
        }

        cachedWebViews[account.id] = webView
        return webView
    }

    private fun configureIsolatedProfile(webView: WebView, profileId: String) {
        if (isMultiProfileSupported) {
            val profile = ProfileStore.getInstance().getOrCreateProfile(profileId)
            WebViewCompat.setProfile(webView, profileId)
            profile.cookieManager.setAcceptCookie(true)
            profile.cookieManager.setAcceptThirdPartyCookies(webView, true)
        } else {
            val cookieManager = CookieManager.getInstance()
            cookieManager.setAcceptCookie(true)
            cookieManager.setAcceptThirdPartyCookies(webView, true)
        }
    }

    private fun enqueueDownload(
        context: Context,
        profileId: String,
        webView: WebView,
        url: String,
        userAgent: String,
        contentDisposition: String,
        mimeType: String
    ) {
        val uri = Uri.parse(url)
        val scheme = uri.scheme?.lowercase()
        if (scheme == "blob" || scheme == "data") {
            // Unduhan muse.ai umumnya blob: URL yang hanya hidup di
            // konteks halaman, jadi isinya diambil lewat JavaScript.
            startInlineDownload(webView, context, url, contentDisposition, mimeType)
            return
        }
        if (scheme != "https" && scheme != "http") {
            Toast.makeText(
                context,
                "Unduhan skema $scheme belum didukung langsung.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        runCatching {
            val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
            val cookie = if (isMultiProfileSupported) {
                runCatching { ProfileStore.getInstance().getProfile(profileId) }
                    .getOrNull()
                    ?.cookieManager
                    ?.getCookie(url)
            } else {
                CookieManager.getInstance().getCookie(url)
            }

            val request = DownloadManager.Request(uri).apply {
                setMimeType(mimeType)
                if (!cookie.isNullOrBlank()) {
                    addRequestHeader("Cookie", cookie)
                }
                if (userAgent.isNotBlank()) {
                    addRequestHeader("User-Agent", userAgent)
                }
                setTitle(fileName)
                setDescription("Mengunduh dari Muse AI")
                setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                )
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            }

            val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            manager.enqueue(request)
            Toast.makeText(context, "Mengunduh $fileName", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(context, "Gagal memulai unduhan", Toast.LENGTH_SHORT).show()
        }
    }


    /**
     * Unduhan blob:/data: — isi file hanya ada di konteks halaman, jadi
     * JavaScript mengambilnya (fetch), memecahnya jadi potongan base64,
     * dan menyerahkannya ke [MuseDownloadBridge] untuk disimpan ke folder
     * Unduhan publik. Batas ukuran 100 MB agar memori tidak meledak.
     */
    private fun startInlineDownload(
        webView: WebView,
        context: Context,
        url: String,
        contentDisposition: String?,
        mimeType: String?
    ) {
        val fallbackName = URLUtil.guessFileName(url, contentDisposition, mimeType)
        Toast.makeText(context, "Mengunduh $fallbackName", Toast.LENGTH_SHORT).show()
        // Id dibuat native dan didaftarkan dulu: bridge menolak id lain,
        // jadi halaman web tidak bisa menulis file ke folder Unduhan
        // tanpa perintah unduh yang sah dari aplikasi.
        val downloadId = "dl" + java.util.UUID.randomUUID().toString()
        synchronized(expectedDownloadIds) { expectedDownloadIds.add(downloadId) }
        val js = """
            (function(url, fallbackName, id) {
              var bridge = window.MuseDownloadBridge;
              if (!bridge) return;
              function anchorName() {
                try {
                  var links = document.querySelectorAll('a[download]');
                  for (var i = 0; i < links.length; i++) {
                    if (links[i].href === url && links[i].download) return links[i].download;
                  }
                } catch (e) {}
                return fallbackName;
              }
              fetch(url).then(function(r) { return r.blob(); }).then(function(blob) {
                if (blob.size > 100 * 1024 * 1024) {
                  bridge.onDownloadError(id, 'File terlalu besar (maks 100 MB)');
                  return;
                }
                bridge.onDownloadStart(id, anchorName(), blob.type || '', String(blob.size));
                return blob.arrayBuffer().then(function(buffer) {
                  var bytes = new Uint8Array(buffer);
                  var CHUNK = 262144;
                  for (var i = 0; i < bytes.length; i += CHUNK) {
                    var sub = bytes.subarray(i, Math.min(i + CHUNK, bytes.length));
                    var bin = '';
                    for (var j = 0; j < sub.length; j += 8192) {
                      bin += String.fromCharCode.apply(
                        null, sub.subarray(j, Math.min(j + 8192, sub.length))
                      );
                    }
                    bridge.onDownloadChunk(id, btoa(bin));
                  }
                  bridge.onDownloadComplete(id);
                });
              }).catch(function(e) {
                bridge.onDownloadError(id, String(e && e.message ? e.message : e));
              });
            })(${JSONObject.quote(url)}, ${JSONObject.quote(fallbackName)}, ${JSONObject.quote(downloadId)});
        """.trimIndent()
        webView.post { webView.evaluateJavascript(js, null) }
    }

    private class DownloadSession(
        val fileName: String,
        val mimeType: String,
        val output: OutputStream,
        val mediaUri: Uri?,
        val file: File?,
        var bytesWritten: Long = 0L
    )

    private inner class MuseDownloadBridge(private val appContext: Context) {
        private val sessions = mutableMapOf<String, DownloadSession>()

        @JavascriptInterface
        fun onDownloadStart(id: String, fileName: String, mimeType: String, totalBytes: String) {
            val expected = synchronized(expectedDownloadIds) { expectedDownloadIds.remove(id) }
            if (!expected) return
            val cleanName = sanitizeFileName(fileName)
            val cleanMime = mimeType.ifBlank { "application/octet-stream" }
            val session = runCatching { openDownloadTarget(cleanName, cleanMime) }.getOrNull()
            if (session == null) {
                toast("Gagal memulai unduhan $cleanName")
                return
            }
            synchronized(sessions) { sessions[id] = session }
        }

        @JavascriptInterface
        fun onDownloadChunk(id: String, base64: String) {
            val session = synchronized(sessions) { sessions[id] } ?: return
            runCatching {
                val bytes = Base64.decode(base64, Base64.DEFAULT)
                synchronized(session) {
                    session.output.write(bytes)
                    session.bytesWritten += bytes.size
                }
                if (session.bytesWritten > MAX_INLINE_DOWNLOAD_BYTES) {
                    abortSession(id, "File terlalu besar (maks 100 MB)")
                }
            }.onFailure { abortSession(id, "Gagal menulis file unduhan") }
        }

        @JavascriptInterface
        fun onDownloadComplete(id: String) {
            val session = synchronized(sessions) { sessions.remove(id) } ?: return
            runCatching {
                synchronized(session) { session.output.flush(); session.output.close() }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && session.mediaUri != null) {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.IS_PENDING, 0)
                    }
                    appContext.contentResolver.update(session.mediaUri, values, null, null)
                }
                toast("Unduhan selesai: ${session.fileName} (folder Unduhan)")
            }.onFailure { toast("Gagal menyimpan ${session.fileName}") }
        }

        @JavascriptInterface
        fun onDownloadError(id: String, message: String) {
            val wasExpected = synchronized(expectedDownloadIds) { expectedDownloadIds.remove(id) }
            val hasSession = synchronized(sessions) { sessions.containsKey(id) }
            if (!wasExpected && !hasSession) return
            abortSession(id, message.ifBlank { "Unduhan gagal" })
        }

        private fun abortSession(id: String, message: String) {
            val session = synchronized(sessions) { sessions.remove(id) }
            if (session != null) {
                runCatching { synchronized(session) { session.output.close() } }
                session.mediaUri?.let {
                    runCatching { appContext.contentResolver.delete(it, null, null) }
                }
                session.file?.let { runCatching { it.delete() } }
            }
            toast(message)
        }

        private fun openDownloadTarget(fileName: String, mimeType: String): DownloadSession {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = appContext.contentResolver
                val uniqueName = uniqueMediaStoreName(fileName)
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, uniqueName)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: error("MediaStore insert gagal")
                val stream = resolver.openOutputStream(uri) ?: error("openOutputStream gagal")
                return DownloadSession(uniqueName, mimeType, stream, uri, null)
            }
            // API 26-28: folder Unduhan publik; bila izin ditolak, folder
            // eksternal khusus aplikasi agar unduhan tetap tersimpan.
            val publicDir = Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_DOWNLOADS
            )
            val target = runCatching {
                publicDir.mkdirs()
                val f = uniqueFile(publicDir, fileName)
                DownloadSession(f.name, mimeType, FileOutputStream(f), null, f)
            }.getOrElse {
                val appDir = appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                    ?: appContext.filesDir
                appDir.mkdirs()
                val f = uniqueFile(appDir, fileName)
                DownloadSession(f.name, mimeType, FileOutputStream(f), null, f)
            }
            return target
        }

        @RequiresApi(Build.VERSION_CODES.Q)
        private fun uniqueMediaStoreName(fileName: String): String {
            val resolver = appContext.contentResolver
            fun exists(name: String): Boolean {
                val cursor = resolver.query(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    arrayOf(MediaStore.Downloads._ID),
                    "${MediaStore.Downloads.DISPLAY_NAME} = ?",
                    arrayOf(name),
                    null
                )
                val found = cursor?.use { it.count > 0 } ?: false
                return found
            }
            if (!exists(fileName)) return fileName
            val (base, ext) = splitExtension(fileName)
            for (i in 1..999) {
                val candidate = "$base ($i)$ext"
                if (!exists(candidate)) return candidate
            }
            return fileName
        }

        private fun uniqueFile(dir: File, fileName: String): File {
            var candidate = File(dir, fileName)
            if (!candidate.exists()) return candidate
            val (base, ext) = splitExtension(fileName)
            for (i in 1..999) {
                candidate = File(dir, "$base ($i)$ext")
                if (!candidate.exists()) return candidate
            }
            return candidate
        }

        private fun splitExtension(fileName: String): Pair<String, String> {
            val dot = fileName.lastIndexOf('.')
            return if (dot > 0) {
                fileName.substring(0, dot) to fileName.substring(dot)
            } else {
                fileName to ""
            }
        }

        private fun sanitizeFileName(name: String): String {
            val cleaned = name.substringAfterLast('/')
                .substringAfterLast('\\')
                .replace(Regex("[\\/:*?\"<>|]"), "_")
                .trim()
            return if (cleaned.isBlank() || cleaned == "." || cleaned == "..") {
                "unduhan.bin"
            } else {
                cleaned
            }
        }

        private fun toast(message: String) {
            mainHandler.post {
                Toast.makeText(appContext, message, Toast.LENGTH_LONG).show()
            }
        }
    }

    fun pauseOtherWebViews(exceptId: String? = null) {
        cachedWebViews.forEach { (id, webView) ->
            if (id != exceptId) {
                runCatching { webView.onPause() }
            }
        }
    }

    fun pauseAllWebViews() {
        pauseOtherWebViews(exceptId = null)
    }

    fun resumeActiveWebView(accountId: String) {
        val webView = cachedWebViews[accountId] ?: return
        runCatching {
            nudgeWebViewPaint(webView)
        }
    }

    fun resumeAllWarmWebViews() {
        cachedWebViews.values.forEach { webView ->
            runCatching {
                webView.resumeTimers()
                webView.onResume()
            }
        }
    }

    /**
     * Batas WebView hangat sementara yang lebih besar, dipakai selama ronde
     * grup chat agar WebView anggota tidak ter-evict di tengah jalan.
     * 0 = pakai batas bawaan [MAX_WARM_WEBVIEWS].
     */
    @Volatile
    var warmLimitOverride: Int = 0

    fun peekWebView(accountId: String): WebView? = cachedWebViews[accountId]

    /**
     * Pastikan WebView akun ada dan hidup di host latar (untuk grup chat).
     * WebView yang sudah ada tidak disentuh callback-nya; yang baru dibuat
     * dengan callback kosong (callback asli dipasang lagi saat akun dibuka).
     */
    fun ensureBackgroundWebView(
        context: Context,
        account: MuseAccount,
        host: ViewGroup,
        onShowFileChooser: (
            filePathCallback: ValueCallback<Array<Uri>>,
            fileChooserParams: WebChromeClient.FileChooserParams
        ) -> Boolean
    ): WebView {
        val existing = cachedWebViews[account.id]
        if (existing == null) {
            getOrCreateWebView(
                context = context,
                account = account,
                onProgressChanged = {},
                onUsageCaptured = { _, _ -> },
                onUsageSyncFailed = {},
                onRendererGone = {},
                onShowFileChooser = onShowFileChooser
            )
        }
        attachToBackgroundHost(account.id, host)
        return cachedWebViews.getValue(account.id)
    }

    /** Jalankan JS di WebView akun (thread utama); callback menerima hasil mentah. */
    fun evaluateJs(accountId: String, script: String, callback: (String?) -> Unit) {
        val webView = cachedWebViews[accountId]
        if (webView == null) {
            callback(null)
            return
        }
        mainHandler.post {
            runCatching {
                webView.resumeTimers()
                webView.onResume()
                webView.evaluateJavascript(script) { value -> callback(value) }
            }.onFailure { callback(null) }
        }
    }

    fun attachToBackgroundHost(accountId: String, host: ViewGroup) {
        val webView = cachedWebViews[accountId] ?: return
        runCatching {
            val currentParent = webView.parent as? ViewGroup
            if (currentParent !== host) {
                currentParent?.removeView(webView)
                host.addView(
                    webView,
                    ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                )
            }
            webView.resumeTimers()
            webView.onResume()
            setAccountBackgroundState(accountId, inBackground = true)
        }
    }

    fun setAccountBackgroundState(accountId: String, inBackground: Boolean) {
        val webView = cachedWebViews[accountId] ?: return
        runCatching {
            webView.evaluateJavascript(
                "window.__museSetBackground && window.__museSetBackground($inBackground);",
                null
            )
        }
    }

    fun syncAccountUsageById(accountId: String): Boolean {
        val webView = cachedWebViews[accountId] ?: return false
        scanUsageNow(webView)
        return true
    }

    private fun nudgeWebViewPaint(webView: WebView) {
        webView.resumeTimers()
        webView.onResume()
        webView.post {
            webView.requestLayout()
            webView.invalidate()
            webView.evaluateJavascript(
                "(function(){try{requestAnimationFrame(function(){if(document.documentElement){document.documentElement.style.opacity='0.999';requestAnimationFrame(function(){document.documentElement.style.opacity='';});}});}catch(e){}})()",
                null
            )
        }
    }

    private fun evictOldestWarmIfNeeded(exceptId: String) {
        val limit = maxOf(MAX_WARM_WEBVIEWS, warmLimitOverride)
        while (cachedWebViews.size >= limit) {
            val victim = cachedWebViews.keys.firstOrNull { it != exceptId } ?: break
            destroyWebView(victim, clearCache = false)
        }
    }

    fun flushAllCookies() {
        if (isMultiProfileSupported) {
            val store = ProfileStore.getInstance()
            cachedWebViews.keys.forEach { id ->
                runCatching { store.getProfile(id)?.cookieManager?.flush() }
            }
        } else {
            runCatching { CookieManager.getInstance().flush() }
        }
    }

    fun destroyWebView(profileId: String, clearCache: Boolean = true) {
        progressCallbacks.remove(profileId)
        usageCallbacks.remove(profileId)
        syncFailedCallbacks.remove(profileId)
        rendererGoneCallbacks.remove(profileId)
        val webView = cachedWebViews.remove(profileId) ?: return
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.stopLoading()
        webView.loadUrl("about:blank")
        webView.clearHistory()
        if (clearCache) {
            webView.clearCache(true)
        }
        webView.removeAllViews()
        webView.destroy()
    }

    fun resetOrDeleteProfile(profileId: String) {
        destroyWebView(profileId, clearCache = true)

        if (isMultiProfileSupported) {
            val profileStore = ProfileStore.getInstance()
            val profile = runCatching { profileStore.getProfile(profileId) }.getOrNull()
            if (profile != null) {
                profile.cookieManager.removeAllCookies(null)
                profile.cookieManager.flush()
                profile.webStorage.deleteAllData()
                runCatching { profileStore.deleteProfile(profileId) }
            }
        } else {
            val cookieManager = CookieManager.getInstance()
            cookieManager.removeAllCookies(null)
            cookieManager.flush()
            WebStorage.getInstance().deleteAllData()
        }
    }

    fun destroyAll() {
        val keys = cachedWebViews.keys.toList()
        keys.forEach { destroyWebView(it, clearCache = false) }
    }

    fun scanUsageNow(webView: WebView) {
        webView.evaluateJavascript(USAGE_OBSERVER_JS) {
            webView.evaluateJavascript("window.__museSyncUsageNow && window.__museSyncUsageNow(true)", null)
        }
    }

    private inner class MuseUsageBridge(
        private val accountId: String
    ) {
        @JavascriptInterface
        fun onUsageParsed(jsonPayload: String, isManual: Boolean) {
            val parsed = runCatching {
                val obj = JSONObject(jsonPayload)
                MuseUsageQuota(
                    planName = obj.optString("planName", "").trim(),
                    weeklyUsedPercent = if (obj.has("weeklyUsedPercent") && !obj.isNull("weeklyUsedPercent")) {
                        obj.optInt("weeklyUsedPercent").coerceIn(0, 100)
                    } else {
                        null
                    },
                    weeklyResetText = obj.optString("weeklyResetText", "").trim(),
                    additionalUsedPercent = if (obj.has("additionalUsedPercent") && !obj.isNull("additionalUsedPercent")) {
                        obj.optInt("additionalUsedPercent").coerceIn(0, 100)
                    } else {
                        null
                    },
                    additionalLeftText = obj.optString("additionalLeftText", "").trim(),
                    additionalPermanent = obj.optBoolean("additionalPermanent", false),
                    syncedAtEpochMs = System.currentTimeMillis()
                )
            }.getOrNull() ?: return

            if (parsed.weeklyUsedPercent == null && parsed.additionalUsedPercent == null) return

            mainHandler.post {
                usageCallbacks[accountId]?.invoke(parsed, isManual)
            }
        }

        @JavascriptInterface
        fun onSyncFailed() {
            mainHandler.post {
                syncFailedCallbacks[accountId]?.invoke()
            }
        }

        @JavascriptInterface
        fun onIdentityDetected(name: String) {
            val clean = name.trim()
            if (clean.isEmpty()) return
            postToWebView { identityCallbacks[accountId]?.invoke(clean) }
        }

        @JavascriptInterface
        fun onSessionStatus(vmState: String?, vmName: String?, expired: Boolean) {
            val cleanState = vmState?.trim()?.takeIf { it.isNotEmpty() }
            val cleanName = vmName?.trim()?.takeIf { it.isNotEmpty() }
            postToWebView { sessionStatusCallbacks[accountId]?.invoke(cleanState, cleanName, expired) }
        }

        @JavascriptInterface
        fun onIncomingMessage(preview: String) {
            val clean = preview.trim()
            postToWebView { incomingMessageCallbacks[accountId]?.invoke(clean) }
        }

        @JavascriptInterface
        fun onApprovalsUpdated(count: Int) {
            postToWebView { approvalsCallbacks[accountId]?.invoke(count.coerceAtLeast(0)) }
        }

        @JavascriptInterface
        fun onScheduledTasksUpdated(tasksJson: String) {
            val list = runCatching {
                val arr = org.json.JSONArray(tasksJson)
                buildList(arr.length()) {
                    for (i in 0 until arr.length()) {
                        val item = arr.optString(i, "").trim()
                        if (item.isNotEmpty()) add(item)
                    }
                }
            }.getOrDefault(emptyList())
            postToWebView { scheduledTasksCallbacks[accountId]?.invoke(list) }
        }

        private fun postToWebView(block: () -> Unit) {
            mainHandler.post(block)
        }
    }

    companion object {
        private const val MAX_WARM_WEBVIEWS = 3
        private const val MAX_INLINE_DOWNLOAD_BYTES = 100L * 1024L * 1024L
        private val USAGE_OBSERVER_JS = """
            (function() {
              if (!location.hostname || location.hostname.indexOf('muse.ai') === -1) return;

              var FALLBACK_SUB_ACTION_ID = '406cd44441421b58cea8309747129141947de9f499';

              function parseSubscriptionObject(sub) {
                if (!sub || typeof sub !== 'object') return null;
                var usage = sub.usage || {};
                var weeklyPct = typeof usage.percentUsed === 'number' ? Math.round(usage.percentUsed) : null;
                if (weeklyPct === null && typeof sub.usageRowValueLabel === 'string') {
                  var wm = sub.usageRowValueLabel.match(/(\d{1,3})\s*%/);
                  if (wm) weeklyPct = parseInt(wm[1], 10);
                }

                var resetText = '';
                if (typeof sub.statusSubtitle === 'string' && sub.statusSubtitle.trim()) {
                  resetText = sub.statusSubtitle
                    .replace(/^weekly\s+limit\s+resets?(?:\s+on)?\s+/i, '')
                    .replace(/^resets?(?:\s+on)?\s+/i, '')
                    .trim();
                } else if (typeof usage.resetsAt === 'number' && usage.resetsAt > 0) {
                  try {
                    var d = new Date(usage.resetsAt * 1000);
                    resetText = d.toLocaleDateString('en-US', { month: 'short', day: 'numeric' });
                  } catch (e) {}
                }

                var planName = '';
                if (typeof sub.usageRowLabel === 'string' && sub.usageRowLabel.trim()) {
                  planName = sub.usageRowLabel.trim();
                } else if (sub.tier && typeof sub.tier.name === 'string') {
                  planName = sub.tier.name.trim();
                }

                var addPct = null;
                var addLeft = '';
                if (typeof sub.topupRowValueLabel === 'string' && sub.topupRowValueLabel.trim()) {
                  var am = sub.topupRowValueLabel.match(/(\d{1,3})\s*%\s*used(?:\s*\(([^)]+)\))?/i);
                  if (am) {
                    addPct = parseInt(am[1], 10);
                    if (am[2]) addLeft = am[2].trim();
                  } else {
                    addLeft = sub.topupRowValueLabel.trim();
                  }
                }
                if (addPct === null && typeof sub.topupTotal === 'number' && sub.topupTotal > 0 && typeof sub.topupBalance === 'number') {
                  addPct = Math.max(0, Math.min(100, Math.round((1 - (sub.topupBalance / sub.topupTotal)) * 100)));
                }
                var addPermanent = !!(
                  (typeof sub.topupTotal === 'number' && sub.topupTotal > 0) ||
                  (typeof sub.topupBalance === 'number' && sub.topupBalance > 0) ||
                  (typeof sub.topupRowLabel === 'string' && sub.topupRowLabel.trim())
                );

                if (weeklyPct === null && addPct === null) return null;
                return {
                  planName: planName,
                  weeklyUsedPercent: weeklyPct,
                  weeklyResetText: resetText,
                  additionalUsedPercent: addPct,
                  additionalLeftText: addLeft,
                  additionalPermanent: addPermanent
                };
              }

              function parseRscText(text) {
                if (!text || text.indexOf('"subscription"') === -1) return null;
                var lines = text.split(/\r?\n/);
                for (var i = 0; i < lines.length; i++) {
                  var line = lines[i].trim();
                  var colonIdx = line.indexOf(':');
                  var jsonPart = colonIdx > 0 && colonIdx <= 4 ? line.slice(colonIdx + 1) : line;
                  if (jsonPart.charAt(0) !== '{') continue;
                  try {
                    var parsed = JSON.parse(jsonPart);
                    if (parsed && parsed.subscription) {
                      return parseSubscriptionObject(parsed.subscription);
                    }
                  } catch (e) {}
                }
                return null;
              }

              function extractDomUsage() {
                var body = document.body;
                if (!body) return null;
                var rawText = body.innerText || '';
                if (!rawText || (rawText.indexOf('% used') === -1 && rawText.indexOf('Weekly limit') === -1)) {
                  return null;
                }

                var lines = rawText.split(/\r?\n/).map(function(s) { return s.trim(); }).filter(Boolean);
                var usageIdx = -1;
                for (var i = 0; i < lines.length; i++) {
                  if (/^usage$/i.test(lines[i])) {
                    usageIdx = i;
                    break;
                  }
                }

                var slice = usageIdx >= 0 ? lines.slice(usageIdx + 1, usageIdx + 24) : lines;
                var endIdx = slice.length;
                for (var j = 0; j < slice.length; j++) {
                  if (/^(language|appearance|meta account|redeem invite code)$/i.test(slice[j])) {
                    endIdx = j;
                    break;
                  }
                }
                var block = slice.slice(0, endIdx);
                var addIdx = -1;
                for (var k = 0; k < block.length; k++) {
                  if (/additional\s+tokens/i.test(block[k])) {
                    addIdx = k;
                    break;
                  }
                }

                var weeklyLines = addIdx >= 0 ? block.slice(0, addIdx) : block;
                var addLines = addIdx >= 0 ? block.slice(addIdx) : [];

                var weeklyText = weeklyLines.join('\n');
                var addText = addLines.join('\n');

                var weeklyPctMatch = weeklyText.match(/(\d{1,3})\s*%\s*used/i);
                var weeklyResetMatch = weeklyText.match(/weekly\s+limit\s+resets?(?:\s+on)?\s+([^\n]+)/i);
                var planName = '';
                for (var p = 0; p < weeklyLines.length; p++) {
                  var line = weeklyLines[p];
                  if (/%|\bweekly\b|\bupgrade\b|\bnever expires\b/i.test(line)) continue;
                  if (line.length >= 2 && line.length <= 36) {
                    planName = line;
                    break;
                  }
                }

                var addPctMatch = addText.match(/(\d{1,3})\s*%\s*used(?:\s*\(([^)]+)\))?/i);
                var addLeftMatch = addText.match(/\(([^)]*(?:left|tokens)[^)]*)\)/i);
                var addPermanent = /never\s+expires/i.test(addText);

                var weeklyPct = weeklyPctMatch ? parseInt(weeklyPctMatch[1], 10) : null;
                var addPct = addPctMatch ? parseInt(addPctMatch[1], 10) : null;
                if (weeklyPct === null && addPct === null) return null;

                return {
                  planName: planName,
                  weeklyUsedPercent: weeklyPct,
                  weeklyResetText: weeklyResetMatch ? weeklyResetMatch[1].trim() : '',
                  additionalUsedPercent: addPct,
                  additionalLeftText: addPctMatch && addPctMatch[2]
                    ? addPctMatch[2].trim()
                    : (addLeftMatch ? addLeftMatch[1].trim() : ''),
                  additionalPermanent: addPermanent
                };
              }

              function emitQuota(parsed, isManual) {
                if (!parsed) return false;
                var key = JSON.stringify(parsed);
                if (isManual || window.__museLastUsagePayload !== key) {
                  window.__museLastUsagePayload = key;
                  if (window.MuseContainerBridge && window.MuseContainerBridge.onUsageParsed) {
                    window.MuseContainerBridge.onUsageParsed(key, !!isManual);
                  }
                }
                return true;
              }

              async function resolveSubscriptionActionId() {
                if (window.__museSubActionId) return window.__museSubActionId;
                try {
                  var scripts = document.querySelectorAll('script[src*="/_next/static/"]');
                  for (var i = 0; i < scripts.length; i++) {
                    var src = scripts[i].src;
                    if (!src) continue;
                    try {
                      var res = await window.__museRawFetch(src, { cache: 'force-cache' });
                      var txt = await res.text();
                      var m = txt.match(/["']([0-9a-f]{40,42})["'][^;\n]{0,120}"fetchSubscriptionAction"/);
                      if (m && m[1]) {
                        window.__museSubActionId = m[1];
                        return m[1];
                      }
                    } catch (e) {}
                  }
                } catch (e) {}
                return FALLBACK_SUB_ACTION_ID;
              }

              async function fetchQuotaDirect(isManual) {
                if (window.__museQuotaFetching) return false;
                window.__museQuotaFetching = true;
                try {
                  var actionId = await resolveSubscriptionActionId();
                  var endpoints = [location.pathname || '/', '/'];
                  for (var ei = 0; ei < endpoints.length; ei++) {
                    var res = await window.__museRawFetch(endpoints[ei], {
                      method: 'POST',
                      credentials: 'include',
                      headers: {
                        'Accept': 'text/x-component',
                        'Content-Type': 'text/plain;charset=UTF-8',
                        'Next-Action': actionId
                      },
                      body: JSON.stringify([{ includeAgreement: false }])
                    });
                    if (res && res.ok) {
                      var txt = await res.text();
                      var parsed = parseRscText(txt);
                      if (parsed) {
                        return emitQuota(parsed, isManual);
                      }
                    }
                  }
                } catch (e) {
                } finally {
                  window.__museQuotaFetching = false;
                }
                return false;
              }

              window.__museSyncUsageNow = async function(isManual) {
                var ok = await fetchQuotaDirect(isManual);
                if (!ok) {
                  var domParsed = extractDomUsage();
                  ok = emitQuota(domParsed, isManual);
                }
                if (!ok && isManual && window.MuseContainerBridge && window.MuseContainerBridge.onSyncFailed) {
                  window.MuseContainerBridge.onSyncFailed();
                }
                return ok;
              };

              if (!window.__museRawFetch) {
                window.__museRawFetch = window.fetch.bind(window);
                window.fetch = async function() {
                  var args = arguments;
                  var url = typeof args[0] === 'string' ? args[0] : (args[0] && args[0].url) || '';
                  var res = await window.__museRawFetch.apply(window, args);
                  try {
                    if (url && url.indexOf('/api/session') !== -1) {
                      var sClone = res.clone();
                      sClone.json().then(function(sData) {
                        if (window.MuseContainerBridge && window.MuseContainerBridge.onSessionStatus) {
                          window.MuseContainerBridge.onSessionStatus(
                            sData && (sData.vm_state || sData.status) ? String(sData.vm_state || sData.status) : '',
                            sData && sData.vm_name ? String(sData.vm_name) : '',
                            res.status === 401
                          );
                        }
                      }).catch(function() {
                        if (res.status === 401 && window.MuseContainerBridge && window.MuseContainerBridge.onSessionStatus) {
                          window.MuseContainerBridge.onSessionStatus('', '', true);
                        }
                      });
                    } else if (res.status === 401 && url && url.indexOf('muse.ai') !== -1) {
                      if (window.MuseContainerBridge && window.MuseContainerBridge.onSessionStatus) {
                        window.MuseContainerBridge.onSessionStatus('', '', true);
                      }
                    }
                    if (url && (url === '/' || url.indexOf('muse.ai/') !== -1) && url.indexOf('/api/falco') === -1) {
                      var clone = res.clone();
                      clone.text().then(function(txt) {
                        var subParsed = parseRscText(txt);
                        if (subParsed) {
                          emitQuota(subParsed, false);
                        } else if (/\/api\/hatch\/.*(chat|message|run|agent|stream)/i.test(url)) {
                          if (window.__musePostChatTimer) clearTimeout(window.__musePostChatTimer);
                          window.__musePostChatTimer = setTimeout(function() {
                            window.__museSyncUsageNow(false);
                          }, 2200);
                        }
                      }).catch(function() {});
                    }
                  } catch (e) {}
                  return res;
                };
              }

              if (!window.__museUsageObserverInstalled) {
                window.__museUsageObserverInstalled = true;
                var timer = null;
                var observer = new MutationObserver(function() {
                  if (timer) clearTimeout(timer);
                  timer = setTimeout(function() {
                    var domParsed = extractDomUsage();
                    if (domParsed) emitQuota(domParsed, false);
                  }, 500);
                });
                if (document.body) {
                  observer.observe(document.body, { childList: true, subtree: true, characterData: true });
                }
              }

              if (!window.__museExtendedObserversInstalled) {
                window.__museExtendedObserversInstalled = true;
                window.__musePageSettled = false;
                window.__museInBackground = false;
                window.__museBgBaselineText = '';
                window.__museBgLastEmittedText = '';
                window.__museBgPollTimer = null;
                window.__museLastAssistantCount = 0;
                window.__museLastAssistantText = '';
                window.__musePendingPreview = '';
                window.__museReplyDebounce = null;
                window.__museLastIdentity = '';
                window.__museLastApprovals = -1;
                window.__museLastTasksJson = '';

                function queryAssistantNodes() {
                  var primary = document.querySelectorAll('[aria-label*="Assistant message" i], [data-testid*="assistant-message" i], [data-message-author-role="assistant"], [data-role="assistant"]');
                  if (primary && primary.length > 0) return primary;
                  return document.querySelectorAll('main [class*="prose"], main article');
                }

                function extractCleanText(el) {
                  if (!el) return '';
                  return String(el.innerText || el.textContent || '').replace(/\s+/g, ' ').trim();
                }

                function getReadableBodyText() {
                  try {
                    var root = document.querySelector('main') || document.body;
                    if (!root) return '';
                    var raw = String(root.innerText || '').replace(/\b\d{1,2}:\d{2}(?::\d{2})?\b/g, '').replace(/\s+/g, ' ').trim();
                    return raw;
                  } catch (e) {
                    return '';
                  }
                }

                function checkBackgroundBodyDelta() {
                  try {
                    if (!window.__museInBackground || !window.__museBgReady) return;
                    var nowText = getReadableBodyText();
                    if (!nowText) return;
                    if (!window.__museBgBaselineText) {
                      window.__museBgBaselineText = nowText;
                      return;
                    }
                    // Only trigger when genuinely new reply text is added (length grows by >= 12 chars)
                    var grew = nowText.length - window.__museBgBaselineText.length >= 12;
                    var tailNow = nowText.slice(-140);
                    if (grew && tailNow !== window.__museBgLastEmittedText) {
                      window.__museBgBaselineText = nowText;
                      window.__museBgLastEmittedText = tailNow;
                      if (window.MuseContainerBridge && window.MuseContainerBridge.onIncomingMessage) {
                        window.MuseContainerBridge.onIncomingMessage(tailNow);
                      }
                    }
                  } catch (e) {}
                }

                window.__museSetBackground = function(inBg) {
                  window.__museInBackground = !!inBg;
                  window.__museBgReady = false;
                  if (window.__museBgPollTimer) {
                    clearInterval(window.__museBgPollTimer);
                    window.__museBgPollTimer = null;
                  }
                  if (window.__museBgArmTimer) {
                    clearTimeout(window.__museBgArmTimer);
                    window.__museBgArmTimer = null;
                  }
                  if (window.__museReplyDebounce) {
                    clearTimeout(window.__museReplyDebounce);
                    window.__museReplyDebounce = null;
                  }
                  if (window.__museInBackground) {
                    // Snapshot baseline immediately and arm after 800ms settle to ignore leaving transitions
                    window.__museBgBaselineText = getReadableBodyText();
                    window.__museBgLastEmittedText = window.__museBgBaselineText.slice(-140);
                    window.__museBgArmTimer = setTimeout(function() {
                      if (!window.__museInBackground) return;
                      window.__museBgReady = true;
                      window.__museBgPollTimer = setInterval(checkBackgroundBodyDelta, 1500);
                    }, 800);
                  } else {
                    window.__museBgBaselineText = '';
                    window.__museBgLastEmittedText = '';
                    var msgs = queryAssistantNodes();
                    window.__museLastAssistantCount = msgs.length;
                    window.__museLastAssistantText = msgs.length > 0 ? extractCleanText(msgs[msgs.length - 1]) : '';
                  }
                };

                function probeSessionOnce() {
                  try {
                    if (window.__museSessionProbed) return;
                    window.__museSessionProbed = true;
                    window.__museRawFetch('/api/session', { credentials: 'include' }).then(function(r) {
                      if (!r.ok) {
                        if (r.status === 401 && window.MuseContainerBridge && window.MuseContainerBridge.onSessionStatus) {
                          window.MuseContainerBridge.onSessionStatus('', '', true);
                        }
                        return null;
                      }
                      return r.json();
                    }).then(function(sData) {
                      if (sData && window.MuseContainerBridge && window.MuseContainerBridge.onSessionStatus) {
                        var st = sData.vm_state || sData.status || (sData.vm && sData.vm.state) || '';
                        var nm = sData.vm_name || (sData.vm && sData.vm.name) || '';
                        if (st || nm) {
                          window.MuseContainerBridge.onSessionStatus(String(st), String(nm), false);
                        }
                      }
                    }).catch(function() {});
                  } catch (e) {}
                }

                function detectIdentity() {
                  try {
                    var t = document.title || '';
                    var m = t.match(/Chat\s*[—\-]\s*(.+)$/i);
                    var name = m && m[1] ? m[1].trim() : '';
                    if (!name) {
                      var idEl = document.querySelector('[data-testid="hatch-status-panel-sliding-surface"] [data-testid*="identity"], header [data-testid*="user"]');
                      if (idEl && idEl.textContent) name = idEl.textContent.trim().split('\n')[0].trim();
                    }
                    if (name && name !== window.__museLastIdentity && window.MuseContainerBridge && window.MuseContainerBridge.onIdentityDetected) {
                      window.__museLastIdentity = name;
                      window.MuseContainerBridge.onIdentityDetected(name);
                    }
                  } catch (e) {}
                }

                function detectPanelState() {
                  try {
                    var panel = document.querySelector('[data-testid="hatch-status-panel-sliding-surface"]');
                    if (!panel) return;
                    var text = panel.innerText || '';
                    var apprMatch = text.match(/Approvals?\s*\(?(\d+)\)?/i);
                    var apprCount = apprMatch ? parseInt(apprMatch[1], 10) : 0;
                    if (apprCount !== window.__museLastApprovals && window.MuseContainerBridge && window.MuseContainerBridge.onApprovalsUpdated) {
                      window.__museLastApprovals = apprCount;
                      window.MuseContainerBridge.onApprovalsUpdated(apprCount);
                    }
                    var tasks = [];
                    var headings = panel.querySelectorAll('h3');
                    for (var i = 0; i < headings.length; i++) {
                      var ht = (headings[i].textContent || '').trim();
                      if (/scheduled tasks?/i.test(ht)) {
                        tasks.push(ht);
                        var nextEl = headings[i].nextElementSibling;
                        if (nextEl) {
                          var items = nextEl.querySelectorAll('li, [role="listitem"], p');
                          for (var j = 0; j < items.length && tasks.length < 6; j++) {
                            var it = (items[j].textContent || '').trim();
                            if (it) tasks.push(it);
                          }
                        }
                      }
                    }
                    var tJson = JSON.stringify(tasks);
                    if (tJson !== window.__museLastTasksJson && window.MuseContainerBridge && window.MuseContainerBridge.onScheduledTasksUpdated) {
                      window.__museLastTasksJson = tJson;
                      window.MuseContainerBridge.onScheduledTasksUpdated(tJson);
                    }
                  } catch (e) {}
                }

                function detectIncomingAssistant() {
                  try {
                    if (!window.__museInBackground) return;
                    var msgs = queryAssistantNodes();
                    var count = msgs.length;
                    var last = count > 0 ? msgs[count - 1] : null;
                    var lastText = extractCleanText(last);

                    if (!window.__musePageSettled) {
                      window.__museLastAssistantCount = count;
                      window.__museLastAssistantText = lastText;
                      return;
                    }

                    var countIncreased = count > window.__museLastAssistantCount;
                    var textChangedSignificantly = count > 0 &&
                      lastText.length >= 6 &&
                      lastText !== window.__museLastAssistantText &&
                      (lastText.length - window.__museLastAssistantText.length >= 6 || countIncreased);

                    if (countIncreased || textChangedSignificantly) {
                      window.__museLastAssistantCount = count;
                      window.__musePendingPreview = lastText.slice(0, 140) || 'Pesan baru dari Muse';
                      if (window.__museReplyDebounce) clearTimeout(window.__museReplyDebounce);
                      window.__museReplyDebounce = setTimeout(function() {
                        var latestMsgs = queryAssistantNodes();
                        var latestEl = latestMsgs.length > 0 ? latestMsgs[latestMsgs.length - 1] : null;
                        var finalText = extractCleanText(latestEl) || window.__musePendingPreview;
                        if (finalText && finalText !== window.__museLastAssistantText) {
                          window.__museLastAssistantText = finalText;
                          if (window.MuseContainerBridge && window.MuseContainerBridge.onIncomingMessage) {
                            window.MuseContainerBridge.onIncomingMessage(finalText.slice(0, 140));
                          }
                        }
                      }, 1400);
                    }
                  } catch (e) {}
                }

                if (window.Notification && !window.__museNotifHooked) {
                  window.__museNotifHooked = true;
                  var OrigNotif = window.Notification;
                  window.Notification = function(title, opts) {
                    try {
                      var body = (opts && opts.body) ? String(opts.body) : String(title || '');
                      if (window.MuseContainerBridge && window.MuseContainerBridge.onIncomingMessage) {
                        window.MuseContainerBridge.onIncomingMessage(body.slice(0, 140));
                      }
                    } catch (e) {}
                    return new OrigNotif(title, opts);
                  };
                  window.Notification.permission = OrigNotif.permission;
                  window.Notification.requestPermission = OrigNotif.requestPermission ? OrigNotif.requestPermission.bind(OrigNotif) : undefined;
                }

                setTimeout(function() {
                  window.__musePageSettled = true;
                  detectIdentity();
                  detectPanelState();
                  probeSessionOnce();
                  var msgs = queryAssistantNodes();
                  window.__museLastAssistantCount = msgs.length;
                  window.__museLastAssistantText = msgs.length > 0 ? extractCleanText(msgs[msgs.length - 1]) : '';
                }, 2500);

                var extTimer = null;
                var extObserver = new MutationObserver(function() {
                  if (extTimer) clearTimeout(extTimer);
                  extTimer = setTimeout(function() {
                    detectIdentity();
                    detectPanelState();
                    detectIncomingAssistant();
                    checkBackgroundBodyDelta();
                  }, 600);
                });
                if (document.body) {
                  extObserver.observe(document.body, { childList: true, subtree: true, characterData: true });
                }
              }

              // Auto-sync once shortly after page load without needing to open General
              if (!window.__museInitialSyncScheduled) {
                window.__museInitialSyncScheduled = true;
                setTimeout(function() {
                  window.__museSyncUsageNow(false);
                }, 1400);
              }
            })();
        """.trimIndent()
    }
}
