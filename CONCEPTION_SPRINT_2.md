# CinemaManager — Conception et livraison du Sprint 2

## Objectif

Le Sprint 2 complète le CRUD du Sprint 1 avec les US-04 (catégorie client), US-05 (tarification), US-07 (paiement simulé), US-08 (annulation et remboursement) et US-09 (historique des transitions). L'application reste une API Spring Boot/JPA adossée à PostgreSQL, avec le frontend Angular existant.

Les règles sont calculées côté serveur. Les montants sont des `BigDecimal` en DT. Le tarif par siège est la somme du tarif de catégorie et des suppléments 3D, VIP et weekend. Le weekend est déterminé selon la date de la séance. Une séance ne peut pas précéder la date de sortie du film; elle peut commencer le jour de sortie.

## Authentification

`UserAccount` est persisté dans `user_accounts`, avec mot de passe hashé BCrypt et rôle `CLIENT` ou `ADMIN`. L'inscription publique ne crée que des clients. `AdminAccountInitializer` crée le compte administrateur initial depuis `CINEMA_ADMIN_EMAIL` et `CINEMA_ADMIN_PASSWORD`; la configuration du secret de signature `CINEMA_JWT_SECRET` (32 caractères aléatoires minimum) est obligatoire au démarrage de l'application. Les JWT Bearer expirent après huit heures. Les pages Angular et les routes REST sont protégées; les mutations du catalogue sont réservées à l'administrateur, et chaque client est limité à ses propres réservations.
## Patterns livrés

| Pattern | Implémentation | Responsabilité |
|---|---|---|
| Strategy | `pattern.strategy.TarifStrategy`, quatre stratégies de catégorie et `TarifStrategyResolver` | Sélectionner le tarif de base sans condition de catégorie dans les services métier. |
| Decorator | `pattern.decorator.TarifDecorateur`, `Surcharge3D`, `SurchargeVIP`, `SurchargeWeekend` | Composer les suppléments sans créer une classe par combinaison. |
| State | `pattern.state.ReservationState` et états attente, confirmée, annulée, remboursée et expirée | Valider le cycle de vie et la limite d'annulation à une heure de la séance. |
| Observer | `pattern.observer.ReservationNotifier`, `JournalEvenements`, `TableauAffichage`, `GestionnaireSieges` | Persister chaque transition, publier l'événement et libérer les sièges selon l'état obtenu. |

Les tarifs sont chargés depuis `src/main/resources/tarifs.json` et validés par `GrilleTarifaire`. Ajouter une règle d'encaissement réelle est isolé derrière `PaiementProcessor`; le Sprint 2 utilise `PaiementSimule`.

## Persistance et concurrence

Les entités `UserAccount`, `Client`, `Reservation`, `Paiement` et `ReservationHistorique` sont persistées en PostgreSQL. Les nouvelles colonnes de réservation sont tolérantes aux lignes historiques; le profil `dev` conserve `ddl-auto=update`. Aucun nettoyage de base ni suppression de table n'est requis.

La création d'une réservation verrouille la ligne de séance en transaction, vérifie les sièges encore disponibles et crée un état `EN_ATTENTE` avec expiration à cinq minutes. Le verrou est commun à tous les processus connectés à PostgreSQL. Un ordonnanceur expire les réservations échues; les sièges ne sont libérés qu'après une transition valide. L'historique persistant expose l'acteur et l'horodatage.

## API Sprint 2

| Méthode | Route | Fonction |
|---|---|---|
| POST | `/api/auth/register` | Inscrire un compte client (201). |
| POST | `/api/auth/login` | Connexion client ou administrateur. |
| GET | `/api/auth/me` | Profil du jeton connecté. |
| GET | `/api/tarifs` | Grille tarifaire configurée. |
| POST | `/api/tarifs/estimation` | Estimation par séance, âge, justificatif et sièges. |
| POST | `/api/reservations` | Créer une réservation et bloquer les sièges cinq minutes (201). |
| GET | `/api/reservations/{id}` | Consulter la réservation. |
| GET | `/api/sessions/{id}/sieges/disponibles` | Plan des sièges libres/occupés. |
| GET | `/api/sessions/{id}/reservations` | Réservations de la séance. |
| POST / GET | `/api/reservations/{id}/paiement` | Simuler le paiement / consulter son résultat. |
| POST | `/api/reservations/{id}/annulation` | Annuler selon l'état et le délai; rembourser si payé. |
| POST | `/api/reservations/{id}/remboursement` | Retenter le remboursement d'une réservation annulée. |
| GET | `/api/reservations/{id}/historique` | Consulter les transitions enregistrées. |

