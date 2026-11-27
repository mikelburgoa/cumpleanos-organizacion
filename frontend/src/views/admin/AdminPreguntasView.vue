<script setup>
import { ref, onMounted } from 'vue'
import { adminApi } from '../../services/auth'
import AdminMarco from '../../components/admin/AdminMarco.vue'
import { useNoIndexar } from './noIndexar'
import { useAvisos } from './utilidades'

useNoIndexar()
const { aviso, avisoError, mostrar, manejar } = useAvisos('/admin/preguntas')
const CODIGOS = {
  validacion: 'Revisa los campos: hay alguno vacío o con un valor fuera de rango.'
}

// ---------- Preguntas frecuentes ----------
const preguntas = ref([])
const guardandoPreguntas = ref(false)
const abierta = ref(null)
function nuevaPregunta() {
  preguntas.value.push({ preguntaEs: '', respuestaEs: '', preguntaCa: '', respuestaCa: '' })
  abierta.value = preguntas.value.length - 1
}
function mover(i, d) {
  const lista = preguntas.value
  ;[lista[i], lista[i + d]] = [lista[i + d], lista[i]]
  abierta.value = i + d
}
function quitar(i) {
  preguntas.value.splice(i, 1)
  abierta.value = null
}
async function guardarPreguntas() {
  guardandoPreguntas.value = true
  try {
    preguntas.value = await adminApi('/preguntas', { method: 'PUT', body: JSON.stringify({ preguntas: preguntas.value }) })
    mostrar('Preguntas guardadas. Ya se ven en la web.')
  } catch (e) {
    await manejar(e, 'No se han podido guardar las preguntas.', CODIGOS)
  } finally {
    guardandoPreguntas.value = false
  }
}

onMounted(async () => {
  try { preguntas.value = await adminApi('/preguntas') } catch (e) { await manejar(e, 'No se han podido cargar las preguntas.') }
})
</script>

<template>
  <AdminMarco eyebrow="CONTENIDO DE LA WEB" titulo="Preguntas frecuentes" subtitulo="Salen en la portada de la web, en castellano y en catalán.">
    <p v-if="aviso" :class="['aviso', { 'aviso-error': avisoError }]" role="status">
      {{ aviso }} <button type="button" aria-label="Cerrar aviso" @click="aviso = ''">×</button>
    </p>

    <section class="bloque" aria-labelledby="t-preguntas">
      <h2 id="t-preguntas">Preguntas y respuestas</h2>
      <p class="ayuda">Salen en la portada, en castellano y en catalán, y Google puede mostrarlas en los resultados de búsqueda. Pulsa una para editarla.</p>
      <ol class="preguntas">
        <li v-for="(q, i) in preguntas" :key="i" :class="{ abierta: abierta === i }">
          <button type="button" class="pregunta-titulo" :aria-expanded="abierta === i" @click="abierta = abierta === i ? null : i">
            <span class="num">{{ i + 1 }}</span>{{ q.preguntaEs || 'Pregunta nueva' }}
          </button>
          <div v-if="abierta === i" class="pregunta-edicion">
            <div class="dos-columnas">
              <div class="columna">
                <p class="idioma">CASTELLANO</p>
                <label>Pregunta<input v-model="q.preguntaEs" maxlength="200" /></label>
                <label>Respuesta<textarea v-model="q.respuestaEs" rows="4" maxlength="1500"></textarea></label>
              </div>
              <div class="columna">
                <p class="idioma">CATALÀ</p>
                <label>Pregunta<input v-model="q.preguntaCa" maxlength="200" /></label>
                <label>Resposta<textarea v-model="q.respuestaCa" rows="4" maxlength="1500"></textarea></label>
              </div>
            </div>
            <div class="acciones-pregunta">
              <button type="button" class="boton-sec" :disabled="i === 0" aria-label="Subir" @click="mover(i, -1)">↑</button>
              <button type="button" class="boton-sec" :disabled="i === preguntas.length - 1" aria-label="Bajar" @click="mover(i, 1)">↓</button>
              <button type="button" class="boton-peligro" @click="quitar(i)">Quitar pregunta</button>
            </div>
          </div>
        </li>
      </ol>
      <div class="pie-form">
        <button v-if="preguntas.length < 30" type="button" class="boton-sec" @click="nuevaPregunta">+ Añadir pregunta</button>
        <button type="button" class="boton-sol" :disabled="guardandoPreguntas" @click="guardarPreguntas">{{ guardandoPreguntas ? 'Guardando…' : 'Guardar preguntas' }}</button>
      </div>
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
