package org.simplemodeling.textus.knowledgeworkbench.impl

import org.goldenport.Consequence
import org.goldenport.cncf.entity.EntityRevisionCarrier
import org.simplemodeling.textus.knowledgeworkbench.{entity, value}

/*
 * @since   Oct. 30, 2026
 * @version Oct. 30, 2026
 */
object SemanticProposal {
  def validIsbn(text: String): Boolean =
    text.matches("97[89][0-9]{10}") && text.zipWithIndex.map { case (digit, index) =>
      digit.asDigit * (if (index % 2 == 0) 1 else 3)
    }.sum % 10 == 0

  def propose(source: EntityRevisionCarrier[entity.Information]): value.SemanticProposal = {
    val context = SemanticContext.bounded
    val isbns = "(?<![0-9])97[89](?:[- ]?[0-9]){10}(?![0-9])".r
      .findAllIn(source.entity.target.content).map(_.filter(_.isDigit)).filter(validIsbn).toVector.distinct
    val outcome = if (isbns.isEmpty) "unknown" else if (isbns.size == 1) "known" else "ambiguous"
    val alternatives = isbns.map { isbn => value.SemanticTarget(source.entity.id, source.revision.value,
      context.id, context.revision, "publication", "ISBN " + isbn,
      Vector(value.SemanticBinding("isbn", "publication", isbn)), outcome,
      "Checksum-valid ISBN supplied in immutable Information content; names require explicit review/correction.", context.provider) }
    value.SemanticProposal(source.entity.id, source.revision.value, context, outcome, alternatives)
  }

  def validate(target: value.SemanticTarget, source: EntityRevisionCarrier[entity.Information]): Consequence[Unit] = {
    val context = SemanticContext.bounded
    val bindings = target.bindings
    val validbindings = bindings.nonEmpty && bindings.forall { binding =>
      val expected = binding.predicate match {
        case "isbn" | "title" => "publication"
        case "author" => "person"
        case "publisher" => "organization"
        case _ => ""
      }
      expected.nonEmpty && binding.conceptId == expected && binding.value.trim.nonEmpty &&
        (binding.predicate != "isbn" || validIsbn(binding.value))
    }
    if (target.informationId != source.entity.id || target.informationRevision != source.revision.value)
      Consequence.stateConflict("Semantic target refers to a different Information or revision")
    else if (target.contextId != context.id || target.contextRevision != context.revision)
      Consequence.stateConflict("Semantic context revision is unavailable")
    else if (!context.concepts.contains(target.interpretation) || target.label.trim.isEmpty ||
        target.rationale.trim.isEmpty || !Set(context.provider, "manual-correction").contains(target.provider) ||
        !Set("known", "ambiguous", "unknown").contains(target.outcome) || !validbindings)
      Consequence.argumentInvalid("Semantic target requires declared vocabulary, complete mappings and attributed rationale")
    else Consequence.unit
  }

  def eligible(target: value.SemanticTarget): Consequence[Unit] =
    if (target.outcome == "known") Consequence.unit
    else Consequence.stateConflict("Resolve unknown or ambiguous semantics before approval and formation")
}
