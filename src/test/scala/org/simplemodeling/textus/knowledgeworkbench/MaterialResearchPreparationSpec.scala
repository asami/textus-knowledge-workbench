package org.simplemodeling.textus.knowledgeworkbench

import io.circe.Json
import org.goldenport.Consequence
import org.goldenport.protocol.operation.OperationResponse
import org.scalacheck.{Gen, Prop, Test}
import org.scalatest.GivenWhenThen
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import org.simplemodeling.textus.knowledgeworkbench.impl.MaterialResearchPreparation

/* Generated Workbench operations against a controlled public Lake peer.
 * No live processor, report-414, CAR activation or Information evidence is claimed.
 * @since   Nov. 27, 2026
 * @version Dec. 26, 2026
 */
final class MaterialResearchPreparationSpec extends AnyWordSpec with Matchers with GivenWhenThen {
  import MaterialWorkFixture.*
  import MaterialWorkFixture.{ResearchPreparation as Evidence}

  "Material research preparation" should {
    "coordinate the fixed canonical owner" which {
      "preserve ordered page-three apparatus, table and graph selections and the native caller" in {
        Given("a domain-neutral consumer and a controlled Lake pending response for portable authored units")
        withSession() { session =>
          val expected = Evidence.response(Evidence.pending)
          session.producer.respondWith(Consequence.success(expected))
          val consumer = new NeutralConsumer(session)
          When("the authenticated caller requests its exact ordered selection")
          val result = consumer.prepareMaterial(Evidence.requestId, Evidence.selection).TAKE
          Then("the sole fixed Lake request and unchanged response retain the actual caller and every requested location")
          result should be theSameInstanceAs expected
          session.producer.calls should have size 1
          val captured = session.producer.calls.head
          captured.request.component shouldBe Some(producerName)
          captured.request.service shouldBe Some("Material")
          captured.request.operation shouldBe "prepareMaterial"
          captured.request.properties.map(property => property.name -> property.value).toMap shouldBe Evidence.fields().toMap
          captured.subject.subjectId shouldBe owner
          captured.context.observability.traceId shouldBe session.contexts.last.observability.traceId
          captured.context.observability.correlationId shouldBe session.contexts.last.observability.correlationId
          captured.context.security should be theSameInstanceAs session.contexts.last.security
          _preparation(result).hcursor.downField("selection").get[Vector[Json]]("locations").toOption shouldBe Some(Evidence.locations)
          _preparation(result).hcursor.get[Boolean]("ready").toOption shouldBe Some(false)
        }
      }

      "reopen and explicitly complete only the retained owner reference without selecting a privileged caller" in {
        Given("an owner-issued reference and separately authored controlled completion evidence")
        withSession() { session =>
          val consumer = new NeutralConsumer(session)
          session.producer.respondWith(Consequence.success(Evidence.response(Evidence.ready)))
          When("the caller explicitly submits completion and then reopens the same reference")
          val completed = consumer.completeMaterialPreparation(Evidence.preparedMaterialId, 1L, Evidence.completion).TAKE
          val reopened = consumer.getMaterialPreparation(Evidence.preparedMaterialId).TAKE
          Then("exact selectors, evidence and revision reach Lake under that caller; Lake supplies the response")
          _preparation(completed) shouldBe Evidence.ready
          _preparation(reopened) shouldBe Evidence.ready
          session.producer.calls.map(_.request.operation) shouldBe Vector("completeMaterialPreparation", "getMaterialPreparation")
          session.producer.calls.head.request.properties.map(property => property.name -> property.value).toMap shouldBe Map(
            "preparedMaterialId" -> Evidence.preparedMaterialId, "revision" -> 1L, "completion" -> Evidence.completion)
          session.producer.calls.last.request.properties.map(property => property.name -> property.value).toMap shouldBe
            Map("preparedMaterialId" -> Evidence.preparedMaterialId)
          session.producer.calls.map(_.subject.subjectId).distinct shouldBe Vector(owner)
        }
      }

      "run one retained preparation as the caller and preserve the Lake result" in {
        Given("a controlled Lake completion for the exact retained preparation")
        withSession() { session =>
          val expected = Evidence.response(Evidence.ready)
          session.producer.respondWith(Consequence.success(expected))
          val fields = Vector("preparedMaterialId" -> Evidence.preparedMaterialId, "revision" -> 7L)
          When("the caller requests execution of that revision")
          val result = session.execute("runMaterialPreparation", fields)
          Then("Lake receives precisely one command with the unchanged caller and revision")
          result.TAKE should be theSameInstanceAs expected
          session.producer.calls.map(_.request.operation) shouldBe Vector("runMaterialPreparation")
          val captured = session.producer.calls.head
          captured.request.properties.map(property => property.name -> property.value) shouldBe fields.toList
          captured.subject.subjectId shouldBe owner
          captured.context.security should be theSameInstanceAs session.contexts.last.security
        }
      }

      "reject anonymous execution and retain the Lake failure for an authenticated caller" in {
        Given("a controlled Lake denial for a caller lacking processor authority")
        withSession() { session =>
          val denied = Consequence.securityPermissionDenied[OperationResponse]("Controlled processor denial")
          session.producer.respondWith(denied)
          val fields = Vector("preparedMaterialId" -> Evidence.preparedMaterialId, "revision" -> 7L)
          When("an anonymous request and the ordinary caller request execution")
          val anonymous = session.execute("runMaterialPreparation", fields, sessionId = None)
          val authenticated = session.execute("runMaterialPreparation", fields)
          Then("only the authenticated request reaches Lake and the denial remains unchanged")
          anonymous shouldBe a[Consequence.Failure[?]]
          authenticated shouldBe denied
          session.producer.calls.map(_.request.operation) shouldBe Vector("runMaterialPreparation")
        }
      }

      "reject anonymous preparation before dispatching any owner operation" in {
        Given("a generated public request without an authenticated caller")
        withSession() { session =>
          When("preparation is requested anonymously")
          val result = session.execute("prepareMaterial", Evidence.fields(), sessionId = None)
          Then("no processing request reaches Lake")
          result shouldBe a[Consequence.Failure[?]]
          session.producer.calls shouldBe empty
        }
      }
    }

    "observe selected material resources without altering their order" in {
      Given("a controlled Lake response and two requested original resource IDs")
      withSession() { session =>
        val resources = Vector("original-b", "original-a")
        val observed = OperationResponse(org.goldenport.record.Record.data("materialRef" -> "urn:fixture:material"))
        session.producer.respondWith(Consequence.success(observed))
        When("the original caller asks Workbench for resource observations")
        val result = session.execute("observeMaterial",
          Vector("materialRef" -> "urn:fixture:material", "evidenceResourceIds" -> resources))
        Then("the exact Material observation request reaches Lake in the retained caller context")
        result.TAKE should be theSameInstanceAs observed
        session.producer.calls.map(_.request.operation) shouldBe Vector("getMaterial")
        val captured = session.producer.calls.head
        captured.request.properties.map(property => property.name -> property.value) shouldBe
          List("materialRef" -> "urn:fixture:material", "evidenceResourceIds" -> resources)
        captured.context.security should be theSameInstanceAs session.contexts.last.security
      }
    }

    "admit explicit requested geometry" which {
      "reject empty or duplicate units, invalid physical pages, regions, orientation and schema fields before dispatch" in {
        Given("malformed selections that cannot denote the accepted located-selection vocabulary")
        val location = Evidence.locations.head
        val region = location.hcursor.downField("region").focus.get
        val badregions = Vector(
          region.mapObject(_.add("x", Json.fromInt(-1))), region.mapObject(_.add("width", Json.fromInt(0))),
          region.mapObject(_.add("height", Json.fromInt(2))), region.mapObject(_.add("rotation", Json.fromInt(45))),
          region.mapObject(_.add("origin", Json.fromString("bottom-left"))))
        val badlocations = Vector(location.mapObject(_.add("page", Json.fromInt(0))),
          location.mapObject(_.add("kind", Json.fromString("unknown"))),
          location.mapObject(_.add("pageLabel", Json.Null))) ++ badregions.map(value => location.mapObject(_.add("region", value)))
        val selections = badlocations.map(value => _locations(Vector(value))) ++ Vector(
          _locations(Vector.empty), _locations(Vector(location, location)),
          Evidence.selection.mapObject(_.add("pageCount", Json.fromInt(3))))
        withSession() { session =>
          When("each invalid selection is requested through the public Workbench operation")
          val results = selections.map(selected => session.execute("prepareMaterial", Evidence.fields(selected)))
          Then("every selection fails without source reads or preparation allocation")
          results.foreach(_ shouldBe a[Consequence.Failure[?]])
          session.producer.calls shouldBe empty
        }
      }

      "preserve valid ordered repeated pages and optional labels and regions as a property" in {
        Given("generated one-based requested pages and finite normalized top-left geometry")
        val generator = for {
          page <- Gen.choose(1, 10000)
          x <- Gen.choose(0, 40)
          y <- Gen.choose(0, 40)
          rotation <- Gen.oneOf(0, 90, 180, 270)
        } yield (page, x, y, rotation)
        val property = Prop.forAll(generator) { case (page, x, y, rotation) =>
          val region = Json.obj("x" -> Json.fromBigDecimal(BigDecimal(x) / 100),
            "y" -> Json.fromBigDecimal(BigDecimal(y) / 100), "width" -> Json.fromBigDecimal(BigDecimal("0.5")),
            "height" -> Json.fromBigDecimal(BigDecimal("0.5")), "origin" -> Json.fromString("top-left"),
            "rotation" -> Json.fromInt(rotation))
          val first = Evidence.location("first", "figure", page).mapObject(_.add("region", region).remove("pageLabel"))
          val second = Evidence.location("second", "text", page).mapObject(_.remove("region"))
          val selected = _locations(Vector(first, second))
          When("the request vocabulary admits geometry independently of an unobserved actual upper page bound")
          val admitted = MaterialResearchPreparation.validateRequest(Evidence.requestId, selected)
          Then("valid requested geometry is accepted unchanged; Lake still owns measured page bounds")
          admitted shouldBe a[Consequence.Success[?]]
          selected.hcursor.get[Vector[Json]]("locations").toOption shouldBe Some(Vector(first, second))
          true
        }
        Test.check(Test.Parameters.default.withMinSuccessfulTests(100), property).passed shouldBe true
      }

      "reject out-of-page geometry as a property" in {
        Given("generated normalized coordinates whose width exceeds the page")
        val property = Prop.forAll(Gen.choose(1, 100)) { excess =>
          val invalid = Evidence.locations.head.mapObject(_.add("region", Json.obj(
            "x" -> Json.fromBigDecimal(BigDecimal("0.5")), "y" -> Json.fromInt(0),
            "width" -> Json.fromBigDecimal(BigDecimal("0.5") + BigDecimal(excess) / 100),
            "height" -> Json.fromInt(1), "origin" -> Json.fromString("top-left"), "rotation" -> Json.fromInt(0))))
          When("an explicitly requested rectangle leaves the rendered page")
          val result = MaterialResearchPreparation.validateSelection(_locations(Vector(invalid)))
          Then("the geometry is invalid")
          result shouldBe a[Consequence.Failure[?]]
          true
        }
        Test.check(Test.Parameters.default.withMinSuccessfulTests(100), property).passed shouldBe true
      }
    }

    "retain returned evidence and truthful readiness" which {
      "retain actual optional provenance absence and discrepant OCR readings without reviewing or admitting them" in {
        Given("controlled ready evidence with separate units, visual/derived references, captions, context and unreviewed OCR")
        withSession() { session =>
          val expected = Evidence.response(Evidence.ready)
          session.producer.respondWith(Consequence.success(expected))
          When("Workbench receives the canonical completed preparation")
          val result = session.execute("prepareMaterial", Evidence.fields()).TAKE
          Then("the exact producer record, original correspondence and unknown processor provenance survive")
          result should be theSameInstanceAs expected
          val prepared = _preparation(result)
          prepared shouldBe Evidence.ready
          val completion = prepared.hcursor.downField("completion")
          completion.downField("provenance").focus shouldBe None
          val units = completion.get[Vector[Json]]("units").toOption.get
          units.map(_.hcursor.downField("location").focus.get) shouldBe Evidence.locations
          units.foreach { unit =>
            unit.hcursor.get[Vector[Json]]("ocrReadings").toOption.get.map(_.hcursor.get[String]("uncertainty").toOption.get) shouldBe Vector("unreviewed", "unreviewed")
          }
          prepared.hcursor.downField("approved").focus shouldBe None
          prepared.hcursor.downField("informationId").focus shouldBe None
          session.producer.calls.map(_.request.operation) shouldBe Vector("prepareMaterial")
        }
      }

      "keep unavailable and pending distinct from processing success without inventing a source version or run" in {
        Given("canonical unavailable and pending records with unknown source version")
        val unversioned = Evidence.unavailable.mapObject(_.add("sourceObservation", Evidence.observation.mapObject(
          _.add("observation", Json.obj("retrievalState" -> Json.fromString("unverified"))))))
        withSession() { session =>
          Vector(unversioned, Evidence.pending).foreach { record =>
            session.producer.respondWith(Consequence.success(Evidence.response(record)))
            When("Workbench receives the owner's actual readiness state")
            val prepared = _preparation(session.execute("prepareMaterial", Evidence.fields()).TAKE)
            Then("it forwards that state without producing processing or provenance evidence")
            prepared shouldBe record
            prepared.hcursor.get[Boolean]("ready").toOption shouldBe Some(false)
            prepared.hcursor.downField("completion").focus shouldBe None
          }
          unversioned.hcursor.downField("processingRunId").focus shouldBe None
          unversioned.hcursor.downField("sourceObservation").downField("observation").downField("revision").focus shouldBe None
        }
      }

      "leave imported analysis, raw inspection and preview explicitly nonready" in {
        Given("controlled Lake nonready completions for each nonprocessing origin")
        withSession() { session =>
          Vector("imported-analysis", "raw-inspection", "preview").foreach { kind =>
            val completion = Evidence.completion.mapObject(_.add("kind", Json.fromString(kind))
              .add("state", Json.fromString("unavailable")).add("units", Json.arr())
              .add("reason", Json.fromString("not-processed")))
            val record = Evidence.pending.mapObject(_.add("state", Json.fromString("unavailable"))
              .add("completion", completion))
            session.producer.respondWith(Consequence.success(Evidence.response(record)))
            When("the caller reopens this historical nonready outcome")
            val prepared = _preparation(session.execute("getMaterialPreparation", Vector("preparedMaterialId" -> Evidence.preparedMaterialId)).TAKE)
            Then("origin and false readiness survive unchanged")
            prepared shouldBe record
            prepared.hcursor.get[Boolean]("ready").toOption shouldBe Some(false)
          }
        }
      }
    }

    "preserve owner failures and existing work" which {
      "propagate denied, missing, changed, unavailable, unsupported and measured-page-bound failures without retry or fallback" in {
        Given("the exact structured Lake Conclusions from original authorization, observation and processing admission")
        val failures: Vector[Consequence[OperationResponse]] = Vector(
          Consequence.securityPermissionDenied("Controlled original denial"),
          Consequence.resourceNotFound("Controlled original missing"),
          Consequence.operationConflict("materialPreparation", Vector(org.goldenport.observation.Descriptor.Facet.Reason("original-changed"))),
          Consequence.serviceUnavailable("Controlled processing unavailable"),
          Consequence.argumentInvalid("Controlled unsupported media"),
          Consequence.argumentInvalid("Controlled selection exceeds actual page count"))
        withSession() { session =>
          failures.foreach { failure =>
            session.producer.respondWith(failure)
            val before = session.producer.calls.size
            When("prepare, get and completion each receive the owning failure")
            val results = Vector(session.execute("prepareMaterial", Evidence.fields()),
              session.execute("getMaterialPreparation", Vector("preparedMaterialId" -> Evidence.preparedMaterialId)),
              session.execute("completeMaterialPreparation", Vector("preparedMaterialId" -> Evidence.preparedMaterialId,
                "revision" -> 1L, "completion" -> Evidence.completion)))
            Then("the original Conclusions return once per explicit operation without another source path")
            results.foreach(_ shouldBe failure)
            session.producer.calls.size shouldBe before + 3
          }
        }
      }

      "fail explicitly when the owning Lake component is unavailable" in {
        Given("an admitted Workbench subsystem without its Lake component")
        withSession(includeProducer = false) { session =>
          When("the caller requests preparation")
          val result = session.execute("prepareMaterial", Evidence.fields())
          Then("absence cannot become preparation success")
          result shouldBe a[Consequence.Failure[?]]
          session.producer.calls shouldBe empty
        }
      }

      "preserve the original response and Candidate state alongside existing Material operation definitions" in {
        Given("existing Material reads and Candidate work before any preparation request")
        withSession() { session =>
          val before = session.candidates().TAKE
          val original = session.execute("readOriginal", Vector("materialRef" -> materialRef, "resourceId" -> resourceId)).TAKE
          val originalbytes = _bytes(original)
          val definitions = session.component.operationDefinitions.map(_.name)
          When("the user requests preparation with no admitted processing capability")
          val prepared = session.execute("prepareMaterial", Evidence.fields()).TAKE
          val after = session.candidates().TAKE
          val reread = session.execute("readOriginal", Vector("materialRef" -> materialRef, "resourceId" -> resourceId)).TAKE
          Then("the same original and Candidate state remain and the existing protocol is preserved")
          _preparation(prepared) shouldBe Evidence.unavailable
          reread should be theSameInstanceAs original
          _bytes(reread) shouldBe originalbytes
          originalbytes shouldBe bytes
          after shouldBe before
          session.component.operationDefinitions.map(_.name) shouldBe definitions
          definitions should contain allOf ("searchMaterials", "inspectMaterial", "readOriginal", "previewWorkbook", "registerCandidate", "listCandidates")
          session.producer.calls.map(_.request.operation) shouldBe Vector("readOriginal", "prepareMaterial", "readOriginal")
        }
      }
    }
  }

  private def _bytes(response: OperationResponse): Vector[Byte] = response match {
    case OperationResponse.Http(binary) => scala.util.Using.resource(
      binary.bag.asInstanceOf[org.goldenport.bag.BinaryBag].openInputStream())(_.readAllBytes().toVector)
    case other => fail(s"Expected original binary response: $other")
  }

  private def _locations(locations: Vector[Json]): Json = Evidence.selection.mapObject(_.add("locations", Json.fromValues(locations)))

  private def _preparation(response: OperationResponse): Json = response match {
    case OperationResponse.RecordResponse(record) => record.getAny("preparation").collect { case value: Json => value }
      .getOrElse(fail("Expected canonical preparation JSON"))
    case other => fail(s"Expected a preparation record: $other")
  }
}
