package org.simplemodeling.textus.knowledgeworkbench

import java.nio.file.{Files, Path}
import org.goldenport.cncf.bootstrap.{BootstrapConfig, CncfBootstrap}
import org.goldenport.cncf.cli.RunMode
import org.goldenport.configuration.{Configuration, ConfigurationTrace, ConfigurationValue, ResolvedConfiguration}
import org.goldenport.cncf.component.{ComponentCreate, ComponentId, ComponentOrigin}
import org.goldenport.cncf.config.RuntimeConfig
import org.goldenport.cncf.security.IngressSecurityResolver
import org.goldenport.cncf.subsystem.{
  DefaultSubsystemFactory,
  GenericSubsystemAssemblyDescriptorSource,
  GenericSubsystemAuthenticationBinding,
  GenericSubsystemDescriptor,
  GenericSubsystemFactory,
  GenericSubsystemLocalSubjectBinding,
  GenericSubsystemSecurityBinding,
  Subsystem,
  SubsystemExecutionProfile
}
import org.goldenport.record.Record
import org.goldenport.protocol.{Property, Request}
import org.goldenport.protocol.operation.OperationResponse
import org.scalatest.GivenWhenThen
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

/*
 * @since   Oct.  3, 2026
 *  version Oct. 30, 2026
 * @version Dec. 26, 2026
 */
final class ComponentFactorySpec extends AnyWordSpec with Matchers with GivenWhenThen {
  private val _foundation = afterWord(
    "in spec:workbench-component-foundation; rule:FND-02/FND-03; phase:1; slice:S1-A"
  )

