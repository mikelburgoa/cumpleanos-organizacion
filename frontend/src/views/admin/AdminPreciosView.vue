<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { adminApi } from '../../services/auth'
import AdminMarco from '../../components/admin/AdminMarco.vue'
import { useNoIndexar } from './noIndexar'
import { useAvisos } from './utilidades'

useNoIndexar()
const { aviso, avisoError, mostrar, manejar } = useAvisos('/admin/precios')
const CODIGOS = {
  precios_vacios: 'Para publicar los precios, añade al menos un servicio o el precio de una franja.',
  validacion: 'Revisa los campos: hay alguno vacío o con un valor fuera de rango.'
}

// ---------- Precios ----------
const precios = reactive({ publicados: false, manana: null, tarde: null, diaCompleto: null, extras: [] })
const guardandoPrecios = ref(false)
const numero = (v) => (v === '' || v === null || v === undefined ? null : Number(v))

// Ejemplo en vivo: una fiesta de tarde con 15 niños que elige todos los servicios
const ejemplo = computed(() => {
  const base = numero(precios.tarde) ?? 0
  const servicios = precios.extras.reduce((t, e) => t + (numero(e.precio) ?? 0) * (e.porNino ? 15 : 1), 0)
  return base + servicios || null
})

async function guardarPrecios() {
  guardandoPrecios.value = true
  try {
    const cuerpo = {
      ...precios,
      manana: numero(precios.manana), tarde: numero(precios.tarde), diaCompleto: numero(precios.diaCompleto),
      extras: precios.extras.map((e) => ({ ...e, precio: numero(e.precio) ?? 0, porNino: !!e.porNino }))
    }
    Object.assign(precios, await adminApi('/precios', { method: 'PUT', body: JSON.stringify(cuerpo) }))
    mostrar(precios.publicados ? 'Precios guardados y publicados en la web.' : 'Precios guardados (sin publicar en la web).')
  } catch (e) {
    await manejar(e, 'No se han podido guardar los precios.', CODIGOS)
  } finally {
    guardandoPrecios.value = false
  }
}
const nuevoExtra = () => precios.extras.push({ nombreEs: '', nombreCa: '', precio: null, porNino: false })

onMounted(async () => {
  try { Object.assign(precios, await adminApi('/precios')) } catch (e) { await manejar(e, 'No se han podido cargar los precios.') }
})
</script>

<template>
  <AdminMarco eyebrow="CONTENIDO DE LA WEB" titulo="Precios" subtitulo="Precios aproximados que ven las familias al pedir presupuesto.">
    <p v-if="aviso" :class="['aviso', { 'aviso-error': avisoError }]" role="status">
      {{ aviso }} <button type="button" aria-label="Cerrar aviso" @click="aviso = ''">×</button>
    </p>

    <section class="bloque" aria-labelledby="t-precios">
      <h2 id="t-precios">Servicios y precios</h2>
      <p class="ayuda">Al pedir presupuesto, la familia marca los servicios que quiere y cuántos niños serán, y ve un precio «desde». Cada servicio puede ser de precio fijo (una piñata) o por niño (la merienda). Es orientativo: el precio final lo cierras tú. Mientras no lo publiques, no se muestra nada.</p>
      <form class="precios" @submit.prevent="guardarPrecios">
        <fieldset>
          <legend>Servicios</legend>
          <p v-if="!precios.extras.length" class="ayuda sin-margen">Añade lo que ofreces: merienda, pintacaras, ambientación, piñata, animación…</p>
          <div v-for="(e, i) in precios.extras" :key="i" class="extra">
            <label>Nombre (castellano)<input v-model="e.nombreEs" maxlength="60" required placeholder="Merienda" /></label>
            <label>Nom (català)<input v-model="e.nombreCa" maxlength="60" required placeholder="Berenar" /></label>
            <label class="estrecho">Precio (€)<input v-model="e.precio" type="number" min="0" max="5000" inputmode="numeric" required /></label>
            <label class="estrecho">Se cobra
              <select v-model="e.porNino">
                <option :value="false">Precio fijo</option>
                <option :value="true">Por niño</option>
              </select>
            </label>
            <button type="button" class="boton-peligro" :aria-label="`Quitar el servicio ${e.nombreEs || i + 1}`" @click="precios.extras.splice(i, 1)">Quitar</button>
          </div>
          <button v-if="precios.extras.length < 20" type="button" class="boton-sec" @click="nuevoExtra">+ Añadir servicio</button>
        </fieldset>
        <fieldset>
          <legend>Precio base por franja (opcional, €)</legend>
          <p class="ayuda sin-margen">Por ejemplo, lo que cuesta tu tiempo de animación según la franja. Vacío = no suma nada.</p>
          <div class="fila">
            <label>Mañana<input v-model="precios.manana" type="number" min="0" max="10000" inputmode="numeric" placeholder="—" /></label>
            <label>Tarde<input v-model="precios.tarde" type="number" min="0" max="10000" inputmode="numeric" placeholder="—" /></label>
            <label>Día completo<input v-model="precios.diaCompleto" type="number" min="0" max="10000" inputmode="numeric" placeholder="—" /></label>
          </div>
        </fieldset>

        <p v-if="ejemplo !== null" class="ejemplo">Ejemplo: una fiesta de tarde con 15 niños que eligiera todos los servicios vería <strong>desde {{ ejemplo }} €</strong>.</p>
        <div class="pie-form">
          <label class="publicar"><input v-model="precios.publicados" type="checkbox" /> Mostrar el precio orientativo en la web</label>
          <button type="submit" class="boton-sol" :disabled="guardandoPrecios">{{ guardandoPrecios ? 'Guardando…' : 'Guardar precios' }}</button>
        </div>
      </form>
    </section>

  </AdminMarco>
