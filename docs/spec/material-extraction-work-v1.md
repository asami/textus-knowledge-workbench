# Material extraction work v1

## Purpose and boundary

`KnowledgeWorkbench / MaterialWork / extractMaterial` coordinates one neutral
consumer profile over canonical Lake preparation and the host's Textus AI runner.
It returns `RegisterProposalResult`: one unreviewed Candidate containing an ordered
`InformationResearchTarget` whose subjects remain independently addressable.
Research vocabulary and instructions belong to the consumer profile. Workbench
owns correspondence validation and its existing Candidate lifecycle. Lake owns
original authorization, observation, preparation, processing and readiness.

This contract adds no source store, provider driver, credentials, processor grant,
review decision or KnowledgeHub Information admission. Existing Book/scalar,
proposal and preparation operations retain their ABI and behavior.

## Public request and host admission

The authenticated command has these required fields:

| Field | Meaning |
|---|---|
| `producerRef`, `proposalId` | Existing native proposal correspondence key; each nonblank, at most 512 characters |
| `preparedMaterialId`, `expectedRevision` | Exact Lake-issued preparation identity and positive revision |
| `unitIds` | JSON array of 1–128 distinct explicit canonical unit IDs, in canonical order |
| `profile` | Closed versioned consumer extraction profile described below |
| `provider`, `model` | Explicit selectors which must equal a host-admitted pair |
| `inputKind` | Closed transport demand; only `prepared-text` is supported |

Profile shape is exactly:

```json
{"schema":"textus.material-extraction-profile/1","id":"consumer-profile","version":"1","instructions":"consumer-owned extraction instructions"}
```

ID and version are bounded to 256 characters; instructions to 16,384 characters.
Unknown fields, empty selection, duplicate IDs and crossed unit order fail before
AI. `inputKind=image`, `pdf`, and every other transport demand return the structured
`Conclusion.unsupported` category before any Lake call, AI call or proposal write.
No URL, file path, byte payload or image embedding is accepted as an extraction
transport. A visual reference associated with text does not mean its pixels were
sent to or perceived by a model.

The ordinary packaged ServiceLoader `impl.ComponentFactory` declares optional
native component initialization parameters:

```json
{"textus.workbench.extraction.provider":"openai","textus.workbench.extraction.model":"HOST_SELECTED_MODEL",
 "textus.ai.purpose-bindings.structured-extraction.provider":"openai",
 "textus.ai.purpose-bindings.structured-extraction.model":"HOST_SELECTED_MODEL"}
```

These are host runtime/subsystem initialization configuration, never operation
properties. Both absent means extraction is unavailable. Both present install one
bounded host-admitted pair. Both explicit Textus AI purpose binding keys must match
that pair; a partial, invalid, absent or mismatched binding when opted in is a
configuration failure. Without opt-in, the component still loads and extraction is unavailable.
The normal factory attaches an optional CNCF `AiRunnerSocketSet` with
`Component.withPort`; the host deploys and binds `org.simplemodeling.textus.AiRuntime`
as the provider of the public `ai-runner` SPI. Workbench has no required AI CAR
packaging dependency: a CAR without AI continues to serve its existing operations.

The selected runner receives a real `AiRecordRequest` through `generateRecord`,
with only the required standard purpose `structured-extraction` for selection,
no tools, zero record retry limit and Sensitive prompt/response trace policy.
Textus AI owns provider/model resolution and its configured execution policy.
There is no network endpoint, credential, privileged caller or fallback in this
operation. No host policy or no installed runner returns structured unavailable;
a nonadmitted pair returns permission denied. Tests use controlled public CNCF
runner members under the same factory/configuration path, never external providers.

## Canonical prepared input

The documented closed in-process input is
`MaterialExtractionWork.Input.PreparedText(Vector[TextObservation])`.
Each selected textual observation contains canonical `unitId`, `location`,
`ocrReadings`, optional `caption`, optional `context`, `visualReferences`,
`derivedReferences` and optional `uncertainty`. Each OCR reading contains only
`text` and optional `uncertainty`. At least one OCR/caption/context text is
required per selected unit. Text fields are bounded to 32,768 characters and the
selected JSON observations to 262,144 characters. Associated visual and derived
references remain ordered references, never visual ingestion. An unsupported
canonical representation fails without persistence.

Workbench calls only the public fixed `KnowledgeLake / Material /
getMaterialPreparation` in the actual child caller context. It verifies the exact
identity/revision, ready state, `ready=true`, processed completion, matching retained
ProcessingRun and source observation, and exact correspondence between every
completion unit location and the canonical ordered selection. Requested IDs form
an ordered canonical subsequence; Workbench copies no original, allocates no new
preparation and invents no geometry.

