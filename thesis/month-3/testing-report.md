# Month 3 Testing Report

**Project:** Burnout Detector: Passive Mobile-Based Mental Fatigue Detection Using Typing and Interaction Patterns\
**Institution:** University of Debrecen, Faculty of Informatics\
**Programme:** BSc Computer Science\
**Testing phase:** Month 3\
**Date:** November 30, 2026\
**Implementation revision:** 794c61f\
**Automated test runs:** Regression run on commit 794c61f, November 30, 2026, 17:47–17:48 (see Section 5.1)

## 1. Introduction

This report documents the testing and verification activities conducted during the third development phase of the Burnout Detector research prototype.

The primary purpose of testing was to evaluate the correctness, consistency, reliability, and privacy-oriented behavior of the implemented software components before enabling continuous behavioral interaction collection.

The testing activities focused on behavioral feature extraction, temporal aggregation, local database persistence, monitoring authorization, consent management, privacy lifecycle operations, and the user interface.

The evaluation combined automated JVM unit tests, Android instrumented tests, manual interface verification, physical-device checks, and source-level privacy review.

The current implementation intentionally disables live behavioral collection (`LIVE_COLLECTION_READY = false`). Consequently, the reported results demonstrate software behavior under controlled testing conditions rather than the scientific validity or real-world effectiveness of mental fatigue detection.

## 2. Testing Objectives

The principal testing objectives were:

- Verify numerical text-change classification.
- Verify typing-related feature calculations.
- Verify scrolling gesture grouping and variability calculations.
- Verify application-switching estimation.
- Validate five-minute temporal aggregation.
- Evaluate clock changes and observation-gap handling.
- Verify minimum-activity suppression.
- Validate database entities and repository operations.
- Verify duplicate-window prevention.
- Evaluate monitoring-session authorization.
- Verify privacy-generation invalidation.
- Evaluate final-window write authorization.
- Verify consent acceptance and monitoring activation.
- Verify monitoring pause, consent withdrawal, and data deletion.
- Evaluate selected concurrency and failure scenarios.
- Verify user-interface behavior.
- Confirm accessibility service connectivity on a physical Android device.
- Identify outstanding limitations before participant-facing deployment.

## 3. Testing Strategy

### 3.1 Testing levels

The testing strategy consists of five complementary verification levels.

| Testing level | Purpose |
|---|---|
| JVM unit testing | Evaluate individual algorithms and authorization components |
| Android instrumented testing | Evaluate Room persistence and integrated privacy operations |
| Manual interface testing | Evaluate user controls, dialogs and state transitions |
| Physical-device verification | Evaluate selected behavior on actual Android hardware |
| Source-level review | Inspect privacy-sensitive access and implementation configuration |

Each testing level addresses a different aspect of implementation correctness.

Unit tests provide deterministic evaluation of individual components without requiring continuous smartphone interaction.

Instrumented tests evaluate components that depend on the Android runtime and local database infrastructure.

Manual and physical-device verification provide additional evidence of application behavior under selected operational conditions.

### 3.2 Synthetic testing approach

Synthetic interaction metadata was used to evaluate the feature extraction components.

The test inputs include predefined:

- Added and removed character counts.
- Interaction timestamps.
- Scrolling deltas.
- Scrolling event intervals.
- Temporary application identifiers.
- Monitoring durations.
- Wall-clock changes.
- UTC offsets.
- Behavioral window summaries.
- Subjective assessment records.

Synthetic testing allows expected outputs to be calculated independently and compared with actual implementation results.

It also avoids collecting real participant interaction data during the initial implementation phase.

### 3.3 Test design techniques

The testing activities incorporate:

- Normal-input testing.
- Boundary-value analysis.
- Invalid-input testing.
- State-transition testing.
- Regression testing.
- Duplicate-record testing.
- Authorization testing.
- Selected concurrency testing.
- Failure-injection testing.

Boundary-value testing is particularly important because the feature extraction implementation contains predefined temporal and numerical thresholds.

## 4. Testing Environment

### 4.1 Development environment

| Component | Configuration |
|---|---|
| Development platform | Windows |
| Development environment | Android Studio |
| Programming language | Kotlin |
| Build system | Gradle |
| Gradle version | 9.9.1 |
| Java runtime for Gradle | JetBrains Runtime 25 (bundled with Android Studio) |
| JVM testing framework | JUnit |
| Android testing framework | AndroidX Test |
| Database framework | Room |
| Database engine | SQLite |
| Version control | Git and GitHub |

### 4.2 Android testing environments

| Environment | Configuration | Purpose |
|---|---|---|
| Android emulator | Medium Phone, API 37 | Automated instrumented testing |
| Physical Android device | Samsung Galaxy S21 Ultra, SM-G998N | Service and privacy-control verification |
| Physical-device operating system | Android 15 | Selected real-device compatibility checks |

The physical-device verification was limited to one manufacturer.

Testing on a second physical Android device from a different manufacturer remains outstanding.

### 4.3 Development safeguard

The tested implementation contains the following development safeguard:

```kotlin
private const val LIVE_COLLECTION_READY = false
```

This prevents continuous live interaction collection.

The monitoring interface and authorization mechanisms can still be evaluated, but a successful monitoring request does not activate the behavioral feature collection pipeline.

`LIVE_COLLECTION_READY` must remain `false` until the outstanding privacy and controlled validation requirements have been addressed (Section 21.1).

## 5. Automated Testing Summary

### 5.1 Overall results

Both automated suites were rerun on commit 794c61f on November 30, 2026, after the commit was recorded at 16:54. The regression reports contained the following results.

| Test category | Executed | Passed | Failed | Skipped | Reported duration |
|---|---:|---:|---:|---:|---:|
| JVM unit tests | 354 | 354 | 0 | 0 | 1.080 s |
| Android instrumented tests | 62 | 62 | 0 | 0 | 3.427 s |
| Total | 416 | 416 | 0 | 0 | 4.507 s |

Both automated test reports indicate a success rate of 100%.

The reported durations represent test-report execution measurements. They do not represent the complete time required for compilation, emulator initialization, application installation, or Gradle task execution.

**Regression run details.** The following details are taken from the generated reports and the Gradle build log.

| Item | JVM unit tests | Android instrumented tests |
|---|---|---|
| Command (run from `android-app`) | `.\gradlew.bat clean assembleDebug testDebugUnitTest` | `.\gradlew.bat connectedDebugAndroidTest` |
| Build started | 17:47:13 | 17:48:26 |
| Build result | BUILD SUCCESSFUL in 57 s; 46 actionable tasks: 45 executed, 1 up-to-date | BUILD SUCCESSFUL in 24 s; 70 actionable tasks: 31 executed, 39 up-to-date |
| Report generated | 5:48:08 PM (17:48:08) | 5:48:50 PM (17:48:50) |
| Test environment | JVM (JetBrains Runtime 25 bundled with Android Studio) | Android emulator `emulator-5554`, Medium_Phone_API_37.0 (AVD) |
| Gradle version | 9.9.1 | 9.9.1 |

The unit-test task list (`clean assembleDebug testDebugUnitTest`) is recorded in the build log. The instrumented build reused the Gradle configuration cache, so its task list is not recorded; the log confirms that tests were run on Medium_Phone_API_37.0 (AVD). Its up-to-date tasks reused the outputs of the preceding clean build.

After the runs, HEAD was 794c61f (identical to `origin/master`), and the `android-app` directory contained no modified or untracked files. `LIVE_COLLECTION_READY` remained `false`.

**Earlier pre-commit run (historical).** Both suites had previously been executed on the development working tree before commit 794c61f was recorded, with the same test counts and outcome:

| Test category | Executed | Passed | Failed | Skipped | Reported duration | Time (local) |
|---|---:|---:|---:|---:|---:|---|
| JVM unit tests | 354 | 354 | 0 | 0 | 1.727 s | approx. 14:46 |
| Android instrumented tests | 62 | 62 | 0 | 0 | 1.314 s | 14:48:06 (report generated) |
| Total | 416 | 416 | 0 | 0 | 3.041 s | — |

