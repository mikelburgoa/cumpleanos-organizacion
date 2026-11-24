import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import i18n from './i18n'
import revelar from './directivas/revelar'

// Fuentes servidas desde nuestro propio dominio (no desde Google):
// más rápido y sin enviar la IP de los visitantes a terceros (RGPD).
import '@fontsource/young-serif/400.css'
import '@fontsource/onest/400.css'
import '@fontsource/onest/500.css'
import '@fontsource/onest/600.css'
import '@fontsource/onest/700.css'
import './assets/main.css'
import './assets/panel.css'
import './assets/extras.css'

createApp(App).use(router).use(i18n).directive('revelar', revelar).mount('#app')
