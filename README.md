# Honey Macro

Honey Macro is an Android companion app for configuring and monitoring Bee Swarm Simulator automation. It is built with Kotlin, Jetpack Compose and Android platform services.

## Project status

The app currently includes Home, World, Config, Scripts, Analytics, Calibration and Intelligence/Lab areas, along with profile/session storage, configuration validation, vision/calibration foundations, floating controls and an Android build workflow.

Some capabilities are foundations or experimental. Visual recognition and performance values can be uncertain and depend on device, permissions, calibration and in-game conditions. The project does not guarantee compatibility or uninterrupted operation.

See:
- [Product blueprint](docs/PRODUCT_BLUEPRINT.md) for the complete feature backlog and release plan.
- [Architecture plan](docs/ARCHITECTURE_PLAN.md) for engineering boundaries, reliability and privacy priorities.

## Build

The repository includes a GitHub Actions workflow at `.github/workflows/build-apk.yml` that runs tests and builds a debug APK. Open the Actions tab, select a successful **Build Honey Macro APK** run, and download the `honey-macro-debug-apk` artifact.

For local development, use Android Studio with JDK 21 and the Android SDK versions configured in the Gradle project.

## Development principles

- Keep the default experience uncluttered and touch-friendly.
- Validate configuration before running.
- Prefer measured telemetry over invented estimates.
- Treat low-confidence visual detections as uncertain.
- Use supported Android APIs and user-granted permissions.
- Never execute arbitrary imported scripts or remote code.
- Add tests for core logic and keep the GitHub Actions build green.

## Contributions

Make changes in focused branches, include tests for behaviour changes, and describe any limitations or device requirements in the pull request.
