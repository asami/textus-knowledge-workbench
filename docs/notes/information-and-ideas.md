# Information Work and the Idea Architecture

Status: working note, not a contract\
Date: 2026-12-25\
Plan: [Information route to Ideas](../phase/information-to-idea-plan.md)\
Rationale: [Why the Workbench stays with Information](../journal/2026/12/2026-12-25-information-scope.md)

Textus is adding two stages above its sources. Ideas join Information, BoK terms
and Entities. Facts are made from the joined Ideas as input for rules and
generative AI. This note states what the Workbench does at the entrance to these
stages. Statements marked *proposal* or *open* are not decided.

## Position

```text
Material (Lake) -> Candidate (Workbench) -> human approval -> Information (stored by CNCF)
                        ^                                            |
                        |                                   CNCF makes the Idea
        unconfirmed AI explicit knowledge                            v
                        |                                    IdeaSpace (SIE)
                        |                                            v
                 generative AI  <------- FactScene ------- textus-fact-lens
```

Decided:

- The Workbench handles operations on Information: Candidates, review, approval
  and the Information lifecycle. Editing or approving rules, BoK terms and
  Entities is not part of it.
- Lake manages Material, and the Workbench manages Candidates. Neither is an
  Idea. Only registered Information becomes one.
- CNCF stores Information and makes its Ideas. The Workbench does not make Ideas
  and does not call SIE.
- A conclusion of generative AI is unconfirmed AI explicit knowledge, not a
  Fact.

Proposal: an application registers such a conclusion as a proposal through the
existing `registerProposal`. A person reviews it like any other Candidate. After
approval and registration it becomes Information, and returns as data through the
IdeaSpace. The Workbench publishes no MCP operation for this.

## What the present contract already gives

| Need | Present contract |
| --- | --- |
| Accept a proposal from AI without treating it as approved | `registerProposal` creates a Candidate; registration is never a human decision |
| Keep the original | `originalProposal` retains the first JSON |
| Point to grounds | `evidenceRefs` with free `id` and `kind`, optional revision, snapshot and retrieval state |
| Stop approval without grounds | Review needs every evidence reference to be available, with a revision or snapshot |

## What may be missing

1. **Grounds that are Facts.** A reference to a derived Fact needs the FactScene
   or FactSpace version, and the premises and rule versions behind it. The present
   reference can carry an identifier and a revision. Whether that is enough is
   open.
2. **A circular premise.** A value approved because a rule derived it can return
   as data and support the same rule. The record should show that the value came
   from a derivation, so that the FactSpace does not count one claim as two
   independent grounds. Where this mark is kept is open.
3. **Change and withdrawal.** A revision or withdrawal of Information has to reach
   SIE. CNCF raises the Event, because it stores Information. The Workbench has to
   make the change through the CNCF route so that the Event occurs.

## Points where present documents or code differ

These are recorded, not changed.

- [Architecture](architecture.md) and
  [Candidate Information Admission](../spec/candidate-information-admission.md)
  place canonical Information in an external system, and the code calls that
  system for admission. The [2026-11-15 delivery plan](../phase/commons-demo-delivery-plan.md)
  already gives the Information lifecycle to the Workbench and storage to CNCF.
  The new decision agrees with the delivery plan. Until the route is changed, CNCF
  cannot make an Idea from Information that is stored elsewhere.
- The [semantic formation contribution](../phase/studio-knowledge-formation-review-plan.md)
  and `SemanticFormationWork` provide review for a semantic target beyond
  Information. Whether this stays in the Workbench is open, given the decision that
  it handles Information operations.

## Open questions

| Question | Settled by |
| --- | --- |
| Form of a reference to a derived Fact, and the mark for a derived origin | The Workbench plan, with `textus-fact-lens` Phase 1 |
| Date and order of moving admission to CNCF storage | The owner; existing delivery plan |
| Future of semantic formation work | The owner |
| The Information that `textus-knowledge-editor` manages for books, which could give one book two sources | The owners of both components |
