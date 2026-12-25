package org.simplemodeling.textus.knowledgeworkbench.impl

import java.time.Instant
import cats.effect.Ref
import org.goldenport.Consequence
import org.goldenport.cncf.component.{Component, ComponentInit}
import org.goldenport.cncf.entity.*
import org.goldenport.cncf.entity.runtime.*
import org.goldenport.cncf.knowledge.*
import org.goldenport.protocol.Request
import org.goldenport.record.Record
import org.simplemodeling.model.datatype.{EntityCollectionId, EntityId}
import org.simplemodeling.textus.knowledgeworkbench.{KnowledgeWorkbenchComponent, value}

/*
 * Semantic assembly uses CNCF's canonical immutable materialization codec/store.
 * No application Knowledge persistence representation is defined here.
 * @since   Oct. 30, 2026
 * @version Oct. 30, 2026
 */
object KnowledgeFormation {
  val collectionId: EntityCollectionId = EntityCollectionId("textus", "knowledge_hub", "KnowledgeMaterialization")
  val repository: KnowledgeMaterializationRepository = new KnowledgeMaterializationRepository(
    KnowledgeWorkbenchComponent.componentId, collectionId)

  def targetsMaterialization(request: Request): Boolean =
    EntityId.createC(request.toRecord).toOption.exists(_.collection == collectionId)

  def assemble(id: EntityId, target: value.SemanticTarget, workId: EntityId, workRevision: Long,
    actor: String, occurredAt: Instant, reason: String): KnowledgeMaterialization = {
    val source = KnowledgeOwnerReference(KnowledgeWorkbenchComponent.componentId.name, target.informationId.value, target.informationRevision.toString)
    val work = KnowledgeOwnerReference("org.simplemodeling.textus.KnowledgeWorkbench", workId.value, workRevision.toString)
    val context = KnowledgeOwnerReference(KnowledgeWorkbenchComponent.componentId.name, target.contextId, target.contextRevision)
    val provenanceid = KnowledgeProvenanceId(id.value + ":provenance")
    val evidenceid = KnowledgeEvidenceId(id.value + ":source")
    val frameid = KnowledgeFrameId(id.value + ":frame")
    val primary = KnowledgeNode(KnowledgeNodeId(id.value + ":subject"), KnowledgeNodeCategory(target.interpretation),
      presentation = KnowledgeNodePresentation(labels = KnowledgeLabels(default = Some(target.label))),
      bindings = KnowledgeNodeBindings(Vector(KnowledgeEntityBinding("Information", source.identity, Some(source.revision), Some(source.owner)))),
      sources = KnowledgeNodeSources(evidenceIds = Vector(evidenceid), provenanceIds = Vector(provenanceid)),
      attributes = KnowledgeAttributes(target.bindings.zipWithIndex.map { case (binding, index) =>
        s"mapping.$index.${binding.predicate}.${binding.conceptId}" -> binding.value
      }.toMap ++ Map("rationale" -> target.rationale, "provider" -> target.provider)))
    val associations = target.bindings.filter(binding => Set("author", "publisher").contains(binding.predicate)).zipWithIndex.map {
      case (binding, index) => (binding, KnowledgeNode(KnowledgeNodeId(id.value + s":association:$index"),
        KnowledgeNodeCategory(binding.conceptId), presentation = KnowledgeNodePresentation(labels = KnowledgeLabels(default = Some(binding.value))),
        attributes = KnowledgeAttributes("assertion" -> "explicit-name-assertion", "predicate" -> binding.predicate)))
    }
    val nodes = primary +: associations.map(_._2)
    val relationships = associations.zipWithIndex.map { case ((binding, node), index) =>
      KnowledgeRelationship(KnowledgeRelationshipId(id.value + s":relation:$index"), KnowledgeRelationshipKind.Related,
        primary.id, node.id, Some(RdfPredicateName("urn:textus:publication:" + binding.predicate)),
        evidenceIds = Vector(evidenceid), provenanceId = Some(provenanceid))
    }
    val frame = KnowledgeFrame(frameid, KnowledgeFrameKind.Curated, focusNodeIds = Vector(primary.id), nodeIds = nodes.map(_.id),
      relationshipIds = relationships.map(_.id), evidenceIds = Vector(evidenceid), provenanceIds = Vector(provenanceid),
      origin = KnowledgeFrameOrigin(KnowledgeFrameInputRoute.ManualCuration, provider = Some(target.provider),
        component = Some(source.owner), createdBy = Some(actor), provenanceId = Some(provenanceid)),
      sourceRefs = Vector(KnowledgeSourceRef("information", source.identity)), materializedAt = Some(occurredAt))
    KnowledgeMaterialization(id, source, work, context, KnowledgeDecisionReference(work, actor, occurredAt, reason),
      KnowledgeWorkingSetSnapshot(nodes, relationships,
        Vector(KnowledgeEvidence(evidenceid, "information", KnowledgeSourceRef("information", source.identity), Some(target.rationale), Some(provenanceid))),
        Vector(KnowledgeProvenance(provenanceid, "explicit-semantic-approval", owner = Some(work.owner), generatedBy = Some(target.provider))),
        Vector(frame), Vector.empty))
  }

