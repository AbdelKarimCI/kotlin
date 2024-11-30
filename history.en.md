# Repository History

This document preserves the README content for each commit in the `kotlin` repository, translated into English where needed.

## 2024-11-30 | kotlin-2.1

### Kotlin Billing Applications Suite
Upgrades the stack to Kotlin 2.1.0, Gradle 8.10, Android Gradle Plugin 8.7.2 and November 2024 libraries. Introduces centralized invoice status transitions (`InvoiceStatusChange`), a dedicated `PATCH /api/invoices/{id}/status` endpoint and regression tests around the shared `BillingResult` workflow.

#### Prerequisites
- JDK 17 (`JAVA_HOME`), Gradle 8.10 or Android Studio Koala/Ladybug.
- Android Studio Koala/Ladybug (AGP 8.7.2) with SDK 34 and API 21+ device/emulator.
- Node.js 20+ for the Kotlin/JS target, recent Chromium/Firefox for the SPA.

#### Project structure
- `billing-domain`: serialization 1.7.2, coroutines 1.9.0, datetime 0.6.1, new `InvoiceStatusChange` plus Kotlin tests.
- `billing-api`: Ktor 2.3.10 serving CRUD, snapshot, summary and the new `PATCH /api/invoices/{id}/status` route.
- `billing-console`: kotlinx-cli 0.3.6 CLI whose `invoice-update` command now shortcuts to the status transition.
- `billing-desktop`: Swing UI with a dedicated status dialog that calls `InvoiceStatusChange` without resubmitting lines.
- `billing-web`: Kotlin/JS SPA with a "Update status" button consuming the patch route.
- `app`: Android client (Core KTX 1.15.0, Lifecycle 2.8.4, Activity 1.9.2, coroutines-android 1.9.0) exposing an `InvoiceStatus` spinner.

#### Applications & commands
- API: `./gradlew :billing-api:run` -> `http://localhost:8080` (Swagger, CRUD, snapshot, summary, status patch).
- Web: `./gradlew :billing-web:browserDevelopmentRun` -> `http://localhost:8081` (CRUD + status button).
- Console: `./gradlew :billing-console:run --args="invoice-update --id <ID> --status PAID"` plus the usual CRUD/detail commands.
- Desktop: `./gradlew :billing-desktop:run` (tabs, invoice lines, quick status transitions).
- Android: open `app/`, configure `http://10.0.2.2:8080`, use the `InvoiceStatus` spinner to mark invoices sent/paid.

#### Kotlin 2.1 highlights
- Kotlin 2.1.0, Gradle 8.10, AGP 8.7.2, Ktor 2.3.10, serialization 1.7.2, coroutines 1.9.0.
- `BillingService.updateInvoiceStatus` + unit tests validating allowed/forbidden transitions.
- Documentation refreshed (prerequisites, commands, validation recipe); builds require `JAVA_HOME` (Java 17).

## 2024-07-25 | kotlin-2.0

### Kotlin Billing Applications Suite
Migrates the stack to Kotlin 2.0.0, Gradle 8.7, Android Gradle Plugin 8.5.0 and July 2024 library refreshes while keeping the shared `BillingResult` validations across every UI (API, web, console, desktop, Android).

#### Prerequisites
- JDK 17 with `JAVA_HOME` configured, plus Gradle 8.7 or Android Studio Koala Feature Drop.
- Android Studio Koala (AGP 8.5.0) with SDK 34 and an API 21+ device/emulator.
- Node.js 18+ for the Kotlin/JS target and a recent Chromium/Firefox browser for the SPA.

