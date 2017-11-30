# Historique du depot

Ce document restitue, pour chaque commit du depot `kotlin`, le contenu du README tel qu il existait a cette revision.

## 2017-11-30 | a1b2c3d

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

## 2017-03-24 | 5afa1b6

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

## 2016-04-07 | e1567ed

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
