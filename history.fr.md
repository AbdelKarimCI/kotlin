# Historique du depot

Ce document restitue, pour chaque commit du depot `kotlin`, le contenu du README tel qu il existait a cette revision.

## 2024-11-30 | kotlin-2.1

### Suite d applications Kotlin pour la facturation
Alignement Kotlin 2.1.0, Gradle 8.10, AGP 8.7.2 et bibliotheques de novembre 2024. Ajout d un flux de transition de statut (`InvoiceStatusChange`), du endpoint `PATCH /api/invoices/{id}/status` et des tests de validation associes.

#### Prerequis
- JDK 17 (JAVA_HOME), Gradle 8.10 ou Android Studio Koala/Ladybug recent.
- Android Studio Koala/Ladybug (AGP 8.7.2) + SDK 34, cible API 21.
- Node.js 20+ pour Kotlin/JS, navigateur Chromium/Firefox recent.

#### Structure du projet
- `billing-domain` : serialization 1.7.2, coroutines 1.9.0, datetime 0.6.1, `InvoiceStatusChange` et tests Kotlin.
- `billing-api` : Ktor 2.3.10 expose CRUD + snapshot + resume + `PATCH /api/invoices/{id}/status`.
- `billing-console` : sous-commandes CRUD + `invoice-update` detectant les changements de statut.
- `billing-desktop` : dialogues Swing avec transition de statut directe.
- `billing-web` : bouton « Mettre a jour statut » sur la SPA Kotlin/JS.
- `app` Android : spinner `InvoiceStatus`, dependances Core 1.15.0, Lifecycle 2.8.4, Activity 1.9.2.

#### Applications et commandes
- API : `./gradlew :billing-api:run` -> `http://localhost:8080` (Swagger, CRUD, snapshot, resume, patch statut).
- Web : `./gradlew :billing-web:browserDevelopmentRun` -> `http://localhost:8081` (CRUD + statut).
- Console : `./gradlew :billing-console:run --args="invoice-update --id <ID> --status PAID"` plus CRUD/detail classiques.
- Desktop : `./gradlew :billing-desktop:run` (onglets + bouton changement de statut).
- Android : ouvrir `app/`, utiliser `http://10.0.2.2:8080`, spinner de statut disponible.

#### Nouveautes Kotlin 2.1 exploitees
- Kotlin 2.1.0, Gradle 8.10, AGP 8.7.2, Ktor 2.3.10, serialization 1.7.2, coroutines 1.9.0.
- Nouveau service `updateInvoiceStatus` (validations, tests) consomme par toutes les applications.
- Documentation et historiques mis a jour (prerequis, commandes, tutoriel de validation).
- Builds necessitent `JAVA_HOME` (Java 17).

## 2024-07-25 | kotlin-2.0

### Suite d applications Kotlin pour la facturation
Migration vers Kotlin 2.0.0, Gradle 8.7, Android Gradle Plugin 8.5.0 et bibliotheques 2024-07. Les validations `BillingResult`, le DSL `issueInvoice` et le resume par statut couvrent toutes les applications (API, web, console, desktop, Android).

#### Prerequis
- JDK 17 (JAVA_HOME configure), Gradle 8.7 ou Android Studio Koala Feature Drop.
- Android Studio Koala (AGP 8.5.0) avec SDK 34 et cible API 21 minimum.
- Node.js 18+ pour la cible Kotlin/JS et navigateur Chromium/Firefox recent.

#### Structure du projet
- `billing-domain` : Serialization 1.6.3, Coroutines 1.8.1, kotlinx-datetime 0.5.0, DSL `issueInvoice`, resume base sur `InvoiceStatus.entries`.
- `billing-api` : Ktor 2.3.7 (Resources, ContentNegotiation, StatusPages, CORS, CallLogging, OpenAPI, SwaggerUI) expose les endpoints CRUD, le snapshot, le resume et la creation rapide.
- `billing-console` : CLI kotlinx-cli 0.3.6 avec sous-commandes CRUD/detail et integration `BillingResult`.
- `billing-desktop` : Swing + coroutines 1.8.1, onglets Clients/Produits/Factures, edition des lignes de facture.
- `billing-web` : Kotlin/JS IR (kotlinx-html 0.11.0, serialization 1.6.3, coroutines 1.8.1) avec formulaires CRUD et rendu des erreurs API.
- `app` : Android compile/target 34, Core KTX 1.13.1, AppCompat 1.7.0, Lifecycle 2.8.2, Activity KTX 1.9.0, Material 1.12.0, coroutines-android 1.8.1.