#### Project structure
- `billing-domain`: Serialization 1.6.3, Coroutines 1.8.1, kotlinx-datetime 0.5.0, context-receiver DSL `issueInvoice`, summaries backed by `InvoiceStatus.entries`.
- `billing-api`: Ktor 2.3.7 (Resources, ContentNegotiation, StatusPages, CORS, CallLogging, OpenAPI, SwaggerUI) serving CRUD endpoints, snapshot, summary and quick invoice flows.
- `billing-console`: Kotlin CLI powered by kotlinx-cli 0.3.6 with CRUD/detail subcommands and shared `BillingResult` feedback.
- `billing-desktop`: Swing UI running on coroutines 1.8.1 with entity tabs, modal editors and invoice line management.
- `billing-web`: Kotlin/JS IR SPA (kotlinx-html 0.11.0, serialization 1.6.3, coroutines 1.8.1) providing CRUD forms, persisted API base URL and API error rendering.
- `app`: Android client targeting/compiling 34 with Core KTX 1.13.1, AppCompat 1.7.0, Lifecycle 2.8.2, Activity KTX 1.9.0, Material 1.12.0 and coroutines-android 1.8.1.

#### Applications & commands
- API: `./gradlew :billing-api:run` -> `http://localhost:8080` (`/health`, `/openapi`, `/swagger`, CRUD, snapshot, summary, quick invoice creation).
- Web: `./gradlew :billing-web:browserDevelopmentRun` -> `http://localhost:8081`.
- Console: `./gradlew :billing-console:run --args="create-invoice ..."`, `client-crud`, `detail-crud`, etc.
- Desktop: `./gradlew :billing-desktop:run` (tabs, line editing, validation feed).
- Android: open `app/` in Android Studio Koala+, use `http://10.0.2.2:8080` for the emulator.

#### Kotlin 2.0 highlights
- Kotlin 2.0.0 (K2 compiler), AGP 8.5.0 and the versioned Gradle 8.7 wrapper.
- Library refresh across the stack: Ktor 2.3.7, kotlinx-serialization 1.6.3, coroutines 1.8.1, kotlinx-datetime 0.5.0, kotlinx-cli 0.3.6, kotlinx-html 0.11.0, Material 1.12.0.
- `InvoiceStatus.entries` driven summaries to keep status dashboards populated even without invoices.
- Updated documentation covering prerequisites, commands and shared validation flows.

#### Validation
1. Start `./gradlew :billing-api:run` and check `/health`.
2. Create a product and client via the CLI or web UI.
3. Issue an invoice (desktop or CLI) then manage its lines from the web/desktop/CLI fronts.
4. Delete a line and confirm totals plus the status summary update automatically.
5. Visit Swagger and the SPA to verify the end-to-end journey.

## 2023-08-28 | kotlin-1.9

### Kotlin Billing Applications Suite
Upgrades the workspace to Kotlin 1.9.10, Java 17, Gradle 8 and Android Gradle Plugin 8.1.1. Introduces a shared `BillingResult` hierarchy to unify validation and error handling across the REST API, web SPA, CLI, desktop and Android applications.

#### Prerequisites
- JDK 17 (required by Gradle 8, Ktor, Swing and AGP 8.1.x).
- Gradle 8.x or Android Studio Hedgehog/Giraffe with the bundled wrapper.
- Android Studio Hedgehog with SDK 33, targeting API level 21 or higher.
- Node.js 18+ for the Kotlin/JS target.
- A recent Chromium/Firefox browser for the Kotlin/JS SPA.

#### Project structure
- `billing-domain`: Kotlinx Serialization 1.5.1, Coroutines 1.7.3, kotlinx-datetime 0.4.1, `BillingResult` data objects, declarative `validate { ... }` helpers and the context-receiver DSL `issueInvoice { ... }`.
- `billing-api`: Ktor 2.3.3 (Resources, ContentNegotiation, StatusPages, CORS, CallLogging, OpenAPI, SwaggerUI) exposing CRUD endpoints for clients, products, invoices and invoice details, plus `/api/snapshot`, `/api/invoices/summary/status` and quick invoice creation.
- `billing-console`: `kotlinx-cli` 0.3.5 commands that surface shared validations and display `BillingResult` errors for CRUD and detail flows.
- `billing-desktop`: Swing UI with per-entity tabs, modal forms, invoice line management and validation feedback driven by `BillingResult`.
- `billing-web`: Kotlin/JS IR SPA (kotlinx-html 0.9.1, coroutines 1.7.3, serialization 1.5.1) providing CRUD forms, persisted base URL, Swagger shortcut and rendering of API error lists.
- `app`: Android module (compile/target 33, Core KTX 1.10.1, AppCompat 1.6.1, Lifecycle 2.6.1, Material 1.9.0, coroutines-android 1.7.3) with reusable lists, CRUD dialogs and invoice detail flows backed by the shared validations.

