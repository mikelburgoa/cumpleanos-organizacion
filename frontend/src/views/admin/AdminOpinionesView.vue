<script setup>
import { confirmar } from '../../composables/confirmar'
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { adminApi } from '../../services/auth'
import AdminMarco from '../../components/admin/AdminMarco.vue'
import { contadores } from '../../composables/panel'
import { useNoIndexar } from './noIndexar'

useNoIndexar()
const router = useRouter()

const opiniones = ref([])
const aviso = ref('')
const avisoError = ref(false)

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
  try {
    opiniones.value = await adminApi('/opiniones')
    contadores.opiniones = opiniones.value.filter((o) => o.estado === 'PENDIENTE').length
  } catch (e) { manejar(e, 'No se han podido cargar las opiniones.') }
}

async function moderar(o, estado) {
  try {
    await adminApi(`/opiniones/${o.id}/estado`, { method: 'PATCH', body: JSON.stringify({ estado }) })
    mostrar(estado === 'APROBADA' ? 'Opinión publicada en la web.' : 'Opinión retirada de la web.')
    await cargar()
  } catch (e) { manejar(e, 'No se ha podido cambiar la opinión.') }
}

async function eliminar(o) {
  if (!(await confirmar({ titulo: `¿Eliminar la opinión de ${o.nombreInvitado}?`, mensaje: 'Si estaba publicada, desaparecerá de la web. No se puede deshacer.' }))) return
  try {
    await adminApi(`/opiniones/${o.id}`, { method: 'DELETE' })
    mostrar('Eliminada.')
    await cargar()
  } catch (e) { manejar(e, 'No se ha podido eliminar.') }
}

onMounted(cargar)
</script>

<template>
  <AdminMarco eyebrow="OPINIONES" titulo="Opiniones" :subtitulo="`${porRevisar} por revisar · ${publicadas} publicadas`">
    <p v-if="aviso" :class="['aviso', { 'aviso-error': avisoError }]" role="status">
      {{ aviso }} <button type="button" aria-label="Cerrar aviso" @click="aviso = ''">×</button>
    </p>

    <div class="cuerpo">
      <section class="bloque" aria-labelledby="titulo-opiniones">
        <h2 id="titulo-opiniones">Recibidas</h2>
        <p class="ayuda">
          Para pedir una opinión, ve a <RouterLink to="/admin">Solicitudes → Realizadas</RouterLink> y pulsa «Pedir opinión».
          Cada mañana te llega un email si hay fiestas recientes a las que aún no se la has pedido.
          En la portada, las opiniones aparecen cuando hay al menos 2 publicadas.
        </p>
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
    </div>
  </AdminMarco>
</template>

<style scoped>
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
