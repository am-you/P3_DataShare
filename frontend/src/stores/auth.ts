import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { api } from '@/api/client'

const TOKEN_KEY = 'datashare_token'
const EMAIL_KEY = 'datashare_email'

// Am.Yo : store de session, jeton dans sessionStorage
export const useAuthStore = defineStore('auth', () => {
  const token = ref<string | null>(sessionStorage.getItem(TOKEN_KEY))
  const email = ref<string | null>(sessionStorage.getItem(EMAIL_KEY))
  const error = ref<string | null>(null)
  const loading = ref(false)

  const isAuthenticated = computed(() => !!token.value)

  const displayName = computed(() => {
    if (!email.value) return 'Mon espace'
    const local = email.value.split('@')[0] ?? email.value
    return local
  })

  function setSession(nextToken: string | null, nextEmail: string | null = null) {
    token.value = nextToken
    if (nextToken) {
      sessionStorage.setItem(TOKEN_KEY, nextToken)
    } else {
      sessionStorage.removeItem(TOKEN_KEY)
    }
    email.value = nextEmail
    if (nextEmail) {
      sessionStorage.setItem(EMAIL_KEY, nextEmail)
    } else {
      sessionStorage.removeItem(EMAIL_KEY)
    }
  }

  async function register(emailValue: string, password: string) {
    loading.value = true
    error.value = null
    try {
      await api.post('/auth/register', { email: emailValue, password })
    } catch (err: unknown) {
      error.value = readApiMessage(err, "Impossible de créer le compte")
      throw err
    } finally {
      loading.value = false
    }
  }

  async function login(emailValue: string, password: string) {
    loading.value = true
    error.value = null
    try {
      const { data } = await api.post<{ token: string; expiresIn: number; email: string }>(
        '/auth/login',
        {
          email: emailValue,
          password,
        },
      )
      setSession(data.token, data.email)
    } catch (err: unknown) {
      error.value = readApiMessage(err, 'Email ou mot de passe incorrect')
      throw err
    } finally {
      loading.value = false
    }
  }

  function logout() {
    setSession(null, null)
  }

  async function deleteAccount() {
    loading.value = true
    error.value = null
    try {
      await api.delete('/account')
      setSession(null, null)
    } catch (err: unknown) {
      error.value = readApiMessage(err, 'Impossible de supprimer le compte')
      throw err
    } finally {
      loading.value = false
    }
  }

  return {
    token,
    email,
    displayName,
    error,
    loading,
    isAuthenticated,
    register,
    login,
    logout,
    deleteAccount,
  }
})

function readApiMessage(err: unknown, fallback: string): string {
  if (typeof err === 'object' && err !== null && 'response' in err) {
    const response = (err as { response?: { data?: { message?: string } } }).response
    if (response?.data?.message) {
      return response.data.message
    }
  }
  return fallback
}
