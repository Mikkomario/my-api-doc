package vf.myapidoc.controller.api.node

import utopia.flow.generic.model.immutable.Value
import utopia.nexus.controller.api.node.{ApiNode, FindById, NotImplemented}
import vf.myapidoc.controller.api.ApiContext
import vf.myapidoc.controller.api.path.ApiNodeTarget

/**
 * An API node that provides access to all API nodes across all APIs
 * @author Mikko Hilpinen
 * @since 15.12.2026, v0.2
 */
object AllApiNodesNode extends FindById[ApiContext] with NotImplemented[ApiContext]
{
	// ATTRIBUTES   ----------------------
	
	override val name: String = "nodes"
	
	
	// IMPLEMENTED  ----------------------
	
	override protected def find(id: Value): Option[ApiNode[ApiContext]] =
		id.int.map { nodeId => new ApiNodeNode(ApiNodeTarget.id(nodeId)) }
}
