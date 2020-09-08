# Application Android Kotlin pour WebApiApp

Cette version 2020 met a niveau le projet vers Kotlin 1.4.0 et l ecosysteme AndroidX tout en conservant la communication avec le service .NET `WebApiApp`. L application propose toujours une interface pour lister, creer, mettre a jour et supprimer des clients.

## Prerequis
- Android Studio 4.0.1 (inclut Gradle 6.1.1 compatible avec le plugin Android 4.0.1)
- Plugin Kotlin 1.4.0
- Android SDK 30 (Android 11) et outils de build associes
- Un serveur WebApiApp accessible via HTTP (exemple `http://10.0.2.2:9000`) et, si necessaire, un jeton Bearer valide

## Structure du projet
- `build.gradle` (racine) : configure le plugin Android 4.0.1 et Kotlin 1.4.0 avec les depots `google()`, `jcenter()` et `mavenCentral()`.
- `gradle.properties` : active AndroidX/Jetifier, impose le style de code Kotlin officiel et augmente le `JvmArgs` pour Gradle.
- `app/build.gradle` : module Android principal (compile/target SDK 30, minSdk 21, ViewBinding active, dependances `androidx.*`, `lifecycle-runtime-ktx:2.2.0` et `kotlinx-coroutines-android:1.3.9`).
- `app/src/main/java/com/example/webapi/` : sources Kotlin (`MainActivity`, `WebApiClient`).
  - `MainActivity` utilise ViewBinding (`ActivityMainBinding`) et `lifecycleScope` pour piloter les coroutines.
  - `WebApiClient` encapsule les appels HTTP `HttpURLConnection`.
- `app/src/main/res/layout/activity_main.xml` : interface utilisateur.

## Mise en route
1. Ouvrez le projet avec Android Studio 4.0.1 (ou plus recent, en restant compatible Kotlin 1.4.0).
2. Installez via le SDK Manager les plateformes Android 30 et les outils de build requis.
3. Synchronisez Gradle afin de recuperer les dependances AndroidX, `kotlinx-coroutines-android:1.3.9` et Kotlin 1.4.0.
4. Lancez l application sur un emulateur ou un appareil Android (API 21 minimum).

## Utilisation
- Saisissez l URL du service (`http://10.0.2.2:9000` depuis l emulateur) et, si besoin, un jeton Bearer.
- Appuyez sur `Actualiser` pour charger les clients exposes par `/api/clients`.
- Touchez un client pour pre-remplir le formulaire et le modifier ou le supprimer.
- Renseignez identifiant, nom et email pour creer un client.

## Nouveautes Kotlin 1.4 exploitees
- Migration vers Kotlin 1.4.0 avec le style officiel (`kotlin.code.style=official`) et la compilation Java 8.
- Adoption des coroutines stables `kotlinx-coroutines-android:1.3.9` pilotees par `lifecycleScope`, avec delegation des appels blocants a `Dispatchers.IO`.
- Remplacement de `findViewById` par ViewBinding pour beneficier de la generation de classes types.
- Usage des extensions KTX (`isVisible`, `core-ktx`) pour un code plus idiomatique.

## Details techniques
- `WebApiClient` continue d utiliser `HttpURLConnection` et `org.json`, technologies disponibles sur Android sans dependances externes.
- `Dispatchers.IO` isole les appels reseau tandis que `lifecycleScope` garantit l annulation automatique lors de la destruction de l activite.
- La liste des clients reste basee sur un `ArrayAdapter` et une `ListView`, ce qui correspond aux composants disponibles.

## Tests
Validez l application en :
1. Demarrant `WebApiApp` localement ou sur un hote accessible.
2. Lancant l application sur un appareil/emulateur API 21+.
3. Verifiant les operations CRUD (`Creer`, `Actualiser`, `Mettre a jour`, `Supprimer`) et l affichage/rafraichissement de la liste.
