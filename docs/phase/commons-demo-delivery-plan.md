# Workbench: Shared Candidate and Information Lifecycle

status=planned
execution_started=false
updated_at=2026-11-15
availability_date=2026-12-11

## Purpose and responsibility

Workbench owns Candidate and Information lifecycle: work registration, editing, evidence, human review/approval, revision history and reconciliation. CNCF provides physical persistence. Commons supplies application-specific extracted/grouped content; Studio/Curator direct-edit inputs use the same lifecycle.

The [responsibility/formation specification](../../../../Project2026/nict-knowledgehub-commons/docs/spec/knowledge-responsibilities-and-formation-routes.md) governs the shared boundaries.
The [Commons tracking register](../../../../Project2026/nict-knowledgehub-commons/docs/strategy/related-project-tracking.md) coordinates dependencies with Phase 1 RB-01..05 and D1-P01..07.
This is a bounded owner workstream. Existing numbered Phase states, accepted checklists and unrelated work remain unchanged.

## Existing contract and implementation boundary

Retain accepted Workbench Phase results and existing Candidate/evidence/review/admission contracts. Current admission/read calls include existing Hub technical APIs; lifecycle ownership does not imply an already-performed API migration. The separate EAI consumer plan covers attachment/mobile acceptance and is not closed by this work.

Start from the [native contract or delivery ledger](eai-material-consumer-plan.md). Additional Studio development/new integration remains on hold.
Studio and Heritage Curator direct editing is a lifecycle comparison, not a new application implementation dependency.

## Pre-release work

Table 1 maps deliverables to prerequisites and observable acceptance. Dates are coordination targets, not execution evidence.
CD-COM-01 accepts the combined binding inventory before effects; each owner's first item can be prepared in parallel.

| Task | Target | Dependencies | Deliverable | Acceptance |
| --- | --- | --- | --- | --- |
| CD-WB-01 | 2026-11-20 | Existing producer contracts; no CD prerequisite | Map actual Candidate/source/evidence/edit/decision/admission/read types and their CNCF/Hub persistence bindings. | Identify lifecycle enforcement and exact current human approval targets; bind multi-Material occurrences and unknown evidence to compatible types. Required public/schema changes receive Workbench-owned contracts before implementation. |
| CD-WB-02 | 2026-11-28 | CD-COM-01; CD-TKL-02 | Implement only missing common work operations for application-generated Candidates and operator correction. | Application-supplied typed inputs retain Material/resource/version/occurrence correspondence and reopen under the same IDs/revisions. Synthetic direct-edit input uses the same work path; no Gmail connector, application-specific extraction branch or second Material store is introduced. |
| CD-WB-03 | 2026-11-30 | CD-WB-02; CD-CNCF-02 | Bind human review, publication selection and adopted write-route stop/budgets/recovery. | AI and ingestion cannot approve. Decisions name the current target; later edits invalidate stale decisions under existing rules. Persist stopped/consumed/unknown work and reconcile it through owner lookup. Formal Information uses the bound admission route; reviewed projections are labeled separately. |
| CD-WB-04 | 2026-12-08 | CD-WB-03; CD-COM-02; CD-HUB-02 | Qualify Commons-produced work through actual operator editing/review and durable reopen. | Generated and synthetic direct-edit inputs share lifecycle semantics without new Studio/Curator UI. Source originals stay unchanged; approved/proposed revisions and admission/selection outcomes remain distinct after restart and lost responses. |

## Owner status ledger

Current status: OPEN. Execution has not started. All acceptance evidence: pending.
The following checkboxes are the authoritative task state for this workstream; the Commons register is a dated coordination snapshot.

- [ ] CD-WB-01
- [ ] CD-WB-02
- [ ] CD-WB-03
- [ ] CD-WB-04

Check an item only after its actual behavior, applicable executable checks, producer/consumer compatibility and independent review pass at the delivered scope.
Record the selected artifact/configuration boundary, validation result and evidence reference beside that item. Reuse valid owner evidence; retain native release gates.
Keep real originals, accounts, addresses, membership, source IDs, credentials, private properties and live logs outside Git. Tracked tests/examples use synthetic data.
Only sanitized summaries and non-sensitive evidence references belong in these documents. Private evidence references are logical locators, not secret URLs or actual source IDs.

## Joined-route acceptance and release boundary

The selected input is the operator's Gmail mail with designated NICT participants in From/To/Cc,
2026-01-01 inclusive to 2027-01-01 exclusive, under private configured timezone and finite budgets.
Credentials are store references in Git-excluded properties. The earlier ten-header inspection is a sample, not a batch limit or Material-ingestion result.
EAI uses TKL registration; Commons extracts/matches/groups knowledge from saved Material and presents Candidates through the common foundation/Workbench.
Human review is on the private operator route. The team Web is read-only and contains only reviewed authorized reference projections.
Originals and operator capabilities do not reach the browser. Native authentication and community Authority are checked at their bound operations.
Formal Information admission, publication selection and BoK adoption are separate; unconnected projections are labeled truthfully.

Targets are working integration by December 4, actual content/access/recovery verification by December 8,
and Commons Phase 1 completion by December 10 for team use on December 11. This plan starts no runtime, ingestion or native Session.
Report missing prerequisites to the owner and the Commons register with their impact; do not substitute a direct Commons-to-Gmail connector.

## After December 11

Select necessary typed Term/claim/relation extensions and full later S1 controls from actual use. Participant update screens, multi-person approval policies and new Studio integration require separate adoption. Additional Studio development remains on hold.

The [later S1 backlog](../../../../Project2026/nict-knowledgehub-commons/docs/notes/s1-update-integration-backlog.md) retains unadopted update contracts.
Planning and partial integration do not close that backlog or entire related Phases.