</template>

<style scoped>
.bloque h2 { font-size: 24px; margin-bottom: 10px; }
.sin-margen { margin: 0 0 10px; }
.precios { display: flex; flex-direction: column; gap: 18px; }
fieldset { margin: 0; padding: 0; border: 0; display: flex; flex-direction: column; gap: 10px; }
legend { padding: 0; margin-bottom: 8px; font-size: 13px; font-weight: 700; letter-spacing: .04em; color: var(--navy); }
.fila { display: grid; grid-template-columns: repeat(auto-fit, minmax(170px, 1fr)); gap: 12px; }
label { display: flex; flex-direction: column; gap: 5px; font-size: 12px; font-weight: 600; color: var(--navy); }
input, textarea, select { min-height: 42px; padding: 8px 10px; border: 1px solid rgba(11,46,79,.22); border-radius: 3px; font: 14px/1.5 'Onest', sans-serif; color: var(--navy); background: #fff; }
textarea { resize: vertical; }
.extra { display: grid; grid-template-columns: minmax(0, 1fr) minmax(0, 1fr) 100px 130px auto; gap: 10px; align-items: end; padding-bottom: 10px; border-bottom: 1px solid rgba(11,46,79,.06); }
.boton-sec { align-self: flex-start; }
.ejemplo { margin: 0; padding: 12px 14px; background: #e4f1ec; border-radius: 4px; font-size: 14px; }
.pie-form { display: flex; flex-wrap: wrap; gap: 12px; align-items: center; justify-content: space-between; margin-top: 14px; }
.publicar { flex-direction: row; align-items: center; gap: 10px; font-size: 14px; cursor: pointer; }
.publicar input { min-height: 0; width: 18px; height: 18px; accent-color: var(--teal); }
.boton-sol { min-height: 44px; padding: 0 18px; border: 0; border-radius: 2px; background: var(--yellow); color: var(--night); font: 700 14px 'Onest', sans-serif; cursor: pointer; }
.boton-sol:hover { background: #f7ce68; }
.boton-sol:disabled { opacity: .6; cursor: wait; }

.preguntas { list-style: none; margin: 0; padding: 0; border-top: 1px solid rgba(11,46,79,.08); }
.preguntas li { border-bottom: 1px solid rgba(11,46,79,.08); }
.pregunta-titulo { width: 100%; min-height: 50px; display: flex; align-items: center; gap: 12px; padding: 10px 4px; border: 0; background: none; color: var(--navy); font: 600 15px 'Onest', sans-serif; text-align: left; cursor: pointer; }
.pregunta-titulo:hover { color: var(--teal); }
.num { flex: 0 0 26px; height: 26px; border-radius: 13px; background: var(--night); color: var(--cream); font-size: 12px; display: inline-flex; align-items: center; justify-content: center; }
.pregunta-edicion { padding: 4px 4px 18px; display: flex; flex-direction: column; gap: 14px; }
.dos-columnas { display: grid; grid-template-columns: repeat(auto-fit, minmax(260px, 1fr)); gap: 18px; }
.columna { display: flex; flex-direction: column; gap: 10px; }
.idioma { margin: 0; font-size: 11px; font-weight: 700; letter-spacing: .16em; color: var(--teal); }
.acciones-pregunta { display: flex; gap: 8px; align-items: center; }
.acciones-pregunta .boton-sec { min-width: 40px; }
.acciones-pregunta .boton-peligro { margin-left: auto; }
.pregunta-titulo:focus-visible { outline: 3px solid var(--teal); outline-offset: 2px; }
@media (max-width: 700px) { .extra { grid-template-columns: 1fr 1fr; } }
</style>
