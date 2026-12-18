package vf.myapidoc.controller.api.node

import utopia.flow.generic.model.immutable.Value
import utopia.nexus.controller.api.node.{ApiNode, FindById, NotImplemented}
import vf.myapidoc.controller.api.ApiContext
import vf.myapidoc.controller.api.path.MethodImplementationTarget

/**
 * Provides access to all API node method implementations, based on their IDs.
 * @author Mikko Hilpinen
 * @since 18.12.2026, v0.2
 */
object AllMethodImplementationsNode extends FindById[ApiContext] with NotImplemented[ApiContext]
{
	// ATTRIBUTES   --------------------
	
	override val name: String = "method-implementations"
	
	
	// IMPLEMENTED  --------------------
	
	override protected def find(id: Value): Option[ApiNode[ApiContext]] =
		id.int.map(MethodImplementationTarget.id).map { new MethodImplementationNode(_) }
}
