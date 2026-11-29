<script setup>
// Gráfico de barras sencillo, sin librerías: una sola serie (el título del bloque la nombra).
// - Vertical para el tiempo (meses, días); horizontal para categorías largas (servicios).
// - Cada barra es un botón: tooltip al pasar el ratón y también con el teclado.
// - Los valores siempre se pueden leer sin tooltip en "Ver los datos" (tabla).
import { ref, computed } from 'vue'

const props = defineProps({
  datos: { type: Array, required: true }, // [{ etiqueta, valor, detalle? }]
  horizontal: { type: Boolean, default: false },
  unidad: { type: String, default: '' }, // "solicitudes", "fiestas"…
  descripcion: { type: String, required: true } // para lectores de pantalla
})

const maximo = computed(() => Math.max(1, ...props.datos.map((d) => d.valor)))
const indiceMax = computed(() => props.datos.reduce((m, d, i, a) => (d.valor > a[m].valor ? i : m), 0))
const pct = (v) => `${(v / maximo.value) * 100}%`
// Tres líneas de referencia: 0, la mitad y el máximo (redondeados)
const marcas = computed(() => {
  const m = maximo.value
  return [...new Set([0, Math.round(m / 2), m])]
})

const activo = ref(null)
const texto = (d) => `${d.valor} ${props.unidad}`.trim()
</script>

<template>
  <figure class="grafico" :class="{ horizontal }">
    <figcaption class="sr-only">{{ descripcion }}</figcaption>

    <!-- Barras verticales -->
    <div v-if="!horizontal" class="vertical" role="list">
      <div class="rejilla" aria-hidden="true">
        <div v-for="m in marcas" :key="m" class="linea" :style="{ bottom: pct(m) }"><span>{{ m }}</span></div>
      </div>
      <div class="barras">
        <div v-for="(d, i) in datos" :key="d.etiqueta" class="columna" role="listitem">
          <button
            type="button" class="zona" :aria-label="`${d.etiqueta}: ${texto(d)}${d.detalle ? '. ' + d.detalle : ''}`"
            @pointerenter="activo = i" @pointerleave="activo = null" @focus="activo = i" @blur="activo = null"
          >
            <span v-if="i === indiceMax && d.valor > 0" class="valor-max" :style="{ bottom: pct(d.valor) }">{{ d.valor }}</span>
            <span class="barra" :class="{ encima: activo === i }" :style="{ height: d.valor ? pct(d.valor) : '0' }"></span>
            <span v-if="activo === i" class="tooltip" role="tooltip" :style="{ bottom: `calc(${pct(d.valor)} + 8px)` }">
              <strong>{{ texto(d) }}</strong>
              <span>{{ d.etiqueta }}</span>
              <span v-if="d.detalle" class="tooltip-detalle">{{ d.detalle }}</span>
            </span>
          </button>
          <span class="etiqueta" aria-hidden="true">{{ d.etiqueta }}</span>
        </div>
      </div>
    </div>

    <!-- Barras horizontales: nombre, barra y valor en la misma fila -->
    <ul v-else class="filas">
      <li v-for="(d, i) in datos" :key="d.etiqueta">
        <span class="fila-nombre">{{ d.etiqueta }}</span>
        <button
          type="button" class="fila-zona" :aria-label="`${d.etiqueta}: ${texto(d)}${d.detalle ? '. ' + d.detalle : ''}`"
          @pointerenter="activo = i" @pointerleave="activo = null" @focus="activo = i" @blur="activo = null"
        >
          <span class="fila-barra" :class="{ encima: activo === i }" :style="{ width: d.valor ? pct(d.valor) : '0' }"></span>
          <span v-if="activo === i && d.detalle" class="tooltip tooltip-fila" role="tooltip"><strong>{{ texto(d) }}</strong><span>{{ d.detalle }}</span></span>
        </button>
        <span class="fila-valor">{{ d.valor }}</span>
      </li>
    </ul>

    <details class="tabla">
      <summary>Ver los datos</summary>
      <table>
        <tbody>
          <tr v-for="d in datos" :key="d.etiqueta"><th scope="row">{{ d.etiqueta }}</th><td>{{ texto(d) }}</td><td v-if="datos.some((x) => x.detalle)">{{ d.detalle }}</td></tr>
        </tbody>
      </table>
    </details>
  </figure>
