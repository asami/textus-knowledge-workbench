package org.simplemodeling.textus.knowledgeworkbench.impl

import org.goldenport.cncf.action.ActionCall
import org.simplemodeling.textus.knowledgeworkbench.KnowledgeWorkbenchComponent

/*
 * @since   Oct. 30, 2026
 * @version Oct. 30, 2026
 */
final class KnowledgeFormationServiceFactory extends KnowledgeWorkbenchComponent.KnowledgeFormationServiceFactory {
  import KnowledgeWorkbenchComponent.KnowledgeFormationService.*
  override def createProposeSemanticsActionCall(core: ActionCall.Core, action: SemanticSourceSelection): ProposeSemanticsActionCall = KnowledgeFormationActions.propose(core, action)
  override def createValidateSemanticTargetActionCall(core: ActionCall.Core, action: ValidateSemanticTarget): ValidateSemanticTargetActionCall = KnowledgeFormationActions.validate(core, action)
  override def createFormKnowledgeActionCall(core: ActionCall.Core, action: FormKnowledge): FormKnowledgeActionCall = KnowledgeFormationActions.form(core, action)
  override def createGetFormedKnowledgeActionCall(core: ActionCall.Core, action: KnowledgeFormationSelection): GetFormedKnowledgeActionCall = KnowledgeFormationActions.get(core, action)
  override def createFindFormedKnowledgeActionCall(core: ActionCall.Core, action: FindFormedKnowledge): FindFormedKnowledgeActionCall = KnowledgeFormationActions.find(core, action)
}
