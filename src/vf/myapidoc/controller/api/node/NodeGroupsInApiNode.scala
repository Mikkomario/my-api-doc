package vf.myapidoc.controller.api.node

import utopia.access.model.enumeration.Method
import utopia.access.model.enumeration.Method.Get
import utopia.flow.collection.immutable.Single
import utopia.flow.generic.model.immutable.{Model, Value}
import utopia.flow.generic.casting.ValueConversions._
import utopia.nexus.controller.api.node.{ApiNode, FindById}
import utopia.nexus.model.response.RequestResult
import utopia.vault.database.Connection
import vf.myapidoc.controller.api.ApiContext
import vf.myapidoc.controller.api.path.{ApiTarget, NodeGroupTarget}
import vf.myapidoc.database.access.api.node.AccessDocumentedApiNodes
import vf.myapidoc.database.access.api.node.group.AccessApiNodeGroups

/**
 * An API node for accessing API node groups
 * @author Mikko Hilpinen
 * @since 01.12.2026, v0.2
 */
class NodeGroupsInApiNode(implicit api: ApiTarget) extends FindById[ApiContext]
{
	// ATTRIBUTES   -----------------------
	
	override val name: String = "node-groups"
	override val allowedMethods: Iterable[Method] = Single(Get)
	
	
	// IMPLEMENTED  -----------------------
	
	override protected def find(id: Value): Option[ApiNode[ApiContext]] = id.intOrString
		.map {
			case Left(groupId) => NodeGroupTarget.id(groupId)
			case Right(groupName) => NodeGroupTarget.named(groupName)
		}
		.map { new NodeGroupNode(_) }
	
	override def apply(method: Method, remainingPath: Seq[String])(implicit context: ApiContext): RequestResult = {
		context.authorizedForDocAccess { (apiId, accessibleTokenTypeIds, connection, restricted) =>
			implicit val c: Connection = connection
			// Pulls the accessible node groups
			val groups = {
				if (restricted) {
					val accessNodes = AccessDocumentedApiNodes.active.whereActiveGroups.inApi(apiId)
					val groupIds = accessNodes.roots.notCurrentlySpecifyingAuthType.groupIds.toSet ++
						accessNodes.whereActiveTokenTypeLinks.acceptingAuths(accessibleTokenTypeIds).groupIds.toSet
					
					AccessApiNodeGroups(groupIds).active.pull
				}
				else
					AccessApiNodeGroups.active.inApi(apiId).pull
			}
			// Returns the node groups
			RequestResult(groups.map { group =>
				Model.from("id" -> group.id, "name" -> group.name, "description" -> group.data.description)
			})
		}
	}
}
