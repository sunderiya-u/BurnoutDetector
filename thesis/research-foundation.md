# Research Foundation

**Project:** Burnout Detector: Passive Mobile-Based Mental Fatigue Detection Using Typing and Interaction Patterns\
**Last updated:** November 30, 2026 (end of Month 3, implementation revision 794c61f)

This document summarizes the current research direction. The [problem statement](month-1/problem-statement.md), [research questions](month-1/research-questions.md) and [literature review](month-1/literature-review.md) remain the authoritative sources for the research design, and the [Month 3 reports](month-3/completion-summary.md) for the implementation. Throughout, **Implemented** refers to functionality present at revision 794c61f, and **Proposed** refers to methodology that has not yet been implemented or carried out.

## 1. Research Problem and Motivation

Mental fatigue arises after prolonged, demanding cognitive activity and can affect attention, performance, and behavior. Boksem and Tops (2008) describe it as the point at which the perceived costs of continuing a task outweigh its expected rewards. Burnout, which the World Health Organization (2019) describes as an occupational phenomenon resulting from chronic workplace stress, is a longer-term problem to which repeated fatigue without recovery may contribute. **This thesis does not detect or diagnose burnout.** It focuses on short-term mental fatigue; the name of the application reflects its motivation, not its measurement target.

Established assessment methods require active participation: questionnaires interrupt the user, objective tests such as the Psychomotor Vigilance Task take several minutes (Fang et al., 2026), and physiological measurements need additional equipment. Effortful self-tracking is also commonly abandoned over time (Epstein et al., 2016). A passive approach that observes how a person uses a smartphone could avoid these burdens, but it raises two questions: whether the necessary signals can be measured reliably on ordinary Android devices, and whether this can be done without collecting private content such as typed text.

Previous studies of smartphone typing and touch interaction relied on custom keyboards (Ross et al., 2021), Apple's SensorKit framework (Fang et al., 2026), or laboratory settings (Ciman & Wac, 2018). It therefore remains unclear whether comparable features can be obtained through Android AccessibilityService alone, how consistent they are across devices and keyboards, and whether personalized deviations in them correspond to self-reported fatigue in everyday use.

## 2. Research Objectives

| # | Objective (from the research questions document) | Status at the end of Month 3 |
|---|---|---|
| 1 | Review the literature on mental fatigue, keystroke dynamics, and mobile interaction analysis | Completed in Month 1; revised in Month 3 |
| 2 | Investigate the technical feasibility of collecting interaction metadata through Android AccessibilityService | In progress: event observation on one device (Month 2); processing pipeline implemented, live collection disabled |
| 3 | Compare feature availability across at least two device manufacturers and keyboard applications | Comparison pending. Initial event observation covered one device and one keyboard application (Samsung Galaxy S21 Ultra with Samsung Keyboard; [Month 2 testing report](month-2/testing-report.md), Section 8); no second manufacturer or keyboard has been tested |
| 4 | Design and implement a privacy-conscious Android application using Kotlin and Room | Implemented at prototype level |
| 5 | Extract measurable interaction features using five-minute time windows | Implemented and tested with synthetic inputs |
| 6 | Develop a personalized baseline and rule-based anomaly detection approach | Proposed (Month 4) |
| 7 | Evaluate the system through device testing and a participant study using within-person statistical methods | Proposed |

## 3. Research Questions and Hypotheses

**RQ1:** To what extent can Android AccessibilityService provide measurable interaction metadata for behavioral analysis without recording the content of typed text, and how consistent is this metadata across device manufacturers and keyboard applications?

**RQ2:** Which smartphone interaction features, such as typing-related activity, correction behavior, scrolling variability, and application switching frequency, show associations with self-reported mental fatigue?

**RQ3:** Can a lightweight, personalized, rule-based anomaly detection approach identify behavioral deviations associated with elevated self-reported mental fatigue?

