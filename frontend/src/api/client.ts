import axios from 'axios'

// Am.Yo : point d'entrée unique vers le back, passe par le proxy Vite
export const api = axios.create({
  baseURL: '/api',
})

// Am.Yo : ajoute le Bearer si une session existe
api.interceptors.request.use((config) => {
  const token = sessionStorage.getItem('datashare_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  // Am.Yo : laisser le navigateur poser le boundary multipart (sinon fichier vide côté Spring)
  if (typeof FormData !== 'undefined' && config.data instanceof FormData) {
    const headers = config.headers as { delete?: (name: string) => void; [key: string]: unknown }
    if (typeof headers.delete === 'function') {
      headers.delete('Content-Type')
    } else {
      delete headers['Content-Type']
      delete headers['content-type']
    }
  }
  return config
})
