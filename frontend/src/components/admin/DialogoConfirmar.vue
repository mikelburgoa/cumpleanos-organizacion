<script setup>
import { ref, watch, nextTick } from 'vue'
import { estadoDialogo, responder } from '../../composables/confirmar'

// <dialog> nativo con showModal(): bloquea el fondo, mantiene el foco dentro y se cierra con Esc
const dialogo = ref(null)
const botonCancelar = ref(null)
let focoAnterior = null

watch(() => estadoDialogo.abierto, async (abierto) => {
  if (abierto) {
    focoAnterior = document.activeElement
    await nextTick()
    if (!dialogo.value.open) dialogo.value.showModal()
    botonCancelar.value?.focus() // en acciones peligrosas, el foco empieza en "Cancelar"
  } else {
    if (dialogo.value?.open) dialogo.value.close()
    focoAnterior?.focus?.()
  }
})

// Clic fuera de la tarjeta (en el fondo oscuro) = cancelar
function clicFondo(e) { if (e.target === dialogo.value) responder(false) }
</script>

<template>
  <dialog
    ref="dialogo"
    class="confirmar"
    aria-labelledby="confirmar-titulo"
    aria-describedby="confirmar-mensaje"
    @cancel.prevent="responder(false)"
    @click="clicFondo"
  >
    <div class="confirmar-tarjeta">
      <h2 id="confirmar-titulo">{{ estadoDialogo.titulo }}</h2>
      <p v-if="estadoDialogo.mensaje" id="confirmar-mensaje">{{ estadoDialogo.mensaje }}</p>
      <div class="confirmar-botones">
        <button ref="botonCancelar" type="button" class="confirmar-cancelar" @click="responder(false)">{{ estadoDialogo.cancelar }}</button>
        <button type="button" :class="['confirmar-aceptar', { peligro: estadoDialogo.peligro }]" @click="responder(true)">{{ estadoDialogo.aceptar }}</button>
      </div>
    </div>
  </dialog>
</template>

<style scoped>
.confirmar { padding: 0; border: 0; border-radius: 6px; background: transparent; max-width: min(92vw, 440px); width: 100%; }
.confirmar::backdrop { background: rgba(7, 33, 58, .55); backdrop-filter: blur(2px); }
.confirmar[open] { animation: aparecer .16s ease-out; }
.confirmar-tarjeta { padding: 28px 28px 22px; background: #FDFCF9; color: #0B2E4F; border-radius: 6px; box-shadow: 0 20px 50px rgba(7, 33, 58, .3); }
h2 { margin: 0 0 10px; font: 400 22px/1.25 'Young Serif', Georgia, serif; }
p { margin: 0; font: 14px/1.6 'Onest', sans-serif; color: #2C4A66; }
.confirmar-botones { display: flex; justify-content: flex-end; gap: 10px; margin-top: 24px; flex-wrap: wrap; }
button { min-height: 44px; padding: 0 18px; border-radius: 3px; font: 600 14px 'Onest', sans-serif; cursor: pointer; }
.confirmar-cancelar { border: 1px solid rgba(11, 46, 79, .25); background: #fff; color: #0B2E4F; }
.confirmar-aceptar { border: 0; background: #F2C14E; color: #07213A; }
.confirmar-aceptar.peligro { background: #B3261E; color: #fff; }
button:focus-visible { outline: 3px solid #1A7F86; outline-offset: 2px; }
@keyframes aparecer { from { opacity: 0; transform: translateY(8px) scale(.98); } }
@media (prefers-reduced-motion: reduce) { .confirmar[open] { animation: none; } }
@media (max-width: 480px) { .confirmar-botones button { flex: 1; } }
</style>
