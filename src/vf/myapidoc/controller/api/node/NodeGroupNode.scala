package vf.myapidoc.controller.api.node

import utopia.access.model.enumeration.Method
import utopia.access.model.enumeration.Method.Get
import utopia.flow.collection.immutable.Single
import utopia.nexus.controller.api.node.LeafNode
import utopia.nexus.model.response.RequestResult
import vf.myapidoc.controller.api.ApiContext
import vf.myapidoc.controller.api.path.NodeGroupTarget

/**
 * An API node that represents a documented API node group
 * @author Mikko Hilpinen
 * @since 01.12.2026, v0.2
 */
class NodeGroupNode(target: NodeGroupTarget) extends LeafNode[ApiContext]
{
	// IMPLEMENTED  --------------------------
	
	override def name: String = target.toString
	override def allowedMethods: Iterable[Method] = Single(Get)
	
	override def apply(method: Method, remainingPath: Seq[String])(implicit context: ApiContext): RequestResult = ???
}
