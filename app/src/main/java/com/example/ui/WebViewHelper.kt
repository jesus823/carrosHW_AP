package com.example.ui

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Message
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Base64
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.MimeTypeMap
import android.webkit.PermissionRequest
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.example.R
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

private val IN_APP_HOST_SUFFIXES = listOf(
    "nachocarroshwbd.vercel.app",
    "vercel.app",
    "accounts.google.com",
    "accounts.youtube.com",
    "firebaseapp.com",
    "web.app",
    "auth0.com",
    "supabase.co",
    "github.com"
)

data class PendingBlobSave(
    val bytes: ByteArray,
    val fileName: String
)

data class StagedUploadItem(
    val uri: Uri,
    val displayName: String,
    val previewBitmap: ImageBitmap?
)

private class BlobDownloadBridge(
    private val onBlobReady: (bytes: ByteArray, mimeType: String, fileName: String) -> Unit
) {
    @JavascriptInterface
    fun onBlobData(dataUrl: String, mimeType: String, fileName: String) {
        val base64Part = dataUrl.substringAfter("base64,", missingDelimiterValue = "")
        if (base64Part.isNotEmpty()) {
            val decoded = runCatching { Base64.decode(base64Part, Base64.DEFAULT) }.getOrNull()
            if (decoded != null) {
                onBlobReady(decoded, mimeType, fileName)
            }
        }
    }
}

private const val TRUSTED_UPDATER_HOST = "nachocarroshwbd.vercel.app"

private class UpdaterMenuBridge(
    private val webView: WebView,
    private val onOpenUpdates: () -> Unit
) {
    private fun isTrustedPage(): Boolean {
        val currentUri = webView.url?.toUri()
        val scheme = currentUri?.scheme?.lowercase()
        val host = currentUri?.host?.lowercase()
        return scheme == "https" && host == TRUSTED_UPDATER_HOST
    }

    @JavascriptInterface
    fun openUpdates() {
        webView.post {
            if (isTrustedPage()) {
                onOpenUpdates()
            }
        }
    }
}

