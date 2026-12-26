# Anomaly Detection and Feedback Design

## 1. Objective

Identify unusual smartphone interaction patterns
relative to an individual's personalized baseline.

The detector identifies behavioral deviations.
It does not diagnose burnout or mental fatigue.

## 2. Anomaly Scoring

The standardized deviation score is:

z = (observed value - baseline median)
    / (1.4826 * baseline MAD)

The initial anomaly threshold is 2.5.

Feature-specific rules:

- Typing speed: z <= -2.5
- Correction ratio: z >= 2.5
- Scroll variability: absolute z >= 2.5
- App switching: absolute z >= 2.5 (experimental)

App switching is excluded from the primary combined
decision until its known implementation defect
is resolved and tested.

## 3. Combined Detection

Only complete, post-calibration windows are eligible.

At least two primary features must be scorable.

A combined anomaly is detected when at least two
primary features meet their respective thresholds.

Missing values, insufficient baseline observations,
zero MAD, and non-finite scores are not considered
normal measurements.

## 4. Feedback States

- Monitoring disabled or paused
- Baseline learning
- Insufficient data
- Combined anomaly not detected
- Unusual behavior detected

## 5. Break Notifications

A notification may be issued after two consecutive
anomalous five-minute windows.

The windows must be adjacent without a time gap.

A notification cooldown of 60 minutes is applied
to prevent excessive notifications.

Notifications are optional and require user consent
and applicable Android notification permissions.

Notifications must be suppressed during monitoring
pause, consent withdrawal, or data deletion.

## 6. Privacy

Notifications contain no typed content, application
identifiers, or sensitive behavioral measurements.

All detection processing remains on the device.

## 7. Research Limitations

Thresholds and notification rules are provisional
and require supervisor review and empirical evaluation.

Live participant monitoring remains disabled until
the documented readiness prerequisites are satisfied.

Synthetic observations will be used to test the
algorithm before controlled live validation.
