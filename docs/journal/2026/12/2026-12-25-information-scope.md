# Why the Workbench stays with Information

Date: 2026-12-25\
Status: design rationale, not a contract\
Related: [Information work and the Idea architecture](../../../notes/information-and-ideas.md), [plan](../../../phase/information-to-idea-plan.md)

## Problem

The new architecture needs a place to approve rules, a way for generative AI to
reach explicit knowledge, and a way to turn AI conclusions into confirmed
knowledge. The Workbench already has review and approval, so each of these was
considered for it.

## Decisions and reasons

| Question | Considered | Result |
| --- | --- | --- |
| Approve rule versions in the Workbench | Its approval history could be reused | Withdrawn. The owner sees the Workbench as handling Information. Rules are managed by the Component that defines them in CML |
| Publish MCP for reasoning input from the Workbench | It is close to applications | Not adopted. A FactScene depends on the user context and is provided by the separate `textus-fact-lens` |
| Make Ideas for Information in the Workbench | It knows when Information is approved, and version 0.1.0 already assembles them under the name Knowledge | Divided on 2026-12-27. CNCF provides the creation and manages the Ideas, so every route to registered Information can use it. The Workbench drives the creation, because the person who approves the meaning works there |
| Register AI conclusions as Facts | It would shorten the cycle | Not adopted. An unconfirmed conclusion could become a premise of a rule. It enters as a Candidate, and a person decides |

## Consequences

- The Workbench is where unconfirmed AI explicit knowledge can become confirmed
  knowledge. The existing Candidate contract covers most of this without a new
  operation.
- Its results reach reasoning only through registered Information. The storage
  route therefore matters more than before: Information that CNCF does not store
  does not become an Idea. Version 0.1.0 already keeps admitted Information in the
  Workbench's own Entity, which CNCF persists.
- The three stages have two ends. People confirm Information in the Workbench, and
  applications and generative AI receive Facts from `textus-fact-lens`.
- A conclusion derived from rules and then approved can come back as a premise.
  Keeping its origin visible is the main new requirement.
- Accepted Phases already meet their own contracts. The differences are recorded
  for the owner instead of rewriting accepted documents.

## Planning disposition

[Phase 8](../../../phase/phase-8.md) and its [checklist](../../../phase/phase-8-checklist.md) own the Workbench implementation and acceptance. The original plan link above remains a navigation entry.
