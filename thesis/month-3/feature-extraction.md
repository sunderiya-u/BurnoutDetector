# Feature Extraction and Behavioral Window Aggregation

**Project:** Burnout Detector: Passive Mobile-Based Mental Fatigue Detection Using Typing and Interaction Patterns\
**Development phase:** Month 3\
**Implementation language:** Kotlin\
**Platform:** Android\
**Date:** November 30, 2026\
**Status:** Implemented and tested using synthetic inputs; live collection validation pending.

## 1. Introduction

The purpose of the feature extraction component is to transform smartphone interaction metadata into numerical behavioral measurements that can support the investigation of short-term mental fatigue.

Rather than collecting the semantic content of user interactions, the proposed system focuses on measurable characteristics of interaction behavior, including typing activity, correction frequency, scrolling patterns, and application switching.

The underlying research assumption is that changes in these behavioral characteristics relative to an individual's normal interaction patterns may provide useful indicators of mental fatigue. However, the relationship between the extracted features and mental fatigue has not yet been empirically established within this project.

The Month 3 implementation establishes the computational foundation for subsequent personalized baseline construction, anomaly detection, and comparison with self-reported fatigue assessments.

The main objectives of this development phase are:

- To classify interaction events using numerical metadata.
- To extract measurable typing, scrolling, and application-switching features.
- To aggregate measurements into fixed five-minute observation windows.
- To distinguish missing measurements from genuine zero-valued measurements. Scroll distance is currently an exception (Section 5.7).
- To minimize the collection and persistence of potentially sensitive information.
- To maintain temporal consistency when monitoring is interrupted or device clocks change.
- To provide independently testable feature extraction components.

## 2. Interaction Event Acquisition

### 2.1 Android AccessibilityService

The Android AccessibilityService framework provides the event interface used by the prototype.

The service is configured to receive three accessibility event categories.

| Accessibility event | Intended measurement |
|---|---|
| TYPE_VIEW_TEXT_CHANGED | Typing and correction activity |
| TYPE_VIEW_SCROLLED | Scrolling activity |
| TYPE_WINDOW_STATE_CHANGED | Application switching |

The feature extraction pipeline uses selected numerical event properties and temporary application identifiers.

The implementation does not intentionally access the textual content of accessibility events, previous text values, or accessibility node contents.

Window-content retrieval is disabled in the accessibility service configuration.

### 2.2 Input metadata

| Metadata | Purpose |
|---|---|
| addedCount | Number of characters reported as added |
| removedCount | Number of characters reported as removed |
| Elapsed timestamp | Duration and interval calculations |
| Wall-clock timestamp | Window alignment |
| UTC offset | Temporal context |
| Horizontal scroll delta | Scroll distance estimation |
| Vertical scroll delta | Scroll distance estimation |
| Application package identifier | Temporary application transition tracking |

Application identifiers are used temporarily in memory. They are not included in the persisted behavioral window summary.

### 2.3 Current development status

The event-processing pipeline has been integrated with the Android accessibility service. However, live behavioral collection is intentionally disabled: the `LIVE_COLLECTION_READY` development safeguard is set to `false`.

Consequently, the implemented feature extraction algorithms have been evaluated using synthetic event sequences rather than continuous real-world participant interaction data.

## 3. Text-Change Event Classification

### 3.1 Classification method

The EventClassifier component converts numerical text-change metadata into predefined behavioral categories.

Let:

- A represent the reported added character count.
- R represent the reported removed character count.
- N represent the net character change.

The net change is calculated as:

N = A − R

Events containing negative added or removed counts are classified as invalid.

For valid numerical inputs, classification is performed according to the following rules.

| Condition | Classification |
|---|---|
| A < 0 or R < 0 | INVALID |
| N = 1 | TYPED_CHARACTER |
| N = −1 | DELETION |
| N = 0 | IGNORED |
| Any other net change | REPLACEMENT |

### 3.2 Classification examples

| Added count | Removed count | Net change | Classification |
|---:|---:|---:|---|
| 1 | 0 | 1 | TYPED_CHARACTER |
| 0 | 1 | −1 | DELETION |
| 5 | 0 | 5 | REPLACEMENT |
| 0 | 3 | −3 | REPLACEMENT |
| 2 | 2 | 0 | IGNORED |
| 3 | 2 | 1 | TYPED_CHARACTER |
| −1 | 0 | Not evaluated | INVALID |

The classification is based exclusively on numerical differences. No textual comparison is performed.

### 3.3 Interpretation and limitations

The resulting categories are behavioral proxies rather than verified physical keyboard actions.

For example, an event with a net increase of one character may originate from manual typing, predictive text, autocorrection, or another input mechanism.

Similarly, the REPLACEMENT category represents text changes with a net magnitude greater than one. It does not necessarily indicate that existing text was physically replaced.

