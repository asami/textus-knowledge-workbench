package org.simplemodeling.textus.knowledgeworkbench

import org.goldenport.Consequence
import org.goldenport.protocol.operation.OperationResponse
import org.goldenport.record.Record
import org.scalatest.GivenWhenThen
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

/*
 * @since   Dec. 26, 2026
 * @version Dec. 26, 2026
 */
final class BokRetrievalDispatchSpec extends AnyWordSpec with Matchers with GivenWhenThen {
  import MaterialWorkFixture.*

  "Workbench reference retrieval" should {
    "forward the selected profile and original caller only to the admitted Bok queries" in {
      Given("a controlled Bok response and one subsequently denied map request")
      val explanation = OperationResponse(Record.data("status" -> "found", "query" -> "fixture"))
      val denial = Consequence.securityPermissionDenied[OperationResponse]("Controlled Bok denial")
      withSession(includeProducer = false, includeBok = true) { session =>
        session.producer.respondInOrder(Vector(Consequence.success(explanation), denial))
        val selection = Vector("profile" -> "project", "projectId" -> "fixture")
        When("the caller requests a term and the corresponding selected knowledge map")
        val term = session.execute("explainTerm", Vector("term" -> "fixture") ++ selection, service = "BokRetrieval")
        val topology = session.execute("getKnowledgeMap", selection :+ ("nodeLimit" -> 2), service = "BokRetrieval")
        Then("the owner response and denial are preserved and each selector is sent exactly once")
        term.TAKE should be theSameInstanceAs explanation
        topology shouldBe denial
        session.producer.calls.map(_.request.operation) shouldBe Vector("explainTerm", "getKnowledgeMap")
        session.producer.calls.map(_.request.component).distinct shouldBe Vector(Some(bokName))
        session.producer.calls.map(_.request.properties.map(p => p.name -> p.value)) shouldBe Vector(
          (Vector("term" -> "fixture") ++ selection).toList,
          (selection :+ ("nodeLimit" -> 2)).toList
        )
        session.producer.calls.map(_.subject.subjectId).distinct shouldBe Vector(owner)
      }
    }

    "return failure for an absent Bok and reject anonymous calls before dispatch" in {
      Given("a caller, a term request and a Workbench with no configured Bok")
      val fields = Vector("term" -> "fixture")
      withSession(includeProducer = false) { session =>
        When("the caller requests a term without a Bok")
        val result = session.execute("explainTerm", fields, service = "BokRetrieval")
        Then("the reference query fails without a substitute source")
        result shouldBe a[Consequence.Failure[?]]
        session.producer.calls shouldBe empty
      }
      Given("a Bok is connected without an authenticated caller")
      withSession(includeProducer = false, includeBok = true) { session =>
        When("the anonymous caller requests the same term")
        val result = session.execute("explainTerm", fields, sessionId = None, service = "BokRetrieval")
        Then("no query reaches Bok")
        result shouldBe a[Consequence.Failure[?]]
        session.producer.calls shouldBe empty
      }
    }
  }
}
