# Month 3 Implementation Report

**Project:** Burnout Detector: Passive Mobile-Based Mental Fatigue Detection Using Typing and Interaction Patterns\
**Institution:** University of Debrecen, Faculty of Informatics\
**Programme:** BSc Computer Science\
**Development phase:** Month 3\
**Date:** November 30, 2026\
**Source code revision:** 794c61f\
**Status:** Revised Month 3 implementation completed; controlled live validation pending.

## 1. Introduction

The third development phase focuses on implementing the behavioral feature extraction, temporal aggregation, local persistence, monitoring lifecycle, and privacy management components of the Burnout Detector research prototype.

The primary objective is to establish a functional software architecture capable of transforming smartphone interaction metadata into aggregated behavioral measurements that can subsequently support personalized mental fatigue analysis.

The implementation builds upon the research methodology and system architecture established during Months 1 and 2.

Rather than collecting the content of smartphone interactions, the system is designed to process selected numerical metadata and retain aggregated behavioral summaries.

The implemented architecture provides the technical foundation for future personalized baseline construction, anomaly detection, and comparison with subjective fatigue-related assessments.

At the current development stage, live behavioral collection remains intentionally disabled. The implementation has been evaluated primarily through deterministic synthetic inputs, automated regression tests, and controlled interface and privacy checks.

## 2. Development Objectives

The main objectives of Month 3 were:

- Implement numerical text-change classification.
- Develop typing, scrolling, and application-switching feature trackers.
- Aggregate behavioral measurements into fixed five-minute windows.
- Implement local persistence using Room and SQLite.
- Validate behavioral summaries before database insertion.
- Establish consent-aware monitoring authorization.
- Coordinate monitoring activation, interruption, and termination.
- Implement privacy-sensitive event filtering.
- Provide user-controlled monitoring, consent withdrawal, and data deletion.
- Prevent previously authorized pending writes from bypassing privacy operations.
- Develop automated tests for the implemented components.
- Verify selected application behavior on a physical Android device.

The implementation order was revised to prioritize independently testable feature extraction components before integrating them with persistence and monitoring lifecycle management.

This approach allowed the computational components to be evaluated using synthetic inputs without requiring live participant data.

## 3. Development Environment

### 3.1 Technologies

| Technology | Purpose |
|---|---|
| Kotlin | Primary implementation language |
| Android Studio | Application development and debugging |
| Gradle | Build and dependency management |
| Android AccessibilityService | Interaction metadata interface |
| Jetpack Compose | Declarative user interface |
| Material 3 | Interface components and visual styling |
| Kotlin Coroutines | Asynchronous operation management |
| Kotlin Flow and StateFlow | Reactive state observation |
| Preferences DataStore | Persistent consent preferences |
| Room | Structured local database access |
| SQLite | Underlying relational database |
| Kotlin Symbol Processing | Room-related code generation |
| JUnit | JVM unit testing |
| AndroidX testing libraries | Instrumented Android testing |
| Android Debug Bridge | Physical-device verification |
| Git and GitHub | Version control and source management |

### 3.2 Platform configuration

The application is implemented as a native Android application.

The project configuration at revision 794c61f is:

| Configuration | Value |
|---|---|
| Application package | com.sunderiya.burnoutdetector |
| Minimum Android API | 28 |
| Compile SDK | 37 |
| Target SDK | 37 |
| Gradle | 9.9.1 |
| Android Gradle Plugin | 9.5.2 |
| Kotlin | 2.2.10 |
| Room | 2.8.5 |
| Preferences DataStore | 1.1.7 |
| Database schema version | 1 |

These values were checked against `app/build.gradle.kts`, `gradle/libs.versions.toml`, and `gradle/wrapper/gradle-wrapper.properties` at revision 794c61f.

### 3.3 Testing environments

The development and testing activities used:

- An Android emulator configured with API level 37.
- A Samsung Galaxy S21 Ultra, model SM-G998N, running Android 15.
- A Windows-based development environment.

The emulator was used for automated instrumented tests.

The physical Samsung device was used for controlled service-connection and privacy-interface verification.

Validation on a second physical device from a different manufacturer remains outstanding.

## 4. System Architecture

### 4.1 Architectural organization

The application follows a modular architecture that separates interaction acquisition, feature extraction, temporal aggregation, persistence, lifecycle coordination, and user-interface responsibilities.

The separation allows individual components to be tested independently and reduces direct dependencies between the interface and database implementation.

The architecture consists of the following principal layers.

| Layer | Responsibility |
|---|---|
| Interaction acquisition | Receive selected Android accessibility events |
| Privacy and authorization | Determine whether monitoring and event processing are permitted |
| Feature extraction | Transform event metadata into behavioral measurements |
| Temporal aggregation | Organize measurements into fixed observation windows |
| Persistence | Validate and store aggregated research records |
| Lifecycle coordination | Manage monitoring activation, interruption and privacy operations |
| Presentation | Provide consent information, monitoring controls and operation feedback |

### 4.2 Principal components

| Component | Responsibility |
|---|---|
| BurnoutAccessibilityService | Accessibility event acquisition and monitoring integration |
| MonitoringGate | Monitoring authorization and session invalidation |
| ConsentPreferences | Persistent consent and monitoring preferences |
| PrivacyEventFilter | Event eligibility and sensitive-context filtering |
| EventClassifier | Numerical text-change classification |
| TypingTracker | Typing-related counters and duration estimation |
| ScrollGestureTracker | Scrolling gesture and variability estimation |
| AppSwitchTracker | Application transition estimation |
| WindowAccumulator | Coordination of feature tracker states |
| WindowManager | Temporal aggregation and window lifecycle |
| FeatureCalculator | Final feature calculation and suppression |
| WindowSummary | Aggregated behavioral data representation |
| DatabaseCoordinator | Serialized database access and deletion |
| BurnoutRepository | Validated database operations |
| BurnoutDatabase | Room database configuration |
| MonitoringLifecycleCoordinator | Monitoring termination and privacy coordination |
| MonitoringClock | Wall-clock and elapsed-time acquisition |
| MonitoringUiController | User-operation execution and feedback |
| ApplicationScope | Process-level coroutine management |
| MainActivity | Jetpack Compose user interface |

### 4.3 Conceptual data flow

The intended behavioral data-processing sequence is:

1. Android generates an accessibility event.
2. BurnoutAccessibilityService checks that `LIVE_COLLECTION_READY` is `true` and that monitoring is authorized.
3. PrivacyEventFilter determines whether the event is eligible for processing.
4. The service extracts the required numerical metadata or temporary application identifier and obtains the current timestamps from MonitoringClock.
5. WindowManager advances its temporal state to the observation's timestamp and checks the window boundaries. If one or more boundaries have been passed, each preceding window is finalized in order: FeatureCalculator generates a WindowSummary, which is passed to the persistence path (steps 8–10).
6. WindowManager then routes the observation to WindowAccumulator, so that it is counted in the window that contains its timestamp.
7. The appropriate feature tracker updates its internal state.
8. DatabaseCoordinator validates write authorization for each finalized summary.
9. BurnoutRepository validates and maps the summary to a database entity.
10. Room persists the aggregated record in local SQLite storage.

The one-second timer (Section 7.3) performs the same temporal advancement and boundary check when no event arrives, so windows are also finalized during periods without interaction.

This sequence describes the integrated implementation path. Because `LIVE_COLLECTION_READY` is `false` in the current revision, live events do not pass step 2.

### 4.4 Architecture and data-flow diagrams

Three editable Draw.io diagrams document the Month 3 implementation at revision 794c61f (November 30, 2026):

| Diagram | File | Level | Content |
|---|---|---|---|
| Architecture overview | [architecture-overview.drawio](architecture-overview.drawio) | Conceptual | Six layers with short labels: presentation, privacy and monitoring control, data acquisition, behavioral feature extraction, local data persistence, and planned Month 4 functionality; intended for the thesis body, supervisor meetings and the defense |
| System architecture | [architecture.drawio](architecture.drawio) | Implementation | Kotlin components and their relationships in the same six layers, the pause, consent-withdrawal and deletion control paths, and known limitations |
| Behavioral data flow | [data-flow.drawio](data-flow.drawio) | Implementation | Steps ① to ⑪ from an accessibility observation to database insertion, including the safeguard, consent, session and screen-state checks, privacy filtering and context interruption, timer-driven boundary processing, minimum-activity suppression, write authorization, and the partial-window and discard paths |

