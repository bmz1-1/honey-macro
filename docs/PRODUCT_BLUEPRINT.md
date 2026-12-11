# Honey Macro — Product Blueprint

This document is the master product backlog for Honey Macro. It distinguishes existing foundations from planned work so the project never presents a mock-up or roadmap item as a working feature.

## Product principles

1. **Reliable before clever:** automation must fail safely and explain why.
2. **Evidence before AI claims:** recommendations must be based on measured session data; uncertain visual detections must remain visibly uncertain.
3. **Simple by default:** essential actions stay easy to find; expert controls are progressively disclosed.
4. **Android-first:** design for touch, small screens, lifecycle changes, battery limits and accessibility APIs supported by Android.
5. **Privacy by default:** minimise stored data, explain permissions and obtain consent before sharing diagnostics.
6. **Test every critical path:** configuration validation, session state, imports, recovery and navigation need automated tests.

## Existing foundations (present in the repository)

- Espresso / champagne visual theme and reusable Compose components.
- Home, World, Config, Scripts, Analytics, Calibration and Intelligence/Lab screens.
- Macro profiles and per-field overrides.
- Script storage and parsing/validation.
- Runtime state, session history and analytics.
- Screen vision and calibration foundations.
- Configuration backup codec and JSON import/export flow.
- Macro configuration validation and session quality analysis.
- Accessibility and foreground-service integration.
- Floating controls, quick settings tile and home-screen widget foundations.
- GitHub Actions Android build and unit-test workflow.

These foundations do not imply that every advanced behaviour is complete or universally reliable on every device.

## Master feature backlog

### A. Product design and navigation
- [ ] Simple Mode and Advanced Mode, with a clear mode switch.
- [ ] Consistent design tokens for spacing, typography, shapes, elevation and motion.
- [ ] Global search across settings, help topics and feature descriptions.
- [ ] Customisable dashboard widgets and quick actions.
- [ ] Consistent loading, empty, error, disabled and permission-required states.
- [ ] Touch-target, contrast, font-scaling and landscape-layout review.
- [ ] Reduced-motion preference and optional subtle haptics.
- [ ] Clear unsaved-change, undo and reset-to-default patterns.

### B. Home and Command Centre
- [ ] Dedicated live Command Centre with session timeline and event stream.
- [ ] Clear start, pause, resume and stop states with confirmation where appropriate.
- [ ] Current field, profile, pattern and session duration summary.
- [ ] Live telemetry with source and confidence labels.
- [ ] Compact monitoring layout and optional supported floating status view.
- [ ] Explainable warnings and links to the relevant repair step.

### C. Fields, maps and movement
- [ ] Field profile library with favourites, recent items, search and duplication.
- [ ] Field-specific pattern and token preferences.
- [ ] Visual field map based only on calibrated, observable data.
- [ ] Estimated position and route confidence indicators.
- [ ] Pattern editor, previews, compatibility checks and safe bounds.
- [ ] Movement history and repeatable regression scenarios.
- [ ] Detect unreliable movement and pause rather than blindly continuing.

### D. Tokens and vision
- [ ] Token category preferences and per-field rules.
- [ ] Detected / uncertain / ignored recognition states.
- [ ] Recognition overlays and diagnostics.
- [ ] Confidence calibration using labelled test samples.
- [ ] Duplicate suppression and recognition performance metrics.
- [ ] Vision test bench with saved, non-live test frames where permitted.

### E. Automation Studio
- [ ] Visual routine builder with typed blocks and validation.
- [ ] Conditions, waits, repeats, notifications and supported recovery actions.
- [ ] Templates, duplicate, rename, import and export.
- [ ] Dry-run mode that validates logic without controlling the game.
- [ ] Execution history with clear step outcomes.
- [ ] Never execute arbitrary imported code.

### F. Intelligence and recommendations
- [ ] Recommendations derived from completed, comparable sessions.
- [ ] Explain the evidence behind every recommendation.
- [ ] Track whether a recommendation helped.
- [ ] Detect repeated interruptions and configuration regressions.
- [ ] Confidence and sample-size warnings; no fabricated performance claims.
- [ ] Field and pattern comparisons with minimum sample thresholds.