private fun injectHamburgerUpdateButton(webView: WebView?, buttonLabel: String) {
    if (webView == null) return
    val escapedLabel = buttonLabel
        .replace("\\", "\\\\")
        .replace("'", "\\'")
        .replace("\r", "")
        .replace("\n", "")
    val js = """
        (function() {
          var BTN_ID = 'nacho-android-update-btn';
          var VERSION_TEXT = '$escapedLabel';
          var KEYWORDS = ['fijar vista', 'cambiar fondo', 'enviar a drive', 'edici\u00f3n libre'];
          var BG_GRADIENT = [
            'radial-gradient(circle at 0% 0%, #8139DD 0%, transparent 62%)',
            'radial-gradient(circle at 0% 100%, #5948E6 0%, transparent 62%)',
            'radial-gradient(circle at 50% 0%, #C48A9E 0%, transparent 58%)',
            'radial-gradient(circle at 50% 100%, #76B8B8 0%, transparent 60%)',
            'radial-gradient(circle at 100% 0%, #B9CE2D 0%, transparent 62%)',
            'radial-gradient(circle at 100% 100%, #8FDA37 0%, transparent 62%)',
            'linear-gradient(120deg, #743BE0 0%, #9E7EB0 38%, #A8C078 72%, #9DD532 100%)'
          ].join(', ');

          function norm(s) {
            return (s || '').replace(/\s+/g, ' ').trim().toLowerCase();
          }

          function countMatches(text) {
            var count = 0;
            for (var i = 0; i < KEYWORDS.length; i++) {
              if (text.indexOf(KEYWORDS[i]) !== -1) count++;
            }
            return count;
          }

          function isCandidateItem(el) {
            if (!el || el.nodeType !== 1) return false;
            var tag = el.tagName;
            if (tag === 'SCRIPT' || tag === 'STYLE' || tag === 'BODY' || tag === 'HTML') return false;
            if (el.id === BTN_ID) return false;
            var text = norm(el.textContent);
            if (!text || text.length > 64) return false;
            return countMatches(text) === 1;
          }

          function findMenuContainer() {
            var selector = 'button, label, a, [role="button"], [role="menuitem"], div, span';
            var nodes = document.querySelectorAll(selector);
            var leafHits = [];
            for (var i = 0; i < nodes.length; i++) {
              var el = nodes[i];
              if (!isCandidateItem(el)) continue;
              var hasMatchingChild = false;
              var children = el.children;
              for (var c = 0; c < children.length; c++) {
                if (isCandidateItem(children[c])) {
                  hasMatchingChild = true;
                  break;
                }
              }
              if (!hasMatchingChild) {
                leafHits.push(el);
              }
            }
            if (leafHits.length < 2) return null;

            var best = null;
            var bestScore = Infinity;
            for (var a = 0; a < leafHits.length; a++) {
              var parent = leafHits[a].parentElement;
              var depth = 0;
              while (parent && parent !== document.body && parent !== document.documentElement && depth < 6) {
                var matches = countMatches(norm(parent.textContent));
                if (matches >= 2) {
                  var childCount = parent.children.length;
                  if (childCount >= 2 && childCount <= 16) {
                    var len = (parent.textContent || '').length;
                    var score = depth * 1000 + len;
                    if (score < bestScore) {
                      bestScore = score;
                      best = parent;
                    }
                  }
                  break;
                }
                parent = parent.parentElement;
                depth++;
              }
            }
            return best;
          }

          function styleCambiarFondoButton(container) {
            var items = container.querySelectorAll('button, label, a, [role="button"], [role="menuitem"]');
            var target = null;
            for (var i = 0; i < items.length; i++) {
              var candidate = items[i];
              if (candidate.id === BTN_ID) continue;
              var t = norm(candidate.textContent);
              if (t.indexOf('cambiar fondo') !== -1 || t.indexOf('cambiar imagen') !== -1) {
                target = candidate;
                break;
              }
            }
            if (!target) return;
            if (target.getAttribute('data-nacho-bg-styled') === 'true') return;
            target.setAttribute('data-nacho-bg-styled', 'true');

            target.style.setProperty('background', BG_GRADIENT, 'important');
            target.style.setProperty('background-color', '#7F61D5', 'important');
            target.style.setProperty('color', '#FFFFFF', 'important');
            target.style.setProperty('text-shadow', '0 1px 3px rgba(0, 0, 0, 0.5)', 'important');
            target.style.setProperty('border', '1px solid rgba(255, 255, 255, 0.25)', 'important');
            target.style.setProperty('box-shadow', '0 3px 10px rgba(89, 72, 230, 0.38)', 'important');
            target.style.setProperty('font-weight', '700', 'important');
          }

          function createUpdateButton(container) {
            var btn = document.createElement('button');
            btn.id = BTN_ID;
            btn.type = 'button';
            btn.setAttribute('data-nacho-updater', 'true');

            var siblingBtn = container.querySelector('button');
            var radius = '10px';
            var fontFamily = 'inherit';
            var fontSize = '14px';
            if (siblingBtn) {
              var cs = window.getComputedStyle(siblingBtn);
              if (cs.borderRadius) radius = cs.borderRadius;
              if (cs.fontFamily) fontFamily = cs.fontFamily;
              if (cs.fontSize) fontSize = cs.fontSize;
            }

            var containerCs = window.getComputedStyle(container);
            var hasFlexGap = (containerCs.display === 'flex' || containerCs.display === 'grid') &&
                             containerCs.rowGap && parseFloat(containerCs.rowGap) > 0;

            btn.style.cssText = [
              'width: 100%',
              'box-sizing: border-box',
              'min-height: 40px',
              hasFlexGap ? 'margin-top: 0px' : 'margin-top: 8px',
              'padding: 10px 12px',
              'border: 1px solid rgba(255, 255, 255, 0.16)',
              'border-radius: ' + radius,
              'cursor: pointer',
              'display: flex',
              'align-items: center',
              'justify-content: center',
              'gap: 7px',
              'font-family: ' + fontFamily,
              'font-size: 13px',
              'font-weight: 700',
              'line-height: 1.2',
              'color: #FFFFFF',
              'background: linear-gradient(135deg, #FF5722 0%, #D84315 100%)',
              'box-shadow: 0 4px 12px rgba(216, 67, 21, 0.35)'
            ].join(';');

            var svgNS = 'http://www.w3.org/2000/svg';
            var svg = document.createElementNS(svgNS, 'svg');
            svg.setAttribute('width', '17');
            svg.setAttribute('height', '17');
            svg.setAttribute('viewBox', '0 0 24 24');
            svg.setAttribute('fill', 'none');
            svg.setAttribute('stroke', 'currentColor');
            svg.setAttribute('stroke-width', '2.4');
            svg.setAttribute('stroke-linecap', 'round');
            svg.setAttribute('stroke-linejoin', 'round');
            svg.setAttribute('aria-hidden', 'true');

            var p1 = document.createElementNS(svgNS, 'path');
            p1.setAttribute('d', 'M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4');
            var p2 = document.createElementNS(svgNS, 'polyline');
            p2.setAttribute('points', '7 10 12 15 17 10');
            var p3 = document.createElementNS(svgNS, 'line');
            p3.setAttribute('x1', '12');
            p3.setAttribute('y1', '15');
            p3.setAttribute('x2', '12');
            p3.setAttribute('y2', '3');
            svg.appendChild(p1);
            svg.appendChild(p2);
            svg.appendChild(p3);

            var label = document.createElement('span');
            label.textContent = VERSION_TEXT;

            btn.appendChild(svg);
            btn.appendChild(label);

            btn.addEventListener('click', function(e) {
              e.preventDefault();
              e.stopPropagation();
              if (window.AndroidUpdaterBridge && typeof window.AndroidUpdaterBridge.openUpdates === 'function') {
                window.AndroidUpdaterBridge.openUpdates();
              }
            });

            return btn;
          }

          function stripAccents(s) {
            var base = norm(s);
            if (base.normalize) {
              return base.normalize('NFD').replace(/[\u0300-\u036f]/g, '');
            }
            return base
              .replace(/\u00e1/g, 'a')
              .replace(/\u00e9/g, 'e')
              .replace(/\u00ed/g, 'i')
              .replace(/\u00f3/g, 'o')
              .replace(/\u00fa/g, 'u');
          }

          function isElementVisible(el) {
            if (!el || el.nodeType !== 1) return false;
            var cs = window.getComputedStyle(el);
            if (cs.display === 'none' || cs.visibility === 'hidden') return false;
            if (parseFloat(cs.opacity || '1') <= 0.05) return false;
            var r = el.getBoundingClientRect();
            return r.width > 2 && r.height > 2;
          }

          function isModalOverlayOpen() {
            var vw = window.innerWidth || 360;
            var vh = window.innerHeight || 640;

            var dialogs = document.querySelectorAll('[role="dialog"], [aria-modal="true"]');
            for (var d = 0; d < dialogs.length; d++) {
              var dlg = dialogs[d];
              if (!isElementVisible(dlg)) continue;
              if (dlg.id === BTN_ID) continue;
              var dr = dlg.getBoundingClientRect();
              if (dr.width >= vw * 0.4 && dr.height >= vh * 0.25) {
                return true;
              }
            }

            var fixedEls = document.querySelectorAll('div, section, article, aside, main');
            for (var i = 0; i < fixedEls.length; i++) {
              var el = fixedEls[i];
              if (el === document.body || el === document.documentElement) continue;
              var cs = window.getComputedStyle(el);
              if (cs.position !== 'fixed') continue;
              if (cs.display === 'none' || cs.visibility === 'hidden') continue;
              if (cs.pointerEvents === 'none') continue;
              if (parseFloat(cs.opacity || '1') <= 0.05) continue;
              var z = parseInt(cs.zIndex, 10);
              if (isNaN(z) || z < 5) continue;
              var r = el.getBoundingClientRect();
              if (r.width >= vw * 0.45 && r.height >= vh * 0.35) {
                var txt = stripAccents(el.textContent);
                if (txt.indexOf('subir imagen') !== -1 && txt.indexOf('ir al final') !== -1) {
                  continue;
                }
                return true;
              }
            }
            return false;
          }

          function getCenterCategoryTabText() {
            var vw = window.innerWidth || 360;
            var nodes = document.querySelectorAll('button, div, span, a');
            var bestText = null;
            var bestScore = Infinity;
            for (var i = 0; i < nodes.length; i++) {
              var el = nodes[i];
              if (!isElementVisible(el)) continue;
              if (el.children.length > 2) continue;
              var r = el.getBoundingClientRect();
              if (r.top < 0 || r.top > 96 || r.height > 58 || r.width < 32 || r.width > vw * 0.45) continue;
              if (r.left < vw * 0.25 || r.right > vw * 0.78) continue;
              var t = stripAccents(el.textContent);
              if (!t || t.length > 32) continue;
              if (
                t === 'vista general' ||
                t === 'pagina principal' ||
                t === 'categorias' ||
                t === 'config' ||
                t.indexOf('coleccion') !== -1 ||
                t.indexOf('buscar') !== -1
              ) {
                continue;
              }
              var centerDist = Math.abs(((r.left + r.right) / 2) - (vw / 2));
              var score = centerDist + r.top * 2;
              if (score < bestScore) {
                bestScore = score;
                bestText = t;
              }
            }
            return bestText;
          }

          function isUrlOnMainPage() {
            var path = (window.location.pathname || '/').toLowerCase();
            var hash = (window.location.hash || '').toLowerCase();
            if (path !== '/' && path !== '/index.html') return false;
            if (hash && hash !== '#' && hash !== '#/' && hash !== '#principal' && hash !== '#home') {
              return false;
            }
            return true;
          }

          function findUploadButtons() {
            var candidates = document.querySelectorAll('button, a, label, [role="button"]');
            var hits = [];
            for (var i = 0; i < candidates.length; i++) {
              var el = candidates[i];
              if (el.id === BTN_ID) continue;
              var t = stripAccents(el.textContent);
              if (t === 'subir imagen' || (t.indexOf('subir imagen') !== -1 && t.length <= 24)) {
                hits.push(el);
              }
            }
            return hits;
          }

          function detectActiveVistaGeneralFromDom() {
            var btns = document.querySelectorAll('button, a, [role="button"]');
            var principalBtn = null;
            var vistaBtn = null;
            for (var i = 0; i < btns.length; i++) {
              var el = btns[i];
              if (!isElementVisible(el)) continue;
              var t = stripAccents(el.textContent);
              if (!principalBtn && t === 'pagina principal') principalBtn = el;
              if (!vistaBtn && t === 'vista general') vistaBtn = el;
            }
            if (!principalBtn || !vistaBtn) return false;
            var pClass = (principalBtn.className || '').toString().toLowerCase();
            var vClass = (vistaBtn.className || '').toString().toLowerCase();
            if (
              (vClass.indexOf('active') !== -1 || vClass.indexOf('selected') !== -1) &&
              pClass.indexOf('active') === -1 &&
              pClass.indexOf('selected') === -1
            ) {
              return true;
            }
            if (vistaBtn.getAttribute('aria-pressed') === 'true' || vistaBtn.getAttribute('aria-selected') === 'true') {
              return true;
            }
            var pBg = window.getComputedStyle(principalBtn).backgroundImage || '';
            var vBg = window.getComputedStyle(vistaBtn).backgroundImage || '';
            var pCol = window.getComputedStyle(principalBtn).backgroundColor || '';
            var vCol = window.getComputedStyle(vistaBtn).backgroundColor || '';
            function isTealLike(str) {
              var m = str.match(/rgba?\((\d+),\s*(\d+),\s*(\d+)/g);
              if (!m) return false;
              for (var k = 0; k < m.length; k++) {
                var nums = m[k].match(/\d+/g);
                if (!nums || nums.length < 3) continue;
                var r = parseInt(nums[0], 10);
                var g = parseInt(nums[1], 10);
                var b = parseInt(nums[2], 10);
                if (g - r > 35 && g >= 110) return true;
              }
              return false;
            }
            var pActive = isTealLike(pBg + ' ' + pCol);
            var vActive = isTealLike(vBg + ' ' + vCol);
            if (vActive && !pActive) return true;
            if (pActive && !vActive) return false;
            return null;
          }

          function updateUploadButtonVisibility() {
            var uploadButtons = findUploadButtons();
            if (uploadButtons.length === 0) return;

            var urlMain = isUrlOnMainPage();
            var centerText = getCenterCategoryTabText();
            var centerIsGeneral = (centerText === null || centerText === 'general');
            var modalOpen = isModalOverlayOpen();
            var domVistaActive = detectActiveVistaGeneralFromDom();

            if (domVistaActive === true) {
              window.__nachoViewMode = 'vista_general';
            } else if (domVistaActive === false && centerIsGeneral && !modalOpen && urlMain) {
              if (window.__nachoViewMode === 'vista_general') {
                window.__nachoViewMode = 'principal';
              }
            }

            if (centerText !== null && centerText !== 'general') {
              window.__nachoViewMode = 'category';
            } else if (centerText === 'general' && domVistaActive === false) {
              window.__nachoViewMode = 'principal';
            }

            var mode = window.__nachoViewMode || 'principal';
            var catOpen = window.__nachoCatMenuOpen === true;
            var shouldShow = urlMain && centerIsGeneral && !modalOpen && !catOpen && mode === 'principal';

            for (var i = 0; i < uploadButtons.length; i++) {
              var btn = uploadButtons[i];
              var isHidden = btn.getAttribute('data-nacho-upload-hidden') === 'true';
              if (shouldShow && isHidden) {
                btn.style.removeProperty('visibility');
                btn.style.removeProperty('pointer-events');
                btn.style.removeProperty('opacity');
                btn.removeAttribute('data-nacho-upload-hidden');
              } else if (!shouldShow && !isHidden) {
                btn.style.setProperty('visibility', 'hidden', 'important');
                btn.style.setProperty('pointer-events', 'none', 'important');
                btn.style.setProperty('opacity', '0', 'important');
                btn.setAttribute('data-nacho-upload-hidden', 'true');
              }
            }
          }

          function findVisibleButtonByText(exactText) {
            var btns = document.querySelectorAll('button, a, [role="button"]');
            for (var i = 0; i < btns.length; i++) {
              var el = btns[i];
              if (el.id === BTN_ID) continue;
              if (!isElementVisible(el)) continue;
              var t = stripAccents(el.textContent);
              if (t === exactText || (t.indexOf(exactText) !== -1 && t.length <= exactText.length + 10)) {
                return el;
              }
            }
            return null;
          }

          function findLowestCommonAncestor(a, b) {
            var cur = a;
            var depth = 0;
            while (cur && cur !== document.body && cur !== document.documentElement && depth < 8) {
              if (cur.contains(b)) return cur;
              cur = cur.parentElement;
              depth++;
            }
            return null;
          }

          function resetCategoryActionAlignment() {
            var marked = document.querySelectorAll('[data-nacho-cat-shifted="true"]');
            for (var i = 0; i < marked.length; i++) {
              var el = marked[i];
              el.style.removeProperty('margin-top');
              el.style.removeProperty('position');
              el.style.removeProperty('z-index');
              el.style.removeProperty('pointer-events');
              el.removeAttribute('data-nacho-cat-shifted');
              el.removeAttribute('data-nacho-shift-y');
            }
          }

          function alignCategoryActionButtons() {
            var aggBtn = findVisibleButtonByText('agregar existentes');
            var trasBtn = findVisibleButtonByText('trasladar');
            var irBtn = findVisibleButtonByText('ir al final');

            if (!aggBtn || !irBtn) {
              resetCategoryActionAlignment();
              return;
            }

            // Pick the tightest container holding Agregar existentes + Trasladar (without Ir al Final)
            var wrapper = aggBtn;
            if (trasBtn) {
              var lca = findLowestCommonAncestor(aggBtn, trasBtn);
              if (lca && !lca.contains(irBtn) && lca !== document.body && lca !== document.documentElement) {
                wrapper = lca;
              }
            }
            // If wrapper is only wrapping aggBtn closely inside a single-child row div, use parent safely
            if (wrapper === aggBtn && aggBtn.parentElement && aggBtn.parentElement.children.length === 1 && !aggBtn.parentElement.contains(irBtn)) {
              wrapper = aggBtn.parentElement;
            }

            // Make sure it sits cleanly inside the Ir al Final row without overlapping Ir al Final
            var irRect = irBtn.getBoundingClientRect();
            var aggRect = aggBtn.getBoundingClientRect();
            if (irRect.height <= 0 || aggRect.height <= 0) return;

            var irCenterY = irRect.top + (irRect.height / 2);
            var aggCenterY = aggRect.top + (aggRect.height / 2);
            var deltaY = Math.round(irCenterY - aggCenterY);

            // Prevent shifting upward further than needed or downward past original flow
            var prevShift = parseFloat(wrapper.getAttribute('data-nacho-shift-y') || '0');
            if (isNaN(prevShift)) prevShift = 0;

            var targetShift = prevShift + deltaY;
            if (targetShift < -140) targetShift = -140;
            if (targetShift > 0) targetShift = 0;

            if (Math.abs(targetShift - prevShift) > 2 || wrapper.getAttribute('data-nacho-cat-shifted') !== 'true') {
              wrapper.style.setProperty('position', 'relative', 'important');
              wrapper.style.setProperty('z-index', '5', 'important');
              wrapper.style.setProperty('pointer-events', 'auto', 'important');
              wrapper.style.setProperty('margin-top', targetShift + 'px', 'important');
              wrapper.setAttribute('data-nacho-cat-shifted', 'true');
              wrapper.setAttribute('data-nacho-shift-y', String(targetShift));
            }

            // Tighten vertical spacing between Agregar existentes and Trasladar slightly
            if (trasBtn && wrapper.contains(trasBtn)) {
              var newAggRect = aggBtn.getBoundingClientRect();
              var trasRect = trasBtn.getBoundingClientRect();
              var gap = trasRect.top - newAggRect.bottom;
              if (gap > 10 && trasBtn.getAttribute('data-nacho-cat-shifted') !== 'true') {
                var tightenTarget = trasBtn;
                if (trasBtn.parentElement && trasBtn.parentElement !== wrapper && trasBtn.parentElement.children.length === 1) {
                  tightenTarget = trasBtn.parentElement;
                }
                tightenTarget.style.setProperty('margin-top', '6px', 'important');
                tightenTarget.style.setProperty('position', 'relative', 'important');
                tightenTarget.style.setProperty('z-index', '5', 'important');
                tightenTarget.setAttribute('data-nacho-cat-shifted', 'true');
              }
            }
          }

          function handleGlobalNavigationClick(e) {
            var target = e.target;
            if (!target || target.nodeType !== 1) return;
            var clickable = target.closest ? target.closest('button, a, label, li, [role="button"], [role="menuitem"], [role="option"]') : target;
            var el = clickable || target;
            if (el.id === BTN_ID) return;
            var t = stripAccents(el.textContent);
            if (!t) {
              window.__nachoCatMenuOpen = false;
              return;
            }

            if (t === 'vista general' || (t.indexOf('vista general') !== -1 && t.length <= 24)) {
              window.__nachoViewMode = 'vista_general';
              window.__nachoCatMenuOpen = false;
            } else if (t === 'pagina principal' || (t.indexOf('pagina principal') !== -1 && t.length <= 26)) {
              window.__nachoViewMode = 'principal';
              window.__nachoCatMenuOpen = false;
            } else if (t === 'categorias' || (t.indexOf('categorias') !== -1 && t.length <= 20)) {
              window.__nachoCatMenuOpen = !window.__nachoCatMenuOpen;
            } else if (window.__nachoCatMenuOpen === true) {
              if (t === 'general') {
                window.__nachoViewMode = 'principal';
              } else if (t !== 'config' && t.length <= 36) {
                window.__nachoViewMode = 'category';
              }
              window.__nachoCatMenuOpen = false;
            }
          }

          function ensureMenuEnhancements() {
            updateUploadButtonVisibility();
            alignCategoryActionButtons();

            var existing = document.getElementById(BTN_ID);
            var container = findMenuContainer();
            if (window.__nachoApplyEleganceTheme) {
              window.__nachoApplyEleganceTheme(container);
            }
            if (!container) return;

            styleCambiarFondoButton(container);

            if (existing && existing.parentElement === container) {
              var span = existing.querySelector('span');
              if (span && span.textContent !== VERSION_TEXT) {
                span.textContent = VERSION_TEXT;
              }
              return;
            }
            if (existing && existing.parentElement) {
              existing.parentElement.removeChild(existing);
            }
            container.appendChild(createUpdateButton(container));
          }

          if (window.__nachoUpdaterMenuInstalled) {
            ensureMenuEnhancements();
            return;
          }
          window.__nachoUpdaterMenuInstalled = true;
          window.__nachoViewMode = 'principal';
          window.__nachoCatMenuOpen = false;

          var timer = null;
          function scheduleCheck(delay) {
            if (timer) clearTimeout(timer);
            timer = setTimeout(function() {
              timer = null;
              ensureMenuEnhancements();
            }, delay || 60);
          }

          ensureMenuEnhancements();
          document.addEventListener('click', function(e) {
            handleGlobalNavigationClick(e);
            updateUploadButtonVisibility();
            scheduleCheck(90);
          }, true);
          window.addEventListener('popstate', function() { scheduleCheck(60); });
          window.addEventListener('hashchange', function() { scheduleCheck(60); });
          if (window.history && !window.__nachoHistoryHooked) {
            window.__nachoHistoryHooked = true;
            var origPush = window.history.pushState;
            if (typeof origPush === 'function') {
              window.history.pushState = function() {
                var res = origPush.apply(this, arguments);
                scheduleCheck(60);
                return res;
              };
            }
            var origReplace = window.history.replaceState;
            if (typeof origReplace === 'function') {
              window.history.replaceState = function() {
                var res = origReplace.apply(this, arguments);
                scheduleCheck(60);
                return res;
              };
            }
          }
          if (typeof MutationObserver !== 'undefined' && document.body) {
            var obs = new MutationObserver(function() { scheduleCheck(80); });
            obs.observe(document.body, {
              childList: true,
              subtree: true,
              attributes: true,
              attributeFilter: ['style', 'class', 'hidden', 'aria-pressed', 'aria-selected', 'aria-modal']
            });
          }
        })();
    """.trimIndent()
    if (WebEleganceTheme.ENABLED) {
        webView.evaluateJavascript(WebEleganceTheme.buildJsInjector(), null)
    }
    webView.evaluateJavascript(js, null)
}

