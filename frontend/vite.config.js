import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'

/**
 * Cabeceras de seguridad para Cloudflare Pages (archivo _headers).
 * Se genera al compilar porque la CSP tiene que incluir la dirección del backend,
 * que llega en la variable VITE_API_URL.
 */
function cabecerasSeguridad(urlApi) {
  const origenApi = urlApi ? new URL(urlApi).origin : ''
  const csp = [
    "default-src 'self'",
    // Cloudflare Web Analytics (estadísticas sin cookies): su script y el envío de datos
    "script-src 'self' https://static.cloudflareinsights.com",
    // Vue aplica algunos estilos en línea (por ejemplo, :style); no permite ejecutar código
    "style-src 'self' 'unsafe-inline'",
    // blob: para la vista previa de la foto antes de subirla en el panel
    "img-src 'self' data: blob: https://res.cloudinary.com https://images.unsplash.com",
    "font-src 'self'",
    `connect-src 'self' https://cloudflareinsights.com${origenApi ? ' ' + origenApi : ''}`,
    "object-src 'none'",
    "base-uri 'self'",
    "form-action 'self'",
    "frame-ancestors 'none'",
    'upgrade-insecure-requests'
  ].join('; ')

  return `/*
  Content-Security-Policy: ${csp}
  Strict-Transport-Security: max-age=31536000; includeSubDomains
  X-Content-Type-Options: nosniff
  X-Frame-Options: DENY
  Referrer-Policy: strict-origin-when-cross-origin
  Permissions-Policy: camera=(), microphone=(), geolocation=(), payment=()
  Cross-Origin-Opener-Policy: same-origin

/admin/*
  X-Robots-Tag: noindex, nofollow

/opinion/*
  X-Robots-Tag: noindex, nofollow

/assets/*
  Cache-Control: public, max-age=31536000, immutable
`
}

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  const urlApi = env.VITE_API_URL ?? ''

  // En Cloudflare (CF_PAGES=1) sin la dirección del backend, la web no podría hablar con la API
  if (env.CF_PAGES && !urlApi) {
    throw new Error('Falta la variable VITE_API_URL con la dirección del backend en Render')
  }

  return {
    plugins: [
      // Las rutas absolutas (/logo/…) son archivos de public/: se dejan tal cual, sin intentar importarlas
      vue({ template: { transformAssetUrls: { includeAbsolute: false } } }),
      {
        name: 'cabeceras-seguridad',
        apply: 'build',
        generateBundle() {
          this.emitFile({ type: 'asset', fileName: '_headers', source: cabecerasSeguridad(urlApi) })
        }
      }
    ],
    // Tests (Vitest): simulan un navegador con jsdom
    test: {
      environment: 'jsdom',
      include: ['tests/**/*.test.js'],
      restoreMocks: true
    },
    server: {
      port: 5173,
      proxy: {
        '/api': 'http://localhost:8080'
      }
    }
  }
})
