package org.simplemodeling.textus.knowledgeworkbench.impl

import cats.syntax.all.*
import io.circe.Json
import org.goldenport.Consequence
import org.goldenport.cncf.action.ActionCall
import org.goldenport.cncf.context.ExecutionContext
import org.goldenport.cncf.spi.ComponentSelector
import org.goldenport.cncf.spi.ai.runner.{AiRecordRequest, AiRecordResponse, AiRunner, AiRunnerRequirement, AiRunnerSocketSet, AiRunnerTracePolicy}
import org.goldenport.cncf.unitofwork.ExecUowM
import org.goldenport.protocol.{Property, Request}
import org.goldenport.schema.DataConfidentiality
import org.goldenport.protocol.operation.OperationResponse
import org.simplemodeling.textus.knowledgeworkbench.{KnowledgeWorkbenchComponent, value}

/* Real configured CNCF AI runner, fixed same-caller Lake and normal Candidate operations.
 * @since   Nov. 28, 2026
 * @version Nov. 28, 2026
 */
private[knowledgeworkbench] object MaterialExtractionWorkActions {
  import KnowledgeWorkbenchComponent.MaterialWorkService.*

  def extract(core: ActionCall.Core, action: MaterialExtractionCommand): ExtractMaterialActionCall =
    ExtractMaterialActionCallImpl(core, action)

  private final case class ExtractMaterialActionCallImpl(core: ActionCall.Core,
    override val action: MaterialExtractionCommand) extends ExtractMaterialActionCall {
    protected def build_Program: ExecUowM[OperationResponse] =
      for {
        input <- exec_from(value.MaterialExtractionCommand.createC(action.request.toRecord))
        selected <- exec_from(MaterialExtractionWork.select(input.producerRef, input.proposalId,
          input.preparedMaterialId, input.expectedRevision, input.unitIds, input.profile, input.provider, input.model, input.inputKind))
        prepared <- exec_from(_preparation(core, selected))
        found <- exec_from(_candidate(core, "findCandidateByProposal", List(
          Property("producerRef", selected.producerRef, None), Property("proposalId", selected.proposalId, None))))
        incumbent <- exec_from(_record(found).flatMap(value.FindCandidateByProposalResult.createC))
        result <- incumbent.candidate match {
          case Some(candidate) => exec_from(MaterialExtractionWork.validateIncumbent(selected, candidate).map(_ =>
            OperationResponse(value.RegisterProposalResult(candidate, false).toRecord())))
          case None =>
            for {
              runner <- exec_from(_runner(core, selected))
              response <- exec_from(_generate(core, selected, prepared, runner))
              _ <- exec_from(_observed_binding(core, selected, response))
              proposal <- exec_from(MaterialExtractionWork.proposal(selected, prepared, response))
              reread <- exec_from(_preparation(core, selected))
              _ <- exec_from(if (reread.document == prepared.document) Consequence.unit
                else Consequence.stateConflict("Canonical preparation changed during extraction; no proposal was written"))
              registered <- exec_from(_candidate(core, "registerProposal", List(Property("proposalJson", proposal, None))))
              registration <- exec_from(_record(registered).flatMap(value.RegisterProposalResult.createC))
              _ <- exec_from(if (registration.created) Consequence.unit
                else MaterialExtractionWork.validateIncumbent(selected, registration.candidate))
            } yield registered
        }
      } yield result
  }

  private def _record(response: OperationResponse): Consequence[org.goldenport.record.Record] = response match {
    case OperationResponse.RecordResponse(record) => Consequence.success(record)
    case _ => Consequence.serviceUnavailable("Expected a public record response from the owning component")
  }

  private def _preparation(core: ActionCall.Core, selected: MaterialExtractionWork.Selection): Consequence[MaterialExtractionWork.Prepared] =
    for {
      response <- MaterialWorkServiceFactory.dispatchPreparation(core, "getMaterialPreparation", List(
        Property("preparedMaterialId", selected.preparedMaterialId, None)))
      document <- (response match {
        case OperationResponse.Json(json) => json.hcursor.downField("preparation").focus
        case OperationResponse.RecordResponse(record) => record.getAny("preparation").collect { case json: Json => json }
        case _ => None
      }).filter(_.isObject).map(Consequence.success)
        .getOrElse(Consequence.serviceUnavailable("Canonical Lake preparation representation is unavailable"))
      prepared <- MaterialExtractionWork.prepare(selected, document)
    } yield prepared

  private def _policy(core: ActionCall.Core): Option[MaterialExtractionAiPolicy] =
    core.component.flatMap(_.port.get[MaterialExtractionAiPolicy])

  private def _runner(core: ActionCall.Core, selected: MaterialExtractionWork.Selection): Consequence[AiRunner] = {
    given ExecutionContext = core.executionContext
    _policy(core) match {
      case Some(policy) if policy.bindings.contains(MaterialExtractionAiBinding(selected.provider, selected.model)) =>
        core.component.flatMap(_.port.get[AiRunnerSocketSet]) match {
          case Some(socket) => socket.aiRunner(ComponentSelector(component = Some("org.simplemodeling.textus.AiRuntime")))
          case None => Consequence.serviceUnavailable("Workbench extraction Textus AI runner is unavailable")
        }
      case Some(policy) if policy.bindings.nonEmpty => Consequence.securityPermissionDenied("Requested extraction provider/model is not admitted by the host")
      case _ => Consequence.serviceUnavailable("Workbench extraction provider/model policy is not installed by the host")
    }
  }

  private def _generate(core: ActionCall.Core, selected: MaterialExtractionWork.Selection,
    prepared: MaterialExtractionWork.Prepared, runner: AiRunner): Consequence[AiRecordResponse] = {
    given ExecutionContext = core.executionContext
    runner.generateRecord(AiRecordRequest(MaterialExtractionWork.prompt(selected, prepared), MaterialExtractionWork.outputSchema,
      requirement = AiRunnerRequirement(purpose = Some("structured-extraction"), purposeRequired = true),
      trace = AiRunnerTracePolicy(DataConfidentiality.Sensitive, DataConfidentiality.Sensitive),
      properties = Vector(Property("ai.record.retry-limit", "0", None))))
  }

  private def _observed_binding(core: ActionCall.Core, selected: MaterialExtractionWork.Selection,
    response: AiRecordResponse): Consequence[Unit] = {
    val provider = response.metadata.get("ai.execution.provider")
    val model = response.model.orElse(response.metadata.get("ai.execution.model"))
    val modelconsistent = response.model.forall(actual => response.metadata.get("ai.execution.model").forall(_ == actual))
    val admitted = modelconsistent && provider.forall(_ == selected.provider) && model.forall(_ == selected.model)
    if (admitted) Consequence.unit
    else Consequence.stateConflict("Returned normalized AI binding differs from the host-admitted selection")
  }

  private def _candidate(core: ActionCall.Core, operation: String, properties: List[Property]): Consequence[OperationResponse] =
    core.component.flatMap(_.subsystem) match {
      case Some(subsystem) => subsystem.executeOperationResponseInChildContext(Request.of(
        component = "org.simplemodeling.textus.KnowledgeWorkbench", service = "Candidate", operation = operation,
        properties = properties), core.executionContext)
      case None => Consequence.serviceUnavailable("Workbench extraction owning subsystem is unavailable")
    }
}
