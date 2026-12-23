package org.simplemodeling.textus.knowledgeworkbench

import java.nio.file.{Files, Path}
import java.time.Instant
import org.goldenport.Consequence
import org.goldenport.cncf.bootstrap.{BootstrapConfig, CncfBootstrap, CncfHandle}
import org.goldenport.cncf.cli.RunMode
import org.goldenport.cncf.entity.EntityRevisionCarrier
import org.goldenport.cncf.subsystem.Subsystem
import org.goldenport.protocol.{Property, Request}
import org.goldenport.protocol.operation.OperationResponse
import org.goldenport.record.Record
import org.simplemodeling.model.datatype.EntityRevision
import org.simplemodeling.textus.knowledgeworkbench.{datatype, value as workbenchvalue}
import org.simplemodeling.textus.knowledgeworkbench.impl.CandidateFormation
import org.scalacheck.{Gen, Prop, Test}
import org.scalatest.GivenWhenThen
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

/*
 * @since   Oct. 27, 2026
 *  version Oct. 28, 2026
 *  version Nov. 28, 2026
 * @version Dec. 21, 2026
 */
final class CandidateFormationSpec extends AnyWordSpec with Matchers with GivenWhenThen {
  "Candidate formation and decisions" should {
    "target identity and supplied evidence" which {
      "retain the same target across native Review and Approve revisions for both producer fixtures" in {
        Vector("tkl-prepared.json", "editing-studio-unprepared.json").foreach { fixture =>
          Given(s"a persisted $fixture, with source limitations retained and explicit reviewed evidence")
          _with_runtime { subsystem =>
            val first = _register(subsystem, fixture)
            val initial = _get(subsystem, first.id.print)
            val ready = _edit(subsystem, initial, "Human corrected content", _evidence("1"))

            When("a human explicitly requests Review then Approve using each observed native revision")
            val reviewed = _decide(subsystem, ready, "review")
            val approved = _decide(subsystem, reviewed, "approve")

            Then("the exact reviewed target survives both revision advances without source or provenance replacement")
            initial.state shouldBe "Draft"
            initial.approvalValid shouldBe false
            reviewed.state shouldBe "Reviewing"
            approved.state shouldBe "Approved"
            approved.approvalValid shouldBe true
            reviewed.revision should be > ready.revision
            approved.revision should be > reviewed.revision
            approved.target shouldBe reviewed.target
            approved.candidate.decisions.takeRight(2).map(_.target) shouldBe Vector(reviewed.target.get, reviewed.target.get)
            approved.candidate.decisions.map(_.actor).distinct shouldBe Vector("workbench-assembly-spec-user")
            approved.candidate.decisions.foreach(event => Instant.parse(event.occurredAt).toEpochMilli should be > 0L)
            approved.candidate.originalProposal shouldBe first.originalProposal
            approved.candidate.preparedMaterialRefs shouldBe first.preparedMaterialRefs
            approved.candidate.sourceRunRef shouldBe first.sourceRunRef
            approved.candidate.sourceContextRef shouldBe first.sourceContextRef
            approved.candidate.preparationState shouldBe first.preparationState
            When("the original producer proposal is sequentially resent after approval")
            val resend = _register(subsystem, fixture)

            Then("resend preserves the current complete Candidate and its human decisions")
            resend.toRecord() shouldBe approved.candidate.toRecord()
          }
        }
      }

      "keep unavailable evidence unapproved while allowing Hold and Reject" in {
        Given("an unprepared captured proposal with unverified evidence and unknown stable version")
        _with_runtime { subsystem =>
          val original = _register(subsystem, "editing-studio-unprepared.json")
          val current = _get(subsystem, original.id.print)

          When("Review/Approve are requested before evidence is ready, then Hold and Reject are explicit")
          val review = _decision_call(subsystem, current, "review")
          val approve = _decision_call(subsystem, current, "approve")
          val held = _decide(subsystem, current, "hold")
          val rejected = _decide(subsystem, held, "reject")

          Then("invalid decisions write nothing, limitations remain, and neither transfer nor rejection grants approval")
          review shouldBe a[Consequence.Failure[?]]
          approve shouldBe a[Consequence.Failure[?]]
          held.candidate.decisions.map(_.decision.value) shouldBe Vector("hold")
          rejected.state shouldBe "Rejected"
          rejected.approvalValid shouldBe false
          rejected.candidate.evidenceRefs shouldBe original.evidenceRefs
          rejected.candidate.decisions.map(_.reason.value) shouldBe Vector("Human decision", "Human decision")
        }
      }

    }

    "human decision lifecycle" which {
      "resume Hold and require explicit reopening of Reject" in {
        Given("a ready Candidate with retained native decision history")
        _with_runtime { subsystem =>
          val initial = _get(subsystem, _register(subsystem, "tkl-prepared.json").id.print)
          val held = _decide(subsystem, initial, "hold")

          When("Hold resumes Review, Reject refuses Review, and an explicit same-target edit reopens it")
          val reviewed = _decide(subsystem, held, "review")
          val rejected = _decide(subsystem, reviewed, "reject")
          val denied = _decision_call(subsystem, rejected, "review")
          val reopened = _edit(subsystem, rejected, rejected.target.get.content.value, rejected.candidate.evidenceRefs)
          val renewed = _decide(subsystem, reopened, "review")

          Then("reopening is recorded and renewed Review is required instead of reviving the previous decision")
          denied shouldBe a[Consequence.Failure[?]]
          reopened.state shouldBe "Draft"
          reopened.revision should be > rejected.revision
          reopened.candidate.decisions.map(_.decision.value) shouldBe Vector("hold", "review", "reject", "edit")
          renewed.state shouldBe "Reviewing"
          renewed.approvalValid shouldBe false
        }
      }

      "invalidate changed targets and never resurrect approval when old content is restored" in {
        Given("a human-approved target in the native datastore")
        _with_runtime { subsystem =>
          val initial = _get(subsystem, _register(subsystem, "tkl-prepared.json").id.print)
          val approved = _decide(subsystem, _decide(subsystem, initial, "review"), "approve")

          When("an identical edit is followed by a changed edit and a return to the old content")
          val same = _edit(subsystem, approved, approved.target.get.content.value, approved.candidate.evidenceRefs)
          val changed = _edit(subsystem, same, "Changed human content", same.candidate.evidenceRefs)
          val reverted = _edit(subsystem, changed, approved.target.get.content.value, approved.candidate.evidenceRefs)

          Then("the no-op preserves revision while both actual edits invalidate approval and retain prior events")
          same.toRecord() shouldBe approved.toRecord()
          changed.state shouldBe "Draft"
          reverted.target shouldBe approved.target
          reverted.state shouldBe "Draft"
          reverted.approvalValid shouldBe false
          reverted.candidate.decisions.map(_.decision.value) shouldBe Vector("review", "approve", "edit", "edit")
          When("approval is requested again without renewing Review")
          val unreviewed = _decision_call(subsystem, reverted, "approve")

          Then("the old approval cannot authorize the reverted target")
          unreviewed shouldBe a[Consequence.Failure[?]]
        }
      }

      "reject stale revisions, invalid evidence, blank reasons and direct edit decisions without writing" in {
        Given("a ready Candidate and a newer independently observed native revision")
        _with_runtime { subsystem =>
          val initial = _get(subsystem, _register(subsystem, "tkl-prepared.json").id.print)
          val reviewed = _decide(subsystem, initial, "review")
          val before = _get(subsystem, initial.candidate.id.print)

          When("stale writes and invalid replacements attempt to mutate the Candidate")
          val stale = _decision_call(subsystem, initial, "hold")
          val staleedit = _call(subsystem, "editCandidateWork", _edit_properties(initial, "Stale content", _evidence("2"))*)
          val empty = _call(subsystem, "editCandidateWork", _edit_properties(reviewed, "Valid content", Vector.empty)*)
          val reason = _call(subsystem, "decideCandidateWork", "id" -> before.candidate.id.print,
            "expectedRevision" -> before.revision, "decision" -> "approve", "reason" -> " ")
          val directedit = _decision_call(subsystem, before, "edit")

          Then("every attempt fails and all native content, history and revision remain exact")
          Vector(stale, staleedit, empty, reason, directedit).foreach(_ shouldBe a[Consequence.Failure[?]])
          _get(subsystem, before.candidate.id.print).toRecord() shouldBe before.toRecord()
        }
      }

    }

    "persistence and complete target invalidation" which {
      "invalidate approval for each structured dimension while preserving omitted old-client data" in {
        Given("approved work containing the complete structured target")
        _with_runtime { subsystem =>
          val initial = _get(subsystem, _register(subsystem, "tkl-prepared.json").id.print)
          val structure = StructuredCandidateTargetSpec.sample(" original ")
          val properties = _edit_properties(initial, initial.target.get.content.value, initial.candidate.evidenceRefs) :+
            ("structured" -> structure.toRecord())
          val edited = _success(workbenchvalue.CandidateWorkResult.createC(_execute(subsystem, "editCandidateWork", properties*)))
          val approved = _decide(subsystem, _decide(subsystem, edited, "review"), "approve")
          val snapshot = EntityRevisionCarrier(approved.candidate, _success(EntityRevision.createC(approved.revision)))
          val target = approved.target.get
          val base = workbenchvalue.CandidateWorkEdit(approved.candidate.id, approved.revision, target.content,
            target.context, target.evidenceRefs, target.groundingRefs, target.mappingRefs,
            _success(datatype.CandidateDecisionReason.createC("Change structured target")), Some(structure), None)
          val replacements = Vector(
            structure.copy(contents = structure.contents.reverse),
            structure.copy(translations = structure.translations.map(_.copy(text = "changed"))),
            structure.copy(annotations = structure.annotations.reverse),
            structure.copy(contexts = structure.contexts.map(_.copy(value = "changed"))),
            structure.copy(sources = structure.sources.map(_.copy(sourceVersion = None))))
          When("each structured dimension changes")
          replacements.foreach { replacement =>
            val changed = _success(CandidateFormation.edit(snapshot, base.copy(structured = Some(replacement)),
              "editor", Instant.parse("2026-10-27T00:00:00Z"))).get
            val result = CandidateFormation.result(EntityRevisionCarrier(changed, snapshot.revision))
            Then("the previous approval remains history and the current target is Draft")
            result.approvalValid shouldBe false
            result.state shouldBe "Draft"
            result.target.get.structured shouldBe Some(replacement)
          }
          When("a legacy scalar client omits the new field")
          val legacy = _edit(subsystem, approved, "Scalar correction", approved.candidate.evidenceRefs)
          Then("its scalar edit keeps the complete structure and invalidates approval")
          legacy.target.get.structured shouldBe Some(structure)
          legacy.approvalValid shouldBe false
          When("a client supplies a replacement with clearStructured false")
          val replacement = structure.copy(contexts = structure.contexts.map(_.copy(value = "replacement")))
          val replaced = _success(workbenchvalue.CandidateWorkResult.createC(_execute(subsystem, "editCandidateWork",
            (_edit_properties(legacy, legacy.target.get.content.value, legacy.candidate.evidenceRefs) ++
              Vector("structured" -> replacement.toRecord(), "clearStructured" -> false))*)))
          Then("the complete new target replaces the previous structure")
          replaced.target.get.structured shouldBe Some(replacement)
          When("the client explicitly clears the structure or submits conflicting intents")
          val cleared = _success(workbenchvalue.CandidateWorkResult.createC(_execute(subsystem, "editCandidateWork",
            (_edit_properties(replaced, replaced.target.get.content.value, replaced.candidate.evidenceRefs) :+
              ("clearStructured" -> true))*)))
          val conflicting = _call(subsystem, "editCandidateWork",
            (_edit_properties(cleared, cleared.target.get.content.value, cleared.candidate.evidenceRefs) ++
              Vector("structured" -> structure.toRecord(), "clearStructured" -> true))*)
          Then("clear removes the structure and conflicting requests write nothing")
          cleared.target.get.structured shouldBe None
          cleared.revision shouldBe (replaced.revision + 1)
          _get(subsystem, cleared.candidate.id.print).target.get.structured shouldBe None
          conflicting shouldBe a[Consequence.Failure[?]]
          _get(subsystem, cleared.candidate.id.print).toRecord() shouldBe cleared.toRecord()
        }
      }

      "invalidate approval for effective research dimensions and keep source readiness, revision and attribution guards" in {
        Given("a native approved Candidate with explicitly reported preparation/run references and authored research")
        _with_runtime { subsystem =>
          val initial = _get(subsystem, _register(subsystem, "tkl-prepared.json").id.print)
          val authored = StructuredCandidateTargetSpec.research()
          val structure = authored.copy(research = authored.research.map(r => r.copy(supports = r.supports.map(_.copy(
            preparedMaterialRef = initial.candidate.preparedMaterialRefs.headOption, processingRunRef = initial.candidate.sourceRunRef)))))
          val evidence = StructuredCandidateTargetSpec.researchEvidence
          val edited = _success(workbenchvalue.CandidateWorkResult.createC(_execute(subsystem, "editCandidateWork",
            (_edit_properties(initial, initial.target.get.content.value, evidence) :+ ("structured" -> structure.toRecord()))*)))
          val approved = _decide(subsystem, _decide(subsystem, edited, "review"), "approve")
          val snapshot = EntityRevisionCarrier(approved.candidate, _success(EntityRevision.createC(approved.revision)))
          val target = approved.target.get
          val base = workbenchvalue.CandidateWorkEdit(approved.candidate.id, approved.revision, target.content,
            target.context, target.evidenceRefs, target.groundingRefs, target.mappingRefs,
            _success(datatype.CandidateDecisionReason.createC("Change authored research correspondence")), Some(structure), None)
          val research = structure.research.get
          val subject = research.subjects.head
          val support = research.supports.head
          val tableindex = research.subjects.indexWhere(_.table.nonEmpty)
          val graphindex = research.subjects.indexWhere(_.graph.nonEmpty)
          val table = research.subjects(tableindex)
          val graph = research.subjects(graphindex)
          val renamedsubject = research.copy(
            subjects = research.subjects.map(s => s.copy(id = if (s.id == subject.id) "renamed-statement" else s.id,
              contextSubjectIds = s.contextSubjectIds.map(id => if (id == subject.id) "renamed-statement" else id))),
            supports = research.supports.map(s => s.copy(subjectId = if (s.subjectId == subject.id) "renamed-statement" else s.subjectId)))
          val renamedsupport = research.copy(
            subjects = research.subjects.updated(0, subject.copy(supportIds = Vector("renamed-support"))),
            supports = research.supports.updated(0, support.copy(id = "renamed-support")))
          val replacements = Vector(
            renamedsubject, renamedsupport,
            research.copy(subjects = research.subjects.reverse),
            research.copy(subjects = research.subjects.updated(0, subject.copy(basis = domain.ResearchBasis("authorInterpretation")))),
            research.copy(subjects = research.subjects.updated(0, subject.copy(kind = domain.ResearchSubjectKind("figure")))),
            research.copy(subjects = research.subjects.updated(0, subject.copy(readings = subject.readings.map(_.copy(original = "8650?"))))),
            research.copy(subjects = research.subjects.updated(0, subject.copy(readings = subject.readings.map(_.copy(normalized = None))))),
            research.copy(subjects = research.subjects.updated(0, subject.copy(readings = subject.readings.map(_.copy(uncertainty = Some("More uncertain")))))),
            research.copy(subjects = research.subjects.updated(0, subject.copy(caption = Some("Changed caption"), labels = Vector("Changed label")))),
            research.copy(subjects = research.subjects.map(_.copy(contextSubjectIds = Vector.empty))),
            research.copy(supports = research.supports.updated(0, support.copy(page = support.page + 1))),
            research.copy(supports = research.supports.updated(0, support.copy(pageLabel = None))),
            research.copy(supports = research.supports.updated(0, support.copy(region = support.region.map(_.copy(x = BigDecimal("0.2")))))),
            research.copy(supports = research.supports.updated(0, support.copy(region = support.region.map(_.copy(rotation = 180))))),
            research.copy(supports = research.supports.map(_.copy(visualRefs = Vector.empty))),
            research.copy(supports = research.supports.map(_.copy(derivedRefs = Vector.empty))),
            research.copy(supports = research.supports.map(_.copy(contextRefs = Vector.empty))),
            research.copy(supports = research.supports.map(_.copy(processingRunRef = None))),
            research.copy(supports = research.supports.map(_.copy(processingRunRef = None, preparedMaterialRef = None))),
            research.copy(subjects = research.subjects.updated(tableindex, table.copy(table = table.table.map(t => t.copy(rows = t.rows.reverse))))),
            research.copy(subjects = research.subjects.updated(tableindex, table.copy(table = table.table.map(t => t.copy(columns = t.columns.reverse))))),
            research.copy(subjects = research.subjects.updated(tableindex, table.copy(table = table.table.map(t => t.copy(cells = t.cells.reverse))))),
            research.copy(subjects = research.subjects.updated(graphindex, graph.copy(graph = graph.graph.map(g => g.copy(axes = g.axes.reverse))))),
            research.copy(subjects = research.subjects.updated(graphindex, graph.copy(graph = graph.graph.map(g => g.copy(legend = g.legend.reverse))))),
            research.copy(subjects = research.subjects.updated(graphindex, graph.copy(graph = graph.graph.map(g => g.copy(series = g.series.reverse))))),
            research.copy(subjects = research.subjects.updated(graphindex, graph.copy(graph = graph.graph.map(g => g.copy(points = g.points.reverse))))),
            research.copy(subjects = research.subjects.updated(graphindex, graph.copy(graph = graph.graph.map(g =>
              g.copy(points = g.points.updated(0, g.points.head.copy(coordinates = g.points.head.coordinates.updated(0,
                g.points.head.coordinates.head.copy(uncertainty = Some("changed uncertainty")))))))))))
          When("each independent research dimension changes through the common effect admission logic")
          replacements.foreach { replacement =>
            val changed = _success(CandidateFormation.edit(snapshot, base.copy(structured = Some(structure.copy(research = Some(replacement)))),
              "research-editor", Instant.parse("2026-11-28T00:00:00Z"))).get
            val result = CandidateFormation.result(EntityRevisionCarrier(changed, snapshot.revision))
            Then("the effective target becomes Draft and retains exact previous decisions plus an attributed edit")
            result.state shouldBe "Draft"
            result.approvalValid shouldBe false
            changed.decisions.init shouldBe approved.candidate.decisions
            changed.decisions.last.actor shouldBe "research-editor"
          }
          When("the source observation changes together with its explicit retained evidence reference")
          val alternate = evidence.head.copy(id = "observation:alternate-authored-414", snapshotRef = Some("snapshot:alternate-authored"))
          val changedsource = structure.copy(
            sources = structure.sources.map(_.copy(observation = Some(alternate.id))),
            research = Some(research.copy(supports = research.supports.map(_.copy(sourceObservation = alternate)))))
          val sourceedit = _success(CandidateFormation.edit(snapshot,
            base.copy(evidenceRefs = evidence :+ alternate, structured = Some(changedsource)),
            "research-editor", Instant.parse("2026-11-28T00:00:00Z"))).get
          Then("the native target comparison includes the full source observation and supplied snapshot correspondence")
          CandidateFormation.result(EntityRevisionCarrier(sourceedit, snapshot.revision)).approvalValid shouldBe false
          sourceedit.decisions.last.target.structured shouldBe Some(changedsource)
          When("positive one-based pages vary under a property and stale or unverified requests reach the native operations")
          val property = Prop.forAll(Gen.chooseNum(2, 10000)) { page =>
            val replacement = research.copy(supports = research.supports.updated(0, support.copy(page = page)))
            CandidateFormation.edit(snapshot, base.copy(structured = Some(structure.copy(research = Some(replacement)))),
              "research-editor", Instant.parse("2026-11-28T00:00:00Z")).toOption.flatten.exists { candidate =>
              !CandidateFormation.result(EntityRevisionCarrier(candidate, snapshot.revision)).approvalValid
            }
          }
          val checked = Test.check(Test.Parameters.default.withMinSuccessfulTests(100), property)
          Then("every changed research page invalidates approval")
          checked.passed shouldBe true
          checked.succeeded should be >= 100
          CandidateFormation.edit(snapshot, base.copy(expectedRevision = approved.revision - 1), "editor", Instant.now()).toOption shouldBe None
          val unverified = evidence.map(_.copy(retrievalState = Some("unverified")))
          val uncertainstructure = structure.copy(research = structure.research.map(r => r.copy(supports = r.supports.map(s => s.copy(
            sourceObservation = s.sourceObservation.copy(retrievalState = Some("unverified")),
            visualRefs = s.visualRefs.map(_.copy(retrievalState = Some("unverified"))),
            derivedRefs = s.derivedRefs.map(_.copy(retrievalState = Some("unverified"))),
            contextRefs = s.contextRefs.map(_.copy(retrievalState = Some("unverified"))))))))
          val uncertain = _success(workbenchvalue.CandidateWorkResult.createC(_execute(subsystem, "editCandidateWork",
            (_edit_properties(approved, target.content.value, unverified) :+ ("structured" -> uncertainstructure.toRecord()))*)))
          uncertain.reviewEligible shouldBe false
          _decision_call(subsystem, uncertain, "review") shouldBe a[Consequence.Failure[?]]
          _decision_call(subsystem, uncertain, "approve") shouldBe a[Consequence.Failure[?]]
          _get(subsystem, uncertain.candidate.id.print).toRecord() shouldBe uncertain.toRecord()
        }
      }

      "retain approval and exact history after normal runtime shutdown and persistent reopen" in {
        Given("a normal persistent runtime and an approved captured Candidate")
        val root = _root()
        val writer = _handle(root)
        val accepted = try {
          val initial = _get(writer.subsystem, _register(writer.subsystem, "editing-studio-unprepared.json").id.print)
          val ready = _edit(writer.subsystem, initial, "Human reviewed capture", _evidence("snapshot-2"))
          _decide(writer.subsystem, _decide(writer.subsystem, ready, "review"), "approve")
        } finally writer.close()

        When("a fresh normal handle reopens the same native datastore and selected user")
        val reader = _handle(root)
        try {
          val restored = _get(reader.subsystem, accepted.candidate.id.print)

          Then("native persistence restores the original, target, history, revision and effective approval")
          restored.toRecord() shouldBe accepted.toRecord()
          restored.approvalValid shouldBe true
        } finally reader.close()
      }

      "invalidate every changed content, context, evidence, grounding or mapping target without losing old approval history" in {
        Given("one actual persisted approved Candidate and bounded generated replacement data")
        _with_runtime { subsystem =>
          val initial = _get(subsystem, _register(subsystem, "tkl-prepared.json").id.print)
          val approved = _decide(subsystem, _decide(subsystem, initial, "review"), "approve")
          val snapshot = EntityRevisionCarrier(approved.candidate, _success(EntityRevision.createC(approved.revision)))
          val input = Gen.chooseNum(1, 24).flatMap(size => Gen.listOfN(size, Gen.alphaNumChar).map(_.mkString))

          When("each generated replacement changes exactly one semantic target dimension")
          val property = Prop.forAll(input, Gen.chooseNum(0, 4)) { (text, dimension) =>
            val current = approved.target.get
            val base = workbenchvalue.CandidateWorkEdit(approved.candidate.id, approved.revision,
              current.content, current.context, current.evidenceRefs, current.groundingRefs, current.mappingRefs,
              _success(datatype.CandidateDecisionReason.createC("Human correction")), None, None)
            val replacement = dimension match {
              case 0 => base.copy(content = _success(datatype.CandidateContent.createC(s"Changed $text")))
              case 1 => base.copy(context = Some(_success(datatype.CandidateContext.createC(s"Changed $text"))))
              case 2 => base.copy(evidenceRefs = _evidence(s"changed-$text"))
              case 3 => base.copy(groundingRefs = _evidence(s"ground-$text"))
              case _ => base.copy(mappingRefs = _evidence(s"map-$text"))
            }
            val change = _success(CandidateFormation.edit(snapshot, replacement,
              "workbench-assembly-spec-user", Instant.parse("2026-10-27T00:00:00Z"))).get
            val result = CandidateFormation.result(EntityRevisionCarrier(change, snapshot.revision))

            Then("the target changes, the last event is Edit, and the previously recorded approval remains history only")
            result.target should not be (approved.target)
            result.state shouldBe "Draft"
            result.approvalValid shouldBe false
            change.decisions.dropRight(1) shouldBe approved.candidate.decisions
            change.decisions.last.decision.value shouldBe "edit"
            true
          }
          val checked = Test.check(Test.Parameters.default.withMinSuccessfulTests(100).withMaxDiscardRatio(1.0f), property)

          Then("at least 100 generated examples pass with zero discarded examples")
          withClue(checked.toString) { checked.passed shouldBe true }
          checked.succeeded should be >= 100
          checked.discarded shouldBe 0
        }
      }
    }
  }