#### Applications & commands
- API: `./gradlew :billing-api:run` → `http://localhost:8080` (`/api/health`, `/openapi`, Swagger UI at `/swagger`, full CRUD plus snapshot/summary and quick invoices).
- Web: `./gradlew :billing-web:browserDevelopmentRun` → `http://localhost:8081` (CRUD forms, invoice detail management, error rendering, Swagger shortcut).
- Console: `./gradlew :billing-console:run --args="client-crud --action CREATE --name \"Client Demo\" --email demo@example.com"` along with `detail-crud`, `create-invoice`, `summary`, etc.
- Desktop: `./gradlew :billing-desktop:run` to manage clients/products/invoices, edit invoice lines and review validation feedback.
- Android: open `app/` in Android Studio Hedgehog+, use base URL `http://10.0.2.2:8080`, switch between clients/products/invoices and exercise CRUD dialogs.

#### Kotlin 1.9 highlights
- Kotlin 1.9.10 and Java 17 across every module with AGP 8.1.1 and the Gradle 8 wrapper.
- `BillingResult` data objects and typed validation DSL consumed consistently by all applications.
- Ktor 2.3.3 with OpenAPI/Swagger integration and unified `ErrorResponse.errors` payloads.
- Updated Kotlin/JS stack (kotlinx-html 0.9.1, serialization 1.5.1, coroutines 1.7.3) with multi-error rendering in the browser.
- Console and desktop modernised to reflect the new validations; Android updated to Material 1.9.0 and the latest AndroidX.

#### Validation
1. Run `./gradlew :billing-api:run`.
2. Create a product via CLI `product-crud`, then create a client (CLI, web or Android).
3. Issue an invoice (`create-invoice` or desktop), add invoice lines from the web or desktop UI.
4. Remove a line (`detail-crud` or web) and confirm automatic total updates.
5. Visit `http://localhost:8080/swagger` and `http://localhost:8081` to validate the full workflow.

## 2023-01-30 | kotlin-1.8

### Kotlin Billing Applications Suite
Upgrade to Kotlin 1.8.0, Ktor 2.2.2 and Android Gradle Plugin 7.4.0. Adds full CRUD coverage (including invoice details) across the REST API, CLI, web, desktop and Android apps.

#### Prerequisites
- JDK 11, Gradle 7.4 / Android Studio Flamingo.
- Android SDK 33 (API 21+), Node.js 16+ for Kotlin/JS.

#### Project structure
- `billing-domain`: Serialization 1.4.1, Coroutines 1.6.4, kotlinx-datetime 0.4.0, in-memory repository + `issueInvoice` DSL.
- `billing-api`: Ktor 2.2.2 (clients, products, invoices, `/api/details`, `/api/snapshot`, summary route, quick invoice DSL).
- `billing-console`: new CRUD subcommands (`client-crud`, `product-crud`, `invoice-update`, `invoice-delete`, `invoice-details`, `detail-crud`) using `enumEntries()` and `InvoiceStatus.entries`.
- `billing-desktop`: Swing UI with modal CRUD forms (clients/products/invoices/details), cached selections and live summary.
- `billing-web`: Kotlin/JS IR SPA (kotlinx-html 0.8.0, coroutines 1.6.4, serialization 1.4.1) with fetch-based forms for every entity.
- `app`: Android module (compile/target 33, Core KTX 1.9.0, AppCompat 1.6.0, Lifecycle 2.5.1, coroutines-android 1.6.4) featuring multi-entity modes and CRUD dialogs.

