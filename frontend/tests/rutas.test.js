import { describe, it, expect } from 'vitest'
import router from '../src/router'
import { PAGINAS, IDIOMAS, ANCLAS, rutaDe, idiomaDeRuta, anclaDe, traducirHash } from '../src/router/paginas'

describe('rutas por idioma', () => {
  it('cada página pública existe en castellano y en catalán', () => {
    for (const [pagina, rutas] of Object.entries(PAGINAS)) {
      for (const idioma of IDIOMAS) expect(rutas[idioma], `${pagina}-${idioma}`).toBeTruthy()
    }
  })

  it('las de catalán van bajo /ca y las de castellano no', () => {
    for (const rutas of Object.values(PAGINAS)) {
      expect(idiomaDeRuta(rutas.ca)).toBe('ca')
      expect(idiomaDeRuta(rutas.es)).toBe('es')
    }
  })

  it('no hay dos páginas con la misma dirección', () => {
    const todas = Object.values(PAGINAS).flatMap((r) => Object.values(r))
    expect(new Set(todas).size).toBe(todas.length)
  })

  it('el router lleva cada dirección a su página y su idioma', () => {
    for (const [pagina, rutas] of Object.entries(PAGINAS)) {
      for (const idioma of IDIOMAS) {
        const r = router.resolve(rutas[idioma])
        expect(r.meta, rutas[idioma]).toMatchObject({ pagina, idioma })
      }
    }
  })

  it('rutaDe construye el enlace en el idioma pedido, con ancla si hace falta', () => {
    expect(rutaDe('presupuesto', 'ca')).toEqual({ path: '/ca/pressupost' })
    expect(rutaDe('portada', 'es', '#contacto')).toEqual({ path: '/', hash: '#contacto' })
  })

  it('una dirección inexistente da la 404 en el idioma de la URL', () => {
    expect(router.resolve('/no-existe').name).toBe('no-encontrado')
    expect(router.resolve('/ca/no-existeix').name).toBe('no-encontrado-ca')
    expect(router.resolve('/ca/no-existeix').meta.idioma).toBe('ca')
  })

  it('/caramelos no se confunde con catalán', () => {
    expect(idiomaDeRuta('/caramelos')).toBe('es')
  })

  it('el panel y las opiniones no dependen del idioma de la URL', () => {
    expect(router.resolve('/admin').meta.idioma).toBeUndefined()
    expect(router.resolve('/opinion/abc').meta.idioma).toBeUndefined()
  })
})

describe('anclas de las secciones', () => {
  it('cada sección tiene ancla en los dos idiomas y no se repiten dentro de un idioma', () => {
    for (const idioma of IDIOMAS) {
      const ids = Object.values(ANCLAS).map((a) => a[idioma])
      expect(ids.every(Boolean), idioma).toBe(true)
      expect(new Set(ids).size, idioma).toBe(ids.length)
    }
  })

  it('las anclas van en el idioma de la página', () => {
    expect(anclaDe('queHago', 'es')).toBe('que-hago')
    expect(anclaDe('queHago', 'ca')).toBe('que-faig')
    expect(anclaDe('tuFiesta', 'ca')).toBe('la-teva-festa')
  })

  it('al cambiar de idioma se traduce el ancla de la URL', () => {
    expect(traducirHash('#que-hago', 'ca')).toBe('#que-faig')
    expect(traducirHash('#la-teva-festa', 'es')).toBe('#tu-fiesta')
    expect(traducirHash('#sobre-mi', 'ca')).toBe('#sobre-mi')
    expect(traducirHash('', 'ca')).toBe('')
    expect(traducirHash('#otra-cosa', 'ca')).toBe('#otra-cosa')
  })
})
