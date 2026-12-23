<script setup lang="ts">
import { ref, watch } from 'vue'
import { api } from '@/api/client'
import { useAuthStore } from '@/stores/auth'
import TeleverserButton from '@/components/TeleverserButton.vue'
import DsCallout from '@/components/DsCallout.vue'
import { useDialogFocus } from '@/composables/useDialogFocus'

const open = defineModel<boolean>('open', { required: true })
const dialog = ref<HTMLElement | null>(null)
useDialogFocus(dialog, () => open.value, close)

const emit = defineEmits<{
  uploaded: [downloadUrl: string]
}>()

const FORBIDDEN_EXTENSIONS = [
  'exe', 'com', 'bat', 'cmd', 'cpl', 'scr', 'msi', 'msp', 'dll', 'sys',
  'js', 'jse', 'vbs', 'vbe', 'ws', 'wsf', 'wsh', 'ps1', 'psm1',
  'sh', 'bash', 'zsh', 'csh',
  'jar', 'war', 'ear',
  'php', 'phtml', 'asp', 'aspx', 'jsp', 'cgi',
  'apk', 'deb', 'rpm', 'pkg', 'dmg', 'iso',
  'hta', 'inf', 'reg', 'lnk',
] as const

const auth = useAuthStore()
const file = ref<File | null>(null)
const fileInput = ref<HTMLInputElement | null>(null)
const password = ref('')
const expirationDays = ref(7)
const tagsInput = ref('')
const error = ref<string | null>(null)
const loading = ref(false)
const downloadUrl = ref<string | null>(null)
const copied = ref(false)

watch(open, (isOpen) => {
  if (!isOpen) return
  file.value = null
  password.value = ''
  expirationDays.value = 7
  tagsInput.value = ''
  error.value = null
  downloadUrl.value = null
  copied.value = false
  loading.value = false
})

function onFileChange(event: Event) {
  const input = event.target as HTMLInputElement
  file.value = input.files?.[0] ?? null
  error.value = null
  downloadUrl.value = null
  copied.value = false
}

function pickFile() {
  fileInput.value?.click()
}

function parseTags(raw: string): string[] {
  return raw
    .split(',')
    .map((t) => t.trim())
    .filter(Boolean)
}

/** Am.Yo : lit les premiers octets — refuse tout fichier qui commence par #! */
async function looksLikeScript(f: File): Promise<boolean> {
  const buf = await f.slice(0, 64).arrayBuffer()
  const bytes = new Uint8Array(buf)
  let i = 0
  // BOM UTF-8
  if (bytes.length >= 3 && bytes[0] === 0xef && bytes[1] === 0xbb && bytes[2] === 0xbf) {
    i = 3
  }
  while (i < bytes.length && (bytes[i] === 0x20 || bytes[i] === 0x09 || bytes[i] === 0x0d || bytes[i] === 0x0a)) {
    i++
  }
  return i + 1 < bytes.length && bytes[i] === 0x23 && bytes[i + 1] === 0x21
}

