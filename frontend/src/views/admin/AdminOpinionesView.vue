<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { adminApi } from '../../services/auth'
import AdminCabecera from '../../components/admin/AdminCabecera.vue'
import { useNoIndexar } from './noIndexar'

useNoIndexar()
const router = useRouter()

const opiniones = ref([])
const aviso = ref('')
const avisoError = ref(false)
const nombreNuevo = ref('')
const enlaceNuevo = ref('')

const ESTADOS = { INVITADA: 'Enlace enviado', PENDIENTE: 'Por revisar', APROBADA: 'Publicada', RECHAZADA: 'Rechazada' }
const fecha = (i) => i ? new Intl.DateTimeFormat('es-ES', { day: 'numeric', month: 'short', year: 'numeric' }).format(new Date(i)) : ''
const porRevisar = computed(() => opiniones.value.filter((o) => o.estado === 'PENDIENTE').length)
const publicadas = computed(() => opiniones.value.filter((o) => o.estado === 'APROBADA').length)

function mostrar(t, e = false) { aviso.value = t; avisoError.value = e }
function manejar(e, porDefecto) {
  if (e.status === 401) { router.replace({ path: '/admin/login', query: { volver: '/admin/opiniones' } }); return }
  mostrar(porDefecto, true)
}

async function cargar() {
  try { opiniones.value = await adminApi('/opiniones') } catch (e) { manejar(e, 'No se han podido cargar las opiniones.') }
}

async function invitar() {
  if (!nombreNuevo.value.trim()) { mostrar('Escribe el nombre de la familia.', true); return }
  try {
    const inv = await adminApi('/opiniones/invitaciones', { method: 'POST', body: JSON.stringify({ nombre: nombreNuevo.value.trim() }) })
    enlaceNuevo.value = inv.enlace
    nombreNuevo.value = ''
    mostrar('Enlace creado. Cópialo y envíaselo: solo funciona una vez y caduca en 30 días.')
    await cargar()
  } catch (e) { manejar(e, 'No se ha podido crear el enlace.') }
}

async function copiar() {
  try { await navigator.clipboard.writeText(enlaceNuevo.value); mostrar('Enlace copiado.') } catch { mostrar('No se ha podido copiar; selecciónalo a mano.', true) }
}

async function moderar(o, estado) {
  try {
    await adminApi(`/opiniones/${o.id}/estado`, { method: 'PATCH', body: JSON.stringify({ estado }) })
    mostrar(estado === 'APROBADA' ? 'Opinión publicada en la web.' : 'Opinión retirada de la web.')
    await cargar()
  } catch (e) { manejar(e, 'No se ha podido cambiar la opinión.') }
}

async function eliminar(o) {
  if (!window.confirm(`¿Eliminar la opinión/invitación de ${o.nombreInvitado}? No se puede deshacer.`)) return
  try {
    await adminApi(`/opiniones/${o.id}`, { method: 'DELETE' })
    mostrar('Eliminada.')
    await cargar()
  } catch (e) { manejar(e, 'No se ha podido eliminar.') }
}

onMounted(cargar)
</script>

<template>
  <div class="panel">
    <AdminCabecera :subtitulo="`${porRevisar} opiniones por revisar · ${publicadas} publicadas`" />
    <p v-if="aviso" :class="['aviso', { 'aviso-error': avisoError }]" role="status">
      {{ aviso }} <button type="button" aria-label="Cerrar aviso" @click="aviso = ''">×</button>
    </p>

    <main class="cuerpo">
      <section class="bloque" aria-labelledby="titulo-invitar">
        <h2 id="titulo-invitar">Pedir una opinión</h2>
        <p class="ayuda">
          Lo más cómodo es pulsar «Pedir opinión» en una solicitud realizada. Si la familia no hizo la reserva por la web, crea aquí el enlace.
          En la portada, las opiniones aparecen cuando hay al menos 2 publicadas.
        </p>
        <form class="fila" @submit.prevent="invitar">
          <div class="campo crece">
            <label for="nombre-familia">Nombre de la familia</label>
            <input id="nombre-familia" v-model="nombreNuevo" type="text" maxlength="100" placeholder="Laura" />
          </div>
          <button type="submit" class="boton">Crear enlace</button>
        </form>
        <div v-if="enlaceNuevo" class="fila enlace">
          <div class="campo crece">
            <label for="enlace-nuevo">Enlace (solo se muestra ahora)</label>
            <input id="enlace-nuevo" :value="enlaceNuevo" readonly @focus="$event.target.select()" />
          </div>
          <button type="button" class="boton-sec" @click="copiar">Copiar</button>
        </div>
      </section>

      <section class="bloque" aria-labelledby="titulo-opiniones">
        <h2 id="titulo-opiniones">Opiniones</h2>
        <p v-if="!opiniones.length" class="vacio">Todavía no has pedido ninguna opinión.</p>
        <ul v-else class="lista">
          <li v-for="o in opiniones" :key="o.id" class="tarjeta">
            <div class="cabecera">
              <strong>{{ o.nombreInvitado }}</strong>
              <span :class="['estado', `estado-${o.estado.toLowerCase()}`]">{{ ESTADOS[o.estado] }}</span>
            </div>
            <template v-if="o.estado === 'INVITADA'">
              <p class="meta">Enlace creado el {{ fecha(o.invitadaEn) }} · caduca el {{ fecha(o.expiraEn) }}</p>
            </template>
            <template v-else>
              <p class="meta">{{ '★'.repeat(o.estrellas) }} · {{ o.autor }} · {{ fecha(o.enviadaEn) }}</p>
              <!-- Texto escrito por la familia: se muestra como texto (Vue lo escapa) -->
              <p class="texto">{{ o.texto }}</p>
            </template>
            <div class="acciones">
              <button v-if="o.estado === 'PENDIENTE' || o.estado === 'RECHAZADA'" type="button" class="boton" @click="moderar(o, 'APROBADA')">Publicar</button>
              <button v-if="o.estado === 'PENDIENTE' || o.estado === 'APROBADA'" type="button" class="boton-sec" @click="moderar(o, 'RECHAZADA')">{{ o.estado === 'APROBADA' ? 'Retirar' : 'Rechazar' }}</button>
              <button type="button" class="boton-peligro" @click="eliminar(o)">Eliminar</button>
            </div>
          </li>
        </ul>
      </section>
    </main>
  </div>
</template>

<style scoped>
.fila { display: flex; flex-wrap: wrap; gap: 12px; align-items: end; }
.fila.enlace { margin-top: 16px; padding: 14px; background: #f3f8f9; border-radius: 4px; }
.crece { flex: 1 1 280px; }
.lista { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: 12px; }
.tarjeta { border: 1px solid rgba(11,46,79,.12); border-radius: 4px; padding: 16px 18px; display: flex; flex-direction: column; gap: 8px; }
.cabecera { display: flex; justify-content: space-between; gap: 10px; align-items: center; }
.meta { margin: 0; font-size: 13px; color: var(--muted); }
.texto { margin: 0; font-size: 14px; line-height: 1.6; white-space: pre-line; overflow-wrap: anywhere; }
.acciones { display: flex; flex-wrap: wrap; gap: 10px; align-items: center; }
.estado { font-size: 11px; font-weight: 700; padding: 5px 10px; border-radius: 999px; white-space: nowrap; }
.estado-invitada { background: #ece9e2; color: #4b4a45; }
.estado-pendiente { background: #fbefc9; color: #795c0d; }
.estado-aprobada { background: #ddf2e3; color: #1e6b3a; }
.estado-rechazada { background: #f8deda; color: #9b2c1f; }
</style>
