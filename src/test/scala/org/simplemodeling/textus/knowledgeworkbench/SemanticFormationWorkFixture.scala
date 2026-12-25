package org.simplemodeling.textus.knowledgeworkbench

import java.nio.file.{Files, Path}
import java.time.Instant
import cats.free.Free
import org.goldenport.{Consequence, ConsequenceT}
import org.goldenport.cncf.{Program}
import org.goldenport.cncf.bootstrap.{BootstrapConfig, CncfBootstrap}
import org.goldenport.cncf.cli.RunMode
import org.goldenport.cncf.context.IdGenerationContext
import org.goldenport.cncf.entity.{EntityPersistent, EntityPersistentCreate, EntityRevisionCarrier}
import org.goldenport.cncf.unitofwork.{ExecUowM, UnitOfWork, UnitOfWorkInterpreter, UnitOfWorkOp}
import org.simplemodeling.model.datatype.{EntityCollectionId, EntityRevision}
import org.goldenport.record.Record
import org.testcontainers.postgresql.PostgreSQLContainer
import org.testcontainers.utility.DockerImageName

/*
 * Controlled semantic work seeds are executable fixture data, never human grants.
 * @since   Oct. 30, 2026
 * @version Dec. 21, 2026
 */
object SemanticFormationWorkFixture {
  val instant: Instant = Instant.parse("2026-10-30T00:00:00Z")
  val ids: IdGenerationContext = IdGenerationContext.deterministic(IdGenerationContext.DEFAULT_NAMESPACE, "semantic-work-spec")
  def target(): value.SemanticFormationTarget = value.SemanticFormationTarget(
    ids.entityId(EntityCollectionId("major", "minor", "information")), 3L, "textus:publication", "1", "publication", "Saved Book",
    Vector(value.SemanticBinding("isbn", "publication", "9784122025660")), "known", "Controlled source assertion", "manual-correction")
  def snapshot(): EntityRevisionCarrier[entity.SemanticFormationWork] = {
    val selected = target()
    EntityRevisionCarrier(entity.SemanticFormationWork(ids.entityId(entity.SemanticFormationWork.collectionId),
      selected.informationId, selected.informationRevision, Some(selected), Vector.empty, Vector.empty), EntityRevision.createC(7L).TAKE)
  }
  final class Database extends PostgreSQLContainer(DockerImageName.parse("postgres:17.11-bookworm")) {
    withDatabaseName("workbench_semantic")
    withUsername("workbench_semantic")
    withPassword("controlled-test-only")
    withCommand("postgres", "-c", "fsync=on", "-c", "synchronous_commit=on")
  }
  def root(): Path = Files.createTempDirectory(Files.createDirectories(Path.of("target/semantic-work-spec").toAbsolutePath), "case-")
  final class Session(database: Database, root: Path) extends AutoCloseable {
    private val _descriptor = root.resolve("assembly.yaml")
    Files.writeString(_descriptor, s"""subsystem: semantic-work-spec
version: 0.1.0
components:
  - namespace: org.simplemodeling.textus
    id: KnowledgeWorkbench
    version: 0.1.0
subsystemCapabilities:
  providers:
    - name: fixture-runtime
      component: org.simplemodeling.textus.KnowledgeWorkbench
      provides:
        - datastore.optimistic-concurrency@1
        - datastore.persistent@1
        - datastore.transactional@1
        - user-context.current@1
config:
  textus.subsystem.user-mode: multi-user
  textus.component.org.simplemodeling.textus.knowledge-workbench.datastores.application.kind: postgresql
  textus.component.org.simplemodeling.textus.knowledge-workbench.datastores.application.jdbc.url: ${database.getJdbcUrl}
  textus.component.org.simplemodeling.textus.knowledge-workbench.datastores.application.jdbc.user: ${database.getUsername}
  textus.component.org.simplemodeling.textus.knowledge-workbench.datastores.application.jdbc.password: ${database.getPassword}
  textus.component.org.simplemodeling.textus.knowledge-workbench.datastores.application.jdbc.driver: org.postgresql.Driver
security:
  authentication:
    convention: enabled
    fallbackPrivilege: disabled
    providers:
      - name: ${WorkbenchAssemblyFixture.providerName}
        component: ${WorkbenchAssemblyFixture.authenticationId.name}
        enabled: true
""")
    val handle = CncfBootstrap.initialize(BootstrapConfig(cwd = root, args = Array("--discover=classes",
      "--component-dev-dir=" + Path.of(".").toAbsolutePath.normalize(), "--textus.assembly.descriptor=" + _descriptor,
      s"--textus.local-data.root=$root", "command"), modeHint = Some(RunMode.Command),
      extraComponents = subsystem => Vector(WorkbenchAssemblyFixture.authenticationComponent(subsystem,
        Map("semantic-owner-token" -> "controlled-semantic-editor", "semantic-foreign-token" -> "foreign-semantic-editor"))))).TAKE
    private val _base_context = handle.subsystem.components.find(_.componentId == KnowledgeWorkbenchComponent.componentId).get.logic.executionContext()
    // Seed and reconstructed public reads use the initially admitted controlled provider.
    val context = org.goldenport.cncf.security.IngressSecurityResolver.resolve(
      org.goldenport.cncf.subsystem.SubsystemExecutionProfile.Authenticated, _base_context,
      Map("authorization" -> "Bearer semantic-owner-token")).TAKE.executionContext
    private val _datasource = new org.postgresql.ds.PGSimpleDataSource
    _datasource.setURL(database.getJdbcUrl)
    _datasource.setUser(database.getUsername)
    _datasource.setPassword(database.getPassword)
    private val _store = new org.goldenport.cncf.datastore.sql.SqlDataStore(
      org.goldenport.cncf.datastore.sql.PostgreSqlDialectDriver, _datasource)
    context.dataStoreSpace.useDataStore(_store)
    def seed(work: entity.SemanticFormationWork): Consequence[Unit] = for {
      draft <- entity.create.SemanticFormationWork.createC(work.toRecord())
      _ <- new UnitOfWorkInterpreter(new UnitOfWork(context)).evaluateInActiveUnitOfWorkC(
        ConsequenceT.liftF[[X] =>> Program[UnitOfWorkOp, X], org.goldenport.cncf.entity.CreateResult[entity.create.SemanticFormationWork]](
          Free.liftF[UnitOfWorkOp, org.goldenport.cncf.entity.CreateResult[entity.create.SemanticFormationWork]](UnitOfWorkOp.EntityStoreCreate(draft,
            summon[EntityPersistentCreate[entity.create.SemanticFormationWork]]))))
    } yield ()
    def save(work: entity.SemanticFormationWork, revision: Long): Consequence[EntityRevisionCarrier[entity.SemanticFormationWork]] =
      EntityRevision.createC(revision).flatMap { expected =>
        val update = UnitOfWorkOp.EntityStoreUpdateDetached(work, Some(expected), summon[EntityPersistent[entity.SemanticFormationWork]])
        new UnitOfWorkInterpreter(new UnitOfWork(context)).evaluateInActiveUnitOfWorkC(
          ConsequenceT.liftF[[X] =>> Program[UnitOfWorkOp, X], EntityRevisionCarrier[entity.SemanticFormationWork]](
            Free.liftF[UnitOfWorkOp, EntityRevisionCarrier[entity.SemanticFormationWork]](update)))
      }
    def close(): Unit = try handle.close() finally _store.closeC().TAKE
  }

