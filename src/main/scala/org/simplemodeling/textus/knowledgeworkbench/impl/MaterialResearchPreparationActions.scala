package org.simplemodeling.textus.knowledgeworkbench.impl

import cats.syntax.all.*
import org.goldenport.cncf.action.ActionCall
import org.goldenport.cncf.unitofwork.ExecUowM
import org.goldenport.protocol.Property
import org.goldenport.protocol.operation.OperationResponse
import org.simplemodeling.textus.knowledgeworkbench.{KnowledgeWorkbenchComponent, value}

/* Fixed public Lake calls; the native child context retains the actual caller.
 * @since   Nov. 27, 2026
 * @version Dec. 26, 2026
 */
private[knowledgeworkbench] object MaterialResearchPreparationActions {
  import KnowledgeWorkbenchComponent.MaterialWorkService.*

  def prepare(core: ActionCall.Core, action: MaterialPreparationCommand): PrepareMaterialActionCall =
    PrepareMaterialActionCallImpl(core, action)

  def get(core: ActionCall.Core, action: MaterialPreparationQuery): GetMaterialPreparationActionCall =
    GetMaterialPreparationActionCallImpl(core, action)

  def complete(core: ActionCall.Core, action: MaterialPreparationCompletionCommand): CompleteMaterialPreparationActionCall =
    CompleteMaterialPreparationActionCallImpl(core, action)

  def run(core: ActionCall.Core, action: MaterialPreparationRunCommand): RunMaterialPreparationActionCall =
    RunMaterialPreparationActionCallImpl(core, action)

  private final case class RunMaterialPreparationActionCallImpl(
    core: ActionCall.Core,
    override val action: MaterialPreparationRunCommand
  ) extends RunMaterialPreparationActionCall {
    protected def build_Program: ExecUowM[OperationResponse] = for {
      input <- exec_from(value.MaterialPreparationRunCommand.createC(action.request.toRecord))
      response <- exec_from(MaterialWorkServiceFactory.dispatchPreparation(core, "runMaterialPreparation", List(
        Property("preparedMaterialId", input.preparedMaterialId, None), Property("revision", input.revision, None))))
    } yield response
  }

  private final case class PrepareMaterialActionCallImpl(
    core: ActionCall.Core,
    override val action: MaterialPreparationCommand
  ) extends PrepareMaterialActionCall {
    protected def build_Program: ExecUowM[OperationResponse] =
      for {
        input <- exec_from(value.MaterialPreparationCommand.createC(action.request.toRecord))
        _ <- exec_from(MaterialResearchPreparation.validateRequest(input.requestId, input.selection))
        response <- exec_from(MaterialWorkServiceFactory.dispatchPreparation(core, "prepareMaterial", List(
          Property("requestId", input.requestId, None), Property("selection", input.selection, None))))
      } yield response
  }

  private final case class GetMaterialPreparationActionCallImpl(
    core: ActionCall.Core,
    override val action: MaterialPreparationQuery
  ) extends GetMaterialPreparationActionCall {
    protected def build_Program: ExecUowM[OperationResponse] =
      for {
        input <- exec_from(value.MaterialPreparationQuery.createC(action.request.toRecord))
        response <- exec_from(MaterialWorkServiceFactory.dispatchPreparation(core, "getMaterialPreparation", List(
          Property("preparedMaterialId", input.preparedMaterialId, None))))
      } yield response
  }

  private final case class CompleteMaterialPreparationActionCallImpl(
    core: ActionCall.Core,
    override val action: MaterialPreparationCompletionCommand
  ) extends CompleteMaterialPreparationActionCall {
    protected def build_Program: ExecUowM[OperationResponse] =
      for {
        input <- exec_from(value.MaterialPreparationCompletionCommand.createC(action.request.toRecord))
        response <- exec_from(MaterialWorkServiceFactory.dispatchPreparation(core, "completeMaterialPreparation", List(
          Property("preparedMaterialId", input.preparedMaterialId, None), Property("revision", input.revision, None),
          Property("completion", input.completion, None))))
      } yield response
  }
}