Equal-length replacements are classified as IGNORED because their net character change is zero.

Therefore, the extracted measurements should not be interpreted as exact keystroke counts, verified backspace actions, or direct measurements of typing errors.

## 4. Typing Feature Extraction

The TypingTracker component maintains aggregated typing measurements within the current observation window.

### 4.1 Typing activity counters

Three primary counters are maintained:

- T: number of events classified as TYPED_CHARACTER.
- D: number of events classified as DELETION.
- R: number of events classified as REPLACEMENT.

Each accepted event increments its corresponding counter by one.

A replacement event increments the replacement counter once, regardless of the magnitude of the underlying text change.

Ignored events do not modify the counters. Invalid events are tracked internally.

### 4.2 Active typing duration

Active typing duration is estimated from the intervals between consecutive typed-character and deletion events.

Let tᵢ represent the elapsed timestamp of an eligible typing event.

The interval between consecutive eligible events is:

Δtᵢ = tᵢ − tᵢ₋₁

An interval contributes to active typing duration only when:

0 ≤ Δtᵢ ≤ 2,000 ms

The accumulated active typing duration is the sum of all eligible intervals:

T_active = Σ Δtᵢ

Intervals greater than 2,000 milliseconds are excluded to avoid treating extended inactivity as active typing.

The first eligible event establishes a timestamp reference without contributing any duration.

Replacement, ignored, and invalid events do not update the typing timing reference.

Negative timestamps are rejected. An out-of-order nonnegative typing timestamp does not contribute to active duration or move the timing reference backwards, although its classification counter may already have been incremented.

### 4.3 Active typing duration example

| Event | Timestamp (ms) | Interval (ms) | Contribution (ms) |
|---|---:|---:|---:|
| Typed character | 1,000 | — | 0 |
| Typed character | 1,400 | 400 | 400 |
| Deletion | 1,700 | 300 | 300 |
| Typed character | 4,700 | 3,000 | 0 |
| Typed character | 5,200 | 500 | 500 |

Total active typing duration:

T_active = 400 + 300 + 500 = 1,200 ms

The three-second inactivity interval is excluded.

### 4.4 Typing speed

Typing speed is calculated using the typed-character event count and accumulated active typing duration.

Typing speed = (T × 60,000) / T_active

The multiplication by 60,000 converts the millisecond-based duration into minutes.

The resulting unit is estimated typed characters per minute (CPM).

Typing speed is calculated only when:

- At least 20 typed-character events are present.
- Active typing duration is greater than zero.

Otherwise, the value is stored as null.

#### Example

For 60 typed-character events and 30,000 milliseconds of active typing duration:

Typing speed = (60 × 60,000) / 30,000

Typing speed = 120 CPM

This value represents an estimated rate derived from accessibility events rather than a verified physical typing speed.

#### Interpretation of the typing-speed definition

Two properties of this definition must be considered when the feature is interpreted.

- **Coupling with the correction ratio.** An interval that ends in a deletion contributes to T_active when it does not exceed 2,000 ms, but the deletion does not contribute to T. For a fixed number of typed characters, additional deletion-related duration can therefore reduce the estimated typing speed. Typing speed and the correction ratio (Section 4.5) are consequently not independent. An increase in deletions does not necessarily reduce typing speed: a deletion between two typed characters that are already less than 2,000 ms apart does not change T_active, whereas time spent deleting that extends a typing burst does. This must be considered when hypotheses H1a (lower typing speed) and H1b (higher correction ratio) are evaluated together.
- **Burst boundaries.** The first eligible event of a typing burst, whether at the start of a window, after a pause longer than 2,000 ms, or after a context interruption, contributes no active typing duration. If that event is classified as a typed character, it increments T without adding duration, which can inflate speed estimates for short bursts. A window consisting of many short bursts can therefore yield a higher estimated speed than a window with the same number of characters typed in fewer, longer bursts.

For illustration, ignoring the 20-event minimum, the example in Section 4.3 contains T = 4 typed characters and T_active = 1,200 ms, giving 4 × 60,000 / 1,200 = 200 CPM. The 300 ms interval that ends in the deletion is part of T_active. If only intervals ending in a typed character were accumulated, T_active would be 900 ms and the estimated speed approximately 267 CPM.

Because individual events are not stored, these properties cannot be corrected after data collection. An alternative definition, such as accumulating only intervals that end in a typed character, would have to be implemented before the participant study.

### 4.5 Correction ratio

The correction ratio represents the proportion of deletion events among typed-character and deletion events.

Correction ratio = D / (T + D)

The ratio ranges from zero to one.

Replacement events are excluded from both the numerator and denominator.

The measurement is calculated only when the minimum typing activity requirement is satisfied and the denominator is greater than zero.

#### Example

For 60 typed-character events and 15 deletion events:

Correction ratio = 15 / (60 + 15)

Correction ratio = 0.20