</template>

<style scoped>
.grafico { margin: 0; --serie: #008c99; --serie-encima: #33a7b1; }
.sr-only { position: absolute; width: 1px; height: 1px; overflow: hidden; clip: rect(0 0 0 0); white-space: nowrap; }

.vertical { position: relative; height: 140px; margin: 14px 0 26px 28px; }
.rejilla { position: absolute; inset: 0; }
.linea { position: absolute; left: 0; right: 0; border-top: 1px solid rgba(11,46,79,.08); }
.linea span { position: absolute; left: -28px; top: -8px; width: 22px; text-align: right; font-size: 11px; color: var(--muted); }
.linea:first-child { border-top-color: rgba(11,46,79,.25); }
.barras { position: absolute; inset: 0; display: flex; gap: 2px; }
.columna { position: relative; flex: 1 1 0; min-width: 0; display: flex; flex-direction: column; justify-content: flex-end; }
.zona { position: relative; height: 100%; width: 100%; padding: 0; border: 0; background: none; cursor: default; display: flex; align-items: flex-end; justify-content: center; }
.barra { display: block; width: min(70%, 28px); background: var(--serie); border-radius: 4px 4px 0 0; transition: background .12s; }
.barra.encima { background: var(--serie-encima); }
.valor-max { position: absolute; left: 0; right: 0; margin-bottom: 4px; text-align: center; font-size: 12px; font-weight: 700; color: var(--navy); }
.etiqueta { position: absolute; top: 100%; left: 0; right: 0; margin-top: 6px; text-align: center; font-size: 11px; color: var(--muted); white-space: nowrap; overflow: hidden; text-overflow: clip; }

.tooltip { position: absolute; bottom: calc(100% + 6px); left: 50%; transform: translateX(-50%); z-index: 2; display: flex; flex-direction: column; gap: 2px; min-width: 110px; padding: 8px 10px; border-radius: 4px; background: var(--night); color: var(--cream); font-size: 12px; text-align: left; white-space: nowrap; pointer-events: none; box-shadow: 0 6px 18px rgba(7,33,58,.25); }
.tooltip strong { font-size: 14px; }
.tooltip-detalle { color: rgba(253,252,249,.75); }

.filas { list-style: none; margin: 4px 0 0; padding: 0; display: flex; flex-direction: column; gap: 6px; }
.filas li { display: grid; grid-template-columns: minmax(90px, 34%) 1fr 36px; align-items: center; gap: 10px; min-height: 28px; }
.fila-nombre { font-size: 13px; color: var(--navy); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.fila-zona { position: relative; height: 24px; padding: 0; border: 0; background: none; cursor: default; display: flex; align-items: center; }
.fila-barra { display: block; height: 14px; background: var(--serie); border-radius: 0 4px 4px 0; transition: background .12s; }
.fila-barra.encima { background: var(--serie-encima); }
.fila-valor { font-size: 13px; font-weight: 700; color: var(--navy); text-align: right; }
.tooltip-fila { bottom: auto; top: 50%; left: auto; right: 0; transform: translateY(-50%); }

.zona:focus-visible, .fila-zona:focus-visible { outline: 3px solid var(--teal); outline-offset: 2px; }
.tabla { margin-top: 6px; font-size: 13px; }
.tabla summary { cursor: pointer; color: var(--teal); font-weight: 600; min-height: 32px; display: inline-flex; align-items: center; }
.tabla table { width: 100%; border-collapse: collapse; margin-top: 6px; }
.tabla th, .tabla td { padding: 6px 8px; border-bottom: 1px solid rgba(11,46,79,.08); text-align: left; font-weight: 400; }
.tabla td { color: var(--muted); }
@media (prefers-reduced-motion: reduce) { .barra, .fila-barra { transition: none; } }
</style>
