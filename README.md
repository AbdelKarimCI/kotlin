# Suite d'applications Kotlin pour la facturation (Kotlin 2.0)

Ce depot regroupe un module de domaine partage et cinq applications (API Ktor, SPA Kotlin/JS, CLI, desktop Swing et Android) afin d'exposer un cycle de facturation complet (`Client`, `Product`, `Invoice`, `InvoiceDetail`). La revision 2024 aligne l'ensemble sur Kotlin 2.0.0, Gradle 8.7, Android Gradle Plugin 8.5.0 et les dernieres bibliotheques stables disponibles au 25/07/2024 tout en conservant une base commune de validations (`BillingResult`).

## Prerequis
- JDK 17 configure via `JAVA_HOME` (requis par Kotlin 2.0, Ktor, Swing et AGP 8.5).
- Gradle 8.7+ (wrapper `./gradlew` fourni) ou Android Studio Koala Feature Drop/Hedgehog Patch 2.
- Android Studio Koala (AGP 8.5.0) avec SDK 34 et un emulateur/appareil API 21+.
- Node.js 18+ pour la cible Kotlin/JS (`browserDevelopmentRun`).
- Navigateur Chromium/Firefox recent pour la SPA Kotlin/JS et un poste Windows/macOS/Linux pour l'application Swing.

## Architecture du monorepo
- `billing-domain` : Kotlinx Serialization 1.6.3, Coroutines 1.8.1, kotlinx-datetime 0.5.0. `BillingResult` exploite les data objects et les context receivers pour diffuser des validations coherentes, le DSL `issueInvoice { ... }` simplifie la creation de factures, et `invoiceSummary` s'appuie sur `InvoiceStatus.entries` pour couvrir tous les statuts.
- `billing-api` : serveur REST Netty Ktor 2.3.7 (Resources, ContentNegotiation, StatusPages, CORS, CallLogging, OpenAPI, SwaggerUI) exposant le CRUD (`/api/clients`, `/api/products`, `/api/invoices`, `/api/details`), les raccourcis `/api/snapshot`, `/api/invoices/summary/status` et la creation rapide `/api/invoices/{clientId}/quick`.
- `billing-console` : CLI Kotlin (kotlinx-cli 0.3.6, coroutines 1.8.1) proposant des sous-commandes CRUD, la creation de factures via le DSL et des sorties formatees a partir de `BillingResult`.
- `billing-desktop` : application Swing reactive (coroutines `Dispatchers.Swing`) avec onglets Clients/Produits/Factures, formulaires modaux, edition des lignes de facture et notification des validations.
- `billing-web` : SPA Kotlin/JS IR (coroutines 1.8.1, kotlinx-html 0.11.0, kotlinx-serialization 1.6.3) proposant formulaires CRUD, memoire de l'URL de base, gestion des erreurs issues de l'API et acces direct a Swagger.
- `app` : application Android (compile/target 34, Core KTX 1.13.1, AppCompat 1.7.0, Lifecycle 2.8.2, Activity KTX 1.9.0, Material 1.12.0, coroutines-android 1.8.1) avec listes reutilisables, dialogues CRUD, edition des lignes et integration directe des erreurs `BillingResult`.

## Lancer les applications
> Executer les commandes depuis `c:\GitHub\kotlin` (ou le dossier clone).

- **API REST (Ktor 2.3.7)**
  ```bash
  ./gradlew :billing-api:run
  ```
  Serveur disponible sur `http://localhost:8080`.
  - Sante : `GET /health`, `GET /openapi`, interface Swagger `http://localhost:8080/swagger`.
  - CRUD : `GET|POST|PUT|DELETE /api/clients`, `/api/products`, `/api/invoices`, `/api/details`.
  - Fonctions avancees : `GET /api/snapshot`, `GET /api/invoices/summary/status`, `POST /api/invoices/{clientId}/quick`.

- **Client Web Kotlin/JS**
  ```bash
  ./gradlew :billing-web:browserDevelopmentRun
  ```
  Interface sur `http://localhost:8081` : selection de la base API, formulaires CRUD complets, gestion des details, affichage liste des erreurs `ErrorResponse` et raccourci Swagger.

- **Console Kotlin**
  ```bash
  ./gradlew :billing-console:run --args="client-crud --action CREATE --name \"Client Demo\" --email demo@example.com"
  ./gradlew :billing-console:run --args="detail-crud --action CREATE --invoice <ID> --product <PID> --qty 2 --price 49.9"
  ```
  Sous-commandes : `clients`, `client-crud`, `products`, `product-crud`, `invoices`, `invoice-update`, `invoice-delete`, `invoice-details`, `detail-crud`, `create-invoice`, `summary`.

- **Desktop Swing**
  ```bash
  ./gradlew :billing-desktop:run
  ```
  Onglets interactifs, creation de factures via le DSL partage, ajout/suppression de lignes et affichage detaille des validations.

- **Android**
  Ouvrir `app/` dans Android Studio Koala+, synchroniser le projet, configurer la base `http://10.0.2.2:8080` pour l'emulateur, basculer entre clients/produits/factures et utiliser les dialogues CRUD.

## Nouveautes Kotlin 2.0
- Migration complete vers Kotlin 2.0.0 (compilateur K2 par defaut) sur l'ensemble du monorepo, AGP 8.5.0 et wrapper Gradle 8.7.
- Mise a jour des bibliotheques : Ktor 2.3.7, kotlinx-serialization 1.6.3, kotlinx-coroutines 1.8.1 (JVM/Android/Swing/JS), kotlinx-datetime 0.5.0, kotlinx-cli 0.3.6, kotlinx-html 0.11.0, Material 1.12.0, Core/AppCompat/Lifecycle/Activity KTX recents.
- Resume par statut base sur `InvoiceStatus.entries`, garantissant un apercu constant (meme sans facture) et mise en avant des APIs Kotlin 2.0 en production.
- Wrapper Gradle versionne dans le depot, verification systematique de `JAVA_HOME` et documentation des pre-requis multiplateformes.

## Validation fonctionnelle recommande
1. `./gradlew :billing-api:run` puis verifier `GET http://localhost:8080/health`.
2. Creer un produit : `./gradlew :billing-console:run --args="product-crud --action CREATE --name \"Service\" --price 120"`.
3. Creer un client depuis la CLI, la webapp ou l'application Android.
4. Generer une facture (Desktop ou CLI `create-invoice`) puis ajouter une ligne via la webapp ou l'UI desktop.
5. Supprimer une ligne (`detail-crud` CLI ou webapp) et observer la mise a jour automatique des totaux et du resume par statut.
6. Consulter Swagger (`http://localhost:8080/swagger`) et la SPA (`http://localhost:8081`) pour valider les scenarios complets.