  private def _success[A](result: Consequence[A]): A =
    result.toOption.getOrElse(fail(s"Expected successful native result: $result"))

  private def _evidence(revision: String): Vector[workbenchvalue.ProposalReference] =
    Vector(workbenchvalue.ProposalReference("evidence:reviewed", "evidence", Some(revision),
      Some(s"snapshot:$revision"), Some("available"), None, None))

  private def _register(subsystem: Subsystem, fixture: String): entity.InformationCandidate = {
    val stream = getClass.getResourceAsStream(s"/proposals/$fixture")
    val json = try new String(stream.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8) finally stream.close()
    _success(workbenchvalue.RegisterProposalResult.createC(_execute(subsystem, "registerProposal", "proposalJson" -> json))).candidate
  }

  private def _get(subsystem: Subsystem, id: String): workbenchvalue.CandidateWorkResult =
    _success(workbenchvalue.CandidateWorkResult.createC(_execute(subsystem, "getCandidateWork", "id" -> id)))

  private def _decision_call(subsystem: Subsystem, current: workbenchvalue.CandidateWorkResult, decision: String): Consequence[OperationResponse] =
    _call(subsystem, "decideCandidateWork", "id" -> current.candidate.id.print,
      "expectedRevision" -> current.revision, "decision" -> decision, "reason" -> "Human decision")

