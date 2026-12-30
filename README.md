# 🏦 E-Bank Suite — Architecture micro-services sécurisée

Projet de groupe réalisé à partir de nos projets individuels E-Bank (customer-service, ebank-service, gateway, discovery, chatbot IA + MCP, Angular).
La suite ajoute la sécurité Keycloak, le traitement par lots Spring Batch, ainsi que les parties P2, P3 et P4 décrites plus bas.

## 👥 Équipe et répartition

| Partie | Membre         | Contenu |
|---|----------------|---|
| **P1** | Ghita EL MIR   | Infrastructure, sécurité Keycloak (OAuth2 / OIDC / JWT), Spring Batch des relevés mensuels |
| **P2** | AJI Aya        | Credit-Service |
| **P3** | MADAD Mariam   | Telegram + MCP |
| **P4** | Maimouna DIONE | Kafka + Analytics |

## 🧱 Architecture

| Service | Port | Rôle |
|---|---|---|
| discovery-service | 8761 | Annuaire Eureka |
| gatway-service | 9999 | Point d'entrée unique (Spring Cloud Gateway), vérifie les JWT, CORS |
| customer-service | 8056 | Clients (+ outils MCP) |
| ebank-service | 8057 | Comptes et opérations bancaires (+ outils MCP) |
| ebank-bot | 8058 | Chatbot IA (Spring AI, client MCP, Telegram / Discord / web) |
| **releves-service** | **8059** | **Relevés mensuels avec Spring Batch + PDF** |
| Keycloak | 8180 | Serveur d'identité (realm `ebank-realm`) |
| angular-front | 4200 | Interface web |
| _P2 / P3 / P4_ | _…_ | _à compléter_ |

**Stack :** Java 25, Spring Boot 4, Spring Cloud 2025, Spring Batch 6, Spring Security OAuth2, Spring AI, Keycloak 26, Angular 22, H2, Docker.

---

## 🚀 Lancer le projet

### Prérequis
Java 25, Maven, Node.js + Angular CLI, Docker Desktop.

### 1. Keycloak
```bash
docker compose up -d
```
Le realm `ebank-realm` est importé automatiquement depuis `keycloak/ebank-realm-realm.json`.
Console d'administration : http://localhost:8180 (admin / admin).

> ⚠️ Après une modification du fichier du realm : `docker compose down` puis `docker compose up -d`.

### 2. Les micro-services (dans cet ordre)
`discovery-service` → `gatway-service` → `customer-service` → `ebank-service` → `releves-service` → `ebank-bot`

### 3. Le front
```bash
cd angular-front
npm install
ng serve
```
http://localhost:4200

### Comptes de démonstration (mot de passe = identifiant)

| Utilisateur | Rôle | Client |
|---|---|---|
| `client1` | CLIENT | Ghita |
| `client2` | CLIENT | Nisrine |
| `client3` | CLIENT | Lina |
| `conseiller1` | CONSEILLER | Karim Conseiller |

---

# P1 — Sécurité Keycloak et Spring Batch

## 🔐 1. Sécurité avec Keycloak

### Principe
- **Angular** : connexion par **OIDC Authorization Code + PKCE** (`keycloak-js`). Le jeton est ajouté à chaque requête par un intercepteur HTTP et rafraîchi automatiquement.
- **Gateway** : resource server **WebFlux**. Elle vérifie le JWT, gère le CORS et bloque depuis l'extérieur `/mcp`, `/h2-console` et `/actuator`.
- **Chaque micro-service** : resource server. Les rôles du realm (`realm_access.roles`) sont convertis en `ROLE_*`, puis contrôlés avec `@PreAuthorize`.
- **Contrôle du propriétaire** : un client ne voit que ses propres données. On compare le claim `email` du jeton avec sa fiche client (`/customers/me`).
- **Communication entre services** : un intercepteur Feign transmet le jeton de l'utilisateur. Sans utilisateur (batch, tâches planifiées), il utilise un **jeton de service** obtenu en **client credentials**.

### Rôles et clients Keycloak

| Rôle | Utilisé par |
|---|---|
| `CLIENT` | Clients de la banque |
| `CONSEILLER` | Conseillers bancaires |
| `SERVICE_INTERNE` | Comptes de service `ebank-service` et `releves-service` |
| `SERVICE_CHATBOT` | Compte de service `ebank-bot` |

| Client Keycloak | Type | Usage |
|---|---|---|
| `ebank-angular` | public, PKCE S256 | Front Angular |
| `ebank-service` | confidentiel, service account | Appels vers customer-service |
| `releves-service` | confidentiel, service account | Appels du batch vers ebank-service |
| `ebank-bot` | confidentiel, service account | Chatbot |

### Droits

| Endpoint | CLIENT | CONSEILLER |
|---|---|---|
| `GET /customers/me`, `/accounts/me` | ✅ ses données | — |
| `GET /customers`, `/accounts` | ❌ 403 | ✅ |
| `GET /accounts/{id}`, `/accounts/{id}/operations` | ✅ si propriétaire | ✅ |
| `POST /accounts/{id}/debit` et `/credit` | ❌ 403 | ✅ |
| `POST /releves/start-job` | ❌ 403 | ✅ |
| `GET /releves/me` | ✅ ses relevés | ❌ 403 |
| `GET /releves/{id}/pdf` | ✅ si propriétaire | ✅ |

