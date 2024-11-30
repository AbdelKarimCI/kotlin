# Suite d'applications Kotlin pour la facturation (Kotlin 2.1)

Ce depot regroupe un module de domaine partage et cinq applications (API Ktor, SPA Kotlin/JS, CLI, desktop Swing et Android) afin d'exposer un cycle de facturation complet (`Client`, `Product`, `Invoice`, `InvoiceDetail`). L'iteration 2024-11 aligne l'ensemble sur Kotlin 2.1.0, Gradle 8.10, Android Gradle Plugin 8.7.2 et les dernieres bibliotheques stables disponibles au 30/11/2024. Elle ajoute la gestion centralisee des transitions de statut de facture, un endpoint `PATCH` dedie et des tests de validation autour de `BillingResult`.

## Prerequis
- JDK 17 configure via `JAVA_HOME` (Kotlin 2.1, Ktor, Swing et AGP 8.7 exigent Java 17).
- Gradle 8.10+ (wrapper `./gradlew` fourni) ou Android Studio Koala/Ladybug recent.
- Android Studio Koala/Ladybug (AGP 8.7.2) avec SDK 34 et un emulateur/appareil API 21+.
- Node.js 20+ pour la cible Kotlin/JS (`browserDevelopmentRun`).
- Navigateur Chromium/Firefox recent pour la SPA Kotlin/JS et un poste Windows/macOS/Linux pour l'application Swing.

## Architecture du monorepo
- `billing-domain` : kotlinx-serialization 1.7.2, coroutines 1.9.0, kotlinx-datetime 0.6.1. `BillingResult` reste le coeur des validations, `InvoiceStatusChange` centralise les transitions de statut et des tests Kotlin/Multiplatform couvrent les cas acceptees/refusees.
- `billing-api` : serveur REST Netty Ktor 2.3.10 (Resources, ContentNegotiation, StatusPages, CORS, CallLogging, OpenAPI, SwaggerUI) exposant le CRUD (`/api/clients`, `/api/products`, `/api/invoices`, `/api/details`), le snapshot, le resume et un endpoint `PATCH /api/invoices/{id}/status` pour les transitions controlees.
- `billing-console` : CLI Kotlin (kotlinx-cli 0.3.6, coroutines 1.9.0) proposant les sous-commandes CRUD et `invoice-update` qui bascule intelligemment sur `updateInvoiceStatus` lorsque seules les metas changent.
- `billing-desktop` : application Swing reactive (coroutines `Dispatchers.Swing`) avec onglets Clients/Produits/Factures, edition des lignes et un dialogue de statut qui exploite `InvoiceStatusChange` sans resoumettre les lignes.
- `billing-web` : SPA Kotlin/JS IR (coroutines 1.9.0, kotlinx-html 0.11.0, kotlinx-serialization 1.7.x) disposant d'un bouton « Mettre a jour statut » qui consomme l'API `PATCH` et conserve les formulaires CRUD existants.
- `app` : application Android (compile/target 34, Core KTX 1.15.0, AppCompat 1.7.0, Lifecycle 2.8.4, Activity KTX 1.9.2, Material 1.12.0, coroutines-android 1.9.0) avec spinner `InvoiceStatus`, validation cote client et raccourcis pour marquer les factures comme envoyees/paye es.

## Lancer les applications
> Executer les commandes depuis `c:\GitHub\kotlin` (ou le dossier clone).

- **API REST (Ktor 2.3.10)**
  ```bash
  ./gradlew :billing-api:run
  ```
  Serveur disponible sur `http://localhost:8080`.
  - Sante : `GET /health`, `GET /openapi`, interface Swagger `http://localhost:8080/swagger`.
  - CRUD : `GET|POST|PUT|DELETE /api/clients`, `/api/products`, `/api/invoices`, `/api/details`.
  - Fonctions avancees : `GET /api/snapshot`, `GET /api/invoices/summary/status`, `POST /api/invoices/{clientId}/quick`, `PATCH /api/invoices/{id}/status` (transition controlee + note optionnelle).

- **Client Web Kotlin/JS**
  ```bash
  ./gradlew :billing-web:browserDevelopmentRun
  ```
  Interface sur `http://localhost:8081` : selection de la base API, formulaires CRUD complets, mise a jour du statut via un bouton dedie, gestion des details, affichage liste des erreurs `ErrorResponse` et raccourci Swagger.

- **Console Kotlin**
  ```bash
  ./gradlew :billing-console:run --args="client-crud --action CREATE --name \"Client Demo\" --email demo@example.com"
  ./gradlew :billing-console:run --args="detail-crud --action CREATE --invoice <ID> --product <PID> --qty 2 --price 49.9"
  ```
  Sous-commandes : `clients`, `client-crud`, `products`, `product-crud`, `invoices`, `invoice-update` (statut ou edition complete), `invoice-delete`, `invoice-details`, `detail-crud`, `create-invoice`, `summary`.

- **Desktop Swing**
  ```bash
  ./gradlew :billing-desktop:run
  ```
  Onglets interactifs, creation de factures via le DSL partage, ajout/suppression de lignes et bouton de transition de statut sans re-soumettre les lignes.

- **Android**
  Ouvrir `app/` dans Android Studio Koala+, synchroniser le projet, configurer la base `http://10.0.2.2:8080` pour l'emulateur, basculer entre clients/produits/factures, utiliser les dialogues CRUD et le spinner `InvoiceStatus` pour marquer les factures comme envoyees/payees.

## Nouveautes Kotlin 2.1
- Migration complete vers Kotlin 2.1.0 (compilateur K2 par defaut), Gradle 8.10, AGP 8.7.2 et bibliotheques 2024-11 (Ktor 2.3.10, kotlinx-serialization 1.7.2, kotlinx-coroutines 1.9.0, kotlinx-datetime 0.6.1, AndroidX Core 1.15.0, Lifecycle 2.8.4, Activity 1.9.2).
- Introduction de `InvoiceStatusChange` et `BillingService.updateInvoiceStatus`, avec tests unitaires garantissant les transitions valides/refusees.
- Endpoint `PATCH /api/invoices/{id}/status` expose par l'API et consomme par la CLI, la webapp, le desktop et l'application Android (spinner `InvoiceStatus`).
- Ajustements UX : bouton de mise a jour du statut sur web/desktop, CLI `invoice-update` intelligente, Android dialog reutilisant le spinner officiel.
- Documentation, README et historiques rafraichis (prerequis, commandes, tutoriel de validation). Les builds exigent `JAVA_HOME` -> Java 17.

## Validation fonctionnelle recommande
1. `./gradlew :billing-api:run` puis verifier `GET http://localhost:8080/health` et l'endpoint `PATCH /api/invoices/{id}/status` via Swagger.
2. Creer un produit : `./gradlew :billing-console:run --args="product-crud --action CREATE --name \"Service\" --price 120"`.
3. Creer un client depuis la CLI, la webapp ou l'application Android.
4. Generer une facture (Desktop ou CLI `create-invoice`) puis ajouter une ligne via la webapp ou l'UI desktop.
5. Mettre a jour le statut : `./gradlew :billing-console:run --args="invoice-update --id <ID> --status PAID"` ou utiliser le bouton dedie dans la webapp/desktop/Android.
6. Supprimer une ligne (`detail-crud` CLI ou webapp) et observer la mise a jour automatique des totaux et du resume par statut.
7. Consulter Swagger (`http://localhost:8080/swagger`) et la SPA (`http://localhost:8081`) pour valider les scenarios complets.
