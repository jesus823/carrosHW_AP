package com.example.ui

/**
 * Reversible visual elegance layer for the embedded Nacho Carros WebView.
 * Set [ENABLED] to false to revert immediately to the v1.8 appearance without
 * altering any functional logic, upload confirmation, updater, or layout rules.
 *
 * Uses the site's real element IDs and classes directly so button heights,
 * grid rows, and navigation transitions stay 100% faithful to v1.8.
 */
object WebEleganceTheme {
    const val ENABLED = true

    fun buildJsInjector(): String = """
        (function() {
          var STYLE_ID = 'nacho-elegance-theme-v2';

          function ensureStylesheet() {
            var oldStyle = document.getElementById('nacho-elegance-theme-v1');
            if (oldStyle && oldStyle.parentElement) {
              oldStyle.parentElement.removeChild(oldStyle);
            }
            if (document.getElementById(STYLE_ID)) return;
            var style = document.createElement('style');
            style.id = STYLE_ID;
            style.textContent = [
              /* Header bar glassmorphism (blur only on outer chrome bar, never small buttons) */
              '#barraSuperior {',
              '  background: linear-gradient(180deg, rgba(6, 10, 20, 0.90) 0%, rgba(10, 16, 30, 0.80) 100%) !important;',
              '  backdrop-filter: blur(10px) !important;',
              '  -webkit-backdrop-filter: blur(10px) !important;',
              '  border-bottom: 1px solid rgba(255, 255, 255, 0.12) !important;',
              '}',
              '.barra-vistas {',
              '  background: linear-gradient(180deg, rgba(8, 13, 24, 0.90) 0%, rgba(10, 16, 30, 0.82) 100%) !important;',
              '  border-bottom: 1px solid rgba(255, 255, 255, 0.10) !important;',
              '}',

              /* Top menu buttons (#btnCategorias, #btnConfig) — preserve original height */
              '#btnCategorias, #btnConfig {',
              '  background: rgba(15, 23, 42, 0.86) !important;',
              '  color: #F1F5F9 !important;',
              '  border: 1px solid rgba(255, 255, 255, 0.22) !important;',
              '  border-radius: 10px !important;',
              '  box-shadow: 0 3px 10px rgba(0, 0, 0, 0.32), inset 0 1px 0 rgba(255, 255, 255, 0.10) !important;',
              '  font-weight: 700 !important;',
              '}',

              /* Center category/status pill (#resultadoBusqueda) — keep original fixed position & height */
              '#resultadoBusqueda {',
              '  background: rgba(8, 13, 24, 0.92) !important;',
              '  color: #F8FAFC !important;',
              '  border: 1px solid rgba(255, 255, 255, 0.24) !important;',
              '  border-radius: 12px !important;',
              '  box-shadow: 0 4px 14px rgba(0, 0, 0, 0.40) !important;',
              '  font-weight: 700 !important;',
              '  backdrop-filter: none !important;',
              '  -webkit-backdrop-filter: none !important;',
              '}',

              /* View toggle buttons — preserve exact v1.8 height/padding, NO backdrop-filter tearing */
              '#btnPaginaPrincipal, #btnVistaGeneral {',
              '  background: rgba(15, 23, 42, 0.84) !important;',
              '  background-image: linear-gradient(135deg, rgba(30, 41, 59, 0.92) 0%, rgba(15, 23, 42, 0.92) 100%) !important;',
              '  color: #F1F5F9 !important;',
              '  border: 1px solid rgba(255, 255, 255, 0.22) !important;',
              '  border-radius: 10px !important;',
              '  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.30), inset 0 1px 0 rgba(255, 255, 255, 0.10) !important;',
              '  font-weight: 700 !important;',
              '  backdrop-filter: none !important;',
              '  -webkit-backdrop-filter: none !important;',
              '}',
              '#btnPaginaPrincipal.vista-activa, #btnVistaGeneral.vista-activa {',
              '  background: #0D9488 !important;',
              '  background-image: linear-gradient(135deg, #0D9488 0%, #059669 100%) !important;',
              '  color: #FFFFFF !important;',
              '  border: 1px solid rgba(94, 234, 212, 0.48) !important;',
              '  box-shadow: 0 5px 14px rgba(13, 148, 136, 0.40), inset 0 1px 0 rgba(255, 255, 255, 0.22) !important;',
              '}',

              /* Hero DeLorean thumbnail — preserve original width/height */
              '.logo-centro {',
              '  border-radius: 12px !important;',
              '  border: 1.5px solid rgba(255, 255, 255, 0.36) !important;',
              '  box-shadow: 0 8px 20px rgba(0, 0, 0, 0.48) !important;',
              '}',

              /* Main title pill — preserve original padding/height */
              '#contenedorCabecera .titulo-fondo {',
              '  background: rgba(10, 16, 28, 0.80) !important;',
              '  border: 1px solid rgba(255, 255, 255, 0.20) !important;',
              '  border-radius: 14px !important;',
              '  box-shadow: 0 6px 18px rgba(0, 0, 0, 0.34) !important;',
              '  backdrop-filter: none !important;',
              '  -webkit-backdrop-filter: none !important;',
              '}',

              /* Back button — preserve original height */
              '#btnAtras {',
              '  background: linear-gradient(135deg, rgba(30, 41, 59, 0.92) 0%, rgba(15, 23, 42, 0.94) 100%) !important;',
              '  color: #F1F5F9 !important;',
              '  border: 1px solid rgba(255, 255, 255, 0.22) !important;',
              '  border-radius: 10px !important;',
              '  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.30) !important;',
              '  font-weight: 700 !important;',
              '}',

              /* Search Bar — preserve original heights */
              '#inputBuscar {',
              '  background: rgba(248, 250, 252, 0.96) !important;',
              '  color: #0F172A !important;',
              '  border: 1.5px solid rgba(99, 102, 241, 0.58) !important;',
              '  border-radius: 12px !important;',
              '  box-shadow: 0 4px 14px rgba(0, 0, 0, 0.28) !important;',
              '}',
              '#zonaBuscar .btn-primary {',
              '  background: linear-gradient(135deg, #3B82F6 0%, #2563EB 100%) !important;',
              '  color: #FFFFFF !important;',
              '  border: 1px solid rgba(147, 197, 253, 0.35) !important;',
              '  border-radius: 12px !important;',
              '  box-shadow: 0 4px 14px rgba(37, 99, 235, 0.38) !important;',
              '  font-weight: 700 !important;',
              '}',

              /* Camera Lens trigger — preserve exact 46x46 size */
              '#btnLensCamara {',
              '  box-shadow: 0 0 14px rgba(56, 189, 248, 0.32), 0 8px 18px rgba(0, 0, 0, 0.46) !important;',
              '}',

              /* Action Row Buttons — EXACT v1.8 heights preserved (31px inside #zonaAgregar, 28px in header) */
              '#btnAbajo {',
              '  background: linear-gradient(135deg, #FACC15 0%, #EAB308 100%) !important;',
              '  color: #111827 !important;',
              '  border: 1px solid rgba(254, 240, 138, 0.65) !important;',
              '  border-radius: 8px !important;',
              '  box-shadow: 0 4px 12px rgba(234, 179, 8, 0.28) !important;',
              '  font-weight: 700 !important;',
              '  white-space: nowrap !important;',
              '  width: auto !important;',
              '  min-width: max-content !important;',
              '  display: inline-flex !important;',
              '  align-items: center !important;',
              '  justify-content: center !important;',
              '  gap: 4px !important;',
              '  line-height: 1 !important;',
              '  overflow: visible !important;',
              '}',
              '#btnAbajo:not(.btn-posicion-cabecera) {',
              '  height: 31px !important;',
              '  padding: 0 8px !important;',
              '  font-size: 11.5px !important;',
              '}',
              '#zonaAgregar > .btn-success {',
              '  background: linear-gradient(135deg, #22C55E 0%, #16A34A 100%) !important;',
              '  color: #FFFFFF !important;',
              '  border: 1px solid rgba(134, 239, 172, 0.42) !important;',
              '  border-radius: 8px !important;',
              '  box-shadow: 0 4px 14px rgba(22, 163, 74, 0.34) !important;',
              '  font-weight: 700 !important;',
              '  height: 31px !important;',
              '  padding: 0 12px !important;',
              '  line-height: 1 !important;',
              '  white-space: nowrap !important;',
              '}',
              '#btnAgregarExistentes {',
              '  background: linear-gradient(135deg, #22D3EE 0%, #0891B2 100%) !important;',
              '  color: #062033 !important;',
              '  border: 1px solid rgba(165, 243, 252, 0.55) !important;',
              '  border-radius: 8px !important;',
              '  box-shadow: 0 4px 12px rgba(8, 145, 178, 0.34) !important;',
              '  font-weight: 800 !important;',
              '  height: 31px !important;',
              '  min-height: 30px !important;',
              '  padding: 0 10px !important;',
              '  line-height: 1 !important;',
              '  font-size: 11px !important;',
              '  white-space: nowrap !important;',
              '}',
              '#btnMoverCategoria.inactivo {',
              '  background-color: transparent !important;',
              '  background-image: linear-gradient(135deg, #E5B99E 0%, #C28A6C 100%) !important;',
              '  color: #1F1612 !important;',
              '  border: 1px solid rgba(255, 237, 213, 0.42) !important;',
              '  border-radius: 8px !important;',
              '  box-shadow: 0 4px 10px rgba(0, 0, 0, 0.26) !important;',
              '  font-weight: 700 !important;',
              '  height: 31px !important;',
              '  line-height: 1 !important;',
              '  white-space: nowrap !important;',
              '}',
              '#btnMoverCategoria.activo {',
              '  background-color: transparent !important;',
              '  background-image: linear-gradient(135deg, #9333EA 0%, #6B21A8 100%) !important;',
              '  color: #FFFFFF !important;',
              '  border: 1px solid rgba(216, 180, 254, 0.48) !important;',
              '  border-radius: 8px !important;',
              '  height: 31px !important;',
              '  width: auto !important;',
              '  min-width: 110px !important;',
              '  padding: 0 10px !important;',
              '  line-height: 1 !important;',
              '  white-space: nowrap !important;',
              '}',
              '#contadorCA, #contadorCAGeneral {',
              '  background: rgba(11, 17, 30, 0.88) !important;',
              '  color: #F8FAFC !important;',
              '  border: 1px solid rgba(255, 255, 255, 0.22) !important;',
              '  border-radius: 14px !important;',
              '  box-shadow: 0 3px 10px rgba(0, 0, 0, 0.30) !important;',
              '  font-variant-numeric: tabular-nums !important;',
              '  font-weight: 700 !important;',
              '  white-space: nowrap !important;',
              '}',

              /* Unified Config Dropdown with Bluish-Purple Gradient Outline */
              '#menuConfigPanel {',
              '  background: linear-gradient(180deg, rgba(13, 19, 34, 0.96) 0%, rgba(10, 15, 28, 0.97) 100%) padding-box, linear-gradient(135deg, #7C3AED 0%, #5B5EF6 52%, #3B82F6 100%) border-box !important;',
              '  background-origin: border-box !important;',
              '  background-clip: padding-box, border-box !important;',
              '  border: 2px solid transparent !important;',
              '  border-radius: 18px !important;',
              '  backdrop-filter: blur(16px) !important;',
              '  -webkit-backdrop-filter: blur(16px) !important;',
              '  box-shadow: 0 0 18px rgba(99, 102, 241, 0.42), 0 0 6px rgba(124, 58, 237, 0.34), 0 18px 40px rgba(0, 0, 0, 0.62), inset 0 1px 0 rgba(165, 180, 252, 0.16) !important;',
              '  padding: 10px !important;',
              '}',
              '#contenedorBtnEditar, #contenedorConfigBotones {',
              '  background: transparent !important;',
              '  border: none !important;',
              '  box-shadow: none !important;',
              '  padding: 0 !important;',
              '  margin: 0 !important;',
              '}',
              '#menuConfigPanel #btnEditar {',
              '  background: linear-gradient(135deg, #2563EB 0%, #1D4ED8 100%) !important;',
              '  color: #FFFFFF !important;',
              '  border: 1px solid rgba(147, 197, 253, 0.28) !important;',
              '  border-radius: 12px !important;',
              '  box-shadow: 0 4px 12px rgba(29, 78, 216, 0.32) !important;',
              '  margin-bottom: 7px !important;',
              '}',
              '#menuConfigPanel #btnEdicionLibre.btn-danger {',
              '  background: linear-gradient(135deg, #DC2626 0%, #991B1B 100%) !important;',
              '  color: #FFFFFF !important;',
              '  border: 1px solid rgba(252, 165, 165, 0.28) !important;',
              '  border-radius: 12px !important;',
              '  box-shadow: 0 4px 12px rgba(185, 28, 28, 0.32) !important;',
              '}',
              '#menuConfigPanel #btnEdicionLibre.btn-success {',
              '  background: linear-gradient(135deg, #16A34A 0%, #15803D 100%) !important;',
              '  color: #FFFFFF !important;',
              '  border: 1px solid rgba(134, 239, 172, 0.35) !important;',
              '  border-radius: 12px !important;',
              '}',
              '#menuConfigPanel #btnDescargarExcel {',
              '  background: linear-gradient(135deg, #059669 0%, #047857 100%) !important;',
              '  color: #FFFFFF !important;',
              '  border: 1px solid rgba(110, 231, 183, 0.28) !important;',
              '  border-radius: 12px !important;',
              '  box-shadow: 0 4px 12px rgba(5, 150, 105, 0.32) !important;',
              '}',
              '#menuConfigPanel .check-mantener-vista {',
              '  position: static !important;',
              '  width: 100% !important;',
              '  justify-content: center !important;',
              '  background: rgba(30, 41, 59, 0.90) !important;',
              '  color: #F1F5F9 !important;',
              '  border: 1px solid rgba(255, 255, 255, 0.14) !important;',
              '  border-radius: 12px !important;',
              '  margin: 0 0 7px !important;',
              '}',

              /* Collector Car Cards (preserve original sizes/padding/grid) */
              '#ca-container:not(.vista-general) .ca-card {',
              '  border-radius: 14px !important;',
              '  border: 1.5px solid rgba(34, 211, 238, 0.42) !important;',
              '  box-shadow: 0 0 10px rgba(6, 182, 212, 0.20), 0 8px 20px -6px rgba(0, 0, 0, 0.36), 0 2px 5px rgba(0, 0, 0, 0.14) !important;',
              '}',
              '#ca-container:not(.vista-general) .nombre-textarea {',
              '  border-color: rgba(15, 23, 42, 0.14) !important;',
              '  background: #F8FAFC !important;',
              '  color: #0F172A !important;',
              '  font-weight: 700 !important;',
              '}',
              '#ca-container:not(.vista-general) .ca-logo {',
              '  border: 1px solid rgba(15, 23, 42, 0.14) !important;',
              '  box-shadow: 0 2px 5px rgba(15, 23, 42, 0.08) !important;',
              '}',
              '#ca-container:not(.vista-general) .categoria-chip {',
              '  box-shadow: 0 2px 5px rgba(0, 0, 0, 0.16) !important;',
              '}',

              /* Footer — preserve Ghostbusters DeLorean background image! */
              'footer.footer-custom {',
              '  border-top: 1px solid rgba(255, 255, 255, 0.18) !important;',
              '  box-shadow: 0 -4px 14px rgba(0, 0, 0, 0.44) !important;',
              '}'
            ].join('\n');
            (document.head || document.documentElement).appendChild(style);
          }

          window.__nachoApplyEleganceTheme = function() {
            ensureStylesheet();
          };
          ensureStylesheet();
        })();
    """.trimIndent()
}
