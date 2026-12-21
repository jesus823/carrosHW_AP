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
          var STYLE_ID = 'nacho-enhancements-style-v2';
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
            var oldSt = document.getElementById('nacho-enhancements-style-v1');
            if (oldSt && oldSt.parentElement) oldSt.parentElement.removeChild(oldSt);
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

          function unlockNewCarTextareas() {
            var ids = Object.keys(window.__nachoNewCarIds || {});
            if (!ids.length) return;
            var changed = false;
            for (var i = 0; i < ids.length; i++) {
              var id = ids[i];
              var ta = document.querySelector('.ca-card[data-id="' + id + '"] .nombre-textarea');
              if (!ta) continue;
              var savedOld = (ta.getAttribute('data-old') || '').trim();
              if (savedOld && savedOld.toLowerCase() !== 'sin nombre') {
                delete window.__nachoNewCarIds[id];
                changed = true;
                continue;
              }
              if (ta.hasAttribute('readonly')) ta.removeAttribute('readonly');
              if (ta.style.pointerEvents !== 'auto') ta.style.pointerEvents = 'auto';
              if (ta.classList.contains('bloqueado')) ta.classList.remove('bloqueado');
              if (!ta.classList.contains('nacho-new-car-editable')) {
                ta.classList.add('nacho-new-car-editable');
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

          function installNewCarAutoEdit() {
            if (typeof window.agregarCAAutomatico === 'function' && !window.__nachoUploadAutoEditPatched) {
              window.__nachoUploadAutoEditPatched = true;
              var origAgregar = window.agregarCAAutomatico;
              window.agregarCAAutomatico = async function(input) {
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
                  setTimeout(function() {
                    var mc = document.getElementById('modalCargando');
                    if (mc && mc.classList.contains('show') && window.bootstrap && window.bootstrap.Modal) {
                      try {
                        var inst = window.bootstrap.Modal.getInstance(mc);
                        if (inst) inst.hide();
                      } catch (_mcErr) {}
                    }
                  }, 250);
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
                if (!id || !window.__nachoNewCarIds[id]) return;

                var ta = card.querySelector('.nombre-textarea');
                if (!ta) return;
                var nuevoNombre = (ta.value || '').trim().replace(/\u00A0/g, ' ');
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
                  ta.dataset.old = nuevoNombre;
                  ta.setAttribute('data-old', nuevoNombre);
                  ta.value = nuevoNombre;
                  ta.classList.remove('nombre-placeholder');
                  ta.classList.remove('nacho-new-car-editable');
                  if (!isGlobalEditModeActive()) {
                    ta.setAttribute('readonly', 'true');
                    ta.style.pointerEvents = 'none';
                    ta.classList.add('bloqueado');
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

          async function fetchUniqueSavedLogos() {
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

            for (var k = 0; k < list.length; k++) {
              list[k].searchText = list[k].parts.join(' ');
            }
            return list;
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

              var logos = await fetchUniqueSavedLogos();
              if (!logos.length) {
                searchWrap.style.display = 'none';
                status.textContent = 'Aún no hay logos guardados en otros carros.';
                return;
              }

              var grid = document.createElement('div');
              grid.className = 'nacho-lp-grid';
              body.appendChild(grid);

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
                  status.textContent = matched.length + (matched.length === 1 ? ' coincidencia de ' : ' coincidencias de ') + logos.length + ' logos';
                } else {
                  status.textContent = logos.length + (logos.length === 1 ? ' logo único disponible' : ' logos únicos disponibles');
                }

                for (var j = 0; j < matched.length; j++) {
                  (function(entry) {
                    var item = document.createElement('button');
                    item.type = 'button';
                    item.className = 'nacho-lp-item';
                    item.setAttribute('aria-label', entry.label ? ('Usar logo: ' + entry.label) : 'Usar logo guardado');
                    if (entry.label) item.title = entry.label;
                    var img = document.createElement('img');
                    img.src = entry.url;
                    img.alt = entry.label || 'Logo guardado';
                    img.loading = 'lazy';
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

              renderFilteredGrid('');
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

            window.__nachoInvalidateCatalogCache = function() {
              window.__nachoCatalogVersion++;
              window.__nachoCatalogCache = null;
              window.__nachoCatalogWarming = false;
              setTimeout(warmCatalogCache, 600);
            };

            window.fetch = function(input, init) {
              var url = getReqUrl(input);
              var method = getReqMethod(input, init);

              if (isCatalogWriteUrl(url, method)) {
                window.__nachoCatalogVersion++;
                window.__nachoCatalogCache = null;
                window.__nachoCatalogWarming = false;
                return origFetch.apply(this, arguments).then(function(resp) {
                  setTimeout(warmCatalogCache, 600);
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
            setTimeout(warmCatalogCache, 1000);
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
                return origBuscarCA.apply(this, arguments);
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
                }
              }, true);
            }
          }

          window.__nachoSyncEnhancements = function() {
            ensureStyles();
            if (!window.__nachoEnhancementsFullyInstalled) {
              installInstantCatalogCache();
              installNewCarAutoEdit();
              installLogoPicker();
              installScrollToTopGuard();
              installGlobalButtonPressFeedback();
              installEmptySearchGuard();
              if (
                window.__nachoCatalogCacheInstalled &&
                window.__nachoUploadAutoEditPatched &&
                window.__nachoNewCarSaveHooked &&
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
          };

          window.__nachoSyncEnhancements();
        })();
    """.trimIndent()
}