### G. Setup, calibration and diagnostics
- [ ] Guided first-run setup and permission explanations.
- [ ] Device, screen size, orientation and calibration checks.
- [ ] Calibration confidence and history.
- [ ] Permission and accessibility status centre.
- [ ] Exportable diagnostic report with user consent.
- [ ] Troubleshooting guide tied to real error codes.
- [ ] Build, app version and diagnostic environment details.

### H. Analytics and session history
- [ ] Searchable session history and session detail view.
- [ ] Compare selected sessions and profiles.
- [ ] Daily / weekly summaries where data supports them.
- [ ] CSV export and local backup.
- [ ] Session notes, retention controls and delete confirmation.
- [ ] Separate measured values from estimates.

### I. Profiles and data management
- [ ] Profile comparison and version history.
- [ ] Import preview, schema validation and migration.
- [ ] Backup restore preview and conflict handling.
- [ ] Export only user-selected data.
- [ ] Safe defaults for unknown fields and future schema versions.
- [ ] Data deletion and account sign-out clarity.

### J. Notifications and recovery
- [ ] Configurable alert levels and quiet mode.
- [ ] Permission, battery, thermal and recognition warnings.
- [ ] Explainable interruption and recovery history.
- [ ] Resume only when runtime state is known and safe.
- [ ] Avoid duplicate foreground services or background jobs.

### K. Performance, reliability and quality
- [ ] Main-thread and frame-processing performance budgets.
- [ ] Memory-pressure and thermal tests.
- [ ] Lifecycle, process-death and interrupted-session tests.
- [ ] Regression tests for critical automation state transitions.
- [ ] UI tests for navigation, touch targets and accessibility labels.
- [ ] Device matrix covering screen sizes and Android versions.
- [ ] Crash-safe persistence and actionable failure messages.

### L. Ecosystem and polish
- [ ] Offline help centre and interactive tutorials.
- [ ] Update centre with release notes and build identity.
- [ ] Feature flags for isolated experiments.
- [ ] Theme editor built on supported design tokens.
- [ ] Configuration sharing with explicit user action and import validation.
- [ ] QR configuration sharing only after payload size and privacy review.
- [ ] Community library only after moderation, provenance and security design.

## Delivery sequence

### Release 1 — Foundation and usability
Simple / Advanced modes, navigation consistency, setup wizard, permission centre, global settings search and Command Centre foundations.

### Release 2 — Automation quality
Pattern validation, field profiles, safer movement state handling, token confidence and Automation Studio dry-run.

### Release 3 — Intelligence and maps
Evidence-based recommendations, confidence-aware field map, session comparison and visual diagnostics.

### Release 4 — Professional toolkit
Session replay/timeline, export centre, backups, recovery history, help centre and performance testing.

### Release 5 — Ecosystem
Configuration sharing, tutorials, update centre, theme editor and community library safeguards.

## Definition of done

A feature is not complete merely because its screen exists. It must have:
- A working user flow connected to real app state.
- Clear permissions and failure states.
- Input validation and safe defaults.
- Unit tests for core logic and UI tests where practical.
- Accessibility and small-screen review.
- Documentation that accurately describes limitations.
- Successful CI build and tests.

## Safety and compatibility boundaries

Honey Macro should use supported Android APIs and transparent user-granted permissions. Do not add root-only controls, hidden input injection, anti-cheat evasion, protection bypasses or arbitrary remote code execution. The app should not claim to guarantee game compatibility or uninterrupted operation.


## Expanded feature commitments (consolidated from product review)

This section consolidates the additional ideas into the master backlog. Items are plans unless explicitly listed under Existing foundations. A roadmap entry is not a claim that the feature is already implemented.

### M. Honey Intelligence assistant
- [ ] In-app assistant that explains underperformance using recorded evidence.
- [ ] Summarise session statistics and identify recurring interruptions.
- [ ] Recommend field/profile adjustments with the supporting evidence shown.
- [ ] Explain calibration, vision and movement warnings in plain language.
- [ ] Turn a plain-language routine request into an editable draft for review.
- [ ] Never silently change settings, invent telemetry or claim certainty without evidence.
- [ ] Show confidence, sample size and data freshness beside recommendations.

