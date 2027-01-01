package org.simplemodeling.textus.knowledgeworkbench

import java.nio.charset.StandardCharsets
import java.nio.file.{Files, Path}
import org.goldenport.Consequence
import org.goldenport.cncf.bootstrap.{BootstrapConfig, CncfBootstrap, CncfHandle}
import org.goldenport.cncf.cli.RunMode
import org.goldenport.cncf.subsystem.Subsystem
import org.goldenport.protocol.{Property, Request}
import org.goldenport.protocol.operation.OperationResponse
import org.goldenport.record.Record
import org.simplemodeling.textus.knowledgeworkbench.{value as workbenchvalue}
import org.simplemodeling.textus.knowledgeworkbench.impl.CandidateAdmission
import org.scalacheck.{Gen, Prop, Test}
import org.scalatest.GivenWhenThen
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

/*
 * @since   Oct. 28, 2026
 * @version Dec. 21, 2026
 */
final class CandidateAdmissionSpec extends AnyWordSpec with Matchers with GivenWhenThen {
  "Candidate Information Admission" should {
    "form and reopen Knowledge from the exact approved Information in the Workbench" in {
      val root = _root()
      val writer = _handle(root)
      val formed = try {
        val subsystem = writer.subsystem
        val admitted = _admit(subsystem, _approve(subsystem, "tkl-prepared.json", "Reference ISBN 9780306406157"))
        val information = admitted.candidate.admissions.last
        val opened = _semantic(subsystem, "openSemanticWork", "informationId" -> information.informationId.print)
        opened.work.informationRevision shouldBe information.informationRevision.get
        opened.work.target.get.bindings.map(_.value) shouldBe Vector("9780306406157")
        val approved = Vector("review", "approve").foldLeft(opened) { (current, decision) =>
          _semantic(subsystem, "decideSemanticWork", "id" -> current.work.id.print,
            "expectedRevision" -> current.revision, "decision" -> decision, "reason" -> "Review exact interpretation")
        }
        val saved = _semantic(subsystem, "formSemanticWork", "id" -> approved.work.id.print,
          "expectedRevision" -> approved.revision)
        saved.work.formations.map(_.status) shouldBe Vector("Confirmed")
        saved.work.formations.last.decision.actor shouldBe "workbench-admission-spec-user"
        saved
      } finally writer.close()

      val reader = _handle(root)
      try {
        val subsystem = reader.subsystem
        val confirmed = _semantic(subsystem, "confirmSemanticFormation", "id" -> formed.work.id.print,
          "expectedRevision" -> formed.revision)
        confirmed.toRecord() shouldBe formed.toRecord()
        val trace = _success(workbenchvalue.KnowledgeFormationTrace.createC(_record(_success(_service_call(
          subsystem, "KnowledgeFormation", "findFormedKnowledge", "informationId" -> formed.work.informationId.print)))))
        trace.results.map(_.id) shouldBe Vector(formed.work.formations.last.id)
        _service_call(subsystem, "SemanticWork", "formSemanticWork", "id" -> confirmed.work.id.print,
          "expectedRevision" -> confirmed.revision) shouldBe a[Consequence.Failure[?]]
      } finally reader.close()
    }

    "preserve KnowledgeItem text when creating, updating and reopening native storage" in {
      Given("new authored text that includes whitespace and JSON-shaped content")
      val content = "  地域の歴史\n{\"literal\":true}  "
      val feedback = "\"verified\""
      val root = _root()
      val writer = _handle(root)
      val id = try {
        val subsystem = writer.subsystem
        When("the item is ingested and evaluated")
        val ingested = _success(workbenchvalue.IngestKnowledgeResult.createC(_record(_success(_service_call(
          subsystem, "Knowledge", "ingestKnowledge", "title" -> "地域資料", "content" -> content,
          "context" -> "community:test", "source" -> "catalog:test", "rdfLinks" -> "", "author" -> "地域の著者")))))
        val id = ingested.item.id.print
        val evaluated = _success(workbenchvalue.EvaluateKnowledgeResult.createC(_record(_success(_service_call(
          subsystem, "Knowledge", "evaluateKnowledge", "id" -> id, "trust" -> 0.75, "swfScore" -> 0.85,
          "decision" -> "selected", "feedback" -> feedback)))))
        evaluated.item.swfScore shouldBe Some(0.85)
        evaluated.item.title.value shouldBe "地域資料"
        id
      } finally writer.close()

      Then("the original text is searchable and unchanged after the SQLite database is reopened")
      val reader = _handle(root)
      try {
        val result = _success(workbenchvalue.SearchKnowledgeResult.createC(_record(_success(_service_call(
          reader.subsystem, "Knowledge", "searchKnowledge", "query" -> "歴史", "context" -> "community:test")))))
        result.items.map(_.id.print) shouldBe Vector(id)
        result.items.head.decisionState.map(_.value) shouldBe Some("selected")
        result.items.head.feedbackState.map(_.value) shouldBe Some(feedback)
        result.items.head.content.value shouldBe content
        result.items.head.rdfLinks.map(_.value) shouldBe Some("")
        result.items.head.author.map(_.value) shouldBe Some("地域の著者")
      } finally reader.close()
    }

    "retain structured research through approval, Workbench admission and native reopen" in {
      Given("an approved scalar Candidate and an exact structured replacement")
      val root = _root()
      val writer = _handle(root)
      val structure = StructuredCandidateTargetSpec.research(" exact source \n")
      val evidence = StructuredCandidateTargetSpec.researchEvidence
      val saved = try {
        val previous = _approve(writer.subsystem, "tkl-prepared.json")
        When("the human changes the structured target and reviews and approves it again")
        val edited = _work(_call(writer.subsystem, "editCandidateWork",
          "id" -> previous.candidate.id.print, "expectedRevision" -> previous.revision,
          "content" -> previous.target.get.content.value,
          "evidenceRefs" -> evidence.map(_.toRecord()),
          "groundingRefs" -> previous.candidate.groundingRefs.map(_.toRecord()),
          "mappingRefs" -> previous.candidate.mappingRefs.map(_.toRecord()),
          "reason" -> "Add structured target", "structured" -> structure.toRecord()))
        edited.approvalValid shouldBe false
        edited.target.get.structured shouldBe Some(structure)
        val scalar = _edit(writer.subsystem, edited, "Scalar client changed content", evidence)
        scalar.target.get.structured shouldBe Some(structure)
        val approved = Vector("review", "approve").foldLeft(scalar) { (current, decision) =>
          _work(_call(writer.subsystem, "decideCandidateWork", "id" -> current.candidate.id.print,
            "expectedRevision" -> current.revision, "decision" -> decision, "reason" -> "Review exact structure"))
        }
        val admitted = _admit(writer.subsystem, approved)
        val admission = admitted.candidate.admissions.last
        val actual = _json(_information(writer.subsystem, admission.informationId.print))
        Then("the Workbench retains the exact typed approved target and trace")
        actual.hcursor.downField("information").focus shouldBe Some(_json(CandidateAdmission.request(approved.candidate.id, admission)))
        admission.approval.target.structured shouldBe Some(structure)
        _command(writer.subsystem, "admitCandidateWork", admitted) shouldBe a[Consequence.Failure[?]]
        admitted
      } finally writer.close()
      When("a new runtime reopens and confirms the reserved Information identity")
      val reader = _handle(root)
      try {
        val restored = _get(reader.subsystem, saved.candidate.id.print)
        val confirmed = _work(_command(reader.subsystem, "confirmCandidateAdmission", restored))
        Then("the complete structured target and admission history remain exact")
        confirmed.toRecord() shouldBe saved.toRecord()
        confirmed.target.get.structured shouldBe Some(structure)
      } finally reader.close()
    }

    "actual canonical Information and trace" which {
      "admit both retained producer fixtures through Workbench and restore confirmation after reopen" in {
        Vector("tkl-prepared.json", "editing-studio-unprepared.json").foreach { fixture =>
          Given(s"a current eligible human-approved $fixture in the normal Workbench assembly")
          val root = _root()
          val writer = _handle(root)
          val before = try {
            val approved = _approve(writer.subsystem, fixture)
            When("the explicit Admission command uses its observed native revision")
            val admitted = _admit(writer.subsystem, approved)
            val saved = admitted.candidate.admissions.last
            val canonical = _information(writer.subsystem, saved.informationId.print)
            Then("the actual persisted Hub identity and complete original reviewed target correspond")
            admitted.state shouldBe "Admitted"
            admitted.approvalValid shouldBe true
            saved.status shouldBe "Confirmed"
            saved.candidateRevision shouldBe approved.revision
            saved.approval shouldBe approved.candidate.decisions.last
            saved.requestedBy shouldBe "workbench-admission-spec-user"
            val actual = _json(canonical)
            actual.hcursor.downField("information").focus shouldBe Some(_json(CandidateAdmission.request(approved.candidate.id, saved)))
            actual.hcursor.downField("information").get[String]("id").toOption shouldBe Some(saved.informationId.print)
            actual.hcursor.downField("information").get[String]("candidateId").toOption shouldBe Some(approved.candidate.id.print)
            actual.hcursor.downField("information").get[Long]("candidateRevision").toOption shouldBe Some(approved.revision)
            saved.informationRevision shouldBe actual.hcursor.get[Long]("revision").toOption
            admitted.candidate.originalProposal shouldBe approved.candidate.originalProposal
            admitted.candidate.preparedMaterialRefs shouldBe approved.candidate.preparedMaterialRefs
            admitted.candidate.sourceRunRef shouldBe approved.candidate.sourceRunRef
            admitted.candidate.sourceContextRef shouldBe approved.candidate.sourceContextRef
            When("the same approved snapshot is submitted again")
            _command(writer.subsystem, "admitCandidateWork", admitted) shouldBe a[Consequence.Failure[?]]
            Then("no second Admission or canonical identity is allocated into persisted work")
            _get(writer.subsystem, admitted.candidate.id.print).toRecord() shouldBe admitted.toRecord()
            admitted
          } finally writer.close()
          When("a fresh normal runtime opens the same persistence and confirms by saved identity")
          val reader = _handle(root)
          try {
            val restored = _get(reader.subsystem, before.candidate.id.print)
            val confirmed = _work(_command(reader.subsystem, "confirmCandidateAdmission", restored))
            Then("lookup preserves the exact canonical outcome and performs no redundant Candidate write")
            confirmed.toRecord() shouldBe before.toRecord()
            _json(_information(reader.subsystem, confirmed.candidate.admissions.last.informationId.print)).hcursor
              .get[Long]("revision").toOption shouldBe confirmed.candidate.admissions.last.informationRevision
          } finally reader.close()
        }
      }
    }

    "Material-bound approved evidence" which {
      "retain updated managed correspondence natively while admitting the exact approved evidence to the Workbench" in {
        Given("a public Material-created Candidate and controlled TKL observations beside the canonical Workbench Information store")
        val handle = _handle(_root())
        try {
          val producer = MaterialEvidenceWorkSpec.installProducer(handle.subsystem)
          val createdresponse = handle.subsystem.executeOperationResponse(Request.of(component = KnowledgeWorkbenchComponent.name,
            service = "MaterialWork", operation = "createCandidateFromMaterial", properties = List(
              Property("proposalId", "admission:material-evidence", None),
              Property("materialRef", MaterialWorkFixture.materialRef, None),
              Property("resourceIds", Vector(MaterialWorkFixture.resourceId), None),
              Property("name", "Material evidence admission", None), Property("content", "Human candidate statement", None))))
          val created = _success(workbenchvalue.RegisterProposalResult.createC(_record(_success(createdresponse)))).candidate
          val first = _get(handle.subsystem, created.id.print)
          val bound = _work(handle.subsystem.executeOperationResponse(Request.of(component = KnowledgeWorkbenchComponent.name,
            service = "MaterialWork", operation = "refreshCandidateMaterialEvidence", properties = List(
              Property("id", created.id.print, None), Property("expectedRevision", first.revision, None),
              Property("reason", "Observe original evidence", None)))))
          val previous = Vector("review", "approve").foldLeft(bound) { (current, decision) =>
            _work(_call(handle.subsystem, "decideCandidateWork", "id" -> current.candidate.id.print,
              "expectedRevision" -> current.revision, "decision" -> decision, "reason" -> "Human reviewed observed evidence"))
          }
          producer.observations = producer.observations.map(_.upsertSingle("revision", "2"))
          producer.observations.map(_.getString("revision")) shouldBe Vector(Some("2"))
          val updated = _work(handle.subsystem.executeOperationResponse(Request.of(component = KnowledgeWorkbenchComponent.name,
            service = "MaterialWork", operation = "refreshCandidateMaterialEvidence", properties = List(
              Property("id", created.id.print, None), Property("expectedRevision", previous.revision, None),
              Property("reason", "Observe changed original version", None)))))
          updated.approvalValid shouldBe false
          val approved = Vector("review", "approve").foldLeft(updated) { (current, decision) =>
            _work(_call(handle.subsystem, "decideCandidateWork", "id" -> current.candidate.id.print,
              "expectedRevision" -> current.revision, "decision" -> decision, "reason" -> "Review changed evidence again"))
          }
          When("explicit Admission submits the current eligible approved target")
          val admitted = _admit(handle.subsystem, approved)
          val saved = admitted.candidate.admissions.last
          val information = _json(_information(handle.subsystem, saved.informationId.print)).hcursor.downField("information")
          Then("Workbench keeps exact source references and Candidate trace while resource correspondence stays in native Candidate history")
          admitted.state shouldBe "Admitted"
          admitted.candidate.materialEvidence shouldBe approved.candidate.materialEvidence
          information.get[String]("candidateId").toOption shouldBe Some(created.id.print)
          information.get[Long]("candidateRevision").toOption shouldBe Some(approved.revision)
          information.downField("target").downField("evidenceRefs").focus shouldBe
            Some(_json(CandidateAdmission.request(created.id, saved)).hcursor.downField("target").downField("evidenceRefs").focus.get)
          information.downField("materialEvidence").succeeded shouldBe false
          saved.approval.target.evidenceRefs shouldBe approved.candidate.materialEvidence.get.applications.last.resources.map(_.appliedReference)
          producer.calls.count(_._1.properties.exists(_.name == "evidenceResourceIds")) shouldBe 2
          admitted.candidate.materialEvidence.get.applications should have size 2
        } finally handle.close()
      }
    }

    "eligibility and retained uncertainty" which {
      "reject unapproved changed and stale targets without a reservation or canonical call" in {
        Given("one approved native Candidate and a newer explicit human edit")
        val handle = _handle(_root())
        try {
          val approved = _approve(handle.subsystem, "tkl-prepared.json")
          val changed = _edit(handle.subsystem, approved, "Changed after approval")
          When("the stale approved revision or current unapproved target attempts Admission")
          _command(handle.subsystem, "admitCandidateWork", approved) shouldBe a[Consequence.Failure[?]]
          _command(handle.subsystem, "admitCandidateWork", changed) shouldBe a[Consequence.Failure[?]]
          Then("the current target, history and native revision remain exact and no identity is reserved")
          val after = _get(handle.subsystem, changed.candidate.id.print)
          after.toRecord() shouldBe changed.toRecord()
          after.candidate.admissions shouldBe empty
        } finally handle.close()
      }

      "persist the identity before a failed Information write and confirm only the original owning write after reopen" in {
        Given("an approved Candidate with a temporary failure inserting Information")
        val root = _root()
        val writer = _handle(root)
        val retained = try {
          val original = _approve(writer.subsystem, "editing-studio-unprepared.json")
          val structure = StructuredCandidateTargetSpec.sample("uncertain structured target")
          val edited = _work(_call(writer.subsystem, "editCandidateWork", "id" -> original.candidate.id.print,
            "expectedRevision" -> original.revision, "content" -> original.target.get.content.value,
            "evidenceRefs" -> original.candidate.evidenceRefs.map(_.toRecord()),
            "groundingRefs" -> original.candidate.groundingRefs.map(_.toRecord()),
            "mappingRefs" -> original.candidate.mappingRefs.map(_.toRecord()),
            "reason" -> "Add structure", "structured" -> structure.toRecord()))
          val approved = Vector("review", "approve").foldLeft(edited) { (current, decision) =>
            _work(_call(writer.subsystem, "decideCandidateWork", "id" -> current.candidate.id.print,
              "expectedRevision" -> current.revision, "decision" -> decision, "reason" -> "Review structure"))
          }
          _admit(writer.subsystem, _approve(writer.subsystem, "tkl-prepared.json"))
          _information_write_guard(root, create = true)
          When("the Information datastore rejects its write")
          _command(writer.subsystem, "admitCandidateWork", approved) shouldBe a[Consequence.Failure[?]]
          val pending = _get(writer.subsystem, approved.candidate.id.print)
          Then("native persistence retains one reserved ID and an unconfirmed result despite the failed command")
          pending.state shouldBe "AdmissionUnconfirmed"
          pending.candidate.admissions should have size 1
          pending.candidate.admissions.last.status shouldBe "Unconfirmed"
          pending.candidate.admissions.last.candidateRevision shouldBe approved.revision
          pending.candidate.admissions.last.approval.target.structured shouldBe Some(structure)
          _command(writer.subsystem, "admitCandidateWork", pending) shouldBe a[Consequence.Failure[?]]
          _get(writer.subsystem, pending.candidate.id.print).toRecord() shouldBe pending.toRecord()
          pending
        } finally writer.close()
        _information_write_guard(root, create = false)
        When("the same persistence reopens with the Information store and its outcome is initially missing")
        val reader = _handle(root)
        try {
          val restored = _get(reader.subsystem, retained.candidate.id.print)
          _command(reader.subsystem, "confirmCandidateAdmission", restored) shouldBe a[Consequence.Failure[?]]
          _get(reader.subsystem, restored.candidate.id.print).toRecord() shouldBe restored.toRecord()
          Given("the original reserved owning write commits, with no acknowledgement recorded by TKW")
          val admission = restored.candidate.admissions.last
          val input = CandidateAdmission.request(restored.candidate.id, admission)
          _success(_information_operation(reader.subsystem, "admitInformation", input.asMap.toVector*))
          _get(reader.subsystem, restored.candidate.id.print).state shouldBe "AdmissionUnconfirmed"
          When("the Workbench explicitly looks up that same identity")
          val confirmed = _work(_command(reader.subsystem, "confirmCandidateAdmission", restored))
          Then("only exact confirmed correspondence changes the observation; no replacement identity or write replay occurs")
          confirmed.state shouldBe "Admitted"
          confirmed.candidate.admissions should have size 1
          confirmed.candidate.admissions.last.informationId shouldBe admission.informationId
          confirmed.target.get.structured shouldBe admission.approval.target.structured
        } finally reader.close()
      }

      "refuse a foreign owning outcome across generated Candidate and target mismatches" in {
        Given("a real canonical Information and its retained approved Admission")
        val handle = _handle(_root())
        try {
          val admitted = _admit(handle.subsystem, _approve(handle.subsystem, "tkl-prepared.json"))
          val admission = admitted.candidate.admissions.last
          val result = _information(handle.subsystem, admission.informationId.print)
          When("generated changes attempt to substitute canonical content or context")
          val property = Prop.forAll(Gen.nonEmptyListOf(Gen.alphaChar).map(_.mkString)) { suffix =>
            val original = _json(result)
            val altered = original.hcursor.downField("information").downField("target").downField("content")
              .withFocus(content => io.circe.Json.fromString(content.asString.get + suffix)).top.get
            val foreign = _success(new org.goldenport.record.io.RecordDecoder().json(altered.noSpaces))
            Then("each mismatch is rejected without marking the supplied record confirmed")
            CandidateAdmission.confirm(admitted.candidate, admission, foreign).isSuccess shouldBe false
            true
          }
          val checked = Test.check(Test.Parameters.default.withMinSuccessfulTests(100), property)
          checked.passed shouldBe true
          checked.succeeded should be >= 100
          checked.discarded shouldBe 0
        } finally handle.close()
      }
    }
  }

