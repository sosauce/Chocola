# Contributing to Chocola

Thank you for taking the time to contribute and improve Chocola ❤️

## Prerequisites

- Android Studio (latest version recommended)
- Java Development Kit (JDK) 11 or higher
- Git

## Getting Started

1. **Fork and clone the repository:**
   ```sh
   git clone https://github.com/<your-username>/Chocola.git
   cd Chocola
   ```

2. **Open the project in Android Studio:**
   - Open Android Studio and select **Open an existing project**.
   - Navigate to the `Chocola` directory and select it.

3. **Build the project:**
   - Click **Build > Make Project** (or run `./gradlew :app:assembleDebug`) and ensure there are no errors.

4. **Run the app:**
   - Connect an Android device or start an emulator.
   - Click **Run** in Android Studio (or run `./gradlew :app:installDebug`).

## UI & Design Guidelines

Chocola follows the NekoApps UI guidelines:

- **Clutter-free experience:** Avoid adding unnecessary elements. Reuse or enhance existing controls where possible - for example, the flashing music icon in the search bar signals that it is interactive, and the seek-to-previous button automatically becomes a restart button 10 seconds into a song instead of adding a separate button.
- **Make things clear:** Any new feature should have an obvious purpose, clear text or descriptions, and an accurate icon.
- **Landscape support:** NekoApps **must** be fully compatible with landscape mode. If a portrait layout does not adapt well to landscape, provide a dedicated landscape layout.
- **Creativity:** While not mandatory, feel free to be creative when designing screens or interactions - try fresh ideas!

### NekoBites UI Library

Chocola uses the **NekoBites** library (`io.github.sosauce:nekobites`) for UI components. Contributors should prefer existing NekoBites components over building custom ones to keep the UI consistent across the app.

## Pull Request Guidelines

### General Best Practices

- **Keep PRs focused and small:** Address one feature, improvement, or bug fix per pull request.
- **Test your changes:** Verify your changes on a real Android device or emulator before opening a PR.
- **Include media for UI changes:** Attach screenshots or screen recordings for any visual or UI changes.
- **Use resources and theme colors:** Put all user-facing text in Android string resources (`strings.xml`) and use theme colors - never hardcode user-facing strings or colors.
- **Follow project conventions:** Match the project's existing architecture, package layout, and conventions (see [AGENTS.md](AGENTS.md)).

### AI Usage Disclosure

The use of AI **MUST** be disclosed when opening a pull request. If you used AI tools while preparing your contribution, you must:

- State what AI tool(s) were used.
- Confirm that you personally reviewed and tested the resulting code.

### How to Submit a Pull Request

1. **Create a new branch:**
   ```sh
   git checkout -b feature/your-feature-name
   ```
2. **Make and commit your changes:**
   ```sh
   git add .
   git commit -m "Add feature: your feature name"
   ```
3. **Push to your fork:**
   ```sh
   git push origin feature/your-feature-name
   ```
4. **Open a Pull Request:**
   - Go to the original `sosauce/Chocola` repository.
   - Open **Pull Requests > New Pull Request**, select your branch, and submit.

## Maintainer Discretion

The maintainer reserves all rights to not merge any pull request.