The overview presents the conceptual architecture: what each layer does and how behavioral data and privacy control pass between layers. The detailed architecture and data-flow diagrams present the implementation-level relationships between the Kotlin classes that realize these layers.

All three diagrams use solid borders for implemented components and dashed borders for planned Month 4 functionality, distinguish behavioral data flow from privacy and monitoring control in a legend, and state that all current processing and storage are local, that `LIVE_COLLECTION_READY = false`, and that the prototype is not ready for participant deployment. The detailed diagrams also state that the one-second timer advances time without adding observations, that rejected events never reach the feature trackers, and that application package identifiers are processed in memory but never persisted.

The Month 2 architecture diagram ([../month-2/architecture.drawio](../month-2/architecture.drawio)) is retained unchanged as a record of the Month 2 design.

## 5. Interaction Acquisition and Monitoring Service

### 5.1 AccessibilityService implementation

BurnoutAccessibilityService extends the Android AccessibilityService class.

The service provides the integration point between Android-generated interaction events and the internal feature extraction architecture.

The configured event categories are:

| Event category | Intended use |
|---|---|
| TYPE_VIEW_TEXT_CHANGED | Typing and correction measurements |
| TYPE_VIEW_SCROLLED | Scrolling measurements |
| TYPE_WINDOW_STATE_CHANGED | Application-switching measurements |

The service does not intentionally retrieve typed text, previous text values, or accessibility node contents.

Instead, the implemented processing methods use selected event metadata.

### 5.2 Event routing

The onAccessibilityEvent method receives accessibility events and rejects null inputs.

Before routing an event, the service calls shouldProcessEvent to evaluate the current monitoring and privacy conditions.

Eligible events are dispatched to the corresponding processing method:

- processTypingEvent
- processScrollEvent
- processAppSwitchEvent

Each processing method performs additional monitoring-session checks before passing metadata to WindowManager.

Typing processing uses the addedCount and removedCount properties.

Scrolling processing uses the available horizontal and vertical scroll deltas. A delta value of −1 is treated as unavailable. Applications that report a delta of 0 when they provide no distance information are currently treated as reporting an available zero distance ([feature-extraction.md](feature-extraction.md), Section 5.7).

Application-switching processing uses a nonempty application package identifier temporarily in memory.

The implementation obtains timestamps through MonitoringClock when processing observations.

### 5.3 Event-processing conditions

An event is eligible for feature processing only when all required conditions are satisfied.

These conditions include:

- `LIVE_COLLECTION_READY` is `true`.
- MonitoringGate permits monitoring.
- The observed monitoring preference permits monitoring.
- The device screen is available and unlocked.
- WindowManager is actively monitoring.
- The current monitoring session remains valid.
- PrivacyEventFilter accepts the event.

Failure of any required condition prevents the event from entering the intended feature extraction path.

When the privacy filter rejects an event during an otherwise active monitoring session, the service interrupts the current tracking context.

### 5.4 Service initialization

When the accessibility service connects, it:

1. Registers its monitoring stop handler.
2. Registers the screen-state broadcast receiver.
3. Initializes monitoring permission to false.
4. Cancels any previous preference observer.
5. Discards previous unfinished monitoring state.
6. Starts observing the effective monitoring preference.
7. Synchronizes the monitoring state with the observed preference.

The effective monitoring preference is provided by ConsentPreferences and incorporates the current state of MonitoringGate.

This initialization approach avoids assuming that an accessibility service connection alone authorizes behavioral monitoring.

### 5.5 Service termination

The service implements cleanup through onInterrupt and onDestroy.

An interruption disables the service's local monitoring permission and invokes lifecycle coordination using the SERVICE_DISCONNECTED reason.

During destruction, the service attempts to stop monitoring and subsequently:

- Unregisters the lifecycle stop handler.
- Discards remaining monitoring state.
- Cancels the preference observer.
- Unregisters the screen-state receiver.
- Cancels the service coroutine scope.

The cleanup sequence reduces the possibility of retaining obsolete monitoring state after service termination.

Unexpected process termination may prevent normal cleanup callbacks from completing. Unfinished in-memory measurements may consequently be lost.

### 5.6 Development safeguard

The current service implementation contains the following constant:

```kotlin
private const val LIVE_COLLECTION_READY = false
```

This safeguard prevents the live event-processing path and window-monitoring initialization from becoming active.

The application can therefore be used to evaluate consent controls, service connectivity, privacy operations, and monitoring-request state without collecting continuous behavioral interaction data.

A successful monitoring request must not be interpreted as confirmation that live collection has started.

`LIVE_COLLECTION_READY` must remain `false` until the outstanding privacy, research approval, and controlled validation requirements have been addressed (Section 17.1).

## 6. Behavioral Feature Extraction

### 6.1 Modular implementation

The feature extraction architecture is divided into independently testable Kotlin components.

Each tracker maintains incremental numerical state rather than a complete history of interaction events.

This approach supports data minimization and avoids the need to retain individual interaction records.

The detailed mathematical definitions, examples, and implementation parameters are documented separately in [feature-extraction.md](feature-extraction.md).

### 6.2 Typing features

The typing component implements:

- Numerical text-change classification.
- Typed-character event counting.
- Deletion-event counting.
- Replacement-category event counting.
- Active typing duration estimation.
- Estimated typing speed.
- Correction ratio.

Text-change events are classified using the difference between added and removed character counts.

The maximum eligible interval between consecutive typing-related events is 2,000 milliseconds.

A minimum of 20 typed-character events is required before typing-related measurements are retained in a finalized summary.

The typing measurements represent accessibility-derived behavioral proxies rather than verified physical keystrokes.

Intervals that end in a deletion can contribute to the active typing duration, whereas deletions do not contribute to the typed-character count. For a fixed typed-character count, additional deletion-related duration can therefore reduce the estimated typing speed, so typing speed and the correction ratio are not independent. An increase in deletions does not necessarily reduce typing speed; the effect depends on the timing of the deletions relative to the surrounding typing events.

In addition, the first eligible event of each typing burst contributes no active typing duration. If that event is classified as a typed character, it increases the typed-character count without adding duration, which can inflate speed estimates for short bursts ([feature-extraction.md](feature-extraction.md), Section 4.4).

The typing-speed definition must be finalized before the participant study, because individual events are not stored and the feature cannot be recalculated afterwards.

### 6.3 Scrolling features

The scrolling component implements:

- Temporal grouping of scrolling events.
- Estimated scrolling gesture count.
- Total active scrolling duration.
- Gesture-duration variability.
- Estimated cumulative scroll distance.

Consecutive scrolling events are grouped using a maximum interval of 300 milliseconds.

Scrolling variability is calculated as the population standard deviation of gesture durations using Welford's online algorithm.

The variability measurement requires at least two observed gestures.

Scroll distance is calculated from available absolute horizontal and vertical deltas. Because many applications report a delta of 0 instead of an undefined value, scrollDistancePx cannot currently distinguish missing distance information from zero distance. Scroll distance is therefore treated as a secondary, exploratory feature.

### 6.4 Application-switching features

The application-switching component maintains temporary confirmed and pending application references.

A candidate transition is confirmed after satisfying a minimum dwell-time requirement of 1,000 milliseconds.

The first observed application establishes the initial reference without increasing the switch counter.

Only the resulting application-switch count is included in the persisted behavioral summary.

Application package identifiers are not included in the database entity.

**Known defect.** Every event rejected by the privacy filter clears the confirmed and pending application references. Launchers and the system user interface are on the exclusion list, so a switch from Application A to the home screen and then to Application B establishes Application B as a new initial reference and is counted as zero switches. The same applies to switches through the recent-applications screen and the notification shade. The Month 2 design decision ([testing report](../month-2/testing-report.md), Section 8.4) intended such a sequence to count as one switch. In the current revision, appSwitchCount therefore substantially underestimates application switching and cannot yet be used to evaluate hypothesis H1d ([feature-extraction.md](feature-extraction.md), Section 6.4).

### 6.5 Feature calculation and suppression

FeatureCalculator transforms tracker snapshots into a WindowSummary.

The calculator derives numerical features, determines monitoring completeness, and applies minimum-activity requirements.

Unavailable or suppressed measurements are represented using nullable fields.

This distinction is important because a missing measurement does not have the same meaning as a genuine observed value of zero. Scroll distance is currently an exception: applications that report a delta of 0 instead of an undefined value are recorded as zero distance rather than as missing (Section 6.3).

