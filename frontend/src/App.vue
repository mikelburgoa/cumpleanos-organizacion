<script setup>
import DialogoConfirmar from './components/admin/DialogoConfirmar.vue'
import BandaEntorno from './components/layout/BandaEntorno.vue'
import BotonSubir from './components/layout/BotonSubir.vue'
import { useSeo } from './services/seo'

useSeo()
</script>

<template>
  <div id="top" />
  <RouterView />
  <DialogoConfirmar />
  <BandaEntorno />
  <BotonSubir />
</template>
