# Information Work and the Idea Architecture

Status: working note, not a contract\
Date: 2026-12-25\
Plan: [Information route to Ideas](../phase/information-to-idea-plan.md)\
Rationale: [Why the Workbench stays with Information](../journal/2026/12/2026-12-25-information-scope.md)

Textus has three stages: Information, Idea and Fact. A person confirms Information in
the Workbench. Ideas join Information, BoK terms and Entities. Facts are made from the
joined Ideas as input for rules and generative AI. The Workbench stands at the
Information end, and `textus-fact-lens` provides Facts at the other end. This note states
what the Workbench does there. Statements marked *proposal* or *open* are not decided.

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
- CNCF stores Information. It also provides the function that creates Information Ideas,
  and manages them. What was called Knowledge formed from Information is an Information
  Idea.
- The Workbench drives this creation: a person reviews and approves the meaning, and the
  Workbench calls CNCF. It neither assembles nor stores Ideas, and does not pass them to
  SIE.
- SIE proposes candidates for the meaning (2026-12-27). A candidate is not an approval.
- Facts are a stage above Ideas. `textus-fact-lens` makes them, and the Workbench
  neither makes nor stores them.
- A conclusion of generative AI is unconfirmed AI explicit knowledge, not a
  Fact.

Proposal: an application registers such a conclusion as a proposal through the
existing `registerProposal`. A person reviews it like any other Candidate. After
approval and registration it becomes Information, and returns as data through the
IdeaSpace. This closes the cycle from Fact back to Information. The Workbench publishes
no MCP operation for this.

## Ideas before and after approval of their meaning

The owner sees a need both for using Ideas before their meaning is approved and for not
using them (2026-12-27). The rest of this section is a proposal, shared with
[goldenport-cncf PR 8](https://github.com/asami/goldenport-cncf/pull/8).

1. When Information is registered, the Workbench asks CNCF for a basic Idea. It holds only
   the content of the confirmed Information, and no candidate for its meaning.
2. When a person approves the meaning, the Workbench asks CNCF for a new version of the
   same Idea.
3. The Idea carries whether its meaning is approved. SIE searches and `textus-fact-lens`
   use only approved Ideas by default, and others when they are chosen explicitly.

Whether Ideas before approval may also include candidates for a meaning that no person has
confirmed is open. An Information Candidate stays outside both steps. The approval here concerns the meaning, because
Information itself is already confirmed by a person.

## What the present contract already gives

From reading the source of version 0.1.1 at `41056be`; nothing was run.

| Need | Present contract |
| --- | --- |
| Register approved Information | `admitInformation` creates the Workbench's own `Information` Entity, which CNCF persists. The [admission specification](../spec/candidate-information-admission.md) names the Workbench as the owner of canonical Information |
| Accept a proposal from AI without treating it as approved | `registerProposal` creates a Candidate; registration is never a human decision |
| Keep the original | `originalProposal` retains the first JSON |
| Point to grounds | `evidenceRefs` with free `id` and `kind`, optional revision, snapshot and retrieval state |
| Review a meaning and form a result | `SemanticFormationWork` retains corrections, decisions and the reserved result identity. `KnowledgeFormation` proposes and validates a meaning, assembles the result and stores it with the CNCF `KnowledgeMaterializationRepository` in the Workbench datastore |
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
   SIE. CNCF raises the Event, because it stores Information. An `Information` Entity is
   immutable after admission, and no operation to revise or withdraw it was found. The
   form of a revision is open.
4. **Assembly in CNCF.** The assembly in `KnowledgeFormation` moves to CNCF, and the
   names change from Knowledge to Idea. The code changes only after CNCF provides the
   function. Proposing a meaning moves to SIE. How the Workbench obtains a proposal,
   directly or through CNCF, and where validation belongs are open.
5. **From the Entity to an Idea.** The existing conversion in CNCF starts from the
   Information model of CNCF, while the Workbench has its own Entity type. How CNCF
   recognizes this Entity as Information is open.

## Points where present documents or code differ

These are recorded, not changed.

- [Architecture](architecture.md) places canonical Information in an external system.
  Since version 0.1.0 the code and the
  [admission specification](../spec/candidate-information-admission.md) keep it in the
  Workbench, which agrees with the decision and with the
  [2026-11-15 delivery plan](../phase/commons-demo-delivery-plan.md).
- The `KnowledgeFormation` service assembles the result inside the Workbench, while the
  decision gives this to CNCF. `SemanticFormationWork` stays as the record of the human
  work.

## Open questions

| Question | Settled by |
| --- | --- |
| Form of a reference to a derived Fact, and the mark for a derived origin | The Workbench plan, with `textus-fact-lens` Phase 1 |
| How CNCF makes an Idea from the `Information` Entity, and the form of a revision or withdrawal | CNCF P114-11 and P114-13, with the Workbench plan |
| Whether an Idea is created at registration and versioned at approval, as proposed above | The owner, CNCF P114-11.h |
| How the Workbench obtains a proposal of a meaning from SIE, and where validation belongs | CNCF P114-11.h, with SIE Phase 8 and the Workbench plan |
| Whether Ideas before approval may include candidates for a meaning that no person has confirmed | The owner |
| The Information that `textus-knowledge-editor` manages for books, which could give one book two sources | The owners of both components |
