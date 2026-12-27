# Textus Knowledge Workbench Architecture

Current refinement (2026-10-21): the
[shared editing specification](../spec/knowledge-editing-component-boundary.md)
makes domain editors' normal work-oriented Material access pass through TKW to
TKL public Operations. TKW is reusable application logic, not a mandatory
separate UI/server or generic proxy for every Lake API. Ordinary TKL queries
and OpenClaw continuation processing share one Material model. See the
[integration plan](../phase/knowledge-editing-integration-plan.md).

## Purpose

Textus Knowledge Workbench (TKW) is the reusable application/admission layer for registering raw/prepared proposals as its own Information Candidates and forming reviewed, human-approved **Information**.

Canonical knowledge that a person has confirmed is managed as Information. TKW manages Information Candidate lifecycle, semantic editing/grounding, review, and explicit Information Admission. It keeps canonical Information in its own Entity, which CNCF persists.

## Position

Textus has three stages: Information, Idea and Fact. TKW and `textus-fact-lens` stand at the two ends. TKW is where people confirm and register Information. `textus-fact-lens` is where applications and generative AI receive Facts.

```text
Acquisition/Discovery -> TKW -> Information -> Ideas -> IdeaSpace -> FactSpace -> FactScene
                                (CNCF)                  (SIE)        (textus-fact-lens)
```

- **Idea:** the abstraction over Information, BoK terms and Entities. CNCF makes the Ideas for Information and Entities, and `textus-bok` makes those for terms.
- **IdeaSpace:** the whole of the joined Ideas, built and searched by `textus-semantic-integration-engine` (SIE).
- **Fact:** the unit of meaning that the Rule Engine handles. Rules extend Facts, and a group of Facts is the input for generative AI.

A conclusion of generative AI is not a Fact. It enters TKW as a Candidate, and becomes an Idea only after a person confirms it and it is registered as Information.

