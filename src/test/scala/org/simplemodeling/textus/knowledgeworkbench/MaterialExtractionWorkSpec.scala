package org.simplemodeling.textus.knowledgeworkbench

import io.circe.Json
import org.goldenport.Consequence
import org.goldenport.cncf.spi.ai.runner.AiRecordResponse
import org.goldenport.cncf.security.SecuritySubject
import org.goldenport.protocol.operation.OperationResponse
import org.goldenport.record.Record
import org.scalacheck.{Gen, Prop, Test}
import org.scalatest.GivenWhenThen
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import org.simplemodeling.textus.knowledgeworkbench.{value as workbenchvalue}

/* Controlled authored observations and outputs. No report-414 OCR, live AI or visual ingestion.
 * @since   Nov. 28, 2026
 *  version Nov. 28, 2026
 * @version Nov. 29, 2026
 */
final class MaterialExtractionWorkSpec extends AnyWordSpec with Matchers with GivenWhenThen {
  import MaterialWorkFixture.*
  import MaterialWorkFixture.{ResearchPreparation as Evidence}

  private val _profile = Json.obj("schema" -> Json.fromString("textus.material-extraction-profile/1"),
    "id" -> Json.fromString("neutral-controlled-profile"), "version" -> Json.fromString("1"),
    "instructions" -> Json.fromString("Describe the supplied authored observations without correcting uncertainty."))
  private val _units = Evidence.locations.map(_.hcursor.get[String]("unitId").toOption.get)
  private val _fields = Vector[(String, Any)]("producerRef" -> "fixture:neutral-consumer", "proposalId" -> "fixture:extract-1",
    "preparedMaterialId" -> Evidence.preparedMaterialId, "expectedRevision" -> 2L,
    "unitIds" -> Json.fromValues(_units.map(Json.fromString)), "profile" -> _profile,
    "provider" -> "fixture", "model" -> "authored-model", "inputKind" -> "prepared-text")

  private def _subject(id: String, kind: String = "statement", unit: String = "apparatus-page-3", original: String = "8650"): Json =
    Json.obj("id" -> Json.fromString(id), "kind" -> Json.fromString(kind), "basis" -> Json.fromString("sourceStatement"),
      "unitIds" -> Json.arr(Json.fromString(unit)), "readings" -> Json.arr(Json.obj(
        "original" -> Json.fromString(original), "normalized" -> Json.fromString(if (original == "8650") "9650" else "R-1"),
        "uncertainty" -> Json.fromString("authored unresolved alternatives"))),
      "labels" -> Json.arr(), "contextSubjectIds" -> Json.arr())

  private def _output(subjects: Vector[Json] = Vector.empty): Json = Json.obj(
    "schema" -> Json.fromString("textus.material-extraction-output/1"),
    "subjects" -> Json.fromValues(if (subjects.isEmpty) Vector(_subject("reading-1"), _subject("reading-2", original = "R-7")) else subjects))
  private def _response(output: Json = _output(), observed: Boolean = true): AiRecordResponse =
    AiRecordResponse(Record.data("resultJson" -> output.noSpaces),
      if (observed) Some("authored-model") else None,
      if (observed) Map("ai.execution.provider" -> "fixture", "ai.execution.model" -> "authored-model",
        "ai.execution.response_id" -> "controlled-response-1", "ai.accounting.provider_request_id" -> "controlled-request-1",
        "secret" -> "must-not-persist", "ai.execution.input_digest" -> "must-not-persist") else Map.empty)
  private def _without_nulls(json: Json): Json = json.asObject.map(fields =>
    Json.fromFields(fields.toVector.collect { case (key, value) if !value.isNull => key -> _without_nulls(value) }))
    .orElse(json.asArray.map(values => Json.fromValues(values.map(_without_nulls)))).getOrElse(json)
  private def _ready(session: Session, response: AiRecordResponse = _response()): Unit = {
    session.producer.respondWith(Consequence.success(Evidence.response(Evidence.ready)))
    session.ai.respondWith(Consequence.success(response))
  }
  private def _record(response: OperationResponse): Record = response match {
    case OperationResponse.RecordResponse(record) => record
    case other => fail(s"Expected public record: $other")
  }
  private def _result(response: OperationResponse): workbenchvalue.RegisterProposalResult = workbenchvalue.RegisterProposalResult.createC(_record(response)).TAKE
  private def _replace(fields: Vector[(String, Any)], key: String, replacement: Any): Vector[(String, Any)] =
    fields.map { case (`key`, _) => key -> replacement; case entry => entry }

