package org.simplemodeling.textus.knowledgeworkbench.impl

import cats.syntax.all.*
import org.goldenport.Consequence
import org.goldenport.cncf.action.ActionCall
import org.goldenport.cncf.security.SecuritySubject
import org.goldenport.cncf.unitofwork.ExecUowM
import org.goldenport.protocol.operation.OperationResponse
import org.simplemodeling.textus.knowledgeworkbench.{KnowledgeWorkbenchComponent, entity, value}

/*
 * @since   Oct. 28, 2026
 * @version Dec. 21, 2026
 */
private[impl] object CandidateAdmissionActions {
  import KnowledgeWorkbenchComponent.CandidateService.*

  def admit(core: ActionCall.Core, action: AdmitCandidateWork): AdmitCandidateWorkActionCall =
    AdmitAction(core, action)

  def confirm(core: ActionCall.Core, action: ConfirmCandidateAdmission): ConfirmCandidateAdmissionActionCall =
    ConfirmAction(core, action)

  private def _actor(core: ActionCall.Core): Consequence[String] = {
    val subject = SecuritySubject.from(core.executionContext.security)
    if (subject.isAuthenticated) Consequence.success(subject.subjectId)
    else Consequence.securityAuthenticationRequired("Candidate Admission requires an authenticated user")
  }

  private final case class AdmitAction(core: ActionCall.Core, override val action: AdmitCandidateWork)
      extends AdmitCandidateWorkActionCall with InformationAdmissionSupport {
    protected def build_Program: ExecUowM[OperationResponse] =
      for {
        actor <- exec_from(_actor(core))
        input <- exec_from(value.AdmitCandidateWork.createC(action.request.toRecord))
        snapshot <- entity_load_detached[entity.InformationCandidate](input.id)
        candidate <- exec_from(CandidateAdmission.begin(snapshot, input.expectedRevision,
          entity_id(CandidateAdmission.informationCollection, "information-admission"), actor, current_instant))
        // The native conditional mutation persists the reservation before the owning call.
        reserved <- entity_update_detached(candidate, snapshot.revision)
        admission = reserved.entity.admissions.last
        observed <- observeResult(for {
          request <- exec_from(value.AdmitInformation.createC(CandidateAdmission.request(input.id, admission)))
          result <- persistInformation(request)
        } yield result)
        changed = observed.flatMap(result => CandidateAdmission.confirm(reserved.entity, admission, result.toRecord()))
        retained = changed match {
          case Consequence.Success(candidate) => candidate
          case Consequence.Failure(_) => CandidateAdmission.observe(reserved.entity, admission.copy(status = "Unconfirmed"))
        }
        persisted <- entity_update_detached(retained, reserved.revision)
        _ <- exec_from(changed.map(_ => ()))
      } yield OperationResponse(CandidateFormation.result(persisted).toRecord())
  }

  private final case class ConfirmAction(core: ActionCall.Core, override val action: ConfirmCandidateAdmission)
      extends ConfirmCandidateAdmissionActionCall with InformationAdmissionSupport {
    protected def build_Program: ExecUowM[OperationResponse] =
      for {
        _ <- exec_from(_actor(core))
        input <- exec_from(value.ConfirmCandidateAdmission.createC(action.request.toRecord))
        snapshot <- entity_load_detached[entity.InformationCandidate](input.id)
        _ <- exec_from(CandidateAdmission.revision(snapshot, input.expectedRevision))
        admission <- exec_from(snapshot.entity.admissions.lastOption.map(Consequence.success).getOrElse(
          Consequence.stateConflict("Candidate has no reserved Information identity to confirm")))
        received <- readInformation(admission.informationId)
        changed <- exec_from(CandidateAdmission.confirm(snapshot.entity, admission, received.toRecord()))
        persisted <- if (changed == snapshot.entity) exec_pure(snapshot)
          else entity_update_detached(changed, snapshot.revision)
      } yield OperationResponse(CandidateFormation.result(persisted).toRecord())
  }
}
