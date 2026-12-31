# Knowledge Application Integration Strategy

## Commons release boundary — 2026-11-15

The December 11 milestone is a team-restricted read-only Web application over knowledge extracted and reviewed privately from eligible 2026 mail.
The [Phase 6 plan](../phase/phase-6.md) defines the Workbench contribution to the release.
Participant update/approval screens, the complete S1 update pipeline and new integration of both knowledge sources are outside the initial release.
Use private properties and storage for real configuration, originals, personal information and secrets.
Existing numbered Phase/checklist states and independent work remain unchanged. Additional Studio development/new integration remains on hold; Commons can consume shared contracts without requiring it.

## Delivered baseline — TKW Phase 3 (2026-10-28)

[Phase 3](../phase/phase-3.md) closed at release `4e857b9` in Session
`963ef583fb3d4acdc16123c1d3032d13`. Its [checklist](../phase/phase-3-checklist.md)
retains the completion record for versioned TKL evidence through human Review/Approve and Information Admission.

Phase 2 is complete at `7c320293`, with same-owner completion-record commit
`a530dd82`; its implementation and prior checks/review/synchronization remain
retained. Earlier dated progress text below is historical and does not reopen
that Phase. Studio Phase1.2/full Studio K04 remain separately held.

At Phase 3 entry, the TKL public metadata projection omitted source revision/snapshot.
CNCF FileStoreMetadata already exposes an optional observed provider version,
which is explicitly not a promise of version-pinned reads. P3-01 requests
TKL-owned public evidence/read correspondence through native dependency-scope
admission. Workbench does not invent version facts, bypass the human gate or
add a provider adapter. New upstream source edits, main/push/publication and
real Drive creation/materialize replay are not part of this initial authoring.


status=active
owner=textus-knowledge-workbench
updated_at=2026-10-28

## Purpose

This document is the canonical cross-project strategy and status view for Textus knowledge-processing applications spanning server and smartphone clients.

Detailed implementation remains owned by each repository's Phase documents. This strategy owns coordination, dependencies, integration milestones, and the current end-to-end target.

## Architectural direction

The server and client expose two deliberately different contracts:

- **View Model** is a semantic read model. Integration clients, AI/MCP consumers, and other applications may need its domain/application meaning.
- **Display Model** is a presentation contract. It is an instance of the target-neutral Abstract/Logical UI Model and exposes what to display and what actions are available without requiring the client to understand domain meaning.

A Display Projection may rename and reshape semantic data for presentation. For example, product_name may become title, and JSON or server-specific values must be projected into displayable values before crossing the Display Model boundary.

~~~text
Semantic/Application Model
        |
        v
CNCF View Model -----------------> semantic consumers
        |
        | Display Projection
        v
CNCF Display Model
(instance of Cozy Abstract/Logical UI Model)
        |
        | Display Model Protocol
        v
textus-flutter-core
        |
        v
textus-flutter-application-framework
        |
        | visual realization
        v
Flutter application
~~~

The server determines **what is displayed and what can be acted on**. The client framework determines **how that abstract UI is visually realized**. The protocol must not transmit a Flutter Widget tree.

## Ownership

| Workstream | Owner | Responsibility |
| --- | --- | --- |
| Integration strategy | textus-knowledge-workbench | Overall architecture, dependencies, milestones, status |
| Abstract/Logical UI Model | cozy | Target-neutral List/Detail/Section/Field/Value/Action semantics |
| Semantic View Model | goldenport-cncf | Meaning-preserving read model |
| Display Model / Projection / Protocol | goldenport-cncf | Runtime presentation projection, ExecutionContext projection/validated continuation and transport contract |
| Display client/runtime | textus-flutter-core | Decode/transport, runtime representation, source switching, Presentation Context lifetime/propagation and common client state |
| Visual application UI | textus-flutter-application-framework | Supplied arm/variant-to-definition resolution and reusable List/Detail/Editor etc. visual realization |
| Development driver | nict-editing-studio-app | UI-driven protocol/server-model proposals, declarative configuration/bindings and end-to-end consumer proof |
| Editing Studio server | nict-editing-studio | Concrete application DisplayModel/projection/fixtures, application operations and server integration using CNCF contracts |
| KnowledgeHub | nict-knowledgehub | Canonical Information/knowledge boundary; no ownership of generic UI protocol |

