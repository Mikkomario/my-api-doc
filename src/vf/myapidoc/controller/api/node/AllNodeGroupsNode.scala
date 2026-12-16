package vf.myapidoc.controller.api.node

import utopia.flow.generic.model.immutable.Value
import utopia.nexus.controller.api.node.{ApiNode, FindById, NotImplemented}
import vf.myapidoc.controller.api.ApiContext
import vf.myapidoc.controller.api.path.NodeGroupTarget

/**
 * An API node for accessing all API node groups via group ID
 * @author Mikko Hilpinen
 * @since 15.12.2026, v0.2
 */
object AllNodeGroupsNode extends FindById[ApiContext] with NotImplemented[ApiContext]
{
	// ATTRIBUTES   ------------------
	
	override val name: String = "node-groups"
	
	
	// IMPLEMENTED  ------------------
	
	override protected def find(id: Value): Option[ApiNode[ApiContext]] =
		id.int.map { groupId => new NodeGroupNode(NodeGroupTarget.id(groupId)) }
}
