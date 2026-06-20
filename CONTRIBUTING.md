# Contributing to GlassView

Thank you for considering a contribution to GlassView.

## Before You Start

Search the repository's issues before opening a bug report or feature request. For security issues,
follow [SECURITY.md](SECURITY.md) instead of opening a public issue.

## Development Setup

1. Fork and clone the repository.
2. Install JDK 17 and Android SDK 37.
3. Open the project in Android Studio or build it from the command line.
4. Make SDK changes in `core` or `glassview-sdk` and update `sample` when a demonstration is useful.
5. Run the verification suite:

   ```bash
   ./gradlew test lint :core:assembleRelease :glassview-sdk:assembleRelease :sample:assembleDebug
   ```

The project modules are:

- `core`: shared public models, styles, tokens, and capability detection.
- `glassview-sdk`: XML/View and Jetpack Compose components.
- `sample`: an application demonstrating both UI modes.

## Pull Requests

1. Create a focused branch from `main`.
2. Keep changes scoped and follow the existing Kotlin style.
3. Add or update tests for behavioral changes.
4. Update documentation and the sample app when public APIs or visible behavior change.
5. Confirm the verification suite passes.
6. Open a pull request describing the problem, approach, and test coverage.

By participating, you agree to follow the [Code of Conduct](CODE_OF_CONDUCT.md).