### Captures

**Services enregistrés dans Eureka**
![Services enregistrés dans Eureka](docs/captures/p2/01-eureka.png)

**Client : formulaire de dépôt**
![Client : formulaire de dépôt](docs/captures/p2/02-formulaire-client.png)

**Conseiller : traitement de la demande**
![Conseiller : traitement de la demande](docs/captures/p2/03-decision-conseiller.png)

**Client : demande acceptée avec son motif**
![Client : demande acceptée avec son motif](docs/captures/p2/04-statut-client.png)

**client2 ne voit pas la demande de client1**
![client2 ne voit pas la demande de client1](docs/captures/p2/05-client2-aucune-demande.png)

**Dashboard conseiller**
![Dashboard conseiller](docs/captures/p2/06-dashboard.png)

## 1. Réalisations
- Microservice `credit-service` avec sa propre base H2, sécurisé avec Keycloak.
- Écrans Angular pour le client et le conseiller.
- Dashboard conseiller avec filtre par période.

## 2. Microservice
Port **8060**, enregistré dans Eureka, accessible par la Gateway sous `/CREDIT-SERVICE/credits`.

| Package | Contenu |
|---|---|
| entities | `DemandeCredit`, `Statut`, `Canal` |
| repository | `DemandeCreditRepository` |
| service | `DemandeService` : dépôt, décision, consultation, statistiques |
| web | `DemandeController`, `ErreurHandler` |
| dto | `DepotRequest`, `DecisionRequest`, `Stats` |
| security | `SecurityConfig`, `KeycloakRealmRoleConverter` |

## 3. API
| Méthode | Route | Rôle | Usage |
|---|---|---|---|
| POST | /credits | CLIENT | Déposer une demande |
| GET | /credits/mes-demandes | CLIENT | Voir ses demandes |
| GET | /credits/{id} | propriétaire ou CONSEILLER | Détail |
| GET | /credits?statut= | CONSEILLER | Liste des demandes |
| PATCH | /credits/{id}/decision | CONSEILLER | Accepter ou refuser |
| GET | /credits/stats?du=&au= | CONSEILLER | Indicateurs |

## 4. Règles et sécurité
- Une demande reçoit une référence `DC-...` et le statut EN_ATTENTE.
- Décision ACCEPTEE ou REFUSEE avec motif obligatoire ; elle ne peut plus être modifiée (409).
- Montant de 1 000 à 1 000 000, durée de 6 à 360 mois.
- Le client est identifié par le `sub` du jeton Keycloak, jamais par le corps de la requête.
- Erreurs gérées : 400 (données invalides), 403 (accès refusé), 404 (introuvable), 409 (déjà traitée).
- Canal `ANGULAR` fixé par le serveur ; le canal `TELEGRAM` est prévu pour la P3 via `DemandeService.deposer(...)`.

## 5. Angular
- Page **Crédits**, client : formulaire avec confirmation, référence affichée et « Mes demandes ».
- Page **Crédits**, conseiller : liste des demandes, motif, boutons Accepter et Refuser.
- Page **Dashboard** (conseiller) : en attente, acceptées, refusées, délai moyen et filtre par date de dépôt.

## 6. Lancement, tests et démo
`docker compose up -d`, puis `discovery-service`, `gatway-service`, `credit-service`, et `ng serve` dans `angular-front`.

Tests unitaires (`DemandeServiceTest`) : accès refusé à un autre client, décision non modifiable.

1. `client1` dépose une demande et reçoit une référence.
2. `conseiller1` l'accepte ou la refuse avec un motif.
3. `client1` voit le nouveau statut ; `client2` ne voit pas la demande.
4. `conseiller1` consulte le Dashboard.

Les demandes sont effacées au redémarrage de `credit-service`.

## 7. Captures

**Services enregistrés dans Eureka**
![Services enregistrés dans Eureka](docs/captures/p2/01-eureka.png)

**Client : formulaire de dépôt**
![Client : formulaire de dépôt](docs/captures/p2/02-formulaire-client.png)

**Conseiller : traitement de la demande**
![Conseiller : traitement de la demande](docs/captures/p2/03-decision-conseiller.png)

**Client : demande acceptée avec son motif**
![Client : demande acceptée avec son motif](docs/captures/p2/04-statut-client.png)

**client2 ne voit pas la demande de client1**
![client2 ne voit pas la demande de client1](docs/captures/p2/05-client2-aucune-demande.png)

**Dashboard conseiller**
![Dashboard conseiller](docs/captures/p2/06-dashboard.png)


# P3 — _Telegram + MCP_


# P4 — _Kafka + Analytics_


---

## 🔀 Organisation Git
- `main` : version finale de la démo
- `develop` : intégration commune 
- `feature/*` : une branche par tâche, Pull Request vers `develop`