  "ComponentFactory" should _foundation {
    "create an initialized generated bundle with Candidate operations" in {
      Given("a production default subsystem in server mode and the Workbench repository origin")
      val server = "server"
      val subsystem = DefaultSubsystemFactory.default(Some(server))
      val params = ComponentCreate(
        subsystem,
        ComponentOrigin.Repository("workbench-foundation-spec")
      )

      try {
        When("the Workbench bundle factory creates the component bundle")
        val bundle = new impl.ComponentFactory().create(params)

        Then("the initialized primary has the generated identity and both Candidate operations, with no other participants")
        bundle.primary.core.componentId shouldBe KnowledgeWorkbenchComponent.componentId
        bundle.primary.isPrimaryParticipant shouldBe true
        bundle.primary.operationDefinitions.map(_.name) should contain allOf (
          "registerCandidate",
          "listCandidates",
          "refreshCandidateMaterialEvidence"
        )
        Vector("openSemanticWork", "getSemanticWork", "correctSemanticWork", "decideSemanticWork", "formSemanticWork", "confirmSemanticFormation").foreach { operation =>
          bundle.primary.operationDefinitions.map(_.name) should contain(operation)
        }
        bundle.participants shouldBe Vector(bundle.primary)
      } finally {
        subsystem.shutdown()
      }
    }

    "retain separate native formation and confirmation request ownership" in {
      Given("a Workbench component initialized through its production bundle factory")
      val subsystem = DefaultSubsystemFactory.default(Some("server"))
      try {
        val component = new impl.ComponentFactory().create(ComponentCreate(subsystem,
          ComponentOrigin.Repository("semantic-work-contract-spec"))).primary
        When("the two deliberate semantic commands expose their generated public contracts")
        val definitions = component.operationDefinitions.filter(operation =>
          Set("formSemanticWork", "confirmSemanticFormation").contains(operation.name))
        Then("each command has its own request type and the same observed native selection fields")
        definitions.map(operation => operation.name -> operation.inputType).toSet shouldBe Set(
          "formSemanticWork" -> "SemanticWorkFormation", "confirmSemanticFormation" -> "ConfirmSemanticFormation")
        definitions.foreach { operation =>
          operation.kind shouldBe "COMMAND"
          operation.parameters.map(field => field.name -> field.multiplicity) shouldBe Vector("id" -> "1", "expectedRevision" -> "1")
          operation.outputType shouldBe "SemanticWorkResult"
        }
      } finally subsystem.shutdown()
    }

    "keep starter Candidate operations outside MCP publication" in {
      Given("a Workbench component initialized through its production bundle factory")
      val server = "server"
      val subsystem = DefaultSubsystemFactory.default(Some(server))
      try {
        val bundle = new impl.ComponentFactory().create(
          ComponentCreate(
            subsystem,
            ComponentOrigin.Repository("workbench-foundation-spec")
          )
        )

        When("the initialized component evaluates MCP readiness for both starter Candidate operations")
        val registerready = bundle.primary.isMcpReady("Candidate", "registerCandidate")
        val listready = bundle.primary.isMcpReady("Candidate", "listCandidates")

        Then("neither starter operation is published through MCP")
        registerready shouldBe false
        listready shouldBe false
        bundle.primary.isMcpReady("MaterialWork", "refreshCandidateMaterialEvidence") shouldBe false
      } finally {
        subsystem.shutdown()
      }
    }

    "assembly startup" when {
      "given the complete authored assembly" should {
        "admit the canonical Workbench and its Candidate operations in fixed-user command mode" in {
          Given("the authored Workbench and published Lake assembly with a test-owned local subject")
          val descriptor = _instance_descriptor()
          val configuration = _runtime_configuration(_published_lake())

          When("the production GenericSubsystemFactory constructs the ordinary command subsystem")
          val subsystem = GenericSubsystemFactory.default(descriptor, Some("command"), configuration)
          try {
            val component = subsystem.findComponent(KnowledgeWorkbenchComponent.componentId)
              .getOrElse(fail("the canonical Workbench component was not constructed"))

            Then("the canonical Workbench exposes both Candidate operations, the canonical Lake is present, and the fixed-user execution profile is admitted")
            component.componentId shouldBe KnowledgeWorkbenchComponent.componentId
            subsystem.findComponent(ComponentId("org.simplemodeling.textus.KnowledgeLake")).isDefined shouldBe true
            subsystem.findComponent(ComponentId("org.simplemodeling.textus.KnowledgeHub")) shouldBe None
            component.operationDefinitions.map(_.name) should contain allOf (
              "registerCandidate",
              "listCandidates"
            )
            subsystem.executionProfileC.toOption shouldBe Some(SubsystemExecutionProfile.Fixed)
          } finally {
            subsystem.shutdown()
          }
        }
      }

      "given a catalog in the published Lake CAR" should {
        "read logical Material metadata through Workbench and reject a foreign caller" in {
          val material = "urn:workbench-test:material"
          val owner = "workbench-material-owner"
          val catalog = Record.data("schema" -> "textus.knowledge-lake.material-catalog/1", "materials" -> Vector(
            Record.data("materialRef" -> material, "title" -> "Published Lake fixture", "authorizedSubjects" -> Vector(owner),
              "resources" -> Vector(Record.data("resourceId" -> "original", "role" -> "original", "mediaType" -> "image/png",
                "byteLength" -> 4, "storage" -> Record.data("provider" -> "google-drive", "connectionId" -> "fixture-drive",
                  "resourceKey" -> "PrivateFile_1", "parentKey" -> "PrivateParent_1"))),
              "provenance" -> Vector(Record.data("kind" -> "citation", "reference" -> "urn:workbench-test:source")))))
          val repository = _repository_root
          val root = Files.createTempDirectory(Files.createDirectories(repository.resolve("target/workbench-assembly-spec")), "catalog-")
          val assembly = root.resolve("assembly.yaml")
          val catalogYaml = io.circe.Json.fromString(catalog.toJsonString).noSpaces
          val authored = Files.readString(repository.resolve("src/main/car/assembly-descriptor.yaml"))
          Files.writeString(assembly, authored.replace("    id: KnowledgeLake\n    version: 0.1.1\n",
            s"    id: KnowledgeLake\n    version: 0.1.1\n    config:\n      material.reference.catalog: $catalogYaml\n")
            .replace("    fallbackPrivilege: disabled\n", "    fallbackPrivilege: disabled\n    localSubject:\n      id: workbench-catalog-fixture\n"))
          val workbench = repository.resolve("target/textus-knowledge-workbench-0.1.1.car")
          val handle = CncfBootstrap.initialize(BootstrapConfig(cwd = root, args = Array(
            s"--component-file=$workbench", s"--component-file=${_published_lake()}",
            s"--textus.assembly.descriptor=$assembly", s"--textus.local-data.root=$root", "command"),
            modeHint = Some(RunMode.Command))).TAKE
          try {
            val subsystem = handle.subsystem
            WorkbenchAssemblyFixture.installAuthentication(subsystem, Map("fixture-owner" -> owner, "fixture-other" -> "other-user"))
            val component = subsystem.findComponent(KnowledgeWorkbenchComponent.componentId).get
            val request = Request.of(component = KnowledgeWorkbenchComponent.name, service = "MaterialWork",
              operation = "inspectMaterial", properties = List(Property("materialRef", material, None)))
            def inspect(token: String) = IngressSecurityResolver.resolve(SubsystemExecutionProfile.Authenticated,
              component.logic.executionContext(), Map("Authorization" -> ("Bearer " + token))).flatMap(context =>
              subsystem.executeOperationResponseInContext(request, context.executionContext))

            inspect("fixture-owner").TAKE match {
              case OperationResponse.RecordResponse(record) =>
                record.getString("materialRef") shouldBe Some(material)
                record.getString("title") shouldBe Some("Published Lake fixture")
                record.toJsonString should not include ("PrivateFile_1")
              case other => fail(s"Expected logical Material metadata: $other")
            }
            inspect("fixture-other").isSuccess shouldBe false
          } finally handle.close()
        }
      }

      "given the same assembly without its capability providers" should {
        "reject production admission with the required-capability diagnostic" in {
          Given("the same authored Workbench and published Lake assembly with an explicitly empty native capability providers override")
          val descriptor = _without_capability_providers(_instance_descriptor())
          val configuration = _runtime_configuration(_published_lake())
          var constructed: Option[Subsystem] = None

          try {
            When("the production GenericSubsystemFactory attempts ordinary command subsystem construction")
            val failure = intercept[Exception] {
              constructed = Some(GenericSubsystemFactory.default(descriptor, Some("command"), configuration))
            }

            Then("admission fails because no declared provider supplies the required optimistic concurrency capability")
            failure.getMessage should include ("datastore.optimistic-concurrency@1")
            failure.getMessage should include ("no declared provider supplies it")
            constructed shouldBe None
          } finally {
            constructed.foreach(_.shutdown())
          }
        }
      }
    }
  }

