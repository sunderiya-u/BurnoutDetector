# Personalized Baseline Methodology

## 1. Objective

The personalized baseline represents an individual's
typical smartphone interaction patterns. It provides
a reference for detecting subsequent behavioral
deviations.

## 2. Calibration Period

The proposed calibration period is 48 hours, beginning
at the start of the first eligible observation window.

Only complete five-minute windows within the
calibration period are used.

Calibration and evaluation observations are kept
separate. The baseline is fixed after calibration.

## 3. Behavioral Features

- Typing speed
- Deletion-based correction ratio
- Scroll variability
- Application switching frequency (experimental)

## 4. Statistical Method

Each feature baseline contains:

- Number of valid observations
- Median
- Median absolute deviation (MAD)

A minimum of 10 valid observations per feature
is required.

## 5. Missing Data

Missing and non-finite feature values are excluded.
Missing values are never replaced with zero.

Features with insufficient observations or zero MAD
are unavailable for standardized anomaly scoring.

## 6. Limitations

The baseline represents typical observed behavior,
not a verified fatigue-free state.

Time-of-day effects, feature availability, and
calibration duration require further investigation.

All proposed configuration values are provisional
and subject to supervisor review and empirical
evaluation.