  final class PublicBoundary(val session: Session) {
    import org.goldenport.protocol.Request
    private val _engine = new org.goldenport.cncf.http.HttpExecutionEngine(session.handle.subsystem)
    def admitInformation(): org.simplemodeling.model.datatype.EntityId = {
      val collection = entity.Information.collectionId
      val id = session.context.idGeneration.entityId(collection)
      val candidate = session.context.idGeneration.entityId(entity.InformationCandidate.collectionId)
      val evidence = Record.data("id" -> "urn:evidence:semantic-fixture", "kind" -> "evidence",
        "revision" -> "fixture-1", "retrievalState" -> "available")
      val input = Record.data("id" -> id.print, "candidateId" -> candidate.print, "candidateRevision" -> 1L,
        "approval" -> Record.data("actor" -> "controlled-semantic-editor", "occurredAt" -> instant.toString, "reason" -> "Fixture review"),
        "target" -> Record.data("content" -> "Saved Book ISBN 9784122025660", "evidenceRefs" -> Vector(evidence)))
      execute("admitInformation", input, service = "Information").TAKE
      id
    }
    def http(operation: String, fields: Record, command: Boolean = true,
        token: Option[String] = Some("semantic-owner-token"), service: String = "semantic-work"): org.goldenport.http.HttpResponse = {
      val headers = Record.data("Accept" -> "application/json", "Content-Type" -> "application/x-www-form-urlencoded") ++
        token.map(text => Record.data("Authorization" -> ("Bearer " + text))).getOrElse(Record.empty)
      _engine.execute(org.goldenport.http.HttpRequest.fromPath(
        if (command) org.goldenport.http.HttpRequest.POST else org.goldenport.http.HttpRequest.GET,
        "/knowledge-workbench/" + service + "/" + operation + ".json",
        query = if (command) Record.empty else fields, form = if (command) fields else Record.empty, header = headers))
    }
    def json(response: org.goldenport.http.HttpResponse): io.circe.Json =
      io.circe.parser.parse(response.bag.asString().TAKE).fold(throw _, scala.Predef.identity)
    def record(response: org.goldenport.http.HttpResponse): Record =
      org.goldenport.schema.XSemiStructuredData.fromJson(json(response)).TAKE
    def execute(operation: String, fields: Record,
        service: String = "SemanticWork"): Consequence[org.goldenport.protocol.operation.OperationResponse] = {
      val request = Request.of(component = KnowledgeWorkbenchComponent.name, service = service, operation = operation,
        properties = fields.asMap.toList.map { case (key, datum) => org.goldenport.protocol.Property(key, datum, None) })
      session.handle.subsystem.executeOperationResponseInContext(request, session.context)
    }
    def get(id: org.simplemodeling.model.datatype.EntityId): value.SemanticWorkResult =
      execute("getSemanticWork", Record.data("id" -> id.value)).TAKE match {
        case org.goldenport.protocol.operation.OperationResponse.RecordResponse(record) => value.SemanticWorkResult.createC(record).TAKE
        case other => throw new IllegalStateException("Expected public semantic work result: " + other)
      }
  }