#### Applications et commandes
- API : `./gradlew :billing-api:run` -> `http://localhost:8080` (`/health`, `/openapi`, `/swagger`, CRUD, snapshot, summary, creation rapide).
- Web : `./gradlew :billing-web:browserDevelopmentRun` -> `http://localhost:8081`.
- Console : `./gradlew :billing-console:run --args=\"create-invoice ...\"`, `client-crud`, `detail-crud`, etc.
- Desktop : `./gradlew :billing-desktop:run` (onglets, lignes, validations).
- Android : ouvrir `app/` dans Android Studio Koala+, utiliser `http://10.0.2.2:8080`.

#### Nouveautes Kotlin 2.0 exploitees
- Kotlin 2.0.0 (compilateur K2), AGP 8.5.0, wrapper Gradle 8.7 versionne.
- Bibliotheques mises a jour : Ktor 2.3.7, kotlinx-serialization 1.6.3, coroutines 1.8.1, kotlinx-datetime 0.5.0, kotlinx-cli 0.3.6, kotlinx-html 0.11.0, Material 1.12.0.
- Resume `InvoiceStatus.entries` garantissant la couverture de tous les statuts meme sans donnees.
- Documentation actualisee (Prerequis, commandes, validations partagees).

#### Validation
1. Demarrer `./gradlew :billing-api:run` et verifier `/health`.
2. Creer produit et client via la CLI ou la webapp.
3. Generer une facture (Desktop ou CLI) puis gerer les lignes via web/desktop/CLI.
4. Supprimer une ligne et constater la mise a jour des totaux et du resume.
5. Consulter Swagger et la SPA pour couvrir le parcours utilisateur.

## 2023-08-28 | kotlin-1.9

### Suite d applications Kotlin pour la facturation
Mise a jour vers Kotlin 1.9.10, Java 17, Gradle 8 et Android Gradle Plugin 8.1.1. Introduit la hierarchie partagee `BillingResult` pour unifier les validations et la gestion des erreurs sur l API REST, la SPA web, la CLI, l application desktop et Android.

#### Prerequis
- JDK 17 (necessaire pour Gradle 8, Ktor, Swing et AGP 8.1.x).
- Gradle 8.x ou Android Studio Hedgehog/Giraffe avec wrapper fourni.
- Android Studio Hedgehog avec SDK 33 et cible API 21 minimum.
- Node.js 18+ pour la cible Kotlin/JS.
- Navigateur Chromium/Firefox recent pour la SPA Kotlin/JS.

#### Structure du projet
- `billing-domain` : Kotlinx Serialization 1.5.1, Coroutines 1.7.3, kotlinx-datetime 0.4.1, data objects `BillingResult`, helpers declaratifs `validate { ... }` et DSL a context receivers `issueInvoice { ... }`.
- `billing-api` : Ktor 2.3.3 (Resources, ContentNegotiation, StatusPages, CORS, CallLogging, OpenAPI, SwaggerUI) expose les endpoints CRUD pour clients, produits, factures et details, ainsi que `/api/snapshot`, `/api/invoices/summary/status` et la creation rapide.
- `billing-console` : commandes `kotlinx-cli` 0.3.5 qui remontent les validations partagees et affichent les erreurs `BillingResult` sur les flux CRUD et detail.
- `billing-desktop` : UI Swing avec onglets par entite, formulaires modaux, gestion des lignes de facture et retours de validation bases sur `BillingResult`.
- `billing-web` : SPA Kotlin/JS IR (kotlinx-html 0.9.1, coroutines 1.7.3, serialization 1.5.1) offrant formulaires CRUD, memoire de l URL de base, raccourci Swagger et rendu des listes d erreurs API.
- `app` : module Android (compile/target 33, Core KTX 1.10.1, AppCompat 1.6.1, Lifecycle 2.6.1, Material 1.9.0, coroutines-android 1.7.3) avec listes reutilisables, boites de dialogue CRUD et flux de lignes de facture relies aux validations partagees.