  def result(snapshot: EntityRevisionCarrier[KnowledgeMaterialization]): Consequence[value.KnowledgeFormationResult] = {
    val materialization = snapshot.entity
    for {
      source <- EntityId.parse(materialization.source.identity)
      work <- EntityId.parse(materialization.semanticTarget.identity)
      sourcerevision <- Consequence(materialization.source.revision.toLong)
      workrevision <- Consequence(materialization.semanticTarget.revision.toLong)
    } yield value.KnowledgeFormationResult(materialization.id, snapshot.revision.value, source, sourcerevision,
      work, workrevision, materialization.context.identity, materialization.context.revision,
      materialization.snapshot.nodes.map(_.id.print), materialization.decision.actor,
      materialization.decision.occurredAt.toString, materialization.decision.reason)
  }
}

trait KnowledgeFormationRuntime extends Component {
  override protected def initialize_component_c(params: ComponentInit): Consequence[Unit] = for {
    _ <- super.initialize_component_c(params)
    _ <- Consequence {
      val persistent = KnowledgeMaterializationRepository.persistent
      val realm = new EntityRealm[KnowledgeMaterializationEntity]("KnowledgeMaterialization",
        EntityLoader[KnowledgeMaterializationEntity](_ => None), new KnowledgeFormationRealmRef)(using persistent)
      val plan = EntityRuntimePlan[KnowledgeMaterializationEntity]("KnowledgeMaterialization", EntityMemoryPolicy.StoreOnly, None,
        partitionStrategy = PartitionStrategy.byOrganizationMonthUTC, maxPartitions = 4, maxEntitiesPerPartition = 16)
      val descriptor = EntityDescriptor(KnowledgeFormation.collectionId, plan, persistent,
        Some(EntityRevisionBinding(EntityRevisionRepresentation.Detached)))
      entitySpace.registerEntity("KnowledgeMaterialization", new EntityCollection(descriptor, EntityStorage(realm, None)))
      ()
    }
  } yield ()
}

/** Native StoreOnly realm adapter; datastore transactions own persistent truth. */
private final class KnowledgeFormationRealmRef extends Ref[cats.Id, EntityRealmState[KnowledgeMaterializationEntity]] {
  private var _value = EntityRealmState[KnowledgeMaterializationEntity](Map.empty)
  def get: EntityRealmState[KnowledgeMaterializationEntity] = _value
  def set(value: EntityRealmState[KnowledgeMaterializationEntity]): Unit = { _value = value }
  def access: (EntityRealmState[KnowledgeMaterializationEntity], EntityRealmState[KnowledgeMaterializationEntity] => Boolean) = {
    val snapshot = _value
    (snapshot, next => if (_value == snapshot) { _value = next; true } else false)
  }
  def update(f: EntityRealmState[KnowledgeMaterializationEntity] => EntityRealmState[KnowledgeMaterializationEntity]): Unit = { _value = f(_value) }
  def modify[B](f: EntityRealmState[KnowledgeMaterializationEntity] => (EntityRealmState[KnowledgeMaterializationEntity], B)): B = {
    val (next, result) = f(_value); _value = next; result
  }
  override def tryUpdate(f: EntityRealmState[KnowledgeMaterializationEntity] => EntityRealmState[KnowledgeMaterializationEntity]): Boolean = { update(f); true }
  override def tryModify[B](f: EntityRealmState[KnowledgeMaterializationEntity] => (EntityRealmState[KnowledgeMaterializationEntity], B)): Option[B] = Some(modify(f))
  override def modifyState[B](state: cats.data.State[EntityRealmState[KnowledgeMaterializationEntity], B]): B = modify(value => state.run(value).value)
  override def tryModifyState[B](state: cats.data.State[EntityRealmState[KnowledgeMaterializationEntity], B]): Option[B] = tryModify(value => state.run(value).value)
}