async function submit() {
  error.value = null
  downloadUrl.value = null
  copied.value = false
  if (!file.value) {
    error.value = 'Choisissez un fichier avant de téléverser.'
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
  const segments = file.value.name.toLowerCase().split('.')
  if (segments.length >= 2) {
    for (let i = 1; i < segments.length; i++) {
      const seg = segments[i]?.trim()
      if (seg && (FORBIDDEN_EXTENSIONS as readonly string[]).includes(seg)) {
        error.value = 'Extension non autorisée.'
        return
      }
    }
  }
  // Am.Yo : même renommé en .txt, un shebang #! est un script
  if (await looksLikeScript(file.value)) {
    error.value = 'Contenu refusé : script exécutable détecté.'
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
    error.value = 'Tag en double : retirez les doublons avant d’envoyer.'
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
  if (!downloadUrl.value) return
  await navigator.clipboard.writeText(downloadUrl.value)
  copied.value = true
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

function readMessage(err: unknown): string {
  if (typeof err === 'object' && err !== null && 'response' in err) {
    const response = (err as { response?: { data?: { message?: string }; status?: number } }).response
    if (response?.status === 413) {
      return 'La taille des fichiers est limitée à 1 Go'
    }
    if (response?.status === 415) {
      return (
        response.data?.message ??
        'Extension ou contenu non autorisé.'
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
    <section
      ref="dialog"
      class="modal"
      role="dialog"
      aria-modal="true"
      aria-labelledby="upload-title"
      tabindex="-1"
    >
      <h2 id="upload-title">{{ downloadUrl ? 'Fichier(s) prêt(s)' : 'Ajouter un fichier' }}</h2>

      <!-- Am.Yo : le bouton visible ouvre ce champ, il ne doit pas être atteint au clavier -->
      <input
        ref="fileInput"
        class="sr-only"
        type="file"
        tabindex="-1"
        aria-hidden="true"
        @change="onFileChange"
      />

      <template v-if="!downloadUrl">
        <div v-if="file" class="file-row">
          <span class="file-ico" aria-hidden="true">📄</span>
          <div class="file-meta">
            <strong>{{ shortName(file.name) }}</strong>
            <span>{{ formatSize(file.size) }}</span>
          </div>
          <button type="button" class="changer" @click="pickFile">Changer</button>
        </div>
        <button v-else type="button" class="pick-empty" @click="pickFile">
          Choisir un fichier
        </button>

        <DsCallout v-if="!auth.isAuthenticated" tone="info">
          Les tags sont réservés aux utilisateurs connectés.
        </DsCallout>

        <DsCallout v-if="error" tone="error">{{ error }}</DsCallout>

        <label>
          Mot de passe
          <input v-model="password" type="password" minlength="6" placeholder="Optionnel" />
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
          Tags
          <input
            v-model="tagsInput"
            type="text"
            placeholder="Optionnel — séparés par des virgules"
            maxlength="200"
          />
        </label>

        <p class="hint">
          Contrôle extension + contenu (backend). Ex. refusés : .exe, .bat, .sh, .js, .jar, .php…
          Double extension refusée. Max 1&nbsp;Go.
        </p>

        <TeleverserButton :disabled="loading" :label="loading ? 'Envoi…' : 'Téléverser'" @click="submit" />
      </template>

      <template v-else>
        <p class="success-copy">
          Félicitations, votre fichier sera conservé chez nous pendant la durée choisie !
        </p>
        <p class="link-box">{{ downloadUrl }}</p>
        <button type="button" class="btn-peach" @click="copyLink">
          {{ copied ? 'Copié !' : 'Copier le lien' }}
        </button>
      </template>
    </section>
  </div>
</template>

<style scoped>
.backdrop {
  position: fixed;
  inset: 0;
  background: rgba(45, 41, 38, 0.18);
  display: grid;
  place-items: center;
  padding: 1rem;
  z-index: 50;
  animation: ds-fade 0.25s var(--ds-ease) both;
}

.modal {
  background: var(--ds-card);
  width: min(24rem, 100%);
  padding: 1.5rem 1.35rem 1.45rem;
  border-radius: var(--ds-radius);
  box-shadow: var(--ds-shadow);
  display: grid;
  gap: 0.9rem;
  animation: ds-rise 0.35s var(--ds-ease) both;
}

.modal:focus {
  outline: none;
}

h2 {
  text-align: center;
  margin: 0 0 0.25rem;
}

.file-row {
  display: flex;
  align-items: center;
  gap: 0.65rem;
  padding: 0.65rem 0.7rem;
  border-radius: 0.55rem;
  background: var(--ds-file-row);
}

.file-ico {
  font-size: 1.15rem;
}

.file-meta {
  flex: 1;
  min-width: 0;
  display: grid;
  gap: 0.1rem;
}

.file-meta strong {
  font-size: 0.9rem;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.file-meta span {
  font-size: 0.8rem;
  color: var(--ds-muted);
}

.changer {
  background: transparent;
  color: var(--ds-orange);
  border: 1.5px solid var(--ds-orange);
  padding: 0.35rem 0.7rem;
  font-size: 0.85rem;
  border-radius: 0.4rem;
}

.changer:hover {
  transform: none;
  background: rgba(232, 122, 85, 0.08);
}

.pick-empty {
  background: #f7f4f1;
  color: var(--ds-ink);
  border: 1.5px dashed var(--ds-line);
  padding: 1rem;
  border-radius: 0.55rem;
}

.hint {
  margin: 0;
  font-size: 0.78rem;
  color: var(--ds-muted);
}

.success-copy {
  margin: 0;
  text-align: center;
}

.link-box {
  margin: 0;
  word-break: break-all;
  font-size: 0.88rem;
  background: var(--ds-link-box);
  border-radius: var(--ds-radius-sm);
  padding: 0.85rem 0.9rem;
  color: var(--ds-ink);
}

@media (max-width: 640px) {
  .backdrop {
    padding: 0;
    align-items: end;
  }

  .modal {
    width: 100%;
    max-height: min(92dvh, 100%);
    overflow: auto;
    border-radius: 1rem 1rem 0 0;
  }
}
</style>
