package org.simplemodeling.textus.knowledgeworkbench

import java.nio.file.{Files, Path}
import org.goldenport.Consequence
import org.goldenport.cncf.component.{Component, ComponentId, ComponentInit, ComponentInstanceId, ComponentOrigin}
import org.goldenport.cncf.context.{ExecutionContext, PrincipalId}
import org.goldenport.cncf.security.{AuthenticationProvider, AuthenticationRequest, AuthenticationResult}
import org.goldenport.cncf.subsystem.{GenericSubsystemAuthenticationProviderBinding, GenericSubsystemComponentBinding, GenericSubsystemSecurityBinding, Subsystem}
import org.goldenport.protocol.Protocol
import org.goldenport.protocol.spec.ServiceDefinitionGroup

private[knowledgeworkbench] object WorkbenchAssemblyFixture {
  val authenticationId = ComponentId("org.simplemodeling.textus.WorkbenchFixtureAuthentication")
  val providerName = "workbench-fixture"

  private val _lake_binding =
    "  - namespace: org.simplemodeling.textus\n    id: KnowledgeLake\n    version: 0.1.1\n"

  def withoutLake(repository: Path): String =
    Files.readString(repository.resolve("src/main/car/assembly-descriptor.yaml")).replace(_lake_binding, "")

  def publishedLake: Option[Path] =
    sys.props.get("textus.test.knowledge-lake.car").map(Path.of(_).toAbsolutePath.normalize())

  def authenticationComponent(subsystem: Subsystem, identities: Map[String, String]): Component = {
    val provider = new AuthenticationProvider {
      val name = providerName
      def authenticate(request: AuthenticationRequest)(using ExecutionContext): Consequence[Option[AuthenticationResult]] =
        Consequence.success(request.accessToken.flatMap(identities.get).map(id => AuthenticationResult(PrincipalId(id))))
    }
    val authentication = new Component {
      override def authenticationProviders: Vector[AuthenticationProvider] = Vector(provider)
    }
    val core = Component.Core.create(name = authenticationId.name, componentId = authenticationId,
      instanceId = ComponentInstanceId.default(authenticationId),
      protocol = Protocol(services = ServiceDefinitionGroup(Vector.empty)))
    authentication.initialize(ComponentInit(subsystem, core, ComponentOrigin.Builtin))
    authentication
  }

  def installAuthentication(subsystem: Subsystem, identities: Map[String, String]): Unit = {
    subsystem.add(authenticationComponent(subsystem, identities))
    val descriptor = subsystem.descriptor.get
    val security = descriptor.security.getOrElse(GenericSubsystemSecurityBinding())
    val current = security.authentication.get
    val binding = GenericSubsystemAuthenticationProviderBinding(name = providerName, component = authenticationId.name, enabled = Some(true))
    subsystem.withDescriptor(descriptor.copy(
      componentBindings = descriptor.componentBindings :+ GenericSubsystemComponentBinding(authenticationId.name),
      security = Some(security.copy(authentication = Some(current.copy(
        convention = Some("enabled"), providers = current.providers :+ binding))))))
    org.goldenport.cncf.testutil.RuntimeBindingAdmissionFixture.admit(subsystem)
  }
}
