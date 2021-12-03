# Suite d'applications Kotlin pour la facturation (2021)

Cette mise a jour porte le depot sur Kotlin 1.6.0 (limite chronologique 02/12/2021) et transforme l ancien client Android en une suite d applications Kotlin couvrant les principaux cas d usage d un systeme de facturation : API REST, client web Kotlin/JS, interface desktop, console interactive et application Android. Toutes les briques partagent un module de domaine commun qui expose les operations CRUD completes sur les entites `Client`, `Produit`, `Facture` et `DetailFacture`.

## Prerequis
- JDK 11 (necessaire pour l Android Gradle Plugin 7.0.4 et les applications JVM).
- Gradle 7.0.x (Android Studio Arctic Fox 2020.3.1+ configure automatiquement l outil). Les scripts restent en Groovy pour rester coherents avec 2021.
- Android Studio Arctic Fox (2020.3.1) ou plus recent compatible Kotlin 1.6.0, SDK Android 31, emulateur/API >= 21.
- Node.js 14+ pour executer la cible Kotlin/JS en mode navigateur (`browserDevelopmentRun`).
- (Optionnel) Un navigateur moderne pour la SPA Kotlin/JS et une plateforme desktop (Windows/macOS/Linux) pour l application Swing.

## Architecture du monorepo
- `billing-domain` : module JVM Kotlin pur. Il contient les data classes `Client`, `Product`, `Invoice`, `InvoiceDetail`, les interfaces de repository, l implementation en memoire (`InMemoryBillingRepository`), le service applicatif et des jeux de donnees de demonstration. Kotlinx Serialization 1.3.1 et Coroutines 1.5.2 sont utilises pour exposer une API reactive (`Flow`) et des DTO serialisables.
- `billing-api` : serveur REST Ktor 1.6.4 (Netty). Il expose les routes `/api/clients`, `/api/products`, `/api/invoices`, `.../summary/status`, gere la negotiation JSON (kotlinx-serialization), CORS et la journalisation via Logback 1.2.7.
- `billing-console` : outil CLI Kotlin/JVM base sur `kotlinx-cli`. Il liste les donnees, resume les factures et genere une facture a partir d arguments (`--client`, `--line produitId:quantite[:remise]`).
- `billing-desktop` : application Swing Kotlin utilisant `Dispatchers.Swing` (coroutines 1.5.2) pour rafraichir les listes (clients, produits, factures) et creer des factures d exemple depuis l interface.
- `billing-web` : frontend Kotlin/JS (IR) utilisant `kotlinx-html-js` et `window.fetch` pour dialoguer avec l API Ktor. Il affiche etat de sante, listes clients/produits/factures et stocke l URL de l API dans `localStorage`.
- `app` : application Android (minSdk 21, target/compile SDK 31, core library desugaring active). L ecran principal consomme directement l API Kotlin mise a jour pour gerer le schema JSON `Client` (nom complet, email, adresse optionnelle) via `HttpURLConnection`.
- `history.*` / `README.md` : documentation francaise, anglaise et arabe mise a niveau pour contextualiser l evolution jusqu a Kotlin 1.6.0.

## Lancer les applications

> Toutes les commandes Gradle sont a executer depuis la racine du depot.

- **API REST**  
  `./gradlew :billing-api:run`  
  Le serveur Netty ecoute sur `http://localhost:8080`. Les routes acceptent/retournent des `Client`, `Product`, `Invoice` et gerent la creation/mise a jour/suppression. L endpoint `/health` renseigne l etat pour le frontend web.

- **Client web Kotlin/JS**  
  `./gradlew :billing-web:browserDevelopmentRun`  
  Ouvre un serveur de dev sur `http://localhost:8081`. Renseignez la base API (par defaut `http://localhost:8080`), testez la connexion puis chargez clients/produits/factures.

- **Console interactive**  
  `./gradlew :billing-console:run --args="clients"`  
  Commandes disponibles : `clients`, `products`, `invoices`, `summary`, `create-invoice --client <id> --line <produit:quantite[:remise]>`.

- **Application desktop Swing**  
  `./gradlew :billing-desktop:run`  
  Fenetre Kotlin affiche les listes et permet de generer une facture pour un client et un produit au hasard.

- **Application Android**  
  Ouvrir le module `app/` dans Android Studio, synchroniser Gradle puis lancer `app` sur un emulateur ou appareil API 21+. L ecran consomme directement l API Kotlin (URL par defaut `http://10.0.2.2:8080`) et gere le CRUD client.

- **Tests et verification rapide**  
  Chaque module s appuie sur `BillingService` et beneficie d un jeu de donnees en memoire. Pour un test complet : demarrer `:billing-api:run`, lancer le frontend web, le desktop et la console pour constater la synchronisation des donnees.

## Points saillants Kotlin 1.6 (<= 02/12/2021)
- Kotlin 1.6.0 pour toutes les cibles JVM/Android/JS et Kotlinx Serialization 1.3.1 pour partager les DTO entre l API et le domaine.
- Coroutines 1.5.2 (`Flow`, `Dispatchers.Swing`, `withContext(IO)`) pour orchestrer operations reseau et UI (Android, Swing, CLI).
- `@JvmInline value class` (`JsonString`) conserve la compatibilite avec l ancien client Android tout en profitant des optimisations Kotlin 1.6.
- Multitude de frameworks 2021 : Ktor 1.6.4, kotlinx-cli 0.3.4, Kotlin/JS IR + kotlinx-html 0.7.3, Logback 1.2.7.
- Support Android modernise : AGP 7.0.4, Core KTX 1.7.0, AppCompat 1.4.0, Lifecycle 2.4.0, coroutines-android 1.5.2, desugaring Java 11 pour `java.time`.

## Validation fonctionnelle
1. `./gradlew :billing-api:run` pour lancer l API.
2. Executer au choix la console (`:billing-console:run --args="summary"`), l UI web (`:billing-web:browserDevelopmentRun`) ou le desktop (`:billing-desktop:run`) pour consommer les endpoints CRUD.
3. Sur Android, parametrer `http://10.0.2.2:8080` puis tester les operations clients.
4. Optionnel : verifier les snapshots exposes par `BillingService.snapshot()` (console `summary`) ou l endpoint `/api/invoices/summary/status`.
