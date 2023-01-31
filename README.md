# Suite d'applications Kotlin pour la facturation

Cette mise a jour porte le depot sur Kotlin 1.8.0 et reintroduit l'ensemble des applications (API REST, client web Kotlin/JS, CLI, desktop Swing et Android) autour d'un module de domaine unique. Toutes les operations CRUD couvrent `Client`, `Product`, `Invoice` et `InvoiceDetail`, y compris la nouvelle API dediee aux lignes de facture et les formulaires interactifs dans les UIs.

## Prerequis
- JDK 11 (Gradle et Android restent compatibles Java 11).
- Gradle 7.4+ ou Android Studio Flamingo / IntelliJ IDEA 2022.3+ (gestion automatique du wrapper).
- Android Studio Flamingo (AGP 7.4.0) avec SDK Android 33 et un emulateur/appareil API >= 21.
- Node.js 16+ pour la cible Kotlin/JS (`browserDevelopmentRun`).
- Navigateur Chromium/Firefox recent pour la SPA Kotlin/JS et un poste Windows/macOS/Linux pour l'application Swing.

## Architecture du monorepo
- `billing-domain` : coeur metier Kotlin/JVM.
  - Kotlinx Serialization 1.4.1, Coroutines 1.6.4, kotlinx-datetime 0.4.0.
  - Repository memoire synchronise (`Mutex` + `MutableStateFlow`) avec recalcul automatique des totaux.
  - DSL `issueInvoice { ... }` base sur les context receivers Kotlin 1.8.
- `billing-api` : serveur REST Netty Ktor 2.2.2.
  - Plugins `Resources`, `ContentNegotiation`, `StatusPages`, `CORS`, `CallLogging`.
  - Endpoints CRUD `/api/clients`, `/api/products`, `/api/invoices`, `/api/details` et `POST /api/invoices/{clientId}/quick`.
  - Logback 1.4.5, retour JSON complet pour `BillingSnapshot`.
- `billing-console` : CLI Kotlin (kotlinx-cli 0.3.5) avec sous-commandes CRUD pour chaque entite et usage de `enumEntries()` (Kotlin 1.8) pour les choix interactifs.
- `billing-desktop` : application Swing reactive (`Dispatchers.Swing`).
  - Onglets Clients / Produits / Factures, formulaires modaux pour le CRUD complet et boutons d'ajout/suppression de lignes.
  - Resume par statut et creation de facture personnalisee (DSL partage).
- `billing-web` : front Kotlin/JS (IR) utilisant kotlinx-html 0.8.0, kotlinx-coroutines 1.6.4 et kotlinx-serialization 1.4.1.
  - Nouveaux formulaires pour creer/mettre a jour/supprimer clients, produits, factures et lignes via `fetch`.
- `app` : application Android (compile/target SDK 33, Core KTX 1.9.0, AppCompat 1.6.0, Lifecycle 2.5.1, coroutines-android 1.6.4).
  - ListView reutilisable pour clients/produits/factures, boites de dialogue CRUD et gestion des lignes (creation/suppression).
- `history.fr|en|ar.md` : historique multilingue mis a jour avec la migration Kotlin 1.8 et les nouvelles fonctionnalites.

## Lancer les applications

Toutes les commandes Gradle se lancent depuis la racine (`c:\GitHub\kotlin`).

- **API REST (Ktor 2.2.2)**
  ```
  ./gradlew :billing-api:run
  ```
  Serveur disponible sur `http://localhost:8080`.
  - `GET /health`
  - `GET|POST|PUT|DELETE /api/clients`, `/api/products`, `/api/invoices`
  - `GET|POST|PUT|DELETE /api/details` (gestion des lignes)
  - `GET /api/snapshot` (etat complet) et `GET /api/invoices/summary/status`
  - `POST /api/invoices/{clientId}/quick` (modele rapide base sur le DSL)

- **Client Web Kotlin/JS**
  ```
  ./gradlew :billing-web:browserDevelopmentRun
  ```
  Interface sur `http://localhost:8081` : selection de la base API, chargement des listes, formulaires CRUD et suivi de statut.

