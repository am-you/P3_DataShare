describe('DataShare MVP — parcours critiques', () => {
  it('affiche l’accueil et le CTA upload anonyme', () => {
    cy.visit('/')
    cy.contains('h1', 'Vous voulez partager un fichier ?')
    cy.contains('button', /Partager un fichier|Ajouter un fichier/).click()
    cy.contains('Ajouter un fichier')
    cy.contains(/sans compte|anonyme|Extensions interdites|tags sont réservés/i)
    // Am.Yo : Échap ferme la fenêtre, le focus revient sur le bouton
    cy.get('[role="dialog"]').should('have.focus').type('{esc}')
    cy.get('[role="dialog"]').should('not.exist')
    cy.focused().should('contain.text', 'Partager un fichier')
  })

  it('ouvre les pages inscription et connexion', () => {
    cy.visit('/')
    cy.contains('a', 'Se connecter').click()
    cy.url().should('include', '/login')
    cy.contains('a', 'Créer un compte').click()
    cy.url().should('include', '/register')
    cy.contains('a', /déjà un compte/i).click()
    cy.url().should('include', '/login')
  })

  it('affiche une erreur pour un lien de téléchargement invalide', () => {
    cy.visit('/d/xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx')
    cy.contains(/introuvable|expiré|erreur|invalide|Gone|404|410|disponible/i, { timeout: 10000 })
  })
})