Passing tests establish implementation behavior under the tested conditions only. They do not establish readiness for participant data collection; the limitations in Section 20 remain unresolved.

### 5.2 Manual testing summary

An additional 18 manual interface test cases were executed, and all passed.

| Verification category | Cases | Passed |
|---|---:|---:|
| JVM unit tests | 354 | 354 |
| Android instrumented tests | 62 | 62 |
| Manual interface tests | 18 | 18 |
| Total | 434 | 434 |

The automated results are supported by generated Gradle HTML reports.

The manual results are based on recorded developer verification rather than an automated test runner.

Additional physical-device checks and source-level reviews are documented separately and are not included in the total of 434 test cases.

## 6. JVM Unit Testing

### 6.1 Unit test results

The JVM test report of the regression run on commit 794c61f (Section 5.1) contains 354 tests distributed across 18 test classes.

| Test class | Tests | Passed | Failed | Skipped |
|---|---:|---:|---:|---:|
| ActivationRequestTest | 8 | 8 | 0 | 0 |
| FeatureCalculatorTest | 32 | 32 | 0 | 0 |
| WindowAccumulatorTest | 38 | 38 | 0 | 0 |
| WindowManagerTest | 58 | 58 | 0 | 0 |
| WindowMapperTest | 5 | 5 | 0 | 0 |
| FatigueReportValidatorTest | 15 | 15 | 0 | 0 |
| WindowValidatorTest | 30 | 30 | 0 | 0 |
| ExampleUnitTest | 1 | 1 | 0 | 0 |
| MonitoringGateTest | 6 | 6 | 0 | 0 |
| MonitoringSessionTest | 10 | 10 | 0 | 0 |
| PauseWritePermitTest | 10 | 10 | 0 | 0 |
| PrivacyEventFilterTest | 21 | 21 | 0 | 0 |
| PrivacyGenerationTest | 8 | 8 | 0 | 0 |
| PrivacyOperationTest | 10 | 10 | 0 | 0 |
| AppSwitchTrackerTest | 36 | 36 | 0 | 0 |
| EventClassifierTest | 13 | 13 | 0 | 0 |
| ScrollGestureTrackerTest | 30 | 30 | 0 | 0 |
| TypingTrackerTest | 23 | 23 | 0 | 0 |
| **Total** | **354** | **354** | **0** | **0** |

### 6.2 Unit test distribution

The unit tests can be grouped according to their principal implementation responsibilities.

| Component category | Tests | Percentage |
|---|---:|---:|
| Feature extraction and temporal aggregation | 230 | 65.0% |
| Monitoring authorization and privacy | 73 | 20.6% |
| Data validation and mapping | 50 | 14.1% |
| Default project test | 1 | 0.3% |
| Total | 354 | 100% |

These percentages describe the distribution of test cases rather than measured source-code coverage.

### 6.3 Event classification testing

EventClassifierTest contains 13 test cases.

The tests evaluate the classification of numerical text-change metadata.

The classification categories include:

- Typed-character events.
- Deletion events.
- Replacement-category events.
- Ignored events.
- Invalid events.

The tested classification conditions are:

| Added count | Removed count | Expected category |
|---:|---:|---|
| 1 | 0 | Typed character |
| 5 | 4 | Typed character |
| 0 | 1 | Deletion |
| 4 | 5 | Deletion |
| 8 | 0 | Replacement category |
| 0 | 5 | Replacement category |
| 8 | 2 | Replacement category |
| Int.MAX_VALUE | 0 | Replacement category |
| 5 | 5 | Ignored |
| 0 | 0 | Ignored |
| −1 | 0 | Invalid |
| 1 | −1 | Invalid |
| −1 | −1 | Invalid |

The classifier uses the net difference between added and removed character counts.

The tests verify implementation consistency with this numerical classification policy.

They do not establish that each classified event corresponds to an actual physical keystroke.

**Result:** 13 tests passed.

### 6.4 Typing tracker testing

TypingTrackerTest contains 23 test cases.

The tested behavior includes:

- Typed-character event counting.
- Deletion-event counting.
- Replacement-category event counting.
- Active typing duration accumulation.
- Maximum typing-gap handling.
- Invalid timestamp handling.
- Out-of-order observation handling.
- Timing-context interruption.
- Tracker reset behavior.

The active typing duration is estimated using eligible intervals between typing-related observations.

The maximum eligible interval is 2,000 milliseconds.

Representative boundary conditions include:

| Interval | Expected behavior |
|---:|---|
| 500 ms | Included in active typing duration |
| 2,000 ms | Included in active typing duration |
| 2,001 ms | Excluded from active typing duration |

The testing verifies the intended duration-estimation rules under synthetic timestamp sequences.

The tests verify the implemented definition. They do not address the dependence of typing speed on deletion timing or the inflation of speed estimates for short bursts ([feature-extraction.md](feature-extraction.md), Section 4.4).

**Result:** 23 tests passed.

### 6.5 Scrolling tracker testing

ScrollGestureTrackerTest contains 30 test cases.

The tested behavior includes:

- Scrolling event grouping.
- Gesture-duration calculation.
- Active scrolling duration.
- Gesture counting.
- Online variability calculation.
- Scroll-distance accumulation.
- Missing scroll-delta handling.
- Invalid timestamp handling.
- Out-of-order event rejection.
- Snapshot and reset behavior.

Scrolling events are grouped using a maximum inter-event interval of 300 milliseconds.

Representative boundary conditions include:

| Inter-event interval | Expected behavior |
|---:|---|
| 200 ms | Same gesture |
| 300 ms | Same gesture |
| 301 ms | New gesture |

The variability calculation uses the population standard deviation of gesture durations.

At least two gestures are required before a variability value is available.

The tests also evaluate nullable distance measurements when scroll-delta information is unavailable. In the tests, unavailable deltas are represented as null. Applications that report a delta of 0 instead of an undefined value are not covered; in the implementation, such values are recorded as zero distance ([feature-extraction.md](feature-extraction.md), Section 5.7).

**Result:** 30 tests passed.

### 6.6 Application-switch tracker testing

AppSwitchTrackerTest contains 36 test cases.

The tested behavior includes:

- Initial application reference establishment.
- Candidate application transitions.
- Minimum dwell-time confirmation.
- Repeated application observations.
- Cancelled candidate transitions.
- Invalid application identifiers.
- Invalid timestamps.
- Out-of-order observations.
- Context interruption.
- Window-counter reset.
- Complete tracker reset.

The minimum dwell time for confirming a candidate transition is 1,000 milliseconds.

Representative boundary conditions include:

| Candidate dwell time | Expected behavior |
|---:|---|
| 999 ms | Transition not confirmed |
| 1,000 ms | Transition confirmed |
| 1,500 ms | Transition confirmed |

The first observed application establishes the initial reference without increasing the application-switch counter.

Only confirmed transitions contribute to the resulting switch count.

The tests exercise the tracker in isolation. They do not cover its interaction with the privacy filter in the accessibility service, where every rejected event clears the foreground reference. As a result, switches made through the home screen, the recent-applications screen, or the notification shade are counted as zero switches in the integrated implementation ([implementation report](implementation-report.md), Section 6.4).

**Result:** 36 tests passed.

### 6.7 Feature calculator testing

FeatureCalculatorTest contains 32 test cases.

The tested behavior includes:

- Typing-speed calculation.
- Correction-ratio calculation.
- Minimum typing activity.
- Nullable feature handling.
- Complete-window determination.
- Partial-window determination.
- Temporal metadata validation.
- Behavioral feature propagation.

The minimum typing activity requirement is 20 typed-character events.

Representative threshold conditions include:

| Typed-character count | Expected behavior |
|---:|---|
| 0 | Typing features suppressed |
| 19 | Typing features suppressed |
| 20 | Typing features eligible |

