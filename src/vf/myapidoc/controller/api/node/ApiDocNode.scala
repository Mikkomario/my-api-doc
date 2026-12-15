package vf.myapidoc.controller.api.node

import utopia.access.model.enumeration.Method
import utopia.access.model.enumeration.Method.Get
import utopia.flow.collection.immutable.Single
import utopia.flow.generic.casting.ValueConversions._
import utopia.flow.operator.equality.EqualsExtensions._
import utopia.nexus.controller.api.node.ApiNode
import utopia.nexus.model.api.PathFollowResult
import utopia.nexus.model.api.PathFollowResult.Follow
import utopia.nexus.model.response.RequestResult
import vf.myapidoc.controller.api.ApiContext
import vf.myapidoc.controller.api.path.{ApiNodeTarget, ApiTarget}

/**
 * An API node for accessing an individual APIs documentation
 * @author Mikko Hilpinen
 * @since 15.12.2026, v0.2
 */
class ApiDocNode(implicit api: ApiTarget) extends ApiNode[ApiContext]
{
	// ATTRIBUTES   ----------------------
	
	override val allowedMethods: Iterable[Method] = Single(Get)
	
	private val groupsNode = new NodeGroupsNode()
	
	
	// IMPLEMENTED  ----------------------
	
	override def name: String = api.toString
	
	override def follow(step: String)(implicit context: ApiContext): PathFollowResult[ApiContext] = {
		if (step ~== groupsNode.name)
			Follow(groupsNode)
		else {
			val nodeTarget = step.int match {
				case Some(nodeId) => ApiNodeTarget.id(nodeId)
				case None => ApiNodeTarget.named(step)
			}
			Follow(new ApiNodeNode(nodeTarget))
		}
	}
	
	// TODO: Return API name & ID
	override def apply(method: Method, remainingPath: Seq[String])(implicit context: ApiContext): RequestResult = ???
}
