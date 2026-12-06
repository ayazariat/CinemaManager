# CinemaManager

Application de gestion d'un cinéma, développée avec Java 17, Spring Boot 3.5, Spring Data JPA, PostgreSQL et Angular 21.

Le Sprint 1 fournit le catalogue des films, les salles, les sièges et la programmation Factory des séances. Le Sprint 2 ajoute les catégories client, la tarification Strategy/Decorator, les réservations temporaires, le paiement simulé, l'annulation/remboursement State et le journal des événements Observer.

## Prérequis

- JDK 17 ou supérieur et Maven 3.6.3 ou supérieur.
- Docker Desktop pour PostgreSQL local et les tests PostgreSQL Testcontainers.
- Node.js 22.12+ et npm 10+ pour Angular.

## Démarrage local

À la racine du dépôt, initialiser `.env` depuis `.env.example` et fournir un mot de passe PostgreSQL local, puis démarrer la base :

```powershell
Copy-Item .env.example .env
# Modifier .env et définir POSTGRES_PASSWORD avec une valeur locale non vide.
docker compose up -d postgres
```

Dans le terminal backend, démarrer Spring avec le profil de développement :

```powershell
Remove-Item Env:DB_URL, Env:DB_USERNAME, Env:DB_PASSWORD -ErrorAction SilentlyContinue
$env:SPRING_PROFILES_ACTIVE = "dev"
mvn spring-boot:run
```

L'API écoute sur `http://localhost:8082`. PostgreSQL est publié sur le port hôte 5433 pour éviter un conflit avec une instance Windows sur 5432. Le profil `dev` met le schéma à jour sans suppression (`ddl-auto=update`); sans ce profil, le schéma est validé (`ddl-auto=validate`). Les données restent dans le volume Docker.

Dans un second terminal :

```powershell
cd frontend
npm.cmd install
npm.cmd start
```

Angular écoute sur `http://localhost:4200` et appelle `http://localhost:8082/api`.

## Authentification et rôles

Les pages et l'API nécessitent une connexion. Depuis l'écran d'accès, un visiteur peut créer un compte **Client**; l'inscription publique ne permet jamais de choisir le rôle Administrateur. Le compte **Administrateur** initial est créé au démarrage depuis `CINEMA_ADMIN_EMAIL` et `CINEMA_ADMIN_PASSWORD` dans `.env` (mot de passe d'au moins 12 caractères). Les administrateurs gèrent films, salles et séances; les clients accèdent au parcours de réservation. Chaque compte client ne peut consulter et modifier que ses propres réservations.

Avant le premier démarrage, configurez aussi `CINEMA_JWT_SECRET` dans `.env` avec une valeur aléatoire privée d'au moins 32 caractères. Les mots de passe sont stockés avec BCrypt; l'API remet un jeton Bearer JWT expirant après huit heures. La déconnexion efface le jeton du navigateur.
## Parcours Sprint 2

1. Créer un film avec sa date de sortie, une salle et une séance. La séance doit avoir lieu le jour de sortie ou après.
2. Ouvrir **Reservations**, choisir la séance et les sièges, puis renseigner le nom, l'adresse email, l'âge et le justificatif étudiant éventuel.
3. Demander le devis. Le backend attribue la catégorie et calcule le prix de base, les suppléments 3D/VIP/weekend et le total en DT.
4. Bloquer les sièges pendant cinq minutes, payer la réservation, puis consulter son statut et son historique.
5. Annuler une réservation confirmée au moins une heure avant la séance. Le paiement simulé est remboursé; si le remboursement échoue, il peut être relancé depuis la page.

Pour cette installation locale, le compte administrateur est `admin@cinema.local`; son mot de passe généré est conservé dans `.env` (fichier ignoré par Git). Vous pouvez remplacer ces identifiants dans `.env` avant le premier démarrage.

## Routes principales

| Méthode | Route | Usage |
|---|---|---|
| GET | `/api/movies`, `/api/rooms`, `/api/sessions` | Catalogue et planning |
| POST | `/api/sessions` | Programmer une séance (409 si date antérieure à la sortie) |
| GET | `/api/tarifs` | Grille tarifaire configurée |
| POST | `/api/tarifs/estimation` | Estimer un total à partir des sièges et du profil |
| POST | `/api/auth/register` | Inscrire un compte client |
| POST | `/api/auth/login` | Se connecter (client ou administrateur) |
| GET | `/api/auth/me` | Consulter son profil connecté |
| POST / GET | `/api/reservations`, `/api/reservations/{id}` | Créer et consulter une réservation |
| GET | `/api/sessions/{id}/sieges/disponibles` | Consulter la disponibilité des sièges |
| GET | `/api/sessions/{id}/reservations` | Lister les réservations de séance |
| POST / GET | `/api/reservations/{id}/paiement` | Payer et consulter le paiement simulé |
| POST | `/api/reservations/{id}/annulation` | Annuler et déclencher le remboursement |
| POST | `/api/reservations/{id}/remboursement` | Réessayer un remboursement |
| GET | `/api/reservations/{id}/historique` | Consulter les transitions persistées |

Les controllers renvoient des DTO. Les erreurs métier utilisent 400 (requête invalide), 404 (ressource absente) et 409 (siège occupé, expiration ou transition refusée).

## Tests et qualité

À la racine :

```powershell
mvn clean test
mvn clean verify
```

Le profil de test utilise H2 pour les tests usuels. Les tests PostgreSQL s'exécutent via Testcontainers lorsque Docker est disponible. La vérification JaCoCo contrôle aussi Strategy/Decorator. Pour le frontend :

```powershell
cd frontend
npm.cmd run build
```

Le dossier [CONCEPTION_SPRINT_1.md](CONCEPTION_SPRINT_1.md) décrit le Sprint 1 et [CONCEPTION_SPRINT_2.md](CONCEPTION_SPRINT_2.md) le périmètre, l'architecture et la revue du Sprint 2.

Le menu console historique reste accessible séparément avec `mvn compile exec:java`.