A further test verifies that a large number of deletions does not bypass the suppression threshold.

Typing speed is calculated using the typed-character count and estimated active typing duration.

Correction ratio is calculated using deletion and typed-character event counts.

The tests verify the numerical implementation and suppression policy.

They do not establish that the selected thresholds are scientifically optimal for mental fatigue investigation.

**Result:** 32 tests passed.

### 6.8 Window accumulator testing

WindowAccumulatorTest contains 38 test cases.

The tests evaluate coordination between the individual feature trackers.

The tested behavior includes:

- Routing numerical text-change observations.
- Routing scrolling observations.
- Routing application-state observations.
- Combined feature snapshots.
- Non-typing event-quality counters.
- Exclusion of typing counts from generic event counters.
- Context interruption.
- Window-counter reset.
- Complete state reset.

The exclusion of typing-related counts from generic event counters supports the low-activity suppression policy.

This prevents generic event counters from directly exposing the suppressed typing-event totals.

**Result:** 38 tests passed.

### 6.9 Window manager testing

WindowManagerTest contains 58 test cases.

The tests evaluate temporal aggregation and observation-window lifecycle behavior.

The tested behavior includes:

- Monitoring initialization.
- Five-minute clock alignment.
- Temporal boundary handling.
- Complete-window finalization.
- Partial-window finalization.
- Zero-duration window rejection.
- Multiple-window advancement.
- Monitoring pause.
- Monitoring discard.
- Duplicate-window prevention.
- Wall-clock discontinuities.
- UTC-offset changes.
- Observation-gap protection.
- Recovery after timing discontinuities.

Each observation window has a nominal duration of 300,000 milliseconds.

The window interval is half-open:

[WindowStart, WindowEnd)

An observation at the end boundary belongs to the following window.

The implementation also uses a wall-clock deviation tolerance of 2,000 milliseconds and a maximum observation gap of 5,000 milliseconds.

Representative timing conditions include:

| Condition | Expected behavior |
|---|---|
| Positive coverage below 300,000 ms | Partial window |
| Coverage equal to 300,000 ms | Complete window |
| Zero monitored duration | No finalized summary |
| Observation exactly at window end | Assigned to following window |
| Observation gap of 4,999 ms | Existing timing state retained |
| Observation gap of 5,000 ms | Existing timing state retained |
| Observation gap of 5,001 ms | Unfinished window discarded and timing reinitialized |
| Wall-clock deviation of exactly 2,000 ms | Window continues |
| Forward or backward wall-clock jump above 2,000 ms | Unfinished window discarded and timing reinitialized |
| UTC-offset change | Unfinished window discarded and timing reinitialized |
| Monitoring resumed within an already finalized window | Resumed portion not stored; first finalized summary retained |

These tests evaluate the deterministic window-management logic.

The tests do not include screen-state handling, which is implemented in the accessibility service. Because monitoring stops whenever the screen is off or the device is locked, complete windows require uninterrupted monitoring availability with an interactive screen and unlocked device for the entire interval, and are expected to be infrequent ([feature-extraction.md](feature-extraction.md), Section 7.4).

They do not reproduce all operating-system scheduling conditions that may occur during continuous live monitoring.

**Result:** 58 tests passed.

## 7. Data Validation and Mapping Testing

### 7.1 Window mapper testing

WindowMapperTest contains five test cases.

The mapper converts a WindowSummary into an InteractionWindow database entity.

The tests evaluate the transfer of behavioral features and window metadata between the aggregation and persistence representations.

The mapping must preserve nullable fields and the numerical values required for subsequent research evaluation.

**Result:** 5 tests passed.

### 7.2 Window validator testing

WindowValidatorTest contains 30 test cases.

The validator checks structural and numerical consistency before behavioral window insertion.

The evaluated validation conditions include:

- Nonnegative start timestamps.
- Clock-aligned observation windows.
- Correct window duration.
- Valid UTC offsets.
- Positive monitoring coverage.
- Coverage not exceeding the nominal window duration.
- Consistency between coverage and completeness.
- Nonnegative event counters.
- Consistent nullable typing fields.
- Minimum typing activity.
- Valid typing-speed values.
- Valid correction-ratio values.
- Valid scrolling durations.
- Valid scrolling variability.
- Nonnegative application-switch counts.

Invalid summaries are rejected before database insertion.

These tests support database consistency but do not validate the scientific interpretation of the measurements.

**Result:** 30 tests passed.

### 7.3 Fatigue report validator testing

FatigueReportValidatorTest contains 15 test cases.

The tests evaluate the structural validity of planned subjective assessment records.

The evaluated conditions include:

- Valid scheduled-prompt timestamps.
- Valid response timestamps.
- Self-initiated assessment representation.
- Unanswered scheduled-prompt representation.
- Consistency between response timestamps and scores.
- Valid UTC offsets.
- Valid KSS scores.
- Temporal ordering of prompts and responses.
- Rejection of records with neither a prompt nor a response timestamp.
- Rejection of negative prompt timestamps.
- Rejection of manually assigned primary keys.

The permitted KSS score range is 1–9.

Representative validation conditions include:

| Condition | Expected behavior |
|---|---|
| KSS score of 1 | Valid |
| KSS score of 9 | Valid |
| KSS score of 0 | Invalid |
| KSS score of 10 | Invalid |
| Unanswered prompt with null response and score | Valid |
| Response timestamp without a score | Invalid |
| Score without a response timestamp | Invalid |
| Response before scheduled prompt | Invalid |

The assessment persistence structure is implemented, but participant-facing assessment collection remains planned.

**Result:** 15 tests passed.

## 8. Monitoring Authorization and Privacy Unit Testing

### 8.1 Monitoring gate testing

MonitoringGateTest contains six test cases.

The tests evaluate the basic monitoring authorization mechanism.

The monitoring gate starts in a disabled state and provides controlled authorization through generation-based operations.

The tested behavior supports the requirement that monitoring must not automatically become active without explicit authorization.

**Result:** 6 tests passed.

### 8.2 Activation request testing

ActivationRequestTest contains eight test cases.

The tests evaluate the validity of activation requests when monitoring or privacy state changes.

| Test ID | Test method | Tested scenario | Result |
|---|---|---|---|
| AR01 | activationRequestIsValidInitially | Initial activation request is valid while the gate remains closed | Pass |
| AR02 | validRequestCanOpenMonitoring | A current activation request can open the gate | Pass |
| AR03 | newerRequestInvalidatesOlderRequest | A newer activation request invalidates an older request | Pass |
| AR04 | closingGateInvalidatesActivationRequest | Closing the gate invalidates a previous request | Pass |
| AR05 | privacyOperationRejectsNewActivationRequest | Active privacy operation rejects new activation requests | Pass |
| AR06 | privacyOperationInvalidatesExistingRequest | Starting a privacy operation invalidates an existing request | Pass |
| AR07 | oldRequestRemainsInvalidAfterPrivacyOperation | An obsolete request remains invalid after privacy-operation completion | Pass |
| AR08 | freshRequestCanActivateAfterPrivacyOperation | A fresh request can activate monitoring after privacy-operation completion | Pass |

Test IDs correspond to the AR01–AR08 comments in `ActivationRequestTest.kt`.

These tests evaluate the generation-based activation mechanism.

**Result:** 8 tests passed.

### 8.3 Monitoring session testing

MonitoringSessionTest contains 10 test cases.

The tests evaluate monitoring-session validity across authorization changes.

The session identifier is derived from the current monitoring generation.

A session becomes invalid when the monitoring gate is closed or a newer generation replaces it.

The tests support the requirement that previously authorized work must not automatically become part of a newly activated monitoring session.

**Result:** 10 tests passed.

### 8.4 Pause write permit testing

PauseWritePermitTest contains 10 test cases.

The tests evaluate authorization for eligible final-window persistence after ordinary monitoring termination.

