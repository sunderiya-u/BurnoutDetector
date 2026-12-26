# Month 4 — Final Testing Report

## 1. Test Environment

- Platform: Android research application written in Kotlin.
- Development environment: Android Studio on Windows.
- Test device: Medium_Phone_API_37.0 emulator.
- Regression revision: 41558d1.
- Test date: December 26, 2026.

## 2. Regression Commands

    ./gradlew.bat clean assembleDebug testDebugUnitTest
    ./gradlew.bat connectedDebugAndroidTest

Both commands completed successfully.

## 3. Automated Test Results

| Category | Month 3 | Month 4 |
|---|---:|---:|
| Unit tests passed | 354 | 457 |
| Instrumented tests passed | 62 | 81 |
| Total automated tests passed | 416 | 538 |
| Failures | 0 | 0 |
| Skipped | 0 | 0 |

Month 4 added 103 unit tests and 19 instrumented tests.

## 4. Test Coverage

The regression suite covers:

- Behavioral feature extraction and aggregation.
- Window validation and database persistence.
- Monitoring authorization and privacy lifecycle.
- Personalized baseline calculation.
- Feature-level and combined anomaly detection.
- Feedback state resolution.
- Break notification policy and dispatch safeguards.
- Assessment scheduling and persistence.
- CSV serialization and ZIP creation.
- Consent-aware research export authorization.

Test counts do not represent a measured code coverage percentage.

## 5. Final Manual End-to-End Testing

| ID | Test | Result |
|---|---|---|
| M01 | Research consent | PASS |
| M02 | Monitoring safety configuration | PASS |
| M03 | Five synthetic feedback scenarios | PASS |
| M04 | Notification safeguards | PASS |
| M05 | Assessment storage and persistence | PASS |
| M06 | Research export and archive contents | PASS |
| M07 | Consent withdrawal and retained records | PASS |
| M08 | Local data deletion | PASS |

Results are based on developer-reported manual verification.

## 6. Source-Level Privacy Audit

| Verification | Result |
|---|---|
| Internet permission not declared | PASS |
| Broad storage permissions not declared | PASS |
| Notification permission declared | PASS |
| Android backup disabled | PASS |
| Live behavioral collection disabled | PASS |
| Database entity fields inspected | PASS |

The audit is limited to the inspected source configuration
and schema. The final distributed build requires a separate
merged manifest and privacy review.

## 7. Test Artifacts

Unit test source:

    android-app/app/src/test/

Instrumented test source:

    android-app/app/src/androidTest/

Generated unit test reports:

    android-app/app/build/reports/tests/testDebugUnitTest/

Generated Android test reports:

    android-app/app/build/reports/androidTests/connected/

Generated reports may be replaced during subsequent builds.

## 8. Testing Limitations

The automated and manual tests verify software functionality
under controlled conditions.

They do not establish clinical validity, real-world detection
accuracy, complete privacy protection or readiness for
participant deployment.

Live collection and automatic notification delivery remain
unvalidated.

## 9. Conclusion

The Month 4 clean build and full regression suite completed
successfully with 538 automated tests passing and no failures.

All eight final manual end-to-end checks passed.