#### Applications & commands
- API: `./gradlew :billing-api:run` (`http://localhost:8080`, `GET /api/health`, `/api/details`, `/api/invoices/summary/status`, `/api/snapshot`).
- Web: `./gradlew :billing-web:browserDevelopmentRun` (status check + forms).
- Console: `./gradlew :billing-console:run --args="client-crud --action CREATE --name Demo --email demo@example.com"`.
- Desktop: `./gradlew :billing-desktop:run` (Refresh/Add/Update/Delete buttons and line management).
- Android: base URL `http://10.0.2.2:8080`, mode buttons and CRUD dialogs for each entity.

#### Kotlin 1.8 highlights
- Stable context receivers inside the shared `issueInvoice` DSL.
- `enumEntries()` and `Enum.entries` in the CLI/desktop workflows.
- Ktor 2.2.2, kotlinx-datetime 0.4.0, kotlinx-serialization 1.4.1, coroutines 1.6.4.
- `LocalDate` (desugaring) for Android, `MutableStateFlow` for reactive totals.

#### Validation
1. Run `:billing-api:run`.
2. Use CLI `detail-crud` to add a line, then `summary`.
3. Launch `browserDevelopmentRun` to test the web forms.
4. Desktop Swing: add/remove invoice lines.
5. Android app: switch to Products/Invoices modes and exercise CRUD dialogs.

## 2022-06-15 | kotlin-1.7

### Kotlin Billing Applications Suite
Upgrade to Kotlin 1.7.0, Android Gradle Plugin 7.2.1 and Ktor 2.0.2. Introduces an `issueInvoice { ... }` DSL powered by context receivers to demonstrate Kotlin 1.7 features.

#### Prerequisites
- JDK 11, Gradle 7.4 / Android Studio Chipmunk 2021.2.1.
- Android SDK 32, emulator or device targeting API 21+.
- Node.js 16+ for the Kotlin/JS target.

#### Project structure
- `billing-domain`: Kotlinx Serialization 1.3.3, Coroutines 1.6.2, kotlinx-datetime 0.3.2 and the new invoice DSL.
- `billing-api`: Ktor 2.0.2 (Netty, Resources, ContentNegotiation JSON, CORS, Logback 1.2.11) plus `POST /api/invoices/{clientId}/quick`.
- `billing-console`: Kotlin CLI (`kotlinx-cli` 0.3.5) using the `issueInvoice` DSL.
- `billing-desktop`: Swing UI with summary dialog and DSL-based invoice creation (`Dispatchers.Swing`).
- `billing-web`: Kotlin/JS IR frontend using `kotlinx-html` 0.8.0 and kotlinx-serialization 1.3.3 for typed fetches.
- `app`: Android app (SDK 32, Core KTX 1.8.0, AppCompat 1.4.2, Lifecycle 2.5.0, coroutines-android 1.6.2) with a new "Afficher resume" button.

#### Applications & commands
- API: `./gradlew :billing-api:run` (Ktor 2.0.2).
- Web: `./gradlew :billing-web:browserDevelopmentRun` (lists + status summary).
- Console: `./gradlew :billing-console:run --args="create-invoice ..."` (context receiver DSL).
- Desktop: `./gradlew :billing-desktop:run` (summary dialog and demo invoice).
- Android: base URL `http://10.0.2.2:8080`, client CRUD + summary button.

#### Kotlin 1.7 highlights
- Context receivers preview: `issueInvoice` builder shared across modules.
- Ecosystem refresh: Ktor 2.0.2, kotlinx-datetime 0.3.2, kotlinx-serialization 1.3.3, coroutines 1.6.2.
- Updated AndroidX stack (Core KTX 1.8.0, Lifecycle 2.5.0).

