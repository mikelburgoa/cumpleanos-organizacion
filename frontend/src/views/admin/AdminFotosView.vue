<script setup>
import { confirmar } from '../../composables/confirmar'
import { ref, reactive, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { adminApi } from '../../services/auth'
import AdminMarco from '../../components/admin/AdminMarco.vue'
import { useNoIndexar } from './noIndexar'

useNoIndexar()
const router = useRouter()

const MAX_BYTES = 10 * 1024 * 1024
const configurado = ref(true)
const fotos = ref([])
const aviso = ref('')
const avisoError = ref(false)
const subiendo = ref(false)
const archivo = ref(null)
const vistaPrevia = ref('')
const entrada = ref(null)
const nueva = reactive({ altEs: '', altCa: '', pieEs: '', pieCa: '' })

function mostrar(t, e = false) { aviso.value = t; avisoError.value = e }
function manejar(e, porDefecto) {
  if (e.status === 401) { router.replace({ path: '/admin/login', query: { volver: '/admin/fotos' } }); return }
  const codigos = {
    formato_no_permitido: 'Formato no permitido. Usa fotos JPG, PNG, WebP o HEIC.',
    archivo_demasiado_grande: 'La foto pesa más de 10 MB.',
    alt_obligatorio: 'La descripción en castellano y en catalán es obligatoria.',
    fotos_no_configuradas: 'Cloudinary no está configurado en el servidor.',
    error_almacen_fotos: 'Cloudinary no ha respondido. Inténtalo de nuevo.'
  }
  mostrar(codigos[e.datos?.error] ?? porDefecto, true)
}

async function cargar() {
  try {
    const r = await adminApi('/fotos')
    configurado.value = r.configurado
    fotos.value = r.fotos
  } catch (e) { manejar(e, 'No se han podido cargar las fotos.') }
}

// Elegida con el botón o arrastrada encima de la zona
const arrastrando = ref(false)
function soltar(evento) {
  arrastrando.value = false
  usarArchivo(evento.dataTransfer?.files?.[0] ?? null)
}
function elegir(evento) {
  usarArchivo(evento.target.files?.[0] ?? null)
}
function usarArchivo(f) {
  if (vistaPrevia.value) URL.revokeObjectURL(vistaPrevia.value)
  vistaPrevia.value = ''
  archivo.value = null
  if (!f) return
  if (f.size > MAX_BYTES) { mostrar('La foto pesa más de 10 MB.', true); if (entrada.value) entrada.value.value = ''; return }
  archivo.value = f
  vistaPrevia.value = URL.createObjectURL(f)
}
onUnmounted(() => { if (vistaPrevia.value) URL.revokeObjectURL(vistaPrevia.value) })

async function subir() {
  if (!archivo.value) { mostrar('Elige una foto.', true); return }
  if (!nueva.altEs.trim() || !nueva.altCa.trim()) { mostrar('Describe la foto en castellano y en catalán (lo leen los lectores de pantalla).', true); return }
  const datos = new FormData()
  datos.append('archivo', archivo.value)
  Object.entries(nueva).forEach(([k, v]) => datos.append(k, v.trim()))
  subiendo.value = true
  try {
    await adminApi('/fotos', { method: 'POST', body: datos })
    mostrar('Foto subida y publicada en la galería.')
    Object.assign(nueva, { altEs: '', altCa: '', pieEs: '', pieCa: '' })
    archivo.value = null
    if (vistaPrevia.value) URL.revokeObjectURL(vistaPrevia.value)
    vistaPrevia.value = ''
    if (entrada.value) entrada.value.value = ''
    await cargar()
  } catch (e) { manejar(e, 'No se ha podido subir la foto.') } finally { subiendo.value = false }
}

async function editar(f, cambios) {
  try {
    await adminApi(`/fotos/${f.id}`, { method: 'PATCH', body: JSON.stringify(cambios) })
    await cargar()
  } catch (e) { manejar(e, 'No se ha podido actualizar la foto.') }
}

// Edición en un diálogo: trabajamos sobre una copia para que "Cancelar" no deje cambios a medias
const dialogo = ref(null)
const editando = ref(null)
const textos = reactive({ altEs: '', altCa: '', pieEs: '', pieCa: '' })
const guardando = ref(false)

function abrirEdicion(f) {
  editando.value = f
  Object.assign(textos, { altEs: f.altEs ?? '', altCa: f.altCa ?? '', pieEs: f.pieEs ?? '', pieCa: f.pieCa ?? '' })
  dialogo.value?.showModal()
}
function cerrarEdicion() { dialogo.value?.close() }

async function guardarTextos() {
  if (!textos.altEs.trim() || !textos.altCa.trim()) { mostrar('La descripción en castellano y en catalán es obligatoria.', true); return }
  guardando.value = true
  try {
    await adminApi(`/fotos/${editando.value.id}`, {
      method: 'PATCH',
      body: JSON.stringify(Object.fromEntries(Object.entries(textos).map(([k, v]) => [k, v.trim()])))
    })
    cerrarEdicion()
    mostrar('Textos guardados.')
    await cargar()
  } catch (e) { manejar(e, 'No se han podido guardar los textos.') } finally { guardando.value = false }
}

function mover(i, dir) {
  const j = i + dir
  if (j < 0 || j >= fotos.value.length) return
  const a = fotos.value[i]
  const b = fotos.value[j]
  // Intercambiamos el orden de las dos fotos
  Promise.all([
    adminApi(`/fotos/${a.id}`, { method: 'PATCH', body: JSON.stringify({ orden: b.orden }) }),
    adminApi(`/fotos/${b.id}`, { method: 'PATCH', body: JSON.stringify({ orden: a.orden }) })
  ]).then(cargar).catch((e) => manejar(e, 'No se ha podido reordenar.'))
}

async function eliminar(f) {
  if (!(await confirmar({ titulo: '¿Eliminar esta foto?', mensaje: 'Se quitará de la galería y de Cloudinary. No se puede deshacer.' }))) return
  try {
    await adminApi(`/fotos/${f.id}`, { method: 'DELETE' })
    mostrar('Foto eliminada.')
    await cargar()
  } catch (e) { manejar(e, 'No se ha podido eliminar la foto.') }
}

onMounted(cargar)
</script>

<template>
  <AdminMarco eyebrow="FOTOS" titulo="Galería" :subtitulo="`${fotos.filter((f) => f.visible).length} fotos visibles en la web · en la portada salen las 12 primeras`">
    <p v-if="aviso" :class="['aviso', { 'aviso-error': avisoError }]" role="status">
      {{ aviso }} <button type="button" aria-label="Cerrar aviso" @click="aviso = ''">×</button>
    </p>

    <div class="cuerpo">
      <p v-if="!configurado" class="bloque aviso-config" role="alert">
        Cloudinary no está configurado: rellena CLOUDINARY_CLOUD_NAME, CLOUDINARY_API_KEY y CLOUDINARY_API_SECRET en el servidor.
      </p>

      <section class="bloque subir" aria-labelledby="titulo-subir">
        <h2 id="titulo-subir" class="sr-only">Subir una foto</h2>
        <form class="subir-form" @submit.prevent="subir">
          <label
            for="foto-archivo" :class="['zona-archivo', { encima: arrastrando, con: vistaPrevia }]"
            @dragover.prevent="arrastrando = true" @dragleave="arrastrando = false" @drop.prevent="soltar"
          >
            <img v-if="vistaPrevia" :src="vistaPrevia" alt="Vista previa de la foto elegida" />
            <template v-else>
              <svg width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 16V4M7 9l5-5 5 5M4 20h16" /></svg>
              <strong>Sube una foto</strong>
              <span>Arrástrala aquí o pulsa</span>
            </template>
            <input id="foto-archivo" ref="entrada" class="sr-only" type="file" accept="image/jpeg,image/png,image/webp,image/heic,image/heif" @change="elegir" />
          </label>
          <div class="campos">
            <div class="campo"><label for="alt-es">Descripción (castellano) *</label><input id="alt-es" v-model="nueva.altEs" maxlength="200" placeholder="Mesa dulce de una fiesta de sirenas" /></div>
            <div class="campo"><label for="alt-ca">Descripció (català) *</label><input id="alt-ca" v-model="nueva.altCa" maxlength="200" placeholder="Taula dolça d'una festa de sirenes" /></div>
            <div class="campo"><label for="pie-es">Pie de foto (castellano)</label><input id="pie-es" v-model="nueva.pieEs" maxlength="150" placeholder="Sirenas · Sant Lluís · 6 años" /></div>
            <div class="campo"><label for="pie-ca">Peu de foto (català)</label><input id="pie-ca" v-model="nueva.pieCa" maxlength="150" placeholder="Sirenes · Sant Lluís · 6 anys" /></div>
          </div>
          <div class="subir-lado">
            <p>JPG, PNG, WebP o HEIC, hasta 10 MB. Se publica optimizada y sin datos internos (como la ubicación GPS). Con niños reconocibles, solo con permiso de la familia.</p>
            <button type="submit" class="boton-sol" :disabled="subiendo || !configurado">{{ subiendo ? 'Subiendo…' : 'Subir foto' }}</button>
          </div>
        </form>
      </section>

      <section aria-labelledby="titulo-galeria">
        <h2 id="titulo-galeria" class="sr-only">Galería</h2>
        <div v-if="!fotos.length" class="bloque"><p class="vacio sin-margen">Aún no hay fotos.</p></div>
        <ul v-else class="rejilla">
          <li v-for="(f, i) in fotos" :key="f.id" :class="['foto', { oculta: !f.visible }]">
            <div class="foto-imagen">
              <img :src="f.miniatura" :alt="f.altEs" width="400" height="500" loading="lazy" />
              <span class="orden" :aria-label="`Posición ${i + 1}`">{{ i + 1 }}</span>
              <span :class="['visibilidad', { 'es-oculta': !f.visible }]">{{ f.visible ? 'Visible' : 'Oculta' }}</span>
            </div>
            <div class="foto-cuerpo">
              <p class="pie">{{ f.pieEs || f.altEs }}</p>
              <div class="acciones">
                <button type="button" class="boton-sec" @click="abrirEdicion(f)">Editar</button>
                <button type="button" class="boton-sec" :aria-pressed="!f.visible" @click="editar(f, { visible: !f.visible })">{{ f.visible ? 'Ocultar' : 'Mostrar' }}</button>
              </div>
              <div class="acciones secundarias">
                <button type="button" class="boton-sec flecha" :disabled="i === 0" aria-label="Mover antes" @click="mover(i, -1)">←</button>
                <button type="button" class="boton-sec flecha" :disabled="i === fotos.length - 1" aria-label="Mover después" @click="mover(i, 1)">→</button>
                <button type="button" class="boton-peligro" @click="eliminar(f)">Eliminar</button>
              </div>
            </div>
          </li>
        </ul>
      </section>
    </div>

    <dialog ref="dialogo" class="dialogo" aria-labelledby="titulo-editar" @close="editando = null">
      <form v-if="editando" class="dialogo-cuerpo" @submit.prevent="guardarTextos">
        <h2 id="titulo-editar">Editar foto</h2>
        <img :src="editando.miniatura" :alt="editando.altEs" class="dialogo-foto" />
        <div class="dos">
          <div class="campo"><label for="ed-ae">Descripción (castellano) *</label><input id="ed-ae" v-model="textos.altEs" maxlength="200" /></div>
          <div class="campo"><label for="ed-ac">Descripció (català) *</label><input id="ed-ac" v-model="textos.altCa" maxlength="200" /></div>
          <div class="campo"><label for="ed-pe">Pie de foto (castellano)</label><input id="ed-pe" v-model="textos.pieEs" maxlength="150" /></div>
          <div class="campo"><label for="ed-pc">Peu de foto (català)</label><input id="ed-pc" v-model="textos.pieCa" maxlength="150" /></div>
        </div>
        <p class="ayuda">La descripción no se ve: la leen los lectores de pantalla y Google. El pie sí aparece bajo la foto.</p>
        <div class="acciones">
          <button type="submit" class="boton" :disabled="guardando">{{ guardando ? 'Guardando…' : 'Guardar' }}</button>
          <button type="button" class="boton-sec" @click="cerrarEdicion">Cancelar</button>
        </div>
      </form>
    </dialog>
  </AdminMarco>
</template>

<style scoped>
.sin-margen { margin: 0; padding: 0; }
.aviso-config { color: #84251a; background: #f8deda; }
.sr-only { position: absolute; width: 1px; height: 1px; overflow: hidden; clip: rect(0 0 0 0); white-space: nowrap; }
.subir { padding: 20px; }
.subir-form { display: flex; flex-wrap: wrap; gap: 20px; align-items: stretch; }
.zona-archivo { position: relative; flex: 0 0 168px; min-height: 196px; box-sizing: border-box; border: 2px dashed rgba(26,127,134,.45); border-radius: 6px; background: var(--cream); display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 6px; padding: 14px; text-align: center; font-size: 13px; color: var(--muted); cursor: pointer; overflow: hidden; }
.zona-archivo svg { color: var(--teal); }
.zona-archivo strong { color: var(--navy); font-size: 14px; }
.zona-archivo.encima, .zona-archivo:hover { border-color: var(--teal); background: #eef6f5; }
.zona-archivo.con { padding: 0; border-style: solid; }
.zona-archivo img { width: 100%; height: 100%; object-fit: cover; position: absolute; inset: 0; }
.zona-archivo:focus-within { outline: 3px solid var(--teal); outline-offset: 2px; }
.campos { flex: 1 1 420px; min-width: 0; display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: 12px 16px; align-content: start; }
.subir-lado { flex: 1 1 200px; display: flex; flex-direction: column; justify-content: space-between; gap: 12px; }
.subir-lado p { margin: 0; font-size: 12px; line-height: 1.55; color: var(--muted); }
.boton-sol { min-height: 44px; padding: 0 16px; border: 0; border-radius: 2px; background: var(--yellow); color: var(--night); font: 700 14px 'Onest', sans-serif; cursor: pointer; }
.boton-sol:hover { background: #f7ce68; }
.boton-sol:disabled { opacity: .6; cursor: wait; }

.rejilla { list-style: none; margin: 0; padding: 0; display: grid; grid-template-columns: repeat(auto-fill, minmax(170px, 1fr)); gap: 16px; }
.foto { background: #fff; border: 1px solid rgba(11,46,79,.08); border-radius: 6px; overflow: hidden; display: flex; flex-direction: column; }
.foto-imagen { position: relative; }
.foto img { display: block; width: 100%; height: auto; aspect-ratio: 4 / 5; object-fit: cover; }
.foto.oculta img { opacity: .4; }
.orden { position: absolute; top: 8px; left: 8px; min-width: 24px; height: 24px; padding: 0 6px; box-sizing: border-box; border-radius: 12px; background: var(--night); color: var(--cream); font-size: 12px; font-weight: 700; display: inline-flex; align-items: center; justify-content: center; }
.visibilidad { position: absolute; top: 8px; right: 8px; padding: 3px 7px; border-radius: 2px; font-size: 11px; font-weight: 700; background: #ddf2e3; color: #1e5b33; }
.visibilidad.es-oculta { background: #ece9e2; color: #4b4a45; }
.foto-cuerpo { padding: 10px 12px 12px; display: flex; flex-direction: column; gap: 8px; }
.pie { margin: 0; font-size: 13px; font-weight: 600; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.acciones { display: flex; gap: 6px; align-items: center; }
.acciones .boton-sec { flex: 1; min-height: 36px; padding: 0 8px; }
.secundarias .flecha { flex: 0 0 36px; padding: 0; }
.secundarias .boton-peligro { margin-left: auto; min-height: 36px; }

.dos { display: grid; grid-template-columns: repeat(auto-fit, minmax(240px, 1fr)); gap: 12px; }
.dialogo { border: 0; border-radius: 6px; padding: 0; width: min(640px, 94vw); color: var(--navy); }
.dialogo::backdrop { background: rgba(7,33,58,.55); }
.dialogo-cuerpo { padding: 24px; display: flex; flex-direction: column; gap: 14px; }
.dialogo-cuerpo h2 { margin: 0; }
.dialogo-foto { width: 120px; aspect-ratio: 4 / 5; object-fit: cover; border-radius: 3px; }
.dialogo .acciones .boton, .dialogo .acciones .boton-sec { flex: 0 0 auto; }
</style>
