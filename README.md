# Application Android Kotlin pour WebApiApp

Cette version 2021 met a jour le projet vers Kotlin 1.5.10 et l ecosysteme AndroidX disponible au printemps 2021 tout en conservant l integration avec le service .NET `WebApiApp`. L application continue de proposer une interface pour lister, creer, mettre a jour et supprimer des clients.

## Prerequis
- Android Studio 4.2.1 (inclut Gradle 6.7.1 compatible avec l Android Gradle Plugin 4.2.1)
- Plugin Kotlin 1.5.10
- Android SDK 30 (Android 11) et outils de build associes
- Un serveur WebApiApp accessible via HTTP (exemple `http://10.0.2.2:9000`) et, si necessaire, un jeton Bearer valide

## Structure du projet
- `build.gradle` (racine) : configure l Android Gradle Plugin 4.2.1, Kotlin 1.5.10 et les depots `google()`, `mavenCentral()` (avec `jcenter()` en lecture seule).
- `gradle.properties` : active AndroidX/Jetifier, impose le style de code Kotlin officiel et augmente les `JvmArgs` Gradle.
- `app/build.gradle` : module Android principal (compile/target SDK 30, minSdk 21, ViewBinding active, dependances `core-ktx:1.5.0`, `appcompat:1.3.0`, `lifecycle-runtime-ktx:2.3.1`, `kotlinx-coroutines-android:1.5.0`).
- `app/src/main/java/com/example/webapi/` : sources Kotlin (`MainActivity`, `WebApiClient`).
  - `MainActivity` s appuie sur ViewBinding (`ActivityMainBinding`) et `lifecycleScope` pour piloter les coroutines.
  - `WebApiClient` encapsule les appels HTTP `HttpURLConnection` et exploite un `value class` Kotlin pour manipuler les reponses JSON.
- `app/src/main/res/layout/activity_main.xml` : interface utilisateur.

## Mise en route
1. Ouvrez le projet avec Android Studio 4.2.1 (ou plus recent, tout en restant compatible Kotlin 1.5.10).
2. Installez via le SDK Manager la plateforme Android 30 et ses outils de build.
3. Synchronisez Gradle pour recuperer les dependances AndroidX, `kotlinx-coroutines-android:1.5.0` et Kotlin 1.5.10.
4. Lancez l application sur un emulateur ou un appareil Android (API 21 minimum).

## Utilisation
- Saisissez l URL du service (`http://10.0.2.2:9000` depuis l emulateur) et, si besoin, un jeton Bearer.
- Appuyez sur `Actualiser` pour charger les clients exposes par `/api/clients`.
- Touchez un client pour pre-remplir le formulaire et le modifier ou le supprimer.
- Renseignez identifiant, nom et email pour creer un client.

## Nouveautes Kotlin 1.5 exploitees
- Adoption de Kotlin 1.5.10 et de la Stdlib 1.5 (`buildList`, `Result` API modernisee).
- `JsonString` devient un `@JvmInline value class` afin de typer les reponses JSON sans surcout et de centraliser les helpers (`asJsonArray`, `takeUnlessBlank`).
- Mise a jour des coroutines vers `kotlinx-coroutines-android:1.5.0` pour beneficier des annulations cooperatives et de l API `Flow` modernisee.
- Dependances AndroidX mises a jour (Core KTX 1.5.0, AppCompat 1.3.0, Lifecycle 2.3.1) garantissant la compatibilite Android 11.

## Details techniques
- `WebApiClient` repose sur `HttpURLConnection`/`org.json`, ce qui evite toute dependance tierce.
- `Dispatchers.IO` isole les appels reseau tandis que `lifecycleScope` assure l annulation automatique en fin de cycle de vie.
- La liste des clients reste fondee sur `ListView`/`ArrayAdapter`, composants assures d etre disponibles en 2021.

## Tests
Validez l application en :
1. Demarrant `WebApiApp` localement ou sur un hote accessible.
2. Lancant l application sur un appareil/emulateur API 21+.
3. Verifiant les operations CRUD (`Creer`, `Actualiser`, `Mettre a jour`, `Supprimer`) et l affichage/rafraichissement de la liste.
