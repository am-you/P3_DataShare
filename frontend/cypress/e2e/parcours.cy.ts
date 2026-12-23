describe('DataShare — parcours métier', () => {
  it('inscrit un compte et ouvre Mon espace', () => {
    const email = `e2e_${Date.now()}@example.com`
    const password = 'password1'

    cy.visit('/register')
    cy.contains('h1', 'Créer un compte')
    cy.get('input[type="email"]').type(email)
    cy.get('input[autocomplete="new-password"]').eq(0).type(password)
    cy.get('input[autocomplete="new-password"]').eq(1).type(password)
    cy.contains('button', 'Créer mon compte').click()

    cy.url().should('match', /\/$|\/\?/)
    cy.contains('a', 'Mon espace').should('be.visible')
    cy.contains('a', 'Mon espace').click()
    cy.url().should('include', '/files')
    // Am.Yo : US06, seuls les fichiers non expirés sont affichés par défaut
    cy.contains('h1', 'Fichiers actifs')
  })

  it('refuse une connexion avec un mauvais mot de passe', () => {
    cy.visit('/login')
    cy.get('input[type="email"]').type('nobody@example.com')
    cy.get('input[type="password"]').type('wrongpass')
    cy.contains('button', 'Connexion').click()
    cy.contains(/incorrect|impossible|erreur/i, { timeout: 8000 })
  })

  it('upload anonyme puis téléchargement protégé par mot de passe', () => {
    const filePassword = 'secret12'

    cy.intercept('POST', '/api/files').as('upload')

    cy.visit('/')
    cy.contains('button', /Partager un fichier|Ajouter un fichier/).click()
    cy.contains('Ajouter un fichier')

    cy.get('input[type="file"]').selectFile('cypress/fixtures/sample.txt', { force: true })
    cy.get('input[type="password"]').type(filePassword)
    cy.contains('button', 'Téléverser').click()

    cy.wait('@upload').its('response.statusCode').should('eq', 201)
    cy.contains(/Fichier\(s\) prêt|Copier le lien/i)

    cy.get('@upload').then((interception) => {
      const body = interception.response?.body as { downloadUrl?: string }
      expect(body.downloadUrl).to.be.a('string')
      const token = String(body.downloadUrl).split('/').pop()
      expect(token).to.have.length.greaterThan(10)

      cy.visit(`/d/${token}`)
      cy.contains('h1', /Télécharger/)
      cy.contains('Type : TXT')
      cy.get('input[type="password"]').type(filePassword)
      cy.contains('button', 'Télécharger').click()
      cy.contains(/terminé|Télécharger à nouveau|Téléchargement/i, { timeout: 10000 })
    })
  })

  it('refuse un upload avec extension dangereuse', () => {
    cy.visit('/')
    cy.contains('button', /Partager un fichier|Ajouter un fichier/).click()
    cy.get('input[type="file"]').selectFile(
      {
        contents: Cypress.Buffer.from('MZ fake exe'),
        fileName: 'malware.exe',
        mimeType: 'application/octet-stream',
      },
      { force: true },
    )
    cy.contains('button', 'Téléverser').click()
    cy.contains(/non autoris|extension|interdit/i, { timeout: 8000 })
  })
})
