# Month 3 — Completion Summary

**Project:** Burnout Detector: Passive Mobile-Based Mental Fatigue Detection Using Typing and Interaction Patterns\
**Completion date:** November 30, 2026\
**Implementation revision:** 794c61f\
**Status:** Month 3 implementation completed and regression-tested. `LIVE_COLLECTION_READY = false`; the application is not ready for participant data collection.

## 1. Month 3 Objectives

Month 3 aimed to turn the Month 2 consent and monitoring prototype into a complete local processing pipeline:

- Extract numeric typing, scrolling, and application-switching features from accessibility metadata.
- Aggregate the features into fixed five-minute windows.
- Store window summaries in a local Room database with validation.
- Integrate the pipeline with consent, monitoring authorization, and privacy lifecycle operations.
- Verify the implementation with automated, manual, and physical-device testing.

## 2. Completed Development Tasks

| Task | Result | Revision |
|---|---|---|
| Research questions aligned with the KSS scale and correction-ratio terminology | Completed | bb942a1 |
| Behavioral feature extraction and five-minute window aggregation | Implemented and unit-tested | d1eaee9 |
| Room database, repository validation, and persistence tests | Implemented and instrumented-tested | 9ee962b |
| Literature review, research gap, and evaluation methodology refined | Completed | a064f6b |
| Monitoring lifecycle, privacy safeguards, and consent interface integrated | Implemented and tested | 794c61f |
| Month 3 reports and architecture diagrams | Completed | November 30, 2026 |

## 3. Behavioral Feature Extraction

Text changes are classified by their net character change (added − removed): +1 is a typed character, −1 a deletion, 0 is ignored, other values are replacements, and negative counts are invalid. No event text is read.