  private def _success[A](result: Consequence[A]): A =
    result.toOption.getOrElse(fail(s"Expected actual native success: $result"))

  private def _record(response: OperationResponse): Record = response match {
    case OperationResponse.RecordResponse(record) => record
    case other => fail(s"Expected native Record response: $other")
  }

  private def _work(result: Consequence[OperationResponse]): workbenchvalue.CandidateWorkResult =
    _success(workbenchvalue.CandidateWorkResult.createC(_record(_success(result))))

  private def _call(subsystem: Subsystem, operation: String, properties: (String, Any)*): Consequence[OperationResponse] =
    subsystem.executeOperationResponse(Request.of(component = "org.simplemodeling.textus.KnowledgeWorkbench",
      service = "Candidate", operation = operation,
      properties = properties.map((name, input) => Property(name, input, None)).toList))

  private def _information_operation(subsystem: Subsystem, operation: String, properties: (String, Any)*): Consequence[OperationResponse] =
    _service_call(subsystem, "Information", operation, properties*)

  private def _service_call(subsystem: Subsystem, service: String, operation: String, properties: (String, Any)*): Consequence[OperationResponse] =
    subsystem.executeOperationResponse(Request.of(component = "org.simplemodeling.textus.KnowledgeWorkbench",
      service = service, operation = operation,
      properties = properties.map((name, input) => Property(name, input, None)).toList))