The tested behavior includes:

- Permit issuance during an active monitoring session.
- Rejection of unauthorized permit issuance.
- Permit validity after ordinary monitoring closure.
- Single-use consumption.
- Privacy-generation invalidation.
- Rejection during active privacy operations.

The permit mechanism distinguishes eligible final-window writes from ordinary monitoring-session writes.

It does not guarantee that a permitted database insertion will complete successfully.

**Result:** 10 tests passed.

### 8.5 Privacy event filter testing

PrivacyEventFilterTest contains 21 test cases.

The tests evaluate event eligibility and the implemented sensitive-context exclusion policy.

The evaluated rejection conditions include:

- Monitoring disabled.
- Password event.
- Missing application identifier.
- Blank application identifier.
- Research application's own package.
- Excluded application package.
- Unsupported event category.

The implemented exclusion set contains 19 package identifiers representing selected system interfaces and settings, keyboards, launchers, permission controllers, password managers, authentication applications, and Samsung Pass.

The tests exercise 16 of the 19 identifiers individually. The identifiers com.samsung.android.app.settings, com.swiftkey.swiftkeyconfigurator, and com.touchtype.swiftkey are not individually tested.

The tests establish consistency with the implemented filtering rules, not the correctness of the list itself. The password-manager test checks the identifiers in the exclusion list, including com.bitwarden.passwordmanager and com.agilebits.onepassword, which do not match the current Google Play listings of Bitwarden (com.x8bit.bitwarden) and 1Password (com.onepassword.android) ([implementation report](implementation-report.md), Section 11.3). The login-context exclusions described in the [privacy design](../month-2/privacy-design.md) (Section 5.2) are not implemented and therefore not tested.

They do not demonstrate exhaustive recognition of sensitive applications or confidential interaction contexts.

**Result:** 21 tests passed.

### 8.6 Privacy generation testing

PrivacyGenerationTest contains eight test cases.

The tests evaluate privacy-generation changes and the validity of previously authorized persistence operations.

The privacy generation is maintained separately from the ordinary monitoring generation.

This separation allows ordinary monitoring pauses to preserve eligible final-window permits while consent withdrawal and data deletion invalidate them.

**Result:** 8 tests passed.

### 8.7 Privacy operation testing

PrivacyOperationTest contains 10 test cases.

The tests evaluate exclusive privacy-operation authorization.

The evaluated behavior includes privacy-operation initiation, monitoring closure, operation identity, activation blocking, and privacy-operation completion.

The implementation leaves monitoring disabled after completing a privacy operation.

**Result:** 10 tests passed.

### 8.8 Default project test

ExampleUnitTest contains one default project-level unit test.

This test provides basic test-environment verification and is not a substantive behavioral or privacy validation test.

**Result:** 1 test passed.

### 8.9 Unit testing conclusion

All 354 JVM unit tests passed in the regression run on commit 794c61f, as they had in the earlier pre-commit run (Section 5.1).

The results provide evidence that the tested computational, validation, and authorization components behave consistently with their specified test expectations.

The test count does not establish complete source-code coverage or the absence of implementation defects.

## 9. Android Instrumented Testing

### 9.1 Instrumented testing purpose

Android instrumented tests evaluate functionality requiring the Android runtime and Room database infrastructure.

The tests use controlled synthetic records rather than real participant interaction data.

The principal testing areas include:

- Database insertion and retrieval.
- Entity persistence.
- Repository validation.
- Duplicate-window handling.
- Temporal database queries.
- Disk persistence.
- Monitoring-session authorization.
- Database synchronization.
- Final-window persistence authorization.
- Consent and privacy lifecycle coordination.
- Database deletion.

### 9.2 Instrumented test results

The generated Android test report of the regression run on commit 794c61f (Section 5.1) contains 62 tests.

| Package | Tests | Failures | Skipped | Duration |
|---|---:|---:|---:|---:|
| com.sunderiya.burnoutdetector | 1 | 0 | 0 | 0.002 s |
| com.sunderiya.burnoutdetector.data | 28 | 0 | 0 | 2.661 s |
| com.sunderiya.burnoutdetector.data.local | 25 | 0 | 0 | 0.673 s |
| com.sunderiya.burnoutdetector.data.repository | 8 | 0 | 0 | 0.091 s |
| Total | 62 | 0 | 0 | 3.427 s |

The report was generated by Gradle 9.9.1 on November 30, 2026, at 5:48:50 PM (17:48:50), using the emulator `emulator-5554` (Medium_Phone_API_37.0).

In the earlier pre-commit run, the same 62 tests passed with package durations of 0.002 s, 0.864 s, 0.365 s, and 0.083 s (total 1.314 s; report generated at 2:48:06 PM).

The reported success rate is 100%.

### 9.3 Instrumented test organization

Based on the recorded development test suites, the instrumented tests are organized as follows.

| Testing area | Tests |
|---|---:|
| InteractionWindowDao | 10 |
| FatigueReportDao | 10 |
| Repository operations | 8 |
| Disk persistence | 5 |
| Database coordination | 16 |
| Privacy lifecycle coordination | 12 |
| Default Android instrumentation test | 1 |
| Total | 62 |

The generated package-level report confirms the aggregate counts. Individual test responsibilities are described using the recorded development test cases.

## 10. Database Testing

### 10.1 Interaction window DAO testing

Ten instrumented test cases evaluate the interaction-window persistence interface.

The tested behavior includes:

- Insertion of synthetic behavioral summaries.
- Retrieval of stored records.
- Retrieval by observation-window start time.
- Preservation of suppressed and unavailable (null) fields.
- Chronological ordering of retrieved windows.
- Temporal range queries using end-time boundaries.
- Complete-window filtering.
- Duplicate-window handling.
- Record counting.
- Latest-window retrieval.
- Record deletion.

The unique start-time constraint prevents multiple stored records for the same observation-window start.

The insertion policy retains the existing record when a conflict occurs.

**Result:** 10 tests passed.

### 10.2 Fatigue report DAO testing

Ten instrumented test cases evaluate the subjective assessment persistence interface.

The tested behavior includes:

- Scheduled-prompt insertion.
- Self-initiated assessment insertion.
- Unanswered-prompt representation.
- Assessment-response recording.
- Prevention of overwriting an already answered prompt.
- Rejection of invalid response values.
- Answered-assessment retrieval.
- Temporal assessment queries.
- Scheduled-prompt counting.
- Answered-prompt counting.
- Record deletion.

These tests use synthetic assessment records.

They do not demonstrate that the planned participant-facing assessment interface or notification scheduling has been implemented.

**Result:** 10 tests passed.

### 10.3 Repository testing

Eight instrumented test cases evaluate repository-level persistence behavior.

The repository validates behavioral summaries and fatigue assessment records before insertion.

The tests evaluate the integration between the validation layer, mapping layer, and database access interfaces.

The tested behavior includes:

- Saving and retrieving a valid window.
- Rejecting an invalid window before insertion.
- Preserving suppressed typing fields during persistence.
- Preventing duplicate window persistence.
- Filtering complete windows for research use.
- Saving a prompt and recording its response.
- Rejecting an invalid fatigue report before insertion.
- Retrieving the windows from the preceding 30 minutes.

The results support the intended separation between numerical validation and database persistence.

**Result:** 8 tests passed.

### 10.4 Disk persistence testing

Five instrumented test cases evaluate disk-backed database behavior.

The tests use controlled temporary database files to examine persistence and database lifecycle behavior:

- Creating the database file in application-private storage.
- Preserving records after closing and reopening the database.
- Preventing duplicates after reopening.
- Deleting the database and its associated files.
- Creating an empty database after deletion.

The verification provides evidence beyond purely in-memory database testing.

However, these tests do not establish persistence behavior under every possible Android process termination or device restart scenario.

**Result:** 5 tests passed.

## 11. Database Coordination Testing

### 11.1 Testing purpose

