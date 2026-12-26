# Month 4 Implementation Roadmap

## 1. Milestone Objective

Implement personalized baseline learning,
rule-based anomaly detection and user feedback
according to the approved thesis working plan.

## 2. Development Schedule

Day 1: Methodology and system design
Day 2: Personalized baseline implementation
Day 3: Rule-based anomaly detection
Day 4: Feedback interface and break notifications
Day 5: KSS assessment and reminders
Day 6: Data export, integration and priority fixes
Day 7: Regression testing and documentation

## 3. Acceptance Criteria

### FR14 - Personalized Baseline

- Uses eligible calibration windows.
- Calculates per-feature median and MAD.
- Enforces minimum observation requirements.
- Handles missing values and zero variability.
- Separates calibration from evaluation data.

### FR15 - Anomaly Detection

- Calculates standardized deviation scores.
- Supports directional and non-directional rules.
- Detects combined anomalies.
- Provides an insufficient-data outcome.
- Uses configurable thresholds.

### FR16 - Feedback

- Displays baseline and detection states.
- Provides optional break suggestions.
- Applies notification cooldown.
- Respects consent and monitoring status.
- Avoids medical diagnostic claims.

### FR09 - Fatigue Self-Assessment

- Provides a KSS assessment interface.
- Validates scores between 1 and 9.
- Stores response timestamps.
- Supports assessment reminders.
- Handles unanswered prompts.

### FR13 - Data Export

- Requires explicit user action.
- Exports permitted research measurements.
- Excludes raw text and application identifiers.
- Preserves data-minimization principles.

## 4. Verification Strategy

Each new component requires appropriate unit,
integration or manual interface tests.

Existing Month 3 regression tests must be rerun.

Actual test results must be recorded without
fabricating measurements or participant data.

## 5. Participant Readiness

Completing Month 4 does not automatically establish
readiness for participant data collection.

Live monitoring remains disabled until documented
technical, privacy and research prerequisites
have been satisfied.

## 6. Deliverables

- Kotlin source code
- Automated tests
- Updated application interface
- Architecture documentation
- Implementation report
- Testing report
- Completion summary
- Updated GitHub README