@SuppressLint("SetJavaScriptEnabled")
fun createConfiguredWebView(
    context: Context,
    onProgress: (Int, Boolean) -> Unit,
    onStarted: (String?, Boolean) -> Unit,
    onFinished: (String?, Boolean) -> Unit,
    onMainError: (String, String) -> Unit,
    onExternalUrl: (Uri) -> Unit,
    onShowFileChooser: (ValueCallback<Array<Uri>>, WebChromeClient.FileChooserParams?) -> Boolean,
    onJsDialog: (JsDialogState) -> Unit,
    onCreatePopup: (Message?) -> Boolean,
    onDownload: (url: String, userAgent: String, contentDisposition: String, mimeType: String) -> Unit,
    onBlobExportReady: (bytes: ByteArray, mimeType: String, fileName: String) -> Unit,
    onWebPermissionRequest: (PermissionRequest) -> Unit,
    onWebPermissionRequestCanceled: (PermissionRequest?) -> Unit = {},
    updateMenuLabel: String = "",
    onOpenUpdates: () -> Unit = {}
): WebView {
    val webView = WebView(context)
    webView.layoutParams = ViewGroup.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT
    )
    webView.setBackgroundColor(android.graphics.Color.parseColor("#141C29"))
    webView.isVerticalScrollBarEnabled = true
    webView.isHorizontalScrollBarEnabled = false

    val cookieManager = CookieManager.getInstance()
    cookieManager.setAcceptCookie(true)
    cookieManager.setAcceptThirdPartyCookies(webView, true)

    webView.settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        databaseEnabled = true
        allowContentAccess = true
        allowFileAccess = false
        useWideViewPort = true
        loadWithOverviewMode = true
        setSupportZoom(true)
        builtInZoomControls = true
        displayZoomControls = false
        setSupportMultipleWindows(true)
        javaScriptCanOpenWindowsAutomatically = true
        mediaPlaybackRequiresUserGesture = false
        cacheMode = WebSettings.LOAD_DEFAULT
        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        userAgentString = userAgentString
            .replace("; wv)", ")")
            .replace("; wv", "")
    }

    webView.addJavascriptInterface(
        BlobDownloadBridge(onBlobExportReady),
        "AndroidBlobBridge"
    )
    webView.addJavascriptInterface(
        UpdaterMenuBridge(webView, onOpenUpdates),
        "AndroidUpdaterBridge"
    )

    webView.webViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(
            view: WebView?,
            request: WebResourceRequest?
        ): Boolean {
            val uri = request?.url ?: return false
            return if (shouldKeepInApp(uri)) {
                false
            } else {
                onExternalUrl(uri)
                true
            }
        }

        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
            onStarted(url, view?.canGoBack() == true)
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            onFinished(url, view?.canGoBack() == true)
            val parsed = url?.toUri()
            if (
                updateMenuLabel.isNotBlank() &&
                parsed?.scheme?.lowercase() == "https" &&
                parsed.host?.lowercase() == TRUSTED_UPDATER_HOST
            ) {
                injectHamburgerUpdateButton(view, updateMenuLabel)
            }
        }

        override fun onReceivedError(
            view: WebView?,
            request: WebResourceRequest?,
            error: WebResourceError?
        ) {
            if (request?.isForMainFrame == true) {
                val failingUrl = request.url?.toString() ?: APP_HOME_URL
                val description = error?.description?.toString().orEmpty()
                onMainError(description, failingUrl)
            }
        }
    }

    webView.webChromeClient = object : WebChromeClient() {
        override fun onProgressChanged(view: WebView?, newProgress: Int) {
            onProgress(newProgress, view?.canGoBack() == true)
        }

        override fun onShowFileChooser(
            webView: WebView?,
            filePathCallback: ValueCallback<Array<Uri>>?,
            fileChooserParams: FileChooserParams?
        ): Boolean {
            if (filePathCallback == null) return false
            return onShowFileChooser(filePathCallback, fileChooserParams)
        }

        override fun onJsAlert(
            view: WebView?,
            url: String?,
            message: String?,
            result: JsResult?
        ): Boolean {
            if (result == null) return false
            onJsDialog(JsDialogState.Alert(message.orEmpty(), result))
            return true
        }

        override fun onJsConfirm(
            view: WebView?,
            url: String?,
            message: String?,
            result: JsResult?
        ): Boolean {
            if (result == null) return false
            onJsDialog(JsDialogState.Confirm(message.orEmpty(), result))
            return true
        }

        override fun onJsPrompt(
            view: WebView?,
            url: String?,
            message: String?,
            defaultValue: String?,
            result: JsPromptResult?
        ): Boolean {
            if (result == null) return false
            onJsDialog(
                JsDialogState.Prompt(
                    message = message.orEmpty(),
                    defaultValue = defaultValue.orEmpty(),
                    result = result
                )
            )
            return true
        }

        override fun onCreateWindow(
            view: WebView?,
            isDialog: Boolean,
            isUserGesture: Boolean,
            resultMsg: Message?
        ): Boolean {
            return onCreatePopup(resultMsg)
        }

        override fun onPermissionRequest(request: PermissionRequest?) {
            if (request == null) return
            onWebPermissionRequest(request)
        }

        override fun onPermissionRequestCanceled(request: PermissionRequest?) {
            onWebPermissionRequestCanceled(request)
        }

        override fun getDefaultVideoPoster(): Bitmap {
            return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        }
    }

    webView.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
        onDownload(url, userAgent, contentDisposition, mimeType)
    }

    return webView
}

