package com.example.ui

/**
 * Intercepts brand-new car uploads (`POST /rest/v1/ca` excluding category `otros`)
 * and prompts the user: "¿Dónde quieres ubicar el carro?" with two options:
 *  - "Default": leaves the car at the end as usual.
 *  - "Ubicar": opens a 5-column placement window showing a slightly faded preview
 *    of the new car in the header, and small circular "+" buttons on every division
 *    between cars. Tapping "+" previews the car at that exact slot (shifting following
 *    cars aside) with a bottom bar ordered "Salir | Cancelar | OK".
 */
object WebNewCarPlacer {
    fun buildJsInjector(): String = """
        (function() {
          if (window.__nachoNewCarPlacerInstalled) return;
          window.__nachoNewCarPlacerInstalled = true;

          var STYLE_ID = 'nacho-new-car-placer-styles-v1';
          var PROMPT_ID = 'nachoPlacePromptModal';
          var OVERLAY_ID = 'nachoPlaceOverlay';
          var UNSAVED_KEY = 'nacho_unsaved_new_car_ids_v1';

          var pendingCar = null;
          var fallbackTimer = null;

          function ensureStyles() {
            if (document.getElementById(STYLE_ID)) return;
            var style = document.createElement('style');
            style.id = STYLE_ID;
            style.textContent = [
              '#' + PROMPT_ID + ' {',
              '  position: fixed;',
              '  inset: 0;',
              '  z-index: 48000;',
              '  background: rgba(2, 6, 23, 0.78);',
              '  display: flex;',
              '  align-items: center;',
              '  justify-content: center;',
              '  padding: 20px;',
              '  font-family: system-ui, -apple-system, sans-serif;',
              '}',
              '.nacho-pp-card {',
              '  width: 100%;',
              '  max-width: 340px;',
              '  background: linear-gradient(180deg, #0F172A 0%, #0B1224 100%);',
              '  border: 2px solid rgba(56, 189, 248, 0.55);',
              '  border-radius: 18px;',
              '  padding: 18px 16px 16px 16px;',
              '  box-shadow: 0 20px 44px rgba(0, 0, 0, 0.65), 0 0 22px rgba(14, 165, 233, 0.25);',
              '  text-align: center;',
              '  color: #F8FAFC;',
              '}',
              '.nacho-pp-thumb {',
              '  width: 120px;',
              '  height: 82px;',
              '  object-fit: contain;',
              '  background: #FFFFFF;',
              '  border-radius: 12px;',
              '  border: 2px solid rgba(34, 211, 238, 0.72);',
              '  padding: 4px;',
              '  margin: 0 auto 12px auto;',
              '  display: block;',
              '}',
              '.nacho-pp-title {',
              '  font-size: 16px;',
              '  font-weight: 800;',
              '  margin: 0 0 14px 0;',
              '  line-height: 1.25;',
              '  color: #F8FAFC;',
              '}',
              '.nacho-pp-actions {',
              '  display: grid;',
              '  grid-template-columns: 1fr 1fr;',
              '  gap: 10px;',
              '}',
              '.nacho-pp-btn {',
              '  height: 44px;',
              '  border-radius: 12px;',
              '  font-size: 14px;',
              '  font-weight: 800;',
              '  border: none;',
              '  cursor: pointer;',
              '  touch-action: manipulation;',
              '}',
              '.nacho-pp-btn-default {',
              '  background: linear-gradient(135deg, #334155 0%, #1E293B 100%);',
              '  color: #E2E8F0;',
              '  border: 1px solid rgba(148, 163, 184, 0.40);',
              '}',
              '.nacho-pp-btn-ubicar {',
              '  background: linear-gradient(135deg, #10B981 0%, #059669 100%);',
              '  color: #FFFFFF;',
              '  border: 1px solid rgba(110, 231, 183, 0.55);',
              '  box-shadow: 0 4px 14px rgba(16, 185, 129, 0.42);',
              '}',
              '#' + OVERLAY_ID + ' {',
              '  position: fixed;',
              '  inset: 0;',
              '  z-index: 47000;',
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
              '.nacho-pl-header {',
              '  display: flex;',
              '  align-items: center;',
              '  justify-content: space-between;',
              '  gap: 8px;',
              '  padding: 9px 10px;',
              '  background: rgba(11, 18, 36, 0.96);',
              '  border-bottom: 1px solid rgba(56, 189, 248, 0.28);',
              '  box-shadow: 0 4px 14px rgba(0, 0, 0, 0.42);',
              '  flex: 0 0 auto;',
              '}',
              '.nacho-pl-title-wrap {',
              '  display: flex;',
              '  flex-direction: column;',
              '  min-width: 0;',
              '  flex: 1 1 auto;',
              '  gap: 2px;',
              '}',
              '.nacho-pl-title {',
              '  font-size: 15px;',
              '  font-weight: 800;',
              '  margin: 0;',
              '  color: #F8FAFC;',
              '  line-height: 1.15;',
              '}',
              '.nacho-pl-status {',
              '  font-size: 11px;',
              '  font-weight: 600;',
              '  color: #94A3B8;',
              '  white-space: nowrap;',
              '  overflow: hidden;',
              '  text-overflow: ellipsis;',
              '}',
              '.nacho-pl-status.saving { color: #FDE047; }',
              '.nacho-pl-status.ok { color: #4ADE80; }',
              '.nacho-pl-status.error { color: #FCA5A5; }',
              '.nacho-pl-right {',
              '  display: flex;',
              '  align-items: center;',
              '  gap: 8px;',
              '  flex: 0 0 auto;',
              '}',
              '#nachoPlaceHeaderCar {',
              '  width: 44px;',
              '  height: 38px;',
              '  border-radius: 8px;',
              '  border: 2px dashed rgba(250, 204, 21, 0.85);',
              '  background: rgba(255, 255, 255, 0.90);',
              '  padding: 2px;',
              '  box-sizing: border-box;',
              '  object-fit: contain;',
              '  opacity: 0.72;',
              '  transition: opacity 180ms ease;',
              '}',
              '#nachoPlaceHeaderCar.nacho-pl-in-grid {',
              '  opacity: 0.24;',
              '}',
              '#nachoPlaceExitBtn {',
              '  height: 40px;',
              '  min-width: 72px;',
              '  padding: 0 14px;',
              '  border-radius: 10px;',
              '  border: 1px solid rgba(252, 165, 165, 0.45);',
              '  background: linear-gradient(135deg, #E11D48 0%, #BE123C 100%);',
              '  color: #FFFFFF;',
              '  font-size: 13px;',
              '  font-weight: 800;',
              '  cursor: pointer;',
              '  touch-action: manipulation;',
              '  flex: 1 1 0;',
              '}',
              '#nachoPlaceExitBtn:disabled {',
              '  opacity: 0.5;',
              '}',
              '#nachoPlaceScroll {',
              '  flex: 1 1 auto;',
              '  overflow-y: auto;',
              '  overflow-x: hidden;',
              '  -webkit-overflow-scrolling: touch;',
              '  padding: 12px 16px 124px 16px;',
              '  box-sizing: border-box;',
              '}',
              '#nachoPlaceGrid {',
              '  display: grid;',
              '  grid-template-columns: repeat(5, minmax(0, 1fr));',
              '  column-gap: 12px;',
              '  row-gap: 12px;',
              '  width: 100%;',
              '  box-sizing: border-box;',
              '}',
              '.nacho-pl-card {',
              '  position: relative;',
              '  display: flex;',
              '  align-items: center;',
              '  justify-content: center;',
              '  background: #FFFFFF;',
              '  border-radius: 8px;',
              '  border: 1.5px solid rgba(34, 211, 238, 0.62);',
              '  padding: 3px 2px 2px 2px;',
              '  box-sizing: border-box;',
              '  min-width: 0;',
              '  aspect-ratio: 1 / 1.02;',
              '  overflow: visible;',
              '}',
              '.nacho-pl-card img {',
              '  width: 100%;',
              '  height: 100%;',
              '  object-fit: contain;',
              '  border-radius: 6px;',
              '  pointer-events: none;',
              '  display: block;',
              '}',
              '.nacho-pl-num {',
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
              '  font-variant-numeric: tabular-nums;',
              '}',
              '@keyframes nachoPlPreviewPulse {',
              '  0%, 100% { box-shadow: 0 0 0 3px rgba(250, 204, 21, 0.85), 0 0 14px rgba(250, 204, 21, 0.72); }',
              '  50% { box-shadow: 0 0 0 4px rgba(253, 224, 71, 1), 0 0 22px rgba(250, 204, 21, 0.95); }',
              '}',
              '.nacho-pl-card.nacho-pl-preview-card {',
              '  border: 3px solid #FACC15;',
              '  background: #FEF9C3;',
              '  z-index: 5;',
              '  animation: nachoPlPreviewPulse 0.9s ease-in-out infinite;',
              '}',
              '.nacho-pl-plus {',
              '  position: absolute;',
              '  top: 50%;',
              '  transform: translateY(-50%);',
              '  width: 20px;',
              '  height: 20px;',
              '  padding: 0;',
              '  border-radius: 50%;',
              '  border: 1.5px solid #ECFDF5;',
              '  background: linear-gradient(135deg, #22C55E 0%, #059669 100%);',
              '  color: #FFFFFF;',
              '  font-size: 14px;',
              '  font-weight: 900;',
              '  line-height: 17px;',
              '  display: flex;',
              '  align-items: center;',
              '  justify-content: center;',
              '  box-shadow: 0 2px 7px rgba(16, 185, 129, 0.60);',
              '  z-index: 8;',
              '  cursor: pointer;',
              '  touch-action: manipulation;',
              '}',
              '.nacho-pl-plus::after {',
              '  content: "";',
              '  position: absolute;',
              '  inset: -10px;',
              '}',
              '.nacho-pl-plus-before {',
              '  left: -16px;',
              '}',
              '.nacho-pl-plus-after {',
              '  right: -16px;',
              '}',
              '#nachoPlaceGrid.nacho-pl-previewing .nacho-pl-plus {',
              '  display: none !important;',
              '}',
              '#nachoPlaceConfirmBar {',
              '  position: fixed;',
              '  left: 12px;',
              '  right: 12px;',
              '  bottom: 16px;',
              '  z-index: 47500;',
              '  background: rgba(15, 23, 42, 0.96);',
              '  border: 2px solid rgba(56, 189, 248, 0.48);',
              '  border-radius: 14px;',
              '  padding: 10px 12px;',
              '  box-shadow: 0 12px 28px rgba(0, 0, 0, 0.65);',
              '  display: flex;',
              '  flex-direction: column;',
              '  align-items: stretch;',
              '  gap: 8px;',
              '}',
              '#nachoPlaceConfirmBar.nacho-open {',
              '  border-color: #FACC15;',
              '  box-shadow: 0 12px 28px rgba(0, 0, 0, 0.65), 0 0 18px rgba(250, 204, 21, 0.35);',
              '}',
              '.nacho-pl-confirm-text {',
              '  font-size: 12px;',
              '  font-weight: 700;',
              '  color: #CBD5E1;',
              '  text-align: center;',
              '  min-width: 0;',
              '  line-height: 1.2;',
              '}',
              '#nachoPlaceConfirmBar.nacho-open .nacho-pl-confirm-text {',
              '  color: #FEF08A;',
              '}',
              '.nacho-pl-confirm-btns {',
              '  display: flex;',
              '  align-items: center;',
              '  gap: 8px;',
              '  width: 100%;',
              '}',
              '.nacho-pl-cbtn {',
              '  height: 40px;',
              '  min-width: 72px;',
              '  padding: 0 12px;',
              '  border-radius: 10px;',
              '  font-size: 13px;',
              '  font-weight: 800;',
              '  border: none;',
              '  cursor: pointer;',
              '  touch-action: manipulation;',
              '  flex: 1 1 0;',
              '}',
              '.nacho-pl-cbtn:disabled {',
              '  opacity: 0.45;',
              '}',
              '#nachoPlaceConfirmBar:not(.nacho-open) #nachoPlaceCancelBtn,',
              '#nachoPlaceConfirmBar:not(.nacho-open) #nachoPlaceOkBtn {',
              '  display: none;',
              '}',
              '#nachoPlaceConfirmBar:not(.nacho-open) #nachoPlaceExitBtn {',
              '  flex: 0 0 auto;',
              '  min-width: 112px;',
              '  align-self: flex-start;',
              '}',
              '#nachoPlaceConfirmBar:not(.nacho-open) .nacho-pl-confirm-btns {',
              '  justify-content: flex-start;',
              '}',
              '#nachoPlaceOkBtn {',
              '  background: linear-gradient(135deg, #22C55E 0%, #15803D 100%);',
              '  color: #FFFFFF;',
              '  border: 1px solid rgba(134, 239, 172, 0.55);',
              '}',
              '#nachoPlaceCancelBtn {',
              '  background: linear-gradient(135deg, #475569 0%, #334155 100%);',
              '  color: #F8FAFC;',
              '  border: 1px solid rgba(148, 163, 184, 0.40);',
              '}',
              '.nacho-pl-loading {',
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

          function transferUnsavedCarId(oldId, newId) {
            try {
              var raw = localStorage.getItem(UNSAVED_KEY);
              if (!raw) return;
              var map = JSON.parse(raw);
              if (map && map[String(oldId)]) {
                delete map[String(oldId)];
                map[String(newId)] = true;
                localStorage.setItem(UNSAVED_KEY, JSON.stringify(map));
                if (window.__nachoNewCarIds) {
                  delete window.__nachoNewCarIds[String(oldId)];
                  window.__nachoNewCarIds[String(newId)] = true;
                }
              }
            } catch (_e) {}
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

          function saveFreshCatalogForReload(rows) {
            try {
              if (!Array.isArray(rows) || !rows.length || !window.sessionStorage) return;
              window.sessionStorage.setItem('nacho_fresh_catalog_v1', JSON.stringify({
                body: JSON.stringify(rows),
                at: Date.now()
              }));
            } catch (_e) {}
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
            if (!resp.ok) throw new Error('HTTP ' + resp.status);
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

          function readRawCachedRows() {
            try {
              var cached = window.__nachoCatalogCache;
              if (cached && typeof cached.body === 'string' && cached.body.charAt(0) === '[') {
                var parsed = JSON.parse(cached.body);
                if (Array.isArray(parsed) && parsed.length > 0) return parsed;
              }
            } catch (_e) {}
            return null;
          }

          async function fetchAllRowsWithOtros() {
            var cachedRows = readRawCachedRows();
            if (cachedRows && cachedRows.length) return cachedRows;
            var cfg = getSupabaseConfig();
            if (!cfg) return [];
            var resp = await fetchWithTimeout(
              cfg.url + '/rest/v1/ca?select=id,nombre,imagen,imagen2d,categoria&order=id.asc',
              {
                headers: {
                  'apikey': cfg.key,
                  'Authorization': 'Bearer ' + cfg.key
                }
              },
              8000
            );
            if (!resp.ok) return [];
            var rows = await resp.json();
            return Array.isArray(rows) ? rows : [];
          }

          async function fetchAllNonOtrosCars(ensureCar) {
            var raw = await fetchAllRowsWithOtros();
            window.__nachoPlaceFullSnapshot = raw.slice();
            var filtered = raw.filter(function(r) { return r && (r.imagen || r.imagen2d) && !isOtrosCar(r.categoria); });
            if (ensureCar && ensureCar.imagen) {
              var found = false;
              for (var i = filtered.length - 1; i >= 0; i--) {
                if ((ensureCar.id !== undefined && String(filtered[i].id) === String(ensureCar.id)) ||
                    String(filtered[i].imagen || '') === String(ensureCar.imagen || '')) {
                  found = true;
                  break;
                }
              }
              if (!found && ensureCar.id !== undefined) {
                filtered.push(ensureCar);
                window.__nachoPlaceFullSnapshot.push(ensureCar);
              }
            }
            return filtered;
          }

          function hideSuccessModal() {
            try {
              var el = document.getElementById('modalSubidaExito');
              if (el && window.bootstrap && window.bootstrap.Modal) {
                var inst = window.bootstrap.Modal.getInstance(el);
                if (inst && typeof inst.hide === 'function') inst.hide();
              }
            } catch (_e) {}
          }

          function closePrompt() {
            var old = document.getElementById(PROMPT_ID);
            if (old && old.parentElement) old.parentElement.removeChild(old);
          }

          function closePlacementOverlay() {
            var old = document.getElementById(OVERLAY_ID);
            if (old && old.parentElement) old.parentElement.removeChild(old);
          }

          async function openPlacementOverlay(newCarInfo) {
            ensureStyles();
            closePrompt();
            closePlacementOverlay();

            var overlay = document.createElement('div');
            overlay.id = OVERLAY_ID;

            var header = document.createElement('div');
            header.className = 'nacho-pl-header';

            var titleWrap = document.createElement('div');
            titleWrap.className = 'nacho-pl-title-wrap';

            var title = document.createElement('h3');
            title.className = 'nacho-pl-title';
            title.textContent = 'Ubicar carro';

            var statusEl = document.createElement('div');
            statusEl.className = 'nacho-pl-status';
            statusEl.textContent = 'Cargando carros...';

            titleWrap.appendChild(title);
            titleWrap.appendChild(statusEl);

            var rightWrap = document.createElement('div');
            rightWrap.className = 'nacho-pl-right';

            var headerCar = document.createElement('img');
            headerCar.id = 'nachoPlaceHeaderCar';
            headerCar.src = toThumbUrl(newCarInfo.imagen || '');
            headerCar.alt = 'Carro nuevo';

            rightWrap.appendChild(headerCar);

            header.appendChild(titleWrap);
            header.appendChild(rightWrap);

            var scrollEl = document.createElement('div');
            scrollEl.id = 'nachoPlaceScroll';

            var grid = document.createElement('div');
            grid.id = 'nachoPlaceGrid';
            grid.innerHTML = '<div class="nacho-pl-loading">Cargando carros...</div>';
            scrollEl.appendChild(grid);

            var confirmBar = document.createElement('div');
            confirmBar.id = 'nachoPlaceConfirmBar';

            var confirmText = document.createElement('div');
            confirmText.className = 'nacho-pl-confirm-text';
            confirmText.textContent = 'Toca un + para ubicar el carro';

            var confirmBtns = document.createElement('div');
            confirmBtns.className = 'nacho-pl-confirm-btns';

            var exitBtn = document.createElement('button');
            exitBtn.id = 'nachoPlaceExitBtn';
            exitBtn.type = 'button';
            exitBtn.textContent = 'Salir';
            exitBtn.onclick = function() {
              if (saving) return;
              closePlacementOverlay();
            };

            var okBtn = document.createElement('button');
            okBtn.id = 'nachoPlaceOkBtn';
            okBtn.className = 'nacho-pl-cbtn';
            okBtn.type = 'button';
            okBtn.textContent = 'OK';

            var cancelBtn = document.createElement('button');
            cancelBtn.id = 'nachoPlaceCancelBtn';
            cancelBtn.className = 'nacho-pl-cbtn';
            cancelBtn.type = 'button';
            cancelBtn.textContent = 'Cancelar';

            confirmBtns.appendChild(exitBtn);
            confirmBtns.appendChild(cancelBtn);
            confirmBtns.appendChild(okBtn);
            confirmBar.appendChild(confirmText);
            confirmBar.appendChild(confirmBtns);

            overlay.appendChild(header);
            overlay.appendChild(scrollEl);
            overlay.appendChild(confirmBar);
            document.body.appendChild(overlay);

            function setStatus(txt, cls) {
              statusEl.textContent = txt;
              statusEl.className = 'nacho-pl-status' + (cls ? (' ' + cls) : '');
            }

            var allRows = await fetchAllNonOtrosCars(newCarInfo);
            if (!overlay.isConnected) return;

            var srcIdx = -1;
            for (var f = allRows.length - 1; f >= 0; f--) {
              if ((newCarInfo.id !== undefined && String(allRows[f].id) === String(newCarInfo.id)) ||
                  String(allRows[f].imagen || '') === String(newCarInfo.imagen || '')) {
                srcIdx = f;
                break;
              }
            }
            if (srcIdx < 0) {
              grid.innerHTML = '<div class="nacho-pl-loading">No se encontró el carro recién subido.</div>';
              setStatus('Error al ubicar', 'error');
              return;
            }

            var newCarRow = allRows[srcIdx];
            var others = allRows.slice(0, srcIdx).concat(allRows.slice(srcIdx + 1));
            var previewIdx = -1;
            var saving = false;

            function makeCard(row, displayNum, isPreview) {
              var card = document.createElement('div');
              card.className = 'nacho-pl-card' + (isPreview ? ' nacho-pl-preview-card' : '');
              var img = document.createElement('img');
              img.src = toThumbUrl(row.imagen || row.imagen2d || '');
              img.alt = '';
              img.loading = 'lazy';
              img.decoding = 'async';
              var num = document.createElement('span');
              num.className = 'nacho-pl-num';
              num.textContent = String(displayNum);
              card.appendChild(img);
              card.appendChild(num);
              return card;
            }

            function makePlusBtn(insertPos, sideClass) {
              var btn = document.createElement('button');
              btn.type = 'button';
              btn.className = 'nacho-pl-plus ' + sideClass;
              btn.setAttribute('aria-label', 'Ubicar en posición ' + (insertPos + 1));
              btn.textContent = '+';
              btn.addEventListener('click', function(e) {
                e.preventDefault();
                e.stopPropagation();
                if (saving) return;
                previewIdx = insertPos;
                renderGrid();
              });
              return btn;
            }

            function renderGrid() {
              grid.innerHTML = '';
              var isPreviewing = previewIdx >= 0;
              if (isPreviewing) {
                grid.classList.add('nacho-pl-previewing');
                headerCar.classList.add('nacho-pl-in-grid');
                confirmText.textContent = 'Posición #' + (previewIdx + 1);
                confirmBar.classList.add('nacho-open');
                setStatus('¿Te gusta aquí? Pulsa OK o Cancelar', 'saving');
              } else {
                grid.classList.remove('nacho-pl-previewing');
                headerCar.classList.remove('nacho-pl-in-grid');
                confirmBar.classList.remove('nacho-open');
                confirmText.textContent = 'Toca un + para ubicar el carro';
                setStatus('Toca un + para ubicar el carro', '');
              }

              var list = isPreviewing
                ? others.slice(0, previewIdx).concat([newCarRow], others.slice(previewIdx))
                : others;

              if (!list.length && !isPreviewing) {
                var soloWrap = document.createElement('div');
                soloWrap.className = 'nacho-pl-loading';
                soloWrap.textContent = 'Toca + para ubicar como primero';
                grid.appendChild(soloWrap);
                return;
              }

              var previewEl = null;
              for (var i = 0; i < list.length; i++) {
                var isThisPreview = isPreviewing && i === previewIdx;
                var card = makeCard(list[i], i + 1, isThisPreview);
                if (!isPreviewing) {
                  if (i === 0) {
                    card.appendChild(makePlusBtn(0, 'nacho-pl-plus-before'));
                  }
                  card.appendChild(makePlusBtn(i + 1, 'nacho-pl-plus-after'));
                }
                if (isThisPreview) previewEl = card;
                grid.appendChild(card);
              }
              if (previewEl && typeof previewEl.scrollIntoView === 'function') {
                setTimeout(function() {
                  try { previewEl.scrollIntoView({ block: 'center', behavior: 'smooth' }); } catch (_s) {}
                }, 40);
              }
            }

            cancelBtn.onclick = function() {
              if (saving) return;
              previewIdx = -1;
              renderGrid();
            };

            okBtn.onclick = async function() {
              if (saving || previewIdx < 0) return;
              var cfg = getSupabaseConfig();
              if (!cfg) {
                setStatus('Error: sin conexión', 'error');
                return;
              }
              saving = true;
              okBtn.disabled = true;
              cancelBtn.disabled = true;
              exitBtn.disabled = true;

              var desired = others.slice(0, previewIdx).concat([newCarRow], others.slice(previewIdx));
              var jobs = [];
              var finalIdForNewCar = newCarRow.id;
              for (var j = 0; j < allRows.length; j++) {
                if (String(allRows[j].id) !== String(desired[j].id)) {
                  jobs.push({
                    id: allRows[j].id,
                    oldPayload: toPayload(allRows[j]),
                    newPayload: toPayload(desired[j])
                  });
                }
                if (j === previewIdx) {
                  finalIdForNewCar = allRows[j].id;
                }
              }

              if (!jobs.length) {
                closePlacementOverlay();
                return;
              }

              setStatus('Guardando ubicación...', 'saving');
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
                if (String(newCarRow.id) !== String(finalIdForNewCar)) {
                  transferUnsavedCarId(newCarRow.id, finalIdForNewCar);
                }
                // Build exact post-save snapshot and refresh DOM in-place in 0ms (fallback to reload only if needed)
                var savedSnap = null;
                try {
                  var snap = Array.isArray(window.__nachoPlaceFullSnapshot) ? window.__nachoPlaceFullSnapshot.slice() : [];
                  if (snap.length) {
                    var jobMap = {};
                    for (var jm = 0; jm < jobs.length; jm++) jobMap[String(jobs[jm].id)] = jobs[jm].newPayload;
                    for (var si = 0; si < snap.length; si++) {
                      var rep = jobMap[String(snap[si].id)];
                      if (rep) snap[si] = Object.assign({ id: snap[si].id }, rep);
                    }
                    savedSnap = snap;
                    if (typeof window.__nachoSetCatalogCacheRows === 'function') {
                      window.__nachoSetCatalogCacheRows(snap);
                    } else {
                      window.__nachoCatalogCache = {
                        body: JSON.stringify(snap),
                        contentType: 'application/json; charset=utf-8',
                        at: Date.now()
                      };
                    }
                  }
                } catch (_sfErr) {}
                setStatus('Ubicado ✓', 'ok');
                setTimeout(function() {
                  closePlacementOverlay();
                  try {
                    if (window.sessionStorage) {
                      window.sessionStorage.setItem('nacho_scroll_to_car_v1', JSON.stringify({
                        id: finalIdForNewCar,
                        imagen: newCarRow && newCarRow.imagen ? String(newCarRow.imagen) : '',
                        at: Date.now()
                      }));
                    }
                  } catch (_scErr) {}
                  if (savedSnap) saveFreshCatalogForReload(savedSnap);
                  try {
                    window.location.replace(window.location.pathname || '/');
                  } catch (_e) {
                    window.location.reload();
                  }
                }, 40);
              } catch (_err) {
                for (var r = 0; r < applied.length; r++) {
                  try { await patchCarRow(cfg, applied[r].id, applied[r].oldPayload); } catch (_rb) {}
                }
                saving = false;
                okBtn.disabled = false;
                cancelBtn.disabled = false;
                exitBtn.disabled = false;
                setStatus('Error al guardar ubicación', 'error');
              }
            };

            renderGrid();
          }

          function showPlacementPrompt(carInfo) {
            if (!carInfo || !carInfo.imagen) return;
            ensureStyles();
            closePrompt();

            var modal = document.createElement('div');
            modal.id = PROMPT_ID;

            var card = document.createElement('div');
            card.className = 'nacho-pp-card';

            var img = document.createElement('img');
            img.className = 'nacho-pp-thumb';
            img.src = toThumbUrl(carInfo.imagen);
            img.alt = 'Carro nuevo';

            var title = document.createElement('h4');
            title.className = 'nacho-pp-title';
            title.textContent = '¿Dónde quieres ubicar el carro?';

            var actions = document.createElement('div');
            actions.className = 'nacho-pp-actions';

            var btnDefault = document.createElement('button');
            btnDefault.type = 'button';
            btnDefault.className = 'nacho-pp-btn nacho-pp-btn-default';
            btnDefault.textContent = 'Default';
            btnDefault.onclick = function() {
              closePrompt();
              var targetInfo = {
                id: carInfo && carInfo.id !== undefined ? carInfo.id : null,
                imagen: carInfo && carInfo.imagen ? String(carInfo.imagen) : '',
                at: Date.now()
              };
              if (carInfo && carInfo.__fromFastUpload) {
                if (typeof window.__nachoAppendNewCarDefault === 'function' && window.__nachoAppendNewCarDefault(carInfo)) {
                  return;
                }
                window.__nachoBlockAutoTopUntil = Date.now() + 2800;
                var cached = readRawCachedRows();
                try {
                  if (window.sessionStorage) {
                    window.sessionStorage.setItem('nacho_scroll_to_car_v1', JSON.stringify(targetInfo));
                  }
                } catch (_scErr) {}
                if (cached && cached.length) saveFreshCatalogForReload(cached);
                try {
                  window.location.replace(window.location.pathname || '/');
                } catch (_e) {
                  window.location.reload();
                }
              } else if (typeof window.__nachoScrollToCar === 'function') {
                window.__nachoScrollToCar(targetInfo);
              }
            };

            var btnUbicar = document.createElement('button');
            btnUbicar.type = 'button';
            btnUbicar.className = 'nacho-pp-btn nacho-pp-btn-ubicar';
            btnUbicar.textContent = 'Ubicar';
            btnUbicar.onclick = function() {
              openPlacementOverlay(carInfo);
            };

            actions.appendChild(btnDefault);
            actions.appendChild(btnUbicar);
            card.appendChild(img);
            card.appendChild(title);
            card.appendChild(actions);
            modal.appendChild(card);
            document.body.appendChild(modal);
          }

          function triggerPendingPrompt() {
            if (!pendingCar) return;
            var car = pendingCar;
            pendingCar = null;
            if (fallbackTimer) {
              clearTimeout(fallbackTimer);
              fallbackTimer = null;
            }
            hideSuccessModal();
            showPlacementPrompt(car);
          }

          function bindSuccessModalListener() {
            var modal = document.getElementById('modalSubidaExito');
            if (modal && !modal.getAttribute('data-nacho-place-bound')) {
              modal.setAttribute('data-nacho-place-bound', 'true');
              modal.addEventListener('shown.bs.modal', function() {
                if (pendingCar) {
                  setTimeout(triggerPendingPrompt, 120);
                }
              });
            }
          }

          function hookFetchForNewCars() {
            if (typeof window.fetch !== 'function' || window.__nachoPlaceFetchHooked) return;
            window.__nachoPlaceFetchHooked = true;
            var origFetch = window.fetch;
            window.fetch = function(input, init) {
              var url = typeof input === 'string' ? input : (input && input.url ? input.url : '');
              var method = (init && init.method ? String(init.method) : (input && input.method ? String(input.method) : 'GET')).toUpperCase();
              var isNewCarPost = method === 'POST' && url.indexOf('/rest/v1/ca') !== -1 && url.indexOf('id=eq.') === -1 && url.indexOf('on_conflict=') === -1;
              var preferHeader = '';
              try {
                if (init && init.headers) {
                  if (typeof init.headers.get === 'function') preferHeader = String(init.headers.get('Prefer') || '');
                  else preferHeader = String(init.headers['Prefer'] || init.headers['prefer'] || '');
                }
              } catch (_ph) {}
              if (preferHeader.indexOf('merge-duplicates') !== -1) isNewCarPost = false;

              var parsedBody = null;
              if (isNewCarPost && init && typeof init.body === 'string') {
                try {
                  var b = JSON.parse(init.body);
                  if (Array.isArray(b)) {
                    if (b.length !== 1 || (b[0] && b[0].id !== undefined)) b = null;
                    else b = b[0];
                  } else if (b && b.id !== undefined) {
                    b = null;
                  }
                  if (b && b.imagen && !isOtrosCar(b.categoria)) {
                    parsedBody = { imagen: String(b.imagen), categoria: b.categoria || null };
                  }
                } catch (_p) {}
              }
              var promise = origFetch.apply(this, arguments);
              if (parsedBody && !window.__nachoFastUploadBusy) {
                promise.then(function(resp) {
                  if (resp && resp.ok) {
                    bindSuccessModalListener();
                    pendingCar = { imagen: parsedBody.imagen, categoria: parsedBody.categoria, at: Date.now() };
                    if (fallbackTimer) clearTimeout(fallbackTimer);
                    fallbackTimer = setTimeout(triggerPendingPrompt, 2200);
                  }
                }).catch(function() {});
              }
              return promise;
            };
          }

          window.__nachoShowPlacementPromptFast = function(carRow) {
            if (!carRow || !carRow.imagen) return;
            pendingCar = null;
            if (fallbackTimer) {
              clearTimeout(fallbackTimer);
              fallbackTimer = null;
            }
            hideSuccessModal();
            showPlacementPrompt(Object.assign({}, carRow, { __fromFastUpload: true }));
          };

          ensureStyles();
          bindSuccessModalListener();
          hookFetchForNewCars();
        })();
    """.trimIndent()
}