#### Applications et commandes
- API : `./gradlew :billing-api:run` -> `http://localhost:8080` (`/api/health`, `/openapi`, UI Swagger `/swagger`, CRUD complet + snapshot/summary et facture rapide).
- Web : `./gradlew :billing-web:browserDevelopmentRun` -> `http://localhost:8081` (formulaires CRUD, gestion des details, affichage des erreurs, raccourci Swagger).
- Console : `./gradlew :billing-console:run --args="client-crud --action CREATE --name \"Client Demo\" --email demo@example.com"` ainsi que `detail-crud`, `create-invoice`, `summary`, etc.
- Desktop : `./gradlew :billing-desktop:run` pour gerer clients/produits/factures, modifier les lignes et consulter les validations.
- Android : ouvrir `app/` dans Android Studio Hedgehog+, configurer `http://10.0.2.2:8080`, basculer entre clients/produits/factures et utiliser les boites de dialogue CRUD.

#### Nouveautes Kotlin 1.9 exploitees
- Kotlin 1.9.10 et Java 17 sur tous les modules avec AGP 8.1.1 et wrapper Gradle 8.
- Data objects `BillingResult` et DSL de validation typee consommes par chaque application.
- Ktor 2.3.3 avec integration OpenAPI/Swagger et payloads unifies `ErrorResponse.errors`.
- Stack Kotlin/JS a jour (kotlinx-html 0.9.1, serialization 1.5.1, coroutines 1.7.3) et rendu multi-erreurs dans le navigateur.
- Console et desktop alignes sur les validations partagees ; Android migre vers Material 1.9.0 et les dernieres dependances AndroidX.

#### Validation
1. Lancer `./gradlew :billing-api:run`.
2. Creer un produit via `product-crud`, puis un client (CLI, web ou Android).
3. Emettre une facture (`create-invoice` ou desktop) et ajouter des lignes via web ou desktop.
4. Supprimer une ligne (`detail-crud` ou web) et verifier la mise a jour automatique des totaux.
5. Consulter `http://localhost:8080/swagger` et `http://localhost:8081` pour valider le parcours complet.

## 2023-01-30 | kotlin-1.8

### Suite d'applications Kotlin pour la facturation
Migration vers Kotlin 1.8.0, Ktor 2.2.2, Android Gradle Plugin 7.4.0 et nouvelles fonctionnalites CRUD (API de lignes, formulaires web/desktop/Android, CLI elargie).

#### Prerequis
- JDK 11, Gradle 7.4 / Android Studio Flamingo.
- Android SDK 33 (API 21 mini), Node.js 16+ pour Kotlin/JS.

#### Structure du projet
- `billing-domain` : Serialization 1.4.1, Coroutines 1.6.4, kotlinx-datetime 0.4.0, repository + DSL `issueInvoice`.
- `billing-api` : Ktor 2.2.2, endpoints `/api/clients`, `/api/products`, `/api/invoices`, `/api/details`, `GET /api/snapshot`, plugins CORS/StatusPages.
- `billing-console` : sous-commandes CRUD (`client-crud`, `product-crud`, `invoice-update`, `detail-crud`), usage de `enumEntries()` et `InvoiceStatus.entries`.
- `billing-desktop` : onglets Swing avec formulaires modaux (clients, produits, factures, lignes) et resume en temps reel.
- `billing-web` : SPA Kotlin/JS IR (kotlinx-html 0.8.0, coroutines 1.6.4, serialization 1.4.1) avec formulaires CRUD et `fetch` JSON.
- `app` : Android compile/target 33 (Core KTX 1.9.0, AppCompat 1.6.0, Lifecycle 2.5.1, coroutines-android 1.6.4) avec modes Clients/Produits/Factures et dialogues CRUD.