@SuppressLint("SetJavaScriptEnabled")
fun createPopupWebView(
    context: Context,
    onClose: () -> Unit,
    onExternalUrl: (Uri) -> Unit
): WebView {
    val popup = WebView(context)
    popup.layoutParams = ViewGroup.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT
    )
    val cookieManager = CookieManager.getInstance()
    cookieManager.setAcceptCookie(true)
    cookieManager.setAcceptThirdPartyCookies(popup, true)

    popup.settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        databaseEnabled = true
        userAgentString = userAgentString
            .replace("; wv)", ")")
            .replace("; wv", "")
    }
    popup.webViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(
            view: WebView?,
            request: WebResourceRequest?
        ): Boolean {
            val uri = request?.url ?: return false
            return if (shouldKeepInApp(uri)) {
                false
            } else {
                onExternalUrl(uri)
                true
            }
        }
    }
    popup.webChromeClient = object : WebChromeClient() {
        override fun onCloseWindow(window: WebView?) {
            onClose()
        }
    }
    return popup
}

fun shouldKeepInApp(uri: Uri): Boolean {
    val scheme = uri.scheme?.lowercase() ?: return false
    if (scheme != "https" && scheme != "http") return false
    val host = uri.host?.lowercase() ?: return false
    return IN_APP_HOST_SUFFIXES.any { suffix ->
        host == suffix || host.endsWith(".$suffix")
    }
}

