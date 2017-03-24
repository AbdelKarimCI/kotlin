# Application Android Kotlin pour WebApiApp

Cette application mobile Kotlin a ete mise a jour pour Kotlin 1.1.1. Elle consomme le service .NET `WebApiApp` et fournit une interface permettant de lister, creer, mettre a jour et supprimer des clients.

## Prerequis
- Android Studio 2.3
- Plugin Kotlin 1.1.1
- Android SDK 25 (Android 7.1) et Build Tools 25.0.2
- Un serveur WebApiApp accessible via HTTP (exemple `http://10.0.2.2:9000`) et, le cas echeant, un jeton Bearer valide

## Structure du projet
- `build.gradle` (racine) : active le plugin Android 2.3.0 et Kotlin 1.1.1
- `app/` : module Android principal
  - `app/build.gradle` : applique `com.android.application`, active le support des coroutines experimentales et declare `kotlinx-coroutines-android:0.12`
  - `app/src/main/java/com/example/webapi/` : code Kotlin (`MainActivity`, `WebApiClient`)
  - `app/src/main/res/layout/activity_main.xml` : interface utilisateur

## Mise en route
1. Ouvrez le projet avec Android Studio 2.3 (Gradle 3.3+ requis).
2. Installez le SDK 25 et les Build Tools 25.0.2 via le SDK Manager.
3. Synchronisez Gradle afin de recuperer Kotlin 1.1.1 et `kotlinx-coroutines`.
4. Lancez l application sur un emulateur ou un appareil Android (API 16 minimum).

## Utilisation
- Saisissez l URL du service (`http://10.0.2.2:9000` depuis l emulateur) et, si besoin, un jeton Bearer (`--token` n est plus necessaire, il suffit de remplir le champ).
- Appuyez sur `Actualiser` pour recuperer les clients exposes par `/api/clients`.
- Touchez un client pour pre-remplir le formulaire et utiliser `Mettre a jour` ou `Supprimer`.
- Renseignez identifiant, nom et email afin d ajouter un client via `Creer`.

## Nouveautes Kotlin 1.1 exploitees
- Coroutines experimentales (`kotlinx-coroutines-android:0.12`) pour remplacer `AsyncTask` et simplifier l orchestration des appels reseau.
- Fonctions d extension standard `takeIf`/`takeUnless`, `trimStart`/`trimEnd`, `isBlank`, `getOrNull` pour rendre le code plus expressif.
- `typealias` pour documenter la representation JSON.
- Destructuration des `data class` lors de l affichage des elements dans la liste.

## Details techniques
- Les appels HTTP reposent sur `HttpURLConnection` et `org.json`, solutions disponibles par defaut sur Android.
- Les jobs de coroutines lances sur `UI` sont annules dans `onDestroy` afin d eviter les fuites de contexte.
- `CommonPool` est utilise pour l execution en arriere-plan, puis les resultats sont appliques a l UI via `launch(UI)`.

## Tests
Validez l application en :
1. Demarrant `WebApiApp` localement ou sur un hote accessible.
2. Lancant l application sur un appareil/emulateur API 16+.
3. Verifiant les operations CRUD (`Creer`, `Actualiser`, `Mettre a jour`, `Supprimer`) et l affichage de la liste.
