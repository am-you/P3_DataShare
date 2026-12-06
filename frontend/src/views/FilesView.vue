<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { api } from '@/api/client'
import { useAuthStore } from '@/stores/auth'
import UploadModal from '@/components/UploadModal.vue'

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
  downloadUrl: string
  tags: string[]
}

const auth = useAuthStore()
const router = useRouter()
const tab = ref<Tab>('all')
const tagFilter = ref('')
const files = ref<FileSummary[]>([])
const loading = ref(false)
const error = ref<string | null>(null)
const showUpload = ref(false)
const pendingDelete = ref<FileSummary | null>(null)
const deleting = ref(false)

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
  if (file.status === 'EXPIRED') {
    return
  }
  const token = file.downloadUrl.split('/').pop()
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
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} Ko`
  if (bytes < 1024 * 1024 * 1024) return `${(bytes / (1024 * 1024)).toFixed(1)} Mo`
  return `${(bytes / (1024 * 1024 * 1024)).toFixed(2)} Go`
}

function formatDate(value: string): string {
  return new Date(value).toLocaleString('fr-FR')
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
</script>

<template>
  <main>
    <header>
      <div class="actions">
        <button type="button" @click="showUpload = true">Ajouter des fichiers</button>
        <RouterLink to="/">Accueil</RouterLink>
        <button type="button" @click="logout">Déconnexion</button>
      </div>
    </header>

    <h1>{{ title }}</h1>

    <nav class="tabs" aria-label="Filtrer l’historique">
      <button type="button" :class="{ active: tab === 'all' }" @click="tab = 'all'">Tous</button>
      <button type="button" :class="{ active: tab === 'active' }" @click="tab = 'active'">Actifs</button>
      <button type="button" :class="{ active: tab === 'expired' }" @click="tab = 'expired'">Expiré</button>
    </nav>

    <label class="tag-filter">
      Filtrer par tag
      <input v-model="tagFilter" type="text" placeholder="ex. cours" maxlength="30" />
    </label>

    <p v-if="loading">Chargement…</p>
    <p v-if="error" class="error" role="alert">{{ error }}</p>
    <p v-if="!loading && files.length === 0">Aucun fichier dans cet onglet.</p>

    <ul v-if="files.length" class="list">
      <li v-for="file in files" :key="file.id">
        <div>
          <strong>
            <span v-if="file.protected" aria-label="Protégé par mot de passe">🔒 </span>
            {{ file.name }}
          </strong>
          <p>
            {{ formatSize(file.sizeBytes) }} · envoyé le {{ formatDate(file.createdAt) }} · expire le
            {{ formatDate(file.expiresAt) }} ·
            <span :class="file.status === 'ACTIVE' ? 'ok' : 'expired'">{{
              file.status === 'ACTIVE' ? 'lien valide' : 'expiré'
            }}</span>
          </p>
          <p v-if="file.tags?.length" class="tags">
            <span v-for="tag in file.tags" :key="tag" class="tag">{{ tag }}</span>
          </p>
          <p v-if="file.status === 'EXPIRED'" class="expired">
            Ce fichier a expiré, il n'est plus stocké chez nous
          </p>
        </div>
        <div class="row-actions">
          <button
            v-if="file.status === 'ACTIVE'"
            type="button"
            @click="openDownload(file)"
          >
            Accéder
          </button>
          <button type="button" class="danger" @click="askDelete(file)">Supprimer</button>
        </div>
      </li>
    </ul>

    <div v-if="pendingDelete" class="confirm" role="dialog" aria-modal="true">
      <p>
        Supprimer définitivement <strong>{{ pendingDelete.name }}</strong> ? Cette action est
        irréversible.
      </p>
      <div class="row-actions">
        <button type="button" @click="cancelDelete" :disabled="deleting">Annuler</button>
        <button type="button" class="danger" @click="confirmDelete" :disabled="deleting">
          {{ deleting ? 'Suppression…' : 'Confirmer' }}
        </button>
      </div>
    </div>

    <UploadModal v-model:open="showUpload" @uploaded="loadFiles" />
  </main>
</template>

<style scoped>
header {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 1.5rem;
}
.actions {
  display: flex;
  gap: 0.75rem;
  align-items: center;
}
.tabs {
  display: flex;
  gap: 0.5rem;
  margin: 1rem 0 1.5rem;
}
.tabs button.active {
  font-weight: 700;
  text-decoration: underline;
}
.list {
  list-style: none;
  padding: 0;
  margin: 0;
  display: grid;
  gap: 1rem;
}
.list li {
  display: flex;
  justify-content: space-between;
  gap: 1rem;
  border-bottom: 1px solid #ddd;
  padding-bottom: 1rem;
}
.row-actions {
  display: flex;
  gap: 0.5rem;
  align-items: flex-start;
}
.error,
.expired {
  color: #b00020;
}
.ok {
  color: #0a7a2f;
}
.danger {
  color: #b00020;
}
.confirm {
  position: fixed;
  inset: auto 1rem 1rem;
  max-width: 28rem;
  margin: 0 auto;
  left: 0;
  right: 0;
  background: #fff;
  border: 1px solid #ccc;
  padding: 1rem;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.12);
}
.tag-filter {
  display: grid;
  gap: 0.25rem;
  max-width: 16rem;
  margin-bottom: 1rem;
}
.tags {
  display: flex;
  flex-wrap: wrap;
  gap: 0.35rem;
}
.tag {
  border: 1px solid #ccc;
  border-radius: 999px;
  padding: 0.1rem 0.5rem;
  font-size: 0.8rem;
}

@media (max-width: 640px) {
  header {
    justify-content: stretch;
  }
  .actions {
    flex-direction: column;
    align-items: stretch;
    width: 100%;
  }
  .actions a,
  .actions button {
    text-align: center;
    padding: 0.55rem 0.75rem;
  }
  .tabs {
    flex-wrap: wrap;
  }
  .tabs button {
    flex: 1 1 auto;
    min-width: 30%;
  }
  .tag-filter {
    max-width: none;
  }
  .list li {
    flex-direction: column;
    align-items: stretch;
  }
  .row-actions {
    flex-wrap: wrap;
  }
  .row-actions button {
    flex: 1 1 auto;
  }
  .confirm {
    inset: auto 0.75rem 0.75rem;
    left: 0.75rem;
    right: 0.75rem;
    max-width: none;
  }
}
</style>
