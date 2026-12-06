# Dossier de conception — Patterns Factory, Strategy et Decorator

## 1. Périmètre du Sprint 1

Le Sprint 1 livre la gestion du catalogue, des salles et des séances via Factory Method, ainsi que le calcul démonstratif du tarif unitaire via Strategy et Decorator. Les règles tarifaires couvrent partiellement RF-16 à RF-19 : tarif de base selon le client, suppléments de séance et de siège. La réservation et le ticket complet ne sont pas encore livrés. State et Observer restent planifiés au Sprint 2, avec le paiement, l'annulation et le cycle de vie de `Reservation`.

`Session` conserve son format, mais ne porte aucun `tarifBase()` ni supplément 3D. Les prix sont chargés de `src/main/resources/tarifs.json`; aucun symbole monétaire n'est utilisé dans le code.

## 3. Modèle

Le modèle métier comprend `Movie`, `Room`, `Seat`, `Session`, `Client` et le squelette `Reservation`. `Session` porte le film, la salle, la date et le format (VF, VO, FORMAT_3D); sa fin inclut la durée du film et 15 minutes. `Seat` porte notamment l'indicateur VIP. `Client` contient sa catégorie (ENFANT, ETUDIANT, ADULTE, SENIOR). Le calcul de tarif est délégué aux packages `pattern.strategy` et `pattern.decorator`.

| Classe | Attributs / responsabilités |
|---|---|
| Movie | id, titre, réalisateur, durée, genre, classification d'âge, date de sortie |
| Room | id, nom, composition de sièges; capacité calculée |
| Seat | id, rangée, numéro, VIP, salle |
| Session | id, film, salle, date/heure, format; fin, capacité et disponibilités |
| Client | id, nom, email, âge, catégorie |
| Reservation | id, client, séance, sièges (squelette; tarif et cycle de vie au Sprint 2) |

## 4. Diagramme modèle et patterns du Sprint 1

```mermaid
classDiagram
  Room "1" *-- "1..*" Seat
  Session --> Movie
  Session --> Room
  Session --> FormatSeance
  Reservation --> Client
  Reservation --> Session
  TarifStrategy <|.. TarifEnfant
  TarifStrategy <|.. TarifEtudiant
  TarifStrategy <|.. TarifAdulte
  TarifStrategy <|.. TarifSenior
  TarifStrategy <|.. TarifDecorateur
  TarifDecorateur <|-- Surcharge3D
  TarifDecorateur <|-- SurchargeVIP
  TarifDecorateur <|-- SurchargeWeekend
  TarifStrategyResolver --> TarifStrategy
  CatalogueService --> TarifStrategyResolver
  CatalogueService --> TarifDecorateur
  SessionFactory <|-- VFSessionFactory
  SessionFactory <|-- VOSessionFactory
  SessionFactory <|-- ThreeDSessionFactory
  SessionFactory ..> Session : crée
```

## 5. Patterns

### 5.1 Participants Factory Method

| Participant GoF | Classe |
|---|---|
| Product | `Session` |
| Creator | `SessionFactory` |
| ConcreteCreator | `VFSessionFactory`, `VOSessionFactory`, `ThreeDSessionFactory` |

`buildSeance()` est le hook protégé et `createSession()` le point d'entrée public. Les classes Factory sont regroupées avec Strategy et Decorator sous `com.cinemamanager.pattern`.

### 5.2 Strategy — tarification par catégorie

| Problème réel | Conséquence | Mapping | SOLID |
|---|---|---|---|
| Chaque catégorie possède son prix de base (tableau 3 : enfant 4, étudiant 6, adulte 9, senior 7). | Une règle conditionnelle centralisée rend l'ajout de catégories risqué et alourdit le code métier. | `TarifStrategy` définit `calculerTarif()`; `TarifEnfant`, `TarifEtudiant`, `TarifAdulte`, `TarifSenior` appliquent les montants de `tarifs.json`; `TarifStrategyResolver` associe catégorie et stratégie. | OCP : une catégorie et sa stratégie peuvent être ajoutées sans modifier les algorithmes tarifaires. DIP : le calcul utilise l'interface `TarifStrategy`. |

| Participant GoF | Classe |
|---|---|
| Strategy | `TarifStrategy` |
| ConcreteStrategy | `TarifEnfant`, `TarifEtudiant`, `TarifAdulte`, `TarifSenior` |
| Context / sélection | `CatalogueService` / `TarifStrategyResolver` |

