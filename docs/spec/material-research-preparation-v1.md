# Material research preparation v1

Workbench coordinates an explicit ordered selection of Material pages and visual
regions through KnowledgeLake's canonical located-preparation contract. The
selection can name page 3's apparatus independently of a table or graph; later
research proposal work can retain those unit and preparation references without
approving OCR readings or admitting Information.

Status: CML, canonical ABI declarations, handwritten coordination and executable
specifications authored;
Workbench generation, compile, focused/full tests, independent review and CAR
consumption qualification pending.

## Public work operations

The authenticated `MaterialWork` service exposes the three fixed operations in
Table 1. Each calls `org.simplemodeling.textus.KnowledgeLake/Material` with the
same operation name, preserving the caller's native child execution, security
and observability context. A completion request therefore remains subject to
Lake's configured processing subject and native permissions; this Workbench
route supplies no processor authority.

Table 1. Workbench operations and the accepted Lake input/result vocabulary.

| Operation | Kind | Required input | Output |
|---|---|---|---|
| `prepareMaterial` | COMMAND | `MaterialPreparationCommand(requestId: string, selection: json)` | `MaterialPreparationResult(preparation: json)` |
| `getMaterialPreparation` | QUERY | `MaterialPreparationQuery(preparedMaterialId: string)` | `MaterialPreparationResult(preparation: json)` |
| `completeMaterialPreparation` | COMMAND | `MaterialPreparationCompletionCommand(preparedMaterialId: string, revision: long, completion: json)` | `MaterialPreparationResult(preparation: json)` |

The fixed owner operation returns its original `OperationResponse` unchanged.
Workbench neither rebuilds the JSON nor copies originals, allocates preparation
identities, persists a second processing history or changes Candidate state.
The owner-issued `preparedMaterialId` and optional `processingRunId` remain
canonical external references. Get reopens that reference through Lake, where
source re-observation and native authorization determine current readability.
Only explicit client operations are dispatched; failures trigger no retry,
reset, private provider fallback or alternate resource selection.

## Explicit selection and source bounds

`selection` has exactly `schema: "textus.located-material-selection/1"`, opaque
`materialRef`, opaque `resourceId` and ordered nonempty `locations`. References
remain byte-for-byte logical strings; Workbench does not trim, parse or resolve
them into physical paths. The accepted limits are 2048 characters for Material
references, 256 for resources, 4096 for other nonempty strings and 128 locations.
Control characters are invalid. `requestId` matches
`[A-Za-z0-9][A-Za-z0-9_-]{0,127}`.

Each location has a distinct `unitId`, `kind`, one-based physical `page`, optional
printed `pageLabel` and optional `region`. Kinds are page, image, figure,
apparatus, table, graph and text. Repeated pages and arbitrary page order are
preserved. The printed label is independent of the physical page number.

A region has exactly finite normalized `x`, `y`, `width`, `height`,
`origin: "top-left"` and `rotation` of 0, 90, 180 or 270. Positions are nonnegative,
extents positive and right/bottom edges at most one in the rendered orientation.
An omitted region requests the whole page. This is requested geometry; it does
not assert an observed bounding rectangle. Workbench validates this public
request vocabulary before dispatch and forwards the original JSON unchanged.

Lake owns the actual selected original, same-caller read authorization, admitted
PDF/PNG/JPEG/WebP/TIFF media, raster page-one rule and source observation. Actual
PDF upper page bounds come from a trusted completion's measured `pageCount`;
Workbench cannot infer them from a request. The owner rejects unsupported media
and completion evidence outside actual page bounds. Missing, denied, changed,
unsupported and unavailable original outcomes retain their native Conclusions.

## Canonical returned evidence and readiness

The JSON `preparation` envelope has schema
`textus.located-material-preparation/1`, Lake-issued `preparedMaterialId`, native
positive `revision`, `requestId`, `state`, `ready`, exact `selection` and
`sourceObservation`. An admitted pending request also carries canonical
`processingOwner` and `processingRunId`; the run identity records a retained
request and does not establish engine execution. Unknown source versions and
processor provenance remain absent.

Lake returns durable unavailable readiness when no processing capability is
bound or the original observation is unverified. An admitted processor creates
pending readiness. Only an authorized, validated `processed` completion can
become ready. Completion kind `imported-analysis`, `raw-inspection` or `preview`
remains nonready with an explicit reason and empty units. Ordinary Material
inspection, original reading and workbook preview do not request preparation.

A ready completion retains actual page count and one evidence unit per requested
location in exactly the same order. Each unit preserves its location, visual and
derived references, caption, relevant surrounding context, original OCR readings
and uncertainty where supplied. Optional `provenance` contains observed engine,
profile and/or provider `runRef` only; the canonical native run is not invented
provider provenance. Workbench returns these opaque references without fetching
them. The complete JSON response preserves future owner-compatible fields too.
The OCR alternatives `8650/9650` and `R-7/R-1` remain unreviewed; preparation grants
no review, correction approval, Candidate decision or Information admission.

Completion carries the exact retained identity, revision, run and original
observation. Lake owns processor authentication, permissions, source revalidation,
ordered correspondence and native optimistic persistence. Workbench sends these
arguments under the real completion caller and preserves Lake's denial,
conflict and uncertain-acknowledgement Conclusions without rewriting them.

## Executable specifications and qualification

`MaterialResearchPreparationSpec` describes the generated public Workbench
operations against `MaterialWorkFixture`'s controlled public Lake peer. The
portable authored selection contains a page-3 apparatus and separately authored
table/graph units. These records are synthetic contract examples, with no claim
that report 414 was read or any processing engine executed. Properties describe
valid normalized geometry and invalid out-of-page geometry; route scenarios
cover order, caller preservation, optional provenance absence, readiness origin,
owner Conclusions, missing owner, original response and Candidate preservation.
Existing structured Book/scalar, Material and workbook specifications remain
part of the full compatibility gate.

The native selected checks are `compile`,
`test-only.org.simplemodeling.textus.knowledgeworkbench.MaterialResearchPreparationSpec`
and `test`. Authorship executes none of them. Actual report-414 page-3 apparatus
observations require an authorized admitted runtime and remain separate evidence.
Provider feasibility, Textus AI interpretation, research proposal lifecycle and
KnowledgeHub admission retain their owning follow-up boundaries.

The upstream accepted source is Lake commit
`68c9ac4ac3e9f145f06f042fecbc502c08ec4986`, contract
`docs/spec/located-material-preparation-v1.md`, with the exact operations in
Table 1. The admitted development delivery is
`org.simplemodeling.textus.KnowledgeLake:0.1.1-SNAPSHOT`, packaged as
`textus-knowledge-lake-0.1.1-SNAPSHOT.car` in the Curator Phase 3 task-private
warehouse. Its runtime requirement selects CNCF `0.5.6-SNAPSHOT`; this Workbench
project declares that version for compilation and the minimum runtime target.
Its tested-runtime vector is empty until the changed component is qualified;
these declarations supply no test result. Workbench CAR activation against this artifact, changed producer source
revision, independent review, accepted Workbench ABI and private publication
receipts must still qualify downstream adoption.

## Execute a retained preparation

`MaterialWork.runMaterialPreparation` forwards the retained
`preparedMaterialId` and observed `revision` once to
`KnowledgeLake.Material.runMaterialPreparation` in the caller's CNCF
child context. Lake alone checks processor authority, pending state,
revision, source observations and processing claims. Its structured response
or failure is returned unchanged. Workbench does not create another claim,
choose another caller or retry a failed execution.