### N. Visual Field Mapper
- [ ] Field map views with calibration overlays and a clear coordinate reference.
- [ ] Coverage heatmaps and missed-area indicators only when position observations are reliable.
- [ ] Compare coverage between completed sessions.
- [ ] Save field-specific strategies and notes.
- [ ] Display detection confidence and mark unknown areas rather than guessing.
- [ ] Allow map data to be cleared and exported by the user.

### O. Macro Simulator and routine validation
- [ ] Simulate routine logic without sending game inputs.
- [ ] Show step order, branches, waits and expected state transitions.
- [ ] Detect missing settings, invalid field selections and conflicting conditions.
- [ ] Clearly label all simulated output; never mix simulated results with real session analytics.
- [ ] Provide a preflight report before a routine is run.

### P. Automation Timeline and Session Replay
- [ ] Timeline events for session start, field changes, collection, conversion, pause, recovery and completion.
- [ ] Inspect each event's timestamp, source and outcome.
- [ ] Replay recorded event sequences for troubleshooting without replaying game actions.
- [ ] Compare time spent in different session phases.
- [ ] Retention controls and privacy-conscious export.

### Q. Advanced Profile Management
- [ ] Profile folders, tags, descriptions, favourites and recent profiles.
- [ ] Duplicate profiles and compare their settings side by side.
- [ ] Version history with change summaries and restore.
- [ ] Automatic local backups with backup status and restore preview.
- [ ] Import validation, schema migration and conflict handling.
- [ ] Profile Health Check before activation.

### R. Notification Centre and Recovery Centre
- [ ] Central inbox with severity, category, timestamp and read/unread state.
- [ ] Alerts for permissions, calibration, runtime recovery, battery, thermal load, vision freshness, backups and app updates.
- [ ] Configurable quiet hours and alert preferences.
- [ ] Recovery explanations with safe, relevant next steps.
- [ ] Avoid duplicate alerts and never resume a session when runtime state is uncertain.

### S. Diagnostics Recorder and support reports
- [ ] Record relevant runtime transitions, vision freshness, calibration state, movement reliability and recovery events.
- [ ] Search and filter diagnostic history.
- [ ] Export a shareable report only after user confirmation.
- [ ] Exclude credentials, account identifiers and unnecessary personal data.
- [ ] Include app version, Android version and device details only when appropriate and disclosed.

### T. Modular feature architecture
- [ ] Define stable internal boundaries for Field Intelligence, Token Intelligence, Profile Manager, Session Analytics, Automation Studio, Vision Lab and Recovery Manager.
- [ ] Use feature availability states and explicit dependencies.
- [ ] Keep optional modules isolated so one experimental feature cannot destabilise core controls.
- [ ] Do not load arbitrary executable plugins or remote code.

### U. Honey Macro Control Room
- [ ] Configurable overview combining live controls, session performance, current routine, field, vision state, device health, alerts and recent events.
- [ ] Quick profile switching and shortcuts to the relevant settings.
- [ ] Recommendations that open their supporting evidence and editable settings.
- [ ] Compact layout for narrow phone screens.
- [ ] Show only telemetry that is actually available.

### V. Feature Readiness Centre
- [ ] A central feature catalogue with status: Working, Partially implemented, Experimental, Requires permission or Planned.
- [ ] Explain what each status means and link to the relevant screen or setup step.
- [ ] Tie Working status to implementation and test evidence.
- [ ] Never label a roadmap item as complete because a placeholder screen exists.

### W. Guided setup and first-run experience
- [ ] Step-by-step setup wizard for permissions, accessibility, screen vision, calibration and first profile.
- [ ] One-Tap Health Check with actionable results.
- [ ] Re-run individual setup checks without repeating the whole wizard.
- [ ] Explain why each permission is needed before opening Android settings.
- [ ] Verify each step from actual Android/app state where possible.

### X. Smart device and battery management
- [ ] Battery-aware processing mode and user-adjustable performance presets.
- [ ] Reduce optional vision work under thermal or memory pressure.
- [ ] Explain when processing is reduced and why.
- [ ] Never disable essential safety checks to improve performance.
- [ ] Device compatibility and performance diagnostics.

