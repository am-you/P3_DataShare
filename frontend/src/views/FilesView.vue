<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { api } from '@/api/client'
import { useAuthStore } from '@/stores/auth'
import UploadModal from '@/components/UploadModal.vue'
import IconPlus from '@/components/icons/IconPlus.vue'
import { useDialogFocus } from '@/composables/useDialogFocus'

type FileStatus = 'ACTIVE' | 'EXPIRED'
type Tab = 'all' | 'active' | 'expired'

interface FileSummary {
  id: string
  name: string
  sizeBytes: number
  mimeType: string
  createdAt: string
  expiresAt: string
  status: FileStatus
  protected: boolean
  downloadUrl: string | null
  tags: string[]
}

const auth = useAuthStore()
const router = useRouter()
// Am.Yo : US06, seuls les fichiers non expirés sont affichés par défaut
const tab = ref<Tab>('active')
const tagFilter = ref('')
const files = ref<FileSummary[]>([])
const loading = ref(false)
const error = ref<string | null>(null)
const showUpload = ref(false)
const pendingDelete = ref<FileSummary | null>(null)
const deleting = ref(false)
const drawerOpen = ref(false)
const pendingAccountDelete = ref(false)
const deletingAccount = ref(false)
const fileDialog = ref<HTMLElement | null>(null)
const accountDialog = ref<HTMLElement | null>(null)

useDialogFocus(fileDialog, () => pendingDelete.value !== null, cancelDelete)
useDialogFocus(accountDialog, () => pendingAccountDelete.value, cancelDeleteAccount)

const title = computed(() => {
  if (tab.value === 'active') return 'Fichiers actifs'
  if (tab.value === 'expired') return 'Fichiers expirés'
  return 'Mes fichiers'
})

onMounted(() => {
  if (!auth.isAuthenticated) {
    router.push('/login')
    return
  }
  void loadFiles()
})

watch([tab, tagFilter], () => {
  void loadFiles()
})

async function loadFiles() {
  loading.value = true
  error.value = null
  try {
    const params: Record<string, string> = { status: tab.value }
    if (tagFilter.value.trim()) {
      params.tag = tagFilter.value.trim()
    }
    const { data } = await api.get<FileSummary[]>('/files', { params })
    files.value = data
  } catch (err: unknown) {
    error.value = readMessage(err, 'Impossible de charger l’historique')
  } finally {
    loading.value = false
  }
}

function logout() {
  auth.logout()
  router.push('/login')
}

function openDownload(file: FileSummary) {
  const token = file.downloadUrl?.split('/').pop()
  if (token) {
    router.push({ name: 'download', params: { token } })
  }
}

function askDelete(file: FileSummary) {
  pendingDelete.value = file
}

function cancelDelete() {
  pendingDelete.value = null
}

async function confirmDelete() {
  if (!pendingDelete.value) return
  deleting.value = true
  error.value = null
  try {
    await api.delete(`/files/${pendingDelete.value.id}`)
    pendingDelete.value = null
    await loadFiles()
  } catch (err: unknown) {
    error.value = readMessage(err, 'Suppression impossible')
  } finally {
    deleting.value = false
  }
}