The selected feature thresholds are implementation heuristics and have not yet been empirically validated for mental fatigue detection.

## 7. Temporal Aggregation

### 7.1 Observation window model

WindowManager aggregates behavioral measurements into fixed, clock-aligned five-minute windows.

Each window has a duration of 300,000 milliseconds and uses a half-open temporal interval:

[WindowStart, WindowEnd)

An observation occurring exactly at the end boundary belongs to the following window.

The implementation supports complete and partial observation windows.

A complete window contains 300,000 milliseconds of estimated monitoring coverage.

Monitoring is suspended whenever the screen is off or the device is locked (Section 10.8). A window is therefore complete only if it had uninterrupted monitoring availability with an interactive screen and unlocked device for the entire clock-aligned interval. Continuous physical interaction is not required. Complete windows are expected to be considerably less frequent than partial windows, which may substantially reduce the data available for the primary analysis ([feature-extraction.md](feature-extraction.md), Section 7.4).

A partial window contains positive monitoring coverage below this duration.

Windows with no positive monitored duration are not finalized.

### 7.2 MonitoringClock

MonitoringClock provides three timestamp properties:

| Property | Source |
|---|---|
| wallTimeMs | System.currentTimeMillis() |
| elapsedTimeMs | SystemClock.elapsedRealtime() |
| offsetMinutes | Current time-zone offset |

Wall-clock time is used for calendar alignment.

Elapsed time is used for duration and interval calculations.

The UTC offset provides additional temporal context.

Separating these time references reduces the dependence of duration calculations on changes to the device's wall clock.

The timestamps are obtained when the service processes observations rather than directly using the original accessibility event timestamp.

Consequently, operating-system scheduling and event-delivery delays may affect the measured intervals.

### 7.3 Periodic monitoring updates

The accessibility service implements a periodic coroutine timer with an interval of 1,000 milliseconds.

During intended active monitoring, the timer:

- Checks the current monitoring session.
- Checks the effective monitoring permission.
- Checks WindowManager activity.
- Checks screen availability.
- Obtains the current timestamps.
- Advances the temporal aggregation state.

Periodic advancement allows windows to be finalized even when no new eligible interaction event occurs at the exact temporal boundary.

The timer is not started while `LIVE_COLLECTION_READY` is `false`.

### 7.4 Clock and observation-gap protection

WindowManager compares observed wall-clock time with the wall-clock time projected from the elapsed-time reference.

A clock deviation exceeding 2,000 milliseconds causes the unfinished window to be discarded and the timing references to be reinitialized.

A change in UTC offset also triggers reinitialization.

An observation gap exceeding 5,000 milliseconds similarly causes the unfinished window to be discarded.

These mechanisms reduce the risk of treating extended unobserved periods or significant clock changes as continuously monitored time.

The thresholds may also cause legitimate observations to be discarded when Android delays service execution.

### 7.5 Duplicate prevention

WindowManager prevents repeated or backward finalization using the most recently finalized window-start timestamp retained by the current manager instance.

The database additionally defines a unique constraint on the window-start timestamp.

The resulting policy retains the first successfully persisted summary for a given observation window.

If monitoring resumes within an already finalized partial window, subsequent measurements are not merged into the existing record.

This simplifies temporal consistency but may reduce retained observation coverage.

## 8. Local Database Implementation

### 8.1 Database technology

The persistence layer uses Android Room as an abstraction over SQLite.

The database is configured through the BurnoutDatabase class.

Its configuration includes:

- Database name: burnout_detector.db
- Schema version: 1
- Schema export enabled
- Application-private storage
- Shared singleton database instance

The database contains two entities:

1. InteractionWindow
2. FatigueReport

No separate table for individual interaction events is defined.

### 8.2 InteractionWindow entity

The InteractionWindow entity represents one aggregated behavioral observation window.

Its database table is named interaction_windows.

| Field | Kotlin type | Purpose |
|---|---|---|
| id | Long | Automatically generated primary key |
| startTime | Long | Window start timestamp |
| endTime | Long | Window end timestamp |
| utcOffsetMinutes | Int | Local UTC offset |
| monitoredMs | Long | Estimated monitoring coverage |
| isComplete | Boolean | Complete-window indicator |
| eventCount | Int | Non-typing event count |
| invalidEventCount | Int | Non-typing quality counter |
| typedCharCount | Int? | Typed-character event count |
| deletionCount | Int? | Deletion-event count |
| replacementCount | Int? | Replacement-category count |
| activeTypingMs | Long? | Estimated active typing duration |
| typingSpeed | Double? | Estimated characters per minute |
| correctionRatio | Double? | Deletion-event proportion |
| scrollGestureCount | Int | Estimated scrolling gestures |
| scrollActiveMs | Long | Total gesture duration |
| scrollVariability | Double? | Gesture-duration standard deviation |
| scrollDistancePx | Long? | Estimated scroll distance |
| appSwitchCount | Int | Confirmed application transitions |

The question mark indicates a nullable Kotlin type.

A unique index is defined on startTime to prevent multiple stored records for the same observation-window start.

The entity contains no typed text, screenshots, application identifiers, or individual interaction-event timestamps.

### 8.3 FatigueReport entity

The FatigueReport entity provides storage for planned subjective assessment functionality.

Its database table is named fatigue_reports.

| Field | Kotlin type | Purpose |
|---|---|---|
| id | Long | Automatically generated primary key |
| promptedAt | Long? | Scheduled prompt timestamp |
| respondedAt | Long? | Assessment response timestamp |
| utcOffsetMinutes | Int | Local UTC offset |
| kssScore | Int? | Karolinska Sleepiness Scale score |

Indices are defined on promptedAt and respondedAt to support temporal retrieval.

The schema supports both scheduled and self-initiated assessments.

For a self-initiated assessment, promptedAt is null.

For an unanswered scheduled prompt, respondedAt and kssScore are null.

A completed assessment contains a response timestamp and a KSS score between 1 and 9.

The KSS measures subjective sleepiness and is used in the proposed methodology as a proxy relevant to short-term mental fatigue investigation. It is not a direct measure or diagnostic instrument for burnout.

Although the entity and repository operations have been implemented, assessment scheduling and the participant-facing assessment interface remain future development tasks.

### 8.4 Database relationship model

The two entities do not contain a direct foreign-key relationship.

The intended research association between behavioral windows and fatigue assessments is temporal.

For an answered assessment at time t, the planned evaluation retrieves behavioral windows whose end timestamps fall within the preceding 30-minute interval:

(t − 30 minutes, t]

The lower boundary is exclusive and the upper boundary is inclusive.

The repository already supports window retrieval using these boundary conventions.

It also supports filtering for complete observation windows.

The final assessment-level aggregation, eligibility criteria, and evaluation procedures remain part of the subsequent research implementation.

### 8.5 Data Access Objects

The persistence architecture uses separate Data Access Objects for the two entities.

InteractionWindowDao supports operations for inserting and retrieving behavioral windows, querying temporal intervals, counting records, and deleting records.

FatigueReportDao supports assessment insertion, response recording, retrieval of answered assessments, and assessment-related counts.

The interaction-window insertion policy ignores conflicting records rather than overwriting the existing summary.

This supports the first-persisted-window policy.

### 8.6 Repository layer

BurnoutRepository provides validated access to research data.

For behavioral window insertion, the repository:

1. Validates the WindowSummary.
2. Converts the summary to an InteractionWindow entity using WindowMapper.
3. Passes the entity to InteractionWindowDao.
4. Returns the inserted row identifier or the conflict result.

The repository supports retrieval of:

- All stored windows.
- A window identified by its start timestamp.
- The latest stored window.
- Windows within a specified end-time interval.
- Complete windows within a specified interval.
- Total and complete-window counts.

For fatigue assessments, the repository supports:

- Validated report insertion.
- Recording an assessment response.
- Retrieval by identifier.
- Retrieval of answered assessments.
- Temporal retrieval of answered assessments.
- Counting scheduled and answered scheduled prompts.

The repository is responsible for validation and database access rather than monitoring authorization.

Authorization and database lifecycle synchronization are managed by DatabaseCoordinator and the surrounding lifecycle components.

### 8.7 Data validation

The validation layer checks structural and numerical consistency before persistence.

Behavioral window validation includes checks for:

