import { describe, it, expect, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createI18n } from 'vue-i18n'
import es from '../src/i18n/locales/es.json'

// Simulamos la API de fotos para controlar qué devuelve
vi.mock('../src/services/contenido', () => ({ obtenerFotos: vi.fn() }))
import { obtenerFotos } from '../src/services/contenido'
import FiestasRecientes from '../src/components/home/FiestasRecientes.vue'

function montar() {
  const i18n = createI18n({ legacy: false, locale: 'es', messages: { es } })
  return mount(FiestasRecientes, { global: { plugins: [i18n], directives: { revelar: {} } } })
}

const foto = (n) => ({
  url: `https://res.cloudinary.com/x/${n}.jpg`, url2x: `https://res.cloudinary.com/x/${n}@2x.jpg`,
  ancho: 600, alto: 750, altEs: `Fiesta ${n}`, altCa: `Festa ${n}`, pieEs: `Pie ${n}`, pieCa: null
})

describe('Fiestas recientes', () => {
  it('sin fotos, la sección no aparece', async () => {
    obtenerFotos.mockResolvedValue([])
    const w = montar(); await flushPromises()
    expect(w.find('section').exists()).toBe(false)
  })

  it('si la API falla, la sección tampoco aparece (y la portada no se rompe)', async () => {
    obtenerFotos.mockRejectedValue(new Error('sin conexión'))
    const w = montar(); await flushPromises()
    expect(w.find('section').exists()).toBe(false)
  })

  it('con fotos, muestra cada una con su texto alternativo y su pie', async () => {
    obtenerFotos.mockResolvedValue([foto(1), foto(2)])
    const w = montar(); await flushPromises()
    const imgs = w.findAll('img')
    expect(imgs).toHaveLength(2)
    expect(imgs[0].attributes('alt')).toBe('Fiesta 1')
    expect(imgs[0].attributes('loading')).toBe('lazy')
    expect(w.text()).toContain('Pie 2')
  })
})
