package org.simplemodeling.textus.knowledgeworkbench.impl

import java.time.Instant
import cats.syntax.all.*
import org.goldenport.Consequence
import org.goldenport.cncf.action.ActionCall
import org.goldenport.cncf.entity.EntityRevisionCarrier
import org.goldenport.cncf.knowledge.KnowledgeOwnerReference
import org.goldenport.cncf.security.SecuritySubject
import org.goldenport.cncf.unitofwork.ExecUowM
import org.goldenport.protocol.operation.OperationResponse
import org.simplemodeling.model.datatype.EntityId
import org.simplemodeling.textus.knowledgeworkbench.{KnowledgeWorkbenchComponent, entity, value}
import KnowledgeWorkbenchComponent.KnowledgeFormationService.*

/*
 * @since   Oct. 30, 2026
 * @version Oct. 30, 2026
 */
object KnowledgeFormationActions {
  def propose(core: ActionCall.Core, action: SemanticSourceSelection): ProposeSemanticsActionCall = ProposeCall(core, action)
  def validate(core: ActionCall.Core, action: ValidateSemanticTarget): ValidateSemanticTargetActionCall = ValidateCall(core, action)
  def form(core: ActionCall.Core, action: FormKnowledge): FormKnowledgeActionCall = FormCall(core, action)
  def get(core: ActionCall.Core, action: KnowledgeFormationSelection): GetFormedKnowledgeActionCall = GetCall(core, action)
  def find(core: ActionCall.Core, action: FindFormedKnowledge): FindFormedKnowledgeActionCall = FindCall(core, action)

  private final case class ProposeCall(core: ActionCall.Core, override val action: SemanticSourceSelection)
      extends ProposeSemanticsActionCall with KnowledgeFormationCallSupport {
    protected def build_Program: ExecUowM[OperationResponse] = for {
      _ <- exec_from(formationAuthenticated())
      input <- exec_from(value.SemanticSourceSelection.createC(action.request.toRecord))
      result <- proposeSemantics(input.informationId)
    } yield OperationResponse(result.toRecord())
  }
  private final case class ValidateCall(core: ActionCall.Core, override val action: ValidateSemanticTarget)
      extends ValidateSemanticTargetActionCall with KnowledgeFormationCallSupport {
    protected def build_Program: ExecUowM[OperationResponse] = for {
      _ <- exec_from(formationAuthenticated())
      input <- exec_from(value.ValidateSemanticTarget.createC(action.request.toRecord))
      _ <- validateSemanticTarget(input.target)
    } yield OperationResponse(input.target.toRecord())
  }
  private final case class FormCall(core: ActionCall.Core, override val action: FormKnowledge)
      extends FormKnowledgeActionCall with KnowledgeFormationCallSupport {
    protected def build_Program: ExecUowM[OperationResponse] = for {
      _ <- exec_from(formationAuthenticated())
      input <- exec_from(value.FormKnowledge.createC(action.request.toRecord))
      work <- entity_load_detached[entity.SemanticFormationWork](input.workId)
      _ <- exec_from(SemanticFormationWork.revision(work, input.expectedWorkRevision))
      result <- materializeKnowledge(work)
    } yield OperationResponse(result.toRecord())
  }
  private final case class GetCall(core: ActionCall.Core, override val action: KnowledgeFormationSelection)
      extends GetFormedKnowledgeActionCall with KnowledgeFormationCallSupport {
    protected def build_Program: ExecUowM[OperationResponse] = for {
      _ <- exec_from(formationAuthenticated())
      input <- exec_from(value.KnowledgeFormationSelection.createC(action.request.toRecord))
      result <- readFormedKnowledge(input.id)
    } yield OperationResponse(result.toRecord())
  }
  private final case class FindCall(core: ActionCall.Core, override val action: FindFormedKnowledge)
      extends FindFormedKnowledgeActionCall with KnowledgeFormationCallSupport {
    protected def build_Program: ExecUowM[OperationResponse] = for {
      _ <- exec_from(formationAuthenticated())
      input <- exec_from(value.FindFormedKnowledge.createC(action.request.toRecord))
      _ <- use_component_application_datastore()
      source <- entity_load_detached[entity.Information](input.informationId)
      references = Vector(KnowledgeWorkbenchComponent.componentId.name, "org.simplemodeling.textus.KnowledgeHub", "jp.go.nict.KnowledgeHub").map(owner =>
        KnowledgeOwnerReference(owner, source.entity.id.value, source.revision.value.toString))
      matches <- references.traverse(reference =>
        KnowledgeFormation.repository.findBySource(reference)(using core.executionContext))
      values = matches.flatten.distinctBy(_.id).sortBy(_.id.print)
      snapshots <- values.traverse(materialization => KnowledgeFormation.repository.get(materialization.id)(using core.executionContext))
      results <- exec_from(snapshots.traverse(KnowledgeFormation.result))
    } yield OperationResponse(value.KnowledgeFormationTrace(input.informationId, results).toRecord())
  }
}

private[impl] trait KnowledgeFormationCallSupport extends InformationAdmissionSupport {
  protected final def formationAuthenticated(): Consequence[Unit] =
    if (SecuritySubject.from(core.executionContext.security).isAuthenticated) Consequence.unit
    else Consequence.securityAuthenticationRequired("Knowledge formation requires an authenticated caller")

  protected final def proposeSemantics(id: EntityId): ExecUowM[value.SemanticProposal] = for {
    source <- entity_load_detached[entity.Information](id)
  } yield SemanticProposal.propose(source)

  protected final def validateSemanticTarget(target: value.SemanticTarget): ExecUowM[Unit] = for {
    source <- entity_load_detached[entity.Information](target.informationId)
    _ <- exec_from(SemanticProposal.validate(target, source))
  } yield ()

  protected final def readFormedKnowledge(id: EntityId): ExecUowM[value.KnowledgeFormationResult] = for {
    _ <- use_component_application_datastore()
    persisted <- KnowledgeFormation.repository.get(id)(using core.executionContext)
    result <- exec_from(KnowledgeFormation.result(persisted))
  } yield result

  protected final def materializeKnowledge(
    work: EntityRevisionCarrier[entity.SemanticFormationWork]
  ): ExecUowM[value.KnowledgeFormationResult] = for {
    reservation <- exec_from(work.entity.formations.lastOption.filter { value =>
      value.status == "Requested" && work.entity.target.contains(value.target) &&
        work.entity.decisions.lastOption.contains(value.decision) &&
        value.decision.target == value.target && SemanticFormationWork.result(work).approvalValid
    }.fold[Consequence[value.SemanticFormationReservation]](
      Consequence.stateConflict("Formation requires the current exact approval and unused reservation"))(Consequence.success))
    target <- exec_from(value.SemanticTarget.createC(reservation.target.toRecord()))
    _ <- validateSemanticTarget(target)
    _ <- exec_from(SemanticProposal.eligible(target))
    occurredat <- exec_from(Consequence(Instant.parse(reservation.decision.occurredAt)))
    materialization = KnowledgeFormation.assemble(reservation.id, target, work.entity.id, work.revision.value,
      reservation.decision.actor, occurredat, reservation.decision.reason)
    _ <- use_component_application_datastore()
    persisted <- KnowledgeFormation.repository.create(materialization)(using core.executionContext)
    result <- exec_from(KnowledgeFormation.result(persisted))
  } yield result
}