#### Validation
1. `:billing-api:run`.
2. CLI: `create-invoice` then `summary`.
3. Kotlin/JS SPA (`browserDevelopmentRun`) and Swing desktop to verify summaries and quick invoices.
4. Android: use "Afficher resume" to fetch `/api/invoices/summary/status`.

## 2021-12-02 | kotlin-1.6

### Kotlin Billing Applications Suite
Major refresh: Kotlin 1.6.0, Android Gradle Plugin 7.0.4 and a full multi-application workspace (Ktor REST API, Kotlin/JS web, Swing desktop, CLI and Android) all sharing the same billing domain module.

#### Prerequisites
- JDK 11, Gradle 7.0.x / Android Studio Arctic Fox (2020.3.1).
- Android SDK 31, emulator or device running API 21+.
- Node.js 14+ for the Kotlin/JS target.

#### Project structure
- `billing-domain`: domain model (Clients/Products/Invoices), in-memory repository, `BillingService`, kotlinx-serialization 1.3.1, coroutines 1.5.2.
- `billing-api`: Ktor 1.6.4 REST API (Netty, ContentNegotiation JSON, CORS, Logback).
- `billing-console`: Kotlin CLI (`kotlinx-cli`) to list, summarise and create invoices.
- `billing-desktop`: Swing UI driven by `Dispatchers.Swing`, displays data and creates sample invoices.
- `billing-web`: Kotlin/JS IR frontend using `kotlinx-html` and `window.fetch` to call the API.
- `app`: Android app (compile/target SDK 31, Core KTX 1.7.0, AppCompat 1.4.0, Lifecycle 2.4.0, coroutines-android 1.5.2, Java 11 desugaring) compiled with Kotlin 1.6.0.

#### Applications & commands
- API: `./gradlew :billing-api:run` -> `http://localhost:8080`.
- Console: `./gradlew :billing-console:run --args="clients|products|invoices|summary|create-invoice ..."`.
- Desktop: `./gradlew :billing-desktop:run`.
- Web: `./gradlew :billing-web:browserDevelopmentRun` then open the browser tab.
- Android: open `app` in Android Studio and deploy (base URL `http://10.0.2.2:8080`).

#### Kotlin 1.6 highlights
- Kotlin 1.6.0 everywhere, kotlinx-serialization 1.3.1 and coroutines 1.5.2 shared across modules.
- `@JvmInline value class` (`JsonString`), repository `Flow` streams from the domain.
- ecosystem: Ktor 1.6.4, kotlinx-cli 0.3.4, kotlinx-html 0.7.3, Logback 1.2.7.

#### Validation
1. Start `:billing-api:run`.
2. Interact via the console (`summary`), web frontend or desktop UI to exercise CRUD operations.
3. On Android, run through client creation/update/deletion against the Kotlin API.

## 2021-05-13 | kotlin-1.5

### Android Kotlin Application for WebApiApp
This revision upgrades the project to Kotlin 1.5.10 and Android Gradle Plugin 4.2.1 while keeping full compatibility with the .NET `WebApiApp` backend.

#### Prerequisites
- Android Studio 4.2.1 (bundles Gradle 6.7.1)
- Kotlin plugin 1.5.10
- Android SDK 30 (Android 11) together with the matching build tools
- Reachable WebApiApp server (for example `http://10.0.2.2:9000`) and a valid Bearer token when required

#### Project structure
- `build.gradle` (root): Android Gradle Plugin 4.2.1, Kotlin 1.5.10, repositories `google()`, `mavenCentral()` (plus read-only `jcenter()`).
- `gradle.properties`: enables AndroidX/Jetifier, enforces the official Kotlin code style, and raises Gradle JVM arguments.
- `app/build.gradle`: compile/target SDK 30, minSdk 21, ViewBinding enabled, dependencies `core-ktx:1.5.0`, `appcompat:1.3.0`, `lifecycle-runtime-ktx:2.3.1`, `kotlinx-coroutines-android:1.5.0`.
- `app/src/main/java/com/example/webapi/MainActivity.kt`: activity powered by ViewBinding and `lifecycleScope`.
- `app/src/main/java/com/example/webapi/WebApiClient.kt`: `HttpURLConnection` client featuring a Kotlin `@JvmInline value class` (`JsonString`) to wrap JSON payloads.