- Valid temporal boundaries.
- Five-minute window duration.
- Valid UTC offset.
- Positive monitoring coverage within the window duration.
- Consistency between coverage and completeness.
- Nonnegative numerical counters.
- Consistent nullable typing fields.
- Minimum typing activity requirements.
- Valid typing speed and correction ratio.
- Valid scrolling duration and variability.
- Nonnegative application-switch counts.

Fatigue assessment validation checks timestamp consistency, valid response-state combinations, and the permitted KSS score range.

These checks reduce the likelihood of structurally inconsistent records entering the database.

They do not establish that the underlying behavioral observations accurately represent mental fatigue.

## 9. Database Coordination and Write Authorization

### 9.1 Centralized database access

DatabaseCoordinator provides a centralized synchronization mechanism for database operations.

It maintains a coroutine Mutex named databaseMutex.

Repository creation, coordinated research-data operations, window insertion, and database deletion are executed through this synchronization mechanism.

This prevents coordinated operations from accessing or closing the database concurrently.

The database instance is obtained through BurnoutDatabase.getInstance using the application context.

### 9.2 Ordinary window persistence

The saveWindow method receives:

- Application context.
- WindowSummary.
- Monitoring-session identifier.

After acquiring databaseMutex, the coordinator checks whether the supplied monitoring session remains active.

If the session is no longer valid, the operation returns SESSION_REJECTED without creating the repository.

If authorization remains valid, the repository validates and attempts to insert the summary.

The result is represented by WindowWriteResult.

| Result | Meaning |
|---|---|
| SAVED | A new window was inserted |
| DUPLICATE | The insertion conflict was ignored |
| SESSION_REJECTED | Write authorization was no longer valid |

Checking the session after acquiring the database mutex is important because monitoring authorization may change while a coroutine is waiting to access the database.

### 9.3 Final-window persistence

Normal monitoring interruptions may produce an eligible final partial window.

However, ordinary session authorization becomes invalid when monitoring stops.

To support authorized final-window persistence, the implementation introduces a PauseWritePermit.

A permit is issued while the monitoring session is still valid.

The permit contains the privacy-generation value associated with its authorization.

DatabaseCoordinator.savePausedWindow validates and consumes the permit after acquiring databaseMutex.

A permit cannot be successfully consumed more than once.

A privacy-generation change invalidates previously issued permits.

This allows eligible final summaries to be persisted after an ordinary pause while preventing stale permits from bypassing subsequent consent withdrawal or deletion operations.

The permit authorizes one persistence attempt. It is not bound to a specific WindowSummary.

Correct association between a permit and its intended summary therefore depends on the internal service implementation.

### 9.4 Pending-operation synchronization

DatabaseCoordinator provides awaitPendingOperations as a synchronization barrier.

The method acquires databaseMutex and releases it without performing an additional database operation.

This allows a privacy operation to wait for currently coordinated database activity to finish.

Queued ordinary writes and final-window writes remain subject to their respective authorization checks.

The mechanism does not cancel a database insertion that has already passed authorization and entered the persistence operation.

An already authorized insertion may finish after monitoring permission is revoked.

Consent withdrawal retains previously committed records, including records from such in-progress operations.

Explicit data deletion waits for coordinated database access and subsequently removes the database.

### 9.5 Database deletion

Database deletion is coordinated through DatabaseCoordinator.deleteDatabase.

The method:

1. Acquires databaseMutex.
2. Checks that monitoring is disabled.
3. Switches the deletion work to Dispatchers.IO.
4. Closes the current Room database instance.
5. Clears the shared database reference.
6. Requests deletion of the SQLite database.
7. Checks whether the main database and associated files are absent.

The verified file names are:

- burnout_detector.db
- burnout_detector.db-wal
- burnout_detector.db-shm
- burnout_detector.db-journal

The method returns true only when none of these files exists at the checked paths.

This verifies logical file absence within the application storage environment.

It does not establish forensic secure erasure or removal of every possible external copy.

A subsequent authorized database access may recreate an empty database.

## 10. Monitoring Authorization and Lifecycle Management

### 10.1 MonitoringGate

MonitoringGate provides process-local authorization for behavioral monitoring.

It maintains:

- An observable monitoring-allowed state.
- An observable privacy-operation-active state.
- A monitoring generation.
- A privacy-operation identifier.
- A privacy generation.

The monitoring-allowed state is initialized to false.

Consequently, a new application process does not automatically resume monitoring solely because a previously stored preference indicates that monitoring had been enabled.

### 10.2 Monitoring sessions

A monitoring session is represented by the current monitoring generation.

The generation changes when monitoring authorization is closed or a new activation request begins.

A session is considered active only when:

- Monitoring is allowed.
- No privacy operation is active.
- The supplied session identifier matches the current generation.

This prevents previously authorized work from being treated as part of a newly activated monitoring session.

### 10.3 Activation requests

Before consent acceptance or monitoring activation modifies persistent preferences, the implementation obtains an activation-request generation.

The request is rejected if a privacy operation is already active.

The generation is checked before and during the preference update.

MonitoringGate opens only when the request remains current and no privacy operation is active.

This reduces the possibility of an obsolete activation request reopening monitoring after a privacy-related state change.

### 10.4 Privacy generation

The privacy generation is maintained separately from the ordinary monitoring generation.

An ordinary monitoring pause invalidates the active monitoring session but does not necessarily invalidate an already issued final-window permit.

Privacy-sensitive operations increment the privacy generation.

This invalidates previously issued permits and closes monitoring authorization.

The separation allows normal pause behavior and privacy-related termination to follow different persistence policies.

### 10.5 MonitoringLifecycleCoordinator

MonitoringLifecycleCoordinator centralizes monitoring termination and privacy-operation execution.

The accessibility service registers a stop handler with the coordinator.

When a stop operation occurs, the coordinator invokes the registered handler using an appropriate MonitoringStopReason.

The stop reason determines whether unfinished measurements may be finalized or must be discarded.

### 10.6 Monitoring stop reasons

| Stop reason | Partial-window preservation policy |
|---|---|
| USER_PAUSE | Preserve eligible measurements |
| SERVICE_DISCONNECTED | Preserve eligible measurements |
| SCREEN_OFF | Preserve eligible measurements |
| CONSENT_WITHDRAWN | Discard unfinished measurements |
| DATA_DELETION | Discard unfinished measurements |
| ERROR | Discard unfinished measurements |

Preservation is conditional on valid monitoring state and available positive coverage.

It does not guarantee that a final summary will be generated or successfully persisted.

### 10.7 Normal monitoring pause

During a normal user-requested pause, the lifecycle coordinator attempts to stop monitoring while the current session is still authorized.

The service may finalize eligible measurements and obtain final-window write permits.

The monitoring gate is then closed.

The persistent monitoring preference is set to false.

Consent and previously stored research records are retained.

### 10.8 Screen-state handling

The accessibility service observes the following Android broadcast actions:

- ACTION_SCREEN_OFF
- ACTION_SCREEN_ON
- ACTION_USER_PRESENT

Screen availability is evaluated using PowerManager and KeyguardManager.

The device must be interactive and not keyguard-locked for monitoring to proceed.

A screen-off broadcast triggers local monitoring suspension and attempts to preserve an eligible partial window.

The global monitoring request may remain authorized so that monitoring can resume after the screen becomes available again.

The timer also checks screen availability. If it detects an unavailable screen, it discards the active monitoring state.

Consequently, partial-window preservation is not guaranteed for every screen-state transition.

Because monitoring restarts part-way through a window after each unlock, screen-state handling is expected to be the main source of partial windows (Section 7.1).

The exact timing and reliability of screen-state handling during continuous live monitoring remain to be validated.

### 10.9 Consent withdrawal

Consent withdrawal begins by acquiring an exclusive privacy-operation identifier.

Monitoring authorization and previously issued privacy-sensitive write permits are invalidated.

The coordinator then attempts to:

1. Stop monitoring and discard unfinished measurements.
2. Remove the stored consent timestamp.
3. Disable the stored monitoring preference.
4. Wait for coordinated database operations to finish.
5. Complete the privacy operation while leaving monitoring disabled.

Previously stored research records are retained.

The user may subsequently request their deletion without accepting consent again.

### 10.10 Explicit data deletion

Explicit data deletion also begins with an exclusive privacy operation.

The coordinator:

