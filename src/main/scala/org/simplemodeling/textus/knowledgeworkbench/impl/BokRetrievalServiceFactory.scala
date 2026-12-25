package org.simplemodeling.textus.knowledgeworkbench.impl

import org.goldenport.Consequence
import org.goldenport.cncf.action.ActionCall
import org.goldenport.cncf.unitofwork.ExecUowM
import org.goldenport.protocol.Request
import org.goldenport.protocol.operation.OperationResponse
import org.simplemodeling.textus.knowledgeworkbench.KnowledgeWorkbenchComponent
import KnowledgeWorkbenchComponent.BokRetrievalService.*

/*
 * @since   Dec. 26, 2026
 * @version Dec. 26, 2026
 */
private[impl] final class BokRetrievalServiceFactory extends KnowledgeWorkbenchComponent.BokRetrievalServiceFactory {
  import BokRetrievalServiceFactory.*

  override def createExplainTermActionCall(
    core: ActionCall.Core,
    action: ExplainTermRequest
  ): ExplainTermActionCall = ExplainTermCall(core, action)

  override def createGetKnowledgeMapActionCall(
    core: ActionCall.Core,
    action: GetKnowledgeMapRequest
  ): GetKnowledgeMapActionCall = GetKnowledgeMapCall(core, action)
}

private object BokRetrievalServiceFactory {
  private def _dispatch(core: ActionCall.Core, operation: String, request: Request): Consequence[OperationResponse] =
    core.component.flatMap(_.subsystem) match {
      case Some(subsystem) =>
        val delegated = request.copy(component = Some("org.simplemodeling.textus.Bok"),
          service = Some("BokRetrieval"), operation = operation)
        subsystem.executeOperationResponseInChildContext(delegated, core.executionContext)
      case None => Consequence.serviceUnavailable("Workbench has no owning subsystem")
    }

  private final case class ExplainTermCall(core: ActionCall.Core, override val action: ExplainTermRequest)
      extends ExplainTermActionCall {
    protected def build_Program: ExecUowM[OperationResponse] =
      exec_from(_dispatch(core, "explainTerm", action.request))
  }

  private final case class GetKnowledgeMapCall(core: ActionCall.Core, override val action: GetKnowledgeMapRequest)
      extends GetKnowledgeMapActionCall {
    protected def build_Program: ExecUowM[OperationResponse] =
      exec_from(_dispatch(core, "getKnowledgeMap", action.request))
  }
}