#### Applications et commandes
- API : `./gradlew :billing-api:run` -> `http://localhost:8080` (`/api/details`, `/api/invoices/summary/status`, `/api/snapshot`).
- Web : `./gradlew :billing-web:browserDevelopmentRun` (tests de sante + formulaires).
- Console : `./gradlew :billing-console:run --args="client-crud --action CREATE --name Demo --email demo@example.com"`.
- Desktop : `./gradlew :billing-desktop:run` (boutons Rafraichir, Ajouter, Mettre a jour, Ajouter ligne, Supprimer ligne).
- Android : base URL `http://10.0.2.2:8080`, boutons de mode et boites de dialogue CRUD.

#### Nouveautes Kotlin 1.8 exploitees
- Context receivers stables dans le DSL `issueInvoice`.
- `enumEntries()` et `Enum.entries` dans la CLI/desktop.
- Ktor 2.2.2, kotlinx-datetime 0.4.0, serialization 1.4.1, coroutines 1.6.4.
- `LocalDate` (desugaring) pour Android, `MutableStateFlow` et recalcul automatique des totaux.

#### Validation
1. Lancer `:billing-api:run`.
2. `detail-crud` (CLI) pour ajouter une ligne puis `summary`.
3. `browserDevelopmentRun` pour verifier les formulaires web.
4. Desktop Swing : creation/suppression de lignes.
5. Application Android : modes Produits/Factures et dialogues CRUD.

## 2022-06-15 | kotlin-1.7

### Suite d'applications Kotlin pour la facturation
Migration vers Kotlin 1.7.0, Android Gradle Plugin 7.2.1 et adoption de Ktor 2.0.2. Ajout d un DSL `issueInvoice` base sur les context receivers pour illustrer les nouveautes du langage.

#### Prerequis
- JDK 11, Gradle 7.4 / Android Studio Chipmunk 2021.2.1.
- Android SDK 32, emulateur ou terminal API 21 minimum.
- Node.js 16+ pour Kotlin/JS.

#### Structure du projet
- `billing-domain` : Kotlinx Serialization 1.3.3, Coroutines 1.6.2, kotlinx-datetime 0.3.2 et DSL de facturation.
- `billing-api` : Ktor 2.0.2 (Netty, Resources, ContentNegotiation JSON, CORS, Logback 1.2.11) + endpoint `POST /api/invoices/{clientId}/quick`.
- `billing-console` : CLI `kotlinx-cli` 0.3.5 utilisant `issueInvoice`.
- `billing-desktop` : Swing + resume dynamique (coroutines 1.6.2, `Dispatchers.Swing`).
- `billing-web` : Kotlin/JS IR, kotlinx-html 0.8.0, kotlinx-serialization 1.3.3 pour consommer l API typée.
- `app` : Android SDK 32 (Core KTX 1.8.0, AppCompat 1.4.2, Lifecycle 2.5.0, coroutines-android 1.6.2) avec bouton « Afficher resume ».

#### Applications et commandes
- API : `./gradlew :billing-api:run` (Ktor 2.0.2).
- Web : `./gradlew :billing-web:browserDevelopmentRun` (listes + resume).
- Console : `./gradlew :billing-console:run --args="create-invoice ..."` (DSL context receiver).
- Desktop : `./gradlew :billing-desktop:run` (resume et facture demo).
- Android : URL `http://10.0.2.2:8080`, CRUD client + resume.

#### Nouveautes Kotlin 1.7 exploitees
- Context receivers (aperçu) : DSL `issueInvoice`.
- Ktor 2.0.2, kotlinx-datetime 0.3.2, kotlinx-serialization 1.3.3, coroutines 1.6.2.
- Mise a jour de l ecosysteme AndroidX (Core KTX 1.8.0, Lifecycle 2.5.0).

#### Validation
1. Lancer `:billing-api:run`.
2. Console `create-invoice` puis `summary`.
3. Ouvrir la SPA Kotlin/JS (`browserDevelopmentRun`) et l application desktop pour verifier resume et creation rapide.
4. Tester le bouton « Afficher resume » sur Android.

## 2021-12-02 | kotlin-1.6

### Suite d'applications Kotlin pour la facturation
Evolution majeure : Kotlin 1.6.0, Android Gradle Plugin 7.0.4 et transformation du projet en monorepo multi-applications (API Ktor, Kotlin/JS, desktop Swing, CLI et Android) autour d un module de domaine commun.

