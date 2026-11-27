package org.simplemodeling.textus.knowledgeworkbench

import org.scalacheck.{Gen, Prop, Test}
import org.scalatest.GivenWhenThen
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import org.simplemodeling.textus.knowledgeworkbench.impl.CandidateFormation
import org.simplemodeling.textus.knowledgeworkbench.{value as workbenchvalue}

object StructuredCandidateTargetSpec {
  private val _tiny_coordinate = BigDecimal(new java.math.BigDecimal(java.math.BigInteger.ONE, Int.MaxValue))
  private val _oversized_coordinate = BigDecimal(new java.math.BigDecimal(java.math.BigInteger.ONE, Int.MinValue))

  def sample(text: String, material: String = "material:1", resource: String = "resource:1"): workbenchvalue.InformationStructuredTarget =
    workbenchvalue.InformationStructuredTarget(
      Vector(workbenchvalue.InformationContent("content-1", text, Some("ja")),
        workbenchvalue.InformationContent("content-2", " second ", None)),
      Vector(workbenchvalue.InformationTranslation("content-1", " translation ", "en")),
      Vector(workbenchvalue.InformationAnnotation("annotation-1", Some(" note "), Vector(
        workbenchvalue.InformationAnnotationMedia("image-1", "image", "image/png", None),
        workbenchvalue.InformationAnnotationMedia("audio-1", "audio", "audio/wav", Some("audio-v1")))),
        workbenchvalue.InformationAnnotation("annotation-2", None, Vector(
          workbenchvalue.InformationAnnotationMedia("video-1", "video", "video/mp4", None)))),
      Vector(workbenchvalue.InformationContext("purpose", " context ")),
      Vector(workbenchvalue.InformationSource(material, resource, Some("source-v1"), Some("observed"),
        Vector(workbenchvalue.InformationWorkbookCell(" Sheet 1 ", "2", "C"),
          workbenchvalue.InformationWorkbookCell(" Sheet 1 ", "2", "D")),
        Vector(workbenchvalue.InformationOriginalBook(" book ", Some(" 12 "))),
        Some(workbenchvalue.InformationDerivation("adapter", "adapter-v2", "profile", "profile-v3")))), None)