1. Invalidates monitoring and pending write authorization.
2. Stops monitoring and discards unfinished measurements.
3. Disables the stored monitoring preference.
4. Requests coordinated database deletion.
5. Checks the reported deletion result.
6. Completes the privacy operation while keeping monitoring disabled.

The stored consent timestamp is retained.

This separates the user's decision to remove research records from the decision to withdraw consent.

### 10.11 Cleanup and failure handling

Consent withdrawal and data deletion execute their cleanup sequences within a NonCancellable coroutine context.

Individual cleanup steps are attempted even when an earlier step throws an exception.

The first recorded exception is retained, and subsequent exceptions may be attached as suppressed exceptions.

If a failure occurred, the operation reports failure rather than unconditional success.

The privacy-operation state is finalized through a finally block.

This design improves cleanup robustness but does not guarantee completion if the application process is terminated by the operating system.

Persistent recovery after failed privacy operations remains an outstanding implementation requirement.

## 11. Consent Management and Privacy Protection

### 11.1 Persistent consent preferences

ConsentPreferences uses Preferences DataStore with the storage name consent_settings.

Two persistent preference keys are defined.

| Preference | Type | Purpose |
|---|---|---|
| consent_accepted_at | Long | Timestamp of consent acceptance |
| monitoring_enabled | Boolean | Stored monitoring request |

Accepting consent stores the current timestamp and initializes monitoring_enabled to false.

Therefore, accepting consent does not automatically activate monitoring.

### 11.2 Effective monitoring permission

The stored monitoring request is considered eligible only when a consent timestamp exists.

The effective monitoring permission combines the eligible stored request with the current MonitoringGate state.

Conceptually:

EffectiveMonitoring = HasConsent AND StoredMonitoringEnabled AND GateAllowed

Actual behavioral collection additionally requires an available accessibility service, an eligible device state, a valid monitoring session, and `LIVE_COLLECTION_READY` set to `true`.

The effective preference alone does not establish that behavioral collection is active.

### 11.3 Privacy event filtering

PrivacyEventFilter evaluates event eligibility before metadata is passed to the feature extraction components.

Events are rejected when:

- Monitoring is not permitted.
- The event is identified as a password event.
- The application identifier is missing or blank.
- The event originates from the research application itself.
- The application identifier belongs to the exclusion set.
- The event category is unsupported.

The implemented exclusion set contains 19 package identifiers representing selected:

- System interfaces and settings.
- Keyboard applications.
- Permission controllers.
- Application launchers.
- Password managers.
- Authentication applications.
- Samsung Pass.

This is a fixed, best-effort exclusion list rather than a comprehensive classification of all sensitive applications.

