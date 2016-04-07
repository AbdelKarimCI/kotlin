# Application Android Kotlin pour WebApiApp

C'est une application mobile Kotlin. Elle consomme le service .NET `WebApiApp` et expose une interface utilisateur pour lister, creer, mettre a jour et supprimer des clients.

## Prerequis
- Android Studio 2.1 (ou IntelliJ IDEA avec le plugin Android)
- Plugin Kotlin 1.0.1
- Android SDK 23 (Android 6.0) et Build Tools 23.0.3
- Un serveur WebApiApp accessible via HTTP (exemple `http://10.0.2.2:9000`) et un jeton Bearer valide si la securite est activee

## Structure du projet
- `build.gradle` (racine) : configure Gradle 2.x, le plugin Android 2.1.0 et Kotlin 1.0.1
- `app/` : module Android principal
  - `app/build.gradle` : applique `com.android.application` et `kotlin-android`
  - `app/src/main/java/com/example/webapi/` : code Kotlin, dont `MainActivity` et `WebApiClient`
  - `app/src/main/res/layout/activity_main.xml` : interface utilisateur

## Mise en route
1. Ouvrez le dossier avec Android Studio 2.1.
2. Verifiez que le SDK 23 et les Build Tools 23.0.3 sont installes.
3. Synchronisez Gradle; le projet attend Gradle 2.10+ (verifie par Android Studio).
4. Lancez l application sur un emulateur ou un appareil Android (API 16 minimum).

## Utilisation
- Renseignez l URL du service (`http://10.0.2.2:9000` depuis l emulateur) et, si besoin, un jeton Bearer.
- Appuyez sur `Actualiser` pour charger la liste des clients exposes par `/api/clients`.
- Selectionner un client remplit le formulaire. Ajustez les champs puis utilisez `Mettre a jour` ou `Supprimer`.
- Utilisez `Creer` pour ajouter un client (tous les champs sont requis).

## Details techniques
- Les appels reseau reposent sur `HttpURLConnection`.
- La deserialisation JSON utilise `org.json` (disponible dans le framework Android).
- Les operations reseau s executent dans des `AsyncTask` afin de respecter les contraintes du thread UI.

## Tests
Les scenarios de test reposent sur l execution de l application sur un appareil/emulateur avec un serveur WebApiApp fonctionnel. Assurez-vous que les routes et DTO de l API restent compatibles (`ClientDto` avec `Identifiant`, `Nom`, `Email`).