  private def _instance_descriptor(): GenericSubsystemDescriptor = {
    val descriptor = GenericSubsystemDescriptor.load(
      _repository_root.resolve("src/main/car/assembly-descriptor.yaml")
    ).toOption.getOrElse(fail("the authored Workbench assembly descriptor did not load"))
    val security = descriptor.security.getOrElse(GenericSubsystemSecurityBinding())
    val authentication = security.authentication.getOrElse(GenericSubsystemAuthenticationBinding())
    descriptor.copy(security = Some(security.copy(authentication = Some(authentication.copy(
      localSubject = Some(GenericSubsystemLocalSubjectBinding("workbench-assembly-spec-user"))
    )))))
  }

  private def _without_capability_providers(descriptor: GenericSubsystemDescriptor): GenericSubsystemDescriptor = {
    val source = GenericSubsystemAssemblyDescriptorSource(
      Record.data("subsystemCapabilities" -> Record.data("providers" -> Vector.empty[Record])),
      "workbench-assembly-spec"
    )
    GenericSubsystemDescriptor.applyAssemblyOverrideC(descriptor, source).toOption
      .getOrElse(fail("the provider-empty assembly override did not apply"))
  }

  private def _runtime_configuration(lake: Path): ResolvedConfiguration = {
    val root = Files.createTempDirectory(
      Files.createDirectories(_repository_root.resolve("target/workbench-assembly-spec")), "case-")
    val workbench = "textus.component.org.simplemodeling.textus.knowledge-workbench.datastores.application"
    ResolvedConfiguration(
      Configuration(Map(
        RuntimeConfig.repositoryDirKey -> ConfigurationValue.StringValue(
          s"component-dev-dir:${_repository_root}"
        ),
        RuntimeConfig.componentFileKey -> ConfigurationValue.StringValue(lake.toString),
        "textus.local-data.root" -> ConfigurationValue.StringValue(root.toString),
        s"$workbench.kind" -> ConfigurationValue.StringValue("sqlite"),
        s"$workbench.path" -> ConfigurationValue.StringValue(root.resolve("workbench.db").toString)
      )),
      ConfigurationTrace.empty
    )
  }

  private def _repository_root: Path = Path.of(".").toAbsolutePath.normalize()

  private def _published_lake(): Path =
    WorkbenchAssemblyFixture.publishedLake.getOrElse(cancel("Set textus.test.knowledge-lake.car to the published 0.1.1 CAR"))
}