fun openExternalUri(
    context: Context,
    uri: Uri,
    onError: () -> Unit
) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        onError()
    }
}

fun extractMimeTypes(acceptTypes: Array<String>?): Array<String> {
    if (acceptTypes.isNullOrEmpty()) return arrayOf("*/*")
    val parsed = acceptTypes
        .flatMap { it.split(",") }
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .map { token ->
            if (token.startsWith(".")) {
                MimeTypeMap.getSingleton()
                    .getMimeTypeFromExtension(token.removePrefix("."))
                    ?: "*/*"
            } else {
                token
            }
        }
        .distinct()
    return if (parsed.isEmpty()) arrayOf("*/*") else parsed.toTypedArray()
}

fun isImageOnlyAccept(acceptTypes: Array<String>?): Boolean {
    val mimeTypes = extractMimeTypes(acceptTypes)
    return mimeTypes.isNotEmpty() && mimeTypes.all { it.lowercase().startsWith("image/") }
}

fun createGalleryPickIntent(isMultiple: Boolean, chooserTitle: String): Intent {
    val pickIntent = Intent(Intent.ACTION_PICK).apply {
        setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (isMultiple) {
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        }
    }
    return Intent.createChooser(pickIntent, chooserTitle)
}

fun extractUrisFromIntent(data: Intent?): List<Uri> {
    if (data == null) return emptyList()
    val result = mutableListOf<Uri>()
    val clipData = data.clipData
    if (clipData != null && clipData.itemCount > 0) {
        for (i in 0 until clipData.itemCount) {
            clipData.getItemAt(i)?.uri?.let { result.add(it) }
        }
    }
    if (result.isEmpty()) {
        data.data?.let { result.add(it) }
    }
    return result
}