  // Portable authored correspondence only. The table/graph are synthetic, and no
  // number, label, page selection or available reference claims report extraction.
  def research(text: String = "8650"): workbenchvalue.InformationStructuredTarget = {
    val statement = workbenchvalue.InformationResearchSubject("statement-8650", domain.ResearchSubjectKind("statement"),
      domain.ResearchBasis("sourceStatement"), Vector("support-statement-8650"),
      Vector(workbenchvalue.InformationResearchReading(text, Some("9650"), Some("authored unresolved OCR alternatives"))),
      None, Vector.empty, Vector.empty, None, None)
    val second = statement.copy(id = "statement-r7", supportIds = Vector("support-statement-r7"),
      readings = Vector(workbenchvalue.InformationResearchReading("R-7", Some("R-1"), Some("authored unresolved label alternatives"))))
    val figure = statement.copy(id = "figure-1", kind = domain.ResearchSubjectKind("figure"),
      supportIds = Vector("support-figure-1"), readings = Vector.empty, caption = Some("Authored figure correspondence"),
      labels = Vector("Figure 1"), contextSubjectIds = Vector(statement.id))
    val apparatus = figure.copy(id = "apparatus-page3", kind = domain.ResearchSubjectKind("diagram"),
      basis = domain.ResearchBasis("authorInterpretation"), supportIds = Vector("support-apparatus-page3"),
      caption = Some("Authored page-3 apparatus selection"), labels = Vector("Apparatus"))
    val table = statement.copy(id = "synthetic-table", kind = domain.ResearchSubjectKind("table"),
      supportIds = Vector("support-synthetic-table"), readings = Vector.empty, caption = Some("Synthetic ordered table"),
      table = Some(workbenchvalue.InformationResearchTable(
        Vector(workbenchvalue.InformationResearchTableColumn("c2", "Second column", Some("mV")),
          workbenchvalue.InformationResearchTableColumn("c1", "First column", None)),
        Vector(workbenchvalue.InformationResearchTableRow("r2", Some("Second row")),
          workbenchvalue.InformationResearchTableRow("r1", Some("First row"))),
        Vector(workbenchvalue.InformationResearchTableCell("r2", "c2", Vector(workbenchvalue.InformationResearchReading("2.0", None, None))),
          workbenchvalue.InformationResearchTableCell("r1", "c1", Vector(workbenchvalue.InformationResearchReading("1.0?", Some("1.0"), Some("synthetic uncertainty"))))))))
    val graph = statement.copy(id = "synthetic-graph", kind = domain.ResearchSubjectKind("graph"),
      basis = domain.ResearchBasis("generatedHypothesis"), supportIds = Vector("support-synthetic-graph"),
      readings = Vector.empty, caption = Some("Synthetic ordered graph"),
      graph = Some(workbenchvalue.InformationResearchGraph(Vector("Synthetic trend"),
        Vector(workbenchvalue.InformationResearchGraphAxis("y", "Voltage", Some("mV")),
          workbenchvalue.InformationResearchGraphAxis("x", "Time", Some("s"))), Vector("Series B", "Series A"),
        Vector(workbenchvalue.InformationResearchGraphSeries("b", "Series B"),
          workbenchvalue.InformationResearchGraphSeries("a", "Series A")),
        Vector(workbenchvalue.InformationResearchGraphPoint("b", "p2", Vector(
          workbenchvalue.InformationResearchGraphCoordinate("y", "2?", Some("2"), Some("synthetic uncertainty")),
          workbenchvalue.InformationResearchGraphCoordinate("x", "1", None, None))),
          workbenchvalue.InformationResearchGraphPoint("a", "p2", Vector(
            workbenchvalue.InformationResearchGraphCoordinate("y", "3", None, None),
            workbenchvalue.InformationResearchGraphCoordinate("x", "4", None, None))),
          workbenchvalue.InformationResearchGraphPoint("b", "p1", Vector(
            workbenchvalue.InformationResearchGraphCoordinate("y", "5", None, None),
            workbenchvalue.InformationResearchGraphCoordinate("x", "6", None, None)))))))
    val subjects = Vector(statement, second, figure, apparatus, table, graph)
    val observation = researchEvidence.head
    val supports = subjects.zipWithIndex.map { case (subject, index) =>
      workbenchvalue.InformationResearchSupport(subject.supportIds.head, subject.id, "material:report-414", "resource:report-414-pdf",
        observation, if (subject.id == "apparatus-page3") 3 else index + 1, Some(s"authored-${index + 1}"),
        Some(workbenchvalue.InformationResearchRegion(BigDecimal("0.1"), BigDecimal("0.2"), BigDecimal("0.5"), BigDecimal("0.4"), "top-left", 90)),
        if (subject.kind.value == "statement") Vector.empty else Vector(researchEvidence(1)),
        Vector(researchEvidence(2)), Vector(researchEvidence(3)), None, None)
    }
    sample("Authored report-414 correspondence").copy(sources = Vector(
      workbenchvalue.InformationSource("material:report-414", "resource:report-414-pdf", None, Some(observation.id),
        Vector.empty, Vector.empty, None)), research = Some(workbenchvalue.InformationResearchTarget(subjects, supports)))
  }

  def researchEvidence: Vector[workbenchvalue.ProposalReference] =
    Vector("observation:authored-414" -> "source-observation", "visual:authored-414" -> "visual",
      "derived:synthetic-414" -> "derived", "context:authored-414" -> "context").map { case (id, kind) =>
      workbenchvalue.ProposalReference(id, kind, None, Some("snapshot:portable-authored-fixture"), Some("available"), None,
        Some("Authored portable correspondence; synthetic table/graph; no actual extraction or provider observation"))
    }

  def researchProposal: String = org.goldenport.record.Record.data(
    "producerRef" -> "authored-report-414", "proposalId" -> "research-1", "sourceKind" -> "authored-fixture",
    "name" -> "Authored report-414 research", "content" -> "Unreviewed authored readings",
    "preparationState" -> "unprepared", "evidenceRefs" -> researchEvidence.map(_.toRecord()),
    "structured" -> research().toRecord()).toJsonString

}