#### Getting started
1. Open the project in Android Studio 4.2.1.
2. Install Android 30 platform components and build tools via the SDK Manager.
3. Sync Gradle to fetch AndroidX libraries, Kotlin 1.5.10, and `kotlinx-coroutines-android:1.5.0`.
4. Run the app on an emulator or device targeting API level 21 or higher.

#### Usage
- Enter the service URL (`http://10.0.2.2:9000` from the emulator) and add a Bearer token if necessary.
- Tap `Actualiser` to load customers exposed by `/api/clients`.
- Selecting a customer pre-fills the form so it can be updated or deleted.
- Provide identifier, name, and email to create a new customer.

#### Kotlin 1.5 features leveraged
- Kotlin 1.5.10 with stdlib 1.5 helpers (`buildList`, modernised `Result` APIs).
- `JsonString` rewritten as a `@JvmInline value class` to strongly type JSON responses without allocations.
- Coroutines upgraded to `kotlinx-coroutines-android:1.5.0` for improved cooperative cancellation and Flow APIs.
- AndroidX components refreshed (Core KTX 1.5.0, AppCompat 1.3.0, Lifecycle 2.3.1) ensuring Android 11 support.

#### Technical notes
- `WebApiClient` still relies on `HttpURLConnection`/`org.json`, avoiding additional dependencies.
- `Dispatchers.IO` isolates blocking calls, while `lifecycleScope` handles automatic cancellation with the activity lifecycle.
- The UI continues to use `ListView`/`ArrayAdapter`, components widely available across Android versions.

## 2020-09-08 | kotlin-1.4

### Android Kotlin Application for WebApiApp
This revision upgrades the project to Kotlin 1.4.0 and the AndroidX ecosystem while keeping full compatibility with the .NET `WebApiApp` backend.

#### Prerequisites
- Android Studio 4.0.1 (bundles Gradle 6.1.1)
- Kotlin plugin 1.4.0
- Android SDK 30 (Android 11) together with the matching build tools
- Reachable WebApiApp server (for example `http://10.0.2.2:9000`) and a valid Bearer token when required

#### Project structure
- `build.gradle` (root): Android Gradle Plugin 4.0.1, Kotlin 1.4.0, repositories `google()`, `jcenter()`, and `mavenCentral()`.
- `gradle.properties`: enables AndroidX/Jetifier, enforces the official Kotlin code style, and raises Gradle JVM options.
- `app/build.gradle`: compile/target SDK 30, minSdk 21, ViewBinding, `lifecycle-runtime-ktx:2.2.0`, and `kotlinx-coroutines-android:1.3.9`.
- `app/src/main/java/com/example/webapi/MainActivity.kt`: activity rewritten with ViewBinding and `lifecycleScope`.
- `app/src/main/java/com/example/webapi/WebApiClient.kt`: HTTP client built on `HttpURLConnection`.

#### Getting started
1. Open the project with Android Studio 4.0.1.
2. Install Android 30 platform components and build tools via the SDK Manager.
3. Sync Gradle to fetch AndroidX artifacts, Kotlin 1.4.0, and `kotlinx-coroutines-android:1.3.9`.
4. Run the app on an emulator or device targeting API level 21 or higher.

#### Usage
- Enter the service URL (`http://10.0.2.2:9000` from the emulator) and a Bearer token if necessary.
- Tap `Actualiser` to load customers exposed by `/api/clients`.
- Selecting a customer pre-fills the form so it can be updated or deleted.
- Provide identifier, name, and email to create a new customer.

