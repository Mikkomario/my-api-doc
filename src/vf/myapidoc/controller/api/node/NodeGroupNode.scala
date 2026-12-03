package vf.myapidoc.controller.api.node

import utopia.access.model.enumeration.Method
import utopia.access.model.enumeration.Method.Get
import utopia.access.model.enumeration.Status.NotFound
import utopia.flow.collection.CollectionExtensions._
import utopia.flow.collection.immutable.tree.ValueTree
import utopia.flow.collection.immutable.{OptimizedIndexedSeq, Single}
import utopia.flow.util.EitherExtensions._
import utopia.nexus.controller.api.node.LeafNode
import utopia.nexus.model.response.RequestResult
import utopia.vault.database.Connection
import vf.myapidoc.controller.api.ApiContext
import vf.myapidoc.controller.api.path.NodeGroupTarget
import vf.myapidoc.database.access.api.node.AccessDocumentedApiNodes
import vf.myapidoc.database.access.api.node.auth.AccessNodeAuthTypeLinks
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
	
	//noinspection ScalaUnnecessaryParentheses
	private def pullAccessibleNodeSummaries(groupId: Int, accessibleTokenTypeIds: Set[Int], restrictedAccess: Boolean)
	                                       (implicit connection: Connection) =
	{
		// Case: Node access is restricted => Determines which nodes are accessible
		if (restrictedAccess) {
			// Pulls the node structure as ID trees
			val accessNodes = AccessDocumentedApiNodes.active.inGroup(groupId)
			val nodeIdTrees = accessNodes.toIdTrees
			
			// Pulls authorization token links and determines which nodes are accessible
			val authLinksPerNode = AccessNodeAuthTypeLinks.active.whereActiveNodes.inGroup(groupId)
				.pullAndGroupBy { _.nodeId }
			
			// Returns targeted methods and whether the listed methods are accessible
			// If the second value is false, accessibility should be assumed by default
			def listAccessibleMethodsIn(nodeId: Int) = {
				authLinksPerNode.get(nodeId) match {
					case Some(authLinks) =>
						// Reviews the auth options of this node
						val (defaultValues, methodValues) = authLinks.divideWith { link =>
							val accessible = accessibleTokenTypeIds.contains(link.authTypeId)
							link.method match {
								case Some(method) => Right(method -> accessible)
								case None => Left(accessible)
							}
						}
						// Case: The default case is accepted => Lists all methods that are NOT accessible
						if (defaultValues.contains(true))
							methodValues.iterator.filter { !_._2 }.map { _._1 }.toSet -> false
						// Case: No default case is accessible => Lists all methods that are accessible
						else
							methodValues.iterator.filter { _._2 }.map { _._1 }.toSet -> true
					
					case None => Set[Method]() -> true
				}
			}
			
			// Reviews the node ID trees and finds the accessible nodes
			// Builds 3 values per accessible node:
			//      1. Node ID
			//      2. Accessible or inaccessible methods
			//      3. Whether value 2 lists accessible methods
			val accessibleBuilder = OptimizedIndexedSeq.newBuilder[(Int, Set[Method], Boolean)]
			// Processes node trees, adding nodes to accessibleBuilder where appropriate
			def processNode(node: ValueTree[Int]): Unit = {
				val nodeId = node.value
				val accessibleByDefault = {
					// Case: Authorization is specified for this node => Checks which methods (if any) are accessible
					if (authLinksPerNode.contains(nodeId)) {
						val (methods, methodsAreAccessible) = listAccessibleMethodsIn(nodeId)
						// Case: No access
						if (methodsAreAccessible && methods.isEmpty)
							false
						// Case: Accessible => Remembers this node, and which methods were accessible
						else {
							accessibleBuilder += ((nodeId, methods, methodsAreAccessible))
							!methodsAreAccessible
						}
					}
					// Case: Inherited access => Remembers this node
					else {
						accessibleBuilder += ((nodeId, Set[Method](), false))
						true
					}
				}
				// Case: Accessible node (by default) => Continues recursively
				if (accessibleByDefault)
					node.children.foreach(processNode)
				// Case: Inaccessible node (by default) => Checks if it contains accessible child nodes
				else
					node
						.rootsBelowWhereIterator { node =>
							authLinksPerNode.get(node.value).exists { _.exists { link =>
								accessibleTokenTypeIds.contains(link.authTypeId)
							} }
						}
						// Case: Accessible child node found => Remembers it and continues recursively
						.foreach { node =>
							val nodeId = node.value
							val (methods, methodsAreAccessible) = listAccessibleMethodsIn(nodeId)
							
							accessibleBuilder += ((nodeId, methods, methodsAreAccessible))
							node.children.foreach(processNode)
						}
			}
			nodeIdTrees.foreach(processNode)
			val accessibleMethodsPerNode = accessibleBuilder.result().iterator
				.map { case (nodeId, methods, methodsAreAccessible) => nodeId -> (methods, methodsAreAccessible) }
				.toMap
			
			// Pulls node summaries
			// and filters out method implementations that are not accessible using the current authorization
			AccessDocumentedApiNodes.currentSummaries(accessibleMethodsPerNode.keys).pull.map { node =>
				val (methods, methodsAreAccessible) = accessibleMethodsPerNode(node.id)
				if (methodsAreAccessible)
					node.onlyMethods(methods)
				else
					node.withoutMethods(methods)
			}
		}
		// Case: Unrestricted access => Pulls all nodes in this group
		else
			AccessDocumentedApiNodes.currentSummaries.inGroup(groupId).pull
	}
}
