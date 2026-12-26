# Month 4 System Architecture

## 1. Design Objective

Extend the existing Month 3 architecture with
personalized baseline modeling, anomaly detection
and user feedback.

Existing monitoring, aggregation, privacy controls
and local storage will be preserved.

## 2. Component Diagram

```mermaid
flowchart TD
    A[AccessibilityService] --> B[Feature Extraction]
    B --> C[WindowManager]
    C --> D[DatabaseCoordinator]
    D --> E[Room Database]
    E --> F[AnalysisCoordinator]
    F --> G[BaselineCalculator]
    G --> H[AnomalyDetector]
    H --> I[Feedback Interface]
    H --> J[Break Notification Policy]
```

## 3. Module Responsibilities

### Baseline

- BaselineConfig
- FeatureType
- FeatureStatistics
- BaselineProfile
- BaselineCalculator

### Detection

- DetectionConfig
- AnomalyDetector
- DetectionResult

### Feedback

- FeedbackState
- BreakNotificationPolicy
- Notification integration

### Assessment

- KSS assessment interface
- Assessment controller
- Reminder scheduling

### Export

- CSV exporter
- User-controlled file destination

### Analysis

- AnalysisCoordinator
- Adaptation of stored windows into feature inputs

## 4. Data Management

The existing Room database will remain the primary
source of behavioral measurements.

Baseline statistics will initially be derived from
stored calibration windows without introducing
a new database table.

Only post-calibration observations are evaluated.

Database access must remain coordinated through
the existing DatabaseCoordinator.

## 5. Privacy Integration

Existing consent, monitoring authorization and
privacy lifecycle controls must be preserved.

Data deletion must invalidate derived baseline
and detection results.

Notifications must be suppressed when monitoring
is disabled or privacy authorization is invalid.

## 6. Testing Strategy

Baseline and detection algorithms will be implemented
as independent Kotlin components where possible.

Tests will cover:

- Valid baseline construction
- Insufficient observations
- Missing feature values
- Zero variability
- Directional anomaly thresholds
- Combined detection rules
- Notification conditions and cooldown

Synthetic data will be kept separate from actual
research records.

## 7. Development Safeguard

LIVE_COLLECTION_READY remains false until the
previously documented readiness prerequisites
are satisfied.