#### Kotlin 1.4 features leveraged
- Kotlin 1.4.0 with the official code style and Java 8 bytecode.
- Stable coroutines (`kotlinx-coroutines-android:1.3.9`) orchestrated via `lifecycleScope` and `Dispatchers.IO`.
- ViewBinding replaces `findViewById`, powered by Android Gradle Plugin 4.0.1.
- KTX extensions (`isVisible`, `core-ktx`) tidy up the UI logic.

#### Technical notes
- `WebApiClient` still relies on `HttpURLConnection` and `org.json`.
- `Dispatchers.IO` isolates blocking HTTP calls, while `lifecycleScope` handles automatic cancellation.
- The UI continues to use `ListView`/`ArrayAdapter`, components available.

## 2017-11-30 | kotlin-1.2

### Android Kotlin Application for WebApiApp
This release brings the project to Kotlin 1.2.0 while staying within the tooling available at that date. The app still consumes the .NET `WebApiApp` backend and offers a UI to manage customers.

#### Prerequisites
- Android Studio 3.0
- Kotlin plugin 1.2.0
- Android SDK 26 (Android 8.0) and Build Tools 26.0.2
- Reachable WebApiApp server (for example `http://10.0.2.2:9000`) and, if required, a valid Bearer token

#### Project structure
- `build.gradle` (root): configures Android plugin 3.0.0 and Kotlin 1.2.0 with `google()` and `jcenter()` repositories.
- `app/`: main Android module
  - `app/build.gradle`: applies `com.android.application`, switches dependencies to `implementation`, and adds `kotlinx-coroutines-android:0.21`
  - `app/src/main/java/com/example/webapi/`: Kotlin sources (`MainActivity`, `WebApiClient`)
  - `app/src/main/res/layout/activity_main.xml`: user interface

#### Getting started
1. Open the project with Android Studio 3.0 (Gradle 4.1+ recommended).
2. Install SDK 26 and Build Tools 26.0.2 via the SDK Manager.
3. Sync Gradle to download Kotlin 1.2.0 and `kotlinx-coroutines-android:0.21`.
4. Run the app on an emulator or Android device (API level 16 minimum).

#### Usage
- Enter the service URL (`http://10.0.2.2:9000` from the emulator) and a Bearer token if needed.
- Tap `Actualiser` to load customers exposed by `/api/clients`.
- Tap a customer to pre-fill the form and update or delete it.
- Provide identifier, name, and email to create a new customer.

#### Kotlin 1.2 features leveraged
- Upgrade to Kotlin 1.2.0 with the latest stdlib extensions (`takeUnless`, `trimStart` / `trimEnd`) and JSON documentation via `typealias`.
- Adoption of `Dispatchers` from `kotlinx-coroutines`: `Dispatchers.Default` handles background work while the UI stays responsive.
- Use of the new `implementation` dependency configuration introduced alongside Android Gradle Plugin 3.0.0.

#### Technical notes
- HTTP calls rely on `HttpURLConnection` and `org.json`, both available on Android without extra libraries.
- Coroutine jobs launched on the UI context are cancelled in `onDestroy` to prevent context leaks.
- Background operations run on `Dispatchers.Default`, then results are applied on the UI via `launch(UI)`.

## 2017-03-24 | kotlin-1.1

### Android Kotlin Application for WebApiApp
This Kotlin mobile app was updated to Kotlin 1.1.1. It consumes the .NET `WebApiApp` service and provides a UI to list, create, update, and delete customers.

#### Prerequisites
- Android Studio 2.3
- Kotlin plugin 1.1.1
- Android SDK 25 (Android 7.1) and Build Tools 25.0.2
- A reachable WebApiApp server (e.g. `http://10.0.2.2:9000`) and, when needed, a valid Bearer token

#### Project structure
- `build.gradle` (root): enables Android plugin 2.3.0 and Kotlin 1.1.1
- `app/`: main Android module
  - `app/build.gradle`: applies `com.android.application`, enables experimental coroutine support, and declares `kotlinx-coroutines-android:0.12`
  - `app/src/main/java/com/example/webapi/`: Kotlin code (`MainActivity`, `WebApiClient`)
  - `app/src/main/res/layout/activity_main.xml`: UI layout

