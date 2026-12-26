# Month 4 — Completion Summary

**Project:** Passive Mobile-Based Mental Fatigue Detection Using Typing and Interaction Patterns

**Student:** Sunderiya Uuganbayar

**Institution:** University of Debrecen, Faculty of Informatics

**Completion date:** December 26, 2026

**Tested implementation:** 41558d1

## 1. Objectives

The Month 4 objectives were to implement personalized
baseline modeling, anomaly detection and user feedback
mechanisms while maintaining a modular research architecture.

Sleepiness assessments and research data export were also
implemented to support preparation for the subsequent user study.

## 2. Implementation Results

| Component | Status |
|---|---|
| Personalized baseline learning | Implemented and tested |
| Robust statistical feature modeling | Implemented and tested |
| Rule-based anomaly detection | Implemented and tested |
| Analysis coordination | Implemented and tested |
| Behavioral feedback dashboard | Implemented and tested |
| Break notification safeguards | Implemented and tested within prototype scope |
| Sleepiness assessment interface | Implemented and tested |
| Optional in-app assessment reminders | Implemented and tested |
| Consent-aware CSV and ZIP export | Implemented and tested |
| Privacy and lifecycle integration | Tested within prototype scope |

## 3. Personalized Baseline

The baseline module uses a 48-hour calibration configuration
and a minimum of 10 eligible observations per feature.

Robust statistical modeling uses the median and median
absolute deviation (MAD). Missing or insufficient
measurements are handled separately from normal observations.

## 4. Anomaly Detection

The detection module compares behavioral measurements
against personalized baseline statistics.

A threshold of 2.5 is used for robust anomaly scoring.

The primary behavioral indicators are:

- Decreased typing speed.
- Increased correction ratio.
- Abnormal scrolling variability.

A combined anomaly requires at least two flagged primary
indicators. Application switching remains experimental
and is excluded from the primary combined decision.

The thresholds are engineering heuristics and require
empirical evaluation before scientific conclusions can be made.

## 5. Feedback and Notifications

The dashboard distinguishes baseline learning, insufficient
data, awaiting evaluation, typical behavior and unusual behavior.

The application includes optional break suggestions,
notification permission handling, cooldown and duplicate
notification safeguards.

Synthetic demonstrations verify feedback behavior without
activating real behavioral collection.

Live automatic notification delivery has not been validated.

## 6. Self-Reported Sleepiness

The assessment module supports locally stored numerical
sleepiness scores from 1 to 9, scheduled assessment slots
and voluntary self-initiated assessments.

Optional reminders are displayed within the application.
Unanswered prompts are preserved as missing responses.

Final KSS wording and the research assessment protocol
require supervisor review before participant deployment.

## 7. Research Data Export

Users can explicitly authorize export of research records
through the Android document picker.

The ZIP archive contains:

- interaction_windows.csv
- fatigue_reports.csv
- README.txt

Export requires consent and excludes internal database row
identifiers. Previously exported copies are not controlled
by subsequent in-app deletion.

## 8. Modular Architecture

| Module | Kotlin files |
|---|---:|
| baseline | 7 |
| detection | 4 |
| analysis | 3 |
| feedback | 10 |
| assessment | 5 |
| export | 6 |
| Total | 35 |

The modules separate statistical modeling, decision logic,
presentation, assessment storage and research export.

## 9. Verification

- Clean debug build: successful.
- JVM unit tests: 457 passed.
- Android instrumented tests: 81 passed.
- Total automated tests: 538 passed.
- Failures: 0.
- Errors: 0.
- Skipped: 0.
- Final manual end-to-end checks: 8 passed.

## 10. Remaining Limitations

LIVE_COLLECTION_READY remains false.

The application is not ready for participant deployment.

Outstanding activities include:

- Controlled live collection validation.
- Correction of known application-switching defects.
- Improvement of sensitive-context filtering.
- Persistent recovery for incomplete privacy operations.
- Additional physical-device testing.
- Resource consumption and long-duration reliability testing.
- Supervisor review of methodology and consent procedures.
- Any required research ethics approval.
- Empirical evaluation of detection thresholds and accuracy.

Previously identified Month 3 limitations remain open
unless explicitly resolved and verified.

## 11. Conclusion

The Month 4 objectives have been achieved at research
prototype level. The application provides a modular,
tested foundation for personalized behavioral analysis,
feedback, sleepiness assessment and voluntary research export.

The implementation does not establish a validated
relationship between smartphone behavior and mental fatigue
and is not a medical diagnostic system.