This corresponds to a deletion-event proportion of 20%.

A higher correction ratio may indicate increased correction-related activity. However, it cannot independently establish that the user made more typing errors or experienced mental fatigue.

### 4.6 Minimum typing activity and privacy suppression

The FeatureCalculator applies a minimum typing activity threshold of 20 typed-character events per observation window.

When T < 20, all six typing-related fields are suppressed:

| Field | Suppressed value |
|---|---|
| typedCharCount | null |
| deletionCount | null |
| replacementCount | null |
| activeTypingMs | null |
| typingSpeed | null |
| correctionRatio | null |

The suppression mechanism serves two purposes:

1. It reduces the persistence of measurements derived from very small amounts of typing activity.
2. It avoids calculating typing statistics from insufficient observations.

A null value indicates an unavailable or suppressed measurement rather than an observed value of zero.

The threshold is an engineering decision and has not yet been validated as an optimal statistical or privacy threshold.

## 5. Scrolling Feature Extraction

The ScrollGestureTracker component transforms individual scrolling events into estimated scrolling gestures.

### 5.1 Gesture grouping

Successive scrolling events are assigned to the same gesture when their elapsed timestamp difference is no greater than 300 milliseconds.

Let Δs represent the interval between consecutive scrolling events.

- If 0 ≤ Δs ≤ 300 ms, the current gesture continues.
- If Δs > 300 ms, the previous gesture is finalized and a new gesture begins.

Negative and out-of-order timestamps are rejected.

A gesture may also be finalized when the application context changes or becomes uncertain.

This method groups temporally related scrolling events without requiring access to screen content or physical touch coordinates.

### 5.2 Scroll gesture count

The scroll gesture count represents the number of estimated scrolling gestures observed during the current window.

A gesture containing only one scrolling event is counted as a gesture with zero measured duration.

The snapshot operation includes the currently unfinished gesture without modifying the internal tracker state.

### 5.3 Gesture duration

For gesture j, its duration is calculated as:

dⱼ = t_end,j − t_start,j

The duration represents the elapsed time between the first and last observed scrolling events belonging to the gesture.

No additional inactivity interval is added after the last event.

### 5.4 Active scrolling duration

The total active scrolling duration is the sum of individual gesture durations:

S_active = Σ dⱼ

The resulting measurement is expressed in milliseconds.

#### Example

Consider scrolling events at the following timestamps:

| Timestamp (ms) | Assigned gesture |
|---:|---|
| 1,000 | Gesture 1 |
| 1,100 | Gesture 1 |
| 1,250 | Gesture 1 |
| 1,800 | Gesture 2 |
| 2,000 | Gesture 2 |

Gesture 1 duration = 1,250 − 1,000 = 250 ms

Gesture 2 duration = 2,000 − 1,800 = 200 ms

Scroll gesture count = 2

Total active scrolling duration = 450 ms

### 5.5 Scrolling variability

Scrolling variability is defined as the population standard deviation of observed gesture durations.

Let:

- n represent the number of gestures.
- dⱼ represent the duration of gesture j.
- μ represent the mean gesture duration.

The mean duration is:

μ = (Σ dⱼ) / n

The population standard deviation is:

σ = √[(Σ(dⱼ − μ)²) / n]

The resulting variability measurement is expressed in milliseconds.

At least two gestures are required. If fewer than two gestures are observed, scrolling variability is stored as null.

A variability value of zero indicates that all observed gestures in the window have identical durations.

### 5.6 Welford's online algorithm

The implementation calculates gesture-duration variance using Welford's online algorithm.

For each newly finalized gesture duration x:

1. Increment the observation count n.
2. Calculate δ = x − μ_previous.
3. Update the mean: μ_new = μ_previous + δ / n.
4. Calculate δ₂ = x − μ_new.
5. Update the accumulated squared deviation: M₂ = M₂ + δ × δ₂.

Population variance is calculated as:

Variance = M₂ / n

Scrolling variability is then:

σ = √Variance

The implementation constrains the calculated variance to a minimum of zero before applying the square root to protect against small negative floating-point rounding errors.

This approach avoids retaining a complete list of gesture durations and requires only a constant number of statistical state variables.

#### Example

For three gesture durations of 100, 200, and 300 milliseconds:

Mean duration = 200 ms

Population variance = (10,000 + 0 + 10,000) / 3

Population variance ≈ 6,666.67 ms²

Scrolling variability ≈ 81.65 ms

### 5.7 Scroll distance

When numerical scroll deltas are available, the tracker estimates the cumulative scrolling distance.

For an individual event:

Distance = |Δx| + |Δy|

For all accepted events:

S_distance = Σ (|Δxᵢ| + |Δyᵢ|)

This is a Manhattan-distance measurement rather than Euclidean distance.

For example, an event containing a horizontal delta of −20 pixels and a vertical delta of 100 pixels contributes:

Distance = 20 + 100 = 120 pixels

The tracker accumulates available axes independently. If neither axis is available for any accepted event in the window, the distance measurement is stored as null.

A partially available distance measurement may underestimate the total movement.

Scroll distance is affected by device resolution, application behavior, and the availability of accessibility metadata. It is not necessarily comparable across different devices without further normalization.

#### Unavailable versus zero deltas

The service treats a delta value of −1, the value Android uses for an undefined scroll delta, as unavailable. Device testing ([Month 2 testing report](../month-2/testing-report.md), Section 8.3) showed that most of the tested applications report a delta of 0 rather than −1 when they provide no distance information. Such zero values are currently accumulated as available measurements.

As a result, a window can contain scrollDistancePx = 0 even though no application reported an actual distance, and a window that mixes reporting and non-reporting applications cannot be distinguished from a window with genuinely short scrolls. This deviates from the objective of distinguishing missing measurements from zero-valued measurements (Section 1).

Scroll distance is therefore treated as a secondary, exploratory feature. The primary scrolling features are scrollGestureCount, scrollActiveMs, and scrollVariability.

## 6. Application-Switching Feature Extraction

### 6.1 Foreground application tracking

The AppSwitchTracker estimates application-switching frequency using temporary application package identifiers.

The first valid application identifier establishes the initial foreground reference and does not increment the application-switch counter.

When a different application identifier is received, the tracker creates a pending transition.

The transition is confirmed only when the pending application satisfies a minimum dwell-time requirement.

### 6.2 Minimum dwell time

The implemented minimum dwell time is 1,000 milliseconds.

Let:

- t_start represent the beginning of a pending transition.
- t_current represent the current elapsed timestamp.

The pending transition is eligible for confirmation when:

t_current − t_start ≥ 1,000 ms

Once confirmed, the application-switch counter is incremented by one and the candidate becomes the confirmed application.

Repeated events from the same pending application do not restart its dwell timer.

Returning to the previously confirmed application before the dwell threshold is reached cancels the pending transition.

A different candidate received before confirmation replaces the pending candidate.

Pending transitions are evaluated when accepted window events arrive or when the tracker receives a time-advancement update.

### 6.3 Application-switching example

| Timestamp (ms) | Observation | Result |
|---:|---|---|
| 0 | Application A | Establish initial reference |
| 500 | Application B | Start pending transition |
| 900 | Application A | Cancel pending transition |
| 2,000 | Application C | Start pending transition |
| 3,000 | Time advancement | Confirm Application C |

Final application-switch count = 1

The short transition to Application B is not counted because it does not satisfy the dwell requirement.

### 6.4 Context interruption

When the foreground context becomes uncertain, the confirmed and pending application identifiers are cleared.

This prevents the tracker from assuming uninterrupted application continuity across excluded or sensitive contexts.

The next valid application establishes a new initial reference without incrementing the switch counter.

#### Consequence for application switching

Context interruption is triggered by every event that the privacy filter rejects (Section 9.2). This includes events from launcher applications and the system user interface, which also occur during ordinary application switching.

When the user moves from Application A to the home screen and then opens Application B, the launcher event clears the confirmed application, and Application B becomes a new initial reference. This sequence is therefore counted as **zero** switches. The Month 2 design decision ([testing report](../month-2/testing-report.md), Section 8.4) intended the launcher not to be counted as an application, so that the same sequence counts as one switch.

The same applies to switches made through the recent-applications screen, which is typically provided by the launcher, and to applications opened from the notification shade when the system user interface reports a window change. In the current implementation, appSwitchCount therefore mainly reflects direct transitions between applications, such as following a link or sharing content into another application, and substantially underestimates application switching.

This must be resolved before the feature is used to evaluate hypothesis H1d, for example by treating launcher and system user interface windows as transparent, so that the previously confirmed application remains the reference, rather than as interruptions.

### 6.5 Privacy considerations

Application package identifiers are retained only as temporary tracker state.

The final feature summary contains the application-switch count rather than the names or identifiers of the applications used.

This reduces the amount of application-specific information retained by the system.

The measurement remains an approximation because accessibility window-state events do not always correspond directly to physical application-switching actions.

## 7. Five-Minute Window Aggregation

### 7.1 Aggregation architecture

The feature extraction components are coordinated by the WindowAccumulator, WindowManager, and FeatureCalculator classes.

The WindowAccumulator maintains the current typing, scrolling, and application-switching tracker states.

The WindowManager controls temporal boundaries, observation duration, monitoring interruptions, and summary finalization.

The FeatureCalculator transforms accumulated measurements into a privacy-filtered WindowSummary.

The resulting summary can then be passed to the database persistence layer.

### 7.2 Fixed observation windows

The implemented system uses fixed, non-overlapping five-minute observation windows.

The window duration is:

W = 300,000 ms

For a wall-clock timestamp t, the window start is calculated as:

WindowStart = t − (t mod W)

The window end is:

WindowEnd = WindowStart + W

Each window represents the half-open interval:

[WindowStart, WindowEnd)

An event occurring exactly at the end boundary belongs to the next window.

For example:

| Window | Start | End |
|---|---|---|
| 1 | 14:00:00 | 14:05:00 |
| 2 | 14:05:00 | 14:10:00 |
| 3 | 14:10:00 | 14:15:00 |

These are clock-aligned aggregation windows rather than continuously sliding feature extraction windows.

The subsequent research evaluation may combine multiple preceding windows to construct a longer assessment interval.

### 7.3 Wall-clock and elapsed-time separation

The implementation separates wall-clock timestamps from elapsed-time measurements.

Wall-clock timestamps provide calendar-aligned window boundaries.

Elapsed timestamps provide a monotonic reference for duration and interval calculations.

At monitoring initialization, the WindowManager records a wall-clock anchor and an elapsed-time anchor.

The expected wall-clock time is calculated as:

ExpectedWallTime = AnchorWallTime + (CurrentElapsedTime − AnchorElapsedTime)

This projection reduces the influence of small wall-clock adjustments on duration calculations.

The UTC offset is retained as window metadata.

### 7.4 Monitoring coverage

The WindowManager accumulates elapsed monitoring time within each window.

The monitored duration is represented by monitoredMs.

A window is classified as complete when:

monitoredMs = 300,000 ms

A window with positive monitoring duration below 300,000 milliseconds is classified as partial.

Windows with no positive monitored duration are not finalized.

For example, if monitoring begins at 14:02:00 and continues until 14:05:00, the first window has 180,000 milliseconds of monitoring coverage and is classified as partial.

The following continuously monitored five-minute window may be classified as complete.

Monitoring coverage represents estimated observation availability. It does not establish that the user interacted with the device throughout the entire interval.

#### Screen state and window completeness

Window monitoring runs only while the screen is interactive and the device is unlocked. When the screen turns off, the service ends the current monitoring segment as a normal pause (stop reason SCREEN_OFF), and the partial window is stored. Monitoring restarts only after the device is unlocked again, normally part-way through a window. If the one-second timer detects that the screen is no longer interactive before the screen-off broadcast is handled, the unfinished window is discarded instead of being stored.

Consequently, a window is complete only if it had uninterrupted monitoring availability with an interactive screen and unlocked device for the entire clock-aligned five-minute interval. Continuous physical interaction is not required, but the screen normally turns off after the device's screen timeout when there is no interaction, which also ends monitoring availability. Because smartphones are frequently used in short sessions, complete windows are expected to be considerably less frequent than partial windows. In addition, if the device is unlocked again within the same five-minute interval, the resumed portion is not stored (Section 7.9).

The primary analysis currently uses complete windows only ([research questions](../month-1/research-questions.md), Operational Definitions; [database design](../month-2/database-design.md), Section 4). This may substantially reduce the number of eligible assessment periods. The window eligibility rule, for example a minimum monitoredMs instead of full coverage, should therefore be agreed with the supervisor before data collection.

### 7.5 Window boundary handling

When an observation crosses a window boundary, the WindowManager finalizes the preceding window before processing the event in the next window.

Typing and scrolling tracker measurements are reset at each boundary.

Application-switching counters are also reset, but the foreground application reference and pending transition state are retained during continuous monitoring.

A transition confirmed strictly before a boundary contributes to the preceding window. A transition confirmed exactly at the boundary contributes to the new window.

This preserves application-switch continuity while preventing typing and scrolling durations from being directly accumulated across separate windows.

A scroll gesture that continues across a boundary is split into two gestures: the part before the boundary is included in the preceding window, and the remainder starts a new gesture in the next window.

### 7.6 Clock adjustments

The WindowManager compares the observed wall-clock timestamp with the projected wall-clock timestamp.

The configured tolerance is 2,000 milliseconds.

If the absolute difference exceeds this tolerance, the current unfinished window is discarded and the clock references are reinitialized.

A change in the UTC offset also triggers reinitialization.

This prevents a single observation window from combining measurements across significant clock adjustments or changes in temporal context.

### 7.7 Observation-gap protection

The maximum permitted interval between successive monitoring observations is 5,000 milliseconds.

If the elapsed observation gap exceeds this threshold, the unfinished window is discarded and monitoring is reinitialized at the current timestamp.

This mechanism prevents the system from automatically interpreting extended unobserved intervals as continuously monitored time.

The threshold is a conservative engineering safeguard. It may discard valid measurements when the operating system delays service execution.

### 7.8 Partial windows and monitoring interruption

The WindowManager provides separate pause and discard operations.

During a normal pause, the manager attempts to finalize the current window using the available positive monitoring coverage.

