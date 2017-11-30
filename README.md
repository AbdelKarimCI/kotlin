# Application Android Kotlin pour WebApiApp

Cette application mobile Kotlin adopte Kotlin 1.2.0. Elle consomme le service .NET `WebApiApp` et propose une interface pour lister, creer, mettre a jour et supprimer des clients.

## Prerequis
- Android Studio 3.0
- Plugin Kotlin 1.2.0
- Android SDK 26 (Android 8.0) et Build Tools 26.0.2
- Un serveur WebApiApp accessible via HTTP (exemple `http://10.0.2.2:9000`) et, si necessaire, un jeton Bearer valide

## Structure du projet
- `build.gradle` (racine) : configure le plugin Android 3.0.0 et Kotlin 1.2.0, avec les depots `google()` et `jcenter()`.
- `app/` : module Android principal
  - `app/build.gradle` : applique `com.android.application`, bascule sur les dependances `implementation` et declare `kotlinx-coroutines-android:0.21`
  - `app/src/main/java/com/example/webapi/` : code Kotlin (`MainActivity`, `WebApiClient`)
  - `app/src/main/res/layout/activity_main.xml` : interface utilisateur

## Mise en route
1. Ouvrez le projet avec Android Studio 3.0 (Gradle 4.1+ recommande).
2. Installez le SDK 26 et les Build Tools 26.0.2 via le SDK Manager.
3. Synchronisez Gradle afin de recuperer Kotlin 1.2.0 et `kotlinx-coroutines-android:0.21`.
4. Lancez l application sur un emulateur ou un appareil Android (API 16 minimum).

## Utilisation
- Saisissez l URL du service (`http://10.0.2.2:9000` depuis l emulateur) et, si besoin, un jeton Bearer.
- Appuyez sur `Actualiser` pour charger les clients exposes par `/api/clients`.
- Touchez un client pour pre-remplir le formulaire et le modifier ou le supprimer.
- Renseignez identifiant, nom et email pour creer un client.

## Nouveautes Kotlin 1.2 exploitees
- Mise a jour vers Kotlin 1.2.0 avec les nouvelles extensions standard (`takeUnless`, `trimStart`/`trimEnd`) et la documentation via `typealias`.
- Adoption des `Dispatchers` de `kotlinx-coroutines` : `Dispatchers.Default` pilote les traitements reseau pendant que le thread principal reste libre.
- Utilisation systematique des dependances `implementation` introduites avec l Android Gradle Plugin 3.0.0.

## Details techniques
- Les appels HTTP utilisent `HttpURLConnection` et `org.json`, technologies disponibles nativement sur Android.
- Les coroutines lances sur le contexte UI sont annulees dans `onDestroy` pour eviter les fuites.
- Les operations reseau se deroulent sur `Dispatchers.Default`, puis les resultats sont restitues a l interface via `launch(UI)`.

## Tests
Validez l application en :
1. Demarrant `WebApiApp` localement ou sur un hote accessible.
2. Lancant l application sur un appareil/emulateur API 16+.
3. Verifiant les operations CRUD (`Creer`, `Actualiser`, `Mettre a jour`, `Supprimer`) et l affichage de la liste.