  "Material extraction coordination" should {
    "use public controlled Lake and CNCF AI peers" which {
      "preserve the actual caller, authored alternative readings and page-three associations in one durable unreviewed Candidate" in {
        Given("a normal host-configured component with controlled canonical processed evidence and a public AiRunner peer")
        withSession(extractionPolicy = true, includeAi = true) { session =>
          _ready(session)
          When("an authenticated neutral consumer invokes the generated extraction command")
          val result = _result(session.execute("extractMaterial", _fields).TAKE)
          Then("one native proposal retains independent subjects and exact canonical support with no review decisions")
          result.created shouldBe true
          result.candidate.decisions shouldBe empty
          val target = result.candidate.structured.get
          val research = target.research.get
          research.subjects.map(_.id) shouldBe Vector("reading-1", "reading-2")
          research.subjects.flatMap(_.readings).map(x => (x.original, x.normalized)) shouldBe Vector("8650" -> Some("9650"), "R-7" -> Some("R-1"))
          research.supports.map(_.page) shouldBe Vector(3, 3)
          research.supports.map(_.visualRefs.map(_.id)).distinct shouldBe Vector(Vector("fixture:visual:apparatus-page-3"))
          research.supports.foreach(_.sourceObservation.id shouldBe Evidence.preparedMaterialId + "#sourceObservation")
          target.contexts.map(_.kind) should contain allOf ("extraction-profile-version", "ai.execution.provider", "ai.returned.model", "ai.execution.response_id", "ai.accounting.provider_request_id")
          target.contexts.map(_.kind) should not contain "secret"
          target.contexts.map(_.kind) should not contain "ai.execution.input_digest"
          target.contexts.exists(_.value.contains("must-not-persist")) shouldBe false
          session.producer.calls.map(_.request.operation) shouldBe Vector("getMaterialPreparation", "getMaterialPreparation")
          session.producer.calls.map(_.subject.subjectId).distinct shouldBe Vector(owner)
          session.ai.calls should have size 1
          val (request, context) = session.ai.calls.head
          request.requirement.provider shouldBe None
          request.requirement.model shouldBe None
          request.requirement.purpose shouldBe Some("structured-extraction")
          request.requirement.purposeRequired shouldBe true
          request.requirement.tools shouldBe empty
          request.prompt should include ("8650 / 9650")
          request.prompt should include ("fixture:visual:apparatus-page-3")
          SecuritySubject.current(using context).subjectId shouldBe owner
          val reopened = workbenchvalue.CandidateWorkResult.createC(_record(session.execute("getCandidateWork",
            Vector("id" -> result.candidate.id.print), service = "Candidate").TAKE)).TAKE
          reopened.candidate.structured shouldBe result.candidate.structured
          reopened.state shouldBe "Draft"
        }
      }

      "consume Lake's public JSON preparation wrapper through extraction and revalidate it under the same caller" in {
        Given("a controlled canonical preparation in the public Lake JSON wrapper and an authored AI response")
        withSession(extractionPolicy = true, includeAi = true) { session =>
          session.producer.respondWith(Consequence.success(OperationResponse.Json(Json.obj("preparation" -> Evidence.ready))))
          session.ai.respondWith(Consequence.success(_response()))
          When("the authenticated caller invokes the public extraction operation")
          val result = _result(session.execute("extractMaterial", _fields).TAKE)
          Then("a native unreviewed Candidate is created after the same caller re-reads the preparation")
          result.created shouldBe true
          result.candidate.decisions shouldBe empty
          result.candidate.structured.get.research.get.subjects.map(_.id) shouldBe Vector("reading-1", "reading-2")
          session.producer.calls.map(_.request.operation) shouldBe Vector("getMaterialPreparation", "getMaterialPreparation")
          session.producer.calls.map(_.subject.subjectId).distinct shouldBe Vector(owner)
          session.ai.calls should have size 1
          SecuritySubject.current(using session.ai.calls.head._2).subjectId shouldBe owner
        }
      }

      "preserve ordered statement, figure, diagram, table and graph subjects with generated interpretation explicitly distinguished" in {
        Given("controlled authored typed research subjects including synthetic table/graph order")
        val typed = StructuredCandidateTargetSpec.research().research.get.subjects
        val subjects = typed.map { subject =>
          val json = _without_nulls(io.circe.parser.parse(subject.toRecord().toJsonString).toOption.get)
          val unit = if (subject.kind.value == "table") "authored-table" else if (subject.kind.value == "graph") "authored-graph" else "apparatus-page-3"
          json.mapObject(fields => fields.remove("supportIds").add("unitIds", Json.arr(Json.fromString(unit)))
            .add("basis", Json.fromString("authorInterpretation")))
        }
        withSession(extractionPolicy = true, includeAi = true) { session =>
          _ready(session, _response(_output(subjects)))
          When("the public operation validates all independent interpretations before one write")
          val research = _result(session.execute("extractMaterial", _fields).TAKE).candidate.structured.get.research.get
          Then("subject order, basis, table cells and graph point coordinates survive normal Candidate validation")
          research.subjects.map(_.id) shouldBe typed.map(_.id)
          research.subjects.map(_.kind.value).distinct should contain allOf ("statement", "figure", "diagram", "table", "graph")
          research.subjects.flatMap(_.table) shouldBe typed.flatMap(_.table)
          research.subjects.flatMap(_.graph) shouldBe typed.flatMap(_.graph)
          research.subjects.map(_.basis.value).distinct shouldBe Vector("authorInterpretation")
        }
      }

      "retain matching-byte local observations with unknown source identity and absent provider provenance" in {
        Given("Lake's local matched-byte alternative, with unknown source identity/read stability and no external version")
        val observed = Json.obj("contentState" -> Json.fromString("matched"), "sourceIdentity" -> Json.fromString("unknown"),
          "readStability" -> Json.fromString("unknown"), "limitation" -> Json.fromString("Registered byte baseline matched; stable source identity remains unknown."))
        val source = Evidence.observation.mapObject(_.add("observation", observed))
        val prepared = Evidence.ready.mapObject(_.add("sourceObservation", source).add("completion",
          Evidence.completion.mapObject(_.add("sourceObservation", source))))
        withSession(extractionPolicy = true, includeAi = true) { session =>
          session.producer.respondWith(Consequence.success(Evidence.response(prepared)))
          session.ai.respondWith(Consequence.success(_response(observed = false)))
          When("extraction consumes the canonical local completion")
          val target = _result(session.execute("extractMaterial", _fields).TAKE).candidate.structured.get
          Then("source unknowns remain explicit while no provider snapshot, external revision or AI identity is invented")
          target.sources.head.sourceVersion shouldBe None
          target.contexts.find(_.kind == "canonical-source-observation").get.value shouldBe source.noSpaces
          target.contexts.map(_.kind) should not contain "ai.execution.provider"
          target.contexts.map(_.kind) should not contain "ai.returned.model"
          target.research.get.supports.foreach(_.sourceObservation.snapshotRef shouldBe None)
        }
      }
    }

    "fail before proposal persistence" which {
      "reject direct visual/PDF demand and malformed bounded profiles before Lake, AI or writes" in {
        Given("an otherwise configured public extraction route")
        withSession(extractionPolicy = true, includeAi = true) { session =>
          _ready(session)
          val before = session.candidates().TAKE
          val fields = Vector("image", "pdf", "other").map(kind => _replace(_fields, "inputKind", kind)) ++ Vector(
            _replace(_fields, "profile", _profile.mapObject(_.add("credentials", Json.fromString("unadmitted")))) )
          When("each unsupported representation or profile is submitted")
          val results = fields.map(input => session.execute("extractMaterial", input))
          Then("none reaches Lake or the runner and Candidate storage is unchanged")
          results.foreach(_ shouldBe a[Consequence.Failure[?]])
          session.producer.calls shouldBe empty
          session.ai.calls shouldBe empty
          session.candidates().TAKE shouldBe before
        }
      }

      "reject absent or unadmitted host policy, absent runner and execution failures without fabricating success" in {
        Given("normal host configurations with no policy or no AI binding")
        Vector((false, false), (true, false), (true, true)).foreach { case (policy, ai) =>
          withSession(extractionPolicy = policy, includeAi = ai) { session =>
            session.producer.respondWith(Consequence.success(Evidence.response(Evidence.ready)))
            val before = session.candidates().TAKE
            When("extraction cannot execute its admitted AI boundary")
            val failed = session.execute("extractMaterial", _fields)
            val denied = session.execute("extractMaterial", _replace(_fields, "model", "unadmitted-model"))
            Then("both failures leave native proposals unchanged")
            failed shouldBe a[Consequence.Failure[?]]
            denied shouldBe a[Consequence.Failure[?]]
            session.candidates().TAKE shouldBe before
          }
        }
      }

      "reject mismatched host purpose configuration before a public call" in {
        Given("an opted-in Workbench pair that differs from the explicit Textus AI purpose model")
        When("the normal component factory initializes")
        var called = false
        intercept[Throwable] {
          withSession(extractionPolicy = true, includeAi = true, purposeModel = "different-model") { session =>
            called = true
            session.execute("extractMaterial", _fields)
          }
        }
        Then("the component fails initialization before the operation or AI peer can be called")
        called shouldBe false
      }

      "preserve denied/changed Lake Conclusions and reject pending/imported/unverified or crossed preparation before AI" in {
        Given("owner failures and controlled nonready or inconsistent canonical envelopes")
        val unverified = Evidence.ready.mapObject(_.add("sourceObservation", Evidence.observation.mapObject(_.add("observation", Json.obj()))))
        val bad = Vector(Evidence.pending, Evidence.unavailable, unverified,
          Evidence.ready.mapObject(_.add("revision", Json.fromLong(3))),
          Evidence.ready.mapObject(_.add("preparedMaterialId", Json.fromString("other"))),
          Evidence.ready.mapObject(_.add("completion", Evidence.completion.mapObject(_.add("kind", Json.fromString("imported-analysis"))))),
          Evidence.ready.mapObject(_.add("completion", Evidence.completion.mapObject(_.add("units", Json.fromValues(
            Evidence.completion.hcursor.get[Vector[Json]]("units").toOption.get.reverse))))))
        val failures: Vector[Consequence[OperationResponse]] = Vector(Consequence.securityPermissionDenied("Controlled source denied"),
          Consequence.stateConflict("Controlled source changed")) ++ bad.map(json => Consequence.success(Evidence.response(json)))
        withSession(extractionPolicy = true, includeAi = true) { session =>
          val before = session.candidates().TAKE
          failures.foreach { response =>
            session.producer.respondWith(response)
            When("extraction asks the same canonical owner under the current caller")
            val failed = session.execute("extractMaterial", _fields)
            Then("it fails without runner use or proposal writes")
            failed shouldBe a[Consequence.Failure[?]]
          }
          session.ai.calls shouldBe empty
          session.candidates().TAKE shouldBe before
        }
      }

      "reject missing or non-object public JSON preparation before AI or proposal writes" in {
        Given("Lake JSON responses without a canonical preparation object")
        val wrappers = Vector(Json.obj(), Json.obj("preparation" -> Json.Null),
          Json.obj("preparation" -> Json.fromString("invalid")), Json.arr())
        withSession(extractionPolicy = true, includeAi = true) { session =>
          val before = session.candidates().TAKE
          wrappers.foreach { wrapper =>
            session.producer.respondWith(Consequence.success(OperationResponse.Json(wrapper)))
            When("the public extraction operation receives the malformed wrapper")
            val failed = session.execute("extractMaterial", _fields)
            Then("it fails closed before AI and persistence")
            failed shouldBe a[Consequence.Failure[?]]
          }
          session.ai.calls shouldBe empty
          session.candidates().TAKE shouldBe before
        }
      }

      "reject a changed public JSON preparation after inference" in {
        Given("a ready public JSON wrapper that changes on revalidation")
        val changed = Evidence.ready.mapObject(_.add("revision", Json.fromLong(3)))
        withSession(extractionPolicy = true, includeAi = true) { session =>
          session.producer.respondInOrder(Vector(
            Consequence.success(OperationResponse.Json(Json.obj("preparation" -> Evidence.ready))),
            Consequence.success(OperationResponse.Json(Json.obj("preparation" -> changed)))))
          session.ai.respondWith(Consequence.success(_response()))
          val before = session.candidates().TAKE
          When("the public extraction operation re-reads the preparation after controlled inference")
          val failed = session.execute("extractMaterial", _fields)
          Then("it fails without persisting a Candidate")
          failed shouldBe a[Consequence.Failure[?]]
          session.ai.calls should have size 1
          session.candidates().TAKE shouldBe before
        }
      }

      "reject malformed, crossed, invented source wording, unknown authority fields and inconsistent AI output before the first write" in {
        Given("controlled outputs that cannot satisfy the selected typed research target")
        val malformed = Vector(Json.obj(), _output(Vector(_subject("x", unit = "unselected"))),
          _output(Vector(_subject("x", original = "invented quotation"))),
          _output(Vector(_subject("x").mapObject(_.add("approved", Json.True)))),
          _output(Vector(_subject("x"), _subject("x"))),
          _output(Vector(_subject("x", kind = "table"))),
          _output(Vector(_subject("x").mapObject(_.add("supportIds", Json.arr(Json.fromString("forged")))))))
        withSession(extractionPolicy = true, includeAi = true) { session =>
          val before = session.candidates().TAKE
          malformed.foreach { output =>
            _ready(session, _response(output))
            When("AI returns this controlled malformed or crossed result")
            val failed = session.execute("extractMaterial", _fields)
            Then("normal Candidate validation never persists an invalid extraction")
            failed shouldBe a[Consequence.Failure[?]]
          }
          _ready(session, _response().copy(model = Some("different-model")))
          session.execute("extractMaterial", _fields) shouldBe a[Consequence.Failure[?]]
          session.candidates().TAKE shouldBe before
        }
      }

      "re-read the exact preparation after AI and reject stale or denied originals before any proposal write" in {
        Given("a canonical ready envelope whose incumbent changes or becomes inaccessible during generation")
        val changed = Evidence.ready.mapObject(_.add("revision", Json.fromLong(3)))
        Vector(Consequence.success(Evidence.response(changed)), Consequence.securityPermissionDenied[OperationResponse]("Controlled later denial")).foreach { later =>
          withSession(extractionPolicy = true, includeAi = true) { session =>
            _ready(session)
            session.producer.respondInOrder(Vector(Consequence.success(Evidence.response(Evidence.ready)), later))
            val before = session.candidates().TAKE
            When("AI returns after the canonical preparation is no longer the exact incumbent")
            val failed = session.execute("extractMaterial", _fields)
            Then("the operation reports failure without persisting a proposal")
            failed shouldBe a[Consequence.Failure[?]]
            session.ai.calls should have size 1
            session.candidates().TAKE shouldBe before
          }
        }
      }
    }

    "use native proposal correspondence for resends" which {
      "resolve the Curator exact key from consumer and owner scopes under the same authenticated principal" in {
        Given("the Curator failure's exact key and caller, native detached optimistic Candidate storage, and controlled authored extraction peers")
        val producerref = "jp.go.nict.HeritageCurator/heritage-research-v1"
        val proposalid = "subjects-1"
        val caller = Some("controlled-session")
        val fields = _replace(_replace(_fields, "producerRef", producerref), "proposalId", proposalid)
        val keys = Vector[(String, Any)]("producerRef" -> producerref, "proposalId" -> proposalid)
        withSession(extractionPolicy = true, includeAi = true, consumerScope = true) { session =>
          _ready(session)
          When("the consumer extracts, reopens by id and queries the exact key through both public Workbench scope routes")
          val first = _result(session.execute("extractMaterial", fields, sessionId = caller).TAKE)
          val reopened = workbenchvalue.CandidateWorkResult.createC(_record(session.execute("getCandidateWork",
            Vector("id" -> first.candidate.id.print), sessionId = caller, service = "Candidate").TAKE)).TAKE
          val consumercontext = session.context(caller).TAKE
          val ownercontext = session.context(caller, ownerScope = true).TAKE
          val request = session.request("findCandidateByProposal", keys, service = "Candidate")
          val consumerresponse = session.subsystem.executeOperationResponseInChildContext(request, consumercontext)
          val ownerresponse = session.subsystem.executeOperationResponseInChildContext(request, ownercontext)
          val consumerresult = consumerresponse.flatMap(response => workbenchvalue.FindCandidateByProposalResult.createC(_record(response)))
          val ownerresult = ownerresponse.flatMap(response => workbenchvalue.FindCandidateByProposalResult.createC(_record(response)))
          Then("both read-only exact-key routes return the same persisted typed target rather than losing correspondence after id reopen")
          withClue(s"HC3-02 producerRef=$producerref; proposalId=$proposalid; expectedId=${first.candidate.id.print}; registeredProducer=${first.candidate.producerRef}; registeredProposal=${first.candidate.proposalId}; reopenedProducer=${reopened.candidate.producerRef}; reopenedProposal=${reopened.candidate.proposalId}; consumerPrincipal=${SecuritySubject.current(using consumercontext).subjectId}; ownerPrincipal=${SecuritySubject.current(using ownercontext).subjectId}; consumerResponse=$consumerresponse; ownerResponse=$ownerresponse; consumerDecoded=$consumerresult; ownerDecoded=$ownerresult: ") {
            first.created shouldBe true
            first.candidate.producerRef.map(_.value) shouldBe Some(producerref)
            first.candidate.proposalId.map(_.value) shouldBe Some(proposalid)
            reopened.candidate.producerRef shouldBe first.candidate.producerRef
            reopened.candidate.proposalId shouldBe first.candidate.proposalId
            reopened.candidate.structured shouldBe first.candidate.structured
            reopened.state shouldBe "Draft"
            SecuritySubject.current(using consumercontext).subjectId shouldBe "heritage-controlled-owner"
            SecuritySubject.current(using ownercontext).subjectId shouldBe "heritage-controlled-owner"
            consumerresult.isSuccess shouldBe true
            ownerresult.isSuccess shouldBe true
            consumerresult.TAKE.candidate.map(_.id) shouldBe Some(first.candidate.id)
            ownerresult.TAKE.candidate.map(_.id) shouldBe Some(first.candidate.id)
            consumerresult.TAKE.candidate.flatMap(_.structured) shouldBe first.candidate.structured
            ownerresult.TAKE.candidate.flatMap(_.structured) shouldBe first.candidate.structured
          }
          When("the same consumer queries an absent key, resends extraction and resends the retained original proposal")
          val absent = workbenchvalue.FindCandidateByProposalResult.createC(_record(session.execute("findCandidateByProposal",
            _replace(keys, "proposalId", "subjects-absent"), sessionId = caller, service = "Candidate").TAKE)).TAKE
          val repeated = _result(session.execute("extractMaterial", fields, sessionId = caller).TAKE)
          val registered = _result(session.execute("registerProposal",
            Vector("proposalJson" -> first.candidate.originalProposal.get.value), sessionId = caller, service = "Candidate").TAKE)
          Then("absence stays absent and both reentries retain one unreviewed incumbent without another AI invocation")
          absent.candidate shouldBe None
          Vector(repeated, registered).foreach { result =>
            result.created shouldBe false
            result.candidate.id shouldBe first.candidate.id
            result.candidate.originalProposal shouldBe first.candidate.originalProposal
            result.candidate.structured shouldBe first.candidate.structured
            result.candidate.decisions shouldBe empty
          }
          session.ai.calls should have size 1
          session.producer.calls.map(_.subject.subjectId).distinct shouldBe Vector("heritage-controlled-owner")
          SecuritySubject.current(using session.ai.calls.head._2).subjectId shouldBe "heritage-controlled-owner"
        }
      }

      "return the durable incumbent without another AI call and reject changed intent under the same key" in {
        Given("one successfully persisted unreviewed extraction, whose response could have been lost")
        withSession(extractionPolicy = true, includeAi = true) { session =>
          _ready(session)
          val first = _result(session.execute("extractMaterial", _fields).TAKE)
          When("the consumer reopens by proposal key and explicitly resends the same selection")
          val found = workbenchvalue.FindCandidateByProposalResult.createC(_record(session.execute("findCandidateByProposal",
            Vector("producerRef" -> "fixture:neutral-consumer", "proposalId" -> "fixture:extract-1"), service = "Candidate").TAKE)).TAKE
          val repeated = _result(session.execute("extractMaterial", _fields).TAKE)
          val changed = session.execute("extractMaterial", _replace(_fields, "profile", _profile.mapObject(_.add("version", Json.fromString("2")))))
          Then("native lookup returns the one Candidate and same-key changed intent cannot overwrite it")
          found.candidate.get.id shouldBe first.candidate.id
          repeated.candidate.id shouldBe first.candidate.id
          repeated.created shouldBe false
          changed shouldBe a[Consequence.Failure[?]]
          session.ai.calls should have size 1
        }
      }

      "reject a different incumbent registered after the initial lookup" in {
        Given("an empty proposal key and a controlled peer that registers another intent during generation")
        withSession(extractionPolicy = true, includeAi = true) { session =>
          _ready(session)
          val changed = _replace(_fields, "profile", _profile.mapObject(_.add("version", Json.fromString("2"))))
          var incumbent: Option[workbenchvalue.RegisterProposalResult] = None
          session.ai.beforeResponse(() => { incumbent = Some(_result(session.execute("extractMaterial", changed).TAKE)) })
          When("the original extraction reaches registration after the other intent")
          val result = session.execute("extractMaterial", _fields)
          Then("it fails while the independently registered incumbent remains retained")
          result shouldBe a[Consequence.Failure[?]]
          val found = workbenchvalue.FindCandidateByProposalResult.createC(_record(session.execute("findCandidateByProposal",
            Vector("producerRef" -> "fixture:neutral-consumer", "proposalId" -> "fixture:extract-1"), service = "Candidate").TAKE)).TAKE
          found.candidate.get.id shouldBe incumbent.get.candidate.id
        }
      }

      "preserve canonical order for generated nonempty selected subsequences as a property" in {
        Given("generated nonempty selections in canonical order")
        val selections = Gen.someOf(_units).map(chosen => _units.filter(chosen.contains)).suchThat(_.nonEmpty)
        val property = Prop.forAll(selections) { ids =>
          val fields = _replace(_fields, "unitIds", Json.fromValues(ids.map(Json.fromString)))
          When("the public selection vocabulary is interpreted without allocating evidence")
          val selected = impl.MaterialExtractionWork.select("fixture:p", "fixture:q", Evidence.preparedMaterialId, 2,
            fields.find(_._1 == "unitIds").get._2.asInstanceOf[Json], _profile, "fixture", "authored-model", "prepared-text").TAKE
          val prepared = impl.MaterialExtractionWork.prepare(selected, Evidence.ready).TAKE
          Then("the selected textual input retains the canonical unit order exactly")
          val impl.MaterialExtractionWork.Input.PreparedText(observations) = prepared.input
          observations.map(_.unitId) shouldBe ids
          true
        }
        Test.check(Test.Parameters.default.withMinSuccessfulTests(30), property).passed shouldBe true
      }
    }
  }
}