During a discard operation, the unfinished measurements are cleared without generating a summary.

The surrounding lifecycle implementation uses these operations to distinguish normal monitoring interruptions from privacy-related actions such as consent withdrawal and data deletion.

Previously persisted records are retained during consent withdrawal unless the user separately requests deletion.

### 7.9 Duplicate and backward window prevention

The WindowManager retains the start timestamp of the most recently finalized window within its current instance.

A subsequent window is rejected if its start timestamp is equal to or earlier than the previously finalized timestamp.

This prevents duplicate and backward window finalization within the same manager instance.

The persistence layer additionally uses a unique window-start constraint.

The current policy retains the first finalized summary for a given window. Consequently, resuming monitoring within a previously finalized partial window does not merge the new measurements into that record.

This conservative policy simplifies temporal consistency but may reduce the amount of retained observation coverage.

## 8. Feature Summary

### 8.1 Behavioral measurements

| Field | Description | Unit | Availability |
|---|---|---|---|
| typedCharCount | Typed-character event count | Count | Minimum 20 typed events |
| deletionCount | Deletion-event count | Count | Minimum 20 typed events |
| replacementCount | Replacement-category event count | Count | Minimum 20 typed events |
| activeTypingMs | Accumulated eligible typing intervals | ms | Minimum 20 typed events |
| typingSpeed | Estimated typed-character rate | CPM | Minimum 20 typed events and positive duration |
| correctionRatio | Deletion proportion | Ratio, 0–1 | Minimum 20 typed events |
| scrollGestureCount | Estimated scrolling gestures | Count | Always available |
| scrollActiveMs | Total gesture duration | ms | Always available |
| scrollVariability | Population standard deviation of gesture durations | ms | At least two gestures |
| scrollDistancePx | Sum of available absolute scroll deltas | px | At least one available delta (see Section 5.7) |
| appSwitchCount | Confirmed application transitions | Count | Always available (see Section 6.4) |

### 8.2 Window metadata and quality measurements

| Field | Description |
|---|---|
| startTime | Clock-aligned window start timestamp |
| endTime | Exclusive window end timestamp |
| utcOffsetMinutes | UTC offset associated with the window |
| monitoredMs | Estimated monitoring coverage |
| isComplete | Whether the entire window was monitored |
| eventCount | Number of accepted non-typing events |
| invalidEventCount | Aggregated scrolling and application-tracker invalid counts |

The generic eventCount excludes typing events.

The generic invalidEventCount excludes typing-related invalid counts. It may include invalid timestamp updates from the application-switching tracker and should therefore be interpreted as a quality indicator rather than an exact count of malformed accessibility events.

Excluding typing-related counters prevents the generic quality fields from directly exposing typing-event totals when typing measurements have been suppressed.

### 8.3 Implementation parameters

| Parameter | Value | Purpose |
|---|---:|---|
| Window duration | 300,000 ms | Consistent aggregation intervals |
| Maximum typing interval | 2,000 ms | Exclude extended typing inactivity |
| Minimum typing activity | 20 events | Low-activity suppression |
| Scroll gesture gap | 300 ms | Group related scrolling events |
| Minimum application dwell time | 1,000 ms | Reduce transient transitions |
| Minimum gestures for variability | 2 | Require multiple duration observations |
| Clock deviation tolerance | 2,000 ms | Handle significant clock adjustments |
| Maximum observation gap | 5,000 ms | Avoid unsupported monitoring coverage |
| Timer interval | 1,000 ms | Advance window time, confirm pending application switches, and detect screen-state changes |

These parameters are initial implementation heuristics. Their suitability for mental fatigue research must be evaluated using empirical observations.

## 9. Privacy and Computational Design

### 9.1 Data minimization

The feature extraction architecture follows a data-minimization approach.

Numerical counters, durations, statistical accumulators, and temporary context identifiers are used instead of retaining complete interaction histories.

The final behavioral summary does not contain:

- Typed messages or text strings.
- Password contents.
- Screenshots.
- Application package identifiers.
- Individual typing-event timestamps.
- Complete scrolling-event histories.

Only aggregated behavioral measurements and associated window metadata are intended for persistence.

### 9.2 Sensitive-context interruption

When an excluded or uncertain context is identified, the accumulator interrupts its current tracking context.

Context interruption is triggered when an event passes the monitoring checks but is rejected by PrivacyEventFilter, that is, when the event:

- is flagged as a password field by `isPassword()`;
- has a missing or blank package name;
- originates from Burnout Detector itself;
- originates from an excluded package: system user interface and settings, keyboards, permission controllers, launchers, known password managers, authenticator applications, or Samsung Pass; or
- has an unsupported event type.

The interruption operation:

- Clears the previous typing timing reference.
- Finalizes the currently observed scrolling gesture.
- Clears confirmed and pending foreground application identifiers.
- Removes the temporary application context reference.