  private def _decide(subsystem: Subsystem, current: workbenchvalue.CandidateWorkResult, decision: String): workbenchvalue.CandidateWorkResult =
    _success(workbenchvalue.CandidateWorkResult.createC(_record(_success(_decision_call(subsystem, current, decision)))))

  private def _edit_properties(current: workbenchvalue.CandidateWorkResult, content: String, evidence: Vector[workbenchvalue.ProposalReference]): Vector[(String, Any)] =
    Vector("id" -> current.candidate.id.print, "expectedRevision" -> current.revision,
      "content" -> content, "evidenceRefs" -> evidence.map(_.toRecord()),
      "groundingRefs" -> current.candidate.groundingRefs.map(_.toRecord()),
      "mappingRefs" -> current.candidate.mappingRefs.map(_.toRecord()), "reason" -> "Human correction") ++
      current.candidate.context.map(c => "context" -> c.value).toVector

  private def _edit(subsystem: Subsystem, current: workbenchvalue.CandidateWorkResult, content: String, evidence: Vector[workbenchvalue.ProposalReference]): workbenchvalue.CandidateWorkResult =
    _success(workbenchvalue.CandidateWorkResult.createC(_execute(subsystem, "editCandidateWork", _edit_properties(current, content, evidence)*)))

  private def _call(subsystem: Subsystem, operation: String, properties: (String, Any)*): Consequence[OperationResponse] =
    subsystem.executeOperationResponse(Request.of(component = "org.simplemodeling.textus.KnowledgeWorkbench",
      service = "Candidate", operation = operation,
      properties = properties.map { case (name, input) => Property(name, input, None) }.toList))

