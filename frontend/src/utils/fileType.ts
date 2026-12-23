// Am.Yo : type affiché avant téléchargement (US02).
// Déduit de l'extension, car l'API stocke volontairement un MIME neutre.
export function fileTypeLabel(name: string): string {
  const dot = name.lastIndexOf('.')
  if (dot < 0 || dot === name.length - 1) return 'inconnu'
  return name.slice(dot + 1).toUpperCase()
}