  /** New native component/realm/context and pool; preserve the caller's process-global runtime. */
  def independentlyRead(database: Database, root: Path, id: org.simplemodeling.model.datatype.EntityId): value.SemanticWorkResult = {
    val previousruntime = org.goldenport.cncf.context.GlobalRuntimeContext.current
    val previousglobal = scala.util.Try(org.goldenport.cncf.context.GlobalContext.globalContext).toOption
    val previouslog = org.goldenport.cncf.log.LogBackendHolder.backend
    val reader = new Session(database, root)
    try {
      val request = org.goldenport.protocol.Request.of(component = KnowledgeWorkbenchComponent.name, service = "SemanticWork",
        operation = "getSemanticWork", properties = List(org.goldenport.protocol.Property("id", id.value, None)))
      reader.handle.subsystem.executeOperationResponseInContext(request, reader.context).TAKE match {
        case org.goldenport.protocol.operation.OperationResponse.RecordResponse(record) => value.SemanticWorkResult.createC(record).TAKE
        case other => throw new IllegalStateException("Expected independently reconstructed public work: " + other)
      }
    } finally {
      try reader.close() finally {
        org.goldenport.cncf.context.GlobalRuntimeContext.current = previousruntime
        previousglobal.foreach(org.goldenport.cncf.context.GlobalContext.set)
        previouslog.foreach(org.goldenport.cncf.log.LogBackendHolder.install)
      }
    }
  }

}