#### Prerequis
- JDK 11, Gradle 7.0.x / Android Studio Arctic Fox (2020.3.1).
- Android SDK 31, emulateur ou appareil API 21 minimum.
- Node.js 14+ pour Kotlin/JS.

#### Structure du projet
- `billing-domain` : modele metier (Clients/Produits/Factures), repository en memoire, `BillingService`, Kotlinx Serialization 1.3.1, Coroutines 1.5.2.
- `billing-api` : serveur REST Ktor 1.6.4 (Netty, ContentNegotiation JSON, CORS, Logback).
- `billing-console` : CLI Kotlin (`kotlinx-cli`) listant/synthetisant les donnees et generant des factures.
- `billing-desktop` : interface Swing reactive (`Dispatchers.Swing`) pour consulter et creer des factures d exemple.
- `billing-web` : frontend Kotlin/JS IR + `kotlinx-html` consommant l API via `fetch`.
- `app` : application Android (SDK 31, Core KTX 1.7.0, AppCompat 1.4.0, Lifecycle 2.4.0, coroutines-android 1.5.2, desugaring Java 11) cible Kotlin 1.6.0.

#### Applications et commandes
- API : `./gradlew :billing-api:run` -> `http://localhost:8080`.
- Console : `./gradlew :billing-console:run --args="clients|products|invoices|summary|create-invoice ..."`.
- Desktop : `./gradlew :billing-desktop:run`.
- Web : `./gradlew :billing-web:browserDevelopmentRun` puis navigateur.
- Android : ouvrir `app` dans Android Studio et lancer l application (base URL `http://10.0.2.2:8080`).

#### Nouveautes Kotlin 1.6 exploitees
- Kotlin 1.6.0, kotlinx-serialization 1.3.1 et coroutines 1.5.2 partagees entre modules.
- `@JvmInline value class` (`JsonString`), `Flow` expose par `BillingRepository.observeInvoices`.
- Ecosysteme (Ktor 1.6.4, kotlinx-cli 0.3.4, kotlinx-html 0.7.3, Logback 1.2.7).

#### Validation
1. Lancer `:billing-api:run`.
2. Interagir avec la console (`summary`), le frontend web ou le desktop pour constater les CRUD complets.
3. Sur Android, tester la gestion des clients (creation/mise a jour/suppression) sur l API Kotlin.

## 2021-05-13 | kotlin-1.5

### Application Android Kotlin pour WebApiApp
Cette revision met le projet a jour vers Kotlin 1.5.10 et l Android Gradle Plugin 4.2.1 tout en conservant la compatibilite avec le service .NET `WebApiApp`.

#### Prerequis
- Android Studio 4.2.1 (Gradle 6.7.1 incluse)
- Plugin Kotlin 1.5.10
- Android SDK 30 (Android 11) et outils de build associes
- Un serveur WebApiApp accessible (par exemple `http://10.0.2.2:9000`) et, si besoin, un jeton Bearer valide

#### Structure du projet
- `build.gradle` (racine) : Android Gradle Plugin 4.2.1, Kotlin 1.5.10 et depots `google()`/`mavenCentral()` (avec `jcenter()` en lecture seule).
- `gradle.properties` : active AndroidX/Jetifier, fixe le style Kotlin officiel et ajuste les arguments JVM Gradle.
- `app/build.gradle` : compile/target SDK 30, minSdk 21, ViewBinding active, dependances `core-ktx:1.5.0`, `appcompat:1.3.0`, `lifecycle-runtime-ktx:2.3.1`, `kotlinx-coroutines-android:1.5.0`.
- `app/src/main/java/com/example/webapi/MainActivity.kt` : Activity ViewBinding + `lifecycleScope`.
- `app/src/main/java/com/example/webapi/WebApiClient.kt` : client HTTP `HttpURLConnection` avec `JsonString` implemente en `@JvmInline value class`.

#### Mise en route
1. Ouvrez le projet avec Android Studio 4.2.1.
2. Installez la plateforme Android 30 et les outils requis depuis le SDK Manager.
3. Synchronisez Gradle pour telecharger AndroidX, Kotlin 1.5.10 et `kotlinx-coroutines-android:1.5.0`.
4. Lancez l application sur un emulateur ou appareil Android (API 21 minimum).

