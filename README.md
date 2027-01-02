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
| credit-service | 8060 | Demandes de crédit (API Angular + outils MCP pour le chatbot) |
| Kafka | 29092 | Topic `operations` (Docker) |
| Keycloak | 8180 | Serveur d'identité (realm `ebank-realm`) |
| angular-front | 4200 | Interface web |
| analytics-service | 8061 | Kafka Streams, agrégats par compte et flux SSE (P4) |

![Schéma d'architecture](docs/architecture.png)

**Stack :** Java 25, Spring Boot 4, Spring Cloud 2025, Spring Batch 6, Spring Security OAuth2, Spring AI, Keycloak 26, Angular 22, H2, Docker.

---

## 🚀 Lancer le projet

### Prérequis
Java 25, Maven, Node.js + Angular CLI, Docker Desktop.

### 1. Keycloak et Kafka
```bash
docker compose up -d
```
Démarre Keycloak (8180) et Kafka (29092).
Le realm `ebank-realm` est importé automatiquement depuis `keycloak/ebank-realm-realm.json`.
Console d'administration : http://localhost:8180 (admin / admin).

> ⚠️ Après une modification du fichier du realm : `docker compose down` puis `docker compose up -d`.

### 2. Les micro-services (dans cet ordre)
`discovery-service` → `gatway-service` → `customer-service` → `ebank-service` → `credit-service` → `releves-service` → `analytics-service` → `ebank-bot`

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

**Connexion depuis Angular (OIDC + PKCE) sur le realm Keycloak**
![Login Keycloak](docs/captures/p1/02-login-keycloak.png)

**Jeton JWT décodé : rôles du realm (compte de service releves-service)**
![JWT](docs/captures/p1/03-jwt-roles.png)

**Contrôle d'accès : 403 pour un client, 200 pour le conseiller**
![403 200](docs/captures/p1/04-securite-401-403.png)

**Le client ne voit que ses comptes (jeton Bearer visible dans les DevTools)**
![Client](docs/captures/p1/05-angular-client.png)

**Le conseiller voit tous les comptes**
![Conseiller](docs/captures/p1/06-angular-conseiller.png)

---

## 📄 2. Relevés mensuels avec Spring Batch (`releves-service`)

### Besoin
Le 1er de chaque mois, la banque génère automatiquement le relevé de chaque compte pour le mois écoulé : solde d'ouverture, opérations, totaux des crédits et des débits, solde de clôture. Le client le consulte et le télécharge en PDF.

### Opérations bancaires (ebank-service)
Pour disposer de données, `ebank-service` gère maintenant des opérations :
- entité `AccountOperation` (DEBIT / CREDIT, date, montant, description) ;
- `POST /accounts/{id}/debit` et `/credit` (conseiller), avec contrôle du solde ;
- `GET /accounts/{id}/operations` (propriétaire ou conseiller) ;
- `GET /accounts/releve-data?mois=` (service interne) : les données du mois pour chaque compte.

### Architecture du job

```
            JobOperator  (manuel : REST  /  automatique : @Scheduled cron)
                 │  JobParameters { mois, date }
                 ▼
             releveJob
                 │
                 ▼
     releveStep  — chunk(5), transactionnel —
   ┌──────────────┬──────────────────┬─────────────────┐
   │  ItemReader  │  ItemProcessor   │   ItemWriter    │
   │ Feign →      │ règles métier +  │ enregistre le   │
   │ ebank-service│ calcul du relevé │ relevé (upsert, │
   │ releve-data  │ Releve.apply()   │ sans doublon)   │
   └──────────────┴──────────────────┴─────────────────┘
                 │
                 ▼
     JobRepository → tables BATCH_* (historique, reprise après échec)
```

| Composant | Implémentation |
|---|---|
| **ItemReader** | `ListItemReader` `@StepScope` : appelle `ebank-service /accounts/releve-data?mois=#{jobParameters['mois']}` par Feign, avec le jeton de service |
| **ItemProcessor** | Vérifie les règles métier (identifiant du compte, format du mois, montants positifs), puis construit le `Releve` en appliquant chaque opération avec `apply()` |
| **ItemWriter** | Remplace le relevé existant pour le même (compte, mois), puis `persist` et `flush`. Une contrainte d'unicité `(accountId, mois)` garantit qu'il n'y a jamais de doublon |
| **Step** | `chunk(5)` : 15 comptes = 3 transactions |
| **Job** | `releveJob`, lancé par `JobOperator` (Spring Batch 6) |
| **Montants** | `BigDecimal`, arrondis à 2 décimales |

### Déclenchement
- **Automatique** : `@Scheduled(cron = "${releves.cron}", zone = "Africa/Casablanca")` avec `releves.cron=0 0 2 1 * *`, soit **le 1er de chaque mois à 2 h**, pour le mois précédent.
- **Manuel** : `POST /releves/start-job?mois=2026-11` (conseiller), ou le bouton **Lancer le batch** dans Angular.
- Chaque exécution reçoit un paramètre `date` : on peut relancer un mois sans doublon de relevé, et chaque lancement reste tracé.

### Endpoints de releves-service

| Méthode | URL | Rôle |
|---|---|---|
| POST | `/releves/start-job?mois=` | CONSEILLER |
| GET | `/releves?mois=` | CONSEILLER, SERVICE_INTERNE |
| GET | `/releves/me` | CLIENT |
| GET | `/releves/{id}/pdf` | propriétaire ou CONSEILLER |

### Captures

**releves-service enregistré dans Eureka**
![Eureka](docs/captures/p1/07-eureka.png)

**Tables du JobRepository créées par Spring Batch**
![Tables BATCH](docs/captures/p1/08-tables-batch.png)

**Lancement du job → COMPLETED**
![Job COMPLETED](docs/captures/p1/09-job-completed.png)

**Suivi de l'exécution : 15 lus, 15 écrits, 3 commits (chunks de 5)**
![Step execution](docs/captures/p1/10-batch-step-execution.png)

**Relance du même mois : 2 exécutions, toujours 15 relevés (pas de doublon)**
![Relance](docs/captures/p1/11-relance-sans-doublon.png)

**Déclenchement automatique par le cron (@Scheduled)**
![Scheduler](docs/captures/p1/12-scheduler-logs.png)

**Angular — le conseiller lance le batch**
![Batch conseiller](docs/captures/p1/13-angular-batch-conseiller.png)

**Angular — le client consulte ses relevés**
![Mes relevés](docs/captures/p1/14-angular-mes-releves.png)

**Relevé PDF généré (OpenPDF)**
![PDF](docs/captures/p1/15-pdf-releve.png)

### Tester le cron sans attendre le 1er du mois
Dans `releves-service/src/main/resources/application.properties`, mettre provisoirement `releves.cron=0 */2 * * * *` (toutes les 2 minutes), relancer, puis remettre `0 0 2 1 * *`.

---

# P2 — _Credit-Service_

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

## 1. Réalisations
- Liaison du compte Telegram à un client Keycloak par un code unique valable 5 minutes (`/link`, `/unlink`)
- Dépôt d'une demande de crédit depuis Telegram (`/credit`) avec confirmation avant envoi
- Suivi des demandes et de leur statut (`/suivi`)

## 2. Fonctionnement et sécurité
- `ebank-bot` appelle `credit-service` par MCP (`/mcp`), avec les outils `deposerDemandeCredit` et `consulterDemandes`.
- `/mcp` est réservé au rôle `SERVICE_CHATBOT`.
- L'identité du client vient uniquement de la liaison, jamais d'un texte saisi dans Telegram.
- Le dépôt et le suivi ne passent pas par l'IA. Les autres messages sont traités par l'agent IA.
- L'agent IA n'a que deux outils, `maFiche()` et `mesComptes()`, limités au client connecté. Son email est fourni par le code (liaison Telegram ou JWT), jamais par le modèle.
- La liaison et les demandes sont effacées au redémarrage des services.

## 3. Lancement
Lancer le projet (voir plus haut), puis `ebank-bot` avec les variables `TELEGRAM_TOKEN`, `OPENAI_API_KEY` et `DISCORD_TOKEN`. Ces valeurs ne doivent jamais être écrites dans le dépôt.

## 4. Scénario de démonstration
1. Se connecter en `client1`, ouvrir « Lier Telegram », envoyer `/link CODE` au bot.
2. `/credit`, saisir le montant et la durée, répondre `non` : rien n'est créé.
3. Recommencer et répondre `oui` : le bot donne une référence.
4. La demande apparaît dans Angular avec le canal TELEGRAM.
5. `/suivi` : la demande est en attente.
6. `conseiller1` accepte ou refuse avec un motif.
7. `/suivi` : le nouveau statut et le motif s'affichent.

## 5. Captures

**Code de liaison**
![Code de liaison](docs/captures/p3/01-page-code.png)

**Compte lié**
![Compte lié](docs/captures/p3/02-compte-lie.png)

**Code refusé**
![Code refusé](docs/captures/p3/03-code-refuse.png)

**Annulation**
![Annulation](docs/captures/p3/04-annulation.png)

**Dépôt depuis Telegram**
![Dépôt depuis Telegram](docs/captures/p3/05-depot-telegram.png)

**Demande visible dans Angular**
![Demande visible dans Angular](docs/captures/p3/06-demande-angular.png)

**Suivi : en attente**
![Suivi : en attente](docs/captures/p3/07-suivi-en-attente.png)

**Suivi après la décision**
![Suivi après la décision](docs/captures/p3/08-suivi-apres-decision.png)


# P4 — Kafka + Analytics

## Producteur et contrat Kafka

`ebank-service` publie chaque `AccountOperation` dans le topic `operations` après validation de la transaction SQL. La clé Kafka est `accountId` et la valeur JSON contient `operationId`, `accountId`, `type`, `montant` et `date`.

## Analytics en temps réel

`analytics-service` consomme le topic, maintient un store durable d’agrégats par compte et un store de fenêtres d’une minute. Les endpoints du service sont réservés au rôle `CONSEILLER`.

| Méthode | Route Gateway | Usage |
|---|---|---|
| GET | `/ANALYTICS-SERVICE/analytics/accounts` | Totaux des crédits, débits et opérations par compte |
| GET | `/ANALYTICS-SERVICE/analytics/accounts/{accountId}` | Détail analytique d’un compte |
| GET | `/ANALYTICS-SERVICE/analytics/windows?minutes=5` | Agrégats des fenêtres récentes |
| GET | `/ANALYTICS-SERVICE/analytics/stream` | Événements SSE après chaque opération |

Le tableau Angular est disponible sur `/analytics`. Il charge un instantané REST puis applique les mises à jour SSE sans rafraîchir la page.

**Architecture :**

`AccountOperation → ebank-service → topic Kafka operations → analytics-service → REST et SSE → dashboard Angular`

## Captures d'écran P4

### Dashboard Analytics

![Dashboard Analytics](docs/captures/p4/dashboard-analytics1.png)
![Dashboard Analytics mis à jour](docs/captures/p4/dashboard-analytics2.png)

### Événements Kafka

![Événements Kafka](docs/captures/p4/kafka-operations.png)

### Flux temps réel SSE

![Flux SSE](docs/captures/p4/analytics-sse.png)

---

## 🎬 Scénarios de démonstration

1. **Deux dépôts, même client** : `client1` dépose une demande depuis Angular (page Crédits), puis une autre depuis Telegram (`/credit` → montant → durée → `oui`). Chaque dépôt renvoie une référence.
2. **Interface conseiller** : `conseiller1` retrouve les deux demandes, traite celle venant de Telegram (accepter ou refuser avec un motif) ; le tableau de bord et le statut dans l'espace de `client1` sont mis à jour.
3. **Droits** : `client2` ne peut pas consulter la demande de `client1` (403), et un client ne peut ni ouvrir le tableau de bord ni décider (403).
4. **Dépôt interrompu** : sur Telegram, `/credit` puis `non` (ou abandon avant confirmation) → aucune demande créée.
5. **Extension — suivi via Telegram** : `/suivi` affiche le statut des demandes du client lié.
6. **Relevés** : le conseiller lance le job pour un mois, le client vérifie et télécharge son relevé ; relancer le job pour le même mois ne crée pas de doublon.
7. **Analytics** : une opération sur un compte met à jour la page Analytics sans recharger.

---

## 🔀 Organisation Git

- `main` : version finale de la démo
- `develop` : intégration commune
- `feature/*` : une branche par tâche, Pull Request vers `develop`