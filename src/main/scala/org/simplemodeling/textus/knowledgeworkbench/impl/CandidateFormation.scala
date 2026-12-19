package org.simplemodeling.textus.knowledgeworkbench.impl

import java.time.Instant
import domain.CandidateDecisionKind
import org.goldenport.Consequence
import org.goldenport.cncf.entity.EntityRevisionCarrier
import org.simplemodeling.textus.knowledgeworkbench.{entity, value}

/*
 * @since   Oct. 27, 2026
 *  version Oct. 28, 2026
 * @version Nov. 28, 2026
 */
private[knowledgeworkbench] object CandidateFormation {
  def target(candidate: entity.InformationCandidate): Option[value.CandidateApprovalTarget] =
    candidate.content.map(content => value.CandidateApprovalTarget(
      content, candidate.context, candidate.evidenceRefs, candidate.preparedMaterialRefs,
      candidate.sourceRunRef, candidate.sourceContextRef, candidate.groundingRefs, candidate.mappingRefs,
      candidate.structured
    ))

  def eligible(target: Option[value.CandidateApprovalTarget]): Boolean =
    target.exists(t => t.evidenceRefs.nonEmpty && t.evidenceRefs.forall { reference =>
      reference.id.trim.nonEmpty && reference.kind.trim.nonEmpty &&
        reference.retrievalState.contains("available") &&
        (reference.revision.exists(_.trim.nonEmpty) || reference.snapshotRef.exists(_.trim.nonEmpty))
    })

  def result(snapshot: EntityRevisionCarrier[entity.InformationCandidate]): value.CandidateWorkResult = {
    val selected = target(snapshot.entity)
    val state = _state(snapshot.entity, selected)
    value.CandidateWorkResult(snapshot.entity, snapshot.revision.value, CandidateAdmission.state(snapshot.entity, state),
      eligible(selected), state == "Approved" && eligible(selected), selected)
  }

  def edit(
    snapshot: EntityRevisionCarrier[entity.InformationCandidate],
    input: value.CandidateWorkEdit,
    actor: String,
    instant: Instant
  ): Consequence[Option[entity.InformationCandidate]] = {
    val candidate = snapshot.entity.copy(content = Some(input.content), context = input.context,
      evidenceRefs = input.evidenceRefs, groundingRefs = input.groundingRefs, mappingRefs = input.mappingRefs,
      structured = if (input.clearStructured.contains(true)) None else input.structured.orElse(snapshot.entity.structured))
    for {
      _ <- _revision(snapshot, input.expectedRevision)
      _ <- if (input.clearStructured.contains(true) && input.structured.nonEmpty)
        Consequence.argumentFieldInvalid("clearStructured", "clear or replace structured target, not both", "conflicting intent")
      else Consequence.unit
      _ <- _references(candidate)
      _ <- validateCandidateStructure(candidate)
      _ <- _reason(input.reason.value)
      selected <- target(candidate).map(Consequence.success).getOrElse(
        Consequence.stateConflict("Candidate content is required"))
    } yield {
      val state = result(snapshot).state
      if (target(snapshot.entity).contains(selected) && state != "Held" && state != "Rejected") None
      else Some(candidate.copy(decisions = snapshot.entity.decisions :+
        value.CandidateReviewDecision(CandidateDecisionKind.edit, actor, instant.toString, input.reason, selected)))
    }
  }

  def validateStructured(target: value.InformationStructuredTarget): Consequence[Unit] = {
    def _nonblank_(s: String): Boolean = s.trim.nonEmpty
    def _optional_(s: Option[String]): Boolean = s.forall(_nonblank_)
    val ids = target.contents.map(_.id)
    val annotationids = target.annotations.map(_.id)
    val valid = target.contents.nonEmpty && target.sources.nonEmpty &&
      ids.distinct.size == ids.size && annotationids.distinct.size == annotationids.size &&
      target.contents.forall(x => _nonblank_(x.id) && _nonblank_(x.text) && _optional_(x.language)) &&
      target.translations.forall(x => ids.contains(x.contentId) && _nonblank_(x.text) && _nonblank_(x.language)) &&
      target.annotations.forall(x => _nonblank_(x.id) && _optional_(x.text) &&
        (x.text.nonEmpty || x.media.nonEmpty) && x.media.map(_.id).distinct.size == x.media.size &&
        x.media.forall(m => _nonblank_(m.id) && _nonblank_(m.resourceId) &&
          _nonblank_(m.mediaType) && _optional_(m.sourceVersion))) &&
      target.contexts.forall(x => _nonblank_(x.kind) && _nonblank_(x.value)) &&
      target.sources.forall(x => _nonblank_(x.materialId) && _nonblank_(x.resourceId) &&
        _optional_(x.sourceVersion) && _optional_(x.observation) &&
        x.workbookCells.forall(c => _nonblank_(c.sheet) && _nonblank_(c.row) && _nonblank_(c.column)) &&
        x.originalBooks.forall(b => _nonblank_(b.reference) && _optional_(b.page)) &&
        x.derivation.forall(d => _nonblank_(d.adapterId) && _nonblank_(d.adapterVersion) &&
          _nonblank_(d.profileId) && _nonblank_(d.profileVersion))) &&
      target.research.forall(_valid_research(target, _))
    if (valid) Consequence.unit
    else Consequence.argumentFieldInvalid("structured", "valid structured target and source references", "invalid structured target")
  }

  // Both public effect paths use the same selected typed target and supplied provenance.
  // This checks correspondence only: it performs no provider/source IO or readiness promotion.
  def validateCandidateStructure(candidate: entity.create.InformationCandidate): Consequence[Unit] =
    candidate.structured.fold(Consequence.unit) { target =>
      validateStructured(target).flatMap(_ => _research_provenance(target,
        candidate.evidenceRefs, candidate.preparedMaterialRefs, candidate.sourceRunRef,
        candidate.sourceContextRef.toVector))
    }

  def validateCandidateStructure(candidate: entity.InformationCandidate): Consequence[Unit] =
    candidate.structured.fold(Consequence.unit) { target =>
      validateStructured(target).flatMap(_ => _research_provenance(target,
        candidate.evidenceRefs, candidate.preparedMaterialRefs, candidate.sourceRunRef,
        candidate.sourceContextRef.toVector ++ candidate.groundingRefs ++ candidate.mappingRefs))
    }

  private def _research_provenance(
    target: value.InformationStructuredTarget,
    evidence: Vector[value.ProposalReference],
    prepared: Vector[value.ProposalReference],
    run: Option[value.ProposalReference],
    context: Vector[value.ProposalReference]
  ): Consequence[Unit] = {
    val valid = target.research.forall(_.supports.forall { support =>
      evidence.count(_.id == support.sourceObservation.id) == 1 &&
        evidence.contains(support.sourceObservation) &&
        (support.visualRefs ++ support.derivedRefs).forall(reference =>
          evidence.count(_.id == reference.id) == 1 && evidence.contains(reference)) &&
        support.contextRefs.forall(reference =>
          (evidence ++ context).count(_.id == reference.id) == 1 && (evidence ++ context).contains(reference)) &&
        support.preparedMaterialRef.forall(reference =>
          reference.kind == "prepared-material" && prepared.count(_.id == reference.id) == 1 && prepared.contains(reference)) &&
        support.processingRunRef.forall(reference =>
          reference.kind == "processing-run" && run.contains(reference) && support.preparedMaterialRef.nonEmpty)
    })
    if (valid) Consequence.unit
    else Consequence.argumentFieldInvalid("structured.research", "exact retained evidence/material/run correspondence", "inconsistent research provenance")
  }

  private def _valid_research(target: value.InformationStructuredTarget, research: value.InformationResearchTarget): Boolean = {
    def _nonblank_(text: String): Boolean = text.trim.nonEmpty
    def _optional_(text: Option[String]): Boolean = text.forall(_nonblank_)
    def _unique_(ids: Vector[String]): Boolean = ids.forall(_nonblank_) && ids.distinct.size == ids.size
    def _reference_(reference: value.ProposalReference): Boolean =
      _nonblank_(reference.id) && _nonblank_(reference.kind) &&
        Vector(reference.revision, reference.snapshotRef, reference.retrievalState,
          reference.retentionUntil, reference.limitation).flatten.forall(_nonblank_)
    def _reading_(reading: value.InformationResearchReading): Boolean =
      _nonblank_(reading.original) && _optional_(reading.normalized) && _optional_(reading.uncertainty)
    def _axis_fits_(start: BigDecimal, extent: BigDecimal): Boolean = {
      val first = start.bigDecimal
      val second = extent.bigDecimal
      val (larger, smaller) = if (first.compareTo(second) >= 0) (first, second) else (second, first)
      val one = java.math.BigDecimal.ONE
      val half = new java.math.BigDecimal("0.5")
      // Two values at most one half fit without scale-aligning an exact sum.
      larger.compareTo(half) <= 0 ||
        (larger.compareTo(one) <= 0 && smaller.compareTo(one.subtract(larger)) <= 0)
    }
    def _region_(region: value.InformationResearchRegion): Boolean =
      region.x >= 0 && region.y >= 0 && region.width > 0 && region.height > 0 &&
        _axis_fits_(region.x, region.width) && _axis_fits_(region.y, region.height) &&
        region.origin == "top-left" && Vector(0, 90, 180, 270).contains(region.rotation)
    def _table_(table: value.InformationResearchTable): Boolean = {
      val rows = table.rows.map(_.id)
      val columns = table.columns.map(_.id)
      val pairs = table.cells.map(cell => (cell.rowId, cell.columnId))
      rows.nonEmpty && columns.nonEmpty && _unique_(rows) && _unique_(columns) &&
        table.rows.forall(row => _optional_(row.label)) &&
        table.columns.forall(column => _nonblank_(column.label) && _optional_(column.unit)) &&
        pairs.distinct.size == pairs.size && table.cells.nonEmpty &&
        table.cells.forall(cell => rows.contains(cell.rowId) && columns.contains(cell.columnId) &&
          cell.readings.nonEmpty && cell.readings.forall(_reading_))
    }
    def _graph_(graph: value.InformationResearchGraph): Boolean = {
      val axes = graph.axes.map(_.id)
      val seriesids = graph.series.map(_.id)
      val pairs = graph.points.map(point => (point.seriesId, point.id))
      axes.nonEmpty && _unique_(axes) && graph.labels.forall(_nonblank_) && graph.legend.forall(_nonblank_) &&
        graph.axes.forall(axis => _nonblank_(axis.label) && _optional_(axis.unit)) &&
        seriesids.nonEmpty && _unique_(seriesids) && graph.series.forall(series =>
          _nonblank_(series.label) && graph.points.exists(_.seriesId == series.id)) &&
        pairs.distinct.size == pairs.size && graph.points.forall { point =>
          val coordinates = point.coordinates.map(_.axisId)
          seriesids.contains(point.seriesId) && _nonblank_(point.id) &&
            _unique_(coordinates) && coordinates.toSet == axes.toSet && point.coordinates.forall(c =>
              _nonblank_(c.original) && _optional_(c.normalized) && _optional_(c.uncertainty))
        }
    }
    val subjectids = research.subjects.map(_.id)
    val supportids = research.supports.map(_.id)
    research.subjects.nonEmpty && research.supports.nonEmpty && _unique_(subjectids) && _unique_(supportids) &&
      research.subjects.forall { subject =>
        Vector("statement", "figure", "diagram", "graph", "table").contains(subject.kind.value) &&
          Vector("sourceStatement", "authorInterpretation", "generatedHypothesis").contains(subject.basis.value) &&
          subject.supportIds.nonEmpty && _unique_(subject.supportIds) && subject.supportIds.forall { id =>
          research.supports.exists(support => support.id == id && support.subjectId == subject.id)
        } && _unique_(subject.contextSubjectIds) &&
          subject.contextSubjectIds.forall(id => id != subject.id && subjectids.contains(id)) &&
          subject.labels.forall(_nonblank_) && _optional_(subject.caption) &&
          subject.readings.forall(_reading_) &&
          (subject.readings.nonEmpty || subject.caption.nonEmpty || subject.table.nonEmpty || subject.graph.nonEmpty) &&
          subject.table.forall(table => subject.kind.value == "table" && _table_(table)) &&
          subject.graph.forall(graph => subject.kind.value == "graph" && _graph_(graph)) &&
          (subject.kind.value != "table" || subject.table.nonEmpty) &&
          (subject.kind.value != "graph" || subject.graph.nonEmpty)
      } && research.supports.forall { support =>
        research.subjects.exists(subject => subject.id == support.subjectId && subject.supportIds.contains(support.id)) &&
          _nonblank_(support.materialId) && _nonblank_(support.resourceId) &&
          support.sourceObservation.kind == "source-observation" && _reference_(support.sourceObservation) &&
          target.sources.count(source => source.materialId == support.materialId && source.resourceId == support.resourceId &&
            source.observation.contains(support.sourceObservation.id)) == 1 &&
          support.page >= 1 && _optional_(support.pageLabel) && support.region.forall(_region_) &&
          (support.visualRefs ++ support.derivedRefs ++ support.contextRefs ++
            support.preparedMaterialRef.toVector ++ support.processingRunRef.toVector).forall(_reference_) &&
          _unique_(support.visualRefs.map(_.id)) && _unique_(support.derivedRefs.map(_.id)) && _unique_(support.contextRefs.map(_.id))
      }
  }

  def decide(
    snapshot: EntityRevisionCarrier[entity.InformationCandidate],
    input: value.CandidateWorkDecision,
    actor: String,
    instant: Instant
  ): Consequence[entity.InformationCandidate] = {
    val current = result(snapshot)
    val decision = input.decision.value
    val permitted = decision match {
      case "review" => (current.state == "Draft" || current.state == "Held") && current.reviewEligible
      case "approve" => current.state == "Reviewing" && current.reviewEligible
      case "hold" | "reject" => true
      case _ => false
    }
    for {
      _ <- _revision(snapshot, input.expectedRevision)
      _ <- _reason(input.reason.value)
      _ <- if (permitted) Consequence.success(())
           else Consequence.stateConflict("Candidate decision is not eligible for the current target and review state")
      selected <- current.target.map(Consequence.success).getOrElse(
        Consequence.stateConflict("Candidate content is required before a decision"))
    } yield snapshot.entity.copy(decisions = snapshot.entity.decisions :+
      value.CandidateReviewDecision(input.decision, actor, instant.toString, input.reason, selected))
  }

  private def _state(candidate: entity.InformationCandidate, selected: Option[value.CandidateApprovalTarget]): String =
    candidate.decisions.lastOption.filter(event => selected.contains(event.target)).map(_.decision.value) match {
      case Some("review") => "Reviewing"
      case Some("approve") => "Approved"
      case Some("hold") => "Held"
      case Some("reject") => "Rejected"
      case _ => "Draft"
    }

  private def _revision(snapshot: EntityRevisionCarrier[entity.InformationCandidate], expected: Long): Consequence[Unit] =
    if (expected == snapshot.revision.value) Consequence.success(())
    else Consequence.stateConflict("Candidate revision differs from the observed revision")

  private def _reason(reason: String): Consequence[Unit] =
    if (reason.trim.nonEmpty) Consequence.success(())
    else Consequence.argumentFieldInvalid("reason", "nonblank decision reason", reason)

  private def _references(candidate: entity.InformationCandidate): Consequence[Unit] = {
    val references = candidate.evidenceRefs ++ candidate.groundingRefs ++ candidate.mappingRefs
    val valid = candidate.evidenceRefs.nonEmpty && references.forall { reference =>
      reference.id.trim.nonEmpty && reference.kind.trim.nonEmpty &&
        Vector(reference.revision, reference.snapshotRef, reference.retrievalState,
          reference.retentionUntil, reference.limitation).flatten.forall(_.trim.nonEmpty)
    }
    if (valid) Consequence.success(())
    else Consequence.argumentFieldInvalid("evidenceRefs", "nonempty evidence and nonblank supplied reference fields", "invalid references")
  }
}