  private def _semantic(subsystem: Subsystem, operation: String, properties: (String, Any)*): workbenchvalue.SemanticWorkResult =
    _success(workbenchvalue.SemanticWorkResult.createC(_record(_success(_service_call(subsystem, "SemanticWork", operation, properties*)))))

  private def _information(subsystem: Subsystem, id: String): Record =
    _record(_success(_information_operation(subsystem, "getInformation", "id" -> id)))

  private def _json(record: Record): io.circe.Json =
    io.circe.parser.parse(_success(record.toJsonStringC)).fold(throw _, identity)

  private def _get(subsystem: Subsystem, id: String): workbenchvalue.CandidateWorkResult =
    _work(_call(subsystem, "getCandidateWork", "id" -> id))

  private def _command(subsystem: Subsystem, operation: String, current: workbenchvalue.CandidateWorkResult): Consequence[OperationResponse] =
    _call(subsystem, operation, "id" -> current.candidate.id.print, "expectedRevision" -> current.revision)

  private def _admit(subsystem: Subsystem, current: workbenchvalue.CandidateWorkResult): workbenchvalue.CandidateWorkResult =
    _work(_command(subsystem, "admitCandidateWork", current))

  private def _edit(
    subsystem: Subsystem,
    current: workbenchvalue.CandidateWorkResult,
    content: String,
    evidence: Vector[workbenchvalue.ProposalReference] = Vector(workbenchvalue.ProposalReference(
      "evidence:reviewed", "evidence", Some("v1"), None, Some("available"), None, None))
  ): workbenchvalue.CandidateWorkResult = {
    val properties = Vector("id" -> current.candidate.id.print,
      "expectedRevision" -> current.revision, "content" -> content,
      "evidenceRefs" -> evidence.map(_.toRecord()),
      "groundingRefs" -> current.candidate.groundingRefs.map(_.toRecord()),
      "mappingRefs" -> current.candidate.mappingRefs.map(_.toRecord()), "reason" -> "Human content correction") ++
      current.candidate.context.map(context => "context" -> context.value).toVector
    _work(_call(subsystem, "editCandidateWork", properties*))
  }