#### Utilisation
- Saisissez l URL du service (`http://10.0.2.2:9000`) et, si necessaire, un jeton Bearer.
- `Actualiser` charge les clients exposes par `/api/clients`.
- Selectionner un client pre-remplit le formulaire pour mise a jour ou suppression.
- Identifiant, nom et email restent requis pour creer un client.

#### Nouveautes Kotlin 1.5 exploitees
- Kotlin 1.5.10 et Stdlib 1.5 (helpers `buildList`, API `Result` modernisee).
- `JsonString` converti en `@JvmInline value class` afin de typer les reponses JSON sans allocation supplementaire.
- Coroutines `kotlinx-coroutines-android:1.5.0` avec annulation cooperative et API `Flow` actualisee.
- Dependances AndroidX a jour (Core KTX 1.5.0, AppCompat 1.3.0, Lifecycle 2.3.1) pour assurer la compatibilite Android 11.

#### Details techniques
- `WebApiClient` continue de s appuyer sur `HttpURLConnection`/`org.json` pour limiter les dependances.
- `Dispatchers.IO` isole les appels reseau, `lifecycleScope` gere l annulation automatique.
- L UI reste fondee sur `ListView`/`ArrayAdapter`, composants disponibles sur toutes les versions visees.

## 2020-09-08 | kotlin-1.4

### Application Android Kotlin pour WebApiApp
Cette revision migre le projet vers Kotlin 1.4.0 et l ecosysteme AndroidX tout en conservant l integration au service .NET `WebApiApp`.

#### Prerequis
- Android Studio 4.0.1 (Gradle 6.1.1 inclus)
- Plugin Kotlin 1.4.0
- Android SDK 30 (Android 11) et outils de build associes
- Un serveur WebApiApp accessible (exemple `http://10.0.2.2:9000`) et, si besoin, un jeton Bearer valide

#### Structure du projet
- `build.gradle` (racine) : plugin Android 4.0.1, Kotlin 1.4.0 et depots `google()`/`jcenter()`/`mavenCentral()`.
- `gradle.properties` : active AndroidX, Jetifier et le style officiel Kotlin.
- `app/build.gradle` : compile/target SDK 30, minSdk 21, ViewBinding, `lifecycle-runtime-ktx:2.2.0` et `kotlinx-coroutines-android:1.3.9`.
- `app/src/main/java/com/example/webapi/MainActivity.kt` : Activity basee sur ViewBinding et `lifecycleScope`.
- `app/src/main/java/com/example/webapi/WebApiClient.kt` : client HTTP `HttpURLConnection`.

#### Mise en route
1. Ouvrez le projet dans Android Studio 4.0.1.
2. Installez via le SDK Manager la plateforme Android 30 et les outils associes.
3. Synchronisez Gradle pour telecharger AndroidX, Kotlin 1.4.0 et `kotlinx-coroutines-android:1.3.9`.
4. Lancez l application sur un emulateur ou un appareil Android (API 21 minimum).

#### Utilisation
- Saisissez l URL du service (`http://10.0.2.2:9000` depuis l emulateur) et, si besoin, un jeton Bearer.
- `Actualiser` charge les clients exposes par `/api/clients`.
- La selection d un client pre-remplit le formulaire pour mise a jour ou suppression.
- Renseignez identifiant, nom et email pour creer un client.

#### Nouveautes Kotlin 1.4 exploitees
- Kotlin 1.4.0, style officiel et compilation Java 8.
- Coroutines stables (`kotlinx-coroutines-android:1.3.9`) pilotees via `lifecycleScope` et `Dispatchers.IO`.
- ViewBinding remplace `findViewById` et exploite les classes generees par l Android Gradle Plugin 4.0.1.
- Extensions KTX (`isVisible`, `core-ktx`) pour rendre le code plus idiomatique.

#### Details techniques
- `WebApiClient` repose sur `HttpURLConnection` et `org.json`.
- `Dispatchers.IO` isole les operations reseau, `lifecycleScope` gere l annulation automatique.
- L interface reste basee sur `ListView`/`ArrayAdapter`, composants disponibles.

## 2017-11-30 | kotlin-1.2