| Feature group | Implemented measurements |
|---|---|
| Typing | Typed, deletion, and replacement counts; active typing time from intervals of at most 2 s; typing speed; deletion-based correction ratio |
| Scrolling | Gestures formed from events at most 300 ms apart; gesture count, active duration, population standard deviation of durations (Welford's algorithm), and distance where reported |
| Application switching | Switches confirmed after a dwell time of at least 1 s; package identifiers are processed in memory only and never persisted |

These measurements are behavioral proxies, not verified keystrokes or validated fatigue indicators. Definitions are documented in the [feature extraction report](feature-extraction.md).

## 4. Five-Minute Window Aggregation

`WindowManager` aggregates measurements into clock-aligned, non-overlapping windows of 300,000 ms, using wall-clock time for alignment and elapsed time for durations. Time is advanced by each accepted event and by a one-second timer; the timer finalizes windows but adds no observations. A window is complete only when monitoring covered the whole interval; otherwise it is partial. A clock deviation above 2 s, a change in UTC offset, or an observation gap above 5 s discards the unfinished window. When fewer than 20 characters are typed, all typing fields are stored as null.

## 5. Room Database Implementation

- `BurnoutDatabase` (Room, schema version 1, exported schema) stored as `burnout_detector.db` in application-private storage.
- Table `interaction_windows`, with a unique index on `startTime`, stores one numeric summary per window; no table stores individual events.
- Table `fatigue_reports` stores KSS prompts and responses; the storage is implemented, but no user interface exists yet.
- `BurnoutRepository` validates (`WindowValidator`, `FatigueReportValidator`) and maps (`WindowMapper`) records before insertion through the DAOs.
- `DatabaseCoordinator` serializes database access with a mutex, re-checks write authorization after acquiring it, and deletes the database files (`.db`, `-wal`, `-shm`, `-journal`), verifying their absence.

## 6. Consent, Monitoring and Privacy Safeguards

- **Development safeguard:** `LIVE_COLLECTION_READY = false`, so live accessibility events are not processed.
- **Consent:** stored in Preferences DataStore; accepting consent does not start monitoring.
- **Authorization:** `MonitoringGate` provides process-local monitoring sessions, a separate privacy generation, and single-use `PauseWritePermit`s; it starts closed in every new process.
- **Lifecycle:** pause preserves an eligible partial window; consent withdrawal and data deletion discard unfinished measurements and invalidate pending writes. Withdrawal keeps stored records, and deletion keeps consent.
- **Screen state:** monitoring stops while the screen is off or the device is locked.
- **Filtering:** `PrivacyEventFilter` rejects password-flagged events, missing or blank package names, the application itself, unsupported event types, and 19 excluded packages. Filtering is best-effort.
- **Data minimization:** no raw typed text or screenshots are intentionally collected or persisted; all processing and storage are local, the INTERNET permission is not declared, and backup is disabled.

## 7. Testing and Verification

| Measure | Result |
|---|---|
| Implementation revision | 794c61f |
| JVM unit tests (18 classes) | 354 passed |
| Android instrumented tests (7 classes) | 62 passed |
| Total automated tests | 416 |
| Failures | 0 |
| Skipped | 0 |
| Success rate | 100% |

The regression run on November 30, 2026 used a clean build (`clean assembleDebug testDebugUnitTest`) and ran the instrumented tests on an Android emulator (Medium_Phone_API_37.0) with Gradle 9.9.1. An earlier pre-commit run produced the same counts. Eighteen manual interface tests passed, and service connectivity and privacy controls were checked on a Samsung Galaxy S21 Ultra running Android 15. Details are in the [testing report](testing-report.md), Section 5.1.

These results show implementation correctness under the tested conditions. They do not validate mental fatigue detection.

## 8. Functional Requirement Completion Status

| Requirement | Status |
|---|---|
| FR01 User information and consent, FR07 Local storage, FR08 Feature aggregation, FR11 Monitoring controls, FR12 Data deletion | Implemented |
| FR02 Interaction monitoring | Implemented; live processing disabled |
| FR04a Typing speed, FR04b Correction frequency | Implemented; typing-speed definition to be finalized |
| FR05 Scroll monitoring | Implemented; zero and missing distances are not distinguished |
| FR06 Application switching | Implemented with an open defect (Section 10) |
| FR03 Sensitive context exclusion | Partly implemented |
| FR10 Monitoring status | Partly implemented; no data-collection status |
| FR09 Fatigue self-report | Storage implemented; prompts and interface planned |
| FR13 Data export, FR14 Personalized baseline, FR15 Anomaly detection, FR16 Fatigue feedback | Planned for Month 4 |

The full status table is in the [implementation report](implementation-report.md), Section 14.2.

## 9. Deliverables and Documentation Links

| Deliverable | Link |
|---|---|
| Feature extraction report | [feature-extraction.md](feature-extraction.md) |
| Implementation report | [implementation-report.md](implementation-report.md) |
| Testing report | [testing-report.md](testing-report.md) |
| Architecture overview (conceptual) | [architecture-overview.drawio](architecture-overview.drawio) · [PNG export](architecture-overview.png) |
| System architecture (implementation level) | [architecture.drawio](architecture.drawio) · [PNG export](architecture.png) |
| Behavioral data flow | [data-flow.drawio](data-flow.drawio) · [PNG export](data-flow.png) |
| Regression test evidence | [Unit tests](screenshots/07-unit-test-results.png), [instrumented tests](screenshots/08-instrumented-test-results.png) |
| Month 2 design documents updated for consistency | [System design](../month-2/system-design.md), [database design](../month-2/database-design.md), [privacy design](../month-2/privacy-design.md) |

## 10. Known Limitations and Unresolved Defects

**Unresolved defects:**

- Application switches through launcher and system interfaces (the home screen, recent-applications screen, or notification shade) may be missed, because the rejected launcher or system event clears the foreground reference and the next application becomes a new starting point.
- Login-context exclusions (Google Play services, credential manager) are not implemented, and two password-manager package identifiers are outdated.
- The application does not open the accessibility settings or explain how to disable the service, as the privacy design requires.
- Recovery after a failed privacy operation is held in memory only.

**Measurement and validation limitations:**

- Deletion intervals can lower typing speed, and short bursts can inflate it.
- A scroll delta of 0 is stored as zero distance rather than as missing.
- Complete windows require uninterrupted monitoring availability and may therefore be infrequent; their availability has not yet been empirically measured. A resumed portion of a stored window is not stored.
- Privacy filtering is best-effort, not exhaustive.
- Testing covers one physical device; battery use and long-term reliability are unmeasured.
- No association between the features and mental fatigue has been established.

## 11. Prerequisites for Participant Data Collection

`LIVE_COLLECTION_READY` must remain `false` until the following are complete (full list in the [implementation report](implementation-report.md), Section 17.1):

1. Correct application-switch counting across launcher and system windows.
2. Agree the window eligibility rule for the primary analysis with the supervisor.
3. Finalize the typing-speed definition and the handling of zero scroll deltas.
4. Implement login-context exclusions and correct the package identifiers.
5. Add the accessibility-settings guidance required by the privacy design.
6. Implement persistent recovery for failed privacy operations.
7. Complete race-condition and storage-failure testing.
8. Re-verify the merged manifest and rerun both test suites on the participant build.
9. Review consent materials with the supervisor and obtain any required ethics approval.
10. Perform controlled live validation and test on a second device from another manufacturer.

## 12. Month 4 Development Objectives

- Implement the KSS self-report interface and scheduled prompts (FR09).
- Implement user-controlled data export (FR13).
- Develop the personalized baseline (FR14) and rule-based anomaly detection (FR15).
- Prototype experimental fatigue feedback (FR16).
- Resolve the Month 3 defects listed in Section 10.

Prompts and export must be completed before the planned Month 5 user study, which is conditional on technical readiness, supervisor agreement, and any required ethics approval.

## 13. Overall Milestone Conclusion

Month 3 delivered a modular, tested, local pipeline from accessibility metadata to validated five-minute window summaries, integrated with consent, monitoring authorization, and privacy lifecycle controls. All 416 automated tests passed on revision 794c61f.

The milestone is a technical foundation, not a validated fatigue detection system. Live collection remains disabled, several defects and measurement questions remain open, and the prerequisites in Section 11 must be met before any participant data is collected.