### Y. Personal workflow and usability polish
- [ ] Command palette and global search across settings, features and help.
- [ ] Undo for reversible settings changes and clear per-setting reset actions.
- [ ] Autosave state and last-saved timestamps.
- [ ] Recently changed and favourited settings.
- [ ] Contextual help on every advanced setting.
- [ ] Larger text, reduced motion, haptic preferences and accessible touch targets.
- [ ] Customisable dashboard cards, quick actions and simple/advanced presentation.
- [ ] Consistent empty, loading, offline, error and permission-required states.

### Z. Release and learning experience
- [ ] Release Update Centre with changelog, fixes and installed build identity.
- [ ] Offline help, searchable troubleshooting and interactive tutorials.
- [ ] Feature availability and known limitations page.
- [ ] Guided diagnostics and a clear way to report a problem.
- [ ] Release checklist covering tests, permissions, migration and rollback readiness.

## Updated implementation order

The work should be delivered in small pull requests, each with a build and tests:

1. **Command Centre foundation** — live dashboard and real runtime controls (implemented in PR #7; merged).
2. **Readiness and onboarding** — feature readiness catalogue, guided setup and health-check improvements.
3. **Profile and notification quality** — profile history, validation, Notification Centre and Recovery Centre.
4. **Automation Studio** — visual routine editing, preflight validation and dry-run simulator.
5. **Field Intelligence** — field strategy library, calibrated map, coverage and confidence-aware visual diagnostics.
6. **Session intelligence** — timeline, replay, comparisons and evidence-based recommendations.
7. **Diagnostics and performance** — recorder, consent-based reports, battery-aware processing and performance budgets.
8. **Polish and ecosystem** — command palette, help/tutorials, update centre, dashboard customisation and modular architecture.

The order can change when a dependency or test result requires it. Core reliability, accessibility and privacy checks apply to every stage.

## Feature status vocabulary

- **Working:** implemented, connected to real state and covered by appropriate tests.
- **Partially implemented:** a useful subset works; remaining limitations are documented.
- **Experimental:** implemented but not yet dependable enough to call fully supported.
- **Requires permission:** blocked until the user grants a specific Android permission or service access.
- **Planned:** not implemented yet.

Do not use status labels as decoration. The status must reflect code and test evidence.

## Implementation snapshot — full systems release branch

The active full-systems release branch adds the following connected slices on top of the merged Toolkit / Studio / Setup / Timeline work:

- **Profile backup restore:** pasted JSON is passed through the existing versioned backup codec and validated before applying settings. Invalid payloads are rejected.
- **Field Intelligence:** live calibrated screen-quadrant activity is displayed only while vision frames are fresh. This is not represented as avatar world position, exact route tracking or a coverage map.
- **Diagnostics environment details:** setup diagnostics now show and include in the opt-in copied report the device manufacturer/model, Android release/API level, app version and application ID. The privacy copy explains that these details are included.
- **Feature readiness clarity:** the Toolkit catalogue shows counts for Working, Partially implemented, Experimental, Requires permission and Planned statuses, with a plain-language explanation of each category.
- **Notification Centre:** a searchable event inbox filters the current runtime log buffer into all events, potential alerts or unread events. Read acknowledgements are saved locally for up to 500 current event IDs. The event history itself is not archived, and custom alert rules remain planned.

These additions do not complete the broader roadmap items they touch. True world-coordinate field mapping, historical position replay, persistent notification history/read state, configurable dashboard layouts and a command palette remain future work. Each item must be connected to real state and tested before its status is promoted.


## Follow-up implementation — Automation Studio dry-run preview

The Automation Studio now includes a **non-executing dry-run preview** for valid parsed routines. It displays the parsed instruction order, source line, parser summary and estimated duration. It does not send taps, movement, keyboard input or any game actions. This is a preview of parser output, not a simulation of game outcomes or conditional branches. The feature remains partial until the DSL supports richer control-flow modelling and dedicated simulator tests.


## Follow-up implementation — persistent notification inbox

The Notification Centre now archives the latest 500 runtime events in local app preferences, merges newly observed runtime events into that bounded archive, and restores the archive after app restarts or runtime-log buffer resets. Each event can be marked read or unread individually, and the read state is retained only for archived event IDs. This remains device-local; it is not cloud-synchronised. Configurable alert rules, quiet hours and Android system-notification delivery remain planned.
