package com.continueo.autologin.automation

import com.continueo.autologin.security.StudentPhotoStore
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class ExtractedPhotoResult(
    val found: Boolean,
    val url: String = "",
    val dataUrl: String = "",
    val score: Int = 0,
    val reason: String = ""
)

/**
 * Multi-strategy JavaScript extractor for finding the logged-in student's profile photo
 * inside BMSIT&M Contineo (including same-origin iframes) while rejecting college logos,
 * icons, QR codes, banners, SVGs, and placeholders.
 */
object StudentPhotoExtractor {

    fun buildExtractScript(usn: String = ""): String {
        val usnJson = JSONObject.quote(usn.trim().uppercase())
        return """
        (function() {
            try {
                var targetUsn = $usnJson;
                var contexts = [];
                function addContext(doc, win) {
                    if (!doc) return;
                    contexts.push({ doc: doc, win: win });
                    try {
                        var frames = doc.querySelectorAll('iframe, frame');
                        for (var f = 0; f < frames.length; f++) {
                            try {
                                var fDoc = frames[f].contentDocument;
                                var fWin = frames[f].contentWindow;
                                if (fDoc) addContext(fDoc, fWin);
                            } catch (_) {}
                        }
                    } catch (_) {}
                }
                addContext(document, window);

                // Skip login & ID-card verification screens
                var hasDashboardMarkers = !!document.querySelector('.bb, .cn-att-stat, .cn-course-table, .cn-attend-list1, .cn-attend-list2, .sc-progress, .cn-stu-details, .cn-profile');
                if (!hasDashboardMarkers) {
                    if (document.getElementById('username') || document.getElementById('dd')) {
                        return JSON.stringify({ found: false, reason: 'login_page' });
                    }
                    var bodyText = document.body ? (document.body.innerText || '') : '';
                    if (bodyText.indexOf('Enter the ID Card Number') !== -1) {
                        return JSON.stringify({ found: false, reason: 'id_card_page' });
                    }
                }

                var rejectRegex = /(logo|banner|header[-_]?bg|captcha|favicon|sprite|badge|flag|arrow|spinner|loading|placeholder|no[-_]?img|no[-_]?image|no[-_]?photo|dummy|blank|watermark|seal|emblem|stamp|signature|\bsign\b|qrcode|\bqr\b|barcode|contineo|bmsit[-_]?logo)/i;
                var strongPhotoRegex = /(student[-_]?photo|stu[-_]?photo|stuphoto|profile[-_]?pic|profilepic|user[-_]?photo|passport|portrait|student[-_]?img|student[-_]?image|avatar)/i;
                var pathHintRegex = /(photo|photos|student|stu[_\/-]|profile|upload|uploads|member|avatar|userimg|stupic|images\/s)/i;
                var containerHintRegex = /(cn-stu|cn-profile|stu[-_]?photo|stu[-_]?info|stu[-_]?details|student[-_]?card|student[-_]?info|profile|avatar|user[-_]?info|uk-comment-header)/i;

                var best = null;
                var bestScore = -999;
                var sawLoadingCandidate = false;

                for (var c = 0; c < contexts.length; c++) {
                    var doc = contexts[c].doc;
                    var imgs = [];
                    try {
                        imgs = doc.querySelectorAll('img');
                    } catch (_) {
                        continue;
                    }
                    for (var i = 0; i < imgs.length; i++) {
                        var img = imgs[i];
                        var rawSrc = (img.currentSrc || img.getAttribute('src') || '').trim();
                        if (!rawSrc) continue;
                        var lowerSrc = rawSrc.toLowerCase();
                        if (lowerSrc.indexOf('.svg') !== -1 || lowerSrc.indexOf('data:image/svg') === 0) continue;

                        var cls = (img.className && typeof img.className === 'string') ? img.className : '';
                        var idStr = img.id || '';
                        var altStr = img.alt || '';
                        var titleStr = img.title || '';
                        var meta = (cls + ' ' + idStr + ' ' + altStr + ' ' + titleStr + ' ' + (lowerSrc.indexOf('data:') === 0 ? '' : rawSrc)).toLowerCase();

                        if (rejectRegex.test(meta)) continue;

                        var containerMeta = '';
                        try {
                            var parent = img.closest ? img.closest('div, section, aside, figure, li, td, header') : img.parentElement;
                            var hops = 0;
                            while (parent && hops < 3) {
                                var pCls = (parent.className && typeof parent.className === 'string') ? parent.className : '';
                                containerMeta += ' ' + pCls + ' ' + (parent.id || '');
                                parent = parent.parentElement;
                                hops++;
                            }
                        } catch (_) {}
                        containerMeta = containerMeta.toLowerCase();
                        if (/(navbar-brand|site-logo|college-logo|header-logo)/i.test(containerMeta)) continue;

                        if (!img.complete) {
                            if (strongPhotoRegex.test(meta) || pathHintRegex.test(meta) || containerHintRegex.test(containerMeta)) {
                                sawLoadingCandidate = true;
                            }
                            continue;
                        }

                        var nw = img.naturalWidth || 0;
                        var nh = img.naturalHeight || 0;
                        if (nw < 40 || nh < 40) continue;

                        var ratio = nw / nh;
                        if (ratio < 0.42 || ratio > 1.9) continue;

                        var score = 0;
                        if (strongPhotoRegex.test(meta)) score += 12;
                        if (pathHintRegex.test(meta)) score += 7;
                        if (targetUsn && targetUsn.length >= 6 && rawSrc.toUpperCase().indexOf(targetUsn) !== -1) score += 14;
                        if (targetUsn && targetUsn.length >= 6 && altStr.toUpperCase().indexOf(targetUsn) !== -1) score += 10;
                        if (containerHintRegex.test(containerMeta)) score += 6;
                        if (ratio >= 0.62 && ratio <= 1.08) score += 5;
                        else if (ratio > 1.08 && ratio <= 1.35) score += 2;
                        if (nw >= 80 && nh >= 80 && nw <= 1600 && nh <= 1600) score += 2;
                        if (lowerSrc.indexOf('data:image/jpeg') === 0 || lowerSrc.indexOf('data:image/png') === 0 || lowerSrc.indexOf('data:image/webp') === 0) {
                            if (rawSrc.length > 2000) score += 4;
                        }
                        if (/(college|campus|building|notice|circular|icon|thumb[-_]?ad)/i.test(meta)) score -= 12;

                        if (score > bestScore) {
                            bestScore = score;
                            best = { img: img, src: rawSrc, doc: doc, nw: nw, nh: nh };
                        }
                    }
                }

                if (!best || bestScore < 4) {
                    return JSON.stringify({
                        found: false,
                        reason: sawLoadingCandidate ? 'loading' : 'not_found',
                        score: bestScore
                    });
                }

                // Resolve absolute URL relative to the owning document
                var absUrl = best.src;
                try {
                    if (absUrl.indexOf('data:') !== 0) {
                        absUrl = new URL(best.src, best.doc.baseURI || window.location.href).href;
                    }
                } catch (_) {}

                // Prefer direct in-session canvas export so authenticated session cookies are reused automatically
                var dataUrl = null;
                if (best.src.indexOf('data:image/') === 0 && best.src.indexOf('data:image/svg') !== 0) {
                    dataUrl = best.src;
                } else {
                    try {
                        var maxSide = 256;
                        var scale = Math.min(1, maxSide / Math.max(best.nw, best.nh));
                        var tw = Math.max(1, Math.round(best.nw * scale));
                        var th = Math.max(1, Math.round(best.nh * scale));
                        var canvas = document.createElement('canvas');
                        canvas.width = tw;
                        canvas.height = th;
                        var ctx = canvas.getContext('2d');
                        ctx.drawImage(best.img, 0, 0, tw, th);
                        var exported = canvas.toDataURL('image/jpeg', 0.88);
                        if (exported && exported.indexOf('data:image/jpeg;base64,') === 0 && exported.length > 200) {
                            dataUrl = exported;
                        }
                    } catch (_) {
                        // Tainted cross-origin canvas — fall back to cookie-authenticated HTTP fetch in Kotlin
                        dataUrl = null;
                    }
                }

                return JSON.stringify({
                    found: true,
                    url: absUrl,
                    dataUrl: dataUrl,
                    score: bestScore,
                    width: best.nw,
                    height: best.nh
                });
            } catch (e) {
                return JSON.stringify({ found: false, reason: 'error' });
            }
        })();
        """.trimIndent()
    }

