import { createApp } from 'vue'
import { createPinia } from 'pinia'

// Am.Yo : police servie par l'application, aucun appel à Google
import '@fontsource/outfit/latin-400.css'
import '@fontsource/outfit/latin-500.css'
import '@fontsource/outfit/latin-600.css'
import '@fontsource/outfit/latin-700.css'
import './assets/base-responsive.css'
import App from './App.vue'
import router from './router'

const app = createApp(App)

app.use(createPinia())
app.use(router)

app.mount('#app')