DatabaseCoordinator manages serialized database access and validates monitoring authorization before behavioral window persistence.

The coordination tests evaluate whether stale monitoring sessions and invalid final-window permits are rejected.

They also evaluate selected interactions between database access and privacy-sensitive deletion operations.

### 11.2 Test cases

| Test ID | Test method | Tested scenario | Result |
|---|---|---|---|
| DC01 | activeSessionCanSaveWindow | An active monitoring session can save a window | Pass |
| DC02 | duplicateWindowReturnsDuplicate | A duplicate window returns DUPLICATE and does not overwrite the stored record | Pass |
| DC03 | closedSessionCannotSaveWindow | A closed monitoring session cannot save a window | Pass |
| DC04 | outdatedSessionCannotSaveWindow | An obsolete session is rejected while the new session can save | Pass |
| DC05 | privacyOperationBlocksWrites | An active privacy operation blocks ordinary window writes | Pass |
| DC06 | rejectedWriteDoesNotCreateDatabase | A rejected write does not create the database file | Pass |
| DC07 | authorizedPartialWindowSavedAfterPause | A valid pause permit saves a partial window after the monitoring gate closes | Pass |
| DC08 | consumedPermitCannotSaveAnotherWindow | A consumed pause permit cannot save a second window | Pass |
| DC09 | privacyOperationRejectsPausePermit | A privacy operation invalidates an existing pause permit, and the rejected write does not create the database file | Pass |
| DC10 | oldPermitCannotRecreateDeletedDatabase | A pause permit issued before database deletion cannot recreate the deleted database | Pass |
| DC11 | pauseWriteRespectsDuplicateProtection | A pause write for an already stored window returns DUPLICATE and keeps the existing complete record | Pass |
| DC12 | deletionRemovesDatabaseFiles | Deletion removes the database file and its -wal, -shm, and -journal files | Pass |
| DC13 | reopenedDatabaseIsEmptyAfterDeletion | After deletion, the reopened database contains no windows or fatigue reports, and monitoring remains disabled | Pass |
| DC14 | deletionRejectedDuringActiveMonitoring | Deletion is rejected while monitoring is allowed | Pass |
| DC15 | queuedWriteRejectedAfterInvalidation | A write queued behind the database mutex is rejected after pending writes are invalidated | Pass |
| DC16 | deletionWaitsForExistingOperation | Deletion waits for an in-progress coordinated database operation and then removes the database | Pass |

Test IDs correspond to the DC01–DC16 comments in `DatabaseCoordinatorTest.kt`; each ID maps to exactly one test method.

### 11.3 Database deletion verification

The deletion implementation checks the absence of the following files:

- burnout_detector.db
- burnout_detector.db-wal
- burnout_detector.db-shm
- burnout_detector.db-journal

The tests evaluate logical database deletion and rejection of obsolete write authorization.

A reopened database is expected to contain no previous research records.

The verification does not establish forensic secure erasure.

### 11.4 Concurrency interpretation

The coordinator uses a coroutine mutex to serialize coordinated database operations.

Authorization is checked after the mutex is acquired.

This reduces the risk that a queued operation proceeds using authorization that became invalid while waiting.

However, authorization checking and insertion are not one atomic operation.

An insertion that has already passed authorization may finish after the monitoring gate closes.

The deletion operation subsequently synchronizes with coordinated database access and removes the database.

The tests evaluate selected controlled execution sequences rather than every possible coroutine interleaving.

**Result:** 16 tests passed.

## 12. Privacy Lifecycle Testing

### 12.1 Testing purpose

The privacy lifecycle tests evaluate the interaction between monitoring authorization, persistent consent preferences, lifecycle coordination, and local database operations.

The tests distinguish ordinary monitoring pause from consent withdrawal and explicit research-data deletion.

### 12.2 Test cases

| Test ID | Test method | Tested scenario | Result |
|---|---|---|---|
| PL01 | activationWithoutConsentRejected | Monitoring activation without consent is rejected | Pass |
| PL02 | activationWithConsentAllowed | Monitoring activation with valid consent is permitted | Pass |
| PL03 | pauseRetainsConsentAndRecords | Monitoring pause retains consent and stored behavioral data | Pass |
| PL04 | withdrawalClearsConsent | Consent withdrawal removes consent and disables monitoring | Pass |
| PL05 | withdrawalRetainsRecords | Consent withdrawal retains previously stored behavioral and assessment records | Pass |
| PL06 | deletionRemovesBothTablesAndFiles | Data deletion removes database files and reopening produces empty tables | Pass |
| PL07 | deletionRetainsConsent | Data deletion retains consent and disables monitoring | Pass |
| PL08 | deletionAfterWithdrawalSucceeds | Data deletion remains available after consent withdrawal | Pass |
| PL09 | activationDuringPrivacyOperationRejected | Monitoring activation is rejected during an active privacy operation | Pass |
| PL10 | consentDuringPrivacyOperationRejected | Consent acceptance is rejected during an active privacy operation | Pass |
| PL11 | withdrawalContinuesAfterStopFailure | Injected stop-handler failure during withdrawal does not prevent subsequent consent cleanup | Pass |
| PL12 | deletionContinuesAfterStopFailure | Injected stop-handler failure during deletion does not prevent subsequent database cleanup | Pass |

Test IDs correspond to the PL01–PL12 comments in `PrivacyLifecycleTest.kt`.

### 12.3 Failure-injection testing

Selected privacy lifecycle tests introduce a controlled exception in the registered monitoring stop handler.

The purpose is to verify that subsequent cleanup steps are still attempted when an earlier operation fails.

The withdrawal failure scenario verifies that consent cleanup can proceed while existing behavioral records are retained.

The deletion failure scenario verifies that database deletion can proceed while the consent preference is retained.

In both scenarios, monitoring remains disabled and the operation still reports failure to the caller.

These tests support the implementation's cleanup-continuation policy.

They do not reproduce actual storage corruption, operating-system process termination, or every possible database deletion failure.

### 12.4 Privacy behavior comparison

| Expected behavior | Pause | Withdraw consent | Delete data |
|---|---|---|---|
| Monitoring disabled | Yes | Yes | Yes |
| Consent retained | Yes | No | Yes |
| Existing research records retained | Yes | Yes | No |
| Eligible unfinished window may be preserved | Yes | No | No |
| Previously issued privacy-sensitive permits invalidated | Not necessarily | Yes | Yes |

The implemented operations provide separate controls over monitoring authorization, participation consent, and local research-data retention.

**Result:** 12 tests passed.

## 13. Manual User Interface Testing

### 13.1 Testing purpose

Manual interface testing evaluates the behavior of the Jetpack Compose interface from the user's perspective.

The tests focus on consent information, monitoring controls, confirmation dialogs, state restoration, and privacy operations.

The results are based on recorded developer execution and observation.

### 13.2 Manual test cases

| Test ID | Test procedure | Expected result | Result |
|---|---|---|---|
| UI01 | Launch application without stored consent | Research consent screen displayed | Pass |
| UI02 | Leave consent checkbox unchecked | Accept consent button disabled | Pass |
| UI03 | Select consent checkbox | Accept consent button enabled | Pass |
| UI04 | Accept consent | Home screen displayed with monitoring paused | Pass |
| UI05 | Select Enable monitoring | Monitoring requested status displayed | Pass |
| UI06 | Select Pause monitoring | Monitoring paused status displayed | Pass |
| UI07 | Rotate the device | Relevant interface and consent state retained | Pass |
| UI08 | Force-stop and reopen application | Consent retained and monitoring paused | Pass |
| UI09 | Select Delete stored data | Deletion confirmation dialog displayed | Pass |
| UI10 | Cancel deletion confirmation | No deletion operation initiated | Pass |
| UI11 | Confirm data deletion | Successful operation feedback displayed | Pass |
| UI12 | Inspect interface after deletion | Consent retained and monitoring paused | Pass |
| UI13 | Select Withdraw consent | Withdrawal confirmation dialog displayed | Pass |
| UI14 | Cancel withdrawal confirmation | Consent remains unchanged | Pass |
| UI15 | Confirm consent withdrawal | Consent screen displayed | Pass |
| UI16 | Inspect consent screen after withdrawal | Data deletion remains available without renewed consent | Pass |
| UI17 | Confirm deletion without accepting consent again | Successful deletion feedback displayed | Pass |
| UI18 | Force-stop and reopen after withdrawal | Previously withdrawn consent is not restored | Pass |

