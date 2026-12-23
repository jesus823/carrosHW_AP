package com.example.ui

/**
 * Adds the password-gated "Reordenar" button inside the Config dropdown directly
 * below "Fijar vista". Opens a clean full-screen 5-column Vista-general grid where
 * holding any car for 0.2s lets the user drag and insert it at a new position,
 * shifting neighboring cars aside to make room.
 *
 * Moves persist directly in Supabase (`ca` table) by rotating row payloads
 * (`nombre`, `imagen`, `imagen2d`, `categoria`) across the affected slot IDs so the
 * main website's `ORDER BY id ASC` immediately reflects the new order across all devices.
 */
object WebReorderOverlay {
    fun buildJsInjector(): String = """
        (function() {
          var STYLE_ID = 'nacho-reorder-styles-v5';
          var BTN_ID = 'nacho-reorder-btn';
          var OVERLAY_ID = 'nachoReorderOverlay';
          var GHOST_ID = 'nachoReorderGhost';
          var HOLD_MS = 200;

          var state = window.__nachoReorderState || (window.__nachoReorderState = {
            dirty: false,
            savingCount: 0,
            saveChain: Promise.resolve(),
            cars: [],
            open: false
          });

          function ensureStyles() {
            var oldIds = ['nacho-reorder-styles-v1', 'nacho-reorder-styles-v2', 'nacho-reorder-styles-v3', 'nacho-reorder-styles-v4'];
            for (var oi = 0; oi < oldIds.length; oi++) {
              var oldStyle = document.getElementById(oldIds[oi]);
              if (oldStyle && oldStyle.parentElement) oldStyle.parentElement.removeChild(oldStyle);
            }
            if (document.getElementById(STYLE_ID)) return;
            var style = document.createElement('style');
            style.id = STYLE_ID;
            style.textContent = [
              '#' + BTN_ID + ' {',
              '  display: flex;',
              '  align-items: center;',
              '  justify-content: center;',
              '  gap: 6px;',
              '  width: 100%;',
              '  height: 34px;',
              '  min-height: 34px;',
              '  margin: 4px 0 6px 0;',
              '  padding: 0 10px;',
              '  border-radius: 10px;',
              '  border: 1px solid rgba(167, 139, 250, 0.55);',
              '  background: linear-gradient(135deg, #6366F1 0%, #7C3AED 100%);',
              '  color: #FFFFFF;',
              '  font-size: 12px;',
              '  font-weight: 700;',
              '  text-transform: none !important;',
              '  letter-spacing: 0.2px;',
              '  box-shadow: 0 4px 12px rgba(99, 102, 241, 0.34);',
              '  cursor: pointer;',
              '  touch-action: manipulation;',
              '  box-sizing: border-box;',
              '}',
              '#' + BTN_ID + ' svg {',
              '  width: 14px;',
              '  height: 14px;',
              '  flex: 0 0 14px;',
              '}',
              '#' + OVERLAY_ID + ' {',
              '  position: fixed;',
              '  inset: 0;',
              '  z-index: 45000;',
              '  background: linear-gradient(180deg, #070C18 0%, #0B1224 100%);',
              '  display: flex;',
              '  flex-direction: column;',
              '  width: 100vw;',
              '  height: 100vh;',
              '  height: 100dvh;',
              '  overflow: hidden;',
              '  color: #F8FAFC;',
              '  font-family: system-ui, -apple-system, sans-serif;',
              '  user-select: none;',
              '  -webkit-user-select: none;',
              '}',
              '.nacho-ro-header {',
              '  display: flex;',
              '  align-items: center;',
              '  justify-content: space-between;',
              '  gap: 8px;',
              '  padding: 10px 12px;',
              '  background: rgba(11, 18, 36, 0.96);',
              '  border-bottom: 1px solid rgba(56, 189, 248, 0.26);',
              '  box-shadow: 0 4px 14px rgba(0, 0, 0, 0.42);',
              '  flex: 0 0 auto;',
              '}',
              '.nacho-ro-title-wrap {',
              '  display: flex;',
              '  flex-direction: column;',
              '  min-width: 0;',
              '  gap: 2px;',
              '}',
              '.nacho-ro-title-row {',
              '  display: flex;',
              '  align-items: center;',
              '  gap: 6px;',
              '}',
              '.nacho-ro-title {',
              '  font-size: 16px;',
              '  font-weight: 800;',
              '  color: #F8FAFC;',
              '  margin: 0;',
              '  line-height: 1.1;',
              '}',
              '.nacho-ro-count {',
              '  font-size: 11px;',
              '  font-weight: 700;',
              '  color: #BAE6FD;',
              '  background: rgba(14, 165, 233, 0.18);',
              '  border: 1px solid rgba(56, 189, 248, 0.35);',
              '  border-radius: 999px;',
              '  padding: 1px 7px;',
              '  font-variant-numeric: tabular-nums;',
              '}',
              '.nacho-ro-status {',
              '  font-size: 11px;',
              '  font-weight: 600;',
              '  color: #94A3B8;',
              '  line-height: 1.2;',
              '  white-space: nowrap;',
              '  overflow: hidden;',
              '  text-overflow: ellipsis;',
              '}',
              '.nacho-ro-status.saving { color: #FDE047; }',
              '.nacho-ro-status.ok { color: #4ADE80; }',
              '.nacho-ro-status.error { color: #FCA5A5; }',
              '#nachoReorderExitBtn {',
              '  flex: 0 0 auto;',
              '  min-width: 78px;',
              '  height: 38px;',
              '  padding: 0 14px;',
              '  border-radius: 10px;',
              '  border: 1px solid rgba(252, 165, 165, 0.45);',
              '  background: linear-gradient(135deg, #E11D48 0%, #BE123C 100%);',
              '  color: #FFFFFF;',
              '  font-size: 13px;',
              '  font-weight: 800;',
              '  box-shadow: 0 4px 12px rgba(225, 29, 72, 0.35);',
              '  cursor: pointer;',
              '  touch-action: manipulation;',
              '}',
              '#nachoReorderScroll {',
              '  flex: 1 1 auto;',
              '  overflow-y: auto;',
              '  overflow-x: hidden;',
              '  -webkit-overflow-scrolling: touch;',
              '  padding: 8px 6px 28px 6px;',
              '  box-sizing: border-box;',
              '}',
              '#nachoReorderGrid {',
              '  display: grid;',
              '  grid-template-columns: repeat(5, minmax(0, 1fr));',
              '  gap: 5px;',
              '  width: 100%;',
              '  box-sizing: border-box;',
              '}',
              '.nacho-ro-card {',
              '  position: relative;',
              '  display: flex;',
              '  flex-direction: column;',
              '  align-items: center;',
              '  justify-content: center;',
              '  background: #FFFFFF;',
              '  border-radius: 8px;',
              '  border: 1.5px solid rgba(34, 211, 238, 0.60);',
              '  padding: 3px 2px 2px 2px;',
              '  box-sizing: border-box;',
              '  min-width: 0;',
              '  aspect-ratio: 1 / 1.02;',
              '  overflow: hidden;',
              '  -webkit-touch-callout: none;',
              '  user-select: none;',
              '  -webkit-user-select: none;',
              '  transition: transform 90ms ease-out, border-color 90ms ease-out, box-shadow 90ms ease-out, opacity 90ms ease-out;',
              '}',
              '.nacho-ro-card img {',
              '  width: 100%;',
              '  height: 100%;',
              '  object-fit: contain;',
              '  pointer-events: none;',
              '  -webkit-user-drag: none;',
              '  user-drag: none;',
              '  display: block;',
              '}',
              '.nacho-ro-num {',
              '  position: absolute;',
              '  bottom: 2px;',
              '  left: 50%;',
              '  transform: translateX(-50%);',
              '  min-width: 16px;',
              '  height: 14px;',
              '  padding: 0 4px;',
              '  border-radius: 999px;',
              '  background: linear-gradient(135deg, #2563EB 0%, #4F46E5 100%);',
              '  color: #FFFFFF;',
              '  font-size: 9px;',
              '  font-weight: 800;',
              '  line-height: 14px;',
              '  text-align: center;',
              '  pointer-events: none;',
              '  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.35);',
              '  font-variant-numeric: tabular-nums;',
              '}',
              '@keyframes nachoRoPulseYellow {',
              '  0%, 100% { box-shadow: 0 0 0 3px rgba(250, 204, 21, 0.85), 0 0 14px rgba(250, 204, 21, 0.78); }',
              '  50% { box-shadow: 0 0 0 4px rgba(253, 224, 71, 1), 0 0 24px rgba(250, 204, 21, 0.95); }',
              '}',
              '.nacho-ro-card.nacho-ro-holding {',
              '  border: 3px solid #FACC15 !important;',
              '  background: #FEF9C3 !important;',
              '  transform: scale(1.06);',
              '  z-index: 4;',
              '  animation: nachoRoPulseYellow 0.55s ease-in-out infinite;',
              '}',
              '.nacho-ro-card.nacho-ro-dragging {',
              '  opacity: 0.48;',
              '  border: 3px dashed #FACC15 !important;',
              '  background: rgba(250, 204, 21, 0.24) !important;',
              '  box-shadow: 0 0 16px rgba(250, 204, 21, 0.72);',
              '  transform: scale(0.95);',
              '}',
              '@keyframes nachoRoFadeOutYellow {',
              '  0% {',
              '    border: 3.5px solid #FACC15;',
              '    background: #FEF9C3;',
              '    box-shadow: 0 0 0 3px rgba(250, 204, 21, 0.90), 0 0 24px rgba(250, 204, 21, 0.95);',
              '    transform: scale(1.07);',
              '  }',
              '  25% {',
              '    border: 3px solid #FACC15;',
              '    background: #FEFCE8;',
              '    box-shadow: 0 0 0 2.5px rgba(250, 204, 21, 0.78), 0 0 18px rgba(250, 204, 21, 0.72);',
              '    transform: scale(1.02);',
              '  }',
              '  100% {',
              '    border: 1.5px solid rgba(34, 211, 238, 0.60);',
              '    background: #FFFFFF;',
              '    box-shadow: none;',
              '    transform: scale(1);',
              '  }',
              '}',
              '.nacho-ro-card.nacho-ro-landed {',
              '  z-index: 5;',
              '  animation: nachoRoFadeOutYellow 1.8s ease-out forwards;',
              '}',
              '.nacho-ro-card.nacho-ro-drop-target {',
              '  border: 3px solid #00F5D4 !important;',
              '  background: #ECFEFF !important;',
              '  box-shadow: 0 0 0 3px rgba(0, 245, 212, 0.65), 0 0 20px rgba(0, 245, 212, 0.75);',
              '  transform: scale(1.08);',
              '  z-index: 4;',
              '}',
              '#' + GHOST_ID + ' {',
              '  position: fixed;',
              '  left: 0;',
              '  top: 0;',
              '  z-index: 46000;',
              '  pointer-events: none;',
              '  background: #FEFCE8;',
              '  border-radius: 10px;',
              '  border: 3.5px solid #FACC15;',
              '  box-shadow: 0 0 0 3px rgba(250, 204, 21, 0.55), 0 0 28px rgba(250, 204, 21, 0.90), 0 16px 32px rgba(0, 0, 0, 0.60);',
              '  padding: 3px;',
              '  box-sizing: border-box;',
              '  display: flex;',
              '  align-items: center;',
              '  justify-content: center;',
              '  transform: translate3d(-9999px, -9999px, 0) scale(1.16);',
              '  will-change: transform;',
              '}',
              '#' + GHOST_ID + ' img {',
              '  width: 100%;',
              '  height: 100%;',
              '  object-fit: contain;',
              '  display: block;',
              '}',
              '.nacho-ro-loading {',
              '  grid-column: 1 / -1;',
              '  text-align: center;',
              '  padding: 40px 12px;',
              '  color: #CBD5E1;',
              '  font-size: 13px;',
              '  font-weight: 600;',
              '}'
            ].join('\n');
            (document.head || document.documentElement).appendChild(style);
          }

          function getSupabaseConfig() {
            if (window.__nachoSbCfg && window.__nachoSbCfg.url && window.__nachoSbCfg.key) {
              return window.__nachoSbCfg;
            }
            var scripts = document.querySelectorAll('script');
            var url = '';
            var key = '';
            for (var i = 0; i < scripts.length; i++) {
              var txt = scripts[i].textContent || '';
              if (!txt) continue;
              if (!url) {
                var um = txt.match(/https:\/\/[a-z0-9-]+\.supabase\.co/i);
                if (um) url = um[0];
              }
              if (!key) {
                var km = txt.match(/eyJ[A-Za-z0-9_-]{20,}\.[A-Za-z0-9_-]{20,}\.[A-Za-z0-9_-]{10,}/);
                if (km) key = km[0];
              }
              if (url && key) break;
            }
            if (url && key) {
              window.__nachoSbCfg = { url: url, key: key };
              return window.__nachoSbCfg;
            }
            return null;
          }

          function getAdminKeyHash() {
            if (typeof window.__nachoAdminKeyHash === 'number' && !isNaN(window.__nachoAdminKeyHash)) {
              return window.__nachoAdminKeyHash;
            }
            var scripts = document.querySelectorAll('script');
            for (var i = 0; i < scripts.length; i++) {
              var txt = scripts[i].textContent || '';
              var m = txt.match(/ADMIN_KEY_HASH\s*=\s*(\d+)/);
              if (m && m[1]) {
                var parsed = parseInt(m[1], 10);
                if (!isNaN(parsed)) {
                  window.__nachoAdminKeyHash = parsed;
                  return parsed;
                }
              }
            }
            return null;
          }

          function getAdminOffset() {
            if (typeof window.__nachoAdminOffset === 'number' && !isNaN(window.__nachoAdminOffset)) {
              return window.__nachoAdminOffset;
            }
            var scripts = document.querySelectorAll('script');
            for (var i = 0; i < scripts.length; i++) {
              var txt = scripts[i].textContent || '';
              var m = txt.match(/parseInt\(inputVal\)\s*\+\s*(\d+)\s*\)\s*===\s*ADMIN_KEY_HASH/);
              if (m && m[1]) {
                var parsed = parseInt(m[1], 10);
                if (!isNaN(parsed)) {
                  window.__nachoAdminOffset = parsed;
                  return parsed;
                }
              }
            }
            return 239847;
          }

          function isEdicionLibreActive() {
            var btn = document.getElementById('btnEdicionLibre');
            return !!(btn && btn.classList && btn.classList.contains('btn-success'));
          }

          function closeConfigDropdown() {
            try {
              var panel = document.getElementById('menuConfigPanel');
              if (panel) panel.classList.remove('show');
              var toggle = document.querySelector('[data-bs-toggle="dropdown"][aria-expanded="true"]');
              if (toggle && window.bootstrap && window.bootstrap.Dropdown) {
                var inst = window.bootstrap.Dropdown.getInstance(toggle);
                if (inst && typeof inst.hide === 'function') inst.hide();
              } else if (toggle) {
                toggle.setAttribute('aria-expanded', 'false');
                toggle.classList.remove('show');
              }
            } catch (_e) {}
          }

          function hidePasswordModal() {
            try {
              var modalEl = document.getElementById('modalPassword');
              if (modalEl && window.bootstrap && window.bootstrap.Modal) {
                var inst = window.bootstrap.Modal.getInstance(modalEl) || window.bootstrap.Modal.getOrCreateInstance(modalEl);
                if (inst && typeof inst.hide === 'function') {
                  inst.hide();
                  return;
                }
              }
              if (modalEl) {
                modalEl.classList.remove('show');
                modalEl.style.display = 'none';
              }
            } catch (_e) {}
          }

          function verifyPendingReorderPassword() {
            var inputEl = document.getElementById('inputPassword');
            var errEl = document.getElementById('passwordError');
            var rawVal = inputEl ? String(inputEl.value || '').trim() : '';
            var expectedHash = getAdminKeyHash();
            var offset = getAdminOffset();
            var ok = false;
            if (expectedHash !== null && rawVal !== '') {
              ok = (parseInt(rawVal, 10) + offset) === expectedHash;
            }
            if (ok) {
              window.__nachoPendingReorder = false;
              if (errEl) errEl.classList.add('d-none');
              hidePasswordModal();
              openReorderOverlay();
            } else {
              if (errEl) {
                errEl.innerText = 'Contraseña incorrecta';
                errEl.classList.remove('d-none');
              }
            }
          }

          function installPasswordHooks() {
            if (window.__nachoReorderPwdHooked) return;
            window.__nachoReorderPwdHooked = true;

            document.addEventListener('click', function(e) {
              if (!window.__nachoPendingReorder) return;
              var t = e.target;
              if (!t || typeof t.closest !== 'function') return;
              var confirmBtn = t.closest('#modalPassword button.btn-primary');
              if (confirmBtn) {
                e.preventDefault();
                e.stopImmediatePropagation();
                verifyPendingReorderPassword();
              }
            }, true);

            document.addEventListener('keydown', function(e) {
              if (!window.__nachoPendingReorder) return;
              if (e.key === 'Enter' && e.target && e.target.id === 'inputPassword') {
                e.preventDefault();
                e.stopImmediatePropagation();
                verifyPendingReorderPassword();
              }
            }, true);

            var modalEl = document.getElementById('modalPassword');
            if (modalEl) {
              modalEl.addEventListener('hidden.bs.modal', function() {
                window.__nachoPendingReorder = false;
              });
            }
          }

          function requestOpenReorder() {
            closeConfigDropdown();
            if (isEdicionLibreActive()) {
              openReorderOverlay();
              return;
            }
            installPasswordHooks();
            var modalEl = document.getElementById('modalPassword');
            if (!modalEl) {
              openReorderOverlay();
              return;
            }
            window.__nachoPendingReorder = true;
            var titleEl = document.getElementById('tituloModalPassword');
            if (titleEl) {
              titleEl.innerHTML = 'Ingrese Contraseña para <span class="accion-modal-editar"><u>reordenar</u></span>';
            }
            var inputEl = document.getElementById('inputPassword');
            if (inputEl) inputEl.value = '';
            var errEl = document.getElementById('passwordError');
            if (errEl) {
              errEl.innerText = 'Contraseña incorrecta';
              errEl.classList.add('d-none');
            }
            var prevImg = document.getElementById('previewImagenPassword');
            if (prevImg) {
              prevImg.src = '';
              prevImg.classList.add('d-none');
            }
            var prevGrid = document.getElementById('previewImagenesPassword');
            if (prevGrid) {
              prevGrid.innerHTML = '';
              prevGrid.classList.add('d-none');
            }
            if (window.bootstrap && window.bootstrap.Modal) {
              window.bootstrap.Modal.getOrCreateInstance(modalEl).show();
            } else {
              modalEl.classList.add('show');
              modalEl.style.display = 'block';
            }
          }

          function toThumbUrl(url) {
            var s = String(url || '').trim();
            if (!s) return '';
            var m = s.match(/^(https?:\/\/res\.cloudinary\.com\/[^/]+\/image\/upload\/)(.*)$/i);
            if (m && !/^(w_\d+,h_\d+,)/.test(m[2])) {
              return m[1] + 'w_180,h_180,c_limit,q_auto,f_auto/' + m[2];
            }
            return s;
          }

          function toPayload(row) {
            return {
              nombre: row.nombre !== undefined ? row.nombre : null,
              imagen: row.imagen !== undefined ? row.imagen : null,
              imagen2d: row.imagen2d !== undefined ? row.imagen2d : null,
              categoria: row.categoria !== undefined ? row.categoria : null
            };
          }

          function isOtrosCar(categoriaRaw) {
            var raw = String(categoriaRaw || '').trim();
            if (!raw) return false;
            var cats = [];
            if (raw.charAt(0) === '{') {
              try {
                var meta = JSON.parse(raw);
                if (Array.isArray(meta.categorias)) {
                  for (var ci = 0; ci < meta.categorias.length; ci++) cats.push(meta.categorias[ci]);
                }
                if (meta.categoria) cats.push(meta.categoria);
              } catch (_e) {
                cats.push(raw);
              }
            } else {
              cats.push(raw);
            }
            for (var i = 0; i < cats.length; i++) {
              var norm = String(cats[i] || '').toLowerCase().replace(/-/g, '').trim();
              if (norm === 'otros') return true;
            }
            return false;
          }

          function isValidReorderCar(row) {
            return !!(row && (row.imagen || row.imagen2d) && !isOtrosCar(row.categoria));
          }

          async function fetchAllCarsForReorder() {
            try {
              var cached = window.__nachoCatalogCache;
              if (cached && typeof cached.body === 'string' && cached.body.charAt(0) === '[') {
                var parsed = JSON.parse(cached.body);
                if (Array.isArray(parsed) && parsed.length > 0) {
                  return parsed.filter(isValidReorderCar);
                }
              }
            } catch (_c) {}
            var cfg = getSupabaseConfig();
            if (!cfg) return [];
            var resp = await fetch(
              cfg.url + '/rest/v1/ca?select=id,nombre,imagen,imagen2d,categoria&order=id.asc',
              {
                headers: {
                  'apikey': cfg.key,
                  'Authorization': 'Bearer ' + cfg.key
                }
              }
            );
            if (!resp.ok) return [];
            var rows = await resp.json();
            if (!Array.isArray(rows)) return [];
            return rows.filter(isValidReorderCar);
          }

          var BULK_OFF_KEY = 'nacho_bulk_upsert_off_v1';

          function isBulkUpsertDisabled() {
            if (window.__nachoBulkUpsertDisabled) return true;
            try {
              var ts = parseInt(localStorage.getItem(BULK_OFF_KEY) || '0', 10);
              if (ts && (Date.now() - ts < 3600000)) {
                window.__nachoBulkUpsertDisabled = true;
                return true;
              }
            } catch (_e) {}
            return false;
          }

          function markBulkUpsertDisabled() {
            window.__nachoBulkUpsertDisabled = true;
            try { localStorage.setItem(BULK_OFF_KEY, String(Date.now())); } catch (_e) {}
          }

          async function fetchWithTimeout(url, opts, timeoutMs) {
            var ctrl = (typeof AbortController === 'function') ? new AbortController() : null;
            var timer = null;
            if (ctrl) {
              timer = setTimeout(function() { try { ctrl.abort(); } catch (_a) {} }, timeoutMs || 6000);
              opts = Object.assign({}, opts, { signal: ctrl.signal });
            }
            try {
              return await fetch(url, opts);
            } finally {
              if (timer) clearTimeout(timer);
            }
          }

          async function upsertBatch(cfg, jobs) {
            var rows = [];
            for (var i = 0; i < jobs.length; i++) {
              rows.push(Object.assign({ id: jobs[i].id }, jobs[i].newPayload));
            }
            var resp = await fetchWithTimeout(
              cfg.url + '/rest/v1/ca?on_conflict=id',
              {
                method: 'POST',
                headers: {
                  'apikey': cfg.key,
                  'Authorization': 'Bearer ' + cfg.key,
                  'Content-Type': 'application/json',
                  'Prefer': 'resolution=merge-duplicates,return=minimal'
                },
                body: JSON.stringify(rows)
              },
              5500
            );
            if (!resp.ok) {
              var err = new Error('HTTP ' + resp.status);
              err.status = resp.status;
              throw err;
            }
          }

          async function patchCarRow(cfg, id, payload) {
            var resp = await fetchWithTimeout(
              cfg.url + '/rest/v1/ca?id=eq.' + encodeURIComponent(id),
              {
                method: 'PATCH',
                headers: {
                  'apikey': cfg.key,
                  'Authorization': 'Bearer ' + cfg.key,
                  'Content-Type': 'application/json',
                  'Prefer': 'return=minimal'
                },
                body: JSON.stringify(payload)
              },
              6000
            );
            if (!resp.ok) {
              throw new Error('HTTP ' + resp.status);
            }
          }

          function applyCardVisual(cardEl, row, displayIndex) {
            if (!cardEl || !row) return;
            var img = cardEl.querySelector('img');
            var src = toThumbUrl(row.imagen || row.imagen2d || '');
            if (img && img.getAttribute('src') !== src) {
              img.src = src;
            }
            var numEl = cardEl.querySelector('.nacho-ro-num');
            if (numEl) numEl.textContent = String(displayIndex + 1);
            cardEl.setAttribute('data-ro-idx', String(displayIndex));
          }

          function removeGhost() {
            var g = document.getElementById(GHOST_ID);
            if (g && g.parentElement) g.parentElement.removeChild(g);
          }

          function closeReorderOverlay(forceNoReload) {
            removeGhost();
            var overlay = document.getElementById(OVERLAY_ID);
            if (overlay && overlay.parentElement) {
              overlay.parentElement.removeChild(overlay);
            }
            state.open = false;
            var wasDirty = state.dirty;
            state.dirty = false;
            if (!forceNoReload && wasDirty) {
              if (typeof window.__nachoInvalidateCatalogCache === 'function') {
                window.__nachoInvalidateCatalogCache();
              }
              try {
                window.location.replace(window.location.pathname || '/');
              } catch (_e) {
                window.location.reload();
              }
              return;
            }
            if (typeof window.irVistaPrincipal === 'function') {
              try { window.irVistaPrincipal(); } catch (_e) {}
            }
          }

          window.__nachoCloseReorderIfOpen = function() {
            if (!state.open) return false;
            var exitBtn = document.getElementById('nachoReorderExitBtn');
            if (exitBtn) {
              exitBtn.click();
            } else {
              closeReorderOverlay(false);
            }
            return true;
          };

          async function openReorderOverlay() {
            ensureStyles();
            var old = document.getElementById(OVERLAY_ID);
            if (old && old.parentElement) old.parentElement.removeChild(old);
            removeGhost();

            state.open = true;
            state.dirty = false;
            state.savingCount = 0;

            var overlay = document.createElement('div');
            overlay.id = OVERLAY_ID;

            var header = document.createElement('div');
            header.className = 'nacho-ro-header';

            var titleWrap = document.createElement('div');
            titleWrap.className = 'nacho-ro-title-wrap';

            var titleRow = document.createElement('div');
            titleRow.className = 'nacho-ro-title-row';

            var title = document.createElement('h3');
            title.className = 'nacho-ro-title';
            title.textContent = 'Reordenar';

            var countBadge = document.createElement('span');
            countBadge.className = 'nacho-ro-count';
            countBadge.textContent = '...';

            titleRow.appendChild(title);
            titleRow.appendChild(countBadge);

            var statusEl = document.createElement('div');
            statusEl.className = 'nacho-ro-status';
            statusEl.textContent = 'Cargando carros...';

            titleWrap.appendChild(titleRow);
            titleWrap.appendChild(statusEl);

            var exitBtn = document.createElement('button');
            exitBtn.id = 'nachoReorderExitBtn';
            exitBtn.type = 'button';
            exitBtn.textContent = 'Salir';
            exitBtn.onclick = function() {
              if (state.savingCount > 0) {
                exitBtn.disabled = true;
                setStatus('Guardando último cambio...', 'saving');
                state.saveChain.finally(function() {
                  closeReorderOverlay(false);
                });
              } else {
                closeReorderOverlay(false);
              }
            };

            header.appendChild(titleWrap);
            header.appendChild(exitBtn);

            var scrollEl = document.createElement('div');
            scrollEl.id = 'nachoReorderScroll';

            var grid = document.createElement('div');
            grid.id = 'nachoReorderGrid';
            grid.innerHTML = '<div class="nacho-ro-loading">Cargando carros...</div>';

            scrollEl.appendChild(grid);
            overlay.appendChild(header);
            overlay.appendChild(scrollEl);
            document.body.appendChild(overlay);

            var statusResetTimer = null;
            function setStatus(text, cls) {
              if (statusResetTimer) {
                clearTimeout(statusResetTimer);
                statusResetTimer = null;
              }
              statusEl.textContent = text;
              statusEl.className = 'nacho-ro-status' + (cls ? (' ' + cls) : '');
              if (cls === 'ok' || cls === 'error') {
                statusResetTimer = setTimeout(function() {
                  if (statusEl.isConnected && state.savingCount === 0) {
                    statusEl.textContent = 'Mantén 0.2s y desliza';
                    statusEl.className = 'nacho-ro-status';
                  }
                }, 2000);
              }
            }

            var cars = await fetchAllCarsForReorder();
            if (!overlay.isConnected) return;
            state.cars = cars;
            countBadge.textContent = String(cars.length);

            if (!cars.length) {
              grid.innerHTML = '<div class="nacho-ro-loading">No se pudieron cargar los carros.</div>';
              setStatus('Error al cargar', 'error');
              return;
            }

            setStatus('Mantén 0.2s y desliza', '');
            grid.innerHTML = '';

            var cardEls = [];
            for (var i = 0; i < cars.length; i++) {
              var car = cars[i];
              var card = document.createElement('div');
              card.className = 'nacho-ro-card';
              card.setAttribute('data-ro-idx', String(i));
              var img = document.createElement('img');
              img.src = toThumbUrl(car.imagen || car.imagen2d || '');
              img.alt = '';
              img.loading = 'lazy';
              img.decoding = 'async';
              img.draggable = false;
              var num = document.createElement('span');
              num.className = 'nacho-ro-num';
              num.textContent = String(i + 1);
              card.appendChild(img);
              card.appendChild(num);
              grid.appendChild(card);
              cardEls.push(card);
            }

            async function patchBatch(cfg, jobs, concurrency, onDone) {
              var idx = 0;
              var limit = Math.min(concurrency, jobs.length);
              var workers = [];
              for (var w = 0; w < limit; w++) {
                workers.push((async function() {
                  while (idx < jobs.length) {
                    var job = jobs[idx++];
                    await patchCarRow(cfg, job.id, job.newPayload);
                    onDone(job);
                  }
                })());
              }
              await Promise.all(workers);
            }

            function moveCarToIndex(srcIdx, dstIdx) {
              if (srcIdx === dstIdx || srcIdx < 0 || dstIdx < 0 || srcIdx >= cars.length || dstIdx >= cars.length) return;
              var cfg = getSupabaseConfig();
              if (!cfg) {
                setStatus('Error: sin conexión', 'error');
                return;
              }
              var lo = Math.min(srcIdx, dstIdx);
              var hi = Math.max(srcIdx, dstIdx);
              var slotIds = [];
              var oldPayloads = [];
              for (var i = lo; i <= hi; i++) {
                slotIds.push(cars[i].id);
                oldPayloads.push(toPayload(cars[i]));
              }
              var newPayloads = oldPayloads.slice();
              var moved = newPayloads.splice(srcIdx - lo, 1)[0];
              newPayloads.splice(dstIdx - lo, 0, moved);

              var jobs = [];
              for (var j = 0; j < slotIds.length; j++) {
                var slotIdx = lo + j;
                cars[slotIdx] = Object.assign({ id: slotIds[j] }, newPayloads[j]);
                applyCardVisual(cardEls[slotIdx], cars[slotIdx], slotIdx);
                jobs.push({ id: slotIds[j], oldPayload: oldPayloads[j], newPayload: newPayloads[j] });
              }

              state.dirty = true;
              if (typeof window.__nachoInvalidateCatalogCache === 'function') {
                window.__nachoInvalidateCatalogCache();
              }

              state.savingCount++;
              setStatus('Guardando orden...', 'saving');
              state.saveChain = state.saveChain.then(async function() {
                var applied = [];
                try {
                  var savedViaBulk = false;
                  if (!isBulkUpsertDisabled() && jobs.length > 2) {
                    try {
                      await upsertBatch(cfg, jobs);
                      savedViaBulk = true;
                    } catch (bulkErr) {
                      if (bulkErr && bulkErr.status && bulkErr.status >= 400 && bulkErr.status < 500) {
                        markBulkUpsertDisabled();
                      }
                    }
                  }
                  if (!savedViaBulk) {
                    setStatus('Guardando 0/' + jobs.length + '...', 'saving');
                    await patchBatch(cfg, jobs, 24, function(job) {
                      applied.push(job);
                      if (applied.length === jobs.length || applied.length % 10 === 0) {
                        setStatus('Guardando ' + applied.length + '/' + jobs.length + '...', 'saving');
                      }
                    });
                  }
                  state.savingCount = Math.max(0, state.savingCount - 1);
                  if (state.savingCount === 0) setStatus('Guardado ✓', 'ok');
                } catch (_err) {
                  for (var r = 0; r < applied.length; r++) {
                    try { await patchCarRow(cfg, applied[r].id, applied[r].oldPayload); } catch (_rb) {}
                  }
                  for (var k = 0; k < slotIds.length; k++) {
                    var rIdx = lo + k;
                    cars[rIdx] = Object.assign({ id: slotIds[k] }, oldPayloads[k]);
                    applyCardVisual(cardEls[rIdx], cars[rIdx], rIdx);
                  }
                  state.savingCount = Math.max(0, state.savingCount - 1);
                  setStatus('Error al guardar cambio', 'error');
                }
              });
            }

            // 0.2s long-press drag-insert-and-shift (touch + mouse) with smooth auto-scroll
            var holdTimer = null;
            var dragActive = false;
            var srcIdx = -1;
            var targetIdx = -1;
            var startX = 0;
            var startY = 0;
            var lastX = 0;
            var lastY = 0;
            var ghostEl = null;
            var ghostW = 0;
            var ghostH = 0;
            var autoScrollRaf = null;
            var autoScrollSpeed = 0;

            function clearHoldTimer() {
              if (holdTimer) {
                clearTimeout(holdTimer);
                holdTimer = null;
              }
              if (srcIdx >= 0 && cardEls[srcIdx]) {
                cardEls[srcIdx].classList.remove('nacho-ro-holding');
              }
            }

            function stopAutoScroll() {
              autoScrollSpeed = 0;
              if (autoScrollRaf) {
                cancelAnimationFrame(autoScrollRaf);
                autoScrollRaf = null;
              }
            }

            function tickAutoScroll() {
              if (!dragActive || autoScrollSpeed === 0) {
                autoScrollRaf = null;
                return;
              }
              scrollEl.scrollTop += autoScrollSpeed;
              updateHoverTarget(lastX, lastY);
              autoScrollRaf = requestAnimationFrame(tickAutoScroll);
            }

            function updateAutoScroll(y) {
              var rect = scrollEl.getBoundingClientRect();
              var edge = 64;
              if (y < rect.top + edge) {
                var ratioTop = Math.min(1, (rect.top + edge - y) / edge);
                autoScrollSpeed = -Math.round(5 + ratioTop * 14);
              } else if (y > rect.bottom - edge) {
                var ratioBot = Math.min(1, (y - (rect.bottom - edge)) / edge);
                autoScrollSpeed = Math.round(5 + ratioBot * 14);
              } else {
                autoScrollSpeed = 0;
              }
              if (autoScrollSpeed !== 0 && !autoScrollRaf) {
                autoScrollRaf = requestAnimationFrame(tickAutoScroll);
              } else if (autoScrollSpeed === 0) {
                stopAutoScroll();
              }
            }

            function positionGhost(x, y) {
              if (!ghostEl) return;
              var tx = Math.round(x - ghostW / 2);
              var ty = Math.round(y - ghostH / 2);
              ghostEl.style.transform = 'translate3d(' + tx + 'px,' + ty + 'px,0) scale(1.16)';
            }

            function updateHoverTarget(x, y) {
              var el = document.elementFromPoint(x, y);
              var card = el && typeof el.closest === 'function' ? el.closest('.nacho-ro-card') : null;
              var newIdx = card ? parseInt(card.getAttribute('data-ro-idx'), 10) : -1;
              if (isNaN(newIdx) || newIdx === srcIdx) newIdx = -1;
              if (newIdx !== targetIdx) {
                if (targetIdx >= 0 && cardEls[targetIdx]) {
                  cardEls[targetIdx].classList.remove('nacho-ro-drop-target');
                }
                targetIdx = newIdx;
                if (targetIdx >= 0 && cardEls[targetIdx]) {
                  cardEls[targetIdx].classList.add('nacho-ro-drop-target');
                }
              }
            }

            function beginDrag() {
              if (srcIdx < 0 || !cardEls[srcIdx]) return;
              dragActive = true;
              var card = cardEls[srcIdx];
              card.classList.remove('nacho-ro-holding');
              card.classList.add('nacho-ro-dragging');
              if (navigator && typeof navigator.vibrate === 'function') {
                try { navigator.vibrate(35); } catch (_v) {}
              }
              var rect = card.getBoundingClientRect();
              ghostW = Math.max(48, Math.round(rect.width));
              ghostH = Math.max(48, Math.round(rect.height));
              removeGhost();
              ghostEl = document.createElement('div');
              ghostEl.id = GHOST_ID;
              ghostEl.style.width = ghostW + 'px';
              ghostEl.style.height = ghostH + 'px';
              var gImg = document.createElement('img');
              gImg.src = toThumbUrl(cars[srcIdx].imagen || cars[srcIdx].imagen2d || '');
              ghostEl.appendChild(gImg);
              document.body.appendChild(ghostEl);
              positionGhost(lastX, lastY);
              setStatus('Desliza sobre otro carro y suelta', 'saving');
            }

            function flashLandedYellow(cardEl) {
              if (!cardEl || !cardEl.classList) return;
              if (cardEl.__nachoLandTimer) {
                clearTimeout(cardEl.__nachoLandTimer);
                cardEl.__nachoLandTimer = null;
              }
              cardEl.classList.remove('nacho-ro-landed');
              void cardEl.offsetWidth;
              cardEl.classList.add('nacho-ro-landed');
              cardEl.__nachoLandTimer = setTimeout(function() {
                cardEl.__nachoLandTimer = null;
                cardEl.classList.remove('nacho-ro-landed');
              }, 1850);
            }

            function endDrag(performSwap) {
              clearHoldTimer();
              stopAutoScroll();
              if (dragActive) {
                var a = srcIdx;
                var b = targetIdx;
                if (a >= 0 && cardEls[a]) cardEls[a].classList.remove('nacho-ro-dragging');
                if (b >= 0 && cardEls[b]) cardEls[b].classList.remove('nacho-ro-drop-target');
                removeGhost();
                ghostEl = null;
                dragActive = false;
                if (performSwap && a >= 0 && b >= 0 && a !== b) {
                  moveCarToIndex(a, b);
                  flashLandedYellow(cardEls[b]);
                } else if (state.savingCount === 0) {
                  setStatus('Mantén 0.2s y desliza', '');
                }
              }
              srcIdx = -1;
              targetIdx = -1;
            }

            function startHold(card, x, y) {
              if (!card || dragActive) return;
              var idx = parseInt(card.getAttribute('data-ro-idx'), 10);
              if (isNaN(idx)) return;
              clearHoldTimer();
              srcIdx = idx;
              targetIdx = -1;
              startX = x;
              startY = y;
              lastX = x;
              lastY = y;
              holdTimer = setTimeout(beginDrag, HOLD_MS);
            }

            grid.addEventListener('touchstart', function(e) {
              if (!e.touches || e.touches.length !== 1) {
                endDrag(false);
                return;
              }
              var card = e.target && typeof e.target.closest === 'function' ? e.target.closest('.nacho-ro-card') : null;
              if (!card) return;
              var t = e.touches[0];
              startHold(card, t.clientX, t.clientY);
            }, { passive: true });

            grid.addEventListener('touchmove', function(e) {
              if (!e.touches || !e.touches.length) return;
              var t = e.touches[0];
              lastX = t.clientX;
              lastY = t.clientY;
              if (!dragActive) {
                if (holdTimer && (Math.abs(lastX - startX) > 10 || Math.abs(lastY - startY) > 10)) {
                  endDrag(false);
                }
                return;
              }
              if (e.cancelable) e.preventDefault();
              positionGhost(lastX, lastY);
              updateHoverTarget(lastX, lastY);
              updateAutoScroll(lastY);
            }, { passive: false });

            grid.addEventListener('touchend', function() {
              endDrag(true);
            }, { passive: true });

            grid.addEventListener('touchcancel', function() {
              endDrag(false);
            }, { passive: true });

            grid.addEventListener('mousedown', function(e) {
              if (e.button !== 0) return;
              var card = e.target && typeof e.target.closest === 'function' ? e.target.closest('.nacho-ro-card') : null;
              if (!card) return;
              startHold(card, e.clientX, e.clientY);
            });

            window.addEventListener('mousemove', function(e) {
              if (!state.open || (!holdTimer && !dragActive)) return;
              lastX = e.clientX;
              lastY = e.clientY;
              if (!dragActive) {
                if (holdTimer && (Math.abs(lastX - startX) > 10 || Math.abs(lastY - startY) > 10)) {
                  endDrag(false);
                }
                return;
              }
              positionGhost(lastX, lastY);
              updateHoverTarget(lastX, lastY);
              updateAutoScroll(lastY);
            });

            window.addEventListener('mouseup', function() {
              if (!state.open) return;
              endDrag(true);
            });
          }

          function createReorderButton() {
            var btn = document.createElement('button');
            btn.id = BTN_ID;
            btn.type = 'button';
            btn.innerHTML =
              '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' +
              '<path d="M7 16V4m0 0L3 8m4-4 4 4"/>' +
              '<path d="M17 8v12m0 0 4-4m-4 4-4-4"/>' +
              '</svg>' +
              '<span>Reordenar</span>';
            btn.addEventListener('click', function(e) {
              e.preventDefault();
              e.stopPropagation();
              requestOpenReorder();
            });
            return btn;
          }

          function ensureReorderButton() {
            ensureStyles();
            installPasswordHooks();
            var container = document.getElementById('contenedorConfigBotones');
            if (!container) return;
            var fijar = container.querySelector('.check-mantener-vista');
            var btn = document.getElementById(BTN_ID);
            if (!btn) {
              btn = createReorderButton();
            }
            if (fijar && fijar.parentElement === container) {
              if (btn.parentElement !== container || fijar.nextElementSibling !== btn) {
                container.insertBefore(btn, fijar.nextSibling);
              }
              return;
            }
            var updateBtn = document.getElementById('nacho-android-update-btn');
            if (updateBtn && updateBtn.parentElement === container) {
              if (btn.parentElement !== container || btn.nextElementSibling !== updateBtn) {
                container.insertBefore(btn, updateBtn);
              }
              return;
            }
            if (btn.parentElement !== container) {
              container.appendChild(btn);
            }
          }

          window.__nachoSyncReorderButton = ensureReorderButton;
          ensureReorderButton();
        })();
    """.trimIndent()
}
