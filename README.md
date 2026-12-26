# Burnout Detector

**Passive Mobile-Based Mental Fatigue Detection Using Typing and Interaction Patterns**

BSc thesis project, University of Debrecen, Faculty of Informatics

**Student:** Sunderiya Uuganbayar\
**Supervisor:** Biro Piroska

> **Status (December 26, 2026):** Month 4 completed at research prototype level. Tested revision: `41558d1`. Live behavioral collection remains disabled.

---

## Research Objective

Burnout Detector is a native Android research application written in Kotlin. The thesis investigates whether privacy-conscious smartphone interaction metadata (typing activity, deletion-based corrections, scrolling, and application switching), aggregated into five-minute windows and compared with a personalized baseline, is associated with self-reported short-term mental fatigue.

Self-reports will use the Karolinska Sleepiness Scale (KSS), a measure of subjective sleepiness that serves as a proxy for reduced alertness. The application does not measure or diagnose burnout or any other medical condition. Research questions, hypotheses, and planned methods are summarized in the [Research Foundation](thesis/research-foundation.md).

## Current Development Status

**Current milestone:** Month 4 completed at research prototype level.

| Month | Focus | Status |
|---|---|---|
| 1 | Literature review and problem definition | Completed; revised during Month 3 |
| 2 | System design and monitoring prototype | Completed at prototype level |
| 3 | Feature extraction, five-minute aggregation, and local storage | Completed at prototype level; live collection disabled |
| 4 | Personalized baseline, anomaly detection and feedback | Completed at prototype level |
| 5 | User study and data collection | Planned; conditional on technical readiness, supervisor agreement, and any required ethics approval |
| 6 | Data analysis and validation | Planned |
| 7–8 | Thesis writing and finalisation | Planned |

## Implemented Functionality

- Research consent interface with withdrawal and data-deletion controls (Jetpack Compose).
- Persistent consent and monitoring preferences (Preferences DataStore).
- Process-local monitoring authorization with sessions and single-use pause-write permits.
- Monitoring lifecycle coordination for pause, consent withdrawal, data deletion, screen-off, service disconnection, and errors.
- AccessibilityService integration with privacy filtering (live processing disabled by the safeguard).
- Numeric typing, scrolling, and application-switching feature extraction.
- Fixed five-minute window aggregation with minimum-activity suppression.
- Local Room database with validation, a repository, and coordinated deletion.
- Personalized baseline modeling using median and MAD.
- Rule-based behavioral anomaly detection.
- Behavioral feedback dashboard and synthetic demonstration.
- Optional break suggestions and notification safeguards.
- Numerical sleepiness assessments and optional in-app reminders.
- Consent-aware CSV and ZIP research data export.

## System Architecture

![Burnout Detector architecture overview](thesis/month-3/architecture-overview.png)

*Historical Month 3 architecture. See the [Month 4 architecture](thesis/month-4/architecture.md) for additional modules.*

Implementation-level diagrams:

- System architecture: [architecture.drawio](thesis/month-3/architecture.drawio) ([PNG](thesis/month-3/architecture.png))
- Behavioral data flow: [data-flow.drawio](thesis/month-3/data-flow.drawio) ([PNG](thesis/month-3/data-flow.png))
- Editable overview: [architecture-overview.drawio](thesis/month-3/architecture-overview.drawio)

## Behavioral Feature Extraction and Window Aggregation

Text changes are classified by their net character change (added − removed): +1 is a typed character, −1 a deletion, 0 is ignored, other values are replacements, and negative counts are invalid. Event text is never read.

| Feature | Implemented definition |
|---|---|
| Typing speed | Typed characters × 60,000 ÷ active typing time in milliseconds; active typing time sums intervals of at most 2 s between consecutive typed characters or deletions, so eligible intervals involving deletions are included |
| Correction ratio | Deletions ÷ (typed characters + deletions); replacements excluded |
| Scrolling | Gestures formed from events at most 300 ms apart; count, active duration, population standard deviation of durations, and distance where reported |
| Application switching | Switches confirmed after a dwell time of at least 1 s; package identifiers are processed in memory only and never persisted |

Measurements are aggregated into fixed, clock-aligned windows of five minutes (300,000 ms). A one-second timer advances time and finalizes windows without adding observations. A window is complete only when monitoring covered the whole interval. Clock changes above 2 s, UTC-offset changes, and observation gaps above 5 s discard the unfinished window. If fewer than 20 characters are typed, all typing fields are stored as null.

Details: [Feature Extraction](thesis/month-3/feature-extraction.md).