RQ1 is a descriptive feasibility question answered through implementation and device testing. RQ2 and RQ3 are addressed by the following hypotheses, which are tested within individuals relative to each participant's personalized baseline:

| ID | Hypothesis | Null hypothesis | Direction |
|---|---|---|---|
| H1a / H0a | Typing speed is lower than an individual's baseline during periods of elevated self-reported mental fatigue. | Typing speed does not differ from baseline during periods of elevated self-reported mental fatigue. | Directional |
| H1b / H0b | The deletion-based correction ratio is higher than an individual's baseline during periods of elevated self-reported mental fatigue. | The deletion-based correction ratio does not differ from baseline during periods of elevated self-reported mental fatigue. | Directional (weaker evidence) |
| H1c / H0c | Scroll variability differs from an individual's baseline during periods of elevated self-reported mental fatigue. | Scroll variability does not differ from baseline during periods of elevated self-reported mental fatigue. | Non-directional |
| H1d / H0d | Application switching frequency differs from an individual's baseline during periods of elevated self-reported mental fatigue. | Application switching frequency does not differ from baseline during periods of elevated self-reported mental fatigue. | Non-directional |
| H2 / H0-2 | The rule-based anomaly detector identifies assessment periods associated with elevated self-reported fatigue with higher precision and recall than a random baseline that flags the same proportion of eligible assessment periods. | The detector performs no better than the random baseline. | Directional |

The hypotheses and null hypotheses are quoted from the [research questions](month-1/research-questions.md), which also give the rationale for each direction.

## 4. Behavioral Feature Definitions

All features are computed from numeric accessibility metadata only; event text is never read. Text changes are classified by their net character change (added − removed): +1 is a typed character, −1 a deletion, 0 is ignored, other values are replacements, and negative counts are invalid.

| Feature (hypothesis) | Implemented definition | Known limitation |
|---|---|---|
| Typing speed (H1a) | Typed characters × 60,000 ÷ active typing time in milliseconds (characters per minute); active time sums intervals of at most 2 s between consecutive typed characters or deletions | Deletion intervals can lower the estimate and short bursts can inflate it; the definition is to be finalized before data collection |
| Correction ratio (H1b) | Deletions ÷ (typed characters + deletions); replacements such as autocorrect are excluded | Deletions are a proxy for errors, not verified corrections |
| Scroll variability (H1c) | Population standard deviation of gesture durations; events at most 300 ms apart form one gesture; at least two gestures required | Gestures are estimated from event timing, not touch trajectories; scroll distance is exploratory only |
| Application switching (H1d) | Switches confirmed after a dwell time of at least 1 s; package identifiers are processed in memory only and never persisted | Switches through launcher and system interfaces may be missed in the current implementation |

Features are aggregated into fixed, clock-aligned five-minute windows. If fewer than 20 characters are typed in a window, all typing fields are stored as null. Full definitions are given in the [feature extraction report](month-3/feature-extraction.md).

## 5. Self-Reported Fatigue: Karolinska Sleepiness Scale

**Proposed.** Participants will rate their current state on the Karolinska Sleepiness Scale (KSS; 1 = extremely alert, 9 = very sleepy, fighting sleep), introduced by Åkerstedt and Gillberg (1990). The KSS is a single-item measure of **subjective sleepiness**. It is used as a proxy for the reduced alertness associated with short-term mental fatigue; it is not a direct measure of mental fatigue, and it is not a measure of burnout.

