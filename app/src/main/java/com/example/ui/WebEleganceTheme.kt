package com.example.ui

/**
 * Reversible visual elegance layer for the embedded Nacho Carros WebView.
 * Set [ENABLED] to false to revert immediately to the v1.8 appearance without
 * altering any functional logic, upload confirmation, updater, or layout rules.
 */
object WebEleganceTheme {
    const val ENABLED = true

    fun buildJsInjector(): String = """
        (function() {
          var STYLE_ID = 'nacho-elegance-theme-v1';

          function ensureStylesheet() {
            if (document.getElementById(STYLE_ID)) return;
            var style = document.createElement('style');
            style.id = STYLE_ID;
            style.textContent = [
              /* Header & Navigation Glassmorphism */
              '[data-nacho-ui="header-bar"] {',
              '  background: linear-gradient(180deg, rgba(6, 10, 20, 0.88) 0%, rgba(10, 16, 30, 0.62) 100%) !important;',
              '  backdrop-filter: blur(12px) !important;',
              '  -webkit-backdrop-filter: blur(12px) !important;',
              '  border-bottom: 1px solid rgba(255, 255, 255, 0.10) !important;',
              '}',
              '[data-nacho-ui="nav-glass"] {',
              '  background: rgba(15, 23, 42, 0.78) !important;',
              '  color: #F1F5F9 !important;',
              '  border: 1px solid rgba(255, 255, 255, 0.18) !important;',
              '  border-radius: 12px !important;',
              '  backdrop-filter: blur(12px) !important;',
              '  -webkit-backdrop-filter: blur(12px) !important;',
              '  box-shadow: 0 4px 14px rgba(0, 0, 0, 0.32), inset 0 1px 0 rgba(255, 255, 255, 0.12) !important;',
              '  font-weight: 600 !important;',
              '  letter-spacing: 0.01em !important;',
              '  transition: transform 0.14s ease, box-shadow 0.14s ease !important;',
              '}',
              '[data-nacho-ui="nav-active"] {',
              '  background: linear-gradient(135deg, #0D9488 0%, #059669 100%) !important;',
              '  color: #FFFFFF !important;',
              '  border: 1px solid rgba(94, 234, 212, 0.42) !important;',
              '  border-radius: 12px !important;',
              '  box-shadow: 0 6px 18px rgba(13, 148, 136, 0.42), inset 0 1px 0 rgba(255, 255, 255, 0.25) !important;',
              '  font-weight: 700 !important;',
              '  letter-spacing: 0.01em !important;',
              '}',
              '[data-nacho-ui="center-tab"] {',
              '  background: rgba(8, 13, 24, 0.86) !important;',
              '  color: #F8FAFC !important;',
              '  border: 1px solid rgba(255, 255, 255, 0.24) !important;',
              '  border-radius: 14px !important;',
              '  box-shadow: 0 6px 18px rgba(0, 0, 0, 0.42), inset 0 1px 0 rgba(255, 255, 255, 0.14) !important;',
              '  backdrop-filter: blur(12px) !important;',
              '  -webkit-backdrop-filter: blur(12px) !important;',
              '  font-weight: 700 !important;',
              '}',
              '[data-nacho-ui="hero-thumb"] {',
              '  border-radius: 14px !important;',
              '  border: 1.5px solid rgba(255, 255, 255, 0.36) !important;',
              '  box-shadow: 0 8px 22px rgba(0, 0, 0, 0.48) !important;',
              '  overflow: hidden !important;',
              '}',
              '[data-nacho-ui="title-pill"] {',
              '  background: rgba(10, 16, 28, 0.72) !important;',
              '  color: #F8FAFC !important;',
              '  border: 1px solid rgba(255, 255, 255, 0.18) !important;',
              '  border-radius: 16px !important;',
              '  backdrop-filter: blur(12px) !important;',
              '  -webkit-backdrop-filter: blur(12px) !important;',
              '  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.36) !important;',
              '  letter-spacing: 0.015em !important;',
              '}',

              /* Search Bar */
              '[data-nacho-ui="search-input"] {',
              '  background: rgba(248, 250, 252, 0.96) !important;',
              '  color: #0F172A !important;',
              '  border: 1.5px solid rgba(255, 255, 255, 0.48) !important;',
              '  border-radius: 14px !important;',
              '  box-shadow: 0 6px 20px rgba(0, 0, 0, 0.30) !important;',
              '}',
              '[data-nacho-ui="search-btn"] {',
              '  background: linear-gradient(135deg, #3B82F6 0%, #2563EB 100%) !important;',
              '  color: #FFFFFF !important;',
              '  border: 1px solid rgba(147, 197, 253, 0.35) !important;',
              '  border-radius: 14px !important;',
              '  box-shadow: 0 6px 18px rgba(37, 99, 235, 0.40) !important;',
              '  font-weight: 700 !important;',
              '}',

              /* Camera / Scanner button */
              '[data-nacho-ui="camera-btn"] {',
              '  background: radial-gradient(circle at 30% 25%, rgba(30, 41, 59, 0.96), rgba(9, 14, 26, 0.96)) !important;',
              '  border: 2px solid rgba(56, 189, 248, 0.55) !important;',
              '  border-radius: 999px !important;',
              '  box-shadow: 0 0 18px rgba(56, 189, 248, 0.28), 0 8px 20px rgba(0, 0, 0, 0.50) !important;',
              '  padding: 3px !important;',
              '}',
              '[data-nacho-ui="camera-btn"] img {',
              '  filter: saturate(0.88) brightness(0.95) contrast(1.06) !important;',
              '  border-radius: 999px !important;',
              '}',

              /* Action Row Buttons */
              '[data-nacho-ui="action-ir-final"] {',
              '  background: linear-gradient(135deg, #FACC15 0%, #EAB308 100%) !important;',
              '  color: #111827 !important;',
              '  border: 1px solid rgba(254, 240, 138, 0.6) !important;',
              '  border-radius: 12px !important;',
              '  box-shadow: 0 6px 16px rgba(234, 179, 8, 0.30) !important;',
              '  font-weight: 700 !important;',
              '  white-space: nowrap !important;',
              '  width: auto !important;',
              '  min-width: max-content !important;',
              '  height: auto !important;',
              '  min-height: 32px !important;',
              '  padding: 6px 11px !important;',
              '  display: inline-flex !important;',
              '  align-items: center !important;',
              '  justify-content: center !important;',
              '  gap: 5px !important;',
              '  font-size: 12px !important;',
              '  line-height: 1.15 !important;',
              '  flex-shrink: 0 !important;',
              '  overflow: visible !important;',
              '}',
              '[data-nacho-ui="action-subir"] {',
              '  background: linear-gradient(135deg, #22C55E 0%, #16A34A 100%) !important;',
              '  color: #FFFFFF !important;',
              '  border: 1px solid rgba(134, 239, 172, 0.4) !important;',
              '  border-radius: 12px !important;',
              '  box-shadow: 0 6px 18px rgba(22, 163, 74, 0.38) !important;',
              '  font-weight: 700 !important;',
              '  white-space: nowrap !important;',
              '  height: auto !important;',
              '  flex-shrink: 0 !important;',
              '}',
              '[data-nacho-ui="action-agregar"] {',
              '  background: linear-gradient(135deg, #22D3EE 0%, #0891B2 100%) !important;',
              '  color: #082F49 !important;',
              '  border: 1px solid rgba(165, 243, 252, 0.5) !important;',
              '  border-radius: 12px !important;',
              '  box-shadow: 0 6px 18px rgba(8, 145, 178, 0.36) !important;',
              '  font-weight: 700 !important;',
              '  white-space: nowrap !important;',
              '  height: auto !important;',
              '  flex-shrink: 0 !important;',
              '}',
              '[data-nacho-ui="action-trasladar"] {',
              '  background: linear-gradient(135deg, #D9AD90 0%, #B78363 100%) !important;',
              '  color: #1F1612 !important;',
              '  border: 1px solid rgba(255, 237, 213, 0.4) !important;',
              '  border-radius: 12px !important;',
              '  box-shadow: 0 5px 14px rgba(0, 0, 0, 0.28) !important;',
              '  font-weight: 700 !important;',
              '  white-space: nowrap !important;',
              '  height: auto !important;',
              '  flex-shrink: 0 !important;',
              '}',
              '[data-nacho-ui="action-total"] {',
              '  background: rgba(11, 17, 30, 0.84) !important;',
              '  color: #F8FAFC !important;',
              '  border: 1px solid rgba(255, 255, 255, 0.20) !important;',
              '  border-radius: 999px !important;',
              '  backdrop-filter: blur(10px) !important;',
              '  -webkit-backdrop-filter: blur(10px) !important;',
              '  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.32) !important;',
              '  font-variant-numeric: tabular-nums !important;',
              '  font-weight: 700 !important;',
              '  white-space: nowrap !important;',
              '  flex-shrink: 0 !important;',
              '}',

              /* Config Dropdown Dark Glass */
              '[data-nacho-ui="config-menu"] {',
              '  background: linear-gradient(180deg, rgba(13, 19, 34, 0.95) 0%, rgba(10, 15, 28, 0.96) 100%) padding-box, linear-gradient(135deg, #7C3AED 0%, #5B5EF6 52%, #3B82F6 100%) border-box !important;',
              '  background-origin: border-box !important;',
              '  background-clip: padding-box, border-box !important;',
              '  border: 2px solid transparent !important;',
              '  border-radius: 18px !important;',
              '  backdrop-filter: blur(18px) !important;',
              '  -webkit-backdrop-filter: blur(18px) !important;',
              '  box-shadow: 0 0 18px rgba(99, 102, 241, 0.42), 0 0 6px rgba(124, 58, 237, 0.34), 0 18px 42px rgba(0, 0, 0, 0.62), inset 0 1px 0 rgba(165, 180, 252, 0.16) !important;',
              '  padding: 10px !important;',
              '}',
              '[data-nacho-ui="config-menu-inner"] {',
              '  background: transparent !important;',
              '  border: none !important;',
              '  box-shadow: none !important;',
              '  padding: 0 !important;',
              '}',
              '[data-nacho-ui="menu-editar"] {',
              '  background: linear-gradient(135deg, #2563EB 0%, #1D4ED8 100%) !important;',
              '  border: 1px solid rgba(147, 197, 253, 0.28) !important;',
              '  border-radius: 12px !important;',
              '  box-shadow: 0 4px 12px rgba(29, 78, 216, 0.32) !important;',
              '}',
              '[data-nacho-ui="menu-edicion-lock"] {',
              '  background: linear-gradient(135deg, #DC2626 0%, #991B1B 100%) !important;',
              '  border: 1px solid rgba(252, 165, 165, 0.28) !important;',
              '  border-radius: 12px !important;',
              '  box-shadow: 0 4px 12px rgba(185, 28, 28, 0.32) !important;',
              '}',
              '[data-nacho-ui="menu-drive"] {',
              '  background: linear-gradient(135deg, #059669 0%, #047857 100%) !important;',
              '  border: 1px solid rgba(110, 231, 183, 0.28) !important;',
              '  border-radius: 12px !important;',
              '  box-shadow: 0 4px 12px rgba(5, 150, 105, 0.32) !important;',
              '}',
              '[data-nacho-ui="menu-fijar"] {',
              '  background: rgba(30, 41, 59, 0.90) !important;',
              '  color: #F1F5F9 !important;',
              '  border: 1px solid rgba(255, 255, 255, 0.14) !important;',
              '  border-radius: 12px !important;',
              '}',

              /* Collector Car Cards */
              '[data-nacho-ui="car-card"] {',
              '  border-radius: 16px !important;',
              '  border: 1px solid rgba(15, 23, 42, 0.08) !important;',
              '  box-shadow: 0 10px 26px -6px rgba(0, 0, 0, 0.38), 0 2px 6px rgba(0, 0, 0, 0.16) !important;',
              '}',
              '[data-nacho-ui="car-name-box"] {',
              '  border: 1px solid rgba(15, 23, 42, 0.10) !important;',
              '  background: #F8FAFC !important;',
              '  border-radius: 10px !important;',
              '  color: #0F172A !important;',
              '  font-weight: 700 !important;',
              '  letter-spacing: 0.01em !important;',
              '}',
              '[data-nacho-ui="car-logo-box"] {',
              '  border: 1px solid rgba(15, 23, 42, 0.12) !important;',
              '  border-radius: 9px !important;',
              '  box-shadow: 0 2px 5px rgba(15, 23, 42, 0.06) !important;',
              '}',
              '[data-nacho-ui="car-badge"] {',
              '  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.18) !important;',
              '  letter-spacing: 0.015em !important;',
              '}',

              /* Footer Continuous Dark Glass */
              '[data-nacho-ui="footer-bar"] {',
              '  background: linear-gradient(180deg, rgba(10, 15, 26, 0.86) 0%, rgba(5, 8, 15, 0.94) 100%) !important;',
              '  backdrop-filter: blur(14px) !important;',
              '  -webkit-backdrop-filter: blur(14px) !important;',
              '  border-top: 1px solid rgba(255, 255, 255, 0.14) !important;',
              '  box-shadow: 0 -4px 16px rgba(0, 0, 0, 0.42) !important;',
              '}',
              '[data-nacho-ui="footer-logo"] {',
              '  border-radius: 8px !important;',
              '  filter: brightness(0.92) contrast(1.06) !important;',
              '  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.42) !important;',
              '}'
            ].join('\n');
            (document.head || document.documentElement).appendChild(style);
          }

          function normTxt(s) {
            var base = (s || '').replace(/\s+/g, ' ').trim().toLowerCase();
            if (base.normalize) {
              return base.normalize('NFD').replace(/[\u0300-\u036f]/g, '');
            }
            return base;
          }

          function isTealColor(el) {
            var cs = window.getComputedStyle(el);
            var str = (cs.backgroundImage || '') + ' ' + (cs.backgroundColor || '');
            var m = str.match(/rgba?\((\d+),\s*(\d+),\s*(\d+)/g);
            if (!m) return false;
            for (var i = 0; i < m.length; i++) {
              var nums = m[i].match(/\d+/g);
              if (!nums || nums.length < 3) continue;
              var r = parseInt(nums[0], 10);
              var g = parseInt(nums[1], 10);
              if (g - r > 35 && g >= 110) return true;
            }
            return false;
          }

          function tag(el, role) {
            if (!el || el.nodeType !== 1) return;
            if (el.getAttribute('data-nacho-ui') !== role) {
              el.setAttribute('data-nacho-ui', role);
            }
          }

          function applyEleganceTags(configMenuContainer) {
            var vw = window.innerWidth || 360;
            var vh = window.innerHeight || 640;

            /* 1. Buttons & navigation */
            var buttons = document.querySelectorAll('button, a, [role="button"]');
            for (var i = 0; i < buttons.length; i++) {
              var btn = buttons[i];
              if (btn.id === 'nacho-android-update-btn') continue;
              if (btn.getAttribute('data-nacho-bg-styled') === 'true') continue;
              var t = normTxt(btn.textContent);
              var r = btn.getBoundingClientRect();

              if (t === 'categorias' || t === 'config' || t === 'atras') {
                tag(btn, 'nav-glass');
              } else if (t === 'pagina principal' || t === 'vista general') {
                tag(btn, isTealColor(btn) ? 'nav-active' : 'nav-glass');
              } else if (t === 'buscar') {
                tag(btn, 'search-btn');
              } else if (t === 'ir al final') {
                tag(btn, 'action-ir-final');
              } else if (t === 'subir imagen') {
                tag(btn, 'action-subir');
              } else if (t === 'agregar existentes') {
                tag(btn, 'action-agregar');
              } else if (t === 'trasladar') {
                tag(btn, 'action-trasladar');
              } else if (t === 'editar' && configMenuContainer && configMenuContainer.contains(btn)) {
                tag(btn, 'menu-editar');
              } else if (t.indexOf('edicion libre') !== -1 && configMenuContainer && configMenuContainer.contains(btn)) {
                if (t.indexOf('bloquead') !== -1) {
                  tag(btn, 'menu-edicion-lock');
                }
              } else if (t.indexOf('enviar a drive') !== -1 && configMenuContainer && configMenuContainer.contains(btn)) {
                tag(btn, 'menu-drive');
              } else if (t.indexOf('fijar vista') !== -1 && configMenuContainer && configMenuContainer.contains(btn)) {
                tag(btn, 'menu-fijar');
              } else if (
                r.top >= 150 && r.top <= 420 &&
                r.width >= 38 && r.width <= 78 &&
                Math.abs(r.width - r.height) <= 10 &&
                Math.abs(((r.left + r.right) / 2) - (vw / 2)) <= vw * 0.16 &&
                !t
              ) {
                tag(btn, 'camera-btn');
              }
            }

            /* 2. Center category tab & Title pill & Total badge */
            var nodes = document.querySelectorAll('div, span, h1, h2');
            for (var n = 0; n < nodes.length; n++) {
              var el = nodes[n];
              var txt = normTxt(el.textContent);
              if (!txt) continue;
              var nr = el.getBoundingClientRect();

              if (nr.top >= 0 && nr.top <= 90 && nr.height >= 24 && nr.height <= 56 && nr.left > vw * 0.25 && nr.right < vw * 0.78 && el.children.length <= 2 && txt.length <= 28) {
                if (txt !== 'vista general' && txt !== 'pagina principal' && txt !== 'categorias' && txt !== 'config') {
                  tag(el, 'center-tab');
                }
              } else if (txt === 'coleccion carros nacho' && el.children.length === 0 && nr.width > 120) {
                tag(el.parentElement && el.parentElement.children.length === 1 ? el.parentElement : el, 'title-pill');
              } else if (/^total:\s*\d+$/.test(txt) && el.children.length <= 1) {
                tag(el, 'action-total');
              }
            }

            /* 3. Search input */
            var inputs = document.querySelectorAll('input[type="text"], input[type="search"], input:not([type])');
            for (var k = 0; k < inputs.length; k++) {
              var inp = inputs[k];
              var ir = inp.getBoundingClientRect();
              if (ir.width > 120 && ir.top >= 100 && ir.top <= 380) {
                tag(inp, 'search-input');
              }
            }

            /* 4. Center hero DeLorean thumbnail */
            var imgs = document.querySelectorAll('img');
            for (var m = 0; m < imgs.length; m++) {
              var im = imgs[m];
              var imr = im.getBoundingClientRect();
              if (imr.top >= 35 && imr.top <= 165 && imr.width >= 58 && imr.width <= 125 && Math.abs(((imr.left + imr.right) / 2) - (vw / 2)) <= vw * 0.14) {
                tag(im, 'hero-thumb');
              }
            }

            /* 5. Config dropdown container — promote to outer card if Editar sits right above */
            var outerMenu = configMenuContainer;
            if (configMenuContainer) {
              var p = configMenuContainer.parentElement;
              var steps = 0;
              while (p && p !== document.body && p !== document.documentElement && steps < 2) {
                var pTxt = normTxt(p.textContent);
                if (p.children.length <= 8 && pTxt.indexOf('editar') !== -1 && pTxt.indexOf('coleccion') === -1 && pTxt.indexOf('buscar') === -1) {
                  outerMenu = p;
                  break;
                }
                p = p.parentElement;
                steps++;
              }
              if (outerMenu !== configMenuContainer) {
                tag(configMenuContainer, 'config-menu-inner');
              }
              tag(outerMenu, 'config-menu');
            }

            /* Re-tag menu buttons inside the outer menu so Editar is always styled */
            if (outerMenu) {
              var menuBtns = outerMenu.querySelectorAll('button, a, [role="button"]');
              for (var mb = 0; mb < menuBtns.length; mb++) {
                var mbtn = menuBtns[mb];
                if (mbtn.id === 'nacho-android-update-btn') continue;
                if (mbtn.getAttribute('data-nacho-bg-styled') === 'true') continue;
                var mt = normTxt(mbtn.textContent);
                if (mt === 'editar') {
                  tag(mbtn, 'menu-editar');
                } else if (mt.indexOf('edicion libre') !== -1 && mt.indexOf('bloquead') !== -1) {
                  tag(mbtn, 'menu-edicion-lock');
                } else if (mt.indexOf('enviar a drive') !== -1) {
                  tag(mbtn, 'menu-drive');
                } else if (mt.indexOf('fijar vista') !== -1) {
                  tag(mbtn, 'menu-fijar');
                }
              }
            }

            /* 6. Car cards (white cards in grid) */
            var divs = document.querySelectorAll('div, article');
            for (var c = 0; c < divs.length; c++) {
              var card = divs[c];
              if (outerMenu && (outerMenu.contains(card) || card === outerMenu)) continue;
              var cr = card.getBoundingClientRect();
              if (cr.width < vw * 0.24 || cr.width > vw * 0.56 || cr.height < 140 || cr.height > 430) continue;
              if (cr.top < 200) continue;
              var ccs = window.getComputedStyle(card);
              var bg = ccs.backgroundColor || '';
              if (bg === 'rgb(255, 255, 255)' || bg === 'rgba(255, 255, 255, 1)') {
                if (card.querySelector('img')) {
                  tag(card, 'car-card');
                  var innerBoxes = card.querySelectorAll('div, span');
                  for (var b = 0; b < innerBoxes.length; b++) {
                    var box = innerBoxes[b];
                    var br = box.getBoundingClientRect();
                    var bcs = window.getComputedStyle(box);
                    if (br.width >= cr.width * 0.65 && br.height >= 18 && br.height <= 68 && parseFloat(bcs.borderTopWidth || '0') >= 1 && box.textContent && box.textContent.trim().length > 1) {
                      tag(box, 'car-name-box');
                    } else if (br.width >= 26 && br.width <= 60 && br.height >= 22 && br.height <= 46 && box.querySelector('img')) {
                      tag(box, 'car-logo-box');
                    } else if (br.height >= 14 && br.height <= 26 && br.width >= 30 && br.width <= cr.width * 0.62 && parseFloat(bcs.borderTopLeftRadius || '0') >= 8 && box.children.length === 0) {
                      var btxt = (box.textContent || '').trim();
                      if (btxt.length >= 2 && btxt.length <= 24) {
                        tag(box, 'car-badge');
                      }
                    }
                  }
                }
              }
            }

            /* 7. Bottom fixed footer bar & side logos */
            var fixedCandidates = document.querySelectorAll('footer, div');
            for (var f = 0; f < fixedCandidates.length; f++) {
              var fc = fixedCandidates[f];
              var fcs = window.getComputedStyle(fc);
              if (fcs.position !== 'fixed' && fc.tagName !== 'FOOTER') continue;
              var fr = fc.getBoundingClientRect();
              if (fr.bottom >= vh - 6 && fr.height >= 20 && fr.height <= 64 && fr.width >= vw * 0.9) {
                tag(fc, 'footer-bar');
                var fImgs = fc.querySelectorAll('img');
                for (var fi = 0; fi < fImgs.length; fi++) {
                  var fir = fImgs[fi].getBoundingClientRect();
                  if (fir.left < vw * 0.22 || fir.right > vw * 0.78) {
                    tag(fImgs[fi], 'footer-logo');
                  }
                }
              }
            }
          }

          window.__nachoApplyEleganceTheme = function(configMenuContainer) {
            ensureStylesheet();
            applyEleganceTags(configMenuContainer);
          };
        })();
    """.trimIndent()
}