### 13.3 Manual testing interpretation

All 18 manual interface cases passed.

The results support the expected interface transitions and privacy-control behavior under the tested conditions.

The tests do not establish comprehensive usability, accessibility, localization, or persistent failure-recovery behavior.

The monitoring-request interface is deliberately distinguished from active interaction collection.

Because `LIVE_COLLECTION_READY` remains `false`, the "Monitoring requested" status does not indicate that continuous behavioral data collection has started.

The manual cases do not cover two interface behaviors required by the [privacy design](../month-2/privacy-design.md), because they are not yet implemented: opening Android's accessibility settings after consent acceptance (Section 4.2) and explaining how to disable the accessibility service (Section 9).

## 14. Physical Android Device Verification

### 14.1 Device configuration

Physical-device verification was performed using:

| Property | Value |
|---|---|
| Manufacturer | Samsung |
| Model | Galaxy S21 Ultra |
| Model identifier | SM-G998N |
| Android version | Android 15 |
| Debugging interface | Android Debug Bridge |

The device was connected to the development environment for controlled application verification.

### 14.2 Accessibility service connectivity

The accessibility service was enabled through Android accessibility settings.

The recorded diagnostic messages included:

```text
Accessibility service connected
DataStore observer started
DataStore emitted: allowed=false
```

These messages provide evidence that the service connected and began observing the effective monitoring preference.

The initial false authorization value is consistent with the default disabled monitoring state.

### 14.3 Monitoring and privacy-control checks

The following physical-device checks were recorded.

| Check ID | Procedure | Observed result |
|---|---|---|
| RD01 | Request monitoring activation | Monitoring requested status and allowed=true diagnostic state |
| RD02 | Pause monitoring | Monitoring paused status and allowed=false diagnostic state |
| RD03 | Request monitoring and confirm data deletion | Successful operation feedback; consent retained and monitoring paused |
| RD04 | Request monitoring and confirm consent withdrawal | Consent screen displayed; deletion remains available |
| RD05 | Perform selected typing, scrolling and application interactions while live collection is disabled | No monitoring-start or window-save diagnostic messages reported |

The checks demonstrate selected physical-device integration behavior.

RD05 evaluates the effect of `LIVE_COLLECTION_READY = false` rather than the accuracy of live behavioral feature extraction.

### 14.4 Local database inspection

Following the controlled privacy operations, the application's database directory was inspected using Android Debug Bridge.

The recorded output was:

```text
ls: databases: No such file or directory
```

This indicates that the inspected database directory was absent at the time of verification.

The observation provides supporting evidence that the application did not retain a database at the inspected location.

Because live collection was disabled, this check does not demonstrate deletion of previously collected real participant data.

Populated synthetic database deletion was evaluated separately through instrumented tests.

### 14.5 Physical-device verification limitations

The physical-device checks were limited to selected functionality on one Samsung Android device.

The following activities remain outstanding:

- Continuous live behavioral monitoring.
- Real-world typing feature accuracy.
- Real-world scrolling feature accuracy.
- Real-world application-switch estimation.
- Extended screen-state transition testing, including the case in which the one-second timer detects screen-off before the broadcast is handled and the partial window is discarded.
- Long-duration background service testing.
- Battery consumption measurement.
- Compatibility testing on a second physical device from another manufacturer.

## 15. Source-Level Privacy Verification

### 15.1 Verification purpose

A source-level privacy review was conducted to identify potentially inappropriate interaction-content access, unnecessary logging, and database operations that bypass the intended coordination architecture.

The review focused on the production implementation rather than only the automated test environment.

### 15.2 Interaction-content access review

The reviewed source searches included selected identifiers associated with:

- Accessibility event text.
- Previous text content.
- Accessibility node sources.
- Content descriptions.
- Active window root nodes.
- Text retrieval methods.

The reviewed searches did not identify intentional retrieval of typed messages or accessibility node contents in the monitoring implementation.

Some unrelated matches were associated with ordinary user-interface code.

The monitoring service uses selected numerical event metadata and temporary application identifiers.

The review supports the intended data-minimization design.

It does not establish a formal proof that sensitive information can never be accessed.

### 15.3 Logging review

The integrated monitoring service was reviewed for diagnostic output.

The reviewed logging statements describe:

- Service connectivity.
- Preference observation.
- Boolean authorization state.
- Monitoring lifecycle transitions.
- Window persistence outcomes.
- Operational failures.

The reviewed service does not intentionally log typed messages, application identifiers, or complete behavioral summaries.

The logging review is limited to the inspected implementation and does not constitute a complete runtime information-flow analysis.

### 15.4 Application configuration review

The source configuration review identified the following privacy-oriented settings.

| Configuration | Result |
|---|---|
| INTERNET permission in source manifest | Not declared |
| Accessibility window-content retrieval | Disabled |
| Screenshot collection functionality | Not implemented |
| Application backup | Disabled |
| Backup and transfer exclusion rules | Configured |
| Separate raw interaction-event table | Not defined |

The merged manifest of the debug build was subsequently inspected ([implementation report](implementation-report.md), Section 11.6). It declares no INTERNET permission and retains `android:allowBackup="false"`. Its only permission is the signature-level `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` added automatically by AndroidX Core. The merged manifest of the build distributed to participants must be re-verified.

Physical device-to-device transfer behavior remains untested.

### 15.5 Database access review

The reviewed production source paths route behavioral window persistence through DatabaseCoordinator.

The lifecycle coordinator invokes the coordinated database deletion mechanism.

The source review did not identify selected unsafe database configuration patterns, including main-thread query enabling and destructive migration fallback.

The review supports the intended centralized persistence architecture.

It does not establish exhaustive verification of every possible database access path.

## 16. Boundary-Value Testing Summary

The implementation uses several predefined thresholds.

The following table summarizes representative boundary conditions addressed by the testing strategy.

| Parameter | Boundary | Expected behavior |
|---|---:|---|
| Maximum typing interval | 2,000 ms | Included |
| Typing interval above threshold | 2,001 ms | Excluded |
| Minimum typing activity | 20 events | Typing features eligible |
| Typing activity below threshold | 19 events | Typing features suppressed |
| Maximum scroll grouping interval | 300 ms | Same gesture |
| Scroll grouping interval above threshold | 301 ms | New gesture |
| Minimum application dwell time | 1,000 ms | Transition eligible for confirmation |
| Application dwell time below threshold | 999 ms | Transition not confirmed |
| Minimum gestures for variability | 2 gestures | Variability eligible |
| Nominal window duration | 300,000 ms | Complete when fully monitored |
| Zero monitored duration | 0 ms | No finalized summary |
| Maximum observation gap | 5,000 ms | Timing state retained |
| Observation gap above threshold | 5,001 ms | Timing state reinitialized |
| Clock deviation tolerance | 2,000 ms | Window continues |
| Minimum KSS score | 1 | Valid |
| Maximum KSS score | 9 | Valid |
| KSS score outside range | 0 or 10 | Invalid |

The table summarizes implementation-level boundary expectations.

These thresholds are engineering decisions and require further empirical evaluation before their suitability for fatigue-related research can be established.

## 17. Requirements Verification

### 17.1 Functional implementation verification