- **Console Kotlin**
  ```
  ./gradlew :billing-console:run --args="client-crud --action CREATE --name \"Client Demo\" --email demo@example.com"
- **kotlin**: Kotlin 1.8 suite (issueInvoice DSL with context receiver, Ktor 2.2.2 REST API with /api/details and snapshot, CRUD CLI commands using enumEntries, Swing desktop forms, typed Kotlin/JS SPA with CRUD forms, Android app with multi-entity dialogs) [ ![Docs](https://img.shields.io/badge/docs-README-blue?style=flat-square)](https://github.com/AbdelKarimCI/kotlin#readme) 
  ./gradlew :billing-console:run --args="detail-crud --action CREATE --invoice <ID> --product <PID> --qty 2 --price 49.9"
  ```
  Commandes disponibles : `clients`, `client-crud`, `products`, `product-crud`, `invoices`, `invoice-update`, `invoice-delete`, `invoice-details`, `detail-crud`, `create-invoice`, `summary`.

- **Desktop Swing**
  ```
  ./gradlew :billing-desktop:run
  ```
  Onglets interactifs pour consulter et modifier le catalogue, creation de factures personnalisees, ajout/suppression de lignes et resume instantane.

- **Android**
  Ouvrir `app/` dans Android Studio (AGP 7.4.0), synchroniser puis deployer sur un appareil/emulateur API 21+. Renseigner `http://10.0.2.2:8080`, choisir le mode (clients/produits/factures) et utiliser les boites de dialogue CRUD.

- **Tests rapides**
  1. `./gradlew :billing-api:run`
  2. `./gradlew :billing-console:run --args="summary"`
  3. `./gradlew :billing-web:browserDevelopmentRun` puis navigation sur `http://localhost:8081`
  4. `./gradlew :billing-desktop:run` (boutons Resume / Nouvelle facture)
  5. Application Android ou CLI pour valider les lignes (`detail-crud`)

## Mise a jour Kotlin 1.8 (janvier 2023)
- **Kotlin 1.8.0** : adoption des context receivers, `enumEntries()` et `entries` (CLI, desktop), standard library actualisee et DSL unifie `issueInvoice`.
- **Coroutines 1.6.4 & kotlinx-datetime 0.4.0** : meilleure gestion des dates et des contextes Swing/Android.
- **Ktor 2.2.2** : ressources typees, nouvelle route `/api/details`, gestion centralisee des erreurs, `BillingSnapshot`.
- **Console & Desktop** : nouveaux workflows CRUD, mapping cache pour les selections et dialogues Swing avec validation.
- **Kotlin/JS** : formulaires dynamiques avec `fetch`, `sendJson`, sauvegarde locale de l'URL de base.
- **Android** : modes multi-entites, dialogues CRUD reutilisant `WebApiClient` (nouvelles methodes `listInvoiceDetails`, `upsertInvoiceDetail`).

## Validation fonctionnelle recommandee
1. Lancer `./gradlew :billing-api:run`.
2. Creer un produit `./gradlew :billing-console:run --args="product-crud --action CREATE --name \"Service\" --price 120"`.
3. Creer un client via la CLI, la webapp ou l'application Android.
4. Generer une facture (Desktop ou CLI `create-invoice`) puis ajouter une ligne via l'UI desktop ou la webapp.
- **kotlin**: حزمة Kotlin 1.8 (DSL issueInvoice مع context receiver، واجهة Ktor 2.2.2 REST بمسار /api/details و /api/snapshot، أوامر CLI CRUD enumEntries، تطبيق سطح مكتب Swing بنماذج كاملة، SPA Kotlin/JS بنماذج CRUD، تطبيق Android بحوارات متعددة الكيانات) [ ![Docs](https://img.shields.io/badge/docs-README-blue?style=flat-square)](https://github.com/AbdelKarimCI/kotlin#readme) 
6. Supprimer une ligne via `detail-crud` (CLI) ou la webapp et verifier la mise a jour des montants.