  private def _record(response: OperationResponse): Record = response match {
    case OperationResponse.RecordResponse(record) => record
    case other => fail(s"Expected native Record response: $other")
  }

  private def _execute(subsystem: Subsystem, operation: String, properties: (String, Any)*): Record =
    _record(_success(_call(subsystem, operation, properties*)))

  private def _root(): Path = {
    val parent = Path.of("target/candidate-formation-spec").toAbsolutePath.normalize()
    Files.createDirectories(parent)
    Files.createTempDirectory(parent, "case-")
  }

  private def _with_runtime[A](body: Subsystem => A): A = {
    val handle = _handle(_root())
    try body(handle.subsystem) finally handle.close()
  }

  private def _handle(root: Path): CncfHandle = {
    val repository = Path.of(".").toAbsolutePath.normalize()
    val lake = Path.of(sys.props.getOrElse("textus.test.knowledge-lake.repository",
      repository.resolveSibling("textus-knowledge-lake").toString)).toAbsolutePath.normalize()
    val authored = Files.readString(repository.resolve("src/main/car/assembly-descriptor.yaml")).replace(
      "  - namespace: org.simplemodeling.textus\n    id: KnowledgeHub\n    version: 0.1.0-SNAPSHOT\n", "")
    val isolated = authored.replace("  textus.subsystem.user-mode: standalone\n",
      s"""  textus.subsystem.user-mode: standalone
  textus.component.org.simplemodeling.textus.knowledge-workbench.datastores.application.kind: sqlite
  textus.component.org.simplemodeling.textus.knowledge-workbench.datastores.application.path: ${root.resolve("workbench.db")}
  textus.component.org.simplemodeling.textus.knowledge-hub.datastores.application.kind: sqlite
  textus.component.org.simplemodeling.textus.knowledge-hub.datastores.application.path: ${root.resolve("hub.db")}
""")
    val instance = root.resolve("assembly-instance.yaml")
    Files.writeString(instance, isolated.replace("    fallbackPrivilege: disabled\n",
      "    fallbackPrivilege: disabled\n    localSubject:\n      id: workbench-assembly-spec-user\n"))
    _success(CncfBootstrap.initialize(BootstrapConfig(cwd = root,
      args = Array("--discover=classes", s"--component-dev-dir=$repository", s"--component-dev-dir=$lake",
        s"--textus.assembly.descriptor=$instance", s"--textus.local-data.root=$root", "command"),
      modeHint = Some(RunMode.Command))))
  }
}