private fun resolveDisplayName(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    cursor.getString(idx)?.takeIf { it.isNotBlank() }
                } else {
                    null
                }
            } else {
                null
            }
        }
    }.getOrNull()
}

private fun resolveDisplayNameExtension(context: Context, uri: Uri): String? {
    val name = resolveDisplayName(context, uri) ?: return null
    val dot = name.lastIndexOf('.')
    if (dot in 1 until name.length - 1) {
        return name.substring(dot + 1)
            .lowercase()
            .filter { it.isLetterOrDigit() }
            .takeIf { it.isNotBlank() }
    }
    return null
}

private fun decodePreviewImageBitmap(context: Context, uri: Uri, maxSidePx: Int = 720): ImageBitmap? {
    return runCatching {
        val resolver = context.contentResolver
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val rawW = boundsOpts.outWidth
        val rawH = boundsOpts.outHeight
        if (rawW <= 0 || rawH <= 0) return@runCatching null

        var sampleSize = 1
        while (max(rawW / sampleSize, rawH / sampleSize) > maxSidePx) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)?.asImageBitmap()
        }
    }.getOrNull()
}

fun stageWebViewUploadPreviews(context: Context, uris: List<Uri>): List<StagedUploadItem> {
    if (uris.isEmpty()) return emptyList()
    val prepared = prepareWebViewUploadUris(context, uris)
    return prepared.mapIndexed { index, stagedUri ->
        val sourceUri = uris.getOrNull(index) ?: stagedUri
        val name = resolveDisplayName(context, sourceUri)
            ?: stagedUri.lastPathSegment?.substringAfterLast('/')
            ?: "imagen_${index + 1}"
        val preview = decodePreviewImageBitmap(context, stagedUri)
        StagedUploadItem(
            uri = stagedUri,
            displayName = name,
            previewBitmap = preview
        )
    }
}

