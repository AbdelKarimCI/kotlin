# Suite d'applications Kotlin pour la facturation

Cette evolution porte le depot sur Kotlin 1.7.0 et met en avant une suite d'applications coherentes autour d'un module de domaine unique : API REST Ktor 2.0, client web Kotlin/JS typé, application desktop Swing, CLI interactive et application Android. Les operations CRUD complètes couvrent `Client`, `Product`, `Invoice` et `InvoiceDetail`, enrichies d'un DSL Kotlin utilisant les context receivers pour generer des factures.

## Prerequis
- JDK 11 (Android Gradle Plugin 7.2.x et applications JVM).
- Gradle 7.4+ (Android Studio Chipmunk 2021.2.1 ou IntelliJ IDEA 2022.1 gere automatiquement la version).
- Android Studio Chipmunk (ou plus recent) avec SDK Android 32 et emulateur/appareil API >= 21.
- Node.js 16+ pour la cible Kotlin/JS (`browserDevelopmentRun`).
- Navigateurs Chromium/Firefox recents pour la SPA Kotlin/JS et un poste Windows/macOS/Linux pour l'application Swing.

## Architecture du monorepo
- `billing-domain` : coeur metier Kotlin/JVM.  
  - Kotlinx Serialization 1.3.3, Coroutines 1.6.2 et kotlinx-datetime 0.3.2.  
  - Repository memoire synchronise (`Mutex` + `Flow`).  
  - DSL `InvoiceDraftBuilder` supportant context receivers (`issueInvoice { ... }`) pour illustrer Kotlin 1.7.
- `billing-api` : serveur REST Netty base sur Ktor 2.0.2.  
  - Plugins `Resources`, `ContentNegotiation`, `StatusPages`, `CORS`, `CallLogging`.  
  - Endpoints CRUD classiques (`/api/clients`, `/api/products`, `/api/invoices`) et endpoint `POST /api/invoices/{clientId}/quick` exploitant le DSL Kotlin.  
  - Logback 1.2.11.
- `billing-console` : CLI Kotlin (kotlinx-cli 0.3.5) integrant le DSL `issueInvoice`, resume par statut et options `--currency`, `--line produit:quantite[:remise]`.
- `billing-desktop` : UI Swing reactive (`Dispatchers.Swing`) avec resume en temps reel et creation de factures via le DSL (21 jours d'echeance par defaut).
- `billing-web` : front Kotlin/JS (IR) utilisant kotlinx-html 0.8.0, kotlinx-coroutines 1.6.2 et kotlinx-serialization 1.3.3 pour consommer typed JSON (clients, produits, factures, resume).  
- `app` : application Android (compile/target SDK 32, Core KTX 1.8.0, AppCompat 1.4.2, Lifecycle 2.5.0, coroutines-android 1.6.2). L'ecran principal gère le CRUD client et affiche le resume des factures via la nouvelle API.
- `history.fr|en|ar.md` : historique francais/anglais/arabe mis a jour avec la revision Kotlin 1.7.0.

## Lancer les applications

> Toutes les commandes Gradle ci-dessous se lancent depuis la racine (`c:\GitHub\kotlin`).

- **API REST (Ktor 2.0)**  
  `./gradlew :billing-api:run`  
  Serveur sur `http://localhost:8080`. Endpoints principaux :  
  - `GET /health` (etat)  
  - `GET/POST/PUT/DELETE /api/clients`, `/api/products`, `/api/invoices`  
  - `POST /api/invoices/{clientId}/quick` (creation rapid via DSL)  
  - `GET /api/invoices/summary/status` (regroupement par statut)

- **Client Web Kotlin/JS**  
  `./gradlew :billing-web:browserDevelopmentRun`  
  Serveur webpack sur `http://localhost:8081`. L'UI fournit : test de sante, listes clients/produits/factures et resume typé.  

- **Console Kotlin**  
  `./gradlew :billing-console:run --args="create-invoice --client <ID> --line <produit>:2:0.1 --currency EUR"`  
  Commandes disponibles : `clients`, `products`, `invoices`, `summary`, `create-invoice`.

- **Desktop Swing**  
  `./gradlew :billing-desktop:run`  
  Onglets clients/produits/factures avec resume instantane et creation d'une facture demo parametree (`dueInDays(21)`).

- **Android**  
  Ouvrir `app/` dans Android Studio Chipmunk, synchroniser Gradle (AGP 7.2.1, Kotlin 1.7.0), lancer sur emulateur/appareil API 21+. Saisir `http://10.0.2.2:8080` dans la barre d'URL et exploiter le CRUD client + bouton « Afficher resume ».

- **Tests rapides**  
  1. Demarrer `:billing-api:run`.  
  2. Depuis la console : `./gradlew :billing-console:run --args="summary"`.  
  3. Naviguer sur `http://localhost:8081` pour verifier les listes et le resume (Kotlin/JS).  
  4. Utiliser l'application desktop ou Android pour valider la coherence des donnees.  

## Nouveautes Kotlin 1.7 mises en oeuvre
- **Context receivers (Apercu 1.7)** : DSL `issueInvoice { ... }` partage entre API, CLI et Desktop pour decrire une facture (lignes, notes, echeances, devise).  
- **Ktor 2.0.2** : nouvelle API Resources, pipeline plugin unique, serialisation Kotlinx JSON.  
- **kotlinx-datetime** : gestion des dates dans le repository en memoire (Clock/System + TimeZone) sans `java.time` sur Android.  
- **Coroutines 1.6.2** : `Dispatchers.Swing`, `MainScope` Kotlin/JS, cancellation structuree.  
- **kotlinx-serialization 1.3.3** : typage de l'UI web, transport JSON partage entre modules.  
- **Ecosysteme** : AndroidX Core KTX 1.8.0, Lifecycle 2.5.0, desugaring 1.1.6, Logback 1.2.11, kotlinx-cli 0.3.5, kotlinx-html 0.8.0.

## Validation fonctionnelle
1. `./gradlew :billing-api:run` pour lancer l'API.
2. Console : `./gradlew :billing-console:run --args="create-invoice --client <ID> --line <produit>:1"` puis `--args="summary"` pour valider le DSL.
3. Web : `./gradlew :billing-web:browserDevelopmentRun` et acceder a `http://localhost:8081`.
4. Desktop : `./gradlew :billing-desktop:run` et utiliser le bouton « Resume » puis « Creer une facture demo ».
5. Android : renseigner l'URL `http://10.0.2.2:8080`, charger les clients et afficher le resume.