| Requirement area | Verification method | Status |
|---|---|---|
| Numerical text-change classification | JVM unit tests | Verified under synthetic inputs |
| Typing feature calculation | JVM unit tests | Verified under synthetic inputs |
| Scrolling feature calculation | JVM unit tests | Verified under synthetic inputs |
| Application-switch estimation | JVM unit tests | Tracker verified under synthetic inputs; integrated counting through launcher and system windows defective (Section 6.6) |
| Five-minute temporal aggregation | JVM unit tests | Verified under synthetic inputs |
| Local behavioral persistence | Instrumented tests | Verified with synthetic records |
| Fatigue assessment persistence | Instrumented tests | Verified with synthetic records |
| Consent acceptance | Instrumented and manual testing | Verified under tested conditions |
| Monitoring authorization | Unit, instrumented and manual testing | Verified under tested conditions |
| Monitoring pause | Instrumented and manual testing | Verified under tested conditions |
| Consent withdrawal | Instrumented and manual testing | Verified under tested conditions |
| Local database deletion | Instrumented and physical-device checks | Verified within tested scope |
| Privacy event filtering | Unit tests and source review | Verified against implemented rules; two password-manager identifiers incorrect (Section 8.5) |
| Login-context exclusions | — | Not implemented |
| Accessibility service connectivity | Physical-device checks | Verified on one device |
| Live event-processing accuracy | Controlled live testing required | Pending |
| Subjective assessment interface | Future implementation | Pending |
| Personalized baseline construction | Future implementation | Pending |
| Anomaly detection | Future implementation | Pending |
| Research-data export | Future implementation | Pending |

### 17.2 Nonfunctional verification

| Requirement area | Current verification status |
|---|---|
| Data minimization | Supported by source review and database schema |
| Local storage | Supported by database implementation and instrumented tests |
| Duplicate prevention | Verified through automated testing |
| Selected concurrency safeguards | Verified through controlled automated scenarios |
| Ordinary Activity recreation | Manually verified |
| Monitoring disabled after process restart | Manually verified |
| Persistent privacy-failure recovery | Not implemented |
| Battery efficiency | Not measured |
| Extended background reliability | Not measured |
| Cross-manufacturer compatibility | Not completed |
| Comprehensive security assessment | Not completed |
| Scientific validity | Not evaluated |

## 18. Build and Regression Verification

### 18.1 Build verification

The regression run on commit 794c61f started with a clean build. The command `.\gradlew.bat clean assembleDebug testDebugUnitTest` completed with BUILD SUCCESSFUL in 57 s, executing 45 of 46 actionable tasks. The subsequent instrumented build completed with BUILD SUCCESSFUL in 24 s, executing 31 of 70 actionable tasks and reusing the up-to-date outputs of the clean build.

The earlier pre-commit build was incremental, with previously completed Gradle tasks reported as up to date, and was therefore not a clean-build verification.

### 18.2 Regression testing

Regression testing was performed following the integration of monitoring lifecycle coordination, database synchronization, privacy safeguards, and the user interface.

The regression reports for commit 794c61f (Section 5.1) contained:

- 354 successful JVM unit tests.
- 62 successful Android instrumented tests.
- Zero automated test failures.
- Zero skipped automated tests.

The regression results provide evidence that the integrated changes in commit 794c61f did not cause failures in the existing executed test suites. The earlier pre-commit run of the development working tree produced the same counts and outcome.

### 18.3 Version control verification

The integrated implementation was committed using the following revision:

```text
794c61f Integrate monitoring lifecycle, privacy safeguards and consent UI
```

The commit was successfully pushed to the remote GitHub repository.

The working tree was clean after the push.

The regression run reported in Section 5.1 was made after this commit was recorded, with HEAD at 794c61f and no modifications in the `android-app` directory. The earlier pre-commit run was made before the commit.

The testing documentation is prepared separately from the integrated implementation commit.

## 19. Test Reproduction

### 19.1 JVM unit tests

From the repository root, navigate to the Android application directory.

```powershell
cd android-app
```

Execute a clean application build and the JVM unit tests (the command used for the regression run in Section 5.1):

```powershell
.\gradlew.bat clean assembleDebug testDebugUnitTest
```

Open the generated unit test report:

```powershell
Start-Process ".\app\build\reports\tests\testDebugUnitTest\index.html"
```

### 19.2 Android instrumented tests

Start the intended Android emulator and verify that the testing device is available.

Execute:

```powershell
.\gradlew.bat connectedDebugAndroidTest
```

Open the generated instrumented test report:

```powershell
Start-Process ".\app\build\reports\androidTests\connected\debug\index.html"
```

Only the intended testing environment should be connected when reproducing the recorded single-environment instrumented results.

### 19.3 Optional fresh regression execution