**Not yet implemented.** The [privacy design](../month-2/privacy-design.md) (Section 5.2) describes the exclusion of text-change events from system sign-in and credential components (Google Play services and Android's credential manager), and the [system design](../month-2/system-design.md) scheduled these login-context exclusions for Month 3. They are not included in the exclusion list of revision 794c61f.

**Package-name accuracy.** Two password-manager entries do not match the applications currently distributed:

| Application | Entry in the exclusion list | Package identifier of the current Google Play listing |
|---|---|---|
| Bitwarden | com.bitwarden.passwordmanager | com.x8bit.bitwarden ("Bitwarden Password Manager") |
| 1Password | com.agilebits.onepassword (legacy 1Password 7) | com.onepassword.android ("1Password: Password Manager") |

The current identifiers were checked against the official Google Play listings (`https://play.google.com/store/apps/details?id=<identifier>`) on November 30, 2026. On the same date, the two identifiers in the exclusion list returned no Google Play listing (HTTP 404). These entries must be corrected before participant deployment.

### 11.4 Sensitive-context interruption

When the privacy filter rejects an event during otherwise authorized monitoring, the service interrupts the current feature-tracking context.

The interruption clears typing timing references, finalizes the currently observed scrolling gesture, and removes confirmed and pending application references.

This reduces the possibility of incorrectly connecting observations across excluded contexts.

Previously accumulated measurements within the current window are not automatically erased by this operation.

### 11.5 Data minimization

The implemented data model is designed to retain aggregated behavioral information rather than interaction content.

Privacy-oriented design decisions include:

- No individual interaction-event database table.
- No intentional access to typed messages.
- No persistence of application package identifiers.
- No screenshot collection functionality.
- Suppression of low-activity typing measurements.
- Temporary in-memory feature tracker state.
- Exclusion of typing-related counts from generic quality counters.
- Local persistence of aggregated research records.

The resulting data remains potentially sensitive behavioral research information.

Aggregation and data minimization should not be interpreted as guarantees of anonymity.

### 11.6 Application configuration

The accessibility service configuration disables window-content retrieval (`canRetrieveWindowContent="false"`).

The source manifest does not declare the INTERNET permission. Application backup is disabled (`android:allowBackup="false"`), and backup exclusion rules are configured for cloud backup and device-to-device transfer.

The merged manifest produced by the debug build (`app/build/intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml`) was also inspected. It declares no INTERNET permission and retains `android:allowBackup="false"`. Its only permission is `com.sunderiya.burnoutdetector.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, which AndroidX Core adds automatically when a broadcast receiver is registered through `ContextCompat.registerReceiver` with `RECEIVER_NOT_EXPORTED`. It is declared with `protectionLevel="signature"`, is internal to the application, and grants no additional capabilities. The manifest and Gradle files were not modified by revision 794c61f.

These settings are intended to reduce unnecessary data access and external transfer.

Physical device-to-device transfer behavior has not been verified.

### 11.7 Logging

The integrated service uses diagnostic messages for operational states such as:

- Accessibility service connection.
- Preference observation.
- Monitoring initialization.
- Window persistence results.
- Service interruption and destruction.
- Monitoring and persistence failures.

The preference observer logs a Boolean monitoring-authorization value.

The reviewed service does not intentionally log typed text, application package identifiers, or complete behavioral summaries.

The diagnostic output is intended to support development and testing rather than serve as a research-data collection mechanism.

### 11.8 Privacy action comparison

| Behavior | Pause | Withdraw consent | Delete data |
|---|---|---|---|
| Disable monitoring | Yes | Yes | Yes |
| Retain consent | Yes | No | Yes |
| Retain stored research records | Yes | Yes | No |
| Preserve eligible unfinished measurements | Possible | No | No |
| Require explicit monitoring reactivation | Yes | New consent and activation required | Yes, with existing consent |

This separation provides users with distinct controls over monitoring participation and local research-data retention.

## 12. Asynchronous Operation Management

### 12.1 Service coroutine scope

BurnoutAccessibilityService maintains a coroutine scope using SupervisorJob and Dispatchers.Main.

The scope manages preference observation and periodic monitoring updates.

The observer and timer jobs are maintained separately so they can be cancelled when their associated functionality is no longer required.

The service scope is cancelled during service destruction.

### 12.2 Application-level coroutine scope

ApplicationScope provides a process-level coroutine scope using:

```kotlin
CoroutineScope(
    SupervisorJob() + Dispatchers.Main.immediate
)
```

The scope is used for coordinated user operations and window persistence requests that should not depend solely on the lifetime of a particular Activity or service instance.

This reduces the possibility that interface recreation immediately cancels an ongoing privacy operation.

However, the scope does not survive complete application process termination.

### 12.3 Synchronization mechanisms

Different synchronization mechanisms are used for different responsibilities.

| Mechanism | Responsibility |
|---|---|
| Synchronized gate methods | Monitoring and privacy generation consistency |
| Preference Mutex | Serialization of consent preference modifications |
| Database Mutex | Serialization of coordinated database operations |
| StateFlow | Observable authorization and operation state |
| Main-thread coordination | Lifecycle and interface-operation sequencing |
| NonCancellable context | Continued cleanup after coroutine cancellation |
| Dispatchers.IO | Explicit database closing and deletion work |

The architecture relies on these mechanisms collectively rather than treating a single monitoring Boolean as sufficient authorization.

Room's suspend database operations provide asynchronous database access.

The application-level coroutine scope itself uses the main dispatcher and should not be interpreted as a dedicated background database thread.

### 12.4 Concurrency limitations

Authorization checks and database insertions are not implemented as one atomic operation.

An insertion that has already passed authorization may finish while monitoring is being disabled.

The database mutex allows privacy operations to synchronize with coordinated persistence and deletion activity.

Further concurrency testing is required to evaluate additional timing combinations, unexpected process termination, and persistent storage failures.

## 13. User Interface Implementation

### 13.1 Jetpack Compose architecture

The user interface is implemented using Jetpack Compose and Material 3 components.

MainActivity initializes ConsentPreferences and displays the ConsentApp composable.

ConsentApp observes:

- Persistent consent state.
- Effective monitoring permission.
- MonitoringUiController state.
- Active privacy-operation state.

The displayed interface changes according to the observed state.

The principal interface components are:

- ConsentScreen
- HomeScreen
- StorageErrorScreen
- Privacy confirmation dialogs
- Operation feedback dialogs
- Recovery controls

### 13.2 Consent screen

The consent screen provides information about:

- The research purpose.
- Intended behavioral measurements.
- Local aggregation and persistence.
- Temporary processing of application identifiers.
- Sensitive-context filtering limitations.
- Voluntary participation.
- Monitoring activation requirements.
- Consent withdrawal.
- Data deletion.
- Current development restrictions.

The consent acceptance button remains disabled until the user selects the agreement checkbox.

The screen also provides access to previously stored data deletion without requiring consent acceptance.

After consent acceptance, the application does not yet open Android's accessibility settings, as described in the [privacy design](../month-2/privacy-design.md) (Section 4.2). The participant enables the accessibility service manually.

### 13.3 Home screen

The home screen is displayed when a stored consent timestamp is available.

It provides:

- Monitoring-request status.
- Monitoring activation and pause controls.
- Consent withdrawal.
- Stored research-data deletion.
- Development-mode information.
- Manual reactivation information.

The monitoring status is displayed as either:

- Monitoring requested
- Monitoring paused

The wording deliberately avoids claiming that a monitoring request confirms active behavioral collection.

The screen explicitly informs the user that live interaction collection is currently disabled.

The home screen does not yet explain how to disable the accessibility service in Android settings, which the [privacy design](../month-2/privacy-design.md) requires (Section 9), and does not yet show the data-collection status planned under FR10.

### 13.4 Confirmation dialogs

Consent withdrawal and data deletion require explicit confirmation.

The withdrawal dialog explains that monitoring will stop and stored consent will be removed while existing research records are retained.

The deletion dialog explains that monitoring will stop and locally stored research records will be removed while consent is retained.

Both dialogs explain the treatment of unfinished measurements.

Cancelling a confirmation dialog does not initiate the corresponding privacy operation.

### 13.5 MonitoringUiController

MonitoringUiController coordinates user-requested operations independently of the composable interface.

The supported actions are:

| Action | Purpose |
|---|---|
| ACCEPT_CONSENT | Persist consent |
| ENABLE_MONITORING | Request monitoring activation |
| PAUSE_MONITORING | Stop monitoring while retaining consent |
| WITHDRAW_CONSENT | Remove consent and stop monitoring |
| DELETE_DATA | Remove stored research records |

The controller maintains observable operation state containing:

- Current action.
- Error message.
- Success message.
- Required recovery action.

A new operation is rejected when another operation is already in progress or a privacy operation is active.

When recovery is required, the controller accepts only the corresponding retry action.

This reduces conflicting interface requests during privacy-sensitive operations.

### 13.6 Operation feedback

The interface displays progress information while an operation is being executed.

Conflicting controls are disabled during busy states.

Successful operations display completion messages.

Failed operations display error messages rather than unconditional success.

A failed pause, withdrawal, or deletion operation establishes a recovery action.

Monitoring authorization is invalidated when the controller handles an operation failure.

### 13.7 Storage error handling

If consent preferences cannot be read, the interface invalidates monitoring authorization and displays StorageErrorScreen.

The error screen provides options to:

- Retry reading the preferences.
- Withdraw consent.
- Delete stored research data.

These options remain subject to the current busy and recovery state.

The preference observation is restarted when the user requests a retry.

### 13.8 Interface state restoration

The implementation uses rememberSaveable for selected interface state, including confirmation-dialog visibility and the consent checkbox.

Persistent consent preferences are reloaded from DataStore.

The process-level controller maintains operation state independently of individual Activity instances.

These mechanisms support ordinary Activity recreation.

Complete process termination clears the in-memory controller and monitoring gate state.

Persistent recovery of incomplete privacy operations has not yet been implemented.

## 14. Implementation Results

### 14.1 Completed development components

| Component | Month 3 status |
|---|---|
| Text-change classification | Implemented and unit-tested |
| Typing feature extraction | Implemented and unit-tested |
| Scrolling feature extraction | Implemented and unit-tested |
| Application-switch estimation | Implemented and unit-tested; launcher defect open (Section 6.4) |
| Five-minute aggregation | Implemented and unit-tested |
| Low-activity typing suppression | Implemented and unit-tested |
| Room database schema | Implemented and instrumented-tested |
| Repository and validation | Implemented and tested |
| Monitoring-session authorization | Implemented and unit-tested |
| Database synchronization | Implemented and instrumented-tested |
| Privacy lifecycle coordination | Implemented and instrumented-tested |
| Consent interface | Implemented and manually tested |
| Monitoring controls | Implemented and manually tested |
| Data deletion controls | Implemented and tested |
| Screen-state integration | Implemented; live validation pending |
| Live behavioral collection | Intentionally disabled (`LIVE_COLLECTION_READY = false`) |
| Fatigue assessment storage | Implemented and tested |
| Fatigue assessment interface | Planned |
| Personalized baseline | Planned |
| Anomaly detection | Planned |
| Research-data export | Planned |

The completed implementation scope establishes the software foundation required for subsequent research functionality.

It does not represent a complete operational mental fatigue detection system.

### 14.2 Requirement status

The following table records the status of the functional requirements defined in the [system design](../month-2/system-design.md) at the end of Month 3.

| ID | Requirement | Planned for | Status at revision 794c61f |
|---|---|---|---|
| FR01 | User information and consent | Month 2 | Implemented; extended with withdrawal and deletion dialogs |
| FR02 | Interaction monitoring | Month 2 | Implemented; live processing disabled (`LIVE_COLLECTION_READY = false`) |
| FR03 | Sensitive context exclusion | Months 2–3 | Partly implemented: password flag, own application, and 19 excluded packages. Login-context exclusions not implemented; two password-manager entries incorrect (Section 11.3) |
| FR04a | Typing speed | Month 3 | Implemented; not independent of the correction ratio, and sensitive to short bursts (Section 6.2) |
| FR04b | Correction frequency | Month 3 | Implemented |
| FR05 | Scroll monitoring | Month 3 | Implemented; scroll distance cannot distinguish missing from zero values (Section 6.3) |
| FR06 | Application switching | Month 3 | Implemented; switches through launcher and system windows counted as zero (Section 6.4) |
| FR07 | Local storage | Month 3 | Implemented |
| FR08 | Feature aggregation | Month 3 | Implemented |
| FR09 | Fatigue self-report | Month 4 | Storage implemented; prompts and interface planned |
| FR10 | Monitoring status | Months 2–3 | Partly implemented: requested or paused status only. The data-collection status planned for Month 3 is not implemented |
| FR11 | Monitoring controls | Month 2 | Implemented |
| FR12 | Data deletion | Month 3 | Implemented for the database files |
| FR13 | Data export | Month 4 | Planned |
| FR14 | Personalized baseline | Month 4 | Planned |
| FR15 | Anomaly detection | Month 4 | Planned |
| FR16 | Fatigue feedback | Month 4 | Planned (Could) |

For NFR04, invalid scroll and application-switch events are counted per window in invalidEventCount, but the diagnostics counter on the status screen is not yet implemented.

### 14.3 Automated regression results

Both automated suites were rerun on commit 794c61f on November 30, 2026, after the commit was recorded at 16:54. The regression run produced the following results:

| Test category | Executed | Passed | Failed | Reported duration |
|---|---:|---:|---:|---:|
| JVM unit tests | 354 | 354 | 0 | 1.080 s |
| Android instrumented tests | 62 | 62 | 0 | 3.427 s |
| Total automated tests | 416 | 416 | 0 | 4.507 s |

No tests were skipped.

The unit tests were run after a clean build (`.\gradlew.bat clean assembleDebug testDebugUnitTest`; report generated at 17:48:08). The instrumented tests were run with `.\gradlew.bat connectedDebugAndroidTest` on an Android emulator (`emulator-5554`, Medium_Phone_API_37.0; report generated at 17:48:50). Gradle 9.9.1 was used for both. After the runs, HEAD was 794c61f and the `android-app` directory contained no modified or untracked files.

An earlier pre-commit run of the development working tree (approximately 14:46 and 14:48) had produced the same counts and outcome, with reported durations of 1.727 s and 1.314 s.

Passing tests do not establish readiness for participant data collection. The limitations in Section 16 and the prerequisites in Section 17.1 remain.

The automated tests cover feature extraction, temporal aggregation, validation, database operations, monitoring authorization, privacy-generation behavior, and lifecycle coordination.

The detailed test cases and verification evidence are documented separately in the Month 3 [testing report](testing-report.md).

### 14.4 Manual interface verification

An additional 18 manual interface test cases were executed, and all passed.

The manual checks covered:

- Consent-screen presentation.
- Agreement-checkbox behavior.
- Consent acceptance.
- Monitoring activation and pause.
- Activity recreation.
- Process restart behavior.
- Privacy confirmation dialogs.
- Cancellation of privacy actions.
- Consent withdrawal.
- Stored research-data deletion.
- Data deletion without renewed consent.

These checks provide functional interface evidence under the tested conditions.

They do not constitute exhaustive usability or accessibility evaluation.

### 14.5 Physical-device verification

Controlled verification was performed on a Samsung Galaxy S21 Ultra running Android 15.

The verification included:

- Android Debug Bridge device connectivity.
- Accessibility service connection.
- Preference observer initialization.
- Monitoring-request state changes.
- Privacy control execution.
- Inspection of the application's database directory after deletion.

The database-directory inspection returned:

```text
ls: databases: No such file or directory
```

This establishes that the inspected database directory was absent at the time of the check.

Because live collection was disabled, the result must not be interpreted as evidence that previously collected real participant data was successfully erased.

Deletion behavior involving populated synthetic databases was evaluated separately through automated instrumented tests.

### 14.6 Source-level privacy review

A source-level review was performed to identify potentially inappropriate access to interaction content and unauthorized database access paths.

The reviewed searches did not identify intentional retrieval of typed text or accessibility node contents in the monitoring implementation.

The reviewed production database operations were routed through the centralized database coordination architecture.

Searches also found no matching use of destructive migration fallback, main-thread query enabling, or the selected raw-interaction storage identifiers.

These findings provide supporting implementation evidence.

Source searches are not a substitute for comprehensive security analysis, runtime information-flow verification, or independent privacy assessment.

### 14.7 Build verification

The regression run on commit 794c61f started with a clean build: `.\gradlew.bat clean assembleDebug testDebugUnitTest` completed with BUILD SUCCESSFUL in 57 s, executing 45 of 46 actionable tasks. The subsequent instrumented build completed with BUILD SUCCESSFUL in 24 s.

The earlier pre-commit build was incremental and was therefore not a clean-build verification.

## 15. Version Control and Reproducibility

### 15.1 Source repository

The project is maintained using Git and GitHub.

Repository:

https://github.com/sunderiya-u/BurnoutDetector

The Month 3 integrated implementation was committed and successfully pushed to the master branch.

The local working tree was clean after the push.

### 15.2 Relevant development revisions

| Commit | Description |
|---|---|
| bb942a1 | Align research questions with KSS scale and correction ratio terminology |
| d1eaee9 | Implement behavioral feature extraction and five-minute window aggregation |
| 9ee962b | Implement Room database, repository validation and persistence tests |
| a064f6b | Refine literature review, research gap and evaluation methodology |
| 794c61f | Integrate monitoring lifecycle, privacy safeguards and consent UI |

These revisions provide traceability between the research methodology, feature extraction implementation, persistence architecture, and integrated monitoring lifecycle.

### 15.3 Integrated implementation revision

Commit 794c61f introduced the integrated monitoring lifecycle and privacy-interface implementation.

The commit summary shows:

- 21 changed files.
- 4,544 inserted lines.
- 361 deleted lines.

The commit was successfully pushed to the remote repository.

The number of changed lines represents implementation and test development activity rather than a direct measurement of software quality.

### 15.4 Reproducing the build and tests

From the android-app directory, a clean application build and the JVM unit tests can be executed using the command used for the regression run in Section 14.3:

```powershell
.\gradlew.bat clean assembleDebug testDebugUnitTest
```

Android instrumented tests can be executed using:

```powershell
.\gradlew.bat connectedDebugAndroidTest
```

An appropriate Android emulator or connected testing device is required for instrumented execution.

The intended test environment should be selected before running the instrumented suite.

In the current revision, `LIVE_COLLECTION_READY` remains `false`, so live interaction events are not processed.

## 16. Known Limitations

### 16.1 Live collection validation

The most significant current limitation is that continuous live behavioral collection has not been validated.

The feature extraction algorithms have been evaluated using synthetic inputs.

The accessibility service and monitoring controls have been integrated, but `LIVE_COLLECTION_READY` is `false`, which prevents real interaction events from being processed.

The current results therefore establish implementation behavior under controlled conditions rather than real-world monitoring reliability.

### 16.2 Device compatibility

Physical-device verification has been performed on one Samsung Android device.

Different manufacturers may apply different background-execution restrictions, accessibility behavior, and battery-management policies.

Validation on at least one additional physical device from a different manufacturer is required.

### 16.3 Behavioral measurement accuracy

The extracted features are indirect measurements derived from accessibility metadata.

Typing measurements may be affected by:

- Autocorrection.
- Predictive text.
- Clipboard operations.
- Keyboard implementation differences.
- Application-specific text-change behavior.
- Accessibility event-delivery delays.

Scrolling and application-switching measurements are also approximations.

In addition, three properties of the current revision affect the research measurements directly:

- Switches made through the home screen, the recent-applications screen, or the notification shade are counted as zero switches (Section 6.4).
- Typing speed and the correction ratio are not independent, because deletion-related intervals can contribute to the active typing duration; short typing bursts can also inflate speed estimates (Section 6.2).
- Scroll distance cannot distinguish missing distance information from zero distance (Section 6.3).

The implemented measurements must not be interpreted as exact physical interaction counts.

### 16.4 Sensitive-context identification

Password-field detection and package-based filtering provide additional privacy protection but are not exhaustive.

The fixed exclusion list cannot identify every sensitive application or confidential interaction.

Some applications may expose incomplete or inconsistent accessibility metadata.

The login-context exclusions described in the privacy design are not yet implemented, and two password-manager entries in the exclusion list do not match the currently distributed applications (Section 11.3).

Further controlled privacy testing is required before participant deployment.

### 16.5 Persistent privacy-operation recovery

MonitoringUiController maintains recovery state in memory.

If a privacy operation fails, the current process invalidates monitoring authorization and requires the user to retry the failed operation.

However, complete process termination clears the recovery state.

Although MonitoringGate starts closed in a new process, a previously failed consent withdrawal may leave persistent consent information available.

A user could subsequently request monitoring activation without the application remembering the incomplete privacy operation.

A persistent recovery marker or equivalent fail-closed mechanism should therefore be implemented before enabling participant data collection.

### 16.6 Database concurrency

The database coordination architecture validates write authorization after acquiring its mutex.

However, the authorization check and subsequent insertion are not atomic.

An already authorized insertion may complete after monitoring permission changes.

The current privacy-operation synchronization and deletion mechanisms address coordinated database activity, but additional race-condition and failure-injection testing remains necessary.

### 16.7 Partial-window retention

The first-persisted-window policy prevents duplicate records but may discard additional observations after monitoring resumes within an already finalized interval.

Screen-state changes, clock adjustments, and observation gaps may also cause unfinished measurements to be discarded.

Because monitoring is suspended whenever the screen is off or the device is locked, complete windows require five minutes of uninterrupted monitoring availability with an interactive screen and unlocked device, and are expected to be infrequent (Section 7.1). Continuous physical interaction is not required.

The resulting missing coverage must be considered during research evaluation.

### 16.8 Storage failure testing

Controlled tests cover selected lifecycle and stop-handler failure scenarios.

Actual persistent storage failures, corrupted preference files, unexpected process termination during deletion, and all possible database failure conditions have not been comprehensively evaluated.

### 16.9 Resource consumption

The feature trackers use incremental state and avoid retaining complete event histories.

However, the following properties have not yet been measured during continuous live operation:

- Battery consumption.
- CPU overhead.
- Memory usage over extended monitoring periods.
- Database growth under realistic usage.
- Long-duration service reliability.

The intended resource-consumption targets remain unverified.

### 16.10 Scientific validity

The current implementation does not establish a validated relationship between the extracted behavioral features and mental fatigue.

The selected thresholds are engineering heuristics.

No personalized baseline, anomaly-detection model, or empirical fatigue-prediction evaluation has been completed.

The prototype must not be presented as a diagnostic system for burnout or other medical conditions.

## 17. Future Development

### 17.1 Prerequisites for participant data collection

Before enabling participant-facing live collection, the following activities are required:

1. Correct application-switch counting across launcher and system user interface windows (Section 6.4).
2. Agree the window eligibility rule for the primary analysis, for example complete windows or a minimum monitored duration, with the supervisor (Section 7.1).
3. Finalize the typing-speed definition (Section 6.2).
4. Distinguish unavailable from zero scroll distance, or exclude scroll distance from the primary analysis (Section 6.3).
5. Implement the login-context exclusions and correct the password-manager package names (Section 11.3).
6. Open the accessibility settings from the consent flow and explain how to disable the accessibility service, as required by the privacy design (Sections 13.2 and 13.3).
7. Implement persistent recovery for incomplete privacy operations.
8. Review additional monitoring and persistence race conditions.
9. Perform controlled storage-failure testing.
10. Re-verify the merged Android manifest of the build distributed to participants.
11. Rerun both automated test suites on the revision distributed to participants (Section 14.3).
12. Review the consent information and privacy procedures with the supervisor.
13. Obtain any required research and ethics approval.
14. Perform controlled live validation using appropriate non-sensitive test interactions.
15. Validate behavior on an additional physical device.

`LIVE_COLLECTION_READY` must remain `false` until these prerequisites have been addressed.

### 17.2 Fatigue assessment functionality

The next research implementation phase will introduce participant-facing subjective assessments using the Karolinska Sleepiness Scale.

The planned functionality includes:

- Scheduled assessment prompts.
- Self-initiated assessments.
- Response recording.
- Unanswered-prompt tracking.
- Assessment-response rate calculation.

The existing FatigueReport entity and repository provide the persistence foundation for these features.

### 17.3 Personalized baseline construction

The system will subsequently establish individualized behavioral reference measurements.

The baseline will be constructed from eligible observation windows collected during an appropriate calibration period.

The baseline construction method must account for:

- Missing behavioral measurements.
- Insufficient typing activity.
- Partial observation windows.
- Individual differences in interaction behavior.
- Temporal variation.
- Separation between calibration and evaluation observations.

The final calibration duration and eligibility criteria require further methodological definition.

### 17.4 Anomaly detection

The planned anomaly-detection component will compare recent behavioral measurements with the individual's established baseline.

The objective is to identify unusual deviations in behavioral patterns.

Such deviations will not automatically be interpreted as evidence of mental fatigue.

Other factors, including application usage, environmental conditions, physical activity, and individual behavioral variation, may also influence the measurements.

The final anomaly-scoring and decision rules remain to be implemented and evaluated.

### 17.5 Research evaluation

The planned evaluation will associate answered subjective assessments with preceding behavioral observation windows.

The evaluation will investigate whether deviations from personalized behavioral baselines are associated with increased subjective sleepiness.

The evaluation should distinguish baseline calibration observations from subsequent evaluation observations.

It should also document missing-data handling, eligible-window selection, comparison methods, and assessment-level performance measures.

The proposed research methodology will be refined before empirical evaluation begins.

### 17.6 Research-data export

A user-controlled research-data export mechanism remains planned.

The export implementation should preserve the data-minimization principles established by the current architecture.

Exported records should contain only the research measurements required for the approved evaluation procedure.

The privacy implications of exported copies, temporary export files, and deletion behavior must be addressed before implementation is considered complete.

## 18. Conclusion

The third development phase establishes the core software foundation of the Burnout Detector research prototype.

The implementation integrates modular behavioral feature extraction, fixed five-minute temporal aggregation, validated local persistence, consent-aware monitoring authorization, privacy lifecycle coordination, and a user-controlled Jetpack Compose interface.

The architecture separates monitoring authorization from persistent preferences and introduces generation-based session validation to reduce the risk of obsolete operations bypassing privacy-related state changes.

Centralized database coordination supports synchronized persistence, duplicate handling, and verified logical database deletion.

The regression run on commit 794c61f contains 416 passing automated tests, supported by 18 manual interface checks and selected physical-device verification activities (Section 14.3). Passing tests do not establish readiness for participant data collection.

These results provide evidence of implementation correctness within the evaluated conditions.

The current revision intentionally disables live behavioral collection and does not yet implement personalized fatigue detection.

Before data collection, application-switch counting, the window eligibility rule, the typing-speed definition, scroll-distance handling, and the login-context exclusions must be finalized (Section 17.1).

Persistent privacy recovery, controlled live validation, additional device testing, subjective assessment functionality, baseline construction, anomaly detection, and empirical evaluation remain necessary before the prototype can support its complete research objectives.

The completed Month 3 implementation therefore represents a tested technical foundation rather than a validated mental fatigue detection product.

## Appendix A. Source Code Organization

The principal implementation files are located under [`android-app/app/src/main/java/com/sunderiya/burnoutdetector/`](../../android-app/app/src/main/java/com/sunderiya/burnoutdetector/).

| Source file | Responsibility |
|---|---|
| BurnoutAccessibilityService.kt | Interaction acquisition and service integration |
| MonitoringGate.kt | Monitoring authorization |
| ConsentPreferences.kt | Persistent consent preferences |
| PrivacyEventFilter.kt | Sensitive-context filtering |
| MonitoringUiController.kt | User-operation coordination |
| ApplicationScope.kt | Process-level coroutine scope |
| MainActivity.kt | Compose interface |
| processing/EventClassifier.kt | Text-change classification |
| processing/TypingTracker.kt | Typing measurements |
| processing/ScrollGestureTracker.kt | Scrolling measurements |
| processing/AppSwitchTracker.kt | Application transitions |
| aggregation/WindowAccumulator.kt | Feature tracker coordination |
| aggregation/WindowManager.kt | Temporal aggregation |
| aggregation/FeatureCalculator.kt | Final feature calculations |
| aggregation/WindowSummary.kt | Aggregated behavioral representation |
| monitoring/MonitoringClock.kt | Timestamp acquisition |
| lifecycle/MonitoringLifecycleCoordinator.kt | Monitoring lifecycle coordination |
| lifecycle/MonitoringStopReason.kt | Stop-reason policies |
| data/DatabaseCoordinator.kt | Coordinated database operations |
| data/local/BurnoutDatabase.kt | Room database configuration |
| data/local/entity/InteractionWindow.kt | Behavioral window entity |
| data/local/entity/FatigueReport.kt | Subjective assessment entity |
| data/local/dao/InteractionWindowDao.kt | Behavioral window queries |
| data/local/dao/FatigueReportDao.kt | Assessment queries |
| data/repository/BurnoutRepository.kt | Validated persistence operations |
| data/mapper/WindowMapper.kt | Summary-to-entity conversion |
| data/validation/WindowValidator.kt | Behavioral window validation |
| data/validation/FatigueReportValidator.kt | Assessment validation |

## Appendix B. Related Documentation

| Document | Purpose |
|---|---|
| Month 1 [problem statement](../month-1/problem-statement.md), [literature review](../month-1/literature-review.md), [research questions](../month-1/research-questions.md) | Research problem, literature review and methodology |
| Month 2 [system design](../month-2/system-design.md) | Architecture and functional requirements |
| Month 2 [database design](../month-2/database-design.md) | Persistence model and temporal relationships |
| Month 2 [privacy design](../month-2/privacy-design.md) | Data minimization and privacy requirements |
| Month 3 [feature extraction](feature-extraction.md) | Mathematical definitions and feature extraction algorithms |
| Month 3 [architecture overview](architecture-overview.drawio) | Conceptual Draw.io architecture overview for the thesis and defense (Section 4.4) |
| Month 3 [architecture diagram](architecture.drawio) | Implementation-level Draw.io system architecture (Section 4.4) |
| Month 3 [data-flow diagram](data-flow.drawio) | Implementation-level Draw.io behavioral data flow (Section 4.4) |
| Month 3 [testing report](testing-report.md) | Detailed verification activities and test results |
| Month 3 [completion summary](completion-summary.md) | Development outcomes and outstanding work |

**Implementation revision:** 794c61f

**Development status:** Revised Month 3 implementation completed. Live behavioral collection remains disabled.