### 5.3 Decorator — suppléments cumulables

| Problème réel | Conséquence | Mapping | SOLID |
|---|---|---|---|
| Le tarif peut cumuler les suppléments 3D (+2), VIP (+3) et weekend (+1). | Des sous-classes pour chaque combinaison produiraient 32 variantes (4 bases × 8 combinaisons). | `TarifDecorateur` enveloppe une `TarifStrategy`; `Surcharge3D`, `SurchargeVIP`, `SurchargeWeekend` ajoutent leur montant, lu dans le même `tarifs.json`. | OCP : les suppléments se composent sans modifier les stratégies. SRP : chaque décorateur porte une seule règle de supplément. |

| Participant GoF | Classe |
|---|---|
| Component | `TarifStrategy` |
| ConcreteComponent | `TarifEnfant`, `TarifEtudiant`, `TarifAdulte`, `TarifSenior` |
| Decorator | `TarifDecorateur` |
| ConcreteDecorator | `Surcharge3D`, `SurchargeVIP`, `SurchargeWeekend` |

Exemple : `new Surcharge3D(new SurchargeVIP(new TarifAdulte()))` calcule 9 + 3 + 2 = 14. Le tarif est indépendant de l'ordre d'application des décorateurs.

## 6. Pourquoi State et Observer sont au Sprint 2

Strategy et Decorator ne dépendent que de `Client`, `Session` et `Seat`; ils sont donc livrables et testables au Sprint 1 sans réservation complète. `CatalogueService.calculerTarifSiege(...)` compose le tarif de base avec les suppléments liés au format, au siège VIP et au weekend. State et Observer exigent une `Reservation` portant paiement et annulation; ces responsabilités arrivent au Sprint 2, où la réservation réutilisera le calcul unitaire pour `calculerTotal()` (RF-17) et le ticket (RF-19). Aucun State ni Observer n'est créé ici.

## 7. Packages

| Package | Contenu / statut |
|---|---|
| `com.cinemamanager.model` | Movie, Room, Seat, Session, Client, Reservation, FormatSeance, CategorieClient |
| `com.cinemamanager.pattern.factory` | SessionFactory et factories VF/VO/3D |
| `com.cinemamanager.pattern.strategy` | TarifStrategy, quatre stratégies, TarifStrategyResolver, GrilleTarifaire |
| `com.cinemamanager.pattern.decorator` | TarifDecorateur, Surcharge3D, SurchargeVIP, SurchargeWeekend |
| `com.cinemamanager.pattern.state` | Placeholder Sprint 2 |
| `com.cinemamanager.pattern.observer` | Placeholder Sprint 2 |
| `com.cinemamanager.service` | Services CRUD, planification et calcul tarifaire unitaire |
| `com.cinemamanager.repository` | Accès aux données JPA |
| `com.cinemamanager.api` | Contrôleurs REST, DTO et configuration |

Les montants sont fournis par `src/main/resources/tarifs.json`.

## 8. Critères d'acceptation et vérification Sprint 1

- CRUD des films et salles, recherche partielle et règles de suppression des films ayant une séance future.
- Fin de séance calculée avec 15 minutes, absence de conflit de salle, capacité et disponibilité des sièges, format produit par chaque factory.
- Les stratégies rendent les tarifs de base du tableau 3 (4, 6, 9 et 7).
- Les décorateurs appliquent les montants configurés et se composent : 3D + VIP + weekend vaut 15 pour un adulte; l'ordre ne change pas le total.
- Test paramétré JUnit 5 : les quatre catégories couvrent aucune surcharge, 3D, VIP, weekend, 3D+VIP et 3D+VIP+weekend.
- Le test d'intégration unitaire du service couvre un siège VIP en 3D le samedi.
- Objectif de couverture JaCoCo : au moins 70 % sur `pattern.strategy` et `pattern.decorator`.
- RF-16 à RF-19 ne sont couverts que pour le calcul du tarif unitaire; réservation et ticket complet sont au Sprint 2.

## Devise

Le tableau 3 du cahier des charges exprime les montants en euros, tandis que le dossier Sprint 1 les exprimait en DT. Le code stocke des nombres sans symbole de devise; cette incohérence documentaire reste à arbitrer.
