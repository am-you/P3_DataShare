# SECURITY.md — DataShare

## Périmètre

Scan npm front + choix de sécurité de l’app.

## Scan npm

```bash
cd frontend
npm audit --omit=dev
npm audit
```

### Résultat (`docs/npm-audit.txt`) — 2026-12-23

- Full tree : **0** vulnérabilité  
- Runtime (`--omit=dev`) : **0** vulnérabilité  
- Cleanup : `@vue/test-utils` ^2.6 + overrides `glob` / `minimatch`  

## Décisions de sécurité

| Sujet | Choix | Pourquoi |
|-------|--------|----------|
| Mots de passe comptes / fichiers | BCrypt | Pas de clair en base |
| Session API | JWT (secret dans `.env`) | API sans session serveur |
| JWT côté navigateur | `sessionStorage` | Effacé à la fermeture de l’onglet |
| Upload | Max 1 Go | Limite métier |
| Extensions | Liste élargie + double extension refusée | Ex. `.exe`, `.sh`, `photo.jpg.exe` |
| Contenu fichier | Magic bytes + shebang (`FileContentGuard`) | Refuse MZ/ELF/Mach-O et tout script `#!` même renommé en `.txt` |
| Type MIME | Toujours `application/octet-stream` | Le type annoncé par le navigateur n’est pas enregistré ni renvoyé |
| Stockage | Nom aléatoire (`storage_key`) | Moins de path traversal |
| Suppression d’autrui | HTTP 404 | Ne pas confirmer l’existence |
| Mot de passe download | Corps POST | Pas dans l’URL / logs |
| Compte | `GET` et `DELETE /api/account` | Export JSON, puis efface fichiers + user |
| Après expiration | Fichier effacé du disque à 03:00 | Envoi anonyme : tout est supprimé. Compte : nom, taille et dates restent dans l’historique, effaçables par l’utilisateur |
| Police | Servie par l’application (`@fontsource/outfit`) | Aucun appel aux serveurs de Google |
| Infos utilisateur | Page `/donnees` | Pourquoi on traite les données, durée, export, suppression |
| Secrets | `.env` gitignored | `.env.example` seulement |

## Ce qui n’est pas fait (limites)

- Pas d’**antivirus** sur les fichiers (piste d’amélioration)  
- Pas de CSP / rate limit  
- Pas de confirmation email / OAuth  
- **Trivy** non exécuté : l’API tourne sur la machine, seule Postgres est en Docker. Il n’y a pas d’image applicative à scanner. Les dépendances front sont couvertes par `npm audit` (0).  

## Pistes

1. Ajouter un **scan antivirus** à l’upload (ClamAV ou service cloud)  
2. Rate limit + CSP en prod  
3. Restreindre Actuator / Postgres hors machine de démo  

## Actions courantes

1. Relancer `npm audit` après une montée de deps  
2. Vérifier que `.env` n’est pas dans git  
3. JWT_SECRET long et aléatoire  
