package com.example.ui

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Message
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Base64
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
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
import android.webkit.WebResourceResponse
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

    @JavascriptInterface
    fun hideKeyboard() {
        webView.post {
            if (isTrustedPage()) {
                try {
                    val imm = webView.context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                    imm?.hideSoftInputFromWindow(webView.windowToken, 0)
                    webView.clearFocus()
                } catch (_: Exception) {
                }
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
              'height: 32px',
              'min-height: 32px',
              hasFlexGap ? 'margin-top: 0px' : 'margin-top: 7px',
              'padding: 0 10px',
              'border: 1px solid rgba(255, 255, 255, 0.16)',
              'border-radius: ' + radius,
              'cursor: pointer',
              'display: flex',
              'align-items: center',
              'justify-content: center',
              'gap: 6px',
              'font-family: ' + fontFamily,
              'font-size: 12px',
              'font-weight: 700',
              'line-height: 1',
              'white-space: nowrap',
              'color: #FFFFFF',
              'background: linear-gradient(135deg, #FF5722 0%, #D84315 100%)',
              'box-shadow: 0 4px 12px rgba(216, 67, 21, 0.35)'
            ].join(';');

            var svgNS = 'http://www.w3.org/2000/svg';
            var svg = document.createElementNS(svgNS, 'svg');
            svg.setAttribute('width', '15');
            svg.setAttribute('height', '15');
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

          var LAYOUT_STYLE_ID = 'nacho-layout-rules-v3';

          function ensureLayoutStylesheet() {
            var oldLayout = document.getElementById('nacho-layout-rules-v2');
            if (oldLayout && oldLayout.parentElement) {
              oldLayout.parentElement.removeChild(oldLayout);
            }
            if (document.getElementById(LAYOUT_STYLE_ID)) return;
            var st = document.createElement('style');
            st.id = LAYOUT_STYLE_ID;
            st.textContent = [
              /* Hide search bar and camera button inside category views (kept in principal, search results, and Agregar existentes) */
              'body.nacho-hide-search-in-cat #zonaBuscar,',
              'body.nacho-hide-search-in-cat #zonaLens {',
              '  display: none !important;',
              '}',
              /* Category view: place Agregar existentes in row 1 col 2 (exact height 31px) and Trasladar in row 2 col 2 */
              '#zonaAgregar.nacho-cat-layout {',
              '  grid-template-columns: auto minmax(0, 1fr) auto !important;',
              '  gap: 6px !important;',
              '  align-items: center !important;',
              '}',
              '#zonaAgregar.nacho-cat-layout > .btn-success {',
              '  display: none !important;',
              '}',
              '#zonaAgregar.nacho-cat-layout #btnAbajo {',
              '  grid-column: 1 !important;',
              '  grid-row: 1 !important;',
              '  justify-self: start !important;',
              '  margin: 0 !important;',
              '}',
              '#zonaAgregar.nacho-cat-layout #btnAgregarExistentes:not(.d-none) {',
              '  grid-column: 2 !important;',
              '  grid-row: 1 !important;',
              '  justify-self: center !important;',
              '  align-self: center !important;',
              '  margin: 0 !important;',
              '  height: 31px !important;',
              '  min-height: 30px !important;',
              '  padding: 0 9px !important;',
              '  line-height: 1 !important;',
              '  font-size: 11px !important;',
              '  white-space: nowrap !important;',
              '  display: inline-flex !important;',
              '  align-items: center !important;',
              '  justify-content: center !important;',
              '}',
              '#zonaAgregar.nacho-cat-layout #contadorCA {',
              '  grid-column: 3 !important;',
              '  grid-row: 1 !important;',
              '  justify-self: end !important;',
              '  margin: 0 !important;',
              '}',
              '#zonaAgregar.nacho-cat-layout #btnMoverCategoria:not(.d-none) {',
              '  grid-column: 2 !important;',
              '  grid-row: 2 !important;',
              '  justify-self: center !important;',
              '  align-self: center !important;',
              '  margin: 2px 0 0 0 !important;',
              '  height: 31px !important;',
              '  width: auto !important;',
              '  min-width: 110px !important;',
              '  padding: 0 10px !important;',
              '  line-height: 1 !important;',
              '  display: inline-flex !important;',
              '  align-items: center !important;',
              '  justify-content: center !important;',
              '  white-space: nowrap !important;',
              '}',
              /* Never let Ir al Final wrap or clip in any view */
              '#btnAbajo {',
              '  white-space: nowrap !important;',
              '  width: auto !important;',
              '  min-width: max-content !important;',
              '  display: inline-flex !important;',
              '  align-items: center !important;',
              '  justify-content: center !important;',
              '  gap: 4px !important;',
              '  overflow: visible !important;',
              '}',
              '#btnAbajo:not(.btn-posicion-cabecera) {',
              '  height: 31px !important;',
              '  padding: 0 8px !important;',
              '  font-size: 11.5px !important;',
              '  line-height: 1 !important;',
              '}',
              /* Preserve exact v1.8 height of Subir imagen */
              '#zonaAgregar > .btn-success {',
              '  height: 31px !important;',
              '  padding: 0 12px !important;',
              '  line-height: 1 !important;',
              '  white-space: nowrap !important;',
              '}'
            ].join('\n');
            (document.head || document.documentElement).appendChild(st);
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
            if (document.querySelector('.modal.show')) return true;
            var dialogs = document.querySelectorAll('[role="dialog"], [aria-modal="true"]');
            if (!dialogs.length) return false;
            var vw = window.innerWidth || 360;
            var vh = window.innerHeight || 640;
            for (var d = 0; d < dialogs.length; d++) {
              var dlg = dialogs[d];
              if (dlg.id === BTN_ID || !dlg || dlg.nodeType !== 1) continue;
              var cs = window.getComputedStyle(dlg);
              if (cs.display === 'none' || cs.visibility === 'hidden' || parseFloat(cs.opacity || '1') <= 0.05) continue;
              var dr = dlg.getBoundingClientRect();
              if (dr.width >= vw * 0.4 && dr.height >= vh * 0.25) return true;
            }
            return false;
          }

          function syncLayoutAndVisibility() {
            ensureLayoutStylesheet();

            var caContainer = document.getElementById('ca-container');
            var zonaAgregar = document.getElementById('zonaAgregar');
            var zonaAgregarAbajo = document.getElementById('zonaAgregarAbajo');
            var btnAbajo = document.getElementById('btnAbajo');
            var btnAgg = document.getElementById('btnAgregarExistentes');
            var btnMover = document.getElementById('btnMoverCategoria');
            var btnPrincipal = document.getElementById('btnPaginaPrincipal');
            var btnVistaGen = document.getElementById('btnVistaGeneral');
            var contenedorAtras = document.getElementById('contenedorBotonAtras');
            var resultado = document.getElementById('resultadoBusqueda');

            /* 1. Clear any legacy shifted inline styles from older injected scripts (once) */
            if (!window.__nachoLegacyCleared) {
              window.__nachoLegacyCleared = true;
              var oldShifted = document.querySelectorAll('[data-nacho-cat-shifted="true"]');
              for (var s = 0; s < oldShifted.length; s++) {
                var se = oldShifted[s];
                se.style.removeProperty('margin-top');
                se.style.removeProperty('position');
                se.style.removeProperty('z-index');
                se.style.removeProperty('pointer-events');
                se.removeAttribute('data-nacho-cat-shifted');
                se.removeAttribute('data-nacho-shift-y');
              }
            }

            var isVistaGeneral = !!(caContainer && caContainer.classList.contains('vista-general'));
            var isSelectionMode = !!document.querySelector('.ca-card-seleccion, #btnCancelarSeleccion');
            var isZonaAgregarHidden = !zonaAgregar || zonaAgregar.classList.contains('d-none');
            var hasCategoryButtons = !!((btnAgg && !btnAgg.classList.contains('d-none')) || (btnMover && !btnMover.classList.contains('d-none')));
            var isCategoryClass = !!(caContainer && caContainer.classList.contains('vista-categoria'));
            var isCategoryMode = !isVistaGeneral && !isSelectionMode && !isZonaAgregarHidden && (isCategoryClass || hasCategoryButtons);
            var isAtrasVisible = !!(contenedorAtras && window.getComputedStyle(contenedorAtras).display !== 'none');
            var resText = resultado ? stripAccents(resultado.textContent) : '';
            var isGeneralText = (!resText || resText === 'general');
            var isCatMenuOpen = !!document.querySelector('.menu-categorias-panel.show');
            var isModalOpen = isModalOverlayOpen();
            var isVistaGenActiveBtn = !!(btnVistaGen && btnVistaGen.classList.contains('vista-activa'));
            var isPrincipalActiveBtn = !!(btnPrincipal && btnPrincipal.classList.contains('vista-activa'));

            /* 2. CRITICAL FIX: when switching Vista general -> Category (or back to Principal),
                  the site forgets to move #btnAbajo back from #contenedorCabecera into #zonaAgregar! */
            if (!isVistaGeneral && !isSelectionMode && zonaAgregar && !isZonaAgregarHidden && btnAbajo) {
              if (btnAbajo.parentElement !== zonaAgregar) {
                btnAbajo.classList.remove('btn-posicion-cabecera');
                btnAbajo.classList.remove('d-none');
                zonaAgregar.prepend(btnAbajo);
              } else if (btnAbajo.classList.contains('btn-posicion-cabecera')) {
                btnAbajo.classList.remove('btn-posicion-cabecera');
              }
            }

            /* 3. Clean CSS Grid placement in category views (no negative margins, exact 31px heights) */
            if (zonaAgregar) {
              var shouldUseCatLayout = isCategoryMode;
              if (shouldUseCatLayout && !zonaAgregar.classList.contains('nacho-cat-layout')) {
                zonaAgregar.classList.add('nacho-cat-layout');
              } else if (!shouldUseCatLayout && zonaAgregar.classList.contains('nacho-cat-layout')) {
                zonaAgregar.classList.remove('nacho-cat-layout');
              }
            }

            /* 3b. Mark body when viewing a category (hide search/camera) and Películas theme */
            if (document.body && document.body.classList) {
              if (isCategoryMode && !document.body.classList.contains('nacho-hide-search-in-cat')) {
                document.body.classList.add('nacho-hide-search-in-cat');
              } else if (!isCategoryMode && document.body.classList.contains('nacho-hide-search-in-cat')) {
                document.body.classList.remove('nacho-hide-search-in-cat');
              }
              var isPeliculas = isCategoryMode && resText.indexOf('peliculas') !== -1;
              if (isPeliculas && !document.body.classList.contains('nacho-cat-peliculas')) {
                document.body.classList.add('nacho-cat-peliculas');
              } else if (!isPeliculas && document.body.classList.contains('nacho-cat-peliculas')) {
                document.body.classList.remove('nacho-cat-peliculas');
              }
            }

            /* 3c. Mark ONLY the outer Películas item inside the Categorias dropdown (avoid double border on inner button) */
            var listaCats = document.getElementById('listaCategoriasDinamicas');
            if (listaCats) {
              var curCatCount = listaCats.childElementCount || 0;
              var needCatTag = isCatMenuOpen || !window.__nachoCatPeliculasTagged || window.__nachoLastCatCount !== curCatCount;
              if (needCatTag) {
                window.__nachoCatPeliculasTagged = true;
                window.__nachoLastCatCount = curCatCount;
                var strayCatBtns = listaCats.querySelectorAll('button.nacho-cat-btn-peliculas');
                for (var sc = 0; sc < strayCatBtns.length; sc++) {
                  strayCatBtns[sc].classList.remove('nacho-cat-btn-peliculas');
                }
                var catItems = listaCats.querySelectorAll('.dropdown-item-cat');
                for (var c = 0; c < catItems.length; c++) {
                  var cb = catItems[c];
                  if (!cb || cb.classList.contains('item-todos') || cb.classList.contains('item-editar-categoria')) continue;
                  var ct = stripAccents(cb.textContent);
                  var isPelBtn = ct.indexOf('peliculas') !== -1;
                  if (isPelBtn && !cb.classList.contains('nacho-cat-btn-peliculas')) {
                    cb.classList.add('nacho-cat-btn-peliculas');
                  } else if (!isPelBtn && cb.classList.contains('nacho-cat-btn-peliculas')) {
                    cb.classList.remove('nacho-cat-btn-peliculas');
                  }
                }
              }
            }

            /* 4. Show "Subir imagen" ONLY on the main page (Página principal + General) */
            var isPrincipalStable = !isVistaGeneral &&
                                    !isVistaGenActiveBtn &&
                                    !isSelectionMode &&
                                    !isZonaAgregarHidden &&
                                    !isCategoryMode &&
                                    !isAtrasVisible &&
                                    isGeneralText &&
                                    (isPrincipalActiveBtn || (!isCategoryClass && !isVistaGenActiveBtn));
            var isPrincipalMode = isPrincipalStable && !isModalOpen && !isCatMenuOpen;

            if (document.body && document.body.classList) {
              var wasPrincipalView = document.body.classList.contains('nacho-principal-view');
              var barraVistasEl = document.querySelector('.barra-vistas');
              var contadorGen = document.getElementById('contadorCAGeneral');
              var contadorMain = document.getElementById('contadorCA');
              if (isPrincipalStable && barraVistasEl && !contadorGen) {
                contadorGen = document.createElement('div');
                contadorGen.id = 'contadorCAGeneral';
                contadorGen.className = 'badge bg-dark';
                if (contadorMain) contadorGen.innerHTML = contadorMain.innerHTML;
                barraVistasEl.appendChild(contadorGen);
              } else if (isPrincipalStable && contadorGen && contadorMain && (!contadorGen.textContent || contadorGen.textContent.trim() === '0')) {
                contadorGen.innerHTML = contadorMain.innerHTML;
              }
              if (isPrincipalStable && !wasPrincipalView) {
                document.body.classList.add('nacho-principal-view');
                if (typeof window.ajustarAlturaBarraVistas === 'function') {
                  try { window.ajustarAlturaBarraVistas(); } catch (_bhErr) {}
                }
              } else if (!isPrincipalStable && wasPrincipalView) {
                document.body.classList.remove('nacho-principal-view');
                if (typeof window.ajustarAlturaBarraVistas === 'function') {
                  try { window.ajustarAlturaBarraVistas(); } catch (_bhErr2) {}
                }
              }
            }

            var topUploadBtns = zonaAgregar ? zonaAgregar.querySelectorAll('.btn-success') : [];
            for (var i = 0; i < topUploadBtns.length; i++) {
              var btn = topUploadBtns[i];
              if (btn.id === BTN_ID) continue;
              var t = stripAccents(btn.textContent);
              if (t.indexOf('subir imagen') === -1) continue;
              var isHidden = btn.getAttribute('data-nacho-upload-hidden') === 'true';
              if (isPrincipalMode) {
                if (isHidden) {
                  btn.style.removeProperty('visibility');
                  btn.style.removeProperty('pointer-events');
                  btn.style.removeProperty('opacity');
                  btn.removeAttribute('data-nacho-upload-hidden');
                }
              } else if (!isCategoryMode) {
                if (!isHidden) {
                  btn.style.setProperty('visibility', 'hidden', 'important');
                  btn.style.setProperty('pointer-events', 'none', 'important');
                  btn.style.setProperty('opacity', '0', 'important');
                  btn.setAttribute('data-nacho-upload-hidden', 'true');
                }
              } else if (isHidden) {
                btn.style.removeProperty('visibility');
                btn.style.removeProperty('pointer-events');
                btn.style.removeProperty('opacity');
                btn.removeAttribute('data-nacho-upload-hidden');
              }
            }

            if (zonaAgregarAbajo) {
              var bottomHidden = zonaAgregarAbajo.getAttribute('data-nacho-upload-hidden') === 'true';
              if (!isPrincipalMode && !bottomHidden) {
                zonaAgregarAbajo.style.setProperty('display', 'none', 'important');
                zonaAgregarAbajo.setAttribute('data-nacho-upload-hidden', 'true');
              } else if (isPrincipalMode && bottomHidden) {
                zonaAgregarAbajo.style.removeProperty('display');
                zonaAgregarAbajo.removeAttribute('data-nacho-upload-hidden');
              }
            }
          }

          function installFastUploadPath() {
            if (window.__nachoFastUploadHooked) return;
            window.__nachoFastUploadHooked = true;
            var TINY_GIF = 'data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7';
            var MAX_FAST_BYTES = 750 * 1024;

            document.addEventListener('change', function(e) {
              var t = e.target;
              if (!t || t.tagName !== 'INPUT' || t.type !== 'file' || !t.files || !t.files.length) return;
              var f = t.files[0];
              if (f && (f.type === 'image/jpeg' || f.type === 'image/webp') && f.size > 0 && f.size <= MAX_FAST_BYTES) {
                window.__nachoFastUploadFile = f;
                window.__nachoFastUploadUntil = Date.now() + 8000;
              } else {
                window.__nachoFastUploadFile = null;
                window.__nachoFastUploadUntil = 0;
              }
            }, true);

            if (typeof FileReader !== 'undefined' && FileReader.prototype && typeof FileReader.prototype.readAsDataURL === 'function') {
              var origReadAsDataURL = FileReader.prototype.readAsDataURL;
              FileReader.prototype.readAsDataURL = function(blob) {
                if (
                  blob &&
                  blob === window.__nachoFastUploadFile &&
                  Date.now() < (window.__nachoFastUploadUntil || 0)
                ) {
                  var self = this;
                  window.__nachoFastCanvasFile = blob;
                  window.__nachoFastUploadFile = null;
                  window.__nachoFastUploadUntil = 0;
                  setTimeout(function() {
                    if (typeof self.onload === 'function') {
                      self.onload({ target: { result: TINY_GIF } });
                    }
                  }, 0);
                  return;
                }
                return origReadAsDataURL.apply(this, arguments);
              };
            }

            if (typeof CanvasRenderingContext2D !== 'undefined' && CanvasRenderingContext2D.prototype && typeof CanvasRenderingContext2D.prototype.drawImage === 'function') {
              var origDrawImage = CanvasRenderingContext2D.prototype.drawImage;
              CanvasRenderingContext2D.prototype.drawImage = function(img) {
                if (
                  window.__nachoFastCanvasFile &&
                  img &&
                  img.src === TINY_GIF
                ) {
                  if (this.canvas) {
                    this.canvas.__nachoFastFile = window.__nachoFastCanvasFile;
                  }
                  window.__nachoFastCanvasFile = null;
                  return;
                }
                return origDrawImage.apply(this, arguments);
              };
            }

            if (typeof HTMLCanvasElement !== 'undefined' && HTMLCanvasElement.prototype && typeof HTMLCanvasElement.prototype.toBlob === 'function') {
              var origToBlob = HTMLCanvasElement.prototype.toBlob;
              HTMLCanvasElement.prototype.toBlob = function(callback) {
                if (this.__nachoFastFile && typeof callback === 'function') {
                  var readyFile = this.__nachoFastFile;
                  this.__nachoFastFile = null;
                  callback(readyFile);
                  return;
                }
                return origToBlob.apply(this, arguments);
              };
            }
          }

          var isRunning = false;
          function ensureMenuEnhancements() {
            if (isRunning) return;
            isRunning = true;
            try {
              installFastUploadPath();
              syncLayoutAndVisibility();

              var existing = document.getElementById(BTN_ID);
              var configBox = document.getElementById('contenedorConfigBotones');
              var container = configBox || (existing && existing.parentElement ? existing.parentElement : findMenuContainer());
              if (window.__nachoApplyEleganceTheme) {
                window.__nachoApplyEleganceTheme(container);
              }
              if (window.__nachoSyncEnhancements) {
                window.__nachoSyncEnhancements();
              }
              if (window.__nachoSyncReorderButton) {
                window.__nachoSyncReorderButton();
              }
              if (!container) return;

              if (container.getAttribute('data-nacho-fondo-styled') !== 'true') {
                styleCambiarFondoButton(container);
                container.setAttribute('data-nacho-fondo-styled', 'true');
              }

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
            } finally {
              isRunning = false;
            }
          }

          if (window.__nachoUpdaterMenuInstalled) {
            ensureMenuEnhancements();
            return;
          }
          window.__nachoUpdaterMenuInstalled = true;

          var rafPending = false;
          var trailingTimer = null;

          function scheduleInstantSync() {
            if (isRunning) return;
            if (!rafPending) {
              rafPending = true;
              var runRaf = function() {
                rafPending = false;
                ensureMenuEnhancements();
              };
              if (typeof window.requestAnimationFrame === 'function') {
                window.requestAnimationFrame(runRaf);
              } else {
                setTimeout(runRaf, 16);
              }
            }
            if (!trailingTimer) {
              trailingTimer = setTimeout(function() {
                trailingTimer = null;
                ensureMenuEnhancements();
              }, 80);
            }
          }

          var KEY_IDS = {
            'ca-container': true,
            'zonaAgregar': true,
            'zonaAgregarAbajo': true,
            'btnAbajo': true,
            'btnAgregarExistentes': true,
            'btnMoverCategoria': true,
            'btnPaginaPrincipal': true,
            'btnVistaGeneral': true,
            'contenedorBotonAtras': true,
            'resultadoBusqueda': true
          };

          function isKeyMutation(mutations) {
            if (!mutations || !mutations.length) return false;
            for (var m = 0; m < mutations.length; m++) {
              var target = mutations[m].target;
              if (!target || target.nodeType !== 1) continue;
              if (target.id && KEY_IDS[target.id]) return true;
              if (target.classList && (
                target.classList.contains('menu-categorias-panel') ||
                target.classList.contains('menu-config-panel') ||
                target.classList.contains('modal')
              )) {
                return true;
              }
            }
            return false;
          }

          ensureMenuEnhancements();
          /* Bubble phase runs immediately after the site's onclick handler updates state */
          document.addEventListener('click', function() {
            if (!isRunning && !window.__nachoPressMutating) {
              ensureMenuEnhancements();
            }
          }, false);
          window.addEventListener('popstate', function() {
            ensureMenuEnhancements();
            scheduleInstantSync();
          });
          window.addEventListener('hashchange', function() {
            ensureMenuEnhancements();
            scheduleInstantSync();
          });
          if (window.history && !window.__nachoHistoryHooked) {
            window.__nachoHistoryHooked = true;
            var origPush = window.history.pushState;
            if (typeof origPush === 'function') {
              window.history.pushState = function() {
                var res = origPush.apply(this, arguments);
                ensureMenuEnhancements();
                scheduleInstantSync();
                return res;
              };
            }
            var origReplace = window.history.replaceState;
            if (typeof origReplace === 'function') {
              window.history.replaceState = function() {
                var res = origReplace.apply(this, arguments);
                ensureMenuEnhancements();
                scheduleInstantSync();
                return res;
              };
            }
          }
          function isNoiseOnlyMutation(mutations) {
            if (!mutations || !mutations.length) return true;
            for (var m = 0; m < mutations.length; m++) {
              var mu = mutations[m];
              if (mu.type === 'childList') return false;
              var t = mu.target;
              if (!t || t.nodeType !== 1) continue;
              var tag = t.tagName;
              if (tag === 'TEXTAREA' || tag === 'IMG' || tag === 'INPUT') continue;
              if (t.classList && (t.classList.contains('ca-card') || t.classList.contains('nombre-textarea'))) continue;
              return false;
            }
            return true;
          }

          if (typeof MutationObserver !== 'undefined' && document.body) {
            var obs = new MutationObserver(function(mutations) {
              if (isRunning || window.__nachoPressMutating) return;
              if (isKeyMutation(mutations)) {
                /* Zero-frame immediate sync before browser paints */
                ensureMenuEnhancements();
              } else if (!isNoiseOnlyMutation(mutations)) {
                scheduleInstantSync();
              }
            });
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
    webView.evaluateJavascript(WebAppEnhancements.buildJsInjector(), null)
    webView.evaluateJavascript(WebReorderOverlay.buildJsInjector(), null)
    webView.evaluateJavascript(WebNewCarPlacer.buildJsInjector(), null)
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
    webView.setBackgroundColor(android.graphics.Color.parseColor("#04060C"))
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

    val appContext = context.applicationContext
    webView.webViewClient = object : WebViewClient() {
        override fun shouldInterceptRequest(
            view: WebView?,
            request: WebResourceRequest?
        ): WebResourceResponse? {
            val reqUrl = request?.url?.toString()?.lowercase().orEmpty()
            if (
                reqUrl.contains("__nacho_assets/delorean_loop.webp") ||
                reqUrl.contains("delorean-dmc-delorean-car")
            ) {
                return runCatching {
                    val headers = mapOf(
                        "Cache-Control" to "public, max-age=31536000",
                        "Access-Control-Allow-Origin" to "*"
                    )
                    WebResourceResponse(
                        "image/webp",
                        null,
                        200,
                        "OK",
                        headers,
                        appContext.assets.open("delorean_loop.webp")
                    )
                }.getOrNull()
            }
            return super.shouldInterceptRequest(view, request)
        }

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

private const val MAX_UPLOAD_DIMENSION_PX = 1080
private const val UPLOAD_JPEG_QUALITY = 76
private const val RAW_SKIP_MAX_BYTES = 180_000L

private fun readExifMatrix(resolver: android.content.ContentResolver, uri: Uri): Matrix {
    val matrix = Matrix()
    val orientation = runCatching {
        resolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }
    }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            matrix.postRotate(90f)
            matrix.preScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            matrix.postRotate(270f)
            matrix.preScale(-1f, 1f)
        }
    }
    return matrix
}

private fun optimizeStagedImage(
    resolver: android.content.ContentResolver,
    uri: Uri,
    mimeType: String,
    uploadsDir: File,
    stamp: Long,
    index: Int
): File? {
    val isHeic = mimeType == "image/heic" || mimeType == "image/heif"
    val isOptimizable = isHeic ||
        mimeType == "image/jpeg" ||
        mimeType == "image/jpg" ||
        mimeType == "image/webp" ||
        mimeType == "image/png"
    if (!isOptimizable) return null

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && isHeic) {
        val targetFile = File(uploadsDir, "upload_${stamp}_$index.jpg")
        val source = ImageDecoder.createSource(resolver, uri)
        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val maxDim = max(info.size.width, info.size.height)
            if (maxDim > MAX_UPLOAD_DIMENSION_PX) {
                val scale = MAX_UPLOAD_DIMENSION_PX.toFloat() / maxDim.toFloat()
                decoder.setTargetSize(
                    (info.size.width * scale).toInt().coerceAtLeast(1),
                    (info.size.height * scale).toInt().coerceAtLeast(1)
                )
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        FileOutputStream(targetFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, UPLOAD_JPEG_QUALITY, out)
        }
        bitmap.recycle()
        return targetFile.takeIf { it.length() > 0L }
    }

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, bounds)
    } ?: return null
    val rawW = bounds.outWidth
    val rawH = bounds.outHeight
    val maxRaw = max(rawW, rawH)
    if (rawW <= 0 || rawH <= 0) return null
    val rawFileSize = runCatching {
        resolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: -1L
    }.getOrDefault(-1L)
    if (maxRaw <= MAX_UPLOAD_DIMENSION_PX && rawFileSize in 1L..RAW_SKIP_MAX_BYTES) {
        // Already compact and <= 1440px; copy original bytes untouched to avoid double compression.
        return null
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val source = ImageDecoder.createSource(resolver, uri)
        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val maxDim = max(info.size.width, info.size.height)
            if (maxDim > MAX_UPLOAD_DIMENSION_PX) {
                val scale = MAX_UPLOAD_DIMENSION_PX.toFloat() / maxDim.toFloat()
                decoder.setTargetSize(
                    (info.size.width * scale).toInt().coerceAtLeast(1),
                    (info.size.height * scale).toInt().coerceAtLeast(1)
                )
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        val keepPng = mimeType == "image/png" && bitmap.hasAlpha()
        val ext = if (keepPng) "png" else "jpg"
        val targetFile = File(uploadsDir, "upload_${stamp}_$index.$ext")
        FileOutputStream(targetFile).use { out ->
            if (keepPng) {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            } else {
                bitmap.compress(Bitmap.CompressFormat.JPEG, UPLOAD_JPEG_QUALITY, out)
            }
        }
        bitmap.recycle()
        return targetFile.takeIf { it.length() > 0L }
    }

    var sampleSize = 1
    while (maxRaw / sampleSize > MAX_UPLOAD_DIMENSION_PX * 2) {
        sampleSize *= 2
    }
    val decodeOpts = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    val decoded = resolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOpts)
    } ?: return null

    val exifMatrix = readExifMatrix(resolver, uri)
    val rotated = if (!exifMatrix.isIdentity) {
        Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, exifMatrix, true)
            .also { if (it !== decoded) decoded.recycle() }
    } else {
        decoded
    }

    val curMax = max(rotated.width, rotated.height)
    val finalBmp = if (curMax > MAX_UPLOAD_DIMENSION_PX) {
        val scale = MAX_UPLOAD_DIMENSION_PX.toFloat() / curMax.toFloat()
        Bitmap.createScaledBitmap(
            rotated,
            (rotated.width * scale).toInt().coerceAtLeast(1),
            (rotated.height * scale).toInt().coerceAtLeast(1),
            true
        ).also { if (it !== rotated) rotated.recycle() }
    } else {
        rotated
    }

    val keepPng = mimeType == "image/png" && finalBmp.hasAlpha()
    val ext = if (keepPng) "png" else "jpg"
    val targetFile = File(uploadsDir, "upload_${stamp}_$index.$ext")
    FileOutputStream(targetFile).use { out ->
        if (keepPng) {
            finalBmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        } else {
            finalBmp.compress(Bitmap.CompressFormat.JPEG, UPLOAD_JPEG_QUALITY, out)
        }
    }
    finalBmp.recycle()
    return targetFile.takeIf { it.length() > 0L }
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

        val stagedFile = runCatching {
            optimizeStagedImage(resolver, uri, mimeType, uploadsDir, stamp, index) ?: run {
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
