# Phase 7 — EAI-Ingested Material Consumer Acceptance

status=planned
execution_started=false
owner=textus-knowledge-workbench
predecessor=phase-3.md
checklist=phase-7-checklist.md
validation_ownership=phase-owner
full_validation_method=sbt-full-suite

## Purpose and scope

Qualify mail-workbook and mobile-media Materials delivered by [TKL Phase 2](https://github.com/asami/textus-knowledge-lake/blob/main/docs/phase/phase-2.md) through Workbench's existing Material and Candidate operations. TKL owns logical identity/version and originals. EAI owns acquisition and transfer. Workbench consumes the TKL contract and keeps the human approval decision explicit.

Use the public TKL route with the authorized caller and producer-owned provenance. Return cross-component gaps to their owners. Keep the [existing-Material demo](phase-5.md) free of a live-ingest dependency. This Phase does not introduce a Workbench Drive adapter, ingestion-session operations or another Material store.

## Steps

| Step | Mapped task | Delivery |
| --- | --- | --- |
| P7-01 | WB-EAI-01 | Bind the delivered TKL version and actual Material/resource/provenance/version inputs. |
| P7-02 | WB-EAI-02 | Select and open a real ingested mail workbook and mobile Material. Verify access, original and available provenance. |
| P7-03 | WB-EAI-03 | Qualify the existing Candidate and human workflow with the admitted Material, including unavailable and unauthorized outcomes. |

## Acceptance

Preserve the same Material identity and original through Workbench. Qualify focused executable regressions and the connected route independently; reuse accepted evidence at its actual scope. If existing public shapes suffice, use the smallest representative fixture and behavior checks. Record validation and closure in the [checklist](phase-7-checklist.md).
