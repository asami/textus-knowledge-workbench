# Information Route to Ideas

status=planned
execution_started=false
planned_at=2026-12-25
owner=textus-knowledge-workbench
notes=[Information work and the Idea architecture](../notes/information-and-ideas.md)
depends_on=CNCF Phase 114 Stage 3 (planned in [goldenport-cncf PR 8](https://github.com/asami/goldenport-cncf/pull/8)), `textus-fact-lens` Phase 1

## Goal and boundary

Confirm that Information approved in the Workbench can become an Idea, and that
unconfirmed AI explicit knowledge enters as a Candidate with usable grounds.

This is a bounded workstream without a Phase number. It reuses accepted contracts
and does not reopen Phases 1, 1.1, 2 or 3. It adds no Idea, Fact or rule model, no
MCP operation and no call to SIE. The Commons delivery plan, the EAI Material
consumer plan and the Studio hold keep their scope and priority. No number is
taken, because "Phase 4" is used in existing plans for a separate proposal on
drafting Candidates with AI.

## Items

| ID | Delivery | Waits for | Status |
| --- | --- | --- | --- |
| TKW-IDEA-01 | Decide with the owner how admission moves to Information stored by CNCF, using CD-WB-01 of the delivery plan instead of a second inventory | Owner decision | OPEN |
| TKW-IDEA-02 | Specify a reference to a derived Fact as evidence, and the mark that a value came from a derivation | `textus-fact-lens` P1-A | OPEN |
| TKW-IDEA-03 | Verify that a revision and a withdrawal made through the Workbench raise the CNCF change Event | TKW-IDEA-01, CNCF P114-13 | OPEN |
| TKW-IDEA-04 | Verify the cycle: AI conclusion, Candidate, human approval, Information, Idea | TKW-IDEA-01 to 03 | OPEN |

## Checklist

- [ ] TKW-IDEA-01: The accepted route stores Information in CNCF, and the affected
  specification and architecture note are updated with the owner's approval.
- [ ] TKW-IDEA-02: Evidence that is a derived Fact keeps its versions and origin.
  Missing premises block approval in the same way as missing evidence.
- [ ] TKW-IDEA-03: Each change leads to one Event. The Workbench sends nothing to
  SIE itself.
- [ ] TKW-IDEA-04: A conclusion is not usable as a Fact before approval, and its
  origin remains visible afterwards.
- [ ] Existing focused specifications pass, and one independent review covers the
  joined route.

Check an item only from executable or review evidence at the delivered scope. This
plan starts no Session.
