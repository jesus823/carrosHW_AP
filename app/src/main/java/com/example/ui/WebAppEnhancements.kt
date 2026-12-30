package com.example.ui

/**
 * Runtime WebView JS enhancements for Nacho Carros:
 * 1. Newly uploaded cars auto-unlock their name field (and save without password)
 *    until their first name save completes; afterwards they require Config -> Editar
 *    password just like every other saved car.
 * 2. After passing the existing password prompt when clicking a car logo (or "+"),
 *    offers a choice between:
 *      - "Adjuntar desde galería" (exact existing phone gallery/upload flow)
 *      - "Inspeccionar logos guardados" (deduplicated grid of all saved car logos)
 */
object WebAppEnhancements {
    fun buildJsInjector(): String = """
        (function() {
          var STYLE_ID = 'nacho-enhancements-style-v5';
          var MODAL_ID = 'nachoLogoPickerModal';
          var UNSAVED_KEY = 'nacho_unsaved_new_car_ids_v1';

          function loadUnsavedIds() {
            try {
              var raw = window.localStorage ? window.localStorage.getItem(UNSAVED_KEY) : null;
              if (!raw) return {};
              var parsed = JSON.parse(raw);
              return (parsed && typeof parsed === 'object' && !Array.isArray(parsed)) ? parsed : {};
            } catch (_e) {
              return {};
            }
          }

          function persistUnsavedIds(map) {
            try {
              if (!window.localStorage) return;
              var keys = Object.keys(map || {});
              if (!keys.length) {
                window.localStorage.removeItem(UNSAVED_KEY);
              } else {
                window.localStorage.setItem(UNSAVED_KEY, JSON.stringify(map));
              }
            } catch (_e) {}
          }

          window.__nachoNewCarIds = Object.assign(loadUnsavedIds(), window.__nachoNewCarIds || {});
          window.__nachoPendingLogoCardId = window.__nachoPendingLogoCardId || null;
          window.__nachoPendingLogoUrl = window.__nachoPendingLogoUrl || '';

          function ensureStyles() {
            var oldIds = ['nacho-enhancements-style-v1', 'nacho-enhancements-style-v2', 'nacho-enhancements-style-v3', 'nacho-enhancements-style-v4'];
            for (var oi = 0; oi < oldIds.length; oi++) {
              var oldEl = document.getElementById(oldIds[oi]);
              if (oldEl && oldEl.parentElement) oldEl.parentElement.removeChild(oldEl);
            }
            if (document.getElementById(STYLE_ID)) return;
            var st = document.createElement('style');
            st.id = STYLE_ID;
            st.textContent = [
              /* Highlight newly uploaded unsaved card title so user knows it is editable */
              '.nombre-textarea.nacho-new-car-editable {',
              '  border: 1.5px solid #10B981 !important;',
              '  box-shadow: 0 0 0 2px rgba(16, 185, 129, 0.28) !important;',
              '  background: #ECFDF5 !important;',
              '  color: #064E3B !important;',
              '  pointer-events: auto !important;',
              '  opacity: 1 !important;',
              '  font-style: normal !important;',
              '}',
              /* Logo picker modal */
              '#' + MODAL_ID + ' {',
              '  position: fixed;',
              '  inset: 0;',
              '  z-index: 40000;',
              '  display: none;',
              '  align-items: center;',
              '  justify-content: center;',
              '  padding: 12px 14px;',
              '  overflow-y: auto;',
              '  background: rgba(2, 6, 23, 0.84);',
              '  box-sizing: border-box;',
              '}',
              '#' + MODAL_ID + '.nacho-open {',
              '  display: flex;',
              '}',
              '.nacho-lp-card {',
              '  width: 100%;',
              '  max-width: 390px;',
              '  max-height: calc(100vh - 24px);',
              '  max-height: calc(100dvh - 24px);',
              '  margin: auto;',
              '  display: flex;',
              '  flex-direction: column;',
              '  background: linear-gradient(180deg, rgba(15, 23, 42, 0.98) 0%, rgba(10, 15, 28, 0.99) 100%) padding-box, linear-gradient(135deg, #7C3AED 0%, #3B82F6 52%, #06B6D4 100%) border-box;',
              '  background-origin: border-box;',
              '  background-clip: padding-box, border-box;',
              '  border: 2px solid transparent;',
              '  border-radius: 18px;',
              '  box-shadow: 0 22px 48px rgba(0, 0, 0, 0.65), 0 0 18px rgba(59, 130, 246, 0.28);',
              '  color: #F8FAFC;',
              '  overflow: hidden;',
              '  font-family: inherit;',
              '}',
              '.nacho-lp-header {',
              '  flex: 0 0 auto;',
              '  display: flex;',
              '  align-items: center;',
              '  justify-content: space-between;',
              '  gap: 8px;',
              '  padding: 12px 14px 10px;',
              '  border-bottom: 1px solid rgba(255, 255, 255, 0.12);',
              '}',
              '.nacho-lp-title {',
              '  margin: 0;',
              '  font-size: 16px;',
              '  font-weight: 800;',
              '  color: #F8FAFC;',
              '}',
              '.nacho-lp-close {',
              '  width: 34px;',
              '  height: 34px;',
              '  flex: 0 0 34px;',
              '  border-radius: 10px;',
              '  border: 1px solid rgba(255, 255, 255, 0.18);',
              '  background: rgba(30, 41, 59, 0.85);',
              '  color: #E2E8F0;',
              '  font-size: 20px;',
              '  line-height: 1;',
              '  display: inline-flex;',
              '  align-items: center;',
              '  justify-content: center;',
              '  cursor: pointer;',
              '}',
              '.nacho-lp-body {',
              '  flex: 1 1 auto;',
              '  min-height: 0;',
              '  padding: 12px 14px 14px;',
              '  overflow: hidden;',
              '  display: flex;',
              '  flex-direction: column;',
              '  gap: 8px;',
              '}',
              '.nacho-lp-btn {',
              '  flex: 0 0 auto;',
              '  width: 100%;',
              '  min-height: 44px;',
              '  padding: 10px 14px;',
              '  border-radius: 12px;',
              '  font-size: 14px;',
              '  font-weight: 700;',
              '  display: flex;',
              '  align-items: center;',
              '  justify-content: center;',
              '  gap: 8px;',
              '  cursor: pointer;',
              '  border: 1px solid rgba(255, 255, 255, 0.18);',
              '  box-sizing: border-box;',
              '}',
              '.nacho-lp-btn-gallery {',
              '  background: linear-gradient(135deg, #2563EB 0%, #1D4ED8 100%);',
              '  color: #FFFFFF;',
              '  box-shadow: 0 4px 14px rgba(37, 99, 235, 0.36);',
              '}',
              '.nacho-lp-btn-saved {',
              '  background: linear-gradient(135deg, #0D9488 0%, #0891B2 100%);',
              '  color: #FFFFFF;',
              '  box-shadow: 0 4px 14px rgba(8, 145, 178, 0.36);',
              '}',
              '.nacho-lp-btn-back {',
              '  flex: 0 0 auto;',
              '  min-height: 36px;',
              '  background: rgba(30, 41, 59, 0.9);',
              '  color: #E2E8F0;',
              '  font-size: 13px;',
              '  padding: 6px 12px;',
              '}',
              '.nacho-lp-meta {',
              '  flex: 0 0 auto;',
              '  font-size: 12px;',
              '  color: #94A3B8;',
              '  text-align: center;',
              '  margin: 0;',
              '}',
              '.nacho-lp-search-wrap {',
              '  flex: 0 0 auto;',
              '  position: relative;',
              '  display: flex;',
              '  align-items: center;',
              '  width: 100%;',
              '}',
              '.nacho-lp-search {',
              '  width: 100%;',
              '  height: 38px;',
              '  min-height: 38px;',
              '  padding: 0 36px 0 12px;',
              '  border-radius: 10px;',
              '  border: 1.5px solid rgba(56, 189, 248, 0.42);',
              '  background: rgba(15, 23, 42, 0.92);',
              '  color: #F8FAFC;',
              '  font-size: 13px;',
              '  outline: none;',
              '  box-sizing: border-box;',
              '}',
              '.nacho-lp-search::placeholder {',
              '  color: #94A3B8;',
              '}',
              '.nacho-lp-search:focus {',
              '  border-color: #22D3EE;',
              '  box-shadow: 0 0 0 2px rgba(34, 211, 238, 0.22);',
              '}',
              '.nacho-lp-search-clear {',
              '  position: absolute;',
              '  right: 4px;',
              '  width: 30px;',
              '  height: 30px;',
              '  border: none;',
              '  border-radius: 8px;',
              '  background: transparent;',
              '  color: #94A3B8;',
              '  font-size: 18px;',
              '  line-height: 1;',
              '  display: none;',
              '  align-items: center;',
              '  justify-content: center;',
              '  cursor: pointer;',
              '}',
              '.nacho-lp-search-clear.nacho-visible {',
              '  display: inline-flex;',
              '}',
              '.nacho-lp-grid {',
              '  flex: 1 1 auto;',
              '  min-height: 0;',
              '  display: grid;',
              '  grid-template-columns: repeat(3, minmax(0, 1fr));',
              '  grid-auto-rows: 92px;',
              '  align-content: start;',
              '  gap: 10px;',
              '  overflow-y: auto;',
              '  -webkit-overflow-scrolling: touch;',
              '  padding: 2px 2px 6px;',
              '}',
              '.nacho-lp-item {',
              '  width: 100%;',
              '  height: 92px;',
              '  min-height: 92px;',
              '  max-height: 92px;',
              '  border-radius: 12px;',
              '  border: 1.5px solid rgba(34, 211, 238, 0.45);',
              '  background-color: #E2E8F0;',
              '  background-image: linear-gradient(45deg, #CBD5E1 25%, transparent 25%), linear-gradient(-45deg, #CBD5E1 25%, transparent 25%), linear-gradient(45deg, transparent 75%, #CBD5E1 75%), linear-gradient(-45deg, transparent 75%, #CBD5E1 75%);',
              '  background-size: 14px 14px;',
              '  background-position: 0 0, 0 7px, 7px -7px, -7px 0;',
              '  padding: 6px;',
              '  display: flex;',
              '  align-items: center;',
              '  justify-content: center;',
              '  cursor: pointer;',
              '  box-sizing: border-box;',
              '  overflow: hidden;',
              '  margin: 0;',
              '}',
              '.nacho-lp-item:active {',
              '  transform: scale(0.95);',
              '  border-color: #22D3EE;',
              '}',
              '.nacho-lp-item img {',
              '  width: 100%;',
              '  height: 100%;',
              '  max-width: 100%;',
              '  max-height: 100%;',
              '  object-fit: contain;',
              '  display: block;',
              '}',
              '.nacho-lp-status {',
              '  flex: 0 0 auto;',
              '  text-align: center;',
              '  color: #CBD5E1;',
              '  font-size: 13px;',
              '  padding: 12px 8px;',
              '  margin: 0;',
              '}',
              '.nacho-lp-status.error {',
              '  color: #FCA5A5;',
              '}',
              /* Compact car preview inside delete warning modal (#modalEliminar) */
              '.nacho-del-preview-wrap {',
              '  display: none;',
              '  flex-direction: column;',
              '  align-items: center;',
              '  justify-content: center;',
              '  gap: 6px;',
              '  padding: 18px 16px 0 16px;',
              '  width: 100%;',
              '  box-sizing: border-box;',
              '}',
              '.nacho-del-preview-wrap.nacho-visible {',
              '  display: flex;',
              '}',
              '.nacho-del-preview-frame {',
              '  width: 120px;',
              '  height: 86px;',
              '  padding: 4px;',
              '  border-radius: 12px;',
              '  border: 2px solid rgba(239, 68, 68, 0.45);',
              '  background: #FFFFFF;',
              '  box-shadow: 0 4px 14px rgba(239, 68, 68, 0.16);',
              '  display: flex;',
              '  align-items: center;',
              '  justify-content: center;',
              '  overflow: hidden;',
              '  box-sizing: border-box;',
              '}',
              '.nacho-del-preview-img {',
              '  max-width: 100%;',
              '  max-height: 100%;',
              '  width: auto;',
              '  height: auto;',
              '  object-fit: contain;',
              '  display: block;',
              '  border-radius: 8px;',
              '}',
              '.nacho-del-preview-name {',
              '  font-size: 12px;',
              '  font-weight: 600;',
              '  line-height: 1.25;',
              '  color: #334155;',
              '  max-width: 260px;',
              '  text-align: center;',
              '  white-space: nowrap;',
              '  overflow: hidden;',
              '  text-overflow: ellipsis;',
              '}',
              '#modalEliminar .modal-content.nacho-has-del-preview #mensajeModalEliminar {',
              '  padding-top: 10px !important;',
              '}',
              /* Search autocomplete dropdown */
              '#zonaBuscar.nacho-ac-open {',
              '  position: relative !important;',
              '  z-index: 420 !important;',
              '}',
              '#nachoSearchSuggestBox {',
              '  position: absolute;',
              '  top: calc(100% + 5px);',
              '  left: 0;',
              '  right: 0;',
              '  z-index: 450;',
              '  display: none;',
              '  flex-direction: column;',
              '  max-height: 236px;',
              '  overflow-y: auto;',
              '  -webkit-overflow-scrolling: touch;',
              '  background: rgba(255, 255, 255, 0.98);',
              '  border: 1.5px solid rgba(59, 130, 246, 0.42);',
              '  border-radius: 14px;',
              '  box-shadow: 0 14px 32px rgba(2, 6, 23, 0.34);',
              '  padding: 4px;',
              '  box-sizing: border-box;',
              '}',
              '#nachoSearchSuggestBox.nacho-open {',
              '  display: flex;',
              '}',
              '.nacho-ac-item {',
              '  width: 100%;',
              '  min-height: 44px;',
              '  padding: 9px 12px;',
              '  border: 0;',
              '  border-radius: 10px;',
              '  background: transparent;',
              '  color: #0F172A;',
              '  display: flex;',
              '  align-items: center;',
              '  justify-content: space-between;',
              '  gap: 8px;',
              '  text-align: left;',
              '  font-size: 14px;',
              '  font-weight: 500;',
              '  line-height: 1.25;',
              '  cursor: pointer;',
              '  touch-action: manipulation;',
              '  box-sizing: border-box;',
              '}',
              '.nacho-ac-item + .nacho-ac-item {',
              '  border-top: 1px solid rgba(15, 23, 42, 0.06);',
              '}',
              '.nacho-ac-item:active {',
              '  background: rgba(59, 130, 246, 0.14);',
              '}',
              '.nacho-ac-text {',
              '  flex: 1 1 auto;',
              '  min-width: 0;',
              '  white-space: nowrap;',
              '  overflow: hidden;',
              '  text-overflow: ellipsis;',
              '}',
              '.nacho-ac-match {',
              '  color: #1D4ED8;',
              '  font-weight: 800;',
              '}',
              '.nacho-ac-arrow {',
              '  flex: 0 0 auto;',
              '  color: #64748B;',
              '  font-size: 13px;',
              '  font-weight: 700;',
              '}'
            ].join('\n');
            (document.head || document.documentElement).appendChild(st);
          }

          function getSupabaseConfig() {
            if (window.__nachoSbCfg) return window.__nachoSbCfg;
            var scripts = document.querySelectorAll('script');
            for (var i = 0; i < scripts.length; i++) {
              var txt = scripts[i].textContent || '';
              var m = txt.match(/createClient\s*\(\s*['"](https:\/\/[^'"]+)['"]\s*,\s*['"]([^'"]+)['"]/);
              if (m) {
                window.__nachoSbCfg = { url: m[1].replace(/\/+$/, ''), key: m[2] };
                return window.__nachoSbCfg;
              }
            }
            return null;
          }

          function parseCategoriaMeta(raw) {
            var empty = { categorias: [], logo: '', orden: null };
            if (!raw) return empty;
            if (typeof raw === 'string') {
              var trimmed = raw.trim();
              if (!trimmed) return empty;
              if (trimmed.charAt(0) === '{') {
                try {
                  var parsed = JSON.parse(trimmed);
                  if (parsed && typeof parsed === 'object') {
                    var cats = [];
                    if (Array.isArray(parsed.categorias)) {
                      cats = parsed.categorias.filter(Boolean);
                    } else if (parsed.categoria) {
                      cats = [parsed.categoria];
                    }
                    return {
                      categorias: cats,
                      logo: typeof parsed.logo === 'string' ? parsed.logo.trim() : '',
                      orden: typeof parsed.orden === 'number' ? parsed.orden : null
                    };
                  }
                } catch (_e) {}
              }
              return { categorias: [trimmed], logo: '', orden: null };
            }
            return empty;
          }

          function serializeCategoriaMeta(meta) {
            var out = {};
            var cats = Array.isArray(meta.categorias) ? meta.categorias.filter(Boolean) : [];
            if (cats.length > 1) {
              out.categorias = cats;
            } else {
              out.categoria = cats[0] || '';
            }
            if (meta.logo) out.logo = meta.logo;
            if (meta.orden !== null && meta.orden !== undefined) out.orden = meta.orden;
            return JSON.stringify(out);
          }

          function isGlobalEditModeActive() {
            var aviso = document.getElementById('avisoModoEdicion');
            if (aviso && !aviso.classList.contains('d-none')) return true;
            var grid = document.querySelector('.categorias-grid');
            if (grid && grid.classList.contains('edicion-categorias-activa')) return true;
            var btnLibre = document.getElementById('btnEdicionLibre');
            if (btnLibre && btnLibre.classList.contains('btn-success')) return true;
            return false;
          }

          function showSavedModal(modalId, fallbackText) {
            var modalEl = document.getElementById(modalId);
            if (modalEl && window.bootstrap && typeof window.bootstrap.Modal === 'function') {
              try {
                var instance = window.bootstrap.Modal.getOrCreateInstance
                  ? window.bootstrap.Modal.getOrCreateInstance(modalEl)
                  : new window.bootstrap.Modal(modalEl);
                instance.show();
                return;
              } catch (_e) {}
            }
            var subidaEl = document.getElementById('modalSubidaExito');
            var span = document.getElementById('textoModalSubidaExito');
            if (span && fallbackText) span.textContent = fallbackText;
            if (subidaEl && window.bootstrap && typeof window.bootstrap.Modal === 'function') {
              try {
                var inst2 = window.bootstrap.Modal.getOrCreateInstance
                  ? window.bootstrap.Modal.getOrCreateInstance(subidaEl)
                  : new window.bootstrap.Modal(subidaEl);
                inst2.show();
                return;
              } catch (_e2) {}
            }
          }

          var NON_NAME_CONTROL_SELS = '.fila-imagen-principal, .btn-modificar, .fila-imagen-3d, .btn-imagen2d, .btn-borrar-tarjeta, .btn-eliminar-logo, .btn-papelera-imagen, .btn-logo, .btn-eliminar';

          function isUnnamedCardTextarea(ta) {
            if (!ta) return false;
            var savedOld = String(ta.getAttribute('data-old') || '').trim();
            return (!savedOld || savedOld.toLowerCase() === 'sin nombre');
          }

          function hideNonNameButtonsOnCard(card) {
            if (!card) return;
            var els = card.querySelectorAll(NON_NAME_CONTROL_SELS);
            for (var i = 0; i < els.length; i++) {
              els[i].style.setProperty('display', 'none', 'important');
              els[i].setAttribute('data-nacho-locked-hide', 'true');
            }
          }

          function clearForcedButtonHideOnCard(card) {
            if (!card) return;
            var els = card.querySelectorAll('[data-nacho-locked-hide="true"]');
            for (var i = 0; i < els.length; i++) {
              els[i].style.removeProperty('display');
              els[i].removeAttribute('data-nacho-locked-hide');
            }
          }

          function restoreNormalLockedCard(card, ta) {
            if (!card) return;
            card.removeAttribute('data-nacho-unnamed-edit');
            // NEVER remove inline display:none when global edit mode is off!
            // Keep all edit/delete/3D/principal buttons strictly hidden until Editar is pressed.
            if (!isGlobalEditModeActive()) {
              hideNonNameButtonsOnCard(card);
              if (ta) {
                ta.setAttribute('readonly', 'true');
                ta.style.pointerEvents = 'none';
                ta.classList.add('bloqueado');
              }
            } else {
              clearForcedButtonHideOnCard(card);
            }
          }

          function centerParenthesesText(text, useNbsp) {
            var sp = useNbsp ? '\u00A0' : ' ';
            var out = String(text || '');
            out = out.replace(/\(([^)]*)\)/g, function(_, contenido) {
              var limpio = String(contenido || '').replace(/\u00A0/g, ' ').trim().replace(/\s+/g, sp);
              return limpio ? ('(' + sp + limpio + sp + ')') : '()';
            });
            // Always enforce EXACTLY 2 spaces between the last character of the name and '('
            out = out.replace(/([^\s(\u00A0])[ \t\u00A0]*\(/g, '$1  (');
            return out;
          }

          function installParenSpacingGuard() {
            if (window.__nachoParenSpacingGuardInstalled) return;
            window.__nachoParenSpacingGuardInstalled = true;
            document.addEventListener('input', function(e) {
              var ta = e && e.target;
              if (!ta || !ta.classList || !ta.classList.contains('nombre-textarea')) return;
              var val = String(ta.value || '');
              if (val.indexOf('(') === -1) return;
              // Never allow expanding the gap before '(' beyond 2 spaces even while editing
              var fixed = val.replace(/([^\s(\u00A0])[ \t\u00A0]{3,}\(/g, '$1  (');
              if (fixed !== val) {
                var pos = typeof ta.selectionStart === 'number' ? ta.selectionStart : fixed.length;
                var diff = val.length - fixed.length;
                ta.value = fixed;
                try {
                  var nextPos = Math.max(0, Math.min(fixed.length, pos - diff));
                  ta.setSelectionRange(nextPos, nextPos);
                } catch (_selErr) {}
              }
            }, true);
          }

          function normalizeCardParentheses() {
            var tas = document.querySelectorAll('#ca-container:not(.vista-general) .nombre-textarea');
            for (var i = 0; i < tas.length; i++) {
              var ta = tas[i];
              if (document.activeElement === ta) continue;
              var curVal = String(ta.value || '');
              if (curVal.indexOf('(') !== -1 && curVal.indexOf(')') !== -1) {
                var formatted = centerParenthesesText(curVal, true);
                if (formatted !== curVal) {
                  ta.value = formatted;
                }
              }
              var curOld = String(ta.getAttribute('data-old') || '');
              if (curOld.indexOf('(') !== -1 && curOld.indexOf(')') !== -1) {
                var formattedOld = centerParenthesesText(curOld, true);
                if (formattedOld !== curOld) {
                  ta.dataset.old = formattedOld;
                  ta.setAttribute('data-old', formattedOld);
                }
              }
            }
          }

          function unlockNewCarTextareas() {
            var globalEdit = isGlobalEditModeActive();
            if (document.body && document.body.classList) {
              var hasGlobalClass = document.body.classList.contains('nacho-global-edit');
              if (globalEdit && !hasGlobalClass) {
                document.body.classList.add('nacho-global-edit');
                // When global Editar / Edición Libre turns ON, release our hidden markers so the site can show controls
                var lockedNodes = document.querySelectorAll('[data-nacho-locked-hide="true"]');
                for (var li = 0; li < lockedNodes.length; li++) {
                  lockedNodes[li].style.removeProperty('display');
                  lockedNodes[li].removeAttribute('data-nacho-locked-hide');
                }
              } else if (!globalEdit && hasGlobalClass) {
                document.body.classList.remove('nacho-global-edit');
              }
            }

            var changed = false;
            var cards = document.querySelectorAll('#ca-container:not(.vista-general) .ca-card[data-id]');
            for (var i = 0; i < cards.length; i++) {
              var card = cards[i];
              if (card.classList.contains('ca-card-seleccion')) continue;
              var id = card.getAttribute('data-id');
              var ta = card.querySelector('.nombre-textarea');
              if (!ta) continue;
              var savedOld = String(ta.getAttribute('data-old') || '').trim();
              var hasSavedName = !!(savedOld && savedOld.toLowerCase() !== 'sin nombre');
              var trackedNew = !!(id && window.__nachoNewCarIds && window.__nachoNewCarIds[id]);

              if (hasSavedName) {
                if (trackedNew) {
                  delete window.__nachoNewCarIds[id];
                  changed = true;
                }
                if (card.getAttribute('data-nacho-unnamed-edit') === 'true') {
                  restoreNormalLockedCard(card, ta);
                } else if (!globalEdit && card.querySelector('[data-nacho-locked-hide="true"]')) {
                  hideNonNameButtonsOnCard(card);
                }
                if (ta.classList.contains('nacho-new-car-editable')) {
                  ta.classList.remove('nacho-new-car-editable');
                }
                continue;
              }

              // Card has NO name ("Sin nombre" or empty) -> ALWAYS allow name-only editing without password
              if (card.getAttribute('data-nacho-unnamed-edit') !== 'true') {
                card.setAttribute('data-nacho-unnamed-edit', 'true');
              }
              if (ta.hasAttribute('readonly')) ta.removeAttribute('readonly');
              if (ta.style.pointerEvents !== 'auto') ta.style.pointerEvents = 'auto';
              if (ta.classList.contains('bloqueado')) ta.classList.remove('bloqueado');
              if (!ta.classList.contains('nacho-new-car-editable')) {
                ta.classList.add('nacho-new-car-editable');
              }
              if (!globalEdit) {
                hideNonNameButtonsOnCard(card);
              } else {
                clearForcedButtonHideOnCard(card);
              }
            }
            if (changed) persistUnsavedIds(window.__nachoNewCarIds);
          }

          function focusNewCarTextarea(id) {
            var attempt = 0;
            function tryFocus() {
              var card = document.querySelector('.ca-card[data-id="' + id + '"]');
              var ta = card ? card.querySelector('.nombre-textarea') : null;
              if (ta) {
                unlockNewCarTextareas();
                try {
                  card.scrollIntoView({ behavior: 'smooth', block: 'center' });
                } catch (_e) {}
                setTimeout(function() {
                  try { ta.focus(); } catch (_e2) {}
                }, 180);
                return;
              }
              attempt++;
              if (attempt < 12) setTimeout(tryFocus, 150);
            }
            var modalExito = document.getElementById('modalSubidaExito');
            if (modalExito && modalExito.classList.contains('show')) {
              var done = false;
              var afterClose = function() {
                if (done) return;
                done = true;
                setTimeout(tryFocus, 120);
              };
              modalExito.addEventListener('hidden.bs.modal', afterClose, { once: true });
              setTimeout(afterClose, 15000);
            } else {
              tryFocus();
            }
          }

          function findCardForScrollTarget(target) {
            if (!target) return null;
            if (target.id !== null && target.id !== undefined && String(target.id) !== '') {
              var byId = document.querySelector('#ca-container:not(.vista-general) .ca-card[data-id="' + String(target.id) + '"]')
                || document.querySelector('.ca-card[data-id="' + String(target.id) + '"]');
              if (byId) return byId;
            }
            var rawImg = String(target.imagen || '').trim();
            if (rawImg) {
              var filePart = rawImg.split('/').pop().split('?')[0];
              var cards = document.querySelectorAll('#ca-container:not(.vista-general) .ca-card[data-id]');
              for (var i = cards.length - 1; i >= 0; i--) {
                var imgs = cards[i].querySelectorAll('img');
                for (var j = 0; j < imgs.length; j++) {
                  var src = String(imgs[j].getAttribute('src') || imgs[j].src || '');
                  if (src === rawImg || (filePart && filePart.length > 6 && src.indexOf(filePart) !== -1)) {
                    return cards[i];
                  }
                }
              }
            }
            return null;
          }

          function scrollToCarCard(target) {
            if (!target) return;
            window.__nachoBlockAutoTopUntil = Date.now() + 2800;
            var userTouched = false;
            var onTouch = function() { userTouched = true; };
            document.addEventListener('touchstart', onTouch, { once: true, passive: true });
            var attempts = 0;
            function tryScroll() {
              var card = findCardForScrollTarget(target);
              if (card) {
                unlockNewCarTextareas();
                var ta = card.querySelector('.nombre-textarea');
                try {
                  card.scrollIntoView({ behavior: 'auto', block: 'center' });
                } catch (_e) {}
                setTimeout(function() {
                  if (userTouched || !card.isConnected) return;
                  try { card.scrollIntoView({ behavior: 'auto', block: 'center' }); } catch (_e2) {}
                  if (ta && !ta.hasAttribute('readonly')) {
                    try { ta.focus({ preventScroll: true }); } catch (_f1) {
                      try { ta.focus(); } catch (_f2) {}
                    }
                  }
                }, 260);
                setTimeout(function() {
                  document.removeEventListener('touchstart', onTouch);
                  if (userTouched || !card.isConnected) return;
                  try { card.scrollIntoView({ behavior: 'smooth', block: 'center' }); } catch (_e3) {}
                }, 650);
                return;
              }
              attempts++;
              if (attempts < 45) {
                setTimeout(tryScroll, 120);
              } else {
                document.removeEventListener('touchstart', onTouch);
              }
            }
            tryScroll();
          }

          window.__nachoScrollToCar = scrollToCarCard;

          function bumpVisibleCarCount(newTotal) {
            try {
              var cg = document.getElementById('contadorCAGeneral');
              if (cg) cg.innerHTML = ' Total:&nbsp;&nbsp;' + newTotal;
              var cc = document.getElementById('contadorCA');
              if (cc && cc.textContent) {
                cc.textContent = cc.textContent.replace(/\d+/, String(newTotal));
              }
            } catch (_bcErr) {}
          }

          function appendNewCarCardToDom(car) {
            try {
              if (!car || car.id === undefined || !car.imagen) return false;
              var container = document.getElementById('ca-container');
              if (!container || container.classList.contains('vista-general')) return false;
              if (document.body && document.body.classList && document.body.classList.contains('nacho-hide-search-in-cat')) return false;
              if (container.querySelector('.ca-card-seleccion')) return false;
              var resEl = document.getElementById('resultadoBusqueda');
              var resTxt = resEl ? String(resEl.textContent || '').trim().toLowerCase() : '';
              if (resTxt && resTxt !== 'general') return false;

              var existing = container.querySelector('.ca-card[data-id="' + String(car.id) + '"]');
              if (existing) {
                scrollToCarCard({ id: car.id, imagen: car.imagen, at: Date.now() });
                return true;
              }

              var existingCards = container.querySelectorAll('.ca-card[data-id]');
              if (!existingCards.length) return false;
              var nextNum = existingCards.length + 1;

              var card = document.createElement('div');
              card.className = 'ca-card';
              card.dataset.id = car.id;
              card.setAttribute('data-id', String(car.id));
              card.setAttribute('data-nacho-unnamed-edit', 'true');

              var img = document.createElement('img');
              img.className = 'ca-imagen-principal';
              img.src = car.imagen;
              img.alt = '';
              img.onclick = function() {
                if (typeof window.mostrarSoloCA === 'function') window.mostrarSoloCA(car.id);
              };
              card.appendChild(img);

              var numDiv = document.createElement('div');
              numDiv.className = 'ca-numero';
              numDiv.textContent = String(nextNum);
              card.appendChild(numDiv);

              var filaNombre = document.createElement('div');
              filaNombre.className = 'nombre-logo-fila';

              var ta = document.createElement('textarea');
              ta.className = 'form-control form-control-sm nombre-textarea nombre-placeholder nacho-new-car-editable';
              ta.dataset.id = car.id;
              ta.setAttribute('data-id', String(car.id));
              ta.dataset.old = '';
              ta.setAttribute('data-old', '');
              ta.placeholder = 'Escribir nombre.';
              ta.rows = 1;
              ta.value = '';
              ta.style.pointerEvents = 'auto';
              ta.oninput = function() {
                if (typeof window.mostrarGuardar === 'function') window.mostrarGuardar(ta);
              };
              filaNombre.appendChild(ta);

              var filaLogo = document.createElement('div');
              filaLogo.className = 'logo-categoria-fila';
              var logoPh = document.createElement('button');
              logoPh.type = 'button';
              logoPh.className = 'ca-logo-placeholder';
              logoPh.title = 'Agregar logo';
              logoPh.textContent = '+';
              logoPh.onclick = function() {
                if (typeof window.iniciarCambioLogo === 'function') window.iniciarCambioLogo(car.id);
              };
              filaLogo.appendChild(logoPh);
              filaNombre.appendChild(filaLogo);
              card.appendChild(filaNombre);

              var btnGuardar = document.createElement('button');
              btnGuardar.className = 'btn btn-sm btn-guardar d-none mt-1';
              btnGuardar.innerHTML = '<i class="bi bi-save-fill"></i> Guardar Nombre';
              btnGuardar.onclick = function() {
                if (typeof window.guardarNombre === 'function') window.guardarNombre(btnGuardar);
              };
              card.appendChild(btnGuardar);

              var filaPrincipal = document.createElement('div');
              filaPrincipal.className = 'fila-accion-imagen fila-imagen-principal';
              var btnMod = document.createElement('button');
              btnMod.className = 'btn btn-sm btn-modificar';
              btnMod.textContent = 'Cambiar Img Principal';
              btnMod.onclick = function() {
                if (typeof window.iniciarCambioImagen === 'function') window.iniciarCambioImagen(car.id, car.imagen);
              };
              filaPrincipal.appendChild(btnMod);
              var btnPap = document.createElement('button');
              btnPap.type = 'button';
              btnPap.className = 'btn-papelera-imagen';
              btnPap.title = 'Eliminar Imagen Principal';
              btnPap.innerHTML = '<img src="https://i.ibb.co/0Pxj2Dh/papelera.webp" alt="Eliminar" class="icono-papelera-boton">';
              btnPap.onclick = function() {
                if (typeof window.eliminarImagenPrincipal === 'function') window.eliminarImagenPrincipal(car.id, car.imagen);
              };
              filaPrincipal.appendChild(btnPap);
              card.appendChild(filaPrincipal);

              var fila3d = document.createElement('div');
              fila3d.className = 'fila-accion-imagen fila-imagen-3d';
              var btn2d = document.createElement('button');
              btn2d.className = 'btn btn-sm btn-imagen2d btn-falta-imagen';
              btn2d.textContent = 'Sin Imagen 3D ¿Añadir?';
              btn2d.onclick = function() {
                if (typeof window.iniciarCambioImagen2D === 'function') window.iniciarCambioImagen2D(car.id, null);
              };
              fila3d.appendChild(btn2d);
              card.appendChild(fila3d);

              var btnBorrar = document.createElement('button');
              btnBorrar.className = 'btn btn-sm btn-borrar-tarjeta';
              btnBorrar.innerHTML = '<i class="bi bi-trash3-fill"></i> Borrar Tarjeta';
              btnBorrar.title = 'Eliminar esta tarjeta por completo';
              btnBorrar.onclick = function() {
                if (typeof window.eliminarTarjetaCompleta === 'function') window.eliminarTarjetaCompleta(car.id, car.imagen);
              };
              card.appendChild(btnBorrar);

              if (!isGlobalEditModeActive()) {
                hideNonNameButtonsOnCard(card);
              }

              container.appendChild(card);
              bumpVisibleCarCount(nextNum);
              window.__nachoNewCarIds[String(car.id)] = true;
              persistUnsavedIds(window.__nachoNewCarIds);
              scrollToCarCard({ id: car.id, imagen: car.imagen, at: Date.now() });
              return true;
            } catch (_aErr) {
              return false;
            }
          }

          window.__nachoAppendNewCarDefault = appendNewCarCardToDom;

          function consumePendingScrollToCar() {
            if (window.__nachoScrollTargetConsumed) return;
            window.__nachoScrollTargetConsumed = true;
            try {
              var raw = window.sessionStorage ? window.sessionStorage.getItem('nacho_scroll_to_car_v1') : null;
              if (!raw) return;
              window.sessionStorage.removeItem('nacho_scroll_to_car_v1');
              var target = JSON.parse(raw);
              if (target && (Date.now() - (target.at || 0) < 20000)) {
                scrollToCarCard(target);
              }
            } catch (_e) {}
          }

          function installNewCarAutoEdit() {
            if (typeof window.mostrarGuardar === 'function' && !window.__nachoMostrarGuardarPatched) {
              window.__nachoMostrarGuardarPatched = true;
              var origMostrarGuardar = window.mostrarGuardar;
              window.mostrarGuardar = function(textarea) {
                var res = origMostrarGuardar.apply(this, arguments);
                try {
                  var card = textarea && typeof textarea.closest === 'function' ? textarea.closest('.ca-card') : null;
                  if (card && !isGlobalEditModeActive() && (card.getAttribute('data-nacho-unnamed-edit') === 'true' || isUnnamedCardTextarea(textarea))) {
                    card.setAttribute('data-nacho-unnamed-edit', 'true');
                    hideNonNameButtonsOnCard(card);
                  }
                } catch (_mgErr) {}
                return res;
              };
            }

            function getCloudinaryConfig() {
              if (window.__nachoCloudCfg) return window.__nachoCloudCfg;
              var scripts = document.querySelectorAll('script');
              var cloudName = '';
              var preset = '';
              for (var i = 0; i < scripts.length; i++) {
                var txt = scripts[i].textContent || '';
                if (!txt) continue;
                if (!cloudName) {
                  var cm = txt.match(/CLOUD_NAME\s*=\s*['"]([^'"]+)['"]/);
                  if (cm && cm[1]) cloudName = cm[1];
                }
                if (!preset) {
                  var pm = txt.match(/CLOUD_PRESET\s*=\s*['"]([^'"]+)['"]/);
                  if (pm && pm[1]) preset = pm[1];
                }
                if (cloudName && preset) break;
              }
              if (cloudName && preset) {
                window.__nachoCloudCfg = { cloudName: cloudName, preset: preset };
                return window.__nachoCloudCfg;
              }
              return null;
            }

            function hideLoadingModalNow() {
              try {
                var mc = document.getElementById('modalCargando');
                if (mc && window.bootstrap && window.bootstrap.Modal) {
                  var inst = window.bootstrap.Modal.getInstance(mc);
                  if (inst && typeof inst.hide === 'function') inst.hide();
                }
                if (mc) {
                  mc.classList.remove('show');
                  mc.style.display = 'none';
                  mc.setAttribute('aria-hidden', 'true');
                }
                var bds = document.querySelectorAll('.modal-backdrop');
                for (var bi = 0; bi < bds.length; bi++) {
                  if (!document.querySelector('.modal.show')) {
                    if (bds[bi].parentElement) bds[bi].parentElement.removeChild(bds[bi]);
                  }
                }
                if (!document.querySelector('.modal.show') && document.body) {
                  document.body.classList.remove('modal-open');
                  document.body.style.removeProperty('overflow');
                  document.body.style.removeProperty('padding-right');
                }
              } catch (_hmErr) {}
            }

            async function fastPrepareUploadBlob(file) {
              if (!file) return null;
              // Android native already compresses photos to <= 1080px JPEG q=76 (~90-140KB).
              // Skip slow WebView FileReader + Image + canvas double-encoding!
              if (file.size <= 420000) return file;
              if (typeof createImageBitmap === 'function') {
                try {
                  var bmp = await createImageBitmap(file);
                  var maxDim = 1080;
                  var w = bmp.width || 1;
                  var h = bmp.height || 1;
                  if (w > h && w > maxDim) {
                    h = Math.max(1, Math.round(h * maxDim / w));
                    w = maxDim;
                  } else if (h > maxDim) {
                    w = Math.max(1, Math.round(w * maxDim / h));
                    h = maxDim;
                  }
                  var canvas = document.createElement('canvas');
                  canvas.width = w;
                  canvas.height = h;
                  canvas.getContext('2d').drawImage(bmp, 0, 0, w, h);
                  if (bmp.close) bmp.close();
                  var blob = await new Promise(function(res) {
                    canvas.toBlob(function(b) { res(b || file); }, 'image/jpeg', 0.76);
                  });
                  return blob || file;
                } catch (_cbErr) {
                  return file;
                }
              }
              return file;
            }

            if (typeof window.agregarCAAutomatico === 'function' && !window.__nachoUploadAutoEditPatched) {
              window.__nachoUploadAutoEditPatched = true;
              var origAgregar = window.agregarCAAutomatico;
              window.agregarCAAutomatico = async function(input) {
                var file = input && input.files && input.files[0];
                var inCategory = !!(document.body && document.body.classList && document.body.classList.contains('nacho-hide-search-in-cat'));
                var sbCfg = getSupabaseConfig();
                var clCfg = getCloudinaryConfig();

                // ULTRA-FAST SINGLE-PASS UPLOAD on main page (no double compression, no full SELECT wait, no scroll wait)
                if (file && !inCategory && sbCfg && clCfg && typeof window.__nachoShowPlacementPromptFast === 'function') {
                  if (window.__nachoFastUploadBusy) {
                    input.value = '';
                    return;
                  }
                  window.__nachoFastUploadBusy = true;
                  try {
                    var mc = document.getElementById('modalCargando');
                    if (mc && window.bootstrap && window.bootstrap.Modal) {
                      try { window.bootstrap.Modal.getOrCreateInstance(mc).show(); } catch (_sErr) {}
                    }
                    // Warm catalog cache in parallel with Cloudinary upload if missing
                    var cacheWarmPromise = null;
                    if (!window.__nachoCatalogCache || !window.__nachoCatalogCache.body) {
                      cacheWarmPromise = fetch(sbCfg.url + '/rest/v1/ca?select=id,nombre,imagen,imagen2d,categoria&order=id.asc', {
                        headers: { 'apikey': sbCfg.key, 'Authorization': 'Bearer ' + sbCfg.key }
                      }).then(function(cr) { return cr.ok ? cr.text() : ''; }).then(function(txt) {
                        if (txt && txt.charAt(0) === '[') {
                          window.__nachoCatalogCache = { body: txt, contentType: 'application/json; charset=utf-8', at: Date.now() };
                        }
                      }).catch(function() {});
                    }

                    var uploadBlob = await fastPrepareUploadBlob(file);
                    var fd = new FormData();
                    fd.append('file', uploadBlob);
                    fd.append('upload_preset', clCfg.preset);
                    var clResp = await fetch('https://api.cloudinary.com/v1_1/' + encodeURIComponent(clCfg.cloudName) + '/image/upload', {
                      method: 'POST',
                      body: fd
                    });
                    var clJson = await clResp.json();
                    if (!clJson || !clJson.secure_url) {
                      throw new Error('Error al subir imagen');
                    }

                    var prePostCache = window.__nachoCatalogCache;
                    var insResp = await fetch(sbCfg.url + '/rest/v1/ca', {
                      method: 'POST',
                      headers: {
                        'apikey': sbCfg.key,
                        'Authorization': 'Bearer ' + sbCfg.key,
                        'Content-Type': 'application/json',
                        'Prefer': 'return=representation'
                      },
                      body: JSON.stringify({
                        nombre: 'Sin nombre',
                        imagen: clJson.secure_url,
                        imagen2d: null,
                        categoria: null
                      })
                    });
                    if (!insResp.ok) {
                      throw new Error('HTTP ' + insResp.status);
                    }
                    var insRows = await insResp.json();
                    var inserted = Array.isArray(insRows) ? insRows[0] : insRows;
                    input.value = '';
                    if (cacheWarmPromise) {
                      await Promise.race([cacheWarmPromise, new Promise(function(r) { setTimeout(r, 450); })]);
                    }
                    if (inserted && inserted.id !== undefined) {
                      window.__nachoNewCarIds[String(inserted.id)] = true;
                      persistUnsavedIds(window.__nachoNewCarIds);
                      try {
                        var baseEntry = (window.__nachoCatalogCache && typeof window.__nachoCatalogCache.body === 'string')
                          ? window.__nachoCatalogCache
                          : ((prePostCache && typeof prePostCache.body === 'string') ? prePostCache : null);
                        if (baseEntry && baseEntry.body.charAt(0) === '[') {
                          var curArr = JSON.parse(baseEntry.body);
                          if (Array.isArray(curArr)) {
                            var exists = false;
                            for (var ei = curArr.length - 1; ei >= 0; ei--) {
                              if (curArr[ei] && String(curArr[ei].id) === String(inserted.id)) {
                                exists = true;
                                break;
                              }
                            }
                            if (!exists) curArr.push(inserted);
                            window.__nachoCatalogVersion++;
                            window.__nachoCatalogCache = {
                              body: JSON.stringify(curArr),
                              contentType: 'application/json; charset=utf-8',
                              at: Date.now()
                            };
                          }
                        }
                      } catch (_apErr) {}
                    }
                    hideLoadingModalNow();
                    window.__nachoShowPlacementPromptFast(inserted || { imagen: clJson.secure_url, categoria: null, nombre: 'Sin nombre', imagen2d: null });
                    return;
                  } catch (fastErr) {
                    hideLoadingModalNow();
                    // Fall back safely only if upload failed before insert; otherwise notify user
                    alert('Error al subir imagen: ' + (fastErr && fastErr.message ? fastErr.message : 'conexion'));
                    return;
                  } finally {
                    window.__nachoFastUploadBusy = false;
                  }
                }

                // Fallback / category upload flow
                var beforeIds = {};
                var existingCards = document.querySelectorAll('.ca-card[data-id]');
                for (var i = 0; i < existingCards.length; i++) {
                  var eid = existingCards[i].getAttribute('data-id');
                  if (eid) beforeIds[eid] = true;
                }
                var hadCards = existingCards.length > 0;
                var res;
                try {
                  res = await origAgregar.apply(this, arguments);
                } finally {
                  setTimeout(hideLoadingModalNow, 250);
                }
                try {
                  var afterCards = document.querySelectorAll('.ca-card[data-id]');
                  var newlyAddedId = null;
                  for (var j = 0; j < afterCards.length; j++) {
                    var aid = afterCards[j].getAttribute('data-id');
                    if (aid && !beforeIds[aid]) {
                      var ta = afterCards[j].querySelector('.nombre-textarea');
                      var oldVal = ta ? (ta.getAttribute('data-old') || '').trim() : '';
                      if (hadCards || !oldVal) {
                        window.__nachoNewCarIds[aid] = true;
                        newlyAddedId = aid;
                      }
                    }
                  }
                  if (newlyAddedId) {
                    persistUnsavedIds(window.__nachoNewCarIds);
                    unlockNewCarTextareas();
                    focusNewCarTextarea(newlyAddedId);
                  }
                } catch (_err) {}
                return res;
              };
            }

            if (!window.__nachoNewCarSaveHooked) {
              window.__nachoNewCarSaveHooked = true;
              document.addEventListener('click', function(e) {
                var target = e.target;
                if (!target || typeof target.closest !== 'function') return;
                var btnGuardar = target.closest('.btn-guardar');
                if (!btnGuardar) return;
                var card = btnGuardar.closest('.ca-card[data-id]');
                if (!card) return;
                var id = card.getAttribute('data-id');
                var ta = card.querySelector('.nombre-textarea');
                if (!id || !ta) return;
                var isUnnamed = card.getAttribute('data-nacho-unnamed-edit') === 'true' || isUnnamedCardTextarea(ta);
                if (!window.__nachoNewCarIds[id] && !isUnnamed) return;

                var nuevoNombre = centerParenthesesText((ta.value || '').trim().replace(/\u00A0/g, ' '), false);
                var nuevoNombreView = centerParenthesesText(nuevoNombre, true);
                if (!nuevoNombre) {
                  ta.focus();
                  return;
                }

                e.preventDefault();
                e.stopPropagation();
                e.stopImmediatePropagation();

                var cfg = getSupabaseConfig();
                if (!cfg) {
                  alert('No se pudo conectar para guardar el nombre.');
                  return;
                }
                if (btnGuardar.getAttribute('data-nacho-saving') === 'true') return;
                btnGuardar.setAttribute('data-nacho-saving', 'true');
                btnGuardar.disabled = true;

                fetch(cfg.url + '/rest/v1/ca?id=eq.' + encodeURIComponent(id), {
                  method: 'PATCH',
                  headers: {
                    'Content-Type': 'application/json',
                    'apikey': cfg.key,
                    'Authorization': 'Bearer ' + cfg.key,
                    'Prefer': 'return=minimal'
                  },
                  body: JSON.stringify({ nombre: nuevoNombre })
                }).then(function(resp) {
                  if (!resp.ok) throw new Error('HTTP ' + resp.status);
                  delete window.__nachoNewCarIds[id];
                  persistUnsavedIds(window.__nachoNewCarIds);
                  ta.dataset.old = nuevoNombreView;
                  ta.setAttribute('data-old', nuevoNombreView);
                  ta.value = nuevoNombreView;
                  ta.classList.remove('nombre-placeholder');
                  ta.classList.remove('nacho-new-car-editable');
                  restoreNormalLockedCard(card, ta);
                  dismissKeyboardForNavigation();
                  if (typeof window.__nachoInvalidateCatalogCache === 'function') {
                    window.__nachoInvalidateCatalogCache();
                  }
                  btnGuardar.classList.add('d-none');
                  showSavedModal('modalNombreExito', 'Nombre Guardado Exitosamente');
                }).catch(function(err) {
                  alert('Error al guardar: ' + (err && err.message ? err.message : 'conexion'));
                }).finally(function() {
                  btnGuardar.removeAttribute('data-nacho-saving');
                  btnGuardar.disabled = false;
                });
              }, true);
            }

            if (typeof window.guardarNombre === 'function' && !window.__nachoGuardarNombrePatched) {
              window.__nachoGuardarNombrePatched = true;
              var origGuardarNombre = window.guardarNombre;
              window.guardarNombre = function(btn) {
                try {
                  var card = btn && btn.closest ? btn.closest('.ca-card') : null;
                  var ta = card ? card.querySelector('.nombre-textarea') : null;
                  if (ta && ta.value && ta.value.indexOf('(') !== -1 && ta.value.indexOf(')') !== -1) {
                    ta.value = centerParenthesesText(ta.value, false);
                  }
                } catch (_gnErr) {}
                var res = origGuardarNombre.apply(this, arguments);
                setTimeout(normalizeCardParentheses, 200);
                return res;
              };
            }
          }

          function closeLogoModal() {
            var modal = document.getElementById(MODAL_ID);
            if (modal) modal.classList.remove('nacho-open');
          }

          function applyLogoToCardDom(carId, logoUrl) {
            var card = document.querySelector('.ca-card[data-id="' + carId + '"]');
            if (!card) return;
            var fila = card.querySelector('.logo-categoria-fila');
            var existingImg = card.querySelector('img.ca-logo');
            if (existingImg) {
              existingImg.src = logoUrl;
              existingImg.onclick = function(event) {
                event.stopPropagation();
                if (typeof window.iniciarCambioLogo === 'function') {
                  window.iniciarCambioLogo(parseInt(carId, 10) || carId, logoUrl);
                }
              };
            } else if (fila) {
              var placeholder = fila.querySelector('.ca-logo-placeholder');
              var img = document.createElement('img');
              img.className = 'ca-logo';
              img.loading = 'lazy';
              img.src = logoUrl;
              img.alt = 'Logo';
              img.title = 'Cambiar logo';
              img.onclick = function(event) {
                event.stopPropagation();
                if (typeof window.iniciarCambioLogo === 'function') {
                  window.iniciarCambioLogo(parseInt(carId, 10) || carId, logoUrl);
                }
              };
              if (placeholder && placeholder.parentElement === fila) {
                fila.replaceChild(img, placeholder);
              } else {
                fila.insertBefore(img, fila.firstChild);
              }
            }
            if (!card.querySelector('.btn-eliminar-logo') && typeof window.eliminarLogo === 'function') {
              var btnGuardar = card.querySelector('.btn-guardar');
              var btnDel = document.createElement('button');
              btnDel.className = 'btn btn-sm btn-eliminar-logo';
              btnDel.textContent = 'Eliminar Logo';
              btnDel.onclick = function() {
                window.eliminarLogo(parseInt(carId, 10) || carId, logoUrl);
              };
              if (btnGuardar && btnGuardar.parentElement === card) {
                btnGuardar.insertAdjacentElement('afterend', btnDel);
              } else {
                card.appendChild(btnDel);
              }
              if (isGlobalEditModeActive()) {
                btnDel.style.setProperty('display', 'inline-block', 'important');
              } else {
                btnDel.style.setProperty('display', 'none', 'important');
              }
            }
          }

          async function saveExistingLogoToCar(carId, logoUrl, statusEl) {
            var cfg = getSupabaseConfig();
            if (!cfg) {
              if (statusEl) {
                statusEl.textContent = 'No se pudo conectar para guardar el logo.';
                statusEl.className = 'nacho-lp-status error';
              }
              return;
            }
            if (statusEl) {
              statusEl.textContent = 'Guardando logo...';
              statusEl.className = 'nacho-lp-status';
            }
            try {
              var getResp = await fetch(
                cfg.url + '/rest/v1/ca?id=eq.' + encodeURIComponent(carId) + '&select=categoria',
                {
                  headers: {
                    'apikey': cfg.key,
                    'Authorization': 'Bearer ' + cfg.key
                  }
                }
              );
              if (!getResp.ok) throw new Error('HTTP ' + getResp.status);
              var rows = await getResp.json();
              var rawCat = (rows && rows[0]) ? rows[0].categoria : null;
              var meta = parseCategoriaMeta(rawCat);
              meta.logo = logoUrl;
              var serialized = serializeCategoriaMeta(meta);

              var patchResp = await fetch(
                cfg.url + '/rest/v1/ca?id=eq.' + encodeURIComponent(carId),
                {
                  method: 'PATCH',
                  headers: {
                    'Content-Type': 'application/json',
                    'apikey': cfg.key,
                    'Authorization': 'Bearer ' + cfg.key,
                    'Prefer': 'return=minimal'
                  },
                  body: JSON.stringify({ categoria: serialized })
                }
              );
              if (!patchResp.ok) throw new Error('HTTP ' + patchResp.status);

              applyLogoToCardDom(carId, logoUrl);
              closeLogoModal();
              showSavedModal('modalSubidaExito', 'Logo Cargado Exitosamente');
            } catch (err) {
              if (statusEl) {
                statusEl.textContent = 'Error al guardar el logo. Intenta de nuevo.';
                statusEl.className = 'nacho-lp-status error';
              }
            }
          }

          function normalizeSearchText(s) {
            var base = String(s || '').toLowerCase().replace(/\s+/g, ' ').trim();
            if (base.normalize) {
              base = base.normalize('NFD').replace(/[\u0300-\u036f]/g, '');
            } else {
              base = base
                .replace(/\u00e1/g, 'a')
                .replace(/\u00e9/g, 'e')
                .replace(/\u00ed/g, 'i')
                .replace(/\u00f3/g, 'o')
                .replace(/\u00fa/g, 'u')
                .replace(/\u00f1/g, 'n');
            }
            return base;
          }

          var LOGO_FP_CACHE_KEY = 'nacho_logo_fp_v1';

          function loadLogoFpCache() {
            try {
              var raw = localStorage.getItem(LOGO_FP_CACHE_KEY);
              if (!raw) return { etag: {}, rgb: {} };
              var parsed = JSON.parse(raw);
              if (parsed && typeof parsed === 'object') {
                return {
                  etag: parsed.etag && typeof parsed.etag === 'object' ? parsed.etag : {},
                  rgb: parsed.rgb && typeof parsed.rgb === 'object' ? parsed.rgb : {}
                };
              }
            } catch (_e) {}
            return { etag: {}, rgb: {} };
          }

          function saveLogoFpCache(cache) {
            try {
              var trimmed = { etag: {}, rgb: {} };
              var eKeys = Object.keys(cache.etag || {});
              var eStart = Math.max(0, eKeys.length - 400);
              for (var i = eStart; i < eKeys.length; i++) {
                trimmed.etag[eKeys[i]] = cache.etag[eKeys[i]];
              }
              var rKeys = Object.keys(cache.rgb || {});
              var rStart = Math.max(0, rKeys.length - 450);
              for (var j = rStart; j < rKeys.length; j++) {
                trimmed.rgb[rKeys[j]] = cache.rgb[rKeys[j]];
              }
              localStorage.setItem(LOGO_FP_CACHE_KEY, JSON.stringify(trimmed));
            } catch (_e) {}
          }

          function mergeLogoEntry(target, source) {
            if (!target || !source || target === source) return;
            if (!target.label && source.label) target.label = source.label;
            var keys = Object.keys(source.seenParts || {});
            for (var k = 0; k < keys.length; k++) {
              if (!target.seenParts[keys[k]]) {
                target.seenParts[keys[k]] = true;
              }
            }
            var existing = {};
            for (var p = 0; p < target.parts.length; p++) {
              existing[target.parts[p]] = true;
            }
            for (var q = 0; q < source.parts.length; q++) {
              var part = source.parts[q];
              if (part && !existing[part]) {
                existing[part] = true;
                target.parts.push(part);
              }
            }
          }

          function insertCloudinaryTransform(url, transform) {
            var m = String(url || '').match(/^(https?:\/\/res\.cloudinary\.com\/[^/]+\/image\/upload\/)(.*)$/i);
            if (m && m[2].indexOf(transform) !== 0 && !/^(w_\d+,h_\d+,)/.test(m[2])) {
              return m[1] + transform + '/' + m[2];
            }
            return url;
          }

          function toLogoThumbUrl(url) {
            return insertCloudinaryTransform(url, 'w_16,h_16,c_pad,b_white,f_png');
          }

          function toLogoDisplayThumbUrl(url) {
            return insertCloudinaryTransform(url, 'w_160,h_160,c_limit,q_auto,f_auto');
          }

          function encodeRgbBase64(bytes) {
            if (!bytes || !bytes.length || typeof btoa !== 'function') return '';
            var bin = '';
            for (var i = 0; i < bytes.length; i++) {
              bin += String.fromCharCode(bytes[i]);
            }
            return btoa(bin);
          }

          function decodeRgbBase64(b64) {
            if (!b64 || typeof atob !== 'function') return null;
            try {
              var bin = atob(b64);
              var arr = new Uint8Array(bin.length);
              for (var i = 0; i < bin.length; i++) {
                arr[i] = bin.charCodeAt(i);
              }
              return arr;
            } catch (_e) {
              return null;
            }
          }

          function areLogoRgbSimilar(a, b) {
            if (!a || !b || a.length !== b.length || a.length < 3) return false;
            var totalDiff = 0;
            var fgDiff = 0;
            var fgChannels = 0;
            for (var i = 0; i < a.length; i += 3) {
              var dr = Math.abs(a[i] - b[i]);
              var dg = Math.abs(a[i + 1] - b[i + 1]);
              var db = Math.abs(a[i + 2] - b[i + 2]);
              var d = dr + dg + db;
              totalDiff += d;
              var isWhiteBg =
                a[i] > 240 && a[i + 1] > 240 && a[i + 2] > 240 &&
                b[i] > 240 && b[i + 1] > 240 && b[i + 2] > 240;
              if (!isWhiteBg) {
                fgDiff += d;
                fgChannels += 3;
              }
            }
            var totalMad = totalDiff / a.length;
            var fgMad = fgChannels > 0 ? (fgDiff / fgChannels) : 0;
            return totalMad <= 8.0 && fgMad <= 18.0;
          }

          function computeLogoRgbFingerprint(url) {
            return new Promise(function(resolve) {
              var finished = false;
              function done(res) {
                if (finished) return;
                finished = true;
                resolve(res);
              }
              var timer = setTimeout(function() { done(''); }, 2500);
              try {
                var img = new Image();
                img.crossOrigin = 'anonymous';
                img.onload = function() {
                  clearTimeout(timer);
                  try {
                    var canvas = document.createElement('canvas');
                    canvas.width = 16;
                    canvas.height = 16;
                    var ctx = canvas.getContext('2d');
                    if (!ctx) { done(''); return; }
                    ctx.fillStyle = '#FFFFFF';
                    ctx.fillRect(0, 0, 16, 16);
                    ctx.drawImage(img, 0, 0, 16, 16);
                    var data = ctx.getImageData(0, 0, 16, 16).data;
                    var rgb = new Uint8Array(256 * 3);
                    for (var i = 0, j = 0; i < data.length; i += 4, j += 3) {
                      var alpha = data[i + 3] / 255;
                      rgb[j] = Math.round(data[i] * alpha + 255 * (1 - alpha));
                      rgb[j + 1] = Math.round(data[i + 1] * alpha + 255 * (1 - alpha));
                      rgb[j + 2] = Math.round(data[i + 2] * alpha + 255 * (1 - alpha));
                    }
                    done(encodeRgbBase64(rgb));
                  } catch (_c) {
                    done('');
                  }
                };
                img.onerror = function() {
                  clearTimeout(timer);
                  done('');
                };
                img.src = toLogoThumbUrl(url);
              } catch (_e) {
                clearTimeout(timer);
                done('');
              }
            });
          }

          window.__nachoLogoFpFailed = window.__nachoLogoFpFailed || {};

          function getCachedLogoRgb(cache, url) {
            if (cache.rgb && cache.rgb[url]) return cache.rgb[url];
            var etag = cache.etag && cache.etag[url];
            if (etag && cache.rgb && cache.rgb[etag]) return cache.rgb[etag];
            return '';
          }

          async function runWithConcurrency(items, limit, worker) {
            var idx = 0;
            var workers = [];
            var count = Math.min(limit, items.length);
            for (var w = 0; w < count; w++) {
              workers.push((async function() {
                while (idx < items.length) {
                  var current = idx++;
                  await worker(items[current], current);
                }
              })());
            }
            await Promise.all(workers);
          }

          function dedupeLogosByEtagAndVisual(list, cache) {
            var byEtag = {};
            var etagUnique = [];
            for (var i = 0; i < list.length; i++) {
              var item = list[i];
              var etag = cache.etag[item.url] || '';
              item._etag = etag;
              if (etag && byEtag[etag]) {
                mergeLogoEntry(byEtag[etag], item);
              } else {
                if (etag) byEtag[etag] = item;
                etagUnique.push(item);
              }
            }

            var visualUnique = [];
            for (var j = 0; j < etagUnique.length; j++) {
              var cand = etagUnique[j];
              var b64 = getCachedLogoRgb(cache, cand.url);
              var vec = b64 ? decodeRgbBase64(b64) : null;
              var merged = false;
              if (vec) {
                for (var u = 0; u < visualUnique.length; u++) {
                  if (visualUnique[u]._vec && areLogoRgbSimilar(visualUnique[u]._vec, vec)) {
                    mergeLogoEntry(visualUnique[u], cand);
                    merged = true;
                    break;
                  }
                }
              }
              if (!merged) {
                cand._vec = vec;
                visualUnique.push(cand);
              }
            }
            for (var m = 0; m < visualUnique.length; m++) {
              visualUnique[m].searchText = visualUnique[m].parts.join(' ');
            }
            return visualUnique;
          }

          async function fetchRawSavedLogos() {
            var byUrl = {};
            var list = [];
            function addEntry(u, nameText, cats) {
              var clean = (u || '').trim();
              if (!clean || !/^https?:\/\//i.test(clean)) return;
              var entry = byUrl[clean];
              if (!entry) {
                var urlSlug = '';
                try {
                  urlSlug = decodeURIComponent(clean.split('?')[0].split('/').pop() || '');
                } catch (_u) {}
                entry = {
                  url: clean,
                  parts: [],
                  seenParts: {},
                  label: ''
                };
                if (urlSlug) {
                  entry.parts.push(normalizeSearchText(urlSlug.replace(/[-_.]+/g, ' ')));
                }
                byUrl[clean] = entry;
                list.push(entry);
              }
              var n = String(nameText || '').trim();
              if (n && n.toLowerCase() !== 'sin nombre') {
                var normN = normalizeSearchText(n);
                if (normN && !entry.seenParts[normN]) {
                  entry.seenParts[normN] = true;
                  entry.parts.push(normN);
                  if (!entry.label) entry.label = n;
                }
              }
              if (Array.isArray(cats)) {
                for (var ci = 0; ci < cats.length; ci++) {
                  var normC = normalizeSearchText(String(cats[ci] || '').replace(/-/g, ' '));
                  if (normC && !entry.seenParts['c:' + normC]) {
                    entry.seenParts['c:' + normC] = true;
                    entry.parts.push(normC);
                  }
                }
              }
            }

            var loadedFromCache = false;
            try {
              var cachedCatalog = window.__nachoCatalogCache;
              if (cachedCatalog && typeof cachedCatalog.body === 'string' && cachedCatalog.body.charAt(0) === '[') {
                var cachedRows = JSON.parse(cachedCatalog.body);
                if (Array.isArray(cachedRows) && cachedRows.length > 0) {
                  for (var cr = 0; cr < cachedRows.length; cr++) {
                    var cMeta = parseCategoriaMeta(cachedRows[cr].categoria);
                    if (cMeta.logo) {
                      addEntry(cMeta.logo, cachedRows[cr].nombre, cMeta.categorias);
                    }
                  }
                  loadedFromCache = true;
                }
              }
            } catch (_cErr) {}

            if (!loadedFromCache) {
              var cfg = getSupabaseConfig();
              if (cfg) {
                try {
                  var resp = await fetch(
                    cfg.url + '/rest/v1/ca?select=id,nombre,categoria&order=id.asc',
                    {
                      headers: {
                        'apikey': cfg.key,
                        'Authorization': 'Bearer ' + cfg.key
                      }
                    }
                  );
                  if (resp.ok) {
                    var rows = await resp.json();
                    if (Array.isArray(rows)) {
                      for (var i = 0; i < rows.length; i++) {
                        var meta = parseCategoriaMeta(rows[i].categoria);
                        if (meta.logo) {
                          addEntry(meta.logo, rows[i].nombre, meta.categorias);
                        }
                      }
                    }
                  }
                } catch (_e) {}
              }
            }

            var domLogos = document.querySelectorAll('img.ca-logo');
            for (var d = 0; d < domLogos.length; d++) {
              var domUrl = domLogos[d].getAttribute('src') || domLogos[d].src;
              var domName = '';
              var domCats = [];
              var domCard = typeof domLogos[d].closest === 'function' ? domLogos[d].closest('.ca-card') : null;
              if (domCard) {
                var ta = domCard.querySelector('.nombre-textarea');
                if (ta) domName = ta.value || ta.getAttribute('data-old') || '';
                var chips = domCard.querySelectorAll('.categoria-chip');
                for (var ch = 0; ch < chips.length; ch++) {
                  if (chips[ch].textContent) domCats.push(chips[ch].textContent);
                }
              }
              addEntry(domUrl, domName, domCats);
            }
            return list;
          }

          async function fingerprintMissingLogos(rawList, cache, onProgress) {
            var failed = window.__nachoLogoFpFailed || (window.__nachoLogoFpFailed = {});
            var needRgb = [];
            for (var ri = 0; ri < rawList.length; ri++) {
              var u = rawList[ri].url;
              if (!getCachedLogoRgb(cache, u) && !failed[u]) {
                needRgb.push(rawList[ri]);
              }
            }
            if (!needRgb.length) return false;

            var cacheDirty = false;
            var doneRgb = 0;
            if (typeof onProgress === 'function') {
              onProgress(doneRgb, needRgb.length);
            }
            await runWithConcurrency(needRgb, 16, async function(item) {
              var b64 = await computeLogoRgbFingerprint(item.url);
              if (b64) {
                cache.rgb[item.url] = b64;
                cacheDirty = true;
              } else {
                failed[item.url] = true;
              }
              doneRgb++;
              if (typeof onProgress === 'function' && (doneRgb % 12 === 0 || doneRgb === needRgb.length)) {
                onProgress(doneRgb, needRgb.length);
              }
            });
            if (cacheDirty) saveLogoFpCache(cache);
            return cacheDirty;
          }

          function openLogoPickerModal(carId, currentLogo, fileInput, origInputClick) {
            ensureStyles();
            var old = document.getElementById(MODAL_ID);
            if (old && old.parentElement) old.parentElement.removeChild(old);

            var overlay = document.createElement('div');
            overlay.id = MODAL_ID;

            var card = document.createElement('div');
            card.className = 'nacho-lp-card';

            var header = document.createElement('div');
            header.className = 'nacho-lp-header';

            var title = document.createElement('h3');
            title.className = 'nacho-lp-title';
            title.textContent = currentLogo ? 'Cambiar Logo' : 'Agregar Logo';

            var closeBtn = document.createElement('button');
            closeBtn.type = 'button';
            closeBtn.className = 'nacho-lp-close';
            closeBtn.setAttribute('aria-label', 'Cerrar');
            closeBtn.textContent = '×';
            closeBtn.onclick = closeLogoModal;

            header.appendChild(title);
            header.appendChild(closeBtn);

            var body = document.createElement('div');
            body.className = 'nacho-lp-body';

            function renderMainChoices() {
              body.innerHTML = '';
              title.textContent = currentLogo ? 'Cambiar Logo' : 'Agregar Logo';

              var hint = document.createElement('p');
              hint.className = 'nacho-lp-meta';
              hint.textContent = 'Elige cómo deseas asignar el logo';

              var btnGallery = document.createElement('button');
              btnGallery.type = 'button';
              btnGallery.className = 'nacho-lp-btn nacho-lp-btn-gallery';
              btnGallery.textContent = 'Adjuntar desde galería';
              btnGallery.onclick = function() {
                closeLogoModal();
                window.__nachoBypassLogoInterceptor = true;
                try {
                  origInputClick.call(fileInput);
                } finally {
                  window.__nachoBypassLogoInterceptor = false;
                }
              };

              var btnSaved = document.createElement('button');
              btnSaved.type = 'button';
              btnSaved.className = 'nacho-lp-btn nacho-lp-btn-saved';
              btnSaved.textContent = 'Inspeccionar logos guardados';
              btnSaved.onclick = renderSavedLogosView;

              body.appendChild(hint);
              body.appendChild(btnGallery);
              body.appendChild(btnSaved);
            }

            async function renderSavedLogosView() {
              body.innerHTML = '';
              title.textContent = 'Logos guardados';

              var btnBack = document.createElement('button');
              btnBack.type = 'button';
              btnBack.className = 'nacho-lp-btn nacho-lp-btn-back';
              btnBack.textContent = '← Volver';
              btnBack.onclick = renderMainChoices;

              var searchWrap = document.createElement('div');
              searchWrap.className = 'nacho-lp-search-wrap';

              var searchInput = document.createElement('input');
              searchInput.type = 'search';
              searchInput.className = 'nacho-lp-search';
              searchInput.placeholder = 'Buscar logo (ej: Toyota)...';
              searchInput.setAttribute('aria-label', 'Buscar logo guardado');
              searchInput.setAttribute('autocomplete', 'off');
              searchInput.setAttribute('autocapitalize', 'off');
              searchInput.setAttribute('spellcheck', 'false');

              var clearBtn = document.createElement('button');
              clearBtn.type = 'button';
              clearBtn.className = 'nacho-lp-search-clear';
              clearBtn.setAttribute('aria-label', 'Limpiar búsqueda');
              clearBtn.textContent = '×';

              searchWrap.appendChild(searchInput);
              searchWrap.appendChild(clearBtn);

              var status = document.createElement('p');
              status.className = 'nacho-lp-status';
              status.textContent = 'Cargando logos guardados...';

              body.appendChild(btnBack);
              body.appendChild(searchWrap);
              body.appendChild(status);

              var rawLogos = await fetchRawSavedLogos();
              if (!body || !body.isConnected || !status.isConnected) return;
              if (!rawLogos.length) {
                searchWrap.style.display = 'none';
                status.textContent = 'Aún no hay logos guardados en otros carros.';
                return;
              }

              var cache = loadLogoFpCache();
              var logos = dedupeLogosByEtagAndVisual(rawLogos, cache);

              var grid = document.createElement('div');
              grid.className = 'nacho-lp-grid';
              body.appendChild(grid);

              var dedupeStatusSuffix = '';

              function renderFilteredGrid(rawQuery) {
                var qRaw = String(rawQuery || '').trim();
                var qNorm = normalizeSearchText(qRaw);
                var tokens = qNorm ? qNorm.split(' ').filter(Boolean) : [];
                if (clearBtn.classList) {
                  if (qRaw) clearBtn.classList.add('nacho-visible');
                  else clearBtn.classList.remove('nacho-visible');
                }

                var matched = [];
                for (var i = 0; i < logos.length; i++) {
                  var entry = logos[i];
                  var ok = true;
                  for (var t = 0; t < tokens.length; t++) {
                    if (entry.searchText.indexOf(tokens[t]) === -1) {
                      ok = false;
                      break;
                    }
                  }
                  if (ok) matched.push(entry);
                }

                grid.innerHTML = '';
                if (!matched.length) {
                  status.className = 'nacho-lp-status';
                  status.textContent = 'No se encontraron logos para "' + qRaw + '".';
                  return;
                }

                status.className = 'nacho-lp-meta';
                if (tokens.length) {
                  status.textContent = matched.length + (matched.length === 1 ? ' coincidencia de ' : ' coincidencias de ') + logos.length + ' logos' + dedupeStatusSuffix;
                } else {
                  status.textContent = logos.length + (logos.length === 1 ? ' logo único disponible' : ' logos únicos disponibles') + dedupeStatusSuffix;
                }

                for (var j = 0; j < matched.length; j++) {
                  (function(entry) {
                    var item = document.createElement('button');
                    item.type = 'button';
                    item.className = 'nacho-lp-item';
                    item.setAttribute('aria-label', entry.label ? ('Usar logo: ' + entry.label) : 'Usar logo guardado');
                    if (entry.label) item.title = entry.label;
                    var img = document.createElement('img');
                    img.src = toLogoDisplayThumbUrl(entry.url);
                    img.alt = entry.label || 'Logo guardado';
                    img.loading = 'lazy';
                    img.decoding = 'async';
                    item.appendChild(img);
                    item.onclick = function() {
                      saveExistingLogoToCar(carId, entry.url, status);
                    };
                    grid.appendChild(item);
                  })(matched[j]);
                }
              }

              searchInput.addEventListener('input', function() {
                renderFilteredGrid(searchInput.value);
              });
              clearBtn.onclick = function() {
                searchInput.value = '';
                renderFilteredGrid('');
                try { searchInput.focus(); } catch (_e) {}
              };

              // Render immediately using cached fingerprints (zero blank wait)
              renderFilteredGrid('');

              // Fingerprint any new/uncached logos in the background and collapse duplicates smoothly
              var prevCount = logos.length;
              var updatedCache = await fingerprintMissingLogos(rawLogos, cache, function(done, total) {
                if (!status || !status.isConnected) return;
                dedupeStatusSuffix = ' · quitando repetidos (' + done + '/' + total + ')';
                if (!searchInput.value) {
                  status.textContent = logos.length + (logos.length === 1 ? ' logo disponible' : ' logos disponibles') + dedupeStatusSuffix;
                }
              });
              dedupeStatusSuffix = '';
              if (!body || !body.isConnected || !status.isConnected) return;
              if (updatedCache) {
                logos = dedupeLogosByEtagAndVisual(rawLogos, cache);
                if (logos.length !== prevCount) {
                  renderFilteredGrid(searchInput.value);
                } else {
                  status.textContent = logos.length + (logos.length === 1 ? ' logo único disponible' : ' logos únicos disponibles');
                }
              } else {
                status.textContent = logos.length + (logos.length === 1 ? ' logo único disponible' : ' logos únicos disponibles');
              }
            }

            overlay.addEventListener('click', function(ev) {
              if (ev.target === overlay) closeLogoModal();
            });

            renderMainChoices();
            card.appendChild(header);
            card.appendChild(body);
            overlay.appendChild(card);
            document.body.appendChild(overlay);
            overlay.classList.add('nacho-open');
          }

          function installLogoPicker() {
            if (typeof window.iniciarCambioLogo === 'function' && !window.__nachoLogoFnPatched) {
              window.__nachoLogoFnPatched = true;
              var origLogoFn = window.iniciarCambioLogo;
              window.iniciarCambioLogo = function(id, logoActual) {
                window.__nachoPendingLogoCardId = id;
                window.__nachoPendingLogoUrl = logoActual || '';
                return origLogoFn.apply(this, arguments);
              };
            }

            if (!window.__nachoLogoInputHooked) {
              window.__nachoLogoInputHooked = true;
              var origInputClick = HTMLInputElement.prototype.click;
              HTMLInputElement.prototype.click = function() {
                if (
                  !window.__nachoBypassLogoInterceptor &&
                  window.__nachoPendingLogoCardId !== null &&
                  this &&
                  this.tagName === 'INPUT' &&
                  this.type === 'file'
                ) {
                  var pendingId = window.__nachoPendingLogoCardId;
                  var pendingLogo = window.__nachoPendingLogoUrl;
                  window.__nachoPendingLogoCardId = null;
                  window.__nachoPendingLogoUrl = '';
                  openLogoPickerModal(pendingId, pendingLogo, this, origInputClick);
                  return;
                }
                return origInputClick.apply(this, arguments);
              };

              var modalPwd = document.getElementById('modalPassword');
              if (modalPwd && !modalPwd.getAttribute('data-nacho-logo-clear-bound')) {
                modalPwd.setAttribute('data-nacho-logo-clear-bound', 'true');
                modalPwd.addEventListener('hidden.bs.modal', function() {
                  window.__nachoPendingLogoCardId = null;
                  window.__nachoPendingLogoUrl = '';
                });
              }
            }
          }

          function installScrollToTopGuard() {
            if (window.__nachoScrollGuardInstalled) return;
            window.__nachoScrollGuardInstalled = true;
            window.__nachoBlockAutoTopUntil = 0;

            var origScrollTo = window.scrollTo;
            if (typeof origScrollTo === 'function') {
              window.scrollTo = function(arg0, arg1) {
                var targetTop = null;
                if (typeof arg0 === 'object' && arg0 !== null && typeof arg0.top === 'number') {
                  targetTop = arg0.top;
                } else if (typeof arg1 === 'number') {
                  targetTop = arg1;
                }
                if (targetTop === 0 && Date.now() < (window.__nachoBlockAutoTopUntil || 0)) {
                  return;
                }
                return origScrollTo.apply(this, arguments);
              };
            }

            /* Clear guard on intentional top/navigation buttons; activate guard on Ir al Final */
            document.addEventListener('click', function(e) {
              var t = e.target;
              if (!t || typeof t.closest !== 'function') return;
              if (t.closest('#btnAbajo')) {
                window.__nachoBlockAutoTopUntil = Date.now() + 1200;
                return;
              }
              if (t.closest('#btnArriba, #btnPaginaPrincipal, #btnVistaGeneral')) {
                window.__nachoBlockAutoTopUntil = 0;
              }
            }, true);

            /* Also prevent stale 120ms scrollTo(0) if user already started swiping down */
            document.addEventListener('touchstart', function() {
              if ((window.scrollY || 0) > 40) {
                window.__nachoBlockAutoTopUntil = Date.now() + 600;
              }
            }, { passive: true });
            document.addEventListener('touchmove', function() {
              if ((window.scrollY || 0) > 40) {
                window.__nachoBlockAutoTopUntil = Date.now() + 600;
              }
            }, { passive: true });
          }

          function installInstantCatalogCache() {
            if (window.__nachoCatalogCacheInstalled) return;
            if (typeof window.fetch !== 'function' || typeof Response === 'undefined') return;
            window.__nachoCatalogCacheInstalled = true;

            var origFetch = window.fetch;
            var STALE_MS = 20000;
            window.__nachoCatalogCache = window.__nachoCatalogCache || null;
            window.__nachoCatalogWarming = false;
            window.__nachoCatalogVersion = 0;

            function getReqUrl(input) {
              if (typeof input === 'string') return input;
              if (input && typeof input.url === 'string') return input.url;
              return '';
            }

            function getReqMethod(input, init) {
              if (init && init.method) return String(init.method).toUpperCase();
              if (input && input.method) return String(input.method).toUpperCase();
              return 'GET';
            }

            function isCatalogReadUrl(url) {
              if (!url || url.indexOf('/rest/v1/ca') === -1) return false;
              if (url.indexOf('id=eq.') !== -1) return false;
              if (url.indexOf('select=*') === -1) return false;
              if (url.indexOf('limit=1') !== -1) return false;
              return true;
            }

            function isCatalogWriteUrl(url, method) {
              return url && url.indexOf('/rest/v1/ca') !== -1 && (method === 'POST' || method === 'PATCH' || method === 'DELETE' || method === 'PUT');
            }

            function saveResponseToCache(resp, expectedVersion) {
              try {
                if (!resp || !resp.ok || expectedVersion !== window.__nachoCatalogVersion) return;
                var ct = resp.headers && resp.headers.get ? (resp.headers.get('content-type') || 'application/json') : 'application/json';
                var cr = resp.headers && resp.headers.get ? resp.headers.get('content-range') : null;
                resp.clone().text().then(function(bodyText) {
                  if (expectedVersion !== window.__nachoCatalogVersion) return;
                  if (bodyText && bodyText.charAt(0) === '[') {
                    window.__nachoCatalogCache = {
                      body: bodyText,
                      contentType: ct,
                      contentRange: cr,
                      at: Date.now()
                    };
                  }
                }).catch(function() {});
              } catch (_e) {}
            }

            function makeCachedResponse(entry) {
              var headers = { 'Content-Type': entry.contentType || 'application/json; charset=utf-8' };
              if (entry.contentRange) headers['Content-Range'] = entry.contentRange;
              return new Response(entry.body, {
                status: 200,
                statusText: 'OK',
                headers: headers
              });
            }

            function backgroundRefresh(input, init) {
              if (window.__nachoCatalogWarming) return;
              window.__nachoCatalogWarming = true;
              var ver = window.__nachoCatalogVersion;
              Promise.resolve().then(function() {
                return origFetch.call(window, input, init);
              }).then(function(resp) {
                saveResponseToCache(resp, ver);
              }).catch(function() {}).finally(function() {
                window.__nachoCatalogWarming = false;
              });
            }

            function warmCatalogCache() {
              if (window.__nachoCatalogCache || window.__nachoCatalogWarming) return;
              var cfg = getSupabaseConfig();
              if (!cfg || !cfg.url || !cfg.key) return;
              var url = cfg.url + '/rest/v1/ca?select=*&order=id.asc';
              backgroundRefresh(url, {
                method: 'GET',
                headers: {
                  'apikey': cfg.key,
                  'Authorization': 'Bearer ' + cfg.key
                }
              });
            }

            var warmDebounceTimer = null;
            function scheduleWarmCatalogCache(delayMs) {
              if (warmDebounceTimer) clearTimeout(warmDebounceTimer);
              warmDebounceTimer = setTimeout(function() {
                warmDebounceTimer = null;
                warmCatalogCache();
              }, delayMs || 900);
            }

            // Consume one-shot fresh catalog saved right before reload (after Ubicar -> OK or Default)
            try {
              var freshRaw = window.sessionStorage ? window.sessionStorage.getItem('nacho_fresh_catalog_v1') : null;
              if (freshRaw) {
                window.sessionStorage.removeItem('nacho_fresh_catalog_v1');
                var freshObj = JSON.parse(freshRaw);
                if (freshObj && typeof freshObj.body === 'string' && freshObj.body.charAt(0) === '[' && (Date.now() - (freshObj.at || 0) < 15000)) {
                  window.__nachoCatalogCache = {
                    body: freshObj.body,
                    contentType: 'application/json; charset=utf-8',
                    at: Date.now()
                  };
                }
              }
            } catch (_fcErr) {}

            window.__nachoInvalidateCatalogCache = function() {
              window.__nachoCatalogVersion++;
              window.__nachoCatalogCache = null;
              window.__nachoCatalogWarming = false;
              scheduleWarmCatalogCache(900);
            };

            window.__nachoSetCatalogCacheRows = function(rows) {
              if (!Array.isArray(rows) || !rows.length) return false;
              window.__nachoCatalogVersion++;
              window.__nachoCatalogWarming = false;
              window.__nachoCatalogCache = {
                body: JSON.stringify(rows),
                contentType: 'application/json; charset=utf-8',
                at: Date.now()
              };
              return true;
            };

            window.fetch = function(input, init) {
              var url = getReqUrl(input);
              var method = getReqMethod(input, init);

              if (isCatalogWriteUrl(url, method)) {
                window.__nachoCatalogVersion++;
                window.__nachoCatalogCache = null;
                window.__nachoCatalogWarming = false;
                return origFetch.apply(this, arguments).then(function(resp) {
                  scheduleWarmCatalogCache(1000);
                  return resp;
                });
              }

              if (method === 'GET' && isCatalogReadUrl(url)) {
                var entry = window.__nachoCatalogCache;
                if (entry && entry.body) {
                  if (Date.now() - entry.at > STALE_MS) {
                    backgroundRefresh(input, init);
                  }
                  return Promise.resolve(makeCachedResponse(entry));
                }
                var ver = window.__nachoCatalogVersion;
                return origFetch.apply(this, arguments).then(function(resp) {
                  saveResponseToCache(resp, ver);
                  return resp;
                });
              }

              return origFetch.apply(this, arguments);
            };

            /* Also clear cache when a new car name is saved or a logo is changed via our own hooks */
            scheduleWarmCatalogCache(1000);
          }

          function installGlobalButtonPressFeedback() {
            if (window.__nachoPressFeedbackInstalled) return;
            window.__nachoPressFeedbackInstalled = true;

            var BTN_SEL = 'button, .btn, [role="button"], [role="menuitem"], label.btn, a.btn, .dropdown-item, .dropdown-item-cat, .btn-cat-nombre, .btn-editar-categoria-item, .btn-carrusel, .ca-logo, .ca-logo-placeholder, .btn-papelera-imagen, .btn-preview-general, .check-mantener-vista, .lens-trigger, #nacho-android-update-btn, .nacho-lp-btn, .nacho-lp-item, .nacho-lp-close, .nacho-lp-search-clear';
            var activeEl = null;
            var timerEl = null;
            var anyPressed = false;
            var pressedAt = 0;
            var startX = 0;
            var startY = 0;
            var releaseTimer = null;
            var safetyTimer = null;

            function togglePressedClass(el, add) {
              if (!el || !el.classList) return;
              window.__nachoPressMutating = true;
              try {
                if (add) {
                  el.classList.add('nacho-pressed');
                } else {
                  el.classList.remove('nacho-pressed');
                }
              } finally {
                window.__nachoPressMutating = false;
              }
            }

            function clearSafetyTimer() {
              if (safetyTimer) {
                clearTimeout(safetyTimer);
                safetyTimer = null;
              }
            }

            function clearReleaseTimer(removeClass) {
              if (releaseTimer) {
                clearTimeout(releaseTimer);
                releaseTimer = null;
              }
              if (timerEl) {
                if (removeClass) togglePressedClass(timerEl, false);
                timerEl = null;
              }
            }

            function forceClearAllPressed(skipFastReturn) {
              if (!skipFastReturn && !anyPressed && !activeEl && !timerEl) return;
              anyPressed = false;
              clearSafetyTimer();
              clearReleaseTimer(true);
              if (activeEl) {
                togglePressedClass(activeEl, false);
                activeEl = null;
              }
              var stuck = document.querySelectorAll('.nacho-pressed');
              if (stuck.length) {
                window.__nachoPressMutating = true;
                try {
                  for (var i = 0; i < stuck.length; i++) {
                    stuck[i].classList.remove('nacho-pressed');
                  }
                } finally {
                  window.__nachoPressMutating = false;
                }
              }
            }

            function forceClearScroll() {
              forceClearAllPressed(false);
            }

            function forceClearStrict() {
              forceClearAllPressed(true);
            }

            function clearPressed(immediate) {
              clearSafetyTimer();
              clearReleaseTimer(true);
              if (!activeEl) {
                forceClearAllPressed(true);
                return;
              }
              var el = activeEl;
              activeEl = null;
              var elapsed = Date.now() - pressedAt;
              if (!immediate && elapsed < 50) {
                timerEl = el;
                releaseTimer = setTimeout(function() {
                  releaseTimer = null;
                  togglePressedClass(el, false);
                  if (timerEl === el) timerEl = null;
                  if (!activeEl) anyPressed = false;
                }, 50 - elapsed);
              } else {
                togglePressedClass(el, false);
                anyPressed = false;
              }
            }

            function findPressable(target) {
              if (!target || typeof target.closest !== 'function') return null;
              var el = target.closest(BTN_SEL);
              if (!el || el.disabled || (el.getAttribute && el.getAttribute('aria-disabled') === 'true')) {
                return null;
              }
              if (el.id === 'btnPaginaPrincipal' || el.id === 'btnVistaGeneral' || (el.classList && el.classList.contains('btn-vista'))) {
                return null;
              }
              return el;
            }

            function setPressed(el, x, y) {
              forceClearAllPressed(true);
              anyPressed = true;
              activeEl = el;
              pressedAt = Date.now();
              startX = x || 0;
              startY = y || 0;
              togglePressedClass(el, true);
              safetyTimer = setTimeout(forceClearStrict, 280);
            }

            document.addEventListener('touchstart', function(e) {
              var el = findPressable(e.target);
              if (!el) return;
              var t = e.touches && e.touches[0];
              setPressed(el, t ? t.clientX : 0, t ? t.clientY : 0);
            }, { passive: true, capture: true });

            document.addEventListener('touchmove', function(e) {
              if (!activeEl) return;
              var t = e.touches && e.touches[0];
              if (!t) return;
              if (Math.abs(t.clientX - startX) > 10 || Math.abs(t.clientY - startY) > 10) {
                forceClearStrict();
              }
            }, { passive: true, capture: true });

            document.addEventListener('touchend', function() { clearPressed(false); }, { passive: true, capture: true });
            document.addEventListener('touchcancel', forceClearStrict, { passive: true, capture: true });
            document.addEventListener('click', function(e) {
              var target = e && e.target;
              var vistaBtn = target && typeof target.closest === 'function' ? target.closest('#btnPaginaPrincipal, #btnVistaGeneral') : null;
              if (vistaBtn) {
                forceClearStrict();
                if (typeof vistaBtn.blur === 'function') vistaBtn.blur();
                setTimeout(function() {
                  forceClearStrict();
                  if (typeof vistaBtn.blur === 'function') vistaBtn.blur();
                }, 120);
                return;
              }
              setTimeout(forceClearStrict, 55);
            }, { passive: true, capture: true });
            document.addEventListener('pointerdown', function(e) {
              if (e.pointerType === 'touch') return;
              var el = findPressable(e.target);
              if (!el) return;
              setPressed(el, e.clientX, e.clientY);
            }, { passive: true, capture: true });
            document.addEventListener('pointerup', function(e) {
              if (e.pointerType === 'touch') return;
              clearPressed(false);
            }, { passive: true, capture: true });
            document.addEventListener('pointercancel', forceClearStrict, { passive: true, capture: true });
            window.addEventListener('scroll', forceClearScroll, { passive: true });
            window.addEventListener('blur', forceClearStrict);
            window.addEventListener('popstate', forceClearStrict);
            window.addEventListener('hashchange', forceClearStrict);
            document.addEventListener('visibilitychange', function() {
              if (document.hidden) forceClearStrict();
            });
            var bsEvents = ['show.bs.modal', 'shown.bs.modal', 'hide.bs.modal', 'show.bs.dropdown', 'shown.bs.dropdown', 'hide.bs.dropdown', 'hidden.bs.dropdown'];
            for (var bi = 0; bi < bsEvents.length; bi++) {
              document.addEventListener(bsEvents[bi], forceClearStrict, true);
            }
          }

          function escapeHtmlForSearch(s) {
            return String(s || '')
              .replace(/&/g, '&amp;')
              .replace(/</g, '&lt;')
              .replace(/>/g, '&gt;')
              .replace(/"/g, '&quot;');
          }

          function buildSearchHighlightHtml(text, term) {
            var s = String(text || '');
            var t = String(term || '');
            if (!t) return escapeHtmlForSearch(s);
            var lowerS = s.toLowerCase();
            var lowerT = t.toLowerCase();
            var out = '';
            var pos = 0;
            var idx;
            while ((idx = lowerS.indexOf(lowerT, pos)) !== -1) {
              out += escapeHtmlForSearch(s.slice(pos, idx));
              out += '<span class="nacho-hl-red">' + escapeHtmlForSearch(s.slice(idx, idx + t.length)) + '</span>';
              pos = idx + t.length;
            }
            out += escapeHtmlForSearch(s.slice(pos));
            return out;
          }

          function updateSearchClearVisibility() {
            var wrap = document.getElementById('nachoSearchInputWrap');
            var input = document.getElementById('inputBuscar');
            if (!wrap || !input) return;
            var isFocused = (document.activeElement === input);
            var hasText = String(input.value || '').length > 0;
            if (isFocused || hasText) {
              wrap.classList.add('nacho-show-clear');
            } else {
              wrap.classList.remove('nacho-show-clear');
            }
          }

          function getActiveLensTerm() {
            if (window.__nachoLastLensSearch) return window.__nachoLastLensSearch;
            var p = document.getElementById('textoLensPersistente');
            if (p && p.textContent) {
              var m = p.textContent.match(/Texto confirmado:\s*(.+)$/i);
              if (m && m[1]) return m[1].trim();
            }
            return '';
          }

          function syncSearchRedHighlights() {
            var globalEdit = isGlobalEditModeActive();
            var input = document.getElementById('inputBuscar');
            var inputVal = input ? String(input.value || '').trim() : '';
            var tas = document.querySelectorAll('#ca-container:not(.vista-general) .nombre-textarea');
            var anyMatch = false;

            for (var i = 0; i < tas.length; i++) {
              var ta = tas[i];
              var st = ta.getAttribute('style') || '';
              var isLens = ta.classList.contains('busqueda-lens');
              var isYellow = /#fff5f5|rgb\(\s*255\s*,\s*245\s*,\s*245\s*\)/i.test(st);
              var isMatch = isLens || isYellow;
              var card = ta.closest ? ta.closest('.ca-card') : null;
              var isUnnamed = !!(card && card.getAttribute('data-nacho-unnamed-edit') === 'true');
              var existingHl = (ta.nextElementSibling && ta.nextElementSibling.classList && ta.nextElementSibling.classList.contains('nacho-search-hl-name'))
                ? ta.nextElementSibling
                : null;

              if (isMatch) anyMatch = true;

              if (!isMatch || globalEdit || document.activeElement === ta || isUnnamed) {
                if (ta.classList.contains('nacho-hl-hidden')) ta.classList.remove('nacho-hl-hidden');
                if (existingHl && existingHl.parentElement) existingHl.parentElement.removeChild(existingHl);
                continue;
              }

              var term = isLens ? getActiveLensTerm() : (window.__nachoLastManualSearch || inputVal);
              if (!term) {
                if (ta.classList.contains('nacho-hl-hidden')) ta.classList.remove('nacho-hl-hidden');
                if (existingHl && existingHl.parentElement) existingHl.parentElement.removeChild(existingHl);
                continue;
              }

              var text = centerParenthesesText(String(ta.value || ''), true);
              var key = (isLens ? 'L:' : 'M:') + term + '|' + text;
              if (existingHl && existingHl.getAttribute('data-nacho-hl-key') === key) {
                if (!ta.classList.contains('nacho-hl-hidden')) ta.classList.add('nacho-hl-hidden');
                continue;
              }

              var hl = existingHl;
              if (!hl) {
                hl = document.createElement('div');
                hl.className = 'nacho-search-hl-name' + (isLens ? ' busqueda-lens' : '');
                if (ta.parentNode) {
                  ta.parentNode.insertBefore(hl, ta.nextSibling);
                }
              } else {
                hl.className = 'nacho-search-hl-name' + (isLens ? ' busqueda-lens' : '');
              }
              hl.setAttribute('data-nacho-hl-key', key);
              hl.innerHTML = buildSearchHighlightHtml(text, term);
              if (!ta.classList.contains('nacho-hl-hidden')) ta.classList.add('nacho-hl-hidden');
            }

            if (!anyMatch) {
              var resEl = document.getElementById('resultadoBusqueda');
              var resTxt = resEl ? String(resEl.textContent || '').trim().toLowerCase() : '';
              var resHidden = !resEl || window.getComputedStyle(resEl).display === 'none';
              if (resHidden || resTxt === 'general') {
                window.__nachoLastManualSearch = '';
                window.__nachoLastLensSearch = '';
              }
            } else if (!window.__nachoUserTypedSearch && document.querySelector('#ca-container .nombre-textarea.busqueda-lens')) {
              var curInput = input ? String(input.value || '').trim() : '';
              if (curInput) {
                if (!window.__nachoLastLensSearch) window.__nachoLastLensSearch = curInput;
                input.value = '';
                updateSearchClearVisibility();
              }
            }
          }

          function installSearchClearAndLensFixes() {
            var input = document.getElementById('inputBuscar');
            if (input && !document.getElementById('nachoSearchInputWrap') && input.parentElement) {
              var wrap = document.createElement('div');
              wrap.id = 'nachoSearchInputWrap';
              input.parentElement.insertBefore(wrap, input);
              wrap.appendChild(input);

              var clearBtn = document.createElement('button');
              clearBtn.id = 'nacho-search-clear-btn';
              clearBtn.type = 'button';
              clearBtn.setAttribute('aria-label', 'Borrar búsqueda');
              clearBtn.textContent = '\u00d7';
              clearBtn.addEventListener('mousedown', function(e) {
                e.preventDefault();
              });
              clearBtn.addEventListener('click', function(e) {
                e.preventDefault();
                e.stopPropagation();
                input.value = '';
                window.__nachoUserTypedSearch = false;
                window.__nachoLastManualSearch = '';
                window.__nachoLastLensSearch = '';
                if (typeof window.__nachoHideSearchSuggest === 'function') window.__nachoHideSearchSuggest();
                try { input.dispatchEvent(new Event('input', { bubbles: true })); } catch (_ev) {}
                updateSearchClearVisibility();
                var lensBanner = document.getElementById('textoLensPersistente');
                if (lensBanner) {
                  lensBanner.textContent = '';
                  lensBanner.classList.add('d-none');
                }
                var inSelection = !!document.querySelector('.ca-card-seleccion, #btnGuardarSeleccionn, #btnCancelarSeleccion');
                if (!inSelection && typeof window.irVistaPrincipal === 'function') {
                  var btnAtrasWrap = document.getElementById('contenedorBotonAtras');
                  var atrasShown = !!(btnAtrasWrap && window.getComputedStyle(btnAtrasWrap).display !== 'none');
                  var resNode = document.getElementById('resultadoBusqueda');
                  var resLabel = resNode ? String(resNode.textContent || '').trim().toLowerCase() : '';
                  var hasSearchCards = !!document.querySelector('#ca-container .nacho-search-hl-name, #ca-container .nombre-textarea.busqueda-lens, #ca-container .nombre-textarea[style*="#fff5f5"], #ca-container .nombre-textarea[style*="rgb(255, 245, 245)"]');
                  if (hasSearchCards || atrasShown || (resLabel && resLabel !== 'general')) {
                    dismissKeyboardForNavigation();
                    window.irVistaPrincipal();
                    return;
                  }
                }
                try { input.focus(); } catch (_f) {}
              });
              wrap.appendChild(clearBtn);
            }

            if (input && !window.__nachoSearchClearBound) {
              window.__nachoSearchClearBound = true;
              input.addEventListener('focus', updateSearchClearVisibility);
              input.addEventListener('blur', function() {
                setTimeout(updateSearchClearVisibility, 120);
              });
              input.addEventListener('input', function(e) {
                if (e && e.isTrusted) {
                  window.__nachoUserTypedSearch = true;
                }
                updateSearchClearVisibility();
              });
            }

            var btnLens = document.getElementById('btnLensCamara');
            var searchWrap = document.getElementById('nachoSearchInputWrap');
            if (btnLens && searchWrap && btnLens.parentElement !== searchWrap) {
              searchWrap.appendChild(btnLens);
            }
            if (btnLens && !btnLens.getAttribute('data-nacho-lens-bound')) {
              btnLens.setAttribute('data-nacho-lens-bound', 'true');
              btnLens.addEventListener('click', function() {
                window.__nachoUserTypedSearch = false;
                window.__nachoLensOpenedAt = Date.now();
                window.__nachoLastLensSearch = '';
              }, true);
            }

            var panelLens = document.getElementById('panelLens');
            if (panelLens && !window.__nachoLensPanelObserver && typeof MutationObserver === 'function') {
              var wasOpen = !panelLens.classList.contains('d-none');
              window.__nachoLensPanelObserver = new MutationObserver(function() {
                var isOpenNow = !panelLens.classList.contains('d-none');
                if (wasOpen && !isOpenNow) {
                  var inp = document.getElementById('inputBuscar');
                  if (inp && !window.__nachoUserTypedSearch) {
                    var leftover = String(inp.value || '').trim();
                    if (leftover && !window.__nachoLastLensSearch) {
                      window.__nachoLastLensSearch = leftover;
                    }
                    if (leftover) {
                      inp.value = '';
                      updateSearchClearVisibility();
                    }
                  }
                  setTimeout(syncSearchRedHighlights, 60);
                }
                wasOpen = isOpenNow;
              });
              window.__nachoLensPanelObserver.observe(panelLens, { attributes: true, attributeFilter: ['class'] });
            }

            updateSearchClearVisibility();
          }

          function installEmptySearchGuard() {
            function isSelectionModeActive() {
              return !!document.querySelector('.ca-card-seleccion, #btnGuardarSeleccionn, #btnCancelarSeleccion');
            }

            function shouldBlockEmptySearch() {
              var input = document.getElementById('inputBuscar');
              var val = input ? String(input.value || '').trim() : '';
              return !val && !isSelectionModeActive();
            }

            if (typeof window.buscarCA === 'function' && !window.__nachoBuscarFnPatched) {
              window.__nachoBuscarFnPatched = true;
              var origBuscarCA = window.buscarCA;
              window.buscarCA = function() {
                if (shouldBlockEmptySearch()) {
                  return;
                }
                if (typeof window.__nachoHideSearchSuggest === 'function') window.__nachoHideSearchSuggest();
                dismissKeyboardForNavigation();
                var input = document.getElementById('inputBuscar');
                var valBefore = input ? String(input.value || '').trim() : '';
                var panelLens = document.getElementById('panelLens');
                var lensOpen = !!(panelLens && !panelLens.classList.contains('d-none'));
                var fromLens = lensOpen || (!window.__nachoUserTypedSearch && !!valBefore && (Date.now() - (window.__nachoLensOpenedAt || 0) < 120000));

                if (fromLens && valBefore) {
                  window.__nachoLastLensSearch = valBefore;
                  window.__nachoLastSearchKind = 'lens';
                } else if (valBefore) {
                  window.__nachoLastManualSearch = valBefore;
                  window.__nachoLastSearchKind = 'manual';
                }

                var result = origBuscarCA.apply(this, arguments);
                var afterSearch = function() {
                  var hasLensCards = !!document.querySelector('#ca-container .nombre-textarea.busqueda-lens');
                  if (fromLens || hasLensCards) {
                    if (valBefore && !window.__nachoLastLensSearch) {
                      window.__nachoLastLensSearch = valBefore;
                    }
                    if (input && !window.__nachoUserTypedSearch) {
                      input.value = '';
                      updateSearchClearVisibility();
                    }
                  }
                  unlockNewCarTextareas();
                  syncSearchRedHighlights();
                };
                if (result && typeof result.then === 'function') {
                  return result.then(function(v) { afterSearch(); return v; }, function(err) { afterSearch(); throw err; });
                }
                afterSearch();
                return result;
              };
            }

            if (!window.__nachoEmptySearchGuardInstalled) {
              window.__nachoEmptySearchGuardInstalled = true;
              document.addEventListener('click', function(e) {
                var target = e.target;
                if (!target || typeof target.closest !== 'function') return;
                var btn = target.closest('#zonaBuscar button.btn-primary');
                if (!btn) return;
                if (shouldBlockEmptySearch()) {
                  e.preventDefault();
                  e.stopPropagation();
                  e.stopImmediatePropagation();
                }
              }, true);

              document.addEventListener('keydown', function(e) {
                if (!e || e.key !== 'Enter') return;
                var target = e.target;
                if (!target || target.id !== 'inputBuscar') return;
                if (shouldBlockEmptySearch()) {
                  e.preventDefault();
                  e.stopPropagation();
                  e.stopImmediatePropagation();
                  return;
                }
                dismissKeyboardForNavigation();
              }, true);
            }
          }

          window.__nachoSetImePadding = function(dp) {
            var px = Math.max(0, parseInt(dp, 10) || 0);
            if (!document.body) return;
            if (px > 0) {
              document.documentElement.style.setProperty('--nacho-ime-px', px + 'px');
              document.body.classList.add('nacho-ime-open');
              document.body.style.setProperty('padding-bottom', (92 + px) + 'px', 'important');
              var ae = document.activeElement;
              if (ae && ae.tagName === 'TEXTAREA' && ae.closest && ae.closest('.ca-card')) {
                try { ae.scrollIntoView({ block: 'center', behavior: 'smooth' }); } catch (_s) {}
              }
            } else {
              document.documentElement.style.removeProperty('--nacho-ime-px');
              document.body.classList.remove('nacho-ime-open');
              document.body.style.removeProperty('padding-bottom');
            }
          };

          function dismissKeyboardForNavigation() {
            if (typeof window.__nachoHideSearchSuggest === 'function') {
              window.__nachoHideSearchSuggest();
            }
            try {
              var ae = document.activeElement;
              if (ae && (ae.tagName === 'INPUT' || ae.tagName === 'TEXTAREA' || ae.isContentEditable)) {
                if (typeof ae.blur === 'function') ae.blur();
              }
            } catch (_aeErr) {}
            try {
              var closedDialogs = document.querySelectorAll('.modal:not(.show) .modal-dialog-centered');
              for (var di = 0; di < closedDialogs.length; di++) {
                closedDialogs[di].style.transform = '';
              }
            } catch (_mdErr) {}
            try {
              if (window.AndroidUpdaterBridge && typeof window.AndroidUpdaterBridge.hideKeyboard === 'function') {
                window.AndroidUpdaterBridge.hideKeyboard();
              }
            } catch (_hkErr) {}
          }

          function installKeyboardDismissOnNav() {
            if (!window.__nachoNavKbDismissBound) {
              window.__nachoNavKbDismissBound = true;
              document.addEventListener('click', function(e) {
                var target = e.target;
                if (!target || typeof target.closest !== 'function') return;
                if (target.closest('#btnPaginaPrincipal, #btnVistaGeneral, #btnAtras, #btnCategorias, #btnConfig, #btnLensCamara, #zonaBuscar button.btn-primary, .dropdown-item-cat, #btnAbajo, #btnArriba, #btnDescargarExcel')) {
                  dismissKeyboardForNavigation();
                }
              }, true);
            }
            var navFns = ['irVistaPrincipal', 'irVistaGeneral', 'volverAtras'];
            for (var ni = 0; ni < navFns.length; ni++) {
              (function(fnName) {
                var flag = '__nachoKbWrapped_' + fnName;
                if (typeof window[fnName] === 'function' && !window[flag]) {
                  window[flag] = true;
                  var orig = window[fnName];
                  window[fnName] = function() {
                    dismissKeyboardForNavigation();
                    return orig.apply(this, arguments);
                  };
                }
              })(navFns[ni]);
            }
          }

          function isValidPreviewImageUrl(url) {
            if (!url || typeof url !== 'string') return false;
            var s = url.trim();
            if (!s) return false;
            if (/papelera\.webp/i.test(s)) return false;
            return /^(https?:\/\/|data:image\/)/i.test(s);
          }

          function findCatalogRowById(carId) {
            if (carId === null || carId === undefined || carId === '') return null;
            var rows = window.__nachoCatalogCache;
            if (!Array.isArray(rows)) return null;
            var target = String(carId);
            for (var i = 0; i < rows.length; i++) {
              var r = rows[i];
              if (r && r.id !== undefined && String(r.id) === target) {
                return r;
              }
            }
            return null;
          }

          function findCardDomById(carId) {
            if (carId === null || carId === undefined || carId === '') return null;
            var target = String(carId);
            var cards = document.querySelectorAll('.ca-card');
            for (var i = 0; i < cards.length; i++) {
              var c = cards[i];
              if (c.getAttribute('data-id') === target) return c;
              var sel = c.querySelector('select.categoria-select');
              if (sel && sel.getAttribute('data-id') === target) return c;
              var ta = c.querySelector('textarea[data-id]');
              if (ta && ta.getAttribute('data-id') === target) return c;
            }
            return null;
          }

          function extractCardImageAndName(card, prefer3d) {
            var res = { imgUrl: '', name: '' };
            if (!card) return res;
            var imgs = card.querySelectorAll('img');
            for (var i = 0; i < imgs.length; i++) {
              var im = imgs[i];
              if (im.classList && (im.classList.contains('ca-logo') || im.classList.contains('icono-papelera-boton'))) {
                continue;
              }
              var src = im.getAttribute('src') || im.src || '';
              if (isValidPreviewImageUrl(src)) {
                res.imgUrl = src.trim();
                break;
              }
            }
            var ta = card.querySelector('.nombre-textarea');
            if (ta) {
              var val = (typeof ta.value === 'string' ? ta.value : ta.textContent || '').trim();
              if (val && !/^sin\s+nombre$/i.test(val) && !/^nombre\s+del\s+carro$/i.test(val)) {
                res.name = val;
              }
            }
            if (prefer3d) {
              var idAttr = card.getAttribute('data-id');
              if (!idAttr) {
                var sel = card.querySelector('select.categoria-select');
                if (sel) idAttr = sel.getAttribute('data-id');
              }
              var row = findCatalogRowById(idAttr);
              if (row && isValidPreviewImageUrl(row.imagen2d)) {
                res.imgUrl = row.imagen2d.trim();
              }
            }
            return res;
          }

          function rememberDeletePreview(id, explicitImg, kind, fallbackCard) {
            var row = findCatalogRowById(id);
            var imgUrl = '';
            if (isValidPreviewImageUrl(explicitImg)) {
              imgUrl = explicitImg.trim();
            }
            if (!imgUrl && row) {
              if (kind === '3d') {
                if (isValidPreviewImageUrl(row.imagen2d)) imgUrl = row.imagen2d.trim();
                else if (isValidPreviewImageUrl(row.imagen)) imgUrl = row.imagen.trim();
              } else {
                if (isValidPreviewImageUrl(row.imagen)) imgUrl = row.imagen.trim();
                else if (isValidPreviewImageUrl(row.imagen2d)) imgUrl = row.imagen2d.trim();
              }
            }
            var name = '';
            if (row && typeof row.nombre === 'string') {
              var rn = row.nombre.trim();
              if (rn && !/^sin\s+nombre$/i.test(rn)) {
                name = rn;
              }
            }
            var card = fallbackCard || findCardDomById(id);
            if ((!imgUrl || !name) && card) {
              var domInfo = extractCardImageAndName(card, kind === '3d');
              if (!imgUrl && domInfo.imgUrl) imgUrl = domInfo.imgUrl;
              if (!name && domInfo.name) name = domInfo.name;
            }
            if (name) {
              name = centerParenthesesText(name, false);
            }
            window.__nachoPendingDeletePreview = {
              id: id !== undefined && id !== null ? String(id) : '',
              imgUrl: imgUrl,
              name: name,
              kind: kind || 'principal'
            };
          }

          function ensureDeletePreviewElements() {
            var modalEl = document.getElementById('modalEliminar');
            if (!modalEl) return null;
            var msgEl = document.getElementById('mensajeModalEliminar');
            var contentEl = modalEl.querySelector('.modal-content');
            if (!contentEl || !msgEl) return null;
            var wrap = document.getElementById('nachoDeletePreviewWrap');
            if (!wrap) {
              wrap = document.createElement('div');
              wrap.id = 'nachoDeletePreviewWrap';
              wrap.className = 'nacho-del-preview-wrap';

              var frame = document.createElement('div');
              frame.className = 'nacho-del-preview-frame';

              var img = document.createElement('img');
              img.id = 'nachoDeletePreviewImg';
              img.className = 'nacho-del-preview-img';
              img.alt = 'Foto a eliminar';
              img.onerror = function() {
                wrap.classList.remove('nacho-visible');
                contentEl.classList.remove('nacho-has-del-preview');
              };

              var nameEl = document.createElement('div');
              nameEl.id = 'nachoDeletePreviewName';
              nameEl.className = 'nacho-del-preview-name';

              frame.appendChild(img);
              wrap.appendChild(frame);
              wrap.appendChild(nameEl);
              msgEl.parentNode.insertBefore(wrap, msgEl);
            }
            return {
              modalEl: modalEl,
              contentEl: contentEl,
              wrap: wrap,
              img: document.getElementById('nachoDeletePreviewImg'),
              nameEl: document.getElementById('nachoDeletePreviewName')
            };
          }

          function clearDeleteModalPreview() {
            var els = ensureDeletePreviewElements();
            if (!els) return;
            els.wrap.classList.remove('nacho-visible');
            els.contentEl.classList.remove('nacho-has-del-preview');
            if (els.img) els.img.removeAttribute('src');
            if (els.nameEl) {
              els.nameEl.textContent = '';
              els.nameEl.style.display = 'none';
            }
          }

          function renderDeleteModalPreview() {
            var els = ensureDeletePreviewElements();
            if (!els) return;
            var info = window.__nachoPendingDeletePreview;
            if (!info || !isValidPreviewImageUrl(info.imgUrl)) {
              clearDeleteModalPreview();
              return;
            }
            if (els.img.getAttribute('src') !== info.imgUrl) {
              els.img.src = info.imgUrl;
            }
            if (info.name) {
              els.nameEl.textContent = info.name;
              els.nameEl.style.display = '';
            } else {
              els.nameEl.textContent = '';
              els.nameEl.style.display = 'none';
            }
            els.wrap.classList.add('nacho-visible');
            els.contentEl.classList.add('nacho-has-del-preview');
          }

          function installDeletePreview() {
            if (!window.__nachoDeleteClickCaptureBound) {
              window.__nachoDeleteClickCaptureBound = true;
              document.addEventListener('click', function(e) {
                var target = e.target;
                if (!target || typeof target.closest !== 'function') return;
                var btn = target.closest('.btn-papelera-imagen, .btn-borrar-tarjeta');
                if (!btn) return;
                var card = btn.closest('.ca-card');
                if (!card) return;
                var is3d = !!(btn.closest('.fila-imagen-3d') || /3D/i.test(btn.getAttribute('title') || ''));
                var isCard = btn.classList.contains('btn-borrar-tarjeta');
                var kind = isCard ? 'tarjeta' : (is3d ? '3d' : 'principal');
                var idAttr = card.getAttribute('data-id');
                if (!idAttr) {
                  var sel = card.querySelector('select.categoria-select');
                  if (sel) idAttr = sel.getAttribute('data-id');
                }
                if (!idAttr) {
                  var ta = card.querySelector('textarea[data-id]');
                  if (ta) idAttr = ta.getAttribute('data-id');
                }
                rememberDeletePreview(idAttr, '', kind, card);
              }, true);
            }

            var delFns = [
              { name: 'eliminarImagenPrincipal', kind: 'principal' },
              { name: 'eliminarImagen3D', kind: '3d' },
              { name: 'eliminarTarjetaCompleta', kind: 'tarjeta' }
            ];
            for (var i = 0; i < delFns.length; i++) {
              (function(spec) {
                var flag = '__nachoDelPreviewWrapped_' + spec.name;
                if (typeof window[spec.name] === 'function' && !window[flag]) {
                  window[flag] = true;
                  var orig = window[spec.name];
                  window[spec.name] = function(id, imagenActual) {
                    rememberDeletePreview(id, imagenActual, spec.kind, null);
                    return orig.apply(this, arguments);
                  };
                }
              })(delFns[i]);
            }

            var modalEl = document.getElementById('modalEliminar');
            if (modalEl && !modalEl.getAttribute('data-nacho-del-preview-bound')) {
              modalEl.setAttribute('data-nacho-del-preview-bound', 'true');
              modalEl.addEventListener('show.bs.modal', function() {
                renderDeleteModalPreview();
              });
              modalEl.addEventListener('shown.bs.modal', function() {
                renderDeleteModalPreview();
              });
              modalEl.addEventListener('hidden.bs.modal', function() {
                clearDeleteModalPreview();
                window.__nachoPendingDeletePreview = null;
              });
            }
            if (modalEl && modalEl.classList.contains('show')) {
              renderDeleteModalPreview();
            }
          }

          function normalizeForSuggest(str) {
            var s = String(str || '').toLowerCase();
            try {
              s = s.normalize('NFD').replace(/[\u0300-\u036f]/g, '');
            } catch (_nErr) {}
            return s.replace(/\s+/g, ' ').trim();
          }

          function cleanCarTitleForSuggest(rawName) {
            var s = String(rawName || '').trim();
            if (!s) return '';
            if (/^sin\s+nombre$/i.test(s) || /^nombre\s+del\s+carro$/i.test(s)) return '';
            // Remove trailing tag parentheses like "( HW )" or "( MX )" for cleaner word/title matching
            s = s.replace(/\s*\([^()]*\)\s*$/g, '').replace(/\s+/g, ' ').trim();
            return s;
          }

          function getSuggestIndex() {
            var rows = Array.isArray(window.__nachoCatalogCache) ? window.__nachoCatalogCache : null;
            var cacheLen = rows ? rows.length : -1;
            var prev = window.__nachoSuggestIndex;
            if (prev && prev.rowsRef === rows && prev.len === cacheLen && (Date.now() - prev.ts < 8000)) {
              return prev;
            }
            var titles = [];
            var seenTitle = Object.create(null);
            var wordMap = Object.create(null);

            var pushName = function(raw) {
              var clean = cleanCarTitleForSuggest(raw);
              if (!clean) return;
              var norm = normalizeForSuggest(clean);
              if (!norm) return;
              if (!seenTitle[norm]) {
                seenTitle[norm] = true;
                titles.push({ display: clean, norm: norm });
              }
              var parts = clean.split(/[\s\-_/]+/);
              var seenWordInCar = Object.create(null);
              for (var p = 0; p < parts.length; p++) {
                var w = parts[p].replace(/[^0-9A-Za-zÀ-ÿ]/g, '').trim();
                if (w.length < 3) continue;
                var wn = normalizeForSuggest(w);
                if (!wn || wn.length < 3) continue;
                if (seenWordInCar[wn]) continue;
                seenWordInCar[wn] = true;
                if (!wordMap[wn]) {
                  wordMap[wn] = { display: w.toUpperCase(), norm: wn, count: 1 };
                } else {
                  wordMap[wn].count += 1;
                }
              }
            };

            if (rows && rows.length) {
              for (var i = 0; i < rows.length; i++) {
                if (rows[i] && rows[i].nombre) pushName(rows[i].nombre);
              }
            }
            if (!titles.length) {
              var tas = document.querySelectorAll('#ca-container .nombre-textarea');
              for (var j = 0; j < tas.length; j++) {
                var val = typeof tas[j].value === 'string' ? tas[j].value : (tas[j].textContent || '');
                pushName(val);
              }
            }
            var words = [];
            var keys = Object.keys(wordMap);
            for (var k = 0; k < keys.length; k++) {
              words.push(wordMap[keys[k]]);
            }
            words.sort(function(a, b) {
              if (b.count !== a.count) return b.count - a.count;
              if (a.norm.length !== b.norm.length) return a.norm.length - b.norm.length;
              return a.norm < b.norm ? -1 : 1;
            });
            var idx = { rowsRef: rows, len: cacheLen, ts: Date.now(), titles: titles, words: words };
            window.__nachoSuggestIndex = idx;
            return idx;
          }

          function buildSearchSuggestions(rawInput) {
            var raw = String(rawInput || '');
            var trimmedLeft = raw.replace(/^\s+/, '');
            if (!trimmedLeft || trimmedLeft.length < 2) return [];
            var hasTrailingSpace = /\s$/.test(raw);
            var fullNorm = normalizeForSuggest(trimmedLeft);
            if (!fullNorm || fullNorm.length < 2) return [];

            var idx = getSuggestIndex();
            var results = [];
            var seenVal = Object.create(null);
            var MAX = 6;

            var lastSpace = trimmedLeft.lastIndexOf(' ');
            var isMultiWord = lastSpace > 0;
            var prefixPart = isMultiWord ? trimmedLeft.slice(0, lastSpace + 1) : '';
            var lastToken = hasTrailingSpace ? '' : (isMultiWord ? trimmedLeft.slice(lastSpace + 1) : trimmedLeft);
            var lastNorm = normalizeForSuggest(lastToken);

            // 1. Single-word prefix matches (e.g., "toyo" -> "TOYOTA")
            if (lastNorm && lastNorm.length >= 2 && !hasTrailingSpace) {
              var typedIsDigit = /^\d/.test(lastNorm);
              var wordMatches = [];
              for (var wi = 0; wi < idx.words.length; wi++) {
                var w = idx.words[wi];
                if (w.norm.indexOf(lastNorm) !== 0) continue;
                if (w.norm === lastNorm) continue;
                if (!typedIsDigit && /^\d+$/.test(w.norm)) continue;
                wordMatches.push(w);
              }
              var wordLimit = isMultiWord ? 2 : 3;
              for (var wm = 0; wm < wordMatches.length && results.length < wordLimit; wm++) {
                var ww = wordMatches[wm];
                var nextVal = prefixPart + ww.display;
                var nextNorm = normalizeForSuggest(nextVal);
                if (seenVal[nextNorm]) continue;
                seenVal[nextNorm] = true;
                results.push({
                  kind: 'word',
                  value: nextVal,
                  display: ww.display,
                  matchTerm: lastNorm,
                  count: ww.count
                });
              }
            }

            // 2. Full car name matches (prefix first, then word-boundary matches)
            var prefixTitles = [];
            var innerTitles = [];
            for (var ti = 0; ti < idx.titles.length; ti++) {
              var t = idx.titles[ti];
              if (t.norm === fullNorm) continue;
              if (t.norm.indexOf(fullNorm) === 0) {
                prefixTitles.push(t);
              } else if (t.norm.indexOf(' ' + fullNorm) !== -1) {
                innerTitles.push(t);
              } else if (isMultiWord && lastNorm && lastNorm.length >= 2) {
                var prefixNorm = normalizeForSuggest(prefixPart);
                if (prefixNorm && t.norm.indexOf(prefixNorm) !== -1 && t.norm.indexOf(' ' + lastNorm) !== -1) {
                  innerTitles.push(t);
                }
              }
            }
            prefixTitles.sort(function(a, b) {
              return a.norm.length - b.norm.length || (a.norm < b.norm ? -1 : 1);
            });
            innerTitles.sort(function(a, b) {
              return a.norm.length - b.norm.length || (a.norm < b.norm ? -1 : 1);
            });
            var combinedTitles = prefixTitles.concat(innerTitles);
            for (var ci = 0; ci < combinedTitles.length && results.length < MAX; ci++) {
              var ct = combinedTitles[ci];
              if (seenVal[ct.norm]) continue;
              seenVal[ct.norm] = true;
              results.push({
                kind: 'full',
                value: ct.display,
                display: ct.display,
                matchTerm: fullNorm,
                count: 0
              });
            }
            return results;
          }

          function appendHighlightedSuggestText(parentEl, display, matchTerm) {
            var normDisp = normalizeForSuggest(display);
            var rawDisp = String(display || '');
            var m = String(matchTerm || '');
            var idx = m ? normDisp.indexOf(m) : -1;
            // Fallback exact case-insensitive scan on rawDisp when length matches cleanly
            if (idx >= 0 && normDisp.length === rawDisp.length) {
              if (idx > 0) parentEl.appendChild(document.createTextNode(rawDisp.slice(0, idx)));
              var strong = document.createElement('span');
              strong.className = 'nacho-ac-match';
              strong.textContent = rawDisp.slice(idx, idx + m.length);
              parentEl.appendChild(strong);
              if (idx + m.length < rawDisp.length) {
                parentEl.appendChild(document.createTextNode(rawDisp.slice(idx + m.length)));
              }
            } else {
              parentEl.textContent = rawDisp;
            }
          }

          function hideSearchSuggest() {
            var box = document.getElementById('nachoSearchSuggestBox');
            if (box) box.classList.remove('nacho-open');
            var zona = document.getElementById('zonaBuscar');
            if (zona) zona.classList.remove('nacho-ac-open');
          }

          window.__nachoHideSearchSuggest = hideSearchSuggest;

          function renderSearchSuggestions() {
            var input = document.getElementById('inputBuscar');
            var wrap = document.getElementById('nachoSearchInputWrap');
            var zona = document.getElementById('zonaBuscar');
            if (!input || !wrap) return;
            if (document.activeElement !== input) {
              hideSearchSuggest();
              return;
            }
            var box = document.getElementById('nachoSearchSuggestBox');
            if (!box) {
              box = document.createElement('div');
              box.id = 'nachoSearchSuggestBox';
              box.setAttribute('role', 'listbox');
              box.setAttribute('aria-label', 'Sugerencias de búsqueda');
              wrap.appendChild(box);
            }
            var items = buildSearchSuggestions(input.value);
            if (!items.length) {
              hideSearchSuggest();
              return;
            }
            while (box.firstChild) box.removeChild(box.firstChild);
            for (var i = 0; i < items.length; i++) {
              (function(item) {
                var btn = document.createElement('button');
                btn.type = 'button';
                btn.className = 'nacho-ac-item';
                btn.setAttribute('role', 'option');

                var txtSpan = document.createElement('span');
                txtSpan.className = 'nacho-ac-text';
                appendHighlightedSuggestText(txtSpan, item.display, item.matchTerm);
                btn.appendChild(txtSpan);

                var arrow = document.createElement('span');
                arrow.className = 'nacho-ac-arrow';
                arrow.textContent = '\u2196';
                btn.appendChild(arrow);

                var applyPick = function(ev) {
                  if (ev) {
                    ev.preventDefault();
                    ev.stopPropagation();
                  }
                  var inp = document.getElementById('inputBuscar');
                  if (!inp) return;
                  inp.value = item.value;
                  window.__nachoUserTypedSearch = true;
                  try { inp.dispatchEvent(new Event('input', { bubbles: true })); } catch (_ev) {}
                  updateSearchClearVisibility();
                  hideSearchSuggest();
                  try {
                    inp.focus();
                    var len = inp.value.length;
                    if (typeof inp.setSelectionRange === 'function') inp.setSelectionRange(len, len);
                  } catch (_fErr) {}
                };
                btn.addEventListener('mousedown', function(e) { e.preventDefault(); });
                btn.addEventListener('click', applyPick);
                box.appendChild(btn);
              })(items[i]);
            }
            box.classList.add('nacho-open');
            if (zona) zona.classList.add('nacho-ac-open');
          }

          function installSearchAutocomplete() {
            var input = document.getElementById('inputBuscar');
            if (!input) return;
            if (!input.getAttribute('data-nacho-ac-bound')) {
              input.setAttribute('data-nacho-ac-bound', 'true');
              input.addEventListener('input', function(e) {
                if (e && e.isTrusted) {
                  renderSearchSuggestions();
                } else if (!String(input.value || '').trim()) {
                  hideSearchSuggest();
                }
              });
              input.addEventListener('focus', function() {
                if (String(input.value || '').trim().length >= 2) {
                  renderSearchSuggestions();
                }
              });
              input.addEventListener('blur', function() {
                setTimeout(hideSearchSuggest, 160);
              });
              input.addEventListener('keydown', function(e) {
                if (e && (e.key === 'Enter' || e.key === 'Escape')) {
                  hideSearchSuggest();
                }
              });
            }
            if (!window.__nachoAcOutsideBound) {
              window.__nachoAcOutsideBound = true;
              document.addEventListener('click', function(e) {
                var target = e.target;
                if (!target || typeof target.closest !== 'function') return;
                if (!target.closest('#nachoSearchInputWrap')) {
                  hideSearchSuggest();
                }
              }, true);
            }
          }

          function ensureAnimatedDeloreanLogo() {
            var logos = document.querySelectorAll('img.logo-centro');
            var target = 'https://nachocarroshwbd.vercel.app/__nacho_assets/delorean_loop.webp';
            for (var i = 0; i < logos.length; i++) {
              var im = logos[i];
              var cur = String(im.getAttribute('src') || '');
              if (cur !== target) {
                im.setAttribute('src', target);
                im.setAttribute('alt', 'DeLorean');
              }
            }
          }

          window.__nachoSyncEnhancements = function() {
            ensureStyles();
            ensureAnimatedDeloreanLogo();
            installSearchClearAndLensFixes();
            installSearchAutocomplete();
            installKeyboardDismissOnNav();
            installParenSpacingGuard();
            installDeletePreview();
            if (!window.__nachoEnhancementsFullyInstalled) {
              installInstantCatalogCache();
              installNewCarAutoEdit();
              installLogoPicker();
              installScrollToTopGuard();
              installGlobalButtonPressFeedback();
              installEmptySearchGuard();
              if (
                window.__nachoCatalogCacheInstalled &&
                window.__nachoMostrarGuardarPatched &&
                window.__nachoUploadAutoEditPatched &&
                window.__nachoNewCarSaveHooked &&
                window.__nachoGuardarNombrePatched &&
                window.__nachoLogoFnPatched &&
                window.__nachoLogoInputHooked &&
                window.__nachoScrollGuardInstalled &&
                window.__nachoPressFeedbackInstalled &&
                window.__nachoBuscarFnPatched &&
                window.__nachoEmptySearchGuardInstalled
              ) {
                window.__nachoEnhancementsFullyInstalled = true;
              }
            }
            unlockNewCarTextareas();
            normalizeCardParentheses();
            syncSearchRedHighlights();
            consumePendingScrollToCar();
          };

          window.__nachoSyncEnhancements();
        })();
    """.trimIndent()
}