To force the selected Gradle tasks to execute again rather than relying on up-to-date task results, the following command may be used:

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest connectedDebugAndroidTest --rerun-tasks
```

This command is provided for future reproduction and is not presented as an additional completed test execution. The regression run in Section 5.1 used a clean build instead (Section 19.1).

### 19.4 Testing restrictions

`LIVE_COLLECTION_READY` must remain `false` during reproduction of the recorded test results.

No participant interaction data is required for the existing automated test suites.

## 20. Testing Limitations

### 20.1 Synthetic testing limitations

Most computational tests use predefined synthetic observations.

This allows deterministic verification but does not reproduce the full variability of real smartphone interaction behavior.

Actual accessibility events may be affected by:

- Keyboard implementation differences.
- Autocorrection and predictive text.
- Clipboard operations.
- Application-specific behavior.
- Accessibility event batching.
- Operating-system scheduling delays.
- Manufacturer-specific restrictions.

### 20.2 Live collection limitations

Continuous live behavioral collection remains disabled (`LIVE_COLLECTION_READY = false`).

Therefore, the current testing results do not establish end-to-end live event acquisition, feature calculation, and persistence reliability.

Controlled live validation remains necessary before participant-facing deployment.

### 20.3 Device coverage limitations

Only one physical Android device has been used for the current physical-device checks.

The planned cross-manufacturer verification remains incomplete.

The results must not be generalized to all Android devices.

### 20.4 Privacy filtering limitations

The privacy filter uses password-event detection and a fixed package exclusion set.

Automated tests establish consistency with these implemented rules.

They do not demonstrate that every sensitive interaction or confidential application can be recognized.

In addition, the login-context exclusions described in the privacy design are not implemented, two password-manager identifiers in the exclusion list do not match the currently distributed applications, and three of the 19 identifiers are not individually tested (Section 8.5).

### 20.5 Persistent recovery limitations

The current privacy-operation recovery state is maintained in memory.

A complete process restart clears this recovery state.

Although the monitoring gate initializes to false, an incomplete privacy operation may not be remembered after process termination.

Persistent recovery protection must be implemented and tested before enabling participant collection.

### 20.6 Concurrency limitations

The automated tests evaluate selected authorization and database synchronization scenarios.

They do not exhaustively explore all possible coroutine execution orders.

An already authorized insertion may finish after monitoring authorization is revoked.

Additional concurrency and failure-injection testing is required.

### 20.7 Storage failure limitations

The current failure-injection tests evaluate selected exceptions originating from the monitoring stop handler.

They do not comprehensively reproduce:

- Actual DataStore corruption.
- Database corruption.
- Storage exhaustion.
- File-system permission failures.
- Unexpected process termination during privacy operations.
- Every possible database deletion failure.

### 20.8 Test coverage limitations

The number of passing tests is not equivalent to measured code coverage.

No statement of complete statement, branch, or path coverage is made.

A 100% test success rate means that all executed tests satisfied their assertions.

It does not guarantee that the implementation is free from defects.

### 20.9 Performance limitations

The reported test durations describe automated test execution.

They do not establish runtime application performance.

Continuous monitoring battery consumption, CPU usage, memory consumption, and long-duration reliability have not yet been measured.

### 20.10 Scientific evaluation limitations

The current tests evaluate software implementation correctness.

They do not evaluate whether the extracted behavioral measurements can reliably detect mental fatigue.

The Karolinska Sleepiness Scale is intended as a subjective sleepiness proxy relevant to the research methodology rather than a direct burnout measurement.

Personalized baseline construction, anomaly detection, and empirical evaluation remain future research activities.

### 20.11 Feature-definition and integration limitations

The automated tests verify the implemented component behavior. They do not reveal the following properties of the integrated implementation, which are documented in the [feature extraction](feature-extraction.md) and [implementation](implementation-report.md) reports:

- **Application switching.** Switches made through the home screen, the recent-applications screen, or the notification shade are counted as zero switches, because the privacy filter clears the foreground reference. No test covers the interaction between the accessibility service, the privacy filter, and the application-switch tracker (implementation report, Section 6.4).
- **Typing speed.** For a fixed typed-character count, additional deletion-related duration can reduce the estimated typing speed, and the first eligible event of a short burst can inflate it (feature extraction, Section 4.4).
- **Scroll distance.** Applications that report a delta of 0 instead of an undefined value are recorded as zero distance rather than as missing (feature extraction, Section 5.7).
- **Window completeness.** Complete windows require uninterrupted monitoring availability with an interactive screen and unlocked device for the entire five-minute interval. Continuous physical interaction is not required, but complete windows are expected to be infrequent (feature extraction, Section 7.4).
- **Resumed windows.** Monitoring that resumes within an already finalized window is not stored (feature extraction, Section 7.9).

## 21. Future Testing Plan

### 21.1 Privacy and reliability testing

Before participant-facing live collection is enabled, the following activities are planned, in line with the prerequisites in the [implementation report](implementation-report.md) (Section 17.1):

1. Rerun both automated test suites on the revision distributed to participants.
2. Correct application-switch counting across launcher and system windows, and add a service-level test that covers it.
3. Add tests for the finalized typing-speed definition and for the handling of zero-valued scroll deltas.
4. Implement and test the login-context exclusions, correct the password-manager identifiers, and test every excluded identifier individually.
5. Implement and test persistent privacy-operation recovery.
6. Evaluate additional database authorization race conditions.
7. Test persistent storage failure scenarios.
8. Re-verify the merged Android manifest of the build distributed to participants.
9. Review privacy procedures and consent information with the supervisor.
10. Obtain any required research and ethics approval.
11. Perform controlled live validation with appropriate non-sensitive test interactions.
12. Verify behavior on a second physical Android device from another manufacturer.

`LIVE_COLLECTION_READY` must remain `false` until these activities have been completed.

### 21.2 Live behavioral feature validation

Future controlled testing should compare known interaction sequences with the corresponding generated behavioral summaries.

The planned validation should evaluate:

- Numerical typing-event counts.
- Deletion-event counts.
- Active typing duration estimates.
- Scrolling gesture grouping.
- Scrolling variability.
- Application-switch counts.
- Temporal boundary handling.
- Monitoring coverage.
- Sensitive-context interruption.
- Screen-off and screen-unlock behavior.

The evaluation should document differences between expected interaction sequences and observed accessibility metadata.

### 21.3 Performance testing

Future performance testing should evaluate:

- Battery consumption during controlled monitoring.
- CPU overhead.
- Memory usage.
- Database growth.
- Background service reliability.
- Extended monitoring interruptions.
- Manufacturer-specific background restrictions.

The intended resource-consumption targets should be evaluated using documented measurement procedures.

### 21.4 Research functionality testing

The subsequent implementation phase should introduce tests for:

- Scheduled subjective assessment prompts.
- Self-initiated assessments.
- Assessment response recording.
- Unanswered-prompt handling.
- Assessment-response rate calculation.
- Personalized baseline construction.
- Missing-feature handling.
- Anomaly-score calculation.
- Research-data export.
- Temporal association between behavioral windows and assessments.

### 21.5 Empirical research evaluation

After the required software functionality and privacy prerequisites are completed, the research evaluation should investigate the relationship between behavioral deviations and subjective sleepiness.

The evaluation should distinguish baseline calibration data from subsequent evaluation data.

It should also document eligible-window selection, missing-data handling, comparison methods, and assessment-level performance measures.

Software test success must remain separate from empirical model performance.

## 22. Conclusion

The third development phase includes extensive automated and manual verification of the implemented Burnout Detector software components.

The JVM test report of the regression run on commit 794c61f contains 354 successful tests, while the Android instrumented report contains 62 successful tests.

Both reports indicate zero failures and zero skipped tests. The earlier pre-commit run produced the same result (Section 5.1).

An additional 18 manual interface cases passed.

The combined recorded testing activities therefore contain 434 automated and manual test cases, including 416 automated tests supported by generated Gradle reports.

Additional physical-device checks provide evidence of accessibility service connectivity, monitoring-request transitions, consent withdrawal, and local data-deletion behavior on a Samsung Galaxy S21 Ultra.

The results support the correctness of the implemented feature extraction, temporal aggregation, local persistence, authorization, and privacy lifecycle mechanisms within the tested conditions.

However, continuous live collection remains intentionally disabled (`LIVE_COLLECTION_READY = false`).

The tests do not cover the feature-definition and integration limitations listed in Section 20.11, which must be resolved before data collection.

Persistent privacy recovery, controlled live validation, additional device compatibility testing, resource-consumption measurement, and scientific evaluation remain outstanding.

The current testing results therefore establish a tested software foundation for subsequent research development rather than a validated mental fatigue detection system. Passing all automated tests does not establish readiness for participant data collection.

## Appendix A. Automated Test Evidence

### A.1 JVM unit test report

**Figure A.1 — JVM unit test regression results for commit 794c61f**

![JVM unit test regression results for commit 794c61f](screenshots/07-unit-test-results.png)

Recorded results:

- Tests: 354
- Failures: 0
- Skipped: 0
- Reported duration: 1.080 seconds
- Success rate: 100%
- Gradle version: 9.9.1
- Generated: November 30, 2026, 5:48:08 PM
- Run type: regression run on commit 794c61f after a clean build (Section 5.1)

The earlier pre-commit run reported the same counts with a duration of 1.727 seconds.

Generated report location: `android-app/app/build/reports/tests/testDebugUnitTest/index.html`

### A.2 Android instrumented test report

**Figure A.2 — Android instrumented test regression results for commit 794c61f**

![Android instrumented test regression results for commit 794c61f](screenshots/08-instrumented-test-results.png)

Recorded results:

- Tests: 62
- Failures: 0
- Skipped: 0
- Reported duration: 3.427 seconds
- Success rate: 100%
- Gradle version: 9.9.1
- Generated: November 30, 2026, 5:48:50 PM
- Device: `emulator-5554`, Medium_Phone_API_37.0 (AVD)
- Run type: regression run on commit 794c61f (Section 5.1)

The earlier pre-commit run reported the same counts with a duration of 1.314 seconds (report generated at 2:48:06 PM).

Generated report location: `android-app/app/build/reports/androidTests/connected/debug/index.html`

## Appendix B. Testing Summary

| Measurement | Result |
|---|---:|
| JVM unit test classes | 18 |
| JVM unit tests | 354 |
| Android instrumented tests | 62 |
| Total automated tests | 416 |
| Automated failures | 0 |
| Automated skipped tests | 0 |
| Automated success rate | 100% |
| Manual interface tests | 18 |
| Automated test runs | Regression run on commit 794c61f (November 30, 2026, 17:47–17:48); earlier pre-commit run also passed |
| Reported automated test duration | 4.507 s (1.080 s unit, 3.427 s instrumented) |
| Combined automated and manual cases | 434 |
| Physical Android devices used for current verification | 1 |
| Continuous live collection | Disabled |
| Scientific fatigue-detection evaluation | Pending |

**Testing status:** Month 3 regression testing of commit 794c61f completed successfully within the documented scope. The documented implementation limitations remain, and the prototype is not ready for participant data collection.

**Implementation revision:** 794c61f

**Date:** November 30, 2026
