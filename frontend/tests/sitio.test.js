import { describe, it, expect } from 'vitest'
import { enlaceWhatsapp, CONTACTO } from '../src/data/sitio'

describe('enlace de WhatsApp', () => {
  it('sin mensaje abre el chat con el número', () => {
    expect(enlaceWhatsapp()).toBe(`https://wa.me/${CONTACTO.telefonoWhatsapp}`)
  })

  it('codifica el mensaje (espacios, tildes, ñ, ¿?)', () => {
    const url = new URL(enlaceWhatsapp('¿Hola Mikel? Mañana & más'))
    expect(url.searchParams.get('text')).toBe('¿Hola Mikel? Mañana & más')
  })

  it('el número lleva prefijo de país y solo cifras', () => {
    expect(CONTACTO.telefonoWhatsapp).toMatch(/^34\d{9}$/)
  })
})
