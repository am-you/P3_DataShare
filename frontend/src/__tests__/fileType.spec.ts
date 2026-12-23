import { describe, it, expect } from 'vitest'
import { fileTypeLabel } from '../utils/fileType'

describe('fileTypeLabel', () => {
  it("affiche l'extension en majuscules", () => {
    expect(fileTypeLabel('rapport.pdf')).toBe('PDF')
    expect(fileTypeLabel('archive.tar.gz')).toBe('GZ')
  })

  it("reste lisible sans extension", () => {
    expect(fileTypeLabel('README')).toBe('inconnu')
    expect(fileTypeLabel('note.')).toBe('inconnu')
  })
})