#### Getting started
1. Open the project with Android Studio 2.3 (requires Gradle 3.3+).
2. Install SDK 25 and Build Tools 25.0.2 via the SDK Manager.
3. Sync Gradle to fetch Kotlin 1.1.1 and `kotlinx-coroutines`.
4. Run the app on an emulator or Android device (API 16 minimum).

#### Usage
- Enter the service URL (`http://10.0.2.2:9000` from the emulator) and, if required, a Bearer token (no more `--token` flag—just fill the field).
- Tap `Actualiser` to retrieve customers served by `/api/clients`.
- Tap a customer to pre-fill the form and use `Mettre a jour` or `Supprimer`.
- Fill in identifier, name, and email, then tap `Creer` to add a customer.

#### Kotlin 1.1 features leveraged
- Experimental coroutines (`kotlinx-coroutines-android:0.12`) replacing `AsyncTask` to simplify network orchestration.
- Standard extension functions `takeIf`/`takeUnless`, `trimStart`/`trimEnd`, `isBlank`, `getOrNull` to make code more expressive.
- `typealias` to document the JSON representation.
- Data-class destructuring when rendering list items.

#### Technical details
- HTTP calls rely on `HttpURLConnection` and `org.json`, both available by default on Android.
- Coroutine jobs launched on `UI` are cancelled in `onDestroy` to avoid context leaks.
- `CommonPool` handles background execution, then results are applied to the UI via `launch(UI)`.

#### Testing
1. Start `WebApiApp` locally or on an accessible host.
2. Run the app on an API 16+ emulator/device.
3. Validate CRUD operations (`Creer`, `Actualiser`, `Mettre a jour`, `Supprimer`) and list rendering.

## 2016-04-07 | kotlin-1.0

### Android Kotlin Application for WebApiApp
This Kotlin mobile app consumes the .NET `WebApiApp` service and provides a UI to list, create, update, and delete customers.

#### Prerequisites
- Android Studio 2.1 (or IntelliJ IDEA with the Android plugin)
- Kotlin plugin 1.0.1
- Android SDK 23 (Android 6.0) and Build Tools 23.0.3
- A WebApiApp server reachable over HTTP (e.g. `http://10.0.2.2:9000`) and a Bearer token if security is enabled

#### Project structure
- `build.gradle` (root): configures Gradle 2.x, Android plugin 2.1.0, and Kotlin 1.0.1
- `app/`: main Android module
  - `app/build.gradle`: applies `com.android.application` and `kotlin-android`
  - `app/src/main/java/com/example/webapi/`: Kotlin sources including `MainActivity` and `WebApiClient`
  - `app/src/main/res/layout/activity_main.xml`: UI layout

#### Getting started
1. Open the folder with Android Studio 2.1.
2. Ensure SDK 23 and Build Tools 23.0.3 are installed.
3. Sync Gradle; the project expects Gradle 2.10+ (checked by Android Studio).
4. Run the app on an emulator or Android device (API 16 minimum).

#### Usage
- Provide the service URL (`http://10.0.2.2:9000` from the emulator) and, if required, a Bearer token.
- Tap `Actualiser` to load the customer list from `/api/clients`.
- Selecting a customer fills the form; adjust fields then use `Mettre a jour` or `Supprimer`.
- Use `Creer` to add a customer (all fields required).

#### Technical details
- Networking relies on `HttpURLConnection`.
- JSON deserialisation uses `org.json` (bundled with Android).
- Network operations run inside `AsyncTask` instances to respect UI-thread constraints.

#### Testing
Scenarios involve running the app on an emulator/device alongside a functional WebApiApp server. Ensure API routes and DTOs (`ClientDto` with `Identifiant`, `Nom`, `Email`) stay compatible.