- **Elevated fatigue:** a KSS rating of 7 or higher; a participant-relative threshold (above the participant's median) will be reported as a sensitivity analysis. Both rules are fixed before data analysis.
- **Prompts:** in-app prompts approximately three to five times per day.
- **Linking:** each answered rating is linked to the five-minute windows whose end times fall within the 30 minutes before the response, that is, in the interval (response time − 30 min, response time]. Because the lower boundary is excluded, each rating is linked to at most six clock-aligned five-minute windows.

**Implemented:** the `fatigue_reports` table and repository operations for storing prompts and responses. **Not implemented:** the rating interface and prompt scheduling (Month 4).

## 6. Personalized Baseline Methodology

**Proposed (Month 4).** Each participant's baseline will consist of per-feature statistics (for example, the median and spread) computed from an initial observation period. Windows from the baseline period will not be used to evaluate the detector. Because smartphone typing speed varies with time awake (Fang et al., 2026), the timestamp of each window is retained so that time of day can be considered when behavior is compared with the baseline. Complete windows are used in the primary analysis; incomplete windows may be examined in a sensitivity analysis. The baseline period length and the exact statistics have not yet been fixed.

## 7. Planned Evaluation Methodology

**Proposed.**

- **Participants:** a small exploratory study of five to ten participants over approximately seven days, subject to consent and the necessary institutional approvals. Results will not support conclusions about the general population.
- **RQ1:** device testing on at least two manufacturers and several keyboard applications, describing which features are available and how consistently.
- **Repeated observations:** windows and assessment periods from the same participant are repeated observations, not independent participants. The analysis must account for this dependence; the number of independent units is the number of participants.
- **H1a–H1d:** within-person methods such as linear mixed-effects models or repeated-measures correlation; the exact method has not yet been chosen (Section 10).
- **H2:** assessment-level precision, recall, and confusion matrix, compared with a random baseline that flags the same proportion of eligible assessment periods. An assessment period is the 30-minute period linked to one answered KSS prompt; it is eligible when it contains at least one complete window and lies after the baseline period. The rule combining window-level flags into one prediction will be fixed before evaluation.
- **Thresholds:** defined heuristically before evaluation, or refined on separate calibration data (for example, leave-one-participant-out validation). The same observations are never used both to optimize thresholds and to evaluate detection performance.

## 8. Privacy and Ethical Considerations

**Implemented safeguards (revision 794c61f):**

- `LIVE_COLLECTION_READY = false`: live behavioral collection is disabled.
- Explicit consent before monitoring; monitoring is paused by default after every process restart.
- Event text is never read; no raw typed text or screenshots are intentionally collected or persisted; package identifiers are processed in memory only.
- Only numeric five-minute summaries are stored locally; the INTERNET permission is not declared, and Android backup is disabled.
- Pause, consent withdrawal, and data deletion controls, with invalidation of pending writes.
- Best-effort exclusion of password-flagged events and 19 sensitive or system packages; filtering is not exhaustive.

**Requirements before external participants are recruited (Proposed):**

- Confirmation of the GDPR legal basis (Article 6 and, where applicable, Article 9) with the thesis supervisor and the university's data protection officer.
- Pseudonymous participant codes in exported data, with the code list kept separately from the research data. The privacy design proposes destroying the code list after the study period; the retention period and destruction procedure for the code list and study data are proposed decisions that require supervisor and institutional agreement.
- A participant information sheet and consent form, including the best-effort limits of sensitive-context filtering.
- Any required university ethics approval.
- Distribution as an APK to approved participants, with instructions for enabling the accessibility service.

Further details are given in the [privacy design](month-2/privacy-design.md).

## 9. Current Research and Implementation Limitations

- Live behavioral collection is disabled; feature extraction has been tested only with synthetic inputs.
- Event observation has been performed on one device (Samsung Galaxy S21 Ultra, Android 15) with one keyboard application (Samsung Keyboard, the device default).
- Application switches through launcher and system interfaces may be missed; login-context exclusions are not implemented, and two password-manager package identifiers are outdated.
- Monitoring stops whenever the screen is off or locked, so complete windows may be infrequent; their availability has not been measured.
- The KSS measures sleepiness, which overlaps with but is not identical to mental fatigue; self-reports may be noisy or incomplete.
- The planned sample is small, and results will be exploratory.
- No association between the behavioral features and mental fatigue has been established.

The implementation prerequisites for participant data collection are listed in the [implementation report](month-3/implementation-report.md), Section 17.1.

## 10. Methodological Decisions Requiring Supervisor Agreement

The following decisions are open in the current documentation. No decision has yet been recorded for any of them.

1. The window eligibility rule for the primary analysis: complete windows only, or a minimum monitored duration.
2. The final typing-speed definition, in particular whether intervals ending in a deletion count as active typing time.
3. Whether scroll distance is excluded from the analysis or its handling of zero values is corrected.
4. Whether H1d can be evaluated before the application-switching defect is corrected.
5. The length of the baseline observation period and the baseline statistics.
6. The anomaly thresholds and the rule that combines window-level flags into an assessment-level prediction.
7. The KSS prompt schedule within the proposed three to five prompts per day.
8. The GDPR legal basis, consent materials, participant-code retention and destruction policy, and any required ethics approval.
9. The second device and keyboard configuration for the RQ1 consistency comparison.
10. The minimum number of valid observations required to calculate a participant's baseline.
11. The handling of insufficient baseline data and of baseline features with zero spread.
12. The handling of missing feature values and unanswered KSS prompts.
13. The handling of overlapping assessment periods, when two answered prompts are less than 30 minutes apart.
14. The exact repeated-measures statistical method for H1a–H1d.
15. How time-of-day effects are considered when behavior is compared with the baseline.

## Related Documents

- Research design (authoritative): [problem statement](month-1/problem-statement.md), [research questions](month-1/research-questions.md), [literature review](month-1/literature-review.md)
- Design: [system design](month-2/system-design.md), [database design](month-2/database-design.md), [privacy design](month-2/privacy-design.md), [Month 2 testing report](month-2/testing-report.md) (event observation)
- Implementation (Month 3): [feature extraction](month-3/feature-extraction.md), [implementation report](month-3/implementation-report.md), [testing report](month-3/testing-report.md), [completion summary](month-3/completion-summary.md)

## References

Åkerstedt, T., & Gillberg, M. (1990). Subjective and objective sleepiness in the active individual. *International Journal of Neuroscience, 52*(1–2), 29–37. https://doi.org/10.3109/00207459008994241

Boksem, M. A. S., & Tops, M. (2008). Mental fatigue: Costs and benefits. *Brain Research Reviews, 59*(1), 125–139. https://doi.org/10.1016/j.brainresrev.2008.07.001

Ciman, M., & Wac, K. (2018). Individuals' stress assessment using human-smartphone interaction analysis. *IEEE Transactions on Affective Computing, 9*(1), 51–65. https://doi.org/10.1109/TAFFC.2016.2592504

Epstein, D. A., Caraway, M., Johnston, C., Ping, A., Fogarty, J., & Munson, S. A. (2016). Beyond abandonment to next steps: Understanding and designing for life after personal informatics tool use. In *Proceedings of the 2016 CHI Conference on Human Factors in Computing Systems* (pp. 1109–1113). ACM. https://doi.org/10.1145/2858036.2858045

Fang, Y., Yang, P., Frank, E., Goldstein, C., Wright, A. G. C., Bohnert, A. S. B., Kheterpal, V., Sen, S., & Wu, Z. (2026). Patterns of smartphone typing performance by time awake: Implications for unobtrusive ambulatory mental fatigue assessment. *PLOS Digital Health, 5*(3), e0001281. https://doi.org/10.1371/journal.pdig.0001281

Ross, M. K., Demos, A. P., Zulueta, J., Piscitello, A., Langenecker, S. A., McInnis, M., Ajilore, O., Nelson, P. C., Ryan, K. A., & Leow, A. (2021). Naturalistic smartphone keyboard typing reflects processing speed and executive function. *Brain and Behavior, 11*(11), e2363. https://doi.org/10.1002/brb3.2363

World Health Organization. (2019, May 28). *Burn-out an "occupational phenomenon": International Classification of Diseases*. https://www.who.int/news-room/detail/28-05-2019-burn-out-an-occupational-phenomenon-international-classification-of-diseases

The complete reference list is given in the [literature review](month-1/literature-review.md).