NICT repositories should contain only delivery-relevant contracts and implementation work. Internal Textus cross-project roadmap and coordination remain here.

## Development-driver Phase relationship

| Role | Owning Phase | Contract / acceptance responsibility |
| --- | --- | --- |
| UI/prototype driver | [nict-editing-studio-app Phase 4](../../../../Project2026/nict-editing-studio-app/docs/phase/phase-4.md) | Client provisional implementation, UI-driven protocol/model proposals and feasibility |
| Actual integration parent | [nict-editing-studio-app Phase 5](../../../../Project2026/nict-editing-studio-app/docs/phase/phase-5.md) | Real-server integration and final aggregate/E2E acceptance |
| Server-side development child | [nict-editing-studio Phase 2](../../../../Project2026/nict-editing-studio/docs/phase/phase-2.md) | Concrete application DisplayModel, semantic projection, admitted mutations and reference fixtures |
| Generic server dependency | [goldenport-cncf Phase 96](../../../../dev2025/cloud-native-component-framework/docs/phase/phase-96.md) | DisplayService, projection SPI, standard mutation and versioned protocol |
| Abstract UI dependency | [cozy Phase 74 - Abstract UI Runtime Contract](https://github.com/asami/cozy/blob/main/docs/phase/phase-74.md) | Shared target-neutral runtime vocabulary |
| Client/runtime dependency | textus-flutter-core | Protocol decoding/runtime and common source switching; Phase binding selected after minimum contract freeze |
| Visual framework dependency | textus-flutter-application-framework | Generic visual realization; Phase binding selected for the admitted capability scope |

The overall development driver remains the app. The server child is the
starting point for the concrete server contract needed to build the connected
app: it supplies domain-to-presentation mapping and reproducible fixtures to
CNCF/Cozy, then binds their minimum generic contract. It is not merely a
consumer waiting for all infrastructure to complete.

Handoff preparation is app UI requirements and protocol/server-model proposals
using the server sample -> joint concrete server contract/fixtures ->
Cozy/CNCF minimum generic contract -> server bindings and Core runtime -> TFAF
realization and app E2E acceptance. Each handoff records versions, provenance,
ownership and focused evidence. This integration line uses final-only aggregate
validation in app Phase 5; Phase 4 ends at client prototype feasibility.
Child handoffs do not require full-test runs.
Generic repository Phase acceptance remains independent.

Completed app Phase 2/3 and server Phase 1/1.1 remain closed. App Phase 3 Common
Settings was accepted on 2026-10-02 and retains its separate acceptance owner.
Server Phase 1.2 remains separately blocked on real Workbench/KnowledgeHub
admission contracts. The bounded DisplayService proof uses an existing admitted
resource or an explicitly development-only fixture; it must not invent
production Candidate/admission APIs or claim fixture success as production
acceptance.

The same-numbered local Cozy draft concern was recorded during the 2026-09-29
planning update. On 2026-10-02 the [current local Phase 74](../../../../dev2025/cozy/docs/phase/phase-74.md)
is Abstract UI Runtime Contract, closed for local provisional acceptance.
Actual Android integration and CNCF wire protocol remain separate handoffs.

## UI-driven protocol and generic Presentation Context proposal

The [coordination note](../notes/display-protocol-presentation-context-coordination.md)
and [2026-10-02 journal](../journal/2026/10/2026-10-02-presentation-context-coordination-proposal.md)
record the requested proposal across app, Editing Studio, CNCF, Core and TFAF.
Presentation Context is a bounded projection of CNCF ExecutionContext. Typed,
versioned families support admitted experiment/arm, locale/presentation and
correlation with declared lifetime/propagation/compatibility rules.

Core holds/transports context through read, mutation, direct REST Business
Operation and reload. TFAF uses supplied arm/variant identity to select and
realize registered UI. App screen code remains unaware of experiment logic
and context propagation. Experiment owners retain allocation and evaluation.
Cross-operation continuation is an explicit CNCF admission handoff question.

TKW owns coordination and future real Candidate/review/admission Operation
contracts. Its domain Context/Facets/Relations are distinct from runtime
Presentation Context. The bounded fixture introduces no production admission
API and does not require TKW lifecycle implementation. All new protocol/model
material remains in notes/journal until its owning contracts are reviewed;
no Phase or runtime acceptance is claimed by this strategy recording.

### Client prototype scope revision — 2026-10-02

The user narrowed app Phase 4 to provisional Core/TFAF/app implementation and
fixture-backed feasibility, clarifying that their "Phase 3" wording meant app
Phase 4. Fake transport and Operations explore context/arm presentation and
return protocol/server-model findings before completed server infrastructure.
Phase 5 consumes that prototype and owns real-server connection and final
aggregate/E2E acceptance. Neither prototype success nor this strategy update
closes CNCF/server/dependency Phases or establishes production TKW admission.

## Development tracks

### Track A — Android reference application

Continue nict-editing-studio-app development using mock data. Use concrete List/Detail behavior to discover the minimum abstract UI vocabulary. Do not block Android UI development on the server protocol.

### Track B — Abstract UI and Display Model

Develop in parallel:

1. Cozy minimum target-neutral Abstract/Logical UI Model.
2. CNCF Display Model as runtime instances of that model.
3. CNCF Display Projection from semantic View Models.
4. Versioned Display Model Protocol.

Initial vocabulary should be driven by the reference application's UI requirements
and server Phase 2's concrete projection/fixtures rather than attempting a
complete UI metamodel up front.

### Track C — Flutter integration

After the minimum protocol is stable, connect it through textus-flutter-core. Replace mock sources with CNCF-backed Display Model sources while retaining the same standard application-framework UI.

### Track D — Workbench component

Develop the Workbench sequence independently of the app prototype:
Producer proposal -> TKW Candidate registration and durable source/proposal lookup -> evidence-aware
editing/grounding -> human review/approval -> real KnowledgeHub Admission.
Start with TKL and Editing Studio fixtures and reuse Cozy/CNCF contracts.
CandidateSource identifies input origin/correspondence; RawDataIndex retains
supporting references, including optional TKL preparation/Run provenance.
Their minimal representation is owned by TKW; preparation execution stays with TKL.

| Order | Owning Phase | Closure and validation responsibility |
| --- | --- | --- |
| 1 | [TKW Phase 1 — Candidate Formation](../phase/phase-1.md) | Existing items 1-4: runnable component, durable registration/lookup, evidence-aware edit/ground/review/approval and both fixture views; create root build.sbt and pass bootstrap full validation |
| 2 | [TKW Phase 1.1 — KnowledgeHub Admission](../phase/phase-1.1.md) | Former item 5: actual canonical Information Admission, confirmed outcome and Candidate/Evidence trace; final owner of the repository-complete SBT suite for both Phases |
| 3 | [TKW Phase 2 — Material-backed Candidate Work](../phase/phase-2.md) | Existing Material → Candidate/source correspondence → Workbench edit/decision and a neutral consumer. All four Steps passed, full receipt 672 passed, and the Phase closed at `7c320293`. |

Historical handoff (2026-10-28): Phase 1.1's native Session
`dc5aec0f04843c377ad539f04783861f` completed at local release
`43205e2db92a3fb70ea618971b5e7a6e2b82a856`. KnowledgeHub's accepted change is
locally committed at `4fad532f798925c797736a2e7c1bb8cd7ecdeb7f`. Retain both
closures and their independent review/validation evidence. Editing Studio
Phase 1.2 is on hold by user direction. The subsequent Workbench delivery was
[TKW Phase 2 — Material-backed Candidate Work](../phase/phase-2.md),
using the Workbench browser and a neutral consumer fixture under K03/K04.
Actual Studio consumer integration remains separately owned. The
[Phase index](../phase/README.md) and [Phase 2 checklist](../phase/phase-2-checklist.md)
make numbering, execution ownership and acceptance explicit. The user's later
sm-goal-phase 2 invocation started native Session
`8e7f63e6e34ec5b0aefe9aff93509af9` from `0be13b99`; P2-01 passed selected
checks and independent review and closed at `98adb364`. P2-02 passed compile,
48 tests across five suites including PostgreSQL, and independent review, then
closed at `b40de62c`; P2-03 closed at `f0949753` after selected checks and
independent review. P2-04 closed at `166f10c5b95a800a09f457003891ac77a5f72211`
after connected receipt 659 (compile, 19 tests/three suites, actual real-Material
browser and PostgreSQL restart) and independent Step review. Full receipt 672
passed 71 tests/nine suites including PostgreSQL 17.11. K03 is delivered through
P2-01–03; the Workbench-owned neutral-consumer/failure portion of K04 is delivered
through P2-04. Actual Studio Candidate integration/full K04 remain held with
Studio Phase 1.2. Real-source Edit/Hold and full 1,535,406-byte original equality
are separate from controlled ready-evidence approval in receipt 484. The real
caller is the admitted fixture service `editing-studio-mobile-development`, not
real end-user OAuth; unversioned evidence stays unverified.

The first whole-Phase review returned REPAIR for stale ledgers and handoff.
The subsequent Phase 2 release and completion records are `7c320293` and `a530dd82`.

Historical status (2026-10-27): Phase 1 is closed by local release binding
`tkw-phase1-final-closure-20261027@1`, retaining all four accepted Steps,
the current independent full Phase review and successful mandatory bootstrap
full validation. Phase 1.1 remains planned; it consumes the accepted Candidate
formation and human approval-target contracts and owns real KnowledgeHub
Admission and final validation of the serial sequence. Live Material access
and the Studio App test-server work retain their separate owners. The
[Phase 1 closure](../phase/phase-1.md#current-closure--2026-10-27) records the
incomplete-history reassessment qualification. No main integration, push or
external publication is part of this local closure.

Applied split on 2026-10-02: `Phase 1 -> Phase 1.1`, each expected 6h (range
5-8h, low confidence; no comparable timing calibration). Both execution parents
are recommended `gpt-6.1-sol / high`, standard mode. The policy is
`final-only / sbt-full-suite`; Phase 1 additionally proves its new build entry
under `bootstrap-structural`. Each retains focused validation, independent
review, Step acceptance, closure ledger and release commit. No later TKW
Phase is renumbered or selected, and no child execution starts from the split.

The incoming TKL requirements are a proposal for joint review. The
[2026-10-02 planning decision](../journal/2026/10/2026-10-02-workbench-development-plan.md)
prioritizes the business flow and adds guarantees according to concrete needs.
Content hashes, an independent receipt state machine, concurrent-receipt proof
and comprehensive recovery machinery are not prerequisites for the first slice.
Unimplemented requirements remain open. Real Admission remains required for
TKW Phase 1.1 and the complete sequence; Phase 1 closure proves Candidate
formation only. TKL feedback and existing-Candidate preparation follow
their owning contracts. This track does not close the server/app integration
gates or change their acceptance owners.

## Integration milestones

| Milestone | Outcome |
| --- | --- |
| M1 Android Mock UI | List/Detail runs on Android from mock data |
| M2 Abstract UI Minimum | List/Detail/Field/Value/Action minimum semantics are accepted |
| M3 Display Model Protocol | CNCF can project and transport a versioned Display Model |
| M4 Flutter Core Integration | Flutter Core consumes the protocol and exposes runtime Display Models |
| M5 List/Detail End-to-End | Editing Studio List -> Detail works from CNCF to Android without screen rewrite |
| M6 Mutation and Business Round-trip | Standard Display Mutation -> Entity/Aggregate -> refreshed Display; Business Operation -> ordinary REST Operation -> explicit Display reload |

## Primary acceptance criterion

The initial reference scenario is Knowledge Candidate List/Detail, but its
production binding is gated by the real Workbench/KnowledgeHub contracts.
The first executable DisplayService slice therefore selects an existing
admitted server resource or a clearly marked development-only resource fixture:

~~~text
Resource List -> Resource Detail
        -> standard DisplayService update
        -> Entity/Aggregate validation
        -> refreshed Display Model

Resource Detail -> admitted Business Operation via ordinary REST
        -> on success: explicit DisplayService reload
~~~

The application framework must not require Knowledge Candidate semantics to render this standard path. Replacing mock data with CNCF-backed Display Models must not require rewriting the standard List/Detail UI.

Standard create/delete are offered only where admitted by the resource's
capability/constraint metadata. Business Operations are not tunneled through
DisplayService. This bounded acceptance does not close the production
admission path.

## Evolution principle

A server-side metadata/projection change should be able to adapt an existing compatible client to a changed service without application redevelopment when the change remains within the supported Abstract UI and Display Model Protocol.

New visual capabilities such as Gallery, Timeline, Graph, or Conversation extend the Abstract UI vocabulary only when concrete application requirements justify them.

## Status update rule

Keep this file current as the single cross-project status view. Record decision history and rationale in TKW journal entries. Keep implementation detail, checklists, and closure evidence in each owning repository's Phase documents.

## Workbench migration and persistence prerequisite — 2026-10-17

CNCF Phase 96 is CLOSED and integrated into GitHub main; the canonical local
main and fetched origin/main select `e455716c`. The user requests completion of
CNCF Phase 100 within the Workbench mac mini -> asamiair migration. Its
Core logical types, SimpleModeler/Cozy Phase 78 producer and runtime persistence
work are being integrated into the canonical main/scala12 checkouts, preserving
Phase 96. Migration completion includes the original Phase 100 acceptance,
not just source transfer or Workbench startup. Full Workbench Phase 1 remains
separate.

Use the [migration ledger](../phase/workbench-asamiair-migration.md) for current
progress and the [migration plan](../journal/2026/10/2026-10-14-asamiair-migration-plan.md)
for the handoff and operational decisions. Dependencies use the declared common
SNAPSHOT artifacts in Ivy local; the earlier dedicated-checkout plan is
historical. No Phase 100/78 completion is claimed by this coordination update.

<!-- sm-workflow completion 8e7f63e6e34ec5b0aefe9aff93509af9 phase phase-2 -->
Accepted phase phase-2.
Evidence: 8e7f63e6e34ec5b0aefe9aff93509af9:ordered-local-completion@1
Evidence: file:///Users/asami/src/Project2026/nict-editing-studio/.codex-workflow/checkouts/tkw-step3/target/sm-workflow/tasks/tkw-phase2-20261028/phase-review2-result.json
Local record/commit closure is runtime-owned; later publication, return and synchronization outcomes are recorded separately.

## 9. Development Item Status

The [Workbench Phase index](../phase/README.md) lists planned implementation and acceptance. The identifiers retained below map earlier owner plans to their numbered Phase.

| Earlier plan and items | Workbench delivery | Owning Phase |
| --- | --- | --- |
| BMFT-01/04/06 in the [existing-Material extension](../phase/eai-material-consumer-plan.md#immediate-existing-material-demo-contribution--2026-11-08) | Generic Candidate and Admission behavior for the Studio demo | [Phase 5](../phase/phase-5.md) |
| CD-WB-01 through CD-WB-04 in the [Commons plan](../phase/commons-demo-delivery-plan.md) | Shared saved work, explicit human approval and durable Commons reopen | [Phase 6](../phase/phase-6.md) |
| WB-EAI-01 through WB-EAI-03 in the [EAI plan](../phase/eai-material-consumer-plan.md) | Workbench intake and original access for actual TKL mail/mobile Materials | [Phase 7](../phase/phase-7.md) |
| TKW-IDEA-01 through TKW-IDEA-05 in the [Information → Idea proposal](https://github.com/asami/textus-knowledge-workbench/pull/1) | CNCF Idea creation from registered Information, SIE meaning proposals, and derived-Fact evidence | [Phase 8](../phase/phase-8.md) |
| TKW-KF01 through TKW-KF03 in the [Studio contribution](../phase/studio-knowledge-formation-review-plan.md) | Studio consumer qualification for common saved work and explicit approval | [Phase 9](../phase/phase-9.md), held |

### Phase 4 reservation

The earlier AI-assisted Candidate drafting proposal reserves [Phase 4](../phase/phase-4.md).
The proposal remains a development candidate until its scope and acceptance are
defined. Phase 8 uses the existing Candidate route to qualify an application
submitting an AI conclusion, with explicit human approval.

### Other development candidates

- The [Phase 1 split record](../journal/2026/10/2026-10-02-workbench-development-plan.md#phase-split--2026-10-02) deferred TKL feedback and correlated preparation for an existing Candidate. The current [Material preparation operations](../spec/material-research-preparation-v1.md) provide part of that route. Candidate-level feedback and applying a returned result to the same Candidate remain a development candidate until the remaining producer contract and acceptance are defined.

<!-- sm-workflow completion 963ef583fb3d4acdc16123c1d3032d13 phase phase-3 -->
Accepted phase phase-3.
Evidence: 963ef583fb3d4acdc16123c1d3032d13:ordered-validation:611:validation
Evidence: file:///Users/asami/src/Project2026/nict-editing-studio/.codex-workflow/checkouts/tkw-phase3/target/sm-workflow/tasks/tkw-phase3-20261028/phase3-integrated-review-result.json
Local record/commit closure is runtime-owned; later publication, return and synchronization outcomes are recorded separately.
