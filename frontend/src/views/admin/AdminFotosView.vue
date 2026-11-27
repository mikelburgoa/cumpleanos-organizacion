<script setup>
import { confirmar } from '../../composables/confirmar'
import { ref, reactive, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { adminApi } from '../../services/auth'
import AdminCabecera from '../../components/admin/AdminCabecera.vue'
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

function elegir(evento) {
  const f = evento.target.files?.[0] ?? null
  if (vistaPrevia.value) URL.revokeObjectURL(vistaPrevia.value)
  vistaPrevia.value = ''
  archivo.value = null
  if (!f) return
  if (f.size > MAX_BYTES) { mostrar('La foto pesa más de 10 MB.', true); evento.target.value = ''; return }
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
  <div class="panel">
    <AdminCabecera :subtitulo="`${fotos.filter((f) => f.visible).length} fotos visibles en la web`" />
    <p v-if="aviso" :class="['aviso', { 'aviso-error': avisoError }]" role="status">
      {{ aviso }} <button type="button" aria-label="Cerrar aviso" @click="aviso = ''">×</button>
    </p>

    <main class="cuerpo">
      <p v-if="!configurado" class="bloque aviso-config" role="alert">
        Cloudinary no está configurado: rellena CLOUDINARY_CLOUD_NAME, CLOUDINARY_API_KEY y CLOUDINARY_API_SECRET en el servidor.
      </p>

      <section class="bloque" aria-labelledby="titulo-subir">
        <h2 id="titulo-subir">Subir una foto</h2>
        <p class="ayuda">
          JPG, PNG, WebP o HEIC (iPhone), hasta 10 MB. Se publica optimizada y sin los datos internos del archivo (como la ubicación GPS).
          Antes de subirla, asegúrate de tener permiso de la familia si salen niños reconocibles.
        </p>
        <form class="subir" @submit.prevent="subir">
          <div class="campo">
            <label for="foto-archivo">Foto</label>
            <input id="foto-archivo" ref="entrada" type="file" accept="image/jpeg,image/png,image/webp,image/heic,image/heif" @change="elegir" />
          </div>
          <img v-if="vistaPrevia" :src="vistaPrevia" alt="Vista previa de la foto elegida" class="previa" />
          <div class="dos">
            <div class="campo"><label for="alt-es">Descripción (castellano) *</label><input id="alt-es" v-model="nueva.altEs" maxlength="200" placeholder="Mesa dulce de una fiesta de sirenas" /></div>
            <div class="campo"><label for="alt-ca">Descripció (català) *</label><input id="alt-ca" v-model="nueva.altCa" maxlength="200" placeholder="Taula dolça d'una festa de sirenes" /></div>
            <div class="campo"><label for="pie-es">Pie de foto (castellano)</label><input id="pie-es" v-model="nueva.pieEs" maxlength="150" placeholder="Sirenas · Sant Lluís · 6 años" /></div>
            <div class="campo"><label for="pie-ca">Peu de foto (català)</label><input id="pie-ca" v-model="nueva.pieCa" maxlength="150" placeholder="Sirenes · Sant Lluís · 6 anys" /></div>
          </div>
          <button type="submit" class="boton" :disabled="subiendo || !configurado">{{ subiendo ? 'Subiendo…' : 'Subir foto' }}</button>
        </form>
      </section>

      <section class="bloque" aria-labelledby="titulo-galeria">
        <h2 id="titulo-galeria">Galería</h2>
        <p class="ayuda">En la portada se muestran las 12 primeras fotos visibles, en este orden.</p>
        <p v-if="!fotos.length" class="vacio">Aún no hay fotos.</p>
        <ul v-else class="rejilla">
          <li v-for="(f, i) in fotos" :key="f.id" :class="['foto', { oculta: !f.visible }]">
            <img :src="f.miniatura" :alt="f.altEs" width="400" height="500" loading="lazy" />
            <p class="pie">{{ f.pieEs || f.altEs }}</p>
            <p v-if="!f.visible" class="etiqueta-oculta">Oculta en la web</p>
            <div class="acciones">
              <button type="button" class="boton-sec" @click="abrirEdicion(f)">Modificar</button>
              <button type="button" class="boton-sec" :aria-pressed="!f.visible" @click="editar(f, { visible: !f.visible })">{{ f.visible ? 'Ocultar' : 'Mostrar' }}</button>
              <button type="button" class="boton-sec" :disabled="i === 0" aria-label="Mover antes" @click="mover(i, -1)">↑</button>
              <button type="button" class="boton-sec" :disabled="i === fotos.length - 1" aria-label="Mover después" @click="mover(i, 1)">↓</button>
              <button type="button" class="boton-peligro" @click="eliminar(f)">Eliminar</button>
            </div>
          </li>
        </ul>
      </section>
    </main>

    <dialog ref="dialogo" class="dialogo" aria-labelledby="titulo-editar" @close="editando = null">
      <form v-if="editando" class="dialogo-cuerpo" @submit.prevent="guardarTextos">
        <h2 id="titulo-editar">Modificar foto</h2>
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
  </div>
</template>

<style scoped>
.aviso-config { color: #84251a; background: #f8deda; }
.subir { display: flex; flex-direction: column; gap: 14px; max-width: 720px; }
.previa { width: 200px; height: 200px; object-fit: cover; border-radius: 4px; }
.dos { display: grid; grid-template-columns: repeat(auto-fit, minmax(240px, 1fr)); gap: 12px; }
.subir .boton { align-self: flex-start; }
.rejilla { list-style: none; margin: 0; padding: 0; display: grid; grid-template-columns: repeat(auto-fill, minmax(260px, 1fr)); gap: 16px; }
.rejilla { grid-template-columns: repeat(auto-fill, minmax(220px, 1fr)); }
.foto { border: 1px solid rgba(11,46,79,.12); border-radius: 4px; padding: 12px; display: flex; flex-direction: column; gap: 8px; }
.foto img { width: 100%; height: auto; aspect-ratio: 4 / 5; object-fit: cover; border-radius: 3px; }
.pie { margin: 0; font-size: 13px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.etiqueta-oculta { margin: 0; font-size: 12px; font-weight: 600; color: #84251a; }
.dialogo { border: 0; border-radius: 6px; padding: 0; width: min(640px, 94vw); color: var(--navy); }
.dialogo::backdrop { background: rgba(7,33,58,.55); }
.dialogo-cuerpo { padding: 24px; display: flex; flex-direction: column; gap: 14px; }
.dialogo-cuerpo h2 { margin: 0; }
.dialogo-foto { width: 120px; aspect-ratio: 4 / 5; object-fit: cover; border-radius: 3px; }
.foto.oculta img { opacity: .4; }
.acciones { display: flex; flex-wrap: wrap; gap: 6px; align-items: center; }
</style>