The interruption does not automatically erase all measurements already accumulated during the current window.

Sensitive-context filtering is a best-effort safeguard and cannot guarantee identification of every password field, sensitive application, or confidential interaction.

**Not yet implemented.** The [privacy design](../month-2/privacy-design.md) (Section 5.2) describes the exclusion of text-change events from system sign-in and credential components (Google Play services and Android's credential manager). These packages are not included in the exclusion list of revision 794c61f, so this safeguard is not yet active. In addition, two password-manager entries in the exclusion list do not match the package identifiers of the currently distributed applications ([implementation report](implementation-report.md), Section 11.3).

### 9.3 Computational efficiency

The trackers maintain incremental state rather than complete event collections.

Typing counters and duration calculations require constant-time updates per accepted event.

Scrolling variability is maintained using Welford's online algorithm, which avoids storing all gesture durations.

Application-switch tracking requires only the current confirmed application, pending candidate, timestamps, and counters.

The feature trackers therefore require a constant number of state variables with respect to the number of processed events.

This design is intended to support efficient mobile processing. Actual battery consumption, execution overhead, and long-duration performance have not yet been measured.

### 9.4 Consent and lifecycle integration

The surrounding monitoring architecture integrates the feature extraction pipeline with consent preferences, monitoring-session validation, lifecycle coordination, and centralized database operations.

Normal monitoring pauses may preserve an eligible partial window.

Consent withdrawal and explicit data deletion discard unfinished measurements.

These operations are intended to prevent new unauthorized collection and persistence while respecting the user's privacy choices.

The current recovery mechanism for failed privacy operations is process-local. Persistent recovery across complete application process termination remains a future improvement.

## 10. Verification and Testing

The feature extraction components were tested using deterministic synthetic inputs.

The tests cover:

- Text-change classification.
- Typing counter behavior.
- Typing interval boundaries.
- Invalid and out-of-order timestamps.
- Scroll gesture grouping.
- Gesture-duration calculations.
- Population standard deviation.
- Missing scroll-distance measurements.
- Application dwell-time confirmation.
- Pending transition cancellation.
- Five-minute window boundaries.
- Partial monitoring coverage.
- Low-activity typing suppression.
- Clock changes and observation gaps.
- Context interruption and tracker resets.

The complete Month 3 project regression run on commit 794c61f, performed on November 30, 2026, contained:

| Test category | Successful tests | Reported duration |
|---|---:|---:|
| JVM unit tests | 354 | 1.080 s |
| Android instrumented tests | 62 | 3.427 s |
| Total automated tests | 416 | 4.507 s |

All automated tests in the regression run passed.

The JVM unit tests were executed after a clean build with `.\gradlew.bat clean assembleDebug testDebugUnitTest`. The instrumented tests were executed with `.\gradlew.bat connectedDebugAndroidTest` on an Android emulator (Medium_Phone_API_37.0), not on a physical device. An earlier pre-commit run of the development working tree had produced the same counts ([testing report](testing-report.md), Section 5.1).

These totals include the wider project components, including database persistence, privacy safeguards, lifecycle coordination, and default project tests. They should not be interpreted as 416 feature-extraction-specific tests.

An additional 18 manual interface tests were executed, and all passed.

Controlled physical-device checks were performed on a Samsung Galaxy S21 Ultra running Android 15 with live collection disabled.

These results establish evidence of implementation correctness under the tested conditions. They do not establish the scientific validity of the extracted features as indicators of mental fatigue.

## 11. Limitations and Future Improvements

### 11.1 Behavioral proxy limitations

Accessibility events do not provide a complete representation of physical user actions.

Typing measurements may be influenced by predictive text, autocorrection, clipboard operations, keyboard implementations, and application-specific behavior.

Deletion events cannot be interpreted directly as verified typing errors.

Typing speed and the correction ratio are not independent, because deletion-related intervals can contribute to the active typing duration. Short typing bursts can also inflate speed estimates (Section 4.4).

### 11.2 Scrolling measurement limitations

Scroll gestures are estimated using temporal grouping rather than physical touch trajectories.

The selected grouping threshold may combine separate gestures or divide a continuous interaction.

Scroll distance availability and interpretation may vary across applications and devices.

Many applications report a scroll delta of zero instead of an undefined value, so scrollDistancePx cannot distinguish missing distance information from zero distance (Section 5.7).

A gesture that crosses a window boundary is counted in both windows (Section 7.5).

### 11.3 Application-switching limitations

Window-state changes do not always correspond to actual application transitions.

The minimum dwell threshold may exclude genuine short application switches.

More importantly, the context-reset policy causes switches made through the home screen, the recent-applications screen, or the notification shade to be counted as zero switches (Section 6.4). In the current implementation, the application-switch count therefore substantially underestimates application switching and cannot yet be used to evaluate H1d.

### 11.4 Temporal aggregation limitations

Fixed five-minute windows simplify storage and evaluation but may divide continuous behavioral activity across boundaries.

The first-finalized-window policy can result in lost coverage after monitoring resumes within an already finalized interval.

Clock adjustments and observation-gap protection may discard unfinished measurements.

Because monitoring is suspended whenever the screen is off or the device is locked, complete windows require five minutes of uninterrupted monitoring availability with an interactive screen and unlocked device, and are expected to be infrequent (Section 7.4). Continuous physical interaction is not required.

### 11.5 Privacy limitations

Sensitive-context filtering is not exhaustive.

Low-activity suppression reduces the amount of retained information but does not guarantee anonymity or prevent every possible inference from behavioral measurements.

Database deletion is not equivalent to forensic secure erasure.

Persistent recovery following failed privacy operations requires additional implementation.

### 11.6 Scientific validation limitations

The current development phase has not established:

- Whether the extracted features reliably correlate with self-reported fatigue.
- Whether the selected thresholds are optimal.
- Whether the features remain consistent across different device manufacturers.
- Whether personalized anomaly detection can distinguish fatigue from other behavioral changes.
- Whether the monitoring pipeline satisfies its intended battery-consumption target.

Live behavioral collection remains disabled pending further controlled validation and appropriate research review. `LIVE_COLLECTION_READY` must remain `false` until then.

Future development will investigate personalized baseline construction, self-reported fatigue assessment using the Karolinska Sleepiness Scale, anomaly detection, and evaluation of the relationship between behavioral changes and subjective sleepiness.

The Karolinska Sleepiness Scale will be treated as a subjective sleepiness measure and a proxy relevant to the investigation of mental fatigue, rather than a direct diagnostic measure of burnout.

## 12. Conclusion

The Month 3 implementation establishes a modular feature extraction pipeline for transforming smartphone interaction metadata into aggregated behavioral measurements.

The implemented components support numerical text-change classification, typing activity estimation, scrolling gesture analysis, application-switch tracking, and fixed five-minute temporal aggregation.

Privacy-oriented mechanisms include low-activity typing suppression, temporary application-context tracking, context interruption, and integration with consent-aware monitoring lifecycle operations.

The synthetic-input tests and wider project regression results provide evidence that the implemented components behave as expected under the evaluated conditions.

The resulting feature extraction architecture provides a foundation for subsequent personalized baseline construction and mental fatigue research.

Further controlled live validation, cross-device evaluation, privacy recovery improvements, and empirical comparison with self-reported assessments are required before the system can be considered suitable for participant deployment.

In particular, application-switch counting across launcher and system windows (Section 6.4), the window eligibility rule (Section 7.4), the typing-speed definition (Section 4.4), and the login-context exclusions (Section 9.2) must be finalized before data collection.

## Appendix A. Source Code Traceability

All source files are located in `android-app/app/src/main/java/com/sunderiya/burnoutdetector/`.

| Component | Source file |
|---|---|
| Text-change classification | [processing/EventClassifier.kt](../../android-app/app/src/main/java/com/sunderiya/burnoutdetector/processing/EventClassifier.kt) |
| Typing feature tracking | [processing/TypingTracker.kt](../../android-app/app/src/main/java/com/sunderiya/burnoutdetector/processing/TypingTracker.kt) |
| Scrolling feature tracking | [processing/ScrollGestureTracker.kt](../../android-app/app/src/main/java/com/sunderiya/burnoutdetector/processing/ScrollGestureTracker.kt) |
| Application-switch tracking | [processing/AppSwitchTracker.kt](../../android-app/app/src/main/java/com/sunderiya/burnoutdetector/processing/AppSwitchTracker.kt) |
| Feature calculation and suppression | [aggregation/FeatureCalculator.kt](../../android-app/app/src/main/java/com/sunderiya/burnoutdetector/aggregation/FeatureCalculator.kt) |
| Tracker coordination | [aggregation/WindowAccumulator.kt](../../android-app/app/src/main/java/com/sunderiya/burnoutdetector/aggregation/WindowAccumulator.kt) |
| Temporal aggregation | [aggregation/WindowManager.kt](../../android-app/app/src/main/java/com/sunderiya/burnoutdetector/aggregation/WindowManager.kt) |
| Privacy filtering and context interruption | [PrivacyEventFilter.kt](../../android-app/app/src/main/java/com/sunderiya/burnoutdetector/PrivacyEventFilter.kt) |
| Event acquisition and screen-state handling | [BurnoutAccessibilityService.kt](../../android-app/app/src/main/java/com/sunderiya/burnoutdetector/BurnoutAccessibilityService.kt) |

Source code revision: 794c61f

Repository: https://github.com/sunderiya-u/BurnoutDetector

The source code revision represents the integrated Month 3 development prototype with live behavioral collection disabled.