fun prepareWebViewUploadUris(context: Context, uris: List<Uri>): Array<Uri> {
    if (uris.isEmpty()) return emptyArray()
    val uploadsDir = File(context.cacheDir, "uploads").apply { mkdirs() }
    val cutoffMillis = System.currentTimeMillis() - 60 * 60 * 1000L
    uploadsDir.listFiles()?.forEach { existing ->
        if (existing.lastModified() < cutoffMillis) {
            existing.delete()
        }
    }

    val authority = "${context.packageName}.fileprovider"
    val resolver = context.contentResolver
    val stamp = System.currentTimeMillis()

    return uris.mapIndexed { index, uri ->
        val mimeType = resolver.getType(uri)?.lowercase().orEmpty()
        val isHeic = mimeType == "image/heic" || mimeType == "image/heif"

        val stagedFile = runCatching {
            if (isHeic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val targetFile = File(uploadsDir, "upload_${stamp}_$index.jpg")
                val source = ImageDecoder.createSource(resolver, uri)
                val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    val maxDim = max(info.size.width, info.size.height)
                    if (maxDim > 2048) {
                        val sample = max(1, maxDim / 1600)
                        decoder.setTargetSampleSize(sample)
                    }
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
                FileOutputStream(targetFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                }
                bitmap.recycle()
                targetFile
            } else {
                val extension = resolveDisplayNameExtension(context, uri)
                    ?: MimeTypeMap.getSingleton()
                        .getExtensionFromMimeType(mimeType)
                        ?.takeIf { it.isNotBlank() }
                    ?: if (mimeType.startsWith("image/") || mimeType.isEmpty()) "jpg" else "bin"
                val targetFile = File(uploadsDir, "upload_${stamp}_$index.$extension")
                resolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(targetFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: return@runCatching null
                if (targetFile.length() > 0L) targetFile else {
                    targetFile.delete()
                    null
                }
            }
        }.getOrNull()

        if (stagedFile != null) {
            runCatching { FileProvider.getUriForFile(context, authority, stagedFile) }
                .getOrDefault(uri)
        } else {
            uri
        }
    }.toTypedArray()
}

fun handleWebViewDownload(
    context: Context,
    webView: WebView?,
    url: String,
    userAgent: String,
    contentDisposition: String,
    mimeType: String,
    onMessage: (String) -> Unit
) {
    if (url.startsWith("blob:") || url.startsWith("data:")) {
        val guessedName = URLUtil.guessFileName(url, contentDisposition, mimeType)
            .ifBlank { "nacho_carros_export" }
        val escapedUrl = url.replace("'", "\\'")
        val escapedMime = mimeType.replace("'", "\\'")
        val escapedName = guessedName.replace("'", "\\'")
        val js = """
            (function() {
                fetch('$escapedUrl')
                    .then(function(res) { return res.blob(); })
                    .then(function(blob) {
                        var reader = new FileReader();
                        reader.onloadend = function() {
                            if (window.AndroidBlobBridge && reader.result) {
                                window.AndroidBlobBridge.onBlobData(reader.result, '$escapedMime', '$escapedName');
                            }
                        };
                        reader.readAsDataURL(blob);
                    })
                    .catch(function() {});
            })();
        """.trimIndent()
        webView?.evaluateJavascript(js, null)
        return
    }

    runCatching {
        val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
        val request = DownloadManager.Request(url.toUri()).apply {
            setMimeType(mimeType)
            addRequestHeader("User-Agent", userAgent)
            CookieManager.getInstance().getCookie(url)?.let { cookie ->
                addRequestHeader("Cookie", cookie)
            }
            setTitle(fileName)
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
        }
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        manager.enqueue(request)
        onMessage(context.getString(R.string.download_started))
    }.onFailure {
        onMessage(context.getString(R.string.download_failed))
    }
}
