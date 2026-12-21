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
          var STYLE_ID = 'nacho-enhancements-style-v1';
          var MODAL_ID = 'nachoLogoPickerModal';

          window.__nachoNewCarIds = window.__nachoNewCarIds || {};
          window.__nachoPendingLogoCardId = window.__nachoPendingLogoCardId || null;
          window.__nachoPendingLogoUrl = window.__nachoPendingLogoUrl || '';

          function ensureStyles() {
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
              '  padding: 16px;',
              '  background: rgba(2, 6, 23, 0.72);',
              '  backdrop-filter: blur(6px);',
              '  -webkit-backdrop-filter: blur(6px);',
              '  box-sizing: border-box;',
              '}',
              '#' + MODAL_ID + '.nacho-open {',
              '  display: flex;',
              '}',
              '.nacho-lp-card {',
              '  width: 100%;',
              '  max-width: 390px;',
              '  max-height: 82vh;',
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
              '  display: flex;',
              '  align-items: center;',
              '  justify-content: space-between;',
              '  gap: 8px;',
              '  padding: 14px 16px 12px;',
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
              '  padding: 14px 16px 16px;',
              '  overflow-y: auto;',
              '  display: flex;',
              '  flex-direction: column;',
              '  gap: 10px;',
              '}',
              '.nacho-lp-btn {',
              '  width: 100%;',
              '  min-height: 46px;',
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
              '  min-height: 36px;',
              '  background: rgba(30, 41, 59, 0.9);',
              '  color: #E2E8F0;',
              '  font-size: 13px;',
              '  padding: 6px 12px;',
              '}',
              '.nacho-lp-meta {',
              '  font-size: 12px;',
              '  color: #94A3B8;',
              '  text-align: center;',
              '  margin: 0;',
              '}',
              '.nacho-lp-grid {',
              '  display: grid;',
              '  grid-template-columns: repeat(3, minmax(0, 1fr));',
              '  gap: 10px;',
              '  max-height: 48vh;',
              '  overflow-y: auto;',
              '  padding: 2px;',
              '}',
              '.nacho-lp-item {',
              '  aspect-ratio: 1 / 1;',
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
              '}',
              '.nacho-lp-item:active {',
              '  transform: scale(0.95);',
              '  border-color: #22D3EE;',
              '}',
              '.nacho-lp-item img {',
              '  width: 100%;',
              '  height: 100%;',
              '  object-fit: contain;',
              '  display: block;',
              '}',
              '.nacho-lp-status {',
              '  text-align: center;',
              '  color: #CBD5E1;',
              '  font-size: 13px;',
              '  padding: 18px 8px;',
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
            for (var i = 0; i < ids.length; i++) {
              var id = ids[i];
              var ta = document.querySelector('.ca-card[data-id="' + id + '"] .nombre-textarea');
              if (!ta) continue;
              if (ta.hasAttribute('readonly')) ta.removeAttribute('readonly');
              if (ta.style.pointerEvents !== 'auto') ta.style.pointerEvents = 'auto';
              if (ta.classList.contains('bloqueado')) ta.classList.remove('bloqueado');
              if (!ta.classList.contains('nacho-new-car-editable')) {
                ta.classList.add('nacho-new-car-editable');
              }
            }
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
                var res = await origAgregar.apply(this, arguments);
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

          async function fetchUniqueSavedLogos() {
            var seen = {};
            var list = [];
            function addUrl(u) {
              var clean = (u || '').trim();
              if (!clean || !/^https?:\/\//i.test(clean)) return;
              if (seen[clean]) return;
              seen[clean] = true;
              list.push(clean);
            }

            var cfg = getSupabaseConfig();
            if (cfg) {
              try {
                var resp = await fetch(
                  cfg.url + '/rest/v1/ca?select=id,categoria&order=id.asc',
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
                      if (meta.logo) addUrl(meta.logo);
                    }
                  }
                }
              } catch (_e) {}
            }

            var domLogos = document.querySelectorAll('img.ca-logo');
            for (var d = 0; d < domLogos.length; d++) {
              addUrl(domLogos[d].getAttribute('src') || domLogos[d].src);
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

              var status = document.createElement('p');
              status.className = 'nacho-lp-status';
              status.textContent = 'Cargando logos guardados...';

              body.appendChild(btnBack);
              body.appendChild(status);

              var logos = await fetchUniqueSavedLogos();
              if (!logos.length) {
                status.textContent = 'Aún no hay logos guardados en otros carros.';
                return;
              }

              status.className = 'nacho-lp-meta';
              status.textContent = logos.length + (logos.length === 1 ? ' logo único disponible' : ' logos únicos disponibles');

              var grid = document.createElement('div');
              grid.className = 'nacho-lp-grid';

              for (var i = 0; i < logos.length; i++) {
                (function(url) {
                  var item = document.createElement('button');
                  item.type = 'button';
                  item.className = 'nacho-lp-item';
                  item.setAttribute('aria-label', 'Usar logo guardado');
                  var img = document.createElement('img');
                  img.src = url;
                  img.alt = 'Logo guardado';
                  img.loading = 'lazy';
                  item.appendChild(img);
                  item.onclick = function() {
                    saveExistingLogoToCar(carId, url, status);
                  };
                  grid.appendChild(item);
                })(logos[i]);
              }

              body.appendChild(grid);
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

          window.__nachoSyncEnhancements = function() {
            ensureStyles();
            installNewCarAutoEdit();
            installLogoPicker();
            unlockNewCarTextareas();
          };

          window.__nachoSyncEnhancements();
        })();
    """.trimIndent()
}