## Local Room Database

- `BurnoutDatabase` (Room, schema version 1, exported schema) stored as `burnout_detector.db` in application-private storage.
- `interaction_windows`: one numeric summary per five-minute window, with a unique start time; no table stores individual events.
- `fatigue_reports`: Locally stored sleepiness prompts and responses.
- `BurnoutRepository` validates and maps records before insertion; `DatabaseCoordinator` serializes access, re-checks write authorization, and deletes the database files with verification.

## Consent, Monitoring Authorization and Privacy Safeguards

- `LIVE_COLLECTION_READY = false`: live accessibility events are not processed.
- Explicit consent is required; accepting consent does not start monitoring.
- Monitoring starts paused after every process restart and must be requested again by the user.
- While the screen is off or the device is locked, monitoring is temporarily suspended and resumes when the screen is on and unlocked, provided monitoring is still requested. This is separate from a user-requested pause, which lasts until the user requests monitoring again.
- Privacy operations:
  - **Pause** stops monitoring and retains consent and existing records.
  - **Consent withdrawal** stops monitoring, removes consent, and retains existing records.
  - **Data deletion** stops monitoring, removes the local database, and retains consent.
- Withdrawal and deletion discard unfinished measurements and invalidate pending writes.
- `PrivacyEventFilter` rejects password-flagged events, the application itself, unsupported event types, and 19 excluded packages. Filtering is best-effort, not exhaustive.
- No raw typed text or screenshots are intentionally collected or persisted; only numeric window summaries are stored.
- The INTERNET permission is not declared, window-content retrieval is disabled, and Android backup is disabled.

Details: [Privacy Design](thesis/month-2/privacy-design.md) and [Implementation Report](thesis/month-3/implementation-report.md).

## Testing and Verification

Full regression completed on December 26, 2026,
on implementation revision `41558d1`.

| Test category | Result |
|---|---:|
| Unit tests | 457 passed |
| Instrumented tests | 81 passed |
| Total automated tests | 538 passed |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Final manual checks | 8 passed |

Passing tests demonstrate prototype functionality,
not scientific detection accuracy.

See the [Month 4 Testing Report](thesis/month-4/testing-report.md).

## Technology Stack

Verified against `android-app/app/build.gradle.kts`, `android-app/gradle/libs.versions.toml`, and the Gradle wrapper.

| Technology | Version or setting |
|---|---|
| Kotlin | 2.2.10 |
| Android Gradle Plugin | 9.5.2 |
| Gradle | 9.9.1 (wrapper); daemon toolchain JDK 25 |
| Java compatibility | 11 |
| Android SDK | minSdk 28, compileSdk 37, targetSdk 37 |
| Jetpack Compose | BOM 2026.02.01, Material 3 |
| Preferences DataStore | 1.1.7 |
| Room | 2.8.5, with KSP 2.3.14 |
| Kotlin Coroutines and Flow | Asynchronous processing and observable state |
| Testing | JUnit 4.13.2, AndroidX Test JUnit 1.1.5, Espresso 3.5.1, Room Testing 2.8.5 |

## Building and Testing

### Prerequisites

- Android Studio with the Android SDK for API level 37.
- A JDK 25 toolchain for the Gradle daemon (bundled with recent Android Studio versions).
- An Android device or emulator running Android 9 (API 28) or later.

### Build and run the unit tests

From the repository root:

```powershell
cd android-app
```

```powershell
.\gradlew.bat clean assembleDebug testDebugUnitTest
```

The unit test report is generated at `android-app/app/build/reports/tests/testDebugUnitTest/index.html`.

### Run the instrumented tests

Start a disposable test emulator and disconnect personal devices. Instrumented tests may delete local records and consent settings. Then run:

```powershell
.\gradlew.bat connectedDebugAndroidTest
```

The report is generated at `android-app/app/build/reports/androidTests/connected/debug/index.html`.

### Running the prototype

1. Install and open Burnout Detector.
2. Read and accept research consent.
3. Explore the synthetic behavioral feedback demonstration.
4. Save a voluntary test sleepiness assessment.
5. Export test research records.

Live behavioral collection remains disabled.

## Repository Structure

