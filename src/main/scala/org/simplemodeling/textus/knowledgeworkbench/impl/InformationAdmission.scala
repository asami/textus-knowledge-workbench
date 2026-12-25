package org.simplemodeling.textus.knowledgeworkbench.impl

import java.time.Instant
import scala.util.Try
import org.goldenport.Consequence
import org.goldenport.cncf.entity.EntityRevisionCarrier
import org.simplemodeling.model.datatype.EntityId
import org.simplemodeling.textus.knowledgeworkbench.{entity, value}

/*
 * @since   Oct. 28, 2026
 * @version Dec. 11, 2026
 */
private[knowledgeworkbench] object InformationAdmission {
  def identity(id: EntityId): Consequence[Unit] =
    if (id.collection == entity.Information.collectionId) Consequence.unit
    else Consequence.argumentFieldInvalid("id", "native Information collection identity", id.print)

  def validate(input: value.AdmitInformation): Consequence[Unit] = {
    val target = input.target
    val references = target.evidenceRefs ++ target.preparedMaterialRefs ++
      target.sourceRunRef.toVector ++ target.sourceContextRef.toVector ++ target.groundingRefs ++ target.mappingRefs
    for {
      _ <- identity(input.id)
      _ <- if (input.candidateRevision > 0) Consequence.unit
           else Consequence.argumentFieldInvalid("candidateRevision", "positive observed Candidate revision", input.candidateRevision.toString)
      _ <- if (target.content.trim.nonEmpty) Consequence.unit
           else Consequence.argumentFieldInvalid("target.content", "nonblank approved content", target.content)
      _ <- target.structured.fold(Consequence.unit)(_validate_structured)
      _ <- InformationResearchAdmission.validate(target)
      _ <- if (input.approval.actor.trim.nonEmpty && input.approval.reason.trim.nonEmpty &&
                 Try(Instant.parse(input.approval.occurredAt)).isSuccess) Consequence.unit
           else Consequence.argumentFieldInvalid("approval", "attributed human approval with ISO instant and nonblank reason", "invalid approval")
      _ <- if (references.forall(reference => reference.id.trim.nonEmpty && reference.kind.trim.nonEmpty &&
                 Vector(reference.revision, reference.snapshotRef, reference.retrievalState,
                   reference.retentionUntil, reference.limitation).flatten.forall(_.trim.nonEmpty))) Consequence.unit
           else Consequence.argumentFieldInvalid("target", "nonblank supplied reference fields", "invalid reference")
      _ <- if (target.evidenceRefs.nonEmpty && target.evidenceRefs.forall(reference =>
                 reference.retrievalState.contains("available") &&
                   (reference.revision.nonEmpty || reference.snapshotRef.nonEmpty))) Consequence.unit
           else Consequence.argumentFieldInvalid("target.evidenceRefs", "reviewed available Evidence with revision or snapshot", "ineligible evidence")
    } yield ()
  }

  private def _validate_structured(target: value.InformationStructuredTarget): Consequence[Unit] = {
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
          _nonblank_(d.profileId) && _nonblank_(d.profileVersion)))
    if (valid) Consequence.unit
    else Consequence.argumentFieldInvalid("target.structured", "valid structured target and source references", "invalid structured target")
  }

  def result(snapshot: EntityRevisionCarrier[entity.Information]): value.InformationResult =
    value.InformationResult(snapshot.entity, snapshot.revision.value)
}
