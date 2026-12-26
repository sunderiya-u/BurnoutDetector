# Month 4 — Research Data Export

## Objective

Implement a voluntary, privacy-conscious mechanism
for exporting research records for subsequent analysis.

## Architecture

The export module consists of:

- ResearchExportSnapshot: research data snapshot.
- CsvExporter: structured CSV serialization.
- ResearchExportReader: consent-aware database access.
- ResearchZipExporter: ZIP archive generation.
- ResearchExportWriter: authorized document writing.
- ResearchExportCard: user-facing export controls.

## Export format

The ZIP archive contains:

- interaction_windows.csv
- fatigue_reports.csv
- README.txt

Missing measurements remain empty rather than being
replaced with artificial values.

Data is exported chronologically using UTC timestamps,
timezone offsets and locale-independent numeric formatting.

## Privacy safeguards

- Export requires valid research consent.
- Export requires explicit user confirmation.
- Users select the destination through the Android file picker.
- No automatic uploads or broad storage permissions are required.
- Database row identifiers are excluded.
- Typed content and application identifiers are not exported.
- Invalidated privacy authorization prevents further export.
- Incomplete document cleanup is performed on a best-effort basis.
- In-app data deletion does not remove previously exported copies.

## Testing results

| Test category | Passed | Failed |
|---|---:|---:|
| Full unit test suite | 457 | 0 |
| New CSV and ZIP unit tests (included above) | 15 | 0 |
| Focused export instrumented tests | 7 | 0 |
| Manual export tests | 5 | 0 |

## Limitations

Live behavioral collection remains disabled.

Instrumented tests use synthetic database records.
The manual export tests verify the document creation
workflow and archive contents.

External document providers may behave differently.
Complete removal of incomplete external files cannot
be guaranteed.

These results demonstrate prototype functionality and
do not establish clinical validity or participant
deployment readiness.

## Conclusion

The research prototype supports voluntary export of
aggregated behavioral measurements and self-reported
sleepiness assessments for subsequent research analysis.
