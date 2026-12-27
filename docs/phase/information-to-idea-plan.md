# Information Route to Ideas

status=planned
execution_started=false
planned_at=2026-12-25
owner=textus-knowledge-workbench
notes=[Information work and the Idea architecture](../notes/information-and-ideas.md)
depends_on=CNCF Phase 114 Stage 3 (planned in [goldenport-cncf PR 8](https://github.com/asami/goldenport-cncf/pull/8)), `textus-fact-lens` Phase 1

## Goal and boundary

Confirm that Information approved in the Workbench can become an Idea, and that
unconfirmed AI explicit knowledge enters as a Candidate with usable grounds. This
connects both ends of the stages Information, Idea and Fact: Information confirmed in the
Workbench, and Facts provided by `textus-fact-lens`.

This is a bounded workstream without a Phase number. It reuses accepted contracts
and does not reopen Phases 1, 1.1, 2 or 3. CNCF creates and manages Information Ideas, and the
Workbench drives the creation. The work adds no Idea, Fact or rule model here, no
MCP operation and no handover of Ideas to SIE. The Commons delivery plan, the EAI Material
consumer plan and the Studio hold keep their scope and priority. No number is
taken, because "Phase 4" is used in existing plans for a separate proposal on
drafting Candidates with AI.

## Items

| ID | Delivery | Waits for | Status |
| --- | --- | --- | --- |
| TKW-IDEA-01 | Agree with CNCF how it makes an Idea from the `Information` Entity that admission creates, and at which points, using CD-WB-01 of the delivery plan instead of a second inventory | CNCF P114-11.h | OPEN |
| TKW-IDEA-05 | Drive the creation of an Information Idea by calling the CNCF function, as proposed at registration and at the approval of the meaning from `SemanticFormationWork`, replace the assembly in `KnowledgeFormation`, use proposals of a meaning from SIE instead of `proposeSemantics`, and rename Knowledge to Idea | TKW-IDEA-01, the CNCF function (P114-11.h specifies it, P114-13.c realizes it), P114-11.i for the rename, SIE Phase 8 for proposals, and agreement with Studio as a consumer | OPEN |
| TKW-IDEA-02 | Specify a reference to a derived Fact as evidence, and the mark that a value came from a derivation | `textus-fact-lens` P1-A | OPEN |
| TKW-IDEA-03 | Specify how immutable Information is revised or withdrawn, and verify that a revision and a withdrawal made through the Workbench raise the CNCF change Event | TKW-IDEA-01, CNCF P114-13 | OPEN |
| TKW-IDEA-04 | Verify the cycle: AI conclusion, Candidate, human approval, Information, Idea | TKW-IDEA-01 to 03, 05 | OPEN |

## Checklist

- [ ] TKW-IDEA-01: CNCF makes an Idea from admitted Information without a second
  Information model. The architecture note agrees with the admission specification.
- [ ] TKW-IDEA-05: Without approval of the current meaning, the Workbench does not ask for
  an Idea based on it. An Idea made at registration, if accepted, is marked as not approved
  in its meaning and contains no candidate for it. A failure to make an Idea does not undo
  the registration of Information. An uncertain result is confirmed by reading and never created twice.
  The Workbench keeps no store of its own for Ideas. Existing results remain readable or
  their handling is decided.
- [ ] TKW-IDEA-02: Evidence that is a derived Fact keeps its versions and origin.
  Missing premises block approval in the same way as missing evidence.
- [ ] TKW-IDEA-03: Each change leads to one Event. The Workbench passes no
  Ideas to SIE itself.
- [ ] TKW-IDEA-04: A conclusion is not usable as a Fact before approval, and its
  origin remains visible afterwards.
- [ ] Existing focused specifications pass, and one independent review covers the
  joined route.

Check an item only from executable or review evidence at the delivered scope. This
plan starts no Session.