The stages after Information are planned and not implemented. The CNCF side is described in [goldenport-cncf PR 8](https://github.com/asami/goldenport-cncf/pull/8), and the TKW side in [PR 1](https://github.com/asami/textus-knowledge-workbench/pull/1).

Sources include Textus Knowledge Lake RawCandidateProposal with PreparedMaterial/Evidence references and domain application submissions such as NICT Editing Studio confirmed capture.

## Responsibilities

- manage Information Candidate lifecycle;
- register raw/prepared proposals from TKL and domain applications as TKW Candidates;
- retain Evidence/Provenance references;
- edit/correct candidate content and Context;
- support Semantic Grounding and Concept Mapping;
- edit Context, Facets and Relations;
- compare candidates with existing canonical Information;
- support human review, correction, hold and rejection;
- record explicit human approval;
- admit approved Information, and provide its readback;
- retain traceability from admitted Information to Candidate and Evidence;
- expose reusable operations/views to domain applications.

## Non-responsibilities

- raw resource federation/evidence discovery: TKL;
- provider-specific Drive/Gmail/Slack preparation: TKL/provider adapters;
- smartphone capture and Capture Confirm: domain mobile applications;
- publishing/editorial domain semantics: NICT Editing Studio;
- physical persistence of Information, and making Ideas from it: CNCF;
- joining and searching Ideas, and their RDF form, which is derived and not canonical: SIE;
- making and providing Facts: `textus-fact-lens`;
- editing or approving BoK terms, Entities and rules: their owners.

## Candidate ownership

Information Candidate state is centralized in TKW. Editing Studio and TKL must not create parallel admission lifecycles. Domain applications may retain linkage/view state and provide domain-specific views over TKW-managed candidates.

A producer proposal is input to registration, not a TKW InformationCandidate.
TKW creates and owns the Candidate identity. The first registration path keeps
producerRef + proposalId correspondence and returns the existing Candidate on
sequential resend without reapplying content over human edits.

Lifecycle: Proposed -> Draft -> Editing -> Review -> Approved -> Admission Requested -> Admitted, with Held/Rejected review outcomes.

Approval records the content and relevant evidence actually reviewed, actor,
time and reason. Changes to that target require renewed review/approval.
Entity update control uses CNCF revision/concurrency facilities; an operation
advancing the Entity revision does not itself redefine the approved target.
Hold/Reject resumption and evidence eligibility are decisions in Phase 1 work
item 3; Admission failure handling belongs to [Phase 1.1](../phase/phase-1.1.md),
which owns former work item 5 after the 2026-10-02 planning split. Phase 1 owns
Candidate formation and approval; Phase 1.1 owns Information Admission
and its trace. The complete lifecycle above spans both Phases.

## Candidate sources and supporting references

CandidateSource identifies the logical origin and correspondence of a Candidate,
such as a TKL proposal or Editing Studio capture submission. RawDataIndex
represents the Candidate's associations with supporting materials. These are
distinct responsibilities; the minimum implementation may use Candidate
metadata or small related records without separate Aggregates or tables.

Supporting references use provider-neutral TKL Resource/Evidence identities and
their available version/snapshot/provenance references. PreparedMaterial and
ProcessingRun references are retained when present. An unprepared capture may
enter with its available source references and explicit preparation limitations;
TKL-prepared material and Run references are not common mandatory input fields.

TKL owns KnowledgeProcessingContext, ProcessingRun and PreparedMaterial.
TKW retains their references to explain a Candidate and does not duplicate
preparation execution history or raw file bodies. TKW domain Context and
runtime Presentation Context remain separate from TKL processing Context.
Google Workspace/Drive is the initial TKL backend, not the definition of these
domain concepts. TKW does not introduce hashes as a default identity,
deduplication, concurrency or approval mechanism.

## Editing Studio integration

Smartphone Book Capture -> nict-editing-studio raw-source registration -> source proposal/submission -> TKW registration -> InformationCandidate -> editorial view + TKW operations -> human approval -> Information.

Mobile Capture Confirm only authorizes transfer. TKW human approval is the separate Information Admission decision.

## TKL integration

Drive/Gmail/Slack/Web -> TKL -> PreparedMaterial -> RawCandidateProposal -> TKW registration -> InformationCandidate.

PreparedMaterial and resource IDs preserve provenance. TKW does not duplicate TKL resource federation.

Existing-Candidate preparation remains follow-on work: TKW Candidate/source
references -> correlated preparation request -> TKL Run/PreparedMaterial ->
result linked to the same Candidate. Keep requestId and Candidate reference
correspondence in the design; full request/result DTOs and execution are not
prerequisites for the first slice. Returned material does not automatically
overwrite content or renew approval.

## Information, Idea and Fact

TKW owns canonical Information and is its interactive admission layer. The [Admission contract](../spec/candidate-information-admission.md) defines registration and readback. Existing SemanticContext, SemanticGrounding, GroundingCandidate and related CNCF capabilities should be reused where semantics match, rather than introducing a second canonical layer.

An Idea is a projection of Information, not a second source. A correction is made to the Information. TKW does not pass Ideas to SIE and does not call `textus-fact-lens`.

What earlier documents and the present code call Knowledge, formed from Information, is an Information Idea. Its creation is divided as follows:

| Component | Part |
| --- | --- |
| CNCF | Provides the function that creates an Information Idea, and manages its storage and versions |
| TKW | Holds the work in which a person reviews and approves the meaning (`SemanticFormationWork`), and drives the creation by calling CNCF |
| SIE | Proposes candidates for the meaning, and joins the Information Ideas with those for terms and Entities |

This is the target. In version 0.1.1 the storage model and repository already come from CNCF, but `KnowledgeFormation` in TKW assembles the content and keeps it in the TKW datastore under the name Knowledge. The code stays as it is until CNCF provides the creation function.

Open points:

- When an Information Idea is created. There is a need both for using Ideas before their meaning is approved and for not using them. Proposal: a basic Idea at the registration of Information and a new version at the approval of its meaning, with the state carried by the Idea and approved Ideas only as the default for use. Decided: an Idea before approval holds only the content of the registered Information, and no unconfirmed candidate for its meaning.
- How the creation function of CNCF reads the Information Entity of TKW.
- How TKW obtains a proposal of a meaning from SIE, directly or through CNCF. TKW itself makes simple proposals until then.
- Where the validation of a meaning, now in TKW, belongs.
- How admitted Information, which is immutable, is revised or withdrawn.

## Primary use case: Form and admit Information

A Knowledge Worker receives a registered TKW Candidate derived from a raw/prepared proposal, resolves Evidence/Context, edits and semantically maps it, reviews it, and explicitly approves it for Information Admission.

Flow: Register Proposal -> TKW InformationCandidate -> Resolve Evidence/Context -> Edit/Correct -> Ground/Map Concepts/Facets/Relations -> Human Review -> Approve/Hold/Reject -> Request Information Admission -> retain Admission Trace.

AI proposal is never identical to admitted Information.

## Feedback loop

TKW retains Candidate -> admitted Information identity/version -> Evidence trace. It exposes admission results so TKL can refresh Existing Knowledge Context and update/rebuild its context. TKW does not own the storage of Ideas or Facts.