### Application Android Kotlin pour WebApiApp
Cette version adopte Kotlin 1.2.0 tout en respectant les outils disponibles a cette date. L application consomme toujours le service .NET `WebApiApp` et propose une interface pour gerer les clients.

#### Prerequis
- Android Studio 3.0
- Plugin Kotlin 1.2.0
- Android SDK 26 (Android 8.0) et Build Tools 26.0.2
- Un serveur WebApiApp accessible (par exemple `http://10.0.2.2:9000`) et, si besoin, un jeton Bearer valide

#### Structure du projet
- `build.gradle` (racine) : configure le plugin Android 3.0.0 et Kotlin 1.2.0 avec les depots `google()` et `jcenter()`.
- `app/` : module Android principal
  - `app/build.gradle` : applique `com.android.application`, passe aux dependances `implementation` et ajoute `kotlinx-coroutines-android:0.21`
  - `app/src/main/java/com/example/webapi/` : sources Kotlin (`MainActivity`, `WebApiClient`)
  - `app/src/main/res/layout/activity_main.xml` : interface utilisateur

#### Mise en route
1. Ouvrez le projet avec Android Studio 3.0 (Gradle 4.1+ recommande).
2. Installez le SDK 26 et les Build Tools 26.0.2 via le SDK Manager.
3. Synchronisez Gradle pour recuperer Kotlin 1.2.0 et `kotlinx-coroutines-android:0.21`.
4. Lancez l application sur un emulateur ou un appareil Android (API 16 minimum).

#### Utilisation
- Saisissez l URL du service (`http://10.0.2.2:9000` depuis l emulateur) et un jeton Bearer le cas echeant.
- Appuyez sur `Actualiser` pour charger les clients exposes par `/api/clients`.
- Touchez un client pour pre-remplir le formulaire et le modifier ou le supprimer.
- Renseignez identifiant, nom et email pour creer un nouveau client.

#### Nouveautes Kotlin 1.2 exploitees
- Mise a jour vers Kotlin 1.2.0 avec les extensions standard (`takeUnless`, `trimStart`/`trimEnd`) et documentation JSON via `typealias`.
- Adoption des `Dispatchers` de `kotlinx-coroutines` : `Dispatchers.Default` prend en charge les traitements reseau en arriere-plan.
- Utilisation des dependances `implementation` introduites avec l Android Gradle Plugin 3.0.0.

#### Notes techniques
- Les appels HTTP reposent sur `HttpURLConnection` et `org.json`, disponibles nativement sur Android.
- Les coroutines lancees sur le contexte UI sont annulees dans `onDestroy` pour eviter les fuites.
- Les operations reseau s executent sur `Dispatchers.Default`, puis les resultats sont reinjectes dans l UI via `launch(UI)`.

## 2017-03-24 | kotlin-1.1

### Application Android Kotlin pour WebApiApp
Cette application mobile Kotlin a ete mise a jour pour Kotlin 1.1.1. Elle consomme le service .NET `WebApiApp` et fournit une interface permettant de lister, creer, mettre a jour et supprimer des clients.

#### Prerequis
- Android Studio 2.3
- Plugin Kotlin 1.1.1
- Android SDK 25 (Android 7.1) et Build Tools 25.0.2
- Un serveur WebApiApp accessible via HTTP (exemple `http://10.0.2.2:9000`) et, le cas echeant, un jeton Bearer valide

#### Structure du projet
- `build.gradle` (racine) : active le plugin Android 2.3.0 et Kotlin 1.1.1
- `app/` : module Android principal
  - `app/build.gradle` : applique `com.android.application`, active le support des coroutines experimentales et declare `kotlinx-coroutines-android:0.12`
  - `app/src/main/java/com/example/webapi/` : code Kotlin (`MainActivity`, `WebApiClient`)
  - `app/src/main/res/layout/activity_main.xml` : interface utilisateur

#### Mise en route
1. Ouvrez le projet avec Android Studio 2.3 (Gradle 3.3+ requis).
2. Installez le SDK 25 et les Build Tools 25.0.2 via le SDK Manager.
3. Synchronisez Gradle afin de recuperer Kotlin 1.1.1 et `kotlinx-coroutines`.
4. Lancez l application sur un emulateur ou un appareil Android (API 16 minimum).

