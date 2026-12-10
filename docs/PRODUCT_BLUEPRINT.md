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