final class StructuredCandidateTargetSpec extends AnyWordSpec with Matchers with GivenWhenThen {
  "Structured Candidate target" should {
    "preserve exact ordered values through the generated Record codec" in {
      Given("independent annotations, multiple media, locators and distinct observed and adapter versions")
      val property = Prop.forAll(Gen.nonEmptyListOf(Gen.alphaChar)) { chars =>
        val target = StructuredCandidateTargetSpec.sample(" " + chars.mkString + " \n")
        workbenchvalue.InformationStructuredTarget.createC(target.toRecord()).toOption.contains(target) &&
          CandidateFormation.validateStructured(target).toOption.nonEmpty
      }
      When("arbitrary text is encoded and decoded")
      val result = Test.check(Test.Parameters.default.withMinSuccessfulTests(100), property)
      Then("the full typed target is identical and valid")
      result.passed shouldBe true
      result.succeeded should be >= 100
    }

    "reject malformed semantic relationships without manufacturing versions" in {
      Given("a complete structured target")
      val target = StructuredCandidateTargetSpec.sample("text")
      val invalid = Vector(
        target.copy(contents = Vector.empty),
        target.copy(sources = Vector.empty),
        target.copy(contents = target.contents :+ target.contents.head),
        target.copy(translations = target.translations.map(_.copy(contentId = "missing"))),
        target.copy(annotations = target.annotations :+ target.annotations.head),
        target.copy(annotations = Vector(target.annotations.head.copy(text = None, media = Vector.empty))),
        target.copy(annotations = Vector(target.annotations.head.copy(media = Vector.fill(2)(target.annotations.head.media.head)))))
      When("relationships and optional source versions are checked")
      val unknown = target.copy(sources = target.sources.map(_.copy(sourceVersion = None, observation = None)))
      Then("invalid structures fail and unknown source evidence remains valid and absent")
      invalid.foreach(x => CandidateFormation.validateStructured(x).toOption shouldBe None)
      CandidateFormation.validateStructured(unknown).toOption shouldBe Some(())
      unknown.sources.head.sourceVersion shouldBe None
      unknown.sources.head.derivation.get.adapterVersion shouldBe "adapter-v2"
    }

    "retain independent authored research identities and ordered synthetic structures through typed codecs" in {
      Given("portable authored report-414 correspondence and arbitrary original readings, with no extraction claim")
      val property = Prop.forAll(Gen.nonEmptyListOf(Gen.alphaChar)) { chars =>
        val target = StructuredCandidateTargetSpec.research(chars.mkString)
        workbenchvalue.InformationStructuredTarget.createC(target.toRecord()).toOption.contains(target) &&
          CandidateFormation.validateStructured(target).toOption.nonEmpty
      }
      When("the complete generated typed target is encoded and decoded")
      val checked = Test.check(Test.Parameters.default.withMinSuccessfulTests(100), property)
      Then("subject/support identities, basis, readings, PDF locations and ordered synthetic structures are exact")
      checked.passed shouldBe true
      checked.succeeded should be >= 100
      val research = StructuredCandidateTargetSpec.research().research.get
      research.subjects.take(2).flatMap(_.readings).map(r => r.original -> r.normalized) shouldBe
        Vector("8650" -> Some("9650"), "R-7" -> Some("R-1"))
      research.supports.find(_.subjectId == "apparatus-page3").get.page shouldBe 3
      research.subjects.find(_.kind.value == "table").get.table.get.columns.map(_.id) shouldBe Vector("c2", "c1")
      val graph = research.subjects.find(_.kind.value == "graph").get.graph.get
      graph.axes.map(_.id) shouldBe Vector("y", "x")
      graph.series.map(_.id) shouldBe Vector("b", "a")
      graph.points.map(point => point.seriesId -> point.id) shouldBe Vector("b" -> "p2", "a" -> "p2", "b" -> "p1")
      graph.points.head.coordinates.head.normalized shouldBe Some("2")
      graph.points.head.coordinates.head.uncertainty shouldBe Some("synthetic uncertainty")
      research.supports.foreach { support =>
        support.preparedMaterialRef shouldBe None
        support.processingRunRef shouldBe None
      }
    }

    "preserve precise numeric regions through JSON and Record codecs" in {
      Given("a decimal region whose precision exceeds binary floating point")
      val x = BigDecimal("0.123456789012345678901234567890123456789")
      val region = workbenchvalue.InformationResearchRegion(x, BigDecimal(0), BigDecimal("0.5"), BigDecimal(1), "top-left", 0)
      val json = summon[io.circe.Encoder[workbenchvalue.InformationResearchRegion]].apply(region)
      val decoded = new org.goldenport.record.io.RecordDecoder().json(json.noSpaces).toOption.get
      When("the generated Circe and Record readers reconstruct the same region")
      val fromjson = io.circe.parser.decode[workbenchvalue.InformationResearchRegion](json.noSpaces)
      val fromrecord = workbenchvalue.InformationResearchRegion.createC(decoded)
      Then("the coordinates are numeric and retain their exact decimal values")
      json.hcursor.get[BigDecimal]("x").toOption shouldBe Some(x)
      fromjson.toOption shouldBe Some(region)
      fromrecord.toOption shouldBe Some(region)
      workbenchvalue.InformationResearchRegion.createC(region.toRecord()).toOption shouldBe Some(region)
      val invalid = org.goldenport.record.Record.data("x" -> Double.NaN, "y" -> 0, "width" -> 1,
        "height" -> 1, "origin" -> "top-left", "rotation" -> 0)
      workbenchvalue.InformationResearchRegion.createC(invalid).toOption shouldBe None
      val malformed = new org.goldenport.record.io.RecordDecoder().json(
        """{"x":"not-a-number","y":0,"width":1,"height":1,"origin":"top-left","rotation":0}""").toOption.get
      workbenchvalue.InformationResearchRegion.createC(malformed).toOption shouldBe None
    }

    "validate exact decimal region edges with scientific notation" in {
      Given("a research support with bounded scientific decimal coordinates")
      val target = StructuredCandidateTargetSpec.research()
      val research = target.research.get
      val support = research.supports.head
      val region = support.region.get
      def _validate_(location: workbenchvalue.InformationResearchRegion): Boolean = {
        val updated = research.copy(supports = research.supports.updated(0, support.copy(region = Some(location))))
        CandidateFormation.validateStructured(target.copy(research = Some(updated))).toOption.nonEmpty
      }
      When("a small positive start, a coordinate beyond the page, and an exact edge are checked")
      val small = _validate_(region.copy(x = BigDecimal("1e-100"), width = BigDecimal("0.5")))
      val beyond = _validate_(region.copy(x = BigDecimal("1e+100"), width = BigDecimal("0.5")))
      val edge = _validate_(region.copy(x = BigDecimal("0.75"), width = BigDecimal("0.25")))
      val overedge = _validate_(region.copy(x = BigDecimal("0.75"), width = BigDecimal("0.250000000000000000000000000000000001")))
      Then("only nonnegative rectangles whose exact endpoint fits are accepted")
      small shouldBe true
      beyond shouldBe false
      edge shouldBe true
      overedge shouldBe false
    }

    "validate compact coordinates across the decimal scale boundary" in {
      Given("compact decimal coordinates at the extreme supported scales")
      val target = StructuredCandidateTargetSpec.research()
      val research = target.research.get
      val support = research.supports.head
      val region = support.region.get
      def _validate_(location: workbenchvalue.InformationResearchRegion): Boolean = {
        val updated = research.copy(supports = research.supports.updated(0, support.copy(region = Some(location))))
        CandidateFormation.validateStructured(target.copy(research = Some(updated))).toOption.nonEmpty
      }
      When("the tiny start is paired with spans on both sides of one half and an oversized start is checked")
      val tiny = StructuredCandidateTargetSpec._tiny_coordinate
      val smallspan = _validate_(region.copy(x = tiny, width = BigDecimal("0.5")))
      val largespan = _validate_(region.copy(x = tiny, width = BigDecimal("0.75")))
      val oversized = _validate_(region.copy(x = StructuredCandidateTargetSpec._oversized_coordinate, width = tiny))
      Then("the fitting regions are accepted and the impossible region is rejected")
      smallspan shouldBe true
      largespan shouldBe true
      oversized shouldBe false
    }

    "reject malformed research locations, ambiguous identities and dangling ordered relationships" in {
      Given("typed research subjects with explicit support and source observation correspondence")
      val target = StructuredCandidateTargetSpec.research()
      val research = target.research.get
      val support = research.supports.head
      val subject = research.subjects.head
      val invalid = Vector(
        research.copy(subjects = research.subjects :+ subject),
        research.copy(supports = research.supports :+ support),
        research.copy(subjects = research.subjects.updated(0, subject.copy(supportIds = Vector("unknown")))),
        research.copy(subjects = research.subjects.updated(0, subject.copy(contextSubjectIds = Vector("unknown")))),
        research.copy(supports = research.supports.updated(0, support.copy(subjectId = "unknown"))),
        research.copy(supports = research.supports.updated(0, support.copy(page = 0))),
        research.copy(supports = research.supports.updated(0, support.copy(resourceId = "unknown"))),
        research.copy(supports = research.supports.updated(0, support.copy(sourceObservation = support.sourceObservation.copy(id = "unknown")))),
        research.copy(supports = research.supports.updated(0, support.copy(region = support.region.map(_.copy(x = BigDecimal("-0.1")))))),
        research.copy(supports = research.supports.updated(0, support.copy(region = support.region.map(_.copy(width = 0))))),
        research.copy(supports = research.supports.updated(0, support.copy(region = support.region.map(_.copy(height = BigDecimal("0.9")))))),
        research.copy(supports = research.supports.updated(0, support.copy(region = support.region.map(_.copy(x = BigDecimal("0.500000000000000000000000000000000001"), width = BigDecimal("0.5")))))),
        research.copy(supports = research.supports.updated(0, support.copy(region = support.region.map(_.copy(rotation = 45))))),
        research.copy(supports = research.supports.updated(0, support.copy(region = support.region.map(_.copy(origin = "bottom-left"))))))
      When("each malformed effective target is validated")
      val results = invalid.map(r => CandidateFormation.validateStructured(target.copy(research = Some(r))))
      Then("each fails rather than inventing or reconciling subject, source or location facts")
      results.foreach(_.toOption shouldBe None)
      val tableindex = research.subjects.indexWhere(_.table.nonEmpty)
      val table = research.subjects(tableindex)
      val badtable = table.copy(table = table.table.map(t => t.copy(cells = t.cells.map(_.copy(columnId = "unknown")))))
      CandidateFormation.validateStructured(target.copy(research = Some(research.copy(subjects = research.subjects.updated(tableindex, badtable))))).toOption shouldBe None
      val graphindex = research.subjects.indexWhere(_.graph.nonEmpty)
      val graph = research.subjects(graphindex)
      val structure = graph.graph.get
      val point = structure.points.head
      val invalidgraphs = Vector(
        structure.copy(points = structure.points.updated(0, point.copy(seriesId = "unknown"))),
        structure.copy(points = structure.points.filterNot(_.seriesId == "a")),
        structure.copy(points = structure.points :+ point),
        structure.copy(points = structure.points.updated(0, point.copy(id = " "))),
        structure.copy(points = structure.points.updated(0, point.copy(coordinates = point.coordinates.map(_.copy(axisId = "unknown"))))),
        structure.copy(points = structure.points.updated(0, point.copy(coordinates = point.coordinates.take(1)))),
        structure.copy(points = structure.points.updated(0, point.copy(coordinates = Vector.fill(2)(point.coordinates.head)))),
        structure.copy(points = structure.points.updated(0, point.copy(coordinates = point.coordinates.updated(0, point.coordinates.head.copy(original = " "))))),
        structure.copy(points = structure.points.updated(0, point.copy(coordinates = point.coordinates.updated(0, point.coordinates.head.copy(normalized = Some(" ")))))))
      invalidgraphs.foreach { invalidgraph =>
        val badgraph = graph.copy(graph = Some(invalidgraph))
        CandidateFormation.validateStructured(target.copy(research = Some(research.copy(subjects = research.subjects.updated(graphindex, badgraph))))).toOption shouldBe None
      }
    }

    "decode a scalar target from the original wire shape" in {
      Given("a scalar JSON target saved before the structured field existed")
      val legacytext = """{"content":" legacy ","context":" context ","evidenceRefs":[],"preparedMaterialRefs":[],"sourceRunRef":null,"sourceContextRef":null,"groundingRefs":[],"mappingRefs":[]}"""
      val json = io.circe.parser.parse(legacytext).toOption.get
      When("the current typed decoder reads it")
      val decoded = new org.goldenport.record.io.RecordDecoder().json(legacytext)
        .flatMap(workbenchvalue.CandidateApprovalTarget.createC)
      Then("the absent field stays absent and scalar text is unchanged")
      json.hcursor.downField("structured").succeeded shouldBe false
      decoded.toOption.map(_.structured) shouldBe Some(None)
      decoded.toOption.map(_.content.value) shouldBe Some(" legacy ")
    }
  }
}