function formatSize(bytes: number): string {
  if (bytes < 1024) return `${bytes} o`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1).replace('.', ',')} Ko`
  if (bytes < 1024 * 1024 * 1024) return `${(bytes / (1024 * 1024)).toFixed(1).replace('.', ',')} Mo`
  return `${(bytes / (1024 * 1024 * 1024)).toFixed(2).replace('.', ',')} Go`
}

function formatDate(value: string): string {
  return new Date(value).toLocaleString('fr-FR')
}

function daysLeftLabel(file: FileSummary): string {
  if (file.status === 'EXPIRED') return 'Expiré'
  const ms = new Date(file.expiresAt).getTime() - Date.now()
  const days = Math.max(0, Math.ceil(ms / (1000 * 60 * 60 * 24)))
  if (days <= 1) return 'Expire demain'
  return `Expire dans ${days} jours`
}

function readMessage(err: unknown, fallback: string): string {
  if (typeof err === 'object' && err !== null && 'response' in err) {
    const response = (err as { response?: { data?: { message?: string } } }).response
    if (response?.data?.message) {
      return response.data.message
    }
  }
  return fallback
}

function goHome() {
  drawerOpen.value = false
  router.push('/')
}

function setTab(next: Tab) {
  tab.value = next
  drawerOpen.value = false
}

function askDeleteAccount() {
  drawerOpen.value = false
  pendingAccountDelete.value = true
}

function cancelDeleteAccount() {
  pendingAccountDelete.value = false
}

async function confirmDeleteAccount() {
  deletingAccount.value = true
  error.value = null
  try {
    await auth.deleteAccount()
    pendingAccountDelete.value = false
    await router.push('/')
  } catch (err: unknown) {
    error.value = readMessage(err, 'Impossible de supprimer le compte')
  } finally {
    deletingAccount.value = false
  }
}
</script>

<template>
  <div class="space-page">
    <aside class="sidebar" aria-label="Navigation Mon espace">
      <RouterLink class="brand" to="/">DataShare</RouterLink>
      <nav class="side-nav">
        <button type="button" class="side-link active" @click="setTab('active')">Mes fichiers</button>
        <button type="button" class="side-link danger-link" @click="askDeleteAccount">
          Supprimer mon compte
        </button>
      </nav>
      <RouterLink class="legal-side" to="/donnees">Données</RouterLink>
    </aside>

    <div v-if="drawerOpen" class="drawer-backdrop" @click="drawerOpen = false" />
    <aside class="drawer" :class="{ open: drawerOpen }" aria-label="Menu mobile">
      <div class="drawer-top">
        <button type="button" class="close-drawer" aria-label="Fermer" @click="drawerOpen = false">
          ×
        </button>
        <p class="brand">DataShare</p>
      </div>
      <nav class="side-nav">
        <button type="button" class="side-link active" @click="setTab('active')">Mes fichiers</button>
        <button type="button" class="side-link danger-link" @click="askDeleteAccount">
          Supprimer mon compte
        </button>
        <button type="button" class="side-link" @click="goHome">Accueil</button>
        <button type="button" class="side-link" @click="logout">Déconnexion</button>
        <RouterLink class="side-link legal-drawer" to="/donnees" @click="drawerOpen = false">
          Données
        </RouterLink>
      </nav>
    </aside>

    <div class="content-shell">
      <header class="topbar">
        <button type="button" class="menu-btn" aria-label="Ouvrir le menu" @click="drawerOpen = true">
          <span class="burger" aria-hidden="true" />
        </button>
        <div class="profile" aria-label="Profil">
          <span class="avatar" aria-hidden="true">{{ auth.displayName.slice(0, 1).toUpperCase() }}</span>
          <span class="profile-name">{{ auth.displayName }}</span>
        </div>
      </header>

      <main class="panel">
        <div class="panel-head">
          <h1>{{ title }}</h1>
          <div class="panel-actions">
            <button type="button" class="add-desktop" @click="showUpload = true">
              Ajouter des fichiers
            </button>
            <button type="button" class="logout-desktop" @click="logout">Déconnexion</button>
          </div>
          <button type="button" class="add-mobile-inline" @click="showUpload = true">
            Ajouter
          </button>
        </div>

        <nav class="ds-switch tabs" aria-label="Filtrer l’historique">
          <button type="button" :class="{ active: tab === 'all' }" @click="tab = 'all'">Tous</button>
          <button type="button" :class="{ active: tab === 'active' }" @click="tab = 'active'">
            Actifs
          </button>
          <button type="button" :class="{ active: tab === 'expired' }" @click="tab = 'expired'">
            Expiré
          </button>
        </nav>

        <label class="tag-filter">
          Filtrer par tag
          <input v-model="tagFilter" type="text" placeholder="ex. cours" maxlength="30" />
        </label>

        <p v-if="loading" class="ds-muted">Chargement…</p>
        <p v-if="error" class="ds-error" role="alert">{{ error }}</p>
        <p v-if="!loading && files.length === 0" class="empty">Aucun fichier dans cet onglet.</p>

        <ul v-if="files.length" class="list">
          <li
            v-for="file in files"
            :key="file.id"
            :class="{ 'expired-row': file.status === 'EXPIRED' }"
          >
            <div class="meta">
              <div class="name-row">
                <span class="file-ico" aria-hidden="true">📄</span>
                <strong>
                  <span v-if="file.protected" aria-label="Protégé par mot de passe">🔒 </span>
                  {{ file.name }}
                </strong>
              </div>
              <p>{{ formatSize(file.sizeBytes) }} · {{ daysLeftLabel(file) }}</p>
              <p class="sub">envoyé le {{ formatDate(file.createdAt) }}</p>
              <p v-if="file.tags?.length" class="tags">
                <span v-for="tag in file.tags" :key="tag" class="tag">{{ tag }}</span>
              </p>
              <p v-if="file.status === 'EXPIRED'" class="expired">
                Ce fichier a expiré : le lien ne marche plus. Le fichier est effacé du serveur la nuit
                suivante, seule cette ligne reste dans votre historique.
              </p>
            </div>
            <div class="row-actions">
              <button type="button" class="danger-text" @click="askDelete(file)">Supprimer</button>
              <button
                v-if="file.status === 'ACTIVE'"
                type="button"
                class="access-plus"
                @click="openDownload(file)"
              >
                Accéder
                <IconPlus class="plus" />
              </button>
            </div>
          </li>
        </ul>
      </main>
    </div>

    <div
      v-if="pendingDelete"
      ref="fileDialog"
      class="confirm"
      role="dialog"
      aria-modal="true"
      aria-label="Supprimer le fichier"
      tabindex="-1"
    >
      <p>
        Supprimer définitivement <strong>{{ pendingDelete.name }}</strong> ? Cette action est
        irréversible.
      </p>
      <div class="row-actions">
        <button type="button" class="ghost" @click="cancelDelete" :disabled="deleting">Annuler</button>
        <button type="button" class="btn-peach" @click="confirmDelete" :disabled="deleting">
          {{ deleting ? 'Suppression…' : 'Confirmer' }}
        </button>
      </div>
    </div>

    <div
      v-if="pendingAccountDelete"
      ref="accountDialog"
      class="confirm"
      role="dialog"
      aria-modal="true"
      aria-label="Supprimer mon compte"
      tabindex="-1"
    >
      <p>
        Supprimer définitivement votre compte
        <strong v-if="auth.email">{{ auth.email }}</strong>
        ? Tous vos fichiers seront effacés. Cette action est irréversible.
      </p>
      <div class="row-actions">
        <button
          type="button"
          class="ghost"
          @click="cancelDeleteAccount"
          :disabled="deletingAccount"
        >
          Annuler
        </button>
        <button
          type="button"
          class="btn-peach"
          @click="confirmDeleteAccount"
          :disabled="deletingAccount"
        >
          {{ deletingAccount ? 'Suppression…' : 'Supprimer mon compte' }}
        </button>
      </div>
    </div>

    <UploadModal v-model:open="showUpload" @uploaded="loadFiles" />
  </div>
</template>

<style scoped>
.space-page {
  min-height: 100dvh;
  display: grid;
  grid-template-columns: 15.5rem 1fr;
  background: linear-gradient(165deg, var(--ds-grad-top) 0%, var(--ds-grad-bottom) 100%);
}

.sidebar {
  padding: 1.35rem 1rem;
  display: flex;
  flex-direction: column;
  gap: 1.25rem;
  min-height: 100dvh;
  background: transparent;
}

.brand {
  font-weight: 700;
  font-size: 1.15rem;
  letter-spacing: -0.03em;
  color: var(--ds-ink);
  text-decoration: none !important;
  margin: 0;
}

.side-nav {
  display: grid;
  gap: 0.35rem;
}

.side-link {
  text-align: left;
  background: rgba(255, 255, 255, 0.35);
  color: var(--ds-ink);
  border-radius: 0.55rem;
  padding: 0.7rem 0.85rem;
  font-weight: 600;
}

.side-link.active,
.side-link:hover {
  background: rgba(255, 255, 255, 0.55);
  transform: none;
}

.danger-link {
  color: #8f1f1f;
  background: rgba(255, 255, 255, 0.28);
  font-size: 0.92rem;
}

.danger-link:hover {
  background: rgba(255, 255, 255, 0.45);
}

.legal-side {
  margin-top: auto;
  font-size: 0.85rem;
  font-weight: 600;
  color: var(--ds-ink);
  text-decoration: underline;
  text-underline-offset: 0.15em;
}

.legal-drawer {
  text-decoration: none !important;
}

.content-shell {
  min-width: 0;
  display: flex;
  flex-direction: column;
  padding: 1rem 1rem 1rem 0;
}

.topbar {
  display: none;
}

.panel {
  background: var(--ds-panel);
  border-radius: var(--ds-radius) 0 0 var(--ds-radius);
  box-shadow: var(--ds-shadow);
  padding: 1.35rem 1.35rem 1.5rem;
  min-height: calc(100dvh - 2rem);
  animation: ds-rise 0.45s var(--ds-ease) both;
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  margin-bottom: 1rem;
}

.panel-head h1 {
  margin: 0;
}

.panel-actions {
  display: flex;
  align-items: center;
  gap: 0.65rem;
}

.add-desktop {
  background: var(--ds-ink);
  color: #fff;
}

.logout-desktop {
  background: transparent;
  color: var(--ds-ink);
  border: 1.5px solid rgba(45, 41, 38, 0.25);
}

.add-mobile-inline {
  display: none;
}

.tabs {
  margin: 0 0 1rem;
}

.tag-filter {
  max-width: 16rem;
  margin-bottom: 1rem;
}

.list {
  list-style: none;
  padding: 0;
  margin: 0;
}

.list li {
  display: flex;
  justify-content: space-between;
  gap: 1rem;
  padding: 1rem 0;
  border-bottom: 1px solid var(--ds-line);
}

.name-row {
  display: flex;
  align-items: center;
  gap: 0.45rem;
}

.meta p {
  margin: 0.2rem 0 0;
  color: var(--ds-muted);
  font-size: 0.9rem;
}

.sub {
  font-size: 0.8rem !important;
}

.row-actions {
  display: flex;
  gap: 0.45rem;
  align-items: flex-start;
  flex-shrink: 0;
}

.plus {
  width: 0.9rem;
  height: 0.9rem;
}

.expired {
  color: var(--ds-danger) !important;
}

.expired-row {
  opacity: 0.78;
}

.empty {
  color: var(--ds-muted);
}

.tags {
  display: flex;
  flex-wrap: wrap;
  gap: 0.35rem;
}

.tag {
  border: 1px solid var(--ds-line);
  border-radius: 999px;
  padding: 0.1rem 0.5rem;
  font-size: 0.8rem;
  color: var(--ds-ink-soft);
  background: #fff;
}

.confirm {
  position: fixed;
  inset: auto 1rem 1rem;
  max-width: 28rem;
  margin: 0 auto;
  left: 0;
  right: 0;
  background: #fff;
  border-radius: var(--ds-radius);
  padding: 1.1rem;
  box-shadow: var(--ds-shadow);
  z-index: 60;
  display: grid;
  gap: 0.85rem;
}

.drawer,
.drawer-backdrop {
  display: none;
}

@media (max-width: 860px) {
  .space-page {
    grid-template-columns: 1fr;
  }

  .sidebar,
  .panel-actions {
    display: none;
  }

  .add-mobile-inline {
    display: inline-flex;
    background: var(--ds-ink);
    color: #fff;
    padding: 0.4rem 0.75rem;
    font-size: 0.88rem;
  }

  .content-shell {
    padding: 0;
  }

  .topbar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 0.75rem;
    height: var(--ds-header-h);
    padding: 0 0.85rem;
    background: transparent;
  }

  .profile {
    display: flex;
    align-items: center;
    gap: 0.5rem;
    min-width: 0;
  }

  .avatar {
    width: 2rem;
    height: 2rem;
    border-radius: 50%;
    background: var(--ds-ink);
    color: #fff;
    display: grid;
    place-items: center;
    font-size: 0.85rem;
    font-weight: 700;
    flex-shrink: 0;
  }

  .profile-name {
    font-weight: 600;
    font-size: 0.92rem;
    color: var(--ds-ink);
    max-width: 9rem;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .menu-btn {
    width: 2.25rem;
    height: 2.25rem;
    padding: 0;
    display: grid;
    place-items: center;
    background: transparent;
    color: var(--ds-ink);
  }

  .burger {
    width: 1.05rem;
    height: 2px;
    background: var(--ds-ink);
    display: block;
    position: relative;
    border-radius: 2px;
  }

  .burger::before,
  .burger::after {
    content: '';
    position: absolute;
    left: 0;
    width: 100%;
    height: 2px;
    background: var(--ds-ink);
    border-radius: 2px;
  }

  .burger::before {
    top: -5px;
  }

  .burger::after {
    top: 5px;
  }

  .panel {
    min-height: calc(100dvh - var(--ds-header-h));
    border-radius: 1rem 1rem 0 0;
    background: #fff;
  }

  .drawer-backdrop {
    display: block;
    position: fixed;
    inset: 0;
    background: rgba(45, 41, 38, 0.35);
    z-index: 70;
  }

  .drawer {
    display: flex;
    flex-direction: column;
    gap: 1rem;
    position: fixed;
    top: 0;
    left: 0;
    bottom: 0;
    width: min(16rem, 82vw);
    background: linear-gradient(165deg, var(--ds-grad-top) 0%, var(--ds-grad-bottom) 100%);
    padding: 1.1rem 1rem;
    z-index: 80;
    transform: translateX(-105%);
    transition: transform 0.28s var(--ds-ease);
  }

  .drawer.open {
    transform: translateX(0);
  }

  .drawer-top {
    display: flex;
    align-items: center;
    gap: 0.5rem;
  }

  .close-drawer {
    width: 2rem;
    height: 2rem;
    padding: 0;
    border-radius: 50%;
    background: rgba(255, 255, 255, 0.45);
    color: var(--ds-ink);
    font-size: 1.25rem;
  }

  .list li {
    flex-direction: column;
    align-items: stretch;
  }

  .confirm {
    inset: auto 0.75rem 0.75rem;
    left: 0.75rem;
    right: 0.75rem;
    max-width: none;
  }
}
</style>
