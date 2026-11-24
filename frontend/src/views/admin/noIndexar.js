import { onMounted, onUnmounted } from 'vue'

/** Pide a los buscadores que no indexen las páginas del panel. */
export function useNoIndexar() {
  let meta
  onMounted(() => {
    meta = document.createElement('meta')
    meta.name = 'robots'
    meta.content = 'noindex, nofollow'
    document.head.appendChild(meta)
    document.title = 'Panel | Festes amb Marta'
  })
  onUnmounted(() => meta?.remove())
}
