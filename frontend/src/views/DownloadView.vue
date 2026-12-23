<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { api } from '@/api/client'
import AppHeader from '@/components/AppHeader.vue'
import AppLegalLink from '@/components/AppLegalLink.vue'
import DsCallout from '@/components/DsCallout.vue'
import { fileTypeLabel } from '@/utils/fileType'

type DownloadInfo = {
  name: string
  sizeBytes: number
  mimeType: string
  expiresAt: string
  protected: boolean
}

type UiState = 'loading' | 'ready' | 'downloading' | 'done' | 'expired' | 'error'

const route = useRoute()
const token = computed(() => String(route.params.token ?? ''))

const info = ref<DownloadInfo | null>(null)
const password = ref('')
const error = ref<string | null>(null)
const ui = ref<UiState>('loading')

const daysLeft = computed(() => {
  if (!info.value) return null
  const ms = new Date(info.value.expiresAt).getTime() - Date.now()
  return Math.max(0, Math.ceil(ms / (1000 * 60 * 60 * 24)))
})

const title = computed(() => {
  if (ui.value === 'expired' || ui.value === 'error') return 'Télécharger un fichier'
  if (ui.value === 'done') return 'Fichier téléchargé'
  if (ui.value === 'downloading') return 'Téléchargement en cours'
  return 'Télécharger un fichier'
})

onMounted(loadInfo)

async function loadInfo() {
  error.value = null
  ui.value = 'loading'
  try {
    const { data } = await api.get<DownloadInfo>(`/download/${token.value}`)
    info.value = data
    ui.value = 'ready'
  } catch (err: unknown) {
    const message = readMessage(err, 'Lien invalide')
    error.value = message
    ui.value = /expir/i.test(message) ? 'expired' : 'error'
  }
}

async function download() {
  if (!info.value) return
  ui.value = 'downloading'
  error.value = null
  try {
    const body = info.value.protected ? { password: password.value } : {}
    const response = await api.post(`/download/${token.value}`, body, {
      responseType: 'blob',
      validateStatus: () => true,
    })
    if (response.status >= 400) {
      const message = await readBlobError(response.data, response.status)
      error.value = message
      ui.value = /expir/i.test(message) ? 'expired' : 'ready'
      return
    }
    const url = URL.createObjectURL(response.data)
    const a = document.createElement('a')
    a.href = url
    a.download = info.value.name
    a.click()
    URL.revokeObjectURL(url)
    ui.value = 'done'
  } catch (err: unknown) {
    error.value = readMessage(err, 'Téléchargement impossible')
    ui.value = 'ready'
  }
}

async function readBlobError(data: Blob, status: number): Promise<string> {
  if (status === 410) {
    return "Ce fichier n'est plus disponible en téléchargement car il a expiré"
  }
  try {
    const text = await data.text()
    const json = JSON.parse(text) as { message?: string }
    return json.message ?? 'Téléchargement impossible'
  } catch {
    return 'Téléchargement impossible'
  }
}

function formatSize(bytes: number): string {
  if (bytes < 1024) return `${bytes} o`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1).replace('.', ',')} Ko`
  return `${(bytes / (1024 * 1024)).toFixed(1).replace('.', ',')} Mo`
}

function shortName(name: string): string {
  if (name.length <= 28) return name
  return `${name.slice(0, 18)}…${name.slice(-8)}`
}

function readMessage(err: unknown, fallback: string): string {
  if (typeof err === 'object' && err !== null && 'response' in err) {
    const response = (err as { response?: { data?: Blob | { message?: string }; status?: number } })
      .response
    if (response?.status === 410) {
      return "Ce fichier n'est plus disponible en téléchargement car il a expiré"
    }
    if (response?.data && !(response.data instanceof Blob) && response.data.message) {
      return response.data.message
    }
  }
  return fallback
}
</script>

<template>
  <div class="ds-page">
    <AppHeader />
    <main class="ds-main">
      <section class="ds-card download-card">
        <h1>{{ title }}</h1>

        <p v-if="ui === 'loading'" class="ds-muted">Chargement du lien…</p>

        <DsCallout v-else-if="ui === 'error' || ui === 'expired'" tone="error">
          {{ error || "Ce fichier n'est pas disponible au téléchargement pour le moment." }}
        </DsCallout>

        <template v-else-if="info">
          <div class="file-row">
            <span class="file-ico" aria-hidden="true">📄</span>
            <div class="file-meta">
              <strong>{{ shortName(info.name) }}</strong>
              <span>Type : {{ fileTypeLabel(info.name) }} · {{ formatSize(info.sizeBytes) }}</span>
            </div>
          </div>

          <p v-if="ui === 'ready' || ui === 'downloading'" class="ds-muted expire">
            <template v-if="daysLeft === 1">Ce fichier expirera demain</template>
            <template v-else>Ce fichier expirera dans {{ daysLeft }} jours</template>
          </p>

          <label v-if="info.protected && (ui === 'ready' || ui === 'downloading')">
            Mot de passe
            <input v-model="password" type="password" required :disabled="ui === 'downloading'" />
          </label>

          <DsCallout v-if="error && ui === 'ready'" tone="error">{{ error }}</DsCallout>
          <p v-if="ui === 'done'" class="ds-ok">Téléchargement terminé.</p>

          <button
            v-if="ui === 'ready'"
            type="button"
            class="btn-peach"
            @click="download"
          >
            Télécharger
          </button>
          <button v-else-if="ui === 'downloading'" type="button" class="btn-peach" disabled>
            Téléchargement…
          </button>
          <button v-else-if="ui === 'done'" type="button" class="btn-peach is-outline" @click="download">
            Télécharger à nouveau
          </button>
        </template>
      </section>
    </main>
    <AppLegalLink />
  </div>
</template>

<style scoped>
.download-card {
  display: grid;
  gap: 0.9rem;
  text-align: center;
}

h1 {
  text-align: center;
}

.file-row {
  display: flex;
  align-items: center;
  gap: 0.65rem;
  padding: 0.7rem 0.75rem;
  border-radius: 0.55rem;
  background: var(--ds-file-row);
  text-align: left;
}

.file-meta {
  flex: 1;
  min-width: 0;
  display: grid;
  gap: 0.1rem;
}

.file-meta strong {
  font-size: 0.92rem;
}

.file-meta span,
.expire {
  font-size: 0.85rem;
}

label {
  text-align: left;
}
</style>