  private def _approve(subsystem: Subsystem, fixture: String, content: String = "Exact human approved content"): workbenchvalue.CandidateWorkResult = {
    val stream = getClass.getResourceAsStream(s"/proposals/$fixture")
    val json = try new String(stream.readAllBytes(), StandardCharsets.UTF_8) finally stream.close()
    val candidate = _success(workbenchvalue.RegisterProposalResult.createC(_record(_success(
      _call(subsystem, "registerProposal", "proposalJson" -> json))))).candidate
    val ready = _edit(subsystem, _get(subsystem, candidate.id.print), content)
    Vector("review", "approve").foldLeft(ready) { (current, decision) =>
      _work(_call(subsystem, "decideCandidateWork", "id" -> current.candidate.id.print,
        "expectedRevision" -> current.revision, "decision" -> decision, "reason" -> "Human reviewed target"))
    }
  }

  private def _information_write_guard(root: Path, create: Boolean): Unit = {
    val table = org.goldenport.cncf.datastore.DataStore.CollectionId.EntityStore(entity.Information.collectionId).collectionName
    val sql = if (create)
      s"""CREATE TRIGGER reject_information BEFORE INSERT ON "$table" BEGIN SELECT RAISE(ABORT, 'controlled Information write refusal'); END"""
    else "DROP TRIGGER reject_information"
    scala.util.Using.resource(java.sql.DriverManager.getConnection(s"jdbc:sqlite:${root.resolve("workbench.db")}")) { connection =>
      scala.util.Using.resource(connection.createStatement())(_.execute(sql))
    }
  }