A source observation must be available with an actual revision/snapshot or use
Lake's canonical local `contentState=matched` alternative. The latter certifies the
registered complete byte baseline match under Lake's route; source identity and
read stability may remain unknown. Their limitation and before/after fields remain
in the retained canonical observation. No provider revision or snapshot is inferred
from these local facts. Imported analysis, raw inspection, preview, pending,
unavailable, changed, denied and unverified evidence fails closed.

## AI output and support composition

The runner's closed record has exactly one bounded string field, `resultJson`
(maximum 131,072 characters). Its JSON shape is:

```json
{"schema":"textus.material-extraction-output/1","subjects":[{"id":"reading-1","kind":"statement","basis":"sourceStatement","unitIds":["canonical-unit"],"readings":[{"original":"8650","normalized":"9650","uncertainty":"unresolved"}],"labels":[],"contextSubjectIds":[]}]}
```

There are 1–128 subjects. Each subject has exactly the required fields shown,
with optional `caption`, `table`, `graph`. Kinds are statement, figure, diagram,
table and graph; basis is sourceStatement, authorInterpretation or
generatedHypothesis. Readings and optional table/graph values use the existing
`InformationResearchSubject` vocabulary. Every nested table/graph/reading object
has its existing closed field set; native Candidate validation enforces IDs,
relationships, nonempty structure, numeric/label reading presence and row/column,
series/axis/point correspondence. Arrays retain order. No reference, location,
authority, support ID or approval field may be returned by AI.

Each `sourceStatement` original reading (including nested values), and any supplied
caption, must occur literally within OCR/caption/context of one of that subject's
selected units. Absent wording fails; normalized readings retain alternatives and
uncertainty. Interpretations and hypotheses may introduce proposed readings while
remaining explicitly generated and unreviewed.

Workbench constructs every support from the selected canonical unit: material,
resource, physical page, optional printed label/region, actual visual/derived
references, preparation identity/revision and actual processing run. When Lake has
no independent observation identity, the qualified locator
`preparedMaterialId#sourceObservation` at the canonical preparation revision points
to that retained observation slot. It is not an external provider snapshot. Actual
external source revision, when present, stays in `InformationSource.sourceVersion`;
it stays absent for the local matched-byte route. Reference availability is not
invented for visual/derived resources. Repeated identical references are retained
once in the Candidate evidence inventory; conflicting roles fail validation.

The complete proposal passes existing `CandidateProposal` and
`CandidateFormation` validation before the first write. Workbench then reopens the
same exact preparation through Lake and requires an unchanged complete incumbent
envelope before normal `Candidate.registerProposal`. A changed or denied original
at this point fails with no proposal write.

## Persistence, provenance and resend

One Candidate contains all subjects. There is no multi-proposal partial outcome.
The existing registration boundary is atomic at Candidate scope. On uncertain
registration response, use `Candidate.findCandidateByProposal` with the same
producer/proposal key before any explicit resend. Extraction itself performs this
lookup first after canonical preparation admission. A matching incumbent returns
`created=false` without invoking AI or overwriting edits. Changed extraction intent
under an incumbent key returns conflict; users reopen the incumbent or select a
new explicit proposal key. Failures do not trigger automatic resend.

Existing typed `InformationContext` retains profile ID/version, the bounded
consumer request (including the versioned profile), canonical source observation,
canonical selected textual observations and requested provider/model explicitly
labelled as requests. It retains only allowlisted normalized facts genuinely
returned by the runner, including returned model, execution provider/model and
observed response/request/run/trace/CallTree correspondence when available. Unknown
facts stay absent. Canonical ProcessingRun identity only describes preparation;
it cannot certify AI execution. No constructor-breaking metadata fields, raw
composed prompt, provider HTTP envelope, secret, endpoint or arbitrary metadata
are persisted. Sensitive trace policy redacts prompt and response in CallTree.

## Executable specifications and limits

`MaterialExtractionWorkSpec` specifies generated public commands with controlled
Lake and CNCF AI peers, caller preservation, durable native Candidate reopening,
ordered independent subjects, authored 8650/9650 and R-7/R-1 alternatives,
page-three apparatus association, synthetic table/graph values, optional provenance,
matching-byte local observations, resends, stale/denied/nonready/unverified evidence,
unsupported transport, unavailable execution and malformed/crossed output without
proposal writes. ScalaCheck covers canonical selected subsequences.

These authored fixtures are not report-414 OCR, actual model observations, real
visual transport or Curator Phase acceptance. A live visual/PDF requirement needs
an independently owned CNCF/Textus AI input extension and provider capability,
plus the authorized live-provider route. This coordination does not satisfy
Curator P3-05; all original Curator acceptance conditions remain unchanged.

The returned registration is parsed as a native `RegisterProposalResult`. If it
returns an existing Candidate, Workbench verifies the same extraction intent before
returning success, including when that incumbent appeared after the initial lookup.
A different intent fails without replacing the incumbent.