    fun parseExtractedResult(rawJsResult: String): ExtractedPhotoResult {
        return try {
            val trimmed = rawJsResult.trim()
            if (trimmed.isBlank() || trimmed == "null") {
                return ExtractedPhotoResult(found = false, reason = "empty")
            }
            val jsonText = AttendanceExtractor.unquoteEvaluateJavascriptResult(trimmed)
            if (jsonText.isBlank()) return ExtractedPhotoResult(found = false, reason = "empty")
            val obj = JSONObject(jsonText)
            val rawUrl = if (obj.has("url") && !obj.isNull("url")) obj.optString("url", "") else ""
            val rawDataUrl = if (obj.has("dataUrl") && !obj.isNull("dataUrl")) obj.optString("dataUrl", "") else ""
            validateExtractedFields(
                found = obj.optBoolean("found", false),
                rawUrl = rawUrl,
                rawDataUrl = rawDataUrl,
                score = obj.optInt("score", 0),
                reason = obj.optString("reason", "not_found")
            )
        } catch (_: Exception) {
            ExtractedPhotoResult(found = false, reason = "parse_error")
        }
    }

    internal fun validateExtractedFields(
        found: Boolean,
        rawUrl: String,
        rawDataUrl: String,
        score: Int,
        reason: String = "not_found"
    ): ExtractedPhotoResult {
        if (!found) {
            return ExtractedPhotoResult(found = false, score = score, reason = reason)
        }
        val safeUrl = rawUrl.trim().takeIf { isAllowedPhotoUrl(it) }.orEmpty()
        val safeDataUrl = rawDataUrl.trim().takeIf { StudentPhotoStore.stripDataUrlBase64(it) != null }.orEmpty()
        if (safeUrl.isBlank() && safeDataUrl.isBlank()) {
            return ExtractedPhotoResult(found = false, reason = "invalid_source")
        }
        return ExtractedPhotoResult(
            found = true,
            url = safeUrl,
            dataUrl = safeDataUrl,
            score = score,
            reason = "ok"
        )
    }

    fun isAllowedPhotoUrl(url: String): Boolean {
        val lower = url.trim().lowercase()
        return lower.startsWith("https://") || lower.startsWith("http://")
    }

    fun downloadImageWithCookies(url: String, cookieHeader: String?): ByteArray? {
        if (!isAllowedPhotoUrl(url)) return null
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 8000
                readTimeout = 10000
                setRequestProperty("Referer", ContineoSelectors.PORTAL_URL)
                if (!cookieHeader.isNullOrBlank()) {
                    setRequestProperty("Cookie", cookieHeader)
                }
            }
            if (conn.responseCode !in 200..299) return null
            val contentType = conn.contentType.orEmpty().lowercase()
            if (contentType.isNotBlank() && !contentType.startsWith("image/")) return null
            if (contentType.contains("svg")) return null

            conn.inputStream.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > StudentPhotoStore.MAX_IMAGE_BYTES) return null
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}
