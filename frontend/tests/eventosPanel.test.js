import { describe, it, expect } from 'vitest'
import { trocearEventos } from '../src/services/eventosPanel'

describe('avisos en directo del panel', () => {
  it('reconoce un evento completo', () => {
    const { eventos, resto } = trocearEventos('event:solicitud\ndata:solicitud\n\n')
    expect(eventos).toEqual([{ tipo: 'solicitud', datos: 'solicitud' }])
    expect(resto).toBe('')
  })

  it('guarda el trozo que aún no ha llegado entero', () => {
    const primero = trocearEventos('event:conectado\ndata:ok\n\nevent:solic')
    expect(primero.eventos).toEqual([{ tipo: 'conectado', datos: 'ok' }])
    const segundo = trocearEventos(primero.resto + 'itud\ndata:solicitud\n\n')
    expect(segundo.eventos).toEqual([{ tipo: 'solicitud', datos: 'solicitud' }])
  })

  it('ignora el latido y entiende saltos de línea de Windows', () => {
    const { eventos } = trocearEventos(':latido\n\nevent:solicitud\r\ndata:solicitud\r\n\r\n')
    expect(eventos).toEqual([{ tipo: 'solicitud', datos: 'solicitud' }])
  })
})
