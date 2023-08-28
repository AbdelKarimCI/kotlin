# Suite d’applications Kotlin pour la facturation (Kotlin 1.9)

Ce dépôt regroupe un module de domaine partagé et cinq applications (API Ktor, SPA Kotlin/JS, CLI, desktop Swing et Android) démontrant l’architecture multiplateforme autour de la facturation (`Client`, `Product`, `Invoice`, `InvoiceDetail`). La mise à jour porte l’ensemble sur Kotlin 1.9.10, Java 17 et introduit un moteur de validation typé (`BillingResult`) afin d’harmoniser les flux d’erreurs sur toutes les interfaces.

## Prérequis
- JDK 17 (Gradle, Ktor, Swing et Android/AGP 8.1 exigent Java 17).
- Gradle 8.x ou Android Studio Giraffe/Hedgehog (synchronisation du wrapper automatique).
- Android Studio Hedgehog (AGP 8.1.1) avec SDK 33 et un émulateur/appareil API 21+.
- Node.js 18+ pour la cible Kotlin/JS (`browserDevelopmentRun`).
- Navigateur Chromium/Firefox récent pour la SPA Kotlin/JS et une machine Windows/macOS/Linux pour l’application Swing.

## Architecture du monorepo
- `billing-domain` : cœur métier Kotlin/JVM.
  - Kotlinx Serialization 1.5.1, Coroutines 1.7.3, kotlinx-datetime 0.4.1.
  - `BillingResult` (data objects Kotlin 1.9) pour homogénéiser `Success`, `Invalid`, `NotFound`, `Deleted`.
  - DSL `issueInvoice { … }` basé sur les context receivers et validations déclaratives (`validate { … }`).
- `billing-api` : serveur REST Netty Ktor 2.3.3.
  - Plugins `Resources`, `ContentNegotiation`, `StatusPages`, `CallLogging`, `CORS`, `OpenAPI`, `SwaggerUI`.
  - Endpoints CRUD `/api/clients`, `/api/products`, `/api/invoices`, `/api/details`, `/api/invoices/{clientId}/quick`, `GET /api/snapshot`, `GET /api/invoices/summary/status`.
  - Gestion centralisée des `BillingResult` avec réponse `ErrorResponse { errors: [...] }`.
- `billing-console` : CLI (kotlinx-cli 0.3.5) utilisant les `BillingResult` pour afficher validations, suppressions et “not found”.
- `billing-desktop` : application Swing (coroutines dispatchées sur `Dispatchers.Swing`) avec onglets Clients/Produits/Factures, formulaires modaux, ajout/suppression de lignes et affichage détaillé enrichi par les erreurs métier.
- `billing-web` : SPA Kotlin/JS IR (kotlinx-html 0.9.1, coroutines 1.7.3, serialization 1.5.1) avec formulaires dynamiques, persistance locale de l’URL de base, conversion des erreurs `ErrorResponse` et raccourci vers Swagger.
- `app` : application Android (compile/target 33, Core KTX 1.10.1, AppCompat 1.6.1, Lifecycle 2.6.1, coroutines-android 1.7.3, Material 1.9.0).
  - Listes réutilisables pour les trois entités, dialogues CRUD, gestion des lignes de facture et affichage multi-erreurs issu de `BillingResult`.
- `history.fr|en|ar.md` : historiques multilingues retraçant les principales migrations (Kotlin 1.0 → 1.9).

## Lancer les applications
> Toutes les commandes Gradle se lancent depuis `c:\GitHub\kotlin`.

- **API REST (Ktor 2.3.3)**
  ```bash
  ./gradlew :billing-api:run
  ```
  Serveur disponible sur `http://localhost:8080`.
  - Santé : `GET /health`, `GET /openapi`, UI Swagger sur `http://localhost:8080/swagger`.
  - CRUD : `GET|POST|PUT|DELETE /api/clients`, `/api/products`, `/api/invoices`, `/api/details`.
  - Fonctions avancées : `GET /api/snapshot`, `GET /api/invoices/summary/status`, `POST /api/invoices/{clientId}/quick`.

- **Client Web Kotlin/JS**
  ```bash
  ./gradlew :billing-web:browserDevelopmentRun
  ```
  Interface sur `http://localhost:8081` : sélection de la base API, formulaires CRUD complets, gestion des détails, affichage des erreurs `BillingResult` et raccourci Swagger.

- **Console Kotlin**
  ```bash
  ./gradlew :billing-console:run --args="client-crud --action CREATE --name \"Client Demo\" --email demo@example.com"
  ./gradlew :billing-console:run --args="detail-crud --action CREATE --invoice <ID> --product <PID> --qty 2 --price 49.9"
  ```
  Sous-commandes : `clients`, `client-crud`, `products`, `product-crud`, `invoices`, `invoice-update`, `invoice-delete`, `invoice-details`, `detail-crud`, `create-invoice`, `summary`.

- **Desktop Swing**
  ```bash
  ./gradlew :billing-desktop:run
  ```
  Onglets interactifs, création de factures via le DSL partagé, ajout/suppression de lignes et affichage détaillé des validations.

- **Android**
  Ouvrir `app/` dans Android Studio Hedgehog+, synchroniser puis déployer sur un appareil/API 21+. Utiliser `http://10.0.2.2:8080` pour l’émulateur, sélectionner le mode (clients/produits/factures) et exécuter les dialogues CRUD.

## Nouveautés Kotlin 1.9
- Adoption Kotlin 1.9.10 et Java 17 sur tous les modules (AGP 8.1.1, Gradle 8+, wrapper mis à jour).
- `BillingResult` (data objects) et validations contextuelles partagées, consommés par chaque application (API, CLI, desktop, web, Android).
- Ktor 2.3.3 + Swagger/OpenAPI intégrés, réponses API unifiées (`ErrorResponse.errors`).
- Kotlin/JS mis à niveau (kotlinx-html 0.9.1, coroutines 1.7.3, serialization 1.5.1) avec gestion multi-erreurs côté navigateur.
- Console et desktop Swing modernisés pour refléter les validations du domaine et présenter les messages humains.
- Android : migration vers AGP 8.1.1, Core KTX 1.10.1, Material 1.9.0 et prise en charge des réponses `ErrorResponse`.

## Validation fonctionnelle recommandée
1. Lancer `./gradlew :billing-api:run`.
2. Créer un produit : `./gradlew :billing-console:run --args="product-crud --action CREATE --name \"Service\" --price 120"`.
3. Créer un client via la CLI, la webapp ou l’application Android.
4. Générer une facture (Desktop ou CLI `create-invoice`) puis ajouter une ligne via la webapp ou l’UI desktop.
5. Supprimer une ligne (`detail-crud` CLI ou webapp) et vérifier la mise à jour automatique des totaux.
6. Consulter `http://localhost:8080/swagger` et `http://localhost:8081` pour valider les scénarios complets.