Les contrôleurs renvoient des DTO. Les erreurs métier de disponibilité ou de transition sont renvoyées en 409, les entrées invalides en 400 et les ressources absentes en 404. Le State vérifie aussi les autorisations avant d'appeler le processeur de paiement ou de remboursement; une opération interdite n'atteint donc pas le prestataire.

## Interface Angular

La page **Reservations** propose la sélection de séance et de sièges, le profil client (âge et justificatif étudiant), le devis fourni par le serveur, la création du verrou temporaire, le paiement simulé, l'annulation, le nouvel essai d'un remboursement échoué et l'historique. Elle affiche les montants en DT et s'adapte aux petits écrans. La page Séances indique aussi la date de sortie et empêche une saisie antérieure. L'écran de connexion distingue Client et Administrateur; les routes admin restent masquées pour les clients.

## Critères de validation

- Les quatre stratégies donnent les montants de la grille; les huit compositions de suppléments sont couvertes pour les quatre catégories.
- La composition 3D + VIP + weekend d'un tarif adulte vaut 15,00 DT; l'ordre des décorateurs ne change pas le total.
- Un siège ne peut être verrouillé par deux requêtes concurrentes; une réservation expirée libère ses sièges.
- Un paiement refusé ne confirme pas la réservation; un remboursement peut être relancé après un échec.
- Les transitions et événements sont stockés; l'annulation confirmée est interdite à moins d'une heure de la séance.
- Les séances antérieures à la sortie du film sont refusées par l'API et par la validation de l'écran.
- Les tests contrôlent catégories, tarifs, règles State, API, persistance H2/PostgreSQL, concurrence et historique.
- `AuthenticationApiTest` vérifie le 401 sans jeton, le 403 pour les mutations client, le 404 sur une réservation appartenant à un autre compte et les accès administrateur.

## Démarrage et vérification manuelle

1. Copier `.env.example` vers `.env`, définir le mot de passe PostgreSQL et remplacer `CINEMA_JWT_SECRET`, `CINEMA_ADMIN_EMAIL` et `CINEMA_ADMIN_PASSWORD` par des valeurs locales privées.
2. Démarrer PostgreSQL : `docker compose up -d postgres`.
3. Démarrer l'API : `mvn spring-boot:run` (profil local `dev`, API sur le port configuré dans `application.properties`).
4. Démarrer Angular : dans `frontend`, lancer `npm install` une première fois puis `npm start`.
5. Dans l'écran **Séances**, créer un film et une salle, puis vérifier que la date de séance est le jour de sortie ou ultérieure.
6. Dans **Reservations**, choisir la séance, sélectionner au moins un siège, renseigner un profil client et calculer le devis.
7. Bloquer les sièges, payer, consulter les transitions, puis annuler plus d'une heure avant la séance et vérifier le remboursement et la disponibilité du siège.

Pour vérifier l'API sans l'écran, les routes ci-dessus peuvent être appelées depuis Postman ou `curl`; utiliser d'abord `GET /api/movies`, `GET /api/rooms` et `GET /api/sessions` pour récupérer les identifiants à fournir aux requêtes de devis et de réservation.

## Vérifications exécutées

`mvn clean test` : 57 tests, 0 échec, 0 erreur. `mvn clean verify` : BUILD SUCCESS, 57 tests, 0 échec, 0 erreur. `npm run build` : Angular production build réussi. Le profil de test a exécuté les tests PostgreSQL avec Testcontainers et le test de réservation concurrente. Couverture JaCoCo en lignes : Strategy 83,3 %, Decorator 70 %, State 92,3 %, Observer 100 %.
