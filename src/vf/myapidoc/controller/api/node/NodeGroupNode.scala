package vf.myapidoc.controller.api.node

import utopia.access.model.enumeration.Method
import utopia.access.model.enumeration.Method.Get
import utopia.access.model.enumeration.Status.NotFound
import utopia.flow.collection.immutable.tree.ValueTree
import utopia.flow.collection.immutable.{IntSet, Single}
import utopia.flow.util.EitherExtensions._
import utopia.nexus.controller.api.node.LeafNode
import utopia.nexus.model.response.RequestResult
import utopia.vault.database.Connection
import vf.myapidoc.controller.api.ApiContext
import vf.myapidoc.controller.api.path.NodeGroupTarget
import vf.myapidoc.database.access.api.node.AccessDocumentedApiNodes
import vf.myapidoc.database.access.api.node.group.AccessApiNodeGroup
import vf.myapidoc.model.response.ApiNodeGroupSummary

/**
 * An API node that represents a documented API node group
 * @param target Targeted API node group identifier
 * @author Mikko Hilpinen
 * @since 01.12.2026, v0.2
 */
class NodeGroupNode(target: NodeGroupTarget) extends LeafNode[ApiContext]
{
	// IMPLEMENTED  --------------------------
	
	override def name: String = target.toString
	override def allowedMethods: Iterable[Method] = Single(Get)
	
	override def apply(method: Method, remainingPath: Seq[String])(implicit context: ApiContext): RequestResult = {
		import target.apiTarget
		// Authorizes the request
		context.authorizeForDocAccess { (_, accessibleTokenTypeIds, connection, restrictedAccess) =>
			implicit val c: Connection = connection
			// Resolves the targeted node group ID
			target.resolve(validate = true).leftOrMap { groupId =>
				// Pulls group data
				AccessApiNodeGroup(groupId).pull match {
					case Some(group) =>
						// Case: Group has been removed => 404
						if (group.data.removingUpdateId.isDefined)
							NotFound -> s"Node group $groupId is no longer present in the API"
						// Case: Valid group => Pulls node data and returns a summary
						else {
							val nodes = pullAccessibleNodeSummaries(groupId, accessibleTokenTypeIds, restrictedAccess)
							RequestResult(ApiNodeGroupSummary(groupId, group.name, group.description, nodes))
						}
					// Case: Not found => 404
					case None => NotFound -> s"Invalid node group ID $groupId"
				}
			}
		}
	}
	
	
	// OTHER    ----------------------------
	
	private def pullAccessibleNodeSummaries(groupId: Int, accessibleTokenTypeIds: Iterable[Int], restrictedAccess: Boolean)
	                                       (implicit connection: Connection) =
	{
		// Case: Node access is restricted => Determines which nodes are accessible
		if (restrictedAccess) {
			// Pulls the node structure as ID trees
			val accessNodes = AccessDocumentedApiNodes.active.inGroup(groupId)
			val nodeIdTrees = accessNodes.toIdTrees
			
			// Checks which nodes are accessible and which may be accessible via inheritance
			val nodeIdsWithoutDirectAuthLink = accessNodes.notCurrentlySpecifyingAuthType.ids.toSet
			val directlyAccessibleNodeIds = accessNodes
				.whereActiveTokenTypeLinks.acceptingAuths(accessibleTokenTypeIds)
				.ids.toSet
			
			// Reviews the node ID trees and finds the accessible nodes
			val accessibleBuilder = IntSet.newBuilder
			def processNode(node: ValueTree[Int]): Unit = {
				// Case: Accessible node => Remembers it and continues recursively
				if (nodeIdsWithoutDirectAuthLink.contains(node.value) || directlyAccessibleNodeIds.contains(node.value)) {
					accessibleBuilder += node.value
					node.children.foreach(processNode)
				}
				// Case: Inaccessible node => Checks if it contains accessible child nodes
				else
					node.rootsBelowWhereIterator { node => directlyAccessibleNodeIds.contains(node.value) }
						.foreach { node2 =>
							// Case: Accessible child node => Remembers it and continues recursively
							accessibleBuilder += node2.value
							node2.children.foreach(processNode)
						}
			}
			nodeIdTrees.foreach(processNode)
			
			// Pulls node summaries
			AccessDocumentedApiNodes.currentSummaries(accessibleBuilder.result()).pull
		}
		// Case: Unrestricted access => Pulls all nodes in this group
		else
			AccessDocumentedApiNodes.currentSummaries.inGroup(groupId).pull
	}
}
