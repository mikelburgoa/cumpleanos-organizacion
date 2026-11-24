/**
 * v-revelar: el elemento aparece (sube y se hace visible) cuando entra en pantalla.
 * Con un número, v-revelar="2", se retrasa un poco para que varios aparezcan escalonados.
 *
 * Si la persona tiene activado "reducir movimiento" en su sistema, no se anima nada.
 * Al terminar la animación se quitan las clases para no interferir con otros efectos (hover…).
 */
const RETRASO_MS = 90
let observador = null

function obtenerObservador() {
  if (!observador) {
    observador = new IntersectionObserver((entradas) => {
      for (const entrada of entradas) {
        if (entrada.isIntersecting) {
          entrada.target.classList.add('revelado')
          observador.unobserve(entrada.target)
        }
      }
    }, { rootMargin: '0px 0px -8% 0px', threshold: 0.12 })
  }
  return observador
}

function limpiar(evento) {
  const el = evento.currentTarget
  if (evento.target !== el || evento.propertyName !== 'opacity' || !el.classList.contains('revelado')) return
  el.classList.remove('revelar', 'revelado')
  el.style.removeProperty('--retraso')
  el.removeEventListener('transitionend', limpiar)
}

export default {
  mounted(el, { value }) {
    const reducir = window.matchMedia?.('(prefers-reduced-motion: reduce)').matches
    if (reducir || !('IntersectionObserver' in window)) return
    el.classList.add('revelar')
    if (value) el.style.setProperty('--retraso', `${Number(value) * RETRASO_MS}ms`)
    el.addEventListener('transitionend', limpiar)
    obtenerObservador().observe(el)
  },
  unmounted(el) {
    observador?.unobserve(el)
    el.removeEventListener('transitionend', limpiar)
  }
}