  private def _root(): Path = {
    val parent = Path.of("target/candidate-admission-spec").toAbsolutePath.normalize()
    Files.createDirectories(parent)
    Files.createTempDirectory(parent, "case-")
  }

  private def _handle(root: Path): CncfHandle = {
    val repository = Path.of(".").toAbsolutePath.normalize()
    val authored = WorkbenchAssemblyFixture.withoutLake(repository)
    val isolated = authored.replace("  textus.subsystem.user-mode: standalone\n",
      s"""  textus.subsystem.user-mode: standalone
  textus.component.org.simplemodeling.textus.knowledge-workbench.datastores.application.kind: sqlite
  textus.component.org.simplemodeling.textus.knowledge-workbench.datastores.application.path: ${root.resolve("workbench.db")}
""")
    val instance = root.resolve("assembly-instance.yaml")
    Files.writeString(instance, isolated.replace("    fallbackPrivilege: disabled\n",
      "    fallbackPrivilege: disabled\n    localSubject:\n      id: workbench-admission-spec-user\n"))
    _success(CncfBootstrap.initialize(BootstrapConfig(cwd = root,
      args = (Vector("--discover=classes", s"--component-dev-dir=$repository") ++ Vector(s"--textus.assembly.descriptor=$instance", s"--textus.local-data.root=$root", "command")).toArray,
      modeHint = Some(RunMode.Command))))
  }
}
