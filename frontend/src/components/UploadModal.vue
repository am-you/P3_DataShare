<script setup lang="ts">
import { ref } from 'vue'
import { api } from '@/api/client'
import { useAuthStore } from '@/stores/auth'

const open = defineModel<boolean>('open', { required: true })

const emit = defineEmits<{
  uploaded: [downloadUrl: string]
}>()

const FORBIDDEN_EXTENSIONS = ['exe', 'bat', 'cmd', 'sh', 'msi', 'js', 'vbs', 'ps1', 'jar'] as const

const auth = useAuthStore()
const file = ref<File | null>(null)
const password = ref('')
const expirationDays = ref(7)
const tagsInput = ref('')
const error = ref<string | null>(null)
const loading = ref(false)
const downloadUrl = ref<string | null>(null)

function onFileChange(event: Event) {
  const input = event.target as HTMLInputElement
  file.value = input.files?.[0] ?? null
  error.value = null
  downloadUrl.value = null
}

function parseTags(raw: string): string[] {
  return raw
    .split(',')
    .map((t) => t.trim())
    .filter(Boolean)
}

async function submit() {
  error.value = null
  downloadUrl.value = null
  if (!file.value) {
    error.value = 'Choisis un fichier avant de téléverser.'
    return
  }
  if (file.value.size === 0) {
    error.value =
      "Le fichier que vous essayez d'envoyer est vide (0 octet). Choisissez un autre fichier."
    return
  }
  if (file.value.size > 1024 * 1024 * 1024) {
    error.value = 'La taille des fichiers est limitée à 1 Go'
    return
  }
  const ext = file.value.name.includes('.')
    ? file.value.name.slice(file.value.name.lastIndexOf('.') + 1).toLowerCase()
    : ''
  if (ext && (FORBIDDEN_EXTENSIONS as readonly string[]).includes(ext)) {
    error.value =
      `Extension non autorisée : .${ext}. Extensions interdites : ` +
      FORBIDDEN_EXTENSIONS.map((e) => `.${e}`).join(', ') +
      '.'
    return
  }

  const tags = auth.isAuthenticated ? parseTags(tagsInput.value) : []
  for (const tag of tags) {
    if (tag.length > 30) {
      error.value = 'Chaque tag doit faire au plus 30 caractères.'
      return
    }
  }
  if (new Set(tags).size !== tags.length) {
    error.value = 'Tag en double : retire les doublons avant d’envoyer.'
    return
  }

  const form = new FormData()
  form.append('file', file.value)
  form.append('expirationDays', String(expirationDays.value))
  if (password.value.trim()) {
    form.append('password', password.value.trim())
  }
  for (const tag of tags) {
    form.append('tags', tag)
  }

  loading.value = true
  try {
    // Am.Yo : ne pas forcer Content-Type — le navigateur ajoute le boundary
    const { data } = await api.post<{ downloadUrl: string }>('/files', form)
    downloadUrl.value = data.downloadUrl
    emit('uploaded', data.downloadUrl)
  } catch (err: unknown) {
    error.value = readMessage(err)
  } finally {
    loading.value = false
  }
}

function close() {
  open.value = false
}

async function copyLink() {
  if (downloadUrl.value) {
    await navigator.clipboard.writeText(downloadUrl.value)
  }
}

function formatSize(bytes: number): string {
  if (bytes < 1024) return `${bytes} o`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} Ko`
  return `${(bytes / (1024 * 1024)).toFixed(1)} Mo`
}

function readMessage(err: unknown): string {
  if (typeof err === 'object' && err !== null && 'response' in err) {
    const response = (err as { response?: { data?: { message?: string }; status?: number } }).response
    if (response?.status === 413) {
      return 'La taille des fichiers est limitée à 1 Go'
    }
    if (response?.status === 415) {
      return (
        response.data?.message ??
        'Extension non autorisée. Extensions interdites : .exe, .bat, .cmd, .sh, .msi, .js, .vbs, .ps1, .jar'
      )
    }
    if (response?.data?.message) {
      return response.data.message
    }
  }
  return "Échec de l'envoi"
}
</script>

<template>
  <div v-if="open" class="backdrop" @click.self="close">
    <section class="modal" role="dialog" aria-modal="true" aria-labelledby="upload-title">
      <h2 id="upload-title">Ajouter un fichier</h2>
      <p v-if="!auth.isAuthenticated" class="hint">
        Mode anonyme : tu obtiens un lien, sans historique ni tags. Connecte-toi pour gérer tes
        fichiers.
      </p>

      <template v-if="!downloadUrl">
        <label>
          Fichier
          <input type="file" @change="onFileChange" />
        </label>
        <p v-if="file">{{ file.name }} ({{ formatSize(file.size) }})</p>
        <p class="hint">
          Extensions interdites : .exe, .bat, .cmd, .sh, .msi, .js, .vbs, .ps1, .jar — taille max. 1&nbsp;Go
        </p>

        <label>
          Mot de passe (optionnel)
          <input v-model="password" type="password" minlength="6" />
        </label>

        <label>
          Expiration
          <select v-model.number="expirationDays">
            <option :value="1">Une journée</option>
            <option :value="2">2 jours</option>
            <option :value="3">3 jours</option>
            <option :value="7">Une semaine</option>
          </select>
        </label>

        <label v-if="auth.isAuthenticated">
          Tags (optionnel, séparés par des virgules, max 30 car.)
          <input
            v-model="tagsInput"
            type="text"
            placeholder="cours, devoir, pdf"
            maxlength="200"
          />
        </label>

        <p v-if="error" class="error">{{ error }}</p>
        <button type="button" :disabled="loading" @click="submit">Téléverser</button>
      </template>

      <template v-else>
        <p>Félicitations, ton fichier sera conservé chez nous pendant la durée choisie !</p>
        <p class="link">{{ downloadUrl }}</p>
        <button type="button" @click="copyLink">Copier le lien</button>
        <button type="button" @click="close">Fermer</button>
      </template>
    </section>
  </div>
</template>

<style scoped>
.backdrop {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.4);
  display: grid;
  place-items: center;
  padding: 1rem;
}
.modal {
  background: #fff;
  width: min(28rem, 100%);
  padding: 1.25rem;
  display: grid;
  gap: 0.75rem;
}
label {
  display: grid;
  gap: 0.25rem;
}
.error {
  color: #b00020;
}
.hint {
  font-size: 0.85rem;
  color: #555;
  margin: 0;
}
.link {
  word-break: break-all;
  font-size: 0.9rem;
}

@media (max-width: 640px) {
  .backdrop {
    padding: 0.5rem;
    align-items: end;
  }
  .modal {
    width: 100%;
    max-height: min(92dvh, 100%);
    overflow: auto;
    border-radius: 0.75rem 0.75rem 0 0;
    padding: 1rem;
  }
  .modal button {
    width: 100%;
  }
}
</style>
