package vf.myapidoc.controller.api

import utopia.flow.collection.CollectionExtensions._
import utopia.flow.collection.immutable.Pair
import utopia.nexus.controller.api.ApiRoot
import utopia.nexus.controller.api.node.ApiNode
import utopia.nexus.controller.servlet.ApiServlet
import utopia.nexus.controller.write.JsonOrXmlContentWriter
import utopia.nexus.model.request.StreamOrReader
import utopia.nexus.model.servlet.ParameterEncoding
import utopia.vigil.controller.api.node.{ScopesNode, TokensNode}
import vf.myapidoc.controller.api.node._
import vf.myapidoc.controller.api.path.ApiTarget
import vf.myapidoc.database.SetupDb
import vf.myapidoc.database.access.api.{AccessApi, AccessApis}
import vf.myapidoc.util.Common

import java.nio.file.Path
import scala.concurrent.ExecutionContext

/**
 * An interface for managing the MyApiDoc API.
 * @author Mikko Hilpinen
 * @since 20.12.2026, v0.2
 */
class Api extends ApiServlet()(Common.jsonParser, Common.newScribe("API"))
{
	// ATTRIBUTES   --------------------------
	
	override implicit val exc: ExecutionContext = Common.exc
	override implicit val expectedParameterEncoding: ParameterEncoding = ParameterEncoding.none
	
	
	// IMPLEMENTED  --------------------------
	
	override protected def setupDbAccess(webappDir: Path): Boolean = SetupDb(rootPath = webappDir)
	
	override protected def setupApi(contextPath: String): ApiRoot[_, StreamOrReader] = {
		val builder = ApiRoot.newBuilder[ApiContext](contextPath, JsonOrXmlContentWriter()) {
			(request, _) => new ApiContext(request)
		}
		
		// Checks whether to apply the default API
		val hasDefault = Common.cPool
			.logging { implicit c =>
				AccessApi.default.id.pull.orElse { AccessApis.root.ids.stream { _.only() } } match {
					case Some(defaultApiId) =>
						implicit val defaultTarget: ApiTarget = ApiTarget.id(defaultApiId)
						// Applies direct nodes for the default API
						builder ++= Pair(new NodeGroupsInApiNode(), new NodesInApiNode())
						true
						
					case None => false
				}
            }
			.getOrElse(false)
		
		// Adds the non-API-specific nodes
		builder ++= Pair(ApisNode, AllMethodImplementationsNode)
		if (!hasDefault)
			builder ++= Pair(AllNodeGroupsNode, AllApiNodesNode)
		
		// Also adds Vigil nodes for authorization
		builder ++= Pair[ApiNode[ApiContext]](
			TokensNode.includingTemplates[ApiContext](ApiScope.dev),
			new ScopesNode(ApiScope.public, ApiScope.dev))
	
		builder.result()
	}
	
	override protected def finishInit(webappDir: Path): Unit = Common.newScribe("API.init.finish").info("API started")
	
	override protected def terminate(): Unit = Common.exc.stop()
}