#### Utilisation
- Saisissez l URL du service (`http://10.0.2.2:9000` depuis l emulateur) et, si besoin, un jeton Bearer (`--token` n est plus necessaire, il suffit de remplir le champ).
- Appuyez sur `Actualiser` pour recuperer les clients exposes par `/api/clients`.
- Touchez un client pour pre-remplir le formulaire et utiliser `Mettre a jour` ou `Supprimer`.
- Renseignez identifiant, nom et email afin d ajouter un client via `Creer`.

#### Nouveautes Kotlin 1.1 exploitees
- Coroutines experimentales (`kotlinx-coroutines-android:0.12`) pour remplacer `AsyncTask` et simplifier l orchestration des appels reseau.
- Fonctions d extension standard `takeIf`/`takeUnless`, `trimStart`/`trimEnd`, `isBlank`, `getOrNull` pour rendre le code plus expressif.
- `typealias` pour documenter la representation JSON.
- Destructuration des `data class` lors de l affichage des elements dans la liste.

#### Details techniques
- Les appels HTTP reposent sur `HttpURLConnection` et `org.json`, solutions disponibles par defaut sur Android.
- Les jobs de coroutines lances sur `UI` sont annules dans `onDestroy` afin d eviter les fuites de contexte.
- `CommonPool` est utilise pour l execution en arriere-plan, puis les resultats sont appliques a l UI via `launch(UI)`.

#### Tests
1. Demarrez `WebApiApp` localement ou sur un hote accessible.
2. Lancez l application sur un appareil/emulateur API 16+.
3. Verifiez les operations CRUD (`Creer`, `Actualiser`, `Mettre a jour`, `Supprimer`) et l affichage de la liste.

## 2016-04-07 | kotlin-1.0

### Application Android Kotlin pour WebApiApp
C est une application mobile Kotlin. Elle consomme le service .NET `WebApiApp` et expose une interface utilisateur pour lister, creer, mettre a jour et supprimer des clients.

#### Prerequis
- Android Studio 2.1 (ou IntelliJ IDEA avec le plugin Android)
- Plugin Kotlin 1.0.1
- Android SDK 23 (Android 6.0) et Build Tools 23.0.3
- Un serveur WebApiApp accessible via HTTP (exemple `http://10.0.2.2:9000`) et un jeton Bearer valide si la securite est activee

#### Structure du projet
- `build.gradle` (racine) : configure Gradle 2.x, le plugin Android 2.1.0 et Kotlin 1.0.1
- `app/` : module Android principal
  - `app/build.gradle` : applique `com.android.application` et `kotlin-android`
  - `app/src/main/java/com/example/webapi/` : code Kotlin, dont `MainActivity` et `WebApiClient`
  - `app/src/main/res/layout/activity_main.xml` : interface utilisateur

#### Mise en route
1. Ouvrez le dossier avec Android Studio 2.1.
2. Verifiez que le SDK 23 et les Build Tools 23.0.3 sont installes.
3. Synchronisez Gradle; le projet attend Gradle 2.10+ (verifie par Android Studio).
4. Lancez l application sur un emulateur ou un appareil Android (API 16 minimum).

#### Utilisation
- Renseignez l URL du service (`http://10.0.2.2:9000` depuis l emulateur) et, si besoin, un jeton Bearer.
- Appuyez sur `Actualiser` pour charger la liste des clients exposes par `/api/clients`.
- Selectionner un client remplit le formulaire. Ajustez les champs puis utilisez `Mettre a jour` ou `Supprimer`.
- Utilisez `Creer` pour ajouter un client (tous les champs sont requis).

#### Details techniques
- Les appels reseau reposent sur `HttpURLConnection`.
- La deserialisation JSON utilise `org.json` (disponible dans le framework Android).
- Les operations reseau s executent dans des `AsyncTask` afin de respecter les contraintes du thread UI.

#### Tests
Les scenarios de test reposent sur l execution de l application sur un appareil/emulateur avec un serveur WebApiApp fonctionnel. Assurez-vous que les routes et DTO de l API restent compatibles (`ClientDto` avec `Identifiant`, `Nom`, `Email`).
