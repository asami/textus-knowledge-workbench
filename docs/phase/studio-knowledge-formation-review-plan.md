# Workbench contribution to Information Idea creation for Studio

## Commons release boundary — 2026-11-15

The December 11 milestone is a team-restricted read-only Web application over knowledge extracted and reviewed privately from eligible 2026 mail.
The [owner delivery plan](commons-demo-delivery-plan.md) defines the selected pre-release work and later extensions.
Participant update/approval screens, the complete S1 update pipeline and new integration of both knowledge sources are outside the initial release.
Use private properties and storage for real configuration, originals, personal information and secrets.
Existing numbered Phase/checklist states and independent work remain unchanged. Additional Studio development/new integration remains on hold; Commons can consume shared contracts without requiring it.

status=planned
planned_at=2026-10-29
consumer=nict-editing-studio Phase 4
semantic_producer=goldenport-cncf (creation and management of Information Ideas; Phase 114 Stage 3)
meaning_proposals=textus-semantic-integration-engine Phase 8
revised_at=2026-12-27

What this plan called Knowledge is an Information Idea. CNCF provides its creation and
manages it. Workbench holds the human work and drives the creation. The task IDs and their
OPEN state are unchanged. The present code still forms the result inside Workbench, and is
changed only after CNCF provides the creation function.

This is a bounded shared-work/review contribution to the
[Studio workflow](https://github.com/KnowledgeHubProject/nict-editing-studio/blob/codex/ess3-server-editing/docs/spec/information-to-knowledge-workflow.md),
not a redefinition or reopening of accepted Workbench Phases 1/1.1/2/3.
It does not allocate the proposed Workbench Phase 4 AI Candidate-drafting work
or make that proposal a prerequisite for Studio's connected route.

| ID | Delivery | Studio mapping | Status |
| --- | --- | --- | --- |
| TKW-KF01 | Inventory existing work/decision APIs; bind the semantic target and decision/result relationship with the CNCF creation function, reusing native state where meaningful. | ESS4-01 | OPEN |
| TKW-KF02 | Provide common saved work, correction, review and explicit approval actions consumed by Studio; take proposals of a meaning from SIE, and delegate the creation of the Information Idea to CNCF. | ESS4-02 | OPEN |
| TKW-KF03 | Verify persisted work/decisions and source/result trace in the composed saved-data route; publish the bounded consumer handoff. | ESS4-03 | OPEN |

- [ ] Common review is owned here; neither Studio nor CNCF creates a parallel
  general-purpose review state machine.
- [ ] Already admitted Information is the input. Its prior approval does not
  authorize formation for a new semantic target; correction requires new approval.
- [ ] Information Ideas are created and managed by CNCF; Workbench keeps no canonical
  store of its own for them. SIE proposes candidates for a meaning, and Workbench keeps
  the person's decision.
- [ ] Existing TKL original navigation and accepted source correspondence are reused.
- [ ] Restart and uncertain result handling preserve the current work/decision
  references using native infrastructure, without copied-state/hash/TTL machinery.
- [ ] Focused tests and the integrated review qualify this contribution; owning
  release checks and remaining limitations are recorded at their actual scope.

Entry records the exact owned paths/API extension, if needed. Do not silently
reinterpret existing Candidate admission operations to mean the creation of an Idea.
Build this contribution alongside the connected route, not as a general work
management framework. The CNCF plan and the [Studio checklist](https://github.com/KnowledgeHubProject/nict-editing-studio/blob/codex/ess3-server-editing/docs/phase/phase-4-checklist.md)
own their separate acceptance.