```text
BurnoutDetector/
|-- android-app/
|   |-- app/
|   |   |-- schemas/                  Exported Room schema (version 1)
|   |   |-- src/main/java/com/sunderiya/burnoutdetector/
|   |   |   |-- aggregation/          WindowManager, WindowAccumulator, FeatureCalculator
|   |   |   |-- processing/           EventClassifier and feature trackers
|   |   |   |-- data/                 Room database, DAOs, repository, mapper, validators
|   |   |   |-- lifecycle/            Monitoring lifecycle coordination
|   |   |   |-- monitoring/           MonitoringClock
|   |   |   |-- baseline/
|   |   |   |-- detection/
|   |   |   |-- analysis/
|   |   |   |-- feedback/
|   |   |   |-- assessment/
|   |   |   |-- export/
|   |   |   |-- ui/theme/             Compose theme
|   |   |   `-- *.kt                  Service, consent, gate, filter, UI controller, MainActivity
|   |   |-- src/test/                 JVM unit tests
|   |   `-- src/androidTest/          Instrumented tests
|   |-- gradle/
|   |-- build.gradle.kts
|   `-- settings.gradle.kts
|-- thesis/
|   |-- month-1/                      Research foundation documents
|   |-- month-2/                      System, database and privacy design; Month 2 reports
|   |-- month-3/                      Month 3 reports, diagrams and test screenshots
|   |-- month-4/                      Month 4 implementation and testing documents
|   `-- research-foundation.md
`-- README.md
```

## Documentation

- [Research Foundation](thesis/research-foundation.md)

**Month 1 — Research foundation:** [Literature Review](thesis/month-1/literature-review.md) · [Problem Statement](thesis/month-1/problem-statement.md) · [Research Questions](thesis/month-1/research-questions.md)

**Month 2 — System design and prototype:** [System Design](thesis/month-2/system-design.md) · [Database Design](thesis/month-2/database-design.md) · [Privacy Design](thesis/month-2/privacy-design.md) · [Architecture Diagram](thesis/month-2/architecture.drawio) · [Implementation Report](thesis/month-2/implementation-report.md) · [Testing Report](thesis/month-2/testing-report.md) · [Completion Summary](thesis/month-2/completion-summary.md)

**Month 3 — Feature extraction and data storage:** [Feature Extraction](thesis/month-3/feature-extraction.md) · [Implementation Report](thesis/month-3/implementation-report.md) · [Testing Report](thesis/month-3/testing-report.md) · [Completion Summary](thesis/month-3/completion-summary.md) · [Architecture Overview](thesis/month-3/architecture-overview.png) · [System Architecture](thesis/month-3/architecture.png) · [Data Flow](thesis/month-3/data-flow.png)


**Month 4 — Personalized analysis and feedback**

- [Completion Summary](thesis/month-4/completion-summary.md)
- [Architecture](thesis/month-4/architecture.md)
- [Baseline Implementation](thesis/month-4/baseline-implementation.md)
- [Anomaly Detection](thesis/month-4/anomaly-detection-implementation.md)
- [Feedback Implementation](thesis/month-4/feedback-implementation.md)
- [Assessment Implementation](thesis/month-4/assessment-implementation.md)
- [Export Implementation](thesis/month-4/export-implementation.md)
- [Testing Report](thesis/month-4/testing-report.md)

## Known Limitations and Unresolved Defects

- Application switches through launcher and system interfaces may be missed, because rejected launcher or system events clear the foreground reference.
- Login-context exclusions (Google Play services, credential manager) are not implemented, and two password-manager package identifiers are outdated.
- The application does not yet open the accessibility settings or explain how to disable the service.
- The interface displays the monitoring request status, not confirmed live behavioral collection status (FR10 partly implemented).
- Recovery after a failed privacy operation is held in memory only.
- Deletion intervals can lower typing speed, and short bursts can inflate it; a reported scroll delta of 0 is stored as zero distance rather than as missing.
- Complete windows may be infrequent; their availability has not yet been measured.
- Testing covers one physical device; battery use and long-term reliability have not been measured.
- No association between the behavioral features and mental fatigue has been established.

The prerequisites for participant data collection are listed in the [Implementation Report](thesis/month-3/implementation-report.md), Section 17.1.

## Month 5 — User Study Preparation

- Resolve outstanding monitoring and privacy defects.
- Validate live collection on physical devices.
- Finalize the assessment protocol and methodology.
- Review research consent with the supervisor.
- Obtain any required research ethics approval.

Participant-facing collection remains disabled until
the necessary prerequisites are satisfied.

## Research Disclaimer

Burnout Detector is an academic research prototype. It does not diagnose burnout, mental fatigue, or any medical condition. The proposed behavioral indicators require experimental evaluation, and the application is not ready for participant deployment.

---

University of Debrecen | Faculty of Informatics | BSc Computer Science
