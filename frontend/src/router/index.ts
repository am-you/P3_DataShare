import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '@/views/HomeView.vue'
import LoginView from '@/views/LoginView.vue'
import RegisterView from '@/views/RegisterView.vue'
import DownloadView from '@/views/DownloadView.vue'
import FilesView from '@/views/FilesView.vue'
import PrivacyView from '@/views/PrivacyView.vue'
import { useAuthStore } from '@/stores/auth'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    { path: '/', name: 'home', component: HomeView },
    { path: '/login', name: 'login', component: LoginView, meta: { guest: true } },
    { path: '/register', name: 'register', component: RegisterView, meta: { guest: true } },
    { path: '/files', name: 'files', component: FilesView, meta: { requiresAuth: true } },
    { path: '/d/:token', name: 'download', component: DownloadView },
    { path: '/donnees', name: 'privacy', component: PrivacyView },
  ],
})

// Am.Yo : pages guest / espace perso
router.beforeEach((to) => {
  const auth = useAuthStore()
  if (to.meta.guest && auth.isAuthenticated) {
    return { name: 'home' }
  }
  if (to.meta.requiresAuth && !auth.isAuthenticated) {
    return { name: 'login' }
  }
  return true
})

export default router
