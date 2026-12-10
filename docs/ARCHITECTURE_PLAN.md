# Honey Macro — Architecture and Engineering Plan

## Current architectural shape

The Android app is Kotlin + Jetpack Compose. The current codebase already separates several responsibilities into model, data, engine, service, UI and reusable component packages.

Key areas:
- `model/`: profiles, sessions and runtime state.
- `data/`: persistence and profile/session repositories.
- `engine/`: macro state, vision, path logic, parsing, validation and analysis.
- `service/`: Android accessibility, foreground, projection, widget and quick-tile integrations.
- `ui/`: ViewModel, navigation, screens, components and theme.

## Recommended target boundaries

1. **Presentation:** Compose screens render state and emit user intents; they should not own automation rules.
2. **Application state:** one explicit session state machine owns legal transitions (idle, starting, running, paused, recovering, stopping, failed).
3. **Domain services:** vision, movement, pattern planning, token classification and diagnostics expose narrow interfaces.
4. **Persistence:** repositories own storage, schema versions, migration and retention.
5. **Platform adapters:** Android services isolate accessibility, projection, notifications, battery and lifecycle APIs.
6. **Observability:** structured events use stable event codes and timestamps; UI text is generated from known event types.
7. **Testing:** engines should accept fake clocks, frame sources and platform adapters so logic can be tested without a live game.

## Priority engineering work

- Document and test the current runtime state transitions before refactoring.
- Add explicit state transition validation and idempotent start/stop operations.
- Ensure only one foreground automation session can exist at a time.
- Keep expensive frame analysis off the main thread and bound its queue.
- Tag vision output with capture time and confidence; reject stale frames.
- Keep estimates distinct from observed values in models and UI.
- Version profile and backup schemas; validate imports before applying them.
- Make recovery opt-in and conservative when the app cannot verify current state.
- Add structured diagnostics without recording unnecessary personal or screen data.
- Add Compose UI tests for navigation, large text, contrast and touch targets.

## Performance and reliability budgets to establish

Measure before choosing thresholds:
- UI frame time and dropped-frame rate.
- Vision capture-to-result latency.
- Maximum queued frames and memory use.
- CPU and battery impact during a representative session.
- Time to stop safely after pause/stop intent.
- Recovery success rate on supported interruption scenarios.

Do not advertise numerical performance guarantees until they are measured on a documented device matrix.

## Data and privacy

- Store the minimum session information required for features.
- Make export and diagnostic sharing user-initiated.
- Explain what is included before export.
- Validate imported configuration size, schema and values.
- Never interpret imported data as executable code.
- Provide clear deletion and backup controls.

## Release gate

A release candidate should have a green Android build, unit tests, configuration migration tests, a basic UI navigation test, and a manual device checklist for permission setup, pause/stop, screen rotation, backgrounding, thermal warning and recovery.
