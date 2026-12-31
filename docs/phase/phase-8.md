# Phase 8 — Information Route to Ideas

status=planned
execution_started=false
owner=textus-knowledge-workbench
predecessor=phase-3.md
checklist=phase-8-checklist.md
validation_ownership=phase-owner
full_validation_method=sbt-full-suite

## Purpose and scope

Connect registered Workbench Information to the CNCF function that makes and manages Information Ideas. Workbench retains Candidate work, Information Admission, and human decisions about meaning. SIE supplies meaning proposals and joins Ideas. Fact Lens supplies Facts and the producer contract for derived-Fact references.

Use the [architecture note](../notes/information-and-ideas.md) for decisions and proposals. Before a meaning is approved, an Idea can contain only registered Information content. Whether to create the initial Idea at registration and create a new version on meaning approval remains a contract decision. The Phase adds no Workbench Idea store, Fact or rule model, MCP operation, or direct Idea handover from Workbench to SIE.

## Entry and sequencing

Begin P8-01 on the current Workbench baseline (Scala 3.3.8, CNCF 0.5.9).
Reuse the existing inventory to prepare the Workbench input and creation-point
proposal. P8-01 is complete when the CNCF contract under P114-11.h is agreed.

For implementation, check the compiler and runtime compatibility of the
delivered CNCF, SIE and Fact Lens dependencies required by each Step. A Step
can use the current Workbench baseline when those dependencies support it.
Schedule a Step that requires Scala 3.9 after the Workbench migration.

## Steps

| Step | Mapped item | Delivery and dependencies |
| --- | --- | --- |
| P8-01 | TKW-IDEA-01 | Reuse the CD-WB-01 inventory from [Phase 6](phase-6.md#steps). Agree with CNCF on the input from the existing Information Entity and the creation points under P114-11.h. |
| P8-02 | TKW-IDEA-05 | Replace Workbench's Idea assembly with the CNCF function and use SIE's proposals instead of local `proposeSemantics`, retaining explicit human review. After P8-01, consume P114-13.c, the P114-11.i naming/storage decision, the delivered SIE Phase 8 contract and a compatibility agreement with Studio. Connected Studio acceptance follows in Phase 9. |
| P8-03 | TKW-IDEA-02 | Bind the versioned reference to a derived Fact and the mark identifying derived origin with Fact Lens Phase 1 P1-A. |
| P8-04 | TKW-IDEA-03 | Specify revision/withdrawal of immutable Information and verify the CNCF change event after P8-01 and P114-13 supply the contract. |
| P8-05 | TKW-IDEA-04 | Qualify the joined route from an AI conclusion through Candidate, human approval, registered Information and an Idea after P8-01 through P8-04. |

The upstream planning references are [CNCF Phase 114 Stage 3](https://github.com/asami/goldenport-cncf/pull/8), [SIE Phase 8](https://github.com/asami/textus-semantic-integration-engine/pull/1), and [Fact Lens Phase 1](https://github.com/asami/textus-fact-lens/pull/1). Implementation consumes delivered contracts.

## Acceptance

Verify the two human decisions, prepared and unknown evidence behavior, the declared creation/versioning route, readback on uncertain outcomes and compatibility with stored results. Use focused Workbench tests and a bounded connected fixture exercising the admitted producer interfaces. The [checklist](phase-8-checklist.md) owns the acceptance and closure records.
