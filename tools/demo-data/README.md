# Development demo catalog

This directory contains host tooling only. The generated asset is packaged in Debug APKs only;
it does not add an Android screen, menu item, runtime dependency, or production data-loading path.

## Generate the test asset
Set PATH:
```
$env:Path += ";H:\DevTools\AndroidStd_SDK\platform-tools"
adb devices
```
Run these commands from the repository root with a JDK available on the host:

```powershell
$demoGeneratorClasses = Join-Path $env:TEMP "booknest-demo-generator"
New-Item -ItemType Directory -Force -Path $demoGeneratorClasses | Out-Null
javac -d $demoGeneratorClasses tools\demo-data\GenerateDemoCatalog.java
java -cp $demoGeneratorClasses GenerateDemoCatalog --count 60 --seed 2027
```

The default output is `app/src/androidTest/assets/demo_catalog.json`.

- `--count` controls the number of metadata-only mock books (0-500).
- `--seed` makes output reproducible.
- `--output -` prints JSON for inspection instead of writing a file.

The generator always appends six curated Project Gutenberg EPUB candidates. Review applicable rights and each remote source before using them in a real demonstration.

## Seed an installed Debug application without instrumentation tests

Build and install the Debug APK without uninstalling the existing application data:

```powershell
.\gradlew.bat :app:assembleDebug
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

Then ask the installed Debug APK to seed its own existing SQLite database:

```powershell
adb shell am broadcast `
  -n com.example.librarymanagement/.debug.DemoCatalogSeedReceiver `
  -a com.example.librarymanagement.action.SEED_DEMO_CATALOG
adb logcat -d -s DemoCatalogSeeder:I
```

The receiver and seeder exist in the Debug source set only; Release APKs contain neither
component nor the demo catalog asset. Seeding runs on the database executor in one transaction.
It inserts only a missing manual book identified by its case-insensitive title and author, and
never deletes or updates books, users, favorites, personal-library entries, or progress. A second
run reports existing records and creates no duplicates.

`adb install -r` preserves data only when it replaces the same application ID with the same
signing key and Android permits the version change. Do not use `adb uninstall`,
`installDebugAndroidTest`, or `connectedDebugAndroidTest` as the normal demo-seeding workflow.

## Optional instrumentation regression check

The original test remains as a regression check and calls the same Debug seeder implementation:

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest `
  "-Pandroid.testInstrumentationRunnerArguments.class=com.example.librarymanagement.data.local.DemoCatalogSeederTest" `
  "-Pandroid.testInstrumentationRunnerArguments.seedDemoCatalog=true"
```

It is intentionally not the normal seed command because instrumentation deployment can replace or
clean up the tested and test APKs on a connected device.

Generated mock books are published metadata-only records. Only curated records are configured as readable EPUB candidates. The normal user-library and reader eligibility rules still apply.
