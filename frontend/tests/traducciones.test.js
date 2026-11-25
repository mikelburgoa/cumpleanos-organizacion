import { describe, it, expect } from 'vitest'
import es from '../src/i18n/locales/es.json'
import ca from '../src/i18n/locales/ca.json'

// Lista "a.b.c" -> valor de todas las hojas del árbol de traducciones
function hojas(obj, prefijo = '') {
  return Object.entries(obj).flatMap(([k, v]) => {
    const ruta = prefijo ? `${prefijo}.${k}` : k
    return v !== null && typeof v === 'object' ? hojas(v, ruta) : [[ruta, v]]
  })
}
const variables = (texto) => [...String(texto).matchAll(/\{(\w+)\}/g)].map((m) => m[1]).sort()

describe('traducciones', () => {
  const mapaEs = new Map(hojas(es))
  const mapaCa = new Map(hojas(ca))

  it('castellano y catalán tienen exactamente las mismas claves', () => {
    expect([...mapaCa.keys()].sort()).toEqual([...mapaEs.keys()].sort())
  })

  it('no hay textos vacíos', () => {
    const vacios = [...mapaEs, ...mapaCa].filter(([, v]) => typeof v === 'string' && v.trim() === '')
    expect(vacios).toEqual([])
  })

  it('cada texto usa las mismas variables en los dos idiomas ({fecha}, {n}…)', () => {
    for (const [clave, textoEs] of mapaEs) {
      expect(variables(mapaCa.get(clave)), clave).toEqual(variables(textoEs))
    }
  })
})
