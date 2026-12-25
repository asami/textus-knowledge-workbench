package org.simplemodeling.textus.knowledgeworkbench.impl

import cats.syntax.all.*
import org.goldenport.Consequence
import org.goldenport.cncf.action.{ActionCall, FunctionalActionCall}
import org.goldenport.cncf.security.SecuritySubject
import org.goldenport.cncf.unitofwork.{ExecUowM, UnitOfWork, UnitOfWorkInterpreter}
import org.goldenport.protocol.operation.OperationResponse
import org.goldenport.protocol.Request
import org.simplemodeling.model.datatype.EntityId
import org.simplemodeling.textus.knowledgeworkbench.{KnowledgeWorkbenchComponent, entity, value}

/*
 * @since   Oct. 28, 2026
 * @version Oct. 28, 2026
 */
private[impl] object InformationAdmissionActions {
  import KnowledgeWorkbenchComponent.InformationService.*
  import KnowledgeWorkbenchComponent.{EntityService as NativeEntityService}

  def admit(core: ActionCall.Core, action: AdmitInformation): AdmitInformationActionCall =
    AdmitAction(core, action)

  def get(core: ActionCall.Core, action: GetInformation): GetInformationActionCall =
    GetAction(core, action)

  private def _authenticated(core: ActionCall.Core): Consequence[Unit] =
    if (SecuritySubject.from(core.executionContext.security).isAuthenticated) Consequence.unit
    else Consequence.securityAuthenticationRequired("Information Admission requires an authenticated caller")

  private final case class AdmitAction(core: ActionCall.Core, override val action: AdmitInformation)
      extends AdmitInformationActionCall with InformationAdmissionSupport {
    protected def build_Program: ExecUowM[OperationResponse] =
      for {
        _ <- exec_from(_authenticated(core))
        input <- exec_from(value.AdmitInformation.createC(action.request.toRecord))
        result <- persistInformation(input)
      } yield OperationResponse(result.toRecord())
  }

  private final case class GetAction(core: ActionCall.Core, override val action: GetInformation)
      extends GetInformationActionCall with InformationAdmissionSupport {
    protected def build_Program: ExecUowM[OperationResponse] =
      for {
        _ <- exec_from(_authenticated(core))
        input <- exec_from(value.GetInformation.createC(action.request.toRecord))
        result <- readInformation(input.id)
      } yield OperationResponse(result.toRecord())
  }

  def targetsInformation(request: Request): Boolean =
    EntityId.createC(request.toRecord).toOption.exists(_.collection == entity.Information.collectionId)

  private def _mutation_denied: Consequence[OperationResponse] =
    Consequence.securityPermissionDenied("Information is immutable; use Information.admitInformation to create its approved target")

  def rejectCreate(core: ActionCall.Core, action: NativeEntityService.CreateInformationCommand): NativeEntityService.CreateInformationActionCall =
    RejectCreateAction(core, action)

  private final case class RejectCreateAction(core: ActionCall.Core, override val action: NativeEntityService.CreateInformationCommand)
      extends NativeEntityService.CreateInformationActionCall {
    protected def build_Program: ExecUowM[OperationResponse] = exec_from(_mutation_denied)
  }

  def rejectCreateRecord(core: ActionCall.Core, action: NativeEntityService.CreateInformationRecordCommand): NativeEntityService.CreateInformationRecordActionCall =
    RejectCreateRecordAction(core, action)

  private final case class RejectCreateRecordAction(core: ActionCall.Core, override val action: NativeEntityService.CreateInformationRecordCommand)
      extends NativeEntityService.CreateInformationRecordActionCall {
    protected def build_Program: ExecUowM[OperationResponse] = exec_from(_mutation_denied)
  }

  def rejectSave(core: ActionCall.Core, action: NativeEntityService.SaveInformationCommand): NativeEntityService.SaveInformationActionCall =
    RejectSaveAction(core, action)

  private final case class RejectSaveAction(core: ActionCall.Core, override val action: NativeEntityService.SaveInformationCommand)
      extends NativeEntityService.SaveInformationActionCall {
    protected def build_Program: ExecUowM[OperationResponse] = exec_from(_mutation_denied)
  }

  def rejectSaveRecord(core: ActionCall.Core, action: NativeEntityService.SaveInformationRecordCommand): NativeEntityService.SaveInformationRecordActionCall =
    RejectSaveRecordAction(core, action)

  private final case class RejectSaveRecordAction(core: ActionCall.Core, override val action: NativeEntityService.SaveInformationRecordCommand)
      extends NativeEntityService.SaveInformationRecordActionCall {
    protected def build_Program: ExecUowM[OperationResponse] = exec_from(_mutation_denied)
  }

  def rejectUpdate(core: ActionCall.Core, action: NativeEntityService.UpdateInformationCommand): NativeEntityService.UpdateInformationActionCall =
    RejectUpdateAction(core, action)

  private final case class RejectUpdateAction(core: ActionCall.Core, override val action: NativeEntityService.UpdateInformationCommand)
      extends NativeEntityService.UpdateInformationActionCall {
    protected def build_Program: ExecUowM[OperationResponse] = exec_from(_mutation_denied)
  }

  def rejectUpdateRecord(core: ActionCall.Core, action: NativeEntityService.UpdateInformationRecordCommand): NativeEntityService.UpdateInformationRecordActionCall =
    RejectUpdateRecordAction(core, action)

  private final case class RejectUpdateRecordAction(core: ActionCall.Core, override val action: NativeEntityService.UpdateInformationRecordCommand)
      extends NativeEntityService.UpdateInformationRecordActionCall {
    protected def build_Program: ExecUowM[OperationResponse] = exec_from(_mutation_denied)
  }

  def rejectDelete(core: ActionCall.Core, action: NativeEntityService.DeleteInformationCommand): NativeEntityService.DeleteInformationActionCall =
    RejectDeleteAction(core, action)

  private final case class RejectDeleteAction(core: ActionCall.Core, override val action: NativeEntityService.DeleteInformationCommand)
      extends NativeEntityService.DeleteInformationActionCall {
    protected def build_Program: ExecUowM[OperationResponse] = exec_from(_mutation_denied)
  }

  def rejectDeleteHard(core: ActionCall.Core, action: NativeEntityService.DeleteInformationHardCommand): NativeEntityService.DeleteInformationHardActionCall =
    RejectDeleteHardAction(core, action)

  private final case class RejectDeleteHardAction(core: ActionCall.Core, override val action: NativeEntityService.DeleteInformationHardCommand)
      extends NativeEntityService.DeleteInformationHardActionCall {
    protected def build_Program: ExecUowM[OperationResponse] = exec_from(_mutation_denied)
  }


  def rejectKnowledgeItemCreate(core: ActionCall.Core, action: NativeEntityService.CreateKnowledgeItemCommand): NativeEntityService.CreateKnowledgeItemActionCall =
    RejectKnowledgeItemCreateAction(core, action)

  private final case class RejectKnowledgeItemCreateAction(core: ActionCall.Core, override val action: NativeEntityService.CreateKnowledgeItemCommand)
      extends NativeEntityService.CreateKnowledgeItemActionCall {
    protected def build_Program: ExecUowM[OperationResponse] = exec_from(_mutation_denied)
  }

  def rejectKnowledgeItemCreateRecord(core: ActionCall.Core, action: NativeEntityService.CreateKnowledgeItemRecordCommand): NativeEntityService.CreateKnowledgeItemRecordActionCall =
    RejectKnowledgeItemCreateRecordAction(core, action)

  private final case class RejectKnowledgeItemCreateRecordAction(core: ActionCall.Core, override val action: NativeEntityService.CreateKnowledgeItemRecordCommand)
      extends NativeEntityService.CreateKnowledgeItemRecordActionCall {
    protected def build_Program: ExecUowM[OperationResponse] = exec_from(_mutation_denied)
  }

  def rejectKnowledgeItemSave(core: ActionCall.Core, action: NativeEntityService.SaveKnowledgeItemCommand): NativeEntityService.SaveKnowledgeItemActionCall =
    RejectKnowledgeItemSaveAction(core, action)

  private final case class RejectKnowledgeItemSaveAction(core: ActionCall.Core, override val action: NativeEntityService.SaveKnowledgeItemCommand)
      extends NativeEntityService.SaveKnowledgeItemActionCall {
    protected def build_Program: ExecUowM[OperationResponse] = exec_from(_mutation_denied)
  }

  def rejectKnowledgeItemSaveRecord(core: ActionCall.Core, action: NativeEntityService.SaveKnowledgeItemRecordCommand): NativeEntityService.SaveKnowledgeItemRecordActionCall =
    RejectKnowledgeItemSaveRecordAction(core, action)

  private final case class RejectKnowledgeItemSaveRecordAction(core: ActionCall.Core, override val action: NativeEntityService.SaveKnowledgeItemRecordCommand)
      extends NativeEntityService.SaveKnowledgeItemRecordActionCall {
    protected def build_Program: ExecUowM[OperationResponse] = exec_from(_mutation_denied)
  }

  def rejectKnowledgeItemUpdate(core: ActionCall.Core, action: NativeEntityService.UpdateKnowledgeItemCommand): NativeEntityService.UpdateKnowledgeItemActionCall =
    RejectKnowledgeItemUpdateAction(core, action)

  private final case class RejectKnowledgeItemUpdateAction(core: ActionCall.Core, override val action: NativeEntityService.UpdateKnowledgeItemCommand)
      extends NativeEntityService.UpdateKnowledgeItemActionCall {
    protected def build_Program: ExecUowM[OperationResponse] = exec_from(_mutation_denied)
  }

  def rejectKnowledgeItemUpdateRecord(core: ActionCall.Core, action: NativeEntityService.UpdateKnowledgeItemRecordCommand): NativeEntityService.UpdateKnowledgeItemRecordActionCall =
    RejectKnowledgeItemUpdateRecordAction(core, action)

  private final case class RejectKnowledgeItemUpdateRecordAction(core: ActionCall.Core, override val action: NativeEntityService.UpdateKnowledgeItemRecordCommand)
      extends NativeEntityService.UpdateKnowledgeItemRecordActionCall {
    protected def build_Program: ExecUowM[OperationResponse] = exec_from(_mutation_denied)
  }

  def rejectKnowledgeItemDelete(core: ActionCall.Core, action: NativeEntityService.DeleteKnowledgeItemCommand): NativeEntityService.DeleteKnowledgeItemActionCall =
    RejectKnowledgeItemDeleteAction(core, action)

  private final case class RejectKnowledgeItemDeleteAction(core: ActionCall.Core, override val action: NativeEntityService.DeleteKnowledgeItemCommand)
      extends NativeEntityService.DeleteKnowledgeItemActionCall {
    protected def build_Program: ExecUowM[OperationResponse] = exec_from(_mutation_denied)
  }

  def rejectKnowledgeItemDeleteHard(core: ActionCall.Core, action: NativeEntityService.DeleteKnowledgeItemHardCommand): NativeEntityService.DeleteKnowledgeItemHardActionCall =
    RejectKnowledgeItemDeleteHardAction(core, action)

  private final case class RejectKnowledgeItemDeleteHardAction(core: ActionCall.Core, override val action: NativeEntityService.DeleteKnowledgeItemHardCommand)
      extends NativeEntityService.DeleteKnowledgeItemHardActionCall {
    protected def build_Program: ExecUowM[OperationResponse] = exec_from(_mutation_denied)
  }
}

private[impl] trait InformationAdmissionSupport extends FunctionalActionCall {
  protected final def persistInformation(input: value.AdmitInformation): ExecUowM[value.InformationResult] = for {
    _ <- exec_from(InformationAdmission.validate(input))
    candidate <- exec_from(entity.create.Information.createC(input.toRecord()))
    created <- entity_create(candidate)
    result <- readInformation(created.id)
  } yield result

  protected final def readInformation(id: EntityId): ExecUowM[value.InformationResult] = for {
    _ <- exec_from(InformationAdmission.identity(id))
    snapshot <- entity_load_detached[entity.Information](id)
  } yield InformationAdmission.result(snapshot)

  protected final def observeResult[A](program: ExecUowM[A]): ExecUowM[Consequence[A]] =
    // Preserve datastore failures as observations so the caller can record the reserved outcome.
    exec_pure(new UnitOfWorkInterpreter(new UnitOfWork(executionContext)).run(program))
}
