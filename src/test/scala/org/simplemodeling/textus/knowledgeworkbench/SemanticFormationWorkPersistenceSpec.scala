package org.simplemodeling.textus.knowledgeworkbench

import org.simplemodeling.textus.knowledgeworkbench.{value as workbenchvalue}

import org.goldenport.protocol.{Property, Request}
import org.goldenport.protocol.operation.OperationResponse
import org.scalatest.{BeforeAndAfterAll, GivenWhenThen}
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

/*
 * @since   Oct. 30, 2026
 * @version Oct. 30, 2026
 */
@org.scalatest.tags.Slow
final class SemanticFormationWorkPersistenceSpec extends AnyWordSpec with Matchers with GivenWhenThen with BeforeAndAfterAll {
  private val _database = new SemanticFormationWorkFixture.Database
  override protected def beforeAll(): Unit = { super.beforeAll(); _database.start() }
  override protected def afterAll(): Unit = try _database.stop() finally super.afterAll()
  "Native semantic work persistence" should {
    "retain complete corrected target, decisions and the same uncertain formation identity after restart" in {
      Given("required real PostgreSQL and explicitly controlled approved-work fixture data")
      val initial = SemanticFormationWorkFixture.snapshot().entity
      val selected = initial.target.get
      val approval = workbenchvalue.SemanticFormationDecision("approve", "controlled-editor", SemanticFormationWorkFixture.instant.toString,
        "Controlled fixture approval, not human acceptance", selected)
      val reservation = workbenchvalue.SemanticFormationReservation(SemanticFormationWorkFixture.ids.entityId(
        impl.SemanticFormationWork.resultCollection), selected, approval, "Unconfirmed", None)
      val seeded = initial.copy(decisions = Vector(approval), formations = Vector(reservation))
      val root = SemanticFormationWorkFixture.root()
      val writer = new SemanticFormationWorkFixture.Session(_database, root)
      try {
        When("the fixture seeds actual native typed work storage")
        writer.seed(seeded).isSuccess shouldBe true
      } finally writer.close()
      val reader = new SemanticFormationWorkFixture.Session(_database, root)
      try {
        When("a fresh runtime reads through the actual public work Operation")
        val response = reader.handle.subsystem.executeOperationResponseInContext(Request.of(component = KnowledgeWorkbenchComponent.name,
          service = "SemanticWork", operation = "getSemanticWork", properties = List(Property("id", seeded.id.value, None))), reader.context).TAKE
        val record = response match {
          case OperationResponse.RecordResponse(value) => value
          case _ => fail("Native semantic work Record is required")
        }
        val restored = workbenchvalue.SemanticWorkResult.createC(record).TAKE
        Then("source, exact target, attributed history and retained identity remain current without replay")
        restored.work shouldBe seeded
        restored.work.formations.last.status shouldBe "Unconfirmed"
        restored.revision should be > 0L
      } finally reader.close()
    }
    "retain the reserved identity after a native Knowledge write is rejected" in {
      val root = SemanticFormationWorkFixture.root()
      val session = new SemanticFormationWorkFixture.Session(_database, root)
      try {
        val boundary = new SemanticFormationWorkFixture.PublicBoundary(session)
        val warmup = _approved(boundary)
        _result(boundary.execute("formSemanticWork", _selection(warmup)))
        val approved = _approved(boundary)
        val table = org.goldenport.cncf.datastore.DataStore.CollectionId.EntityStore(impl.SemanticFormationWork.resultCollection).collectionName
        _sql(s"""ALTER TABLE "$table" ADD CONSTRAINT reject_fixture_formation CHECK (false) NOT VALID""")
        try {
          boundary.execute("formSemanticWork", _selection(approved)).isSuccess shouldBe false
          val retained = boundary.get(approved.work.id)
          retained.work.formations.map(_.status) shouldBe Vector("Unconfirmed")
          retained.work.formations.last.target shouldBe approved.work.target.get
          retained.work.formations.last.decision shouldBe approved.work.decisions.last
          boundary.execute("confirmSemanticFormation", _selection(retained)).isSuccess shouldBe false
          boundary.execute("formSemanticWork", _selection(retained)).isSuccess shouldBe false
          boundary.get(retained.work.id).toRecord() shouldBe retained.toRecord()
        } finally _sql(s"""ALTER TABLE "$table" DROP CONSTRAINT reject_fixture_formation""")
      } finally session.close()
    }

    "confirm an actual Knowledge write after reopening a Requested reservation" in {
      val root = SemanticFormationWorkFixture.root()
      val writer = new SemanticFormationWorkFixture.Session(_database, root)
      val saved = try {
        val boundary = new SemanticFormationWorkFixture.PublicBoundary(writer)
        val approved = _approved(boundary)
        val id = writer.context.idGeneration.entityId(impl.SemanticFormationWork.resultCollection)
        val reservation = workbenchvalue.SemanticFormationReservation(id, approved.work.target.get,
          approved.work.decisions.last, "Requested", None)
        val reserved = approved.work.copy(formations = Vector(reservation))
        writer.save(reserved, approved.revision).isSuccess shouldBe true
        val requested = boundary.get(approved.work.id)
        boundary.execute("formKnowledge", org.goldenport.record.Record.data(
          "workId" -> approved.work.id.print, "expectedWorkRevision" -> requested.revision
        ), service = "KnowledgeFormation").isSuccess shouldBe true
        boundary.get(approved.work.id).toRecord() shouldBe requested.toRecord()
        requested
      } finally writer.close()

      val reader = new SemanticFormationWorkFixture.Session(_database, root)
      try {
        val boundary = new SemanticFormationWorkFixture.PublicBoundary(reader)
        val requested = boundary.get(saved.work.id)
        requested.toRecord() shouldBe saved.toRecord()
        val confirmed = _result(boundary.execute("confirmSemanticFormation", _selection(requested)))
        val second = _result(boundary.execute("confirmSemanticFormation", _selection(confirmed)))
        confirmed.work.formations.map(_.id) shouldBe requested.work.formations.map(_.id)
        confirmed.work.formations.map(_.status) shouldBe Vector("Confirmed")
        confirmed.work.formations.last.resultRevision shouldBe Some(1L)
        confirmed.work.formations.last.decision shouldBe requested.work.formations.last.decision
        confirmed.work.decisions shouldBe requested.work.decisions
        second.toRecord() shouldBe confirmed.toRecord()
      } finally reader.close()
    }
  }

