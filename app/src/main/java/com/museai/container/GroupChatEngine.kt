package com.museai.container

import android.content.Context
import android.net.Uri
import android.view.ViewGroup
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import com.museai.container.ui.MuseAccount
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONObject
import org.json.JSONTokener
import kotlin.coroutines.resume

/**
 * Mesin grup chat via WebView: mengirim pesan ke halaman muse.ai tiap akun
 * anggota dan membaca balasan dari DOM halaman.
 *
 * CATATAN KERAPUHAN DOM: muse.ai tidak menyediakan API publik untuk ini.
 * Selektor di bawah adalah daftar heuristik berurutan (paling spesifik dulu,
 * cadangan generik terakhir) supaya mudah diperbaiki bila tampilan muse.ai
 * berubah. Bila pengiriman/pembacaan gagal, anggota itu dilaporkan gagal di
 * linimasa grup dan pengguna bisa membuka sesi akunnya langsung.
 */
class GroupChatEngine(
    private val webViewManager: MuseWebViewManager,
    private val backgroundHost: () -> ViewGroup,
    private val onShowFileChooser: (
        filePathCallback: ValueCallback<Array<Uri>>,
        fileChooserParams: WebChromeClient.FileChooserParams
    ) -> Boolean
) {
    enum class MemberPhase { SENDING, WAITING, DONE, FAILED, TIMEOUT }

    data class MemberResult(
        val account: MuseAccount,
        val phase: MemberPhase,
        val replyText: String? = null,
        val errorText: String? = null,
        val attachmentError: String? = null
    )

    /** Lampiran file grup: isi base64 siap suntik ke halaman muse.ai. */
    data class GroupAttachment(
        val name: String,
        val mimeType: String,
        val sizeBytes: Long,
        val base64: String
    )

    /**
     * Jalankan satu ronde: kirim [text] ke semua [targets] (paralel dengan
     * jeda kecil antar akun), lalu tunggu balasan masing-masing.
     * [onPhase] dipanggil setiap perubahan status anggota.
     */
    suspend fun runRound(
        context: Context,
        targets: List<MuseAccount>,
        text: String,
        attachment: GroupAttachment? = null,
        onPhase: (MuseAccount, MemberPhase) -> Unit
    ): List<MemberResult> {
        // Jaga WebView semua anggota tetap hangat selama ronde berjalan.
        webViewManager.warmLimitOverride = targets.size + 1
        try {
            targets.forEach { account ->
                runCatching {
                    webViewManager.ensureBackgroundWebView(
                        context, account, backgroundHost(), onShowFileChooser
                    )
                }
            }
            return coroutineScope {
                targets.mapIndexed { index, account ->
                    async {
                        delay(index * STAGGER_MS)
                        sendAndAwaitReply(account, text, attachment, onPhase)
                    }
                }.awaitAll()
            }
        } finally {
            webViewManager.warmLimitOverride = 0
        }
    }

    private suspend fun sendAndAwaitReply(
        account: MuseAccount,
        text: String,
        attachment: GroupAttachment?,
        onPhase: (MuseAccount, MemberPhase) -> Unit
    ): MemberResult {
        onPhase(account, MemberPhase.SENDING)

        // Tunggu halaman siap & kolom chat muncul (akun baru dibuka / login).
        val ready = waitForChatInput(account.id)
        if (!ready) {
            onPhase(account, MemberPhase.FAILED)
            return MemberResult(
                account, MemberPhase.FAILED,
                errorText = "Halaman muse.ai belum siap atau akun belum login. " +
                    "Ketuk untuk membuka sesi akun ini."
            )
        }

        // Lampiran dulu: suntikkan file ke input[type=file] halaman.
        // Bila gagal, teks tetap dikirim dan kegagalan dilaporkan.
        var attachmentError: String? = null
        if (attachment != null) {
            val attached = attachFile(account.id, attachment)
            if (!attached) {
                attachmentError = "Lampiran \"${attachment.name}\" gagal diunggah " +
                    "ke akun ${account.label}. Teks tetap dikirim; ketuk akun " +
                    "untuk membuka sesi dan unggah manual."
            } else {
                // Beri waktu halaman memproses unggahan sebelum teks dikirim.
                delay(ATTACH_SETTLE_MS)
            }
        }

        // Catat keadaan sebelum kirim agar balasan baru bisa dikenali.
        val before = probe(account.id)

        val sent = evalJson(account.id, sendScript(text))
        if (sent?.optBoolean("ok") != true) {
            onPhase(account, MemberPhase.FAILED)
            return MemberResult(
                account, MemberPhase.FAILED,
                errorText = "Gagal mengirim pesan ke akun ini. " +
                    "Ketuk untuk membuka sesi dan kirim manual.",
                attachmentError = attachmentError
            )
        }

        onPhase(account, MemberPhase.WAITING)
        val reply = awaitReply(account.id, before)
        return if (reply != null) {
            onPhase(account, MemberPhase.DONE)
            MemberResult(
                account, MemberPhase.DONE,
                replyText = reply, attachmentError = attachmentError
            )
        } else {
            onPhase(account, MemberPhase.TIMEOUT)
            MemberResult(
                account, MemberPhase.TIMEOUT,
                errorText = "Tidak ada balasan terbaca. Ketuk untuk membuka sesi dan melihat langsung.",
                attachmentError = attachmentError
            )
        }
    }

    private suspend fun waitForChatInput(accountId: String): Boolean {
        val deadline = System.currentTimeMillis() + PAGE_READY_TIMEOUT_MS
        while (System.currentTimeMillis() < deadline) {
            val probe = probe(accountId)
            if (probe != null && probe.optBoolean("hasInput")) return true
            delay(POLL_INTERVAL_MS)
        }
        return false
    }

    /**
     * Poll DOM sampai teks balasan baru muncul, stabil di dua poll berurutan,
     * dan indikator streaming (tombol stop / penanda mengetik) hilang.
     */
    private suspend fun awaitReply(accountId: String, before: JSONObject?): String? {
        val beforeCount = before?.optInt("assistantCount", 0) ?: 0
        val beforeLast = before?.optString("lastAssistant", "") ?: ""
        val deadline = System.currentTimeMillis() + REPLY_TIMEOUT_MS
        var lastSeen = ""
        var stablePolls = 0

        while (System.currentTimeMillis() < deadline) {
            delay(POLL_INTERVAL_MS)
            val probe = probe(accountId) ?: continue
            val count = probe.optInt("assistantCount", 0)
            val last = probe.optString("lastAssistant", "").trim()
            val streaming = probe.optBoolean("streaming")

            val isNew = last.isNotEmpty() && (count > beforeCount || last != beforeLast)
            if (!isNew) {
                stablePolls = 0
                continue
            }
            if (last == lastSeen && !streaming) {
                stablePolls++
                if (stablePolls >= STABLE_POLLS_NEEDED) return last
            } else {
                lastSeen = last
                stablePolls = 0
            }
        }
        // Timeout: kembalikan teks terakhir yang sempat terbaca bila ada.
        return lastSeen.takeIf { it.isNotEmpty() }
    }

    private suspend fun probe(accountId: String): JSONObject? =
        evalJson(accountId, PROBE_JS)

    private suspend fun evalJson(accountId: String, script: String): JSONObject? {
        val raw = suspendCancellableCoroutine<String?> { cont ->
            webViewManager.evaluateJs(accountId, script) { value ->
                if (cont.isActive) cont.resume(value)
            }
        } ?: return null
        if (raw == "null") return null
        return runCatching {
            val decoded = JSONTokener(raw).nextValue()
            when (decoded) {
                is String -> JSONObject(decoded)
                is JSONObject -> decoded
                else -> null
            }
        }.getOrNull()
    }

    /**
     * Suntikkan file ke halaman: base64 dikirim per potongan 256 KB agar
     * evaluateJavascript tidak menerima satu string raksasa, lalu dibuat
     * File lewat DataTransfer dan di-dispatch ke input[type=file].
     */
    private suspend fun attachFile(accountId: String, attachment: GroupAttachment): Boolean {
        val init = evalJson(
            accountId,
            "(function(){ window.__museAttachParts = []; " +
                "return JSON.stringify({ok:true}); })()"
        )
        if (init?.optBoolean("ok") != true) return false
        val chunks = attachment.base64.chunked(ATTACH_CHUNK_CHARS)
        for (chunk in chunks) {
            val quoted = JSONObject.quote(chunk)
            val pushed = evalJson(
                accountId,
                "(function(){ window.__museAttachParts.push($quoted); " +
                    "return JSON.stringify({ok:true}); })()"
            )
            if (pushed?.optBoolean("ok") != true) return false
        }
        val name = JSONObject.quote(attachment.name)
        val mime = JSONObject.quote(attachment.mimeType)
        val done = evalJson(accountId, attachFinalizeScript(name, mime))
        return done?.optBoolean("ok") == true
    }

    private fun attachFinalizeScript(nameQuoted: String, mimeQuoted: String): String {
        return """
        (function(){
          try {
            var inputs = document.querySelectorAll('input[type="file"]');
            if (!inputs.length) return JSON.stringify({ok:false, reason:'no-file-input'});
            var input = inputs[inputs.length - 1];
            var b64 = (window.__museAttachParts || []).join('');
            window.__museAttachParts = [];
            var bin = atob(b64);
            var bytes = new Uint8Array(bin.length);
            for (var i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i);
            var file = new File([bytes], $nameQuoted, {type: $mimeQuoted});
            var dt = new DataTransfer();
            dt.items.add(file);
            input.files = dt.files;
            input.dispatchEvent(new Event('input', {bubbles:true}));
            input.dispatchEvent(new Event('change', {bubbles:true}));
            return JSON.stringify({ok:true, size: file.size});
          } catch (e) {
            return JSON.stringify({ok:false, reason:String(e)});
          }
        })()
        """.trimIndent()
    }

    private fun sendScript(text: String): String {
        val quoted = JSONObject.quote(text)
        return """
        (function(){
          try {
            var text = $quoted;
            var input = window.__museGroupFindInput && window.__museGroupFindInput();
            if (!input) return JSON.stringify({ok:false, reason:'no-input'});
            input.focus();
            if (input.tagName === 'TEXTAREA' || input.tagName === 'INPUT') {
              var proto = input.tagName === 'TEXTAREA'
                ? window.HTMLTextAreaElement.prototype
                : window.HTMLInputElement.prototype;
              var setter = Object.getOwnPropertyDescriptor(proto, 'value').set;
              setter.call(input, text);
              input.dispatchEvent(new Event('input', {bubbles:true}));
              input.dispatchEvent(new Event('change', {bubbles:true}));
            } else {
              document.execCommand('selectAll', false, null);
              document.execCommand('insertText', false, text);
              input.dispatchEvent(new InputEvent('input', {bubbles:true, data:text}));
            }
            var sendBtn = window.__museGroupFindSend && window.__museGroupFindSend(input);
            if (sendBtn) {
              sendBtn.click();
              return JSON.stringify({ok:true, via:'button'});
            }
            ['keydown','keypress','keyup'].forEach(function(type){
              input.dispatchEvent(new KeyboardEvent(type, {
                key:'Enter', code:'Enter', keyCode:13, which:13, bubbles:true
              }));
            });
            return JSON.stringify({ok:true, via:'enter'});
          } catch (e) {
            return JSON.stringify({ok:false, reason:String(e)});
          }
        })()
        """.trimIndent()
    }

    companion object {
        private const val STAGGER_MS = 600L
        private const val POLL_INTERVAL_MS = 2_000L
        private const val PAGE_READY_TIMEOUT_MS = 45_000L
        private const val REPLY_TIMEOUT_MS = 120_000L
        private const val STABLE_POLLS_NEEDED = 2
        private const val ATTACH_CHUNK_CHARS = 262_144
        private const val ATTACH_SETTLE_MS = 1_500L

        /**
         * Heuristik DOM muse.ai. Urutan selektor = dari paling spesifik ke
         * cadangan generik. Perbaiki daftar ini bila tampilan muse.ai berubah.
         */
        private val PROBE_JS = """
        (function(){
          try {
            if (!window.__museGroupFindInput) {
              window.__museGroupFindInput = function(){
                var selectors = [
                  'textarea[placeholder]',
                  '[contenteditable="true"][role="textbox"]',
                  '[role="textbox"][contenteditable]',
                  'textarea',
                  '[contenteditable="true"]'
                ];
                for (var i = 0; i < selectors.length; i++) {
                  var els = document.querySelectorAll(selectors[i]);
                  for (var j = els.length - 1; j >= 0; j--) {
                    var el = els[j];
                    var r = el.getBoundingClientRect();
                    if (r.width > 40 && r.height > 10 && !el.disabled) return el;
                  }
                }
                return null;
              };
              window.__museGroupFindSend = function(input){
                var scope = input;
                for (var up = 0; up < 6 && scope; up++) {
                  var buttons = scope.querySelectorAll ? scope.querySelectorAll('button') : [];
                  for (var i = 0; i < buttons.length; i++) {
                    var b = buttons[i];
                    var label = ((b.getAttribute('aria-label') || '') + ' ' +
                                 (b.getAttribute('title') || '')).toLowerCase();
                    if (!b.disabled && (label.indexOf('kirim') >= 0 ||
                        label.indexOf('send') >= 0 || b.type === 'submit')) return b;
                  }
                  scope = scope.parentElement;
                }
                return null;
              };
            }
            var input = window.__museGroupFindInput();
            var assistantSelectors = [
              '[data-message-author-role="assistant"]',
              '[data-role="assistant"]',
              '[data-testid*="assistant"]',
              '.assistant-message',
              'article'
            ];
            var nodes = [];
            for (var s = 0; s < assistantSelectors.length; s++) {
              nodes = Array.prototype.slice.call(
                document.querySelectorAll(assistantSelectors[s]));
              nodes = nodes.filter(function(n){
                return (n.innerText || '').trim().length > 0;
              });
              if (nodes.length > 0) break;
            }
            var lastAssistant = nodes.length
              ? (nodes[nodes.length - 1].innerText || '').trim().slice(0, 8000)
              : '';
            var streaming = false;
            var allButtons = document.querySelectorAll('button');
            for (var k = 0; k < allButtons.length; k++) {
              var bl = ((allButtons[k].getAttribute('aria-label') || '') + ' ' +
                        (allButtons[k].getAttribute('title') || '')).toLowerCase();
              if (bl.indexOf('stop') >= 0 || bl.indexOf('berhenti') >= 0) {
                streaming = true; break;
              }
            }
            if (!streaming) {
              streaming = !!document.querySelector(
                '[data-testid*="typing"], .typing-indicator, [aria-label*="mengetik" i]');
            }
            return JSON.stringify({
              hasInput: !!input,
              assistantCount: nodes.length,
              lastAssistant: lastAssistant,
              streaming: streaming,
              url: location.href
            });
          } catch (e) {
            return JSON.stringify({hasInput:false, assistantCount:0,
              lastAssistant:'', streaming:false, error:String(e)});
          }
        })()
        """.trimIndent()
    }
}
