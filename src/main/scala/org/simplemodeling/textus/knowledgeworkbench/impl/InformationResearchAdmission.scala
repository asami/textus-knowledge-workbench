package org.simplemodeling.textus.knowledgeworkbench.impl

import org.goldenport.Consequence
import org.simplemodeling.textus.knowledgeworkbench.value.*

private[knowledgeworkbench] object InformationResearchAdmission {
  def validate(target: InformationTarget): Consequence[Unit] = {
    val valid = target.structured.forall(structure =>
      structure.research.forall(research =>
        _valid_structure(structure, research) &&
        research.supports.forall(support => _admitted_support(target, support))))
    if (valid) Consequence.unit
    else Consequence.argumentFieldInvalid(
      "target.structured.research",
      "Research subjects linked to exact admitted source evidence",
      "Invalid research support")
  }

  private def _valid_structure(structure: InformationStructuredTarget, research: InformationResearchTarget): Boolean = {
    val subjects = research.subjects.map(x => x.id -> x).toMap
    val supports = research.supports.map(x => x.id -> x).toMap
    research.subjects.nonEmpty && research.supports.nonEmpty &&
      _distinct(research.subjects.map(_.id)) && _distinct(research.supports.map(_.id)) &&
      research.subjects.forall { subject =>
        Set("statement", "figure", "diagram", "table", "graph").contains(subject.kind.value) &&
          Set("sourceStatement", "authorInterpretation", "generatedHypothesis").contains(subject.basis.value) &&
          subject.supportIds.nonEmpty && _distinct(subject.supportIds) &&
          subject.supportIds.forall(id => supports.get(id).exists(_.subjectId == subject.id)) &&
          _distinct(subject.contextSubjectIds) &&
          subject.contextSubjectIds.forall(id => id != subject.id && subjects.contains(id)) &&
          subject.caption.forall(_nonblank) && subject.labels.forall(_nonblank) &&
          subject.readings.forall(_valid_reading) &&
          ((subject.kind.value == "table") == subject.table.nonEmpty) &&
          ((subject.kind.value == "graph") == subject.graph.nonEmpty) &&
          subject.table.forall(_valid_table) && subject.graph.forall(_valid_graph)
      } &&
      research.supports.forall { support =>
        val source = support.sourceObservation
        subjects.get(support.subjectId).exists(_.supportIds.contains(support.id)) &&
          _nonblank(support.materialId) && _nonblank(support.resourceId) &&
          source.kind == "source-observation" && support.page > 0 &&
          support.pageLabel.forall(_nonblank) && support.region.forall(_valid_region) &&
          _valid_reference(source) &&
          structure.sources.count(x =>
            x.materialId == support.materialId && x.resourceId == support.resourceId &&
              x.observation.contains(source.id)) == 1 &&
          Vector(support.visualRefs, support.derivedRefs, support.contextRefs).forall(refs =>
            _distinct(refs.map(_.id)) && refs.forall(_valid_reference)) &&
          support.preparedMaterialRef.forall(_valid_reference) &&
          support.processingRunRef.forall(_valid_reference)
      }
  }

  private def _admitted_support(target: InformationTarget, support: InformationResearchSupport): Boolean = {
    val context = target.evidenceRefs ++ target.groundingRefs ++ target.mappingRefs ++
      target.sourceContextRef.toVector
    _contains_reference(target.evidenceRefs, support.sourceObservation) &&
      (support.visualRefs ++ support.derivedRefs).forall(_contains_reference(target.evidenceRefs, _)) &&
      support.contextRefs.forall(_contains_reference(context, _)) &&
      support.preparedMaterialRef.forall(ref =>
        ref.kind == "prepared-material" && _contains_reference(target.preparedMaterialRefs, ref)) &&
      support.processingRunRef.forall(ref =>
        ref.kind == "processing-run" && target.sourceRunRef.contains(ref) &&
          support.preparedMaterialRef.nonEmpty)
  }

  private def _contains_reference(refs: Vector[ProposalReference], ref: ProposalReference): Boolean =
    refs.count(_.id == ref.id) == 1 && refs.contains(ref)

  private def _valid_reference(ref: ProposalReference): Boolean =
    _nonblank(ref.id) && _nonblank(ref.kind) &&
      Vector(ref.revision, ref.snapshotRef, ref.retrievalState,
        ref.retentionUntil, ref.limitation).flatten.forall(_nonblank)

  private def _valid_region(region: InformationResearchRegion): Boolean =
    _fits_axis(region.x, region.width) && _fits_axis(region.y, region.height) &&
      region.origin == "top-left" && Set(0, 90, 180, 270).contains(region.rotation)

  private def _fits_axis(start: BigDecimal, span: BigDecimal): Boolean =
    start >= 0 && span > 0 &&
      start.bigDecimal.add(span.bigDecimal).compareTo(java.math.BigDecimal.ONE) <= 0

  private def _valid_reading(reading: InformationResearchReading): Boolean =
    _nonblank(reading.original) && reading.normalized.forall(_nonblank) &&
      reading.uncertainty.forall(_nonblank)

  private def _valid_table(table: InformationResearchTable): Boolean = {
    val rows = table.rows.map(_.id)
    val columns = table.columns.map(_.id)
    val cells = table.cells.map(x => x.rowId -> x.columnId)
    rows.nonEmpty && columns.nonEmpty && _distinct(rows) && _distinct(columns) &&
      cells.nonEmpty && cells.distinct == cells && table.rows.forall(_.label.forall(_nonblank)) &&
      table.columns.forall(x => _nonblank(x.label) && x.unit.forall(_nonblank)) &&
      table.cells.forall(x =>
        rows.contains(x.rowId) && columns.contains(x.columnId) &&
          x.readings.nonEmpty && x.readings.forall(_valid_reading))
  }

  private def _valid_graph(graph: InformationResearchGraph): Boolean = {
    val axes = graph.axes.map(_.id)
    val series = graph.series.map(_.id)
    val points = graph.points.map(x => x.seriesId -> x.id)
    axes.nonEmpty && series.nonEmpty && _distinct(axes) && _distinct(series) &&
      graph.labels.forall(_nonblank) && graph.legend.forall(_nonblank) &&
      graph.axes.forall(x => _nonblank(x.label) && x.unit.forall(_nonblank)) &&
      graph.series.forall(x => _nonblank(x.label) && points.exists(_._1 == x.id)) &&
      points.distinct == points && graph.points.forall { point =>
        val coordinates = point.coordinates.map(_.axisId)
        _nonblank(point.id) && series.contains(point.seriesId) &&
          _distinct(coordinates) && coordinates.toSet == axes.toSet &&
          point.coordinates.forall(x =>
            _nonblank(x.original) && x.normalized.forall(_nonblank) &&
              x.uncertainty.forall(_nonblank))
      }
  }

  private def _distinct(values: Vector[String]): Boolean =
    values.distinct == values && values.forall(_nonblank)

  private def _nonblank(value: String): Boolean = value.trim.nonEmpty
}