  private def _result(result: org.goldenport.Consequence[OperationResponse]): workbenchvalue.SemanticWorkResult = result.TAKE match {
    case OperationResponse.RecordResponse(record) => workbenchvalue.SemanticWorkResult.createC(record).TAKE
    case other => fail("Expected public SemanticWork Record: " + other)
  }
  private def _approved(boundary: SemanticFormationWorkFixture.PublicBoundary): workbenchvalue.SemanticWorkResult = {
    val id = boundary.admitInformation()
    val opened = _result(boundary.execute("openSemanticWork", org.goldenport.record.Record.data("informationId" -> id.value)))
    val selected = opened.work.target.get.copy(label = "Controlled public correction")
    val corrected = _result(boundary.execute("correctSemanticWork", org.goldenport.record.Record.data("id" -> opened.work.id.value,
      "expectedRevision" -> opened.revision, "target" -> selected.toRecord(), "reason" -> "Controlled correction")))
    val reviewed = _result(boundary.execute("decideSemanticWork", org.goldenport.record.Record.data("id" -> corrected.work.id.value,
      "expectedRevision" -> corrected.revision, "decision" -> "review", "reason" -> "Controlled review")))
    val approved = _result(boundary.execute("decideSemanticWork", org.goldenport.record.Record.data("id" -> reviewed.work.id.value,
      "expectedRevision" -> reviewed.revision, "decision" -> "approve", "reason" -> "Controlled approval")))
    approved.approvalValid shouldBe true
    approved.work.decisions.last.actor shouldBe "controlled-semantic-editor"
    approved
  }
  private def _selection(current: workbenchvalue.SemanticWorkResult): org.goldenport.record.Record =
    org.goldenport.record.Record.data("id" -> current.work.id.value, "expectedRevision" -> current.revision)

  private def _sql(statement: String): Unit =
    scala.util.Using.resource(java.sql.DriverManager.getConnection(_database.getJdbcUrl, _database.getUsername, _database.getPassword)) { connection =>
      scala.util.Using.resource(connection.createStatement())(_.execute(statement))
    }
}
