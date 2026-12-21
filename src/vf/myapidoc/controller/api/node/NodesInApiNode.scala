package vf.myapidoc.controller.api.node

import utopia.flow.generic.model.immutable.Value
import utopia.nexus.controller.api.node.{ApiNode, FindById, NotImplemented}
import vf.myapidoc.controller.api.ApiContext
import vf.myapidoc.controller.api.path.{ApiNodeTarget, ApiTarget}

/**
 * An API node for accessing API nodes in a specific API
 * @author Mikko Hilpinen
 * @since 20.12.2026, v0.2
 */
class NodesInApiNode(implicit api: ApiTarget) extends FindById[ApiContext] with NotImplemented[ApiContext]
{
	// ATTRIBUTES	--------------------
	
	override val name: String = "nodes"
	
	
	// IMPLEMENTED	---------------------
	
	override protected def find(id: Value): Option[ApiNode[ApiContext]] = id.intOrString
		.map {
			case Left(nodeId) => ApiNodeTarget.id(nodeId)
			case Right(nodeName) => ApiNodeTarget.named(nodeName)
		}
		.map { new ApiNodeNode(_) }
}
