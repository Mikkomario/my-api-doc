package vf.myapidoc.controller.api.node

import utopia.access.model.enumeration.Method
import utopia.access.model.enumeration.Method.Get
import utopia.access.model.enumeration.Status.Unauthorized
import utopia.flow.collection.CollectionExtensions._
import utopia.flow.collection.immutable.{Empty, Single}
import utopia.flow.generic.model.immutable.Value
import utopia.flow.util.EitherExtensions._
import utopia.nexus.controller.api.node.{ApiNode, FindById}
import utopia.nexus.model.response.RequestResult
import utopia.vault.database.Connection
import vf.myapidoc.controller.api.ApiContext
import vf.myapidoc.controller.api.path.ApiNodeTarget
import vf.myapidoc.database.access.api.node.AccessDocumentedApiNode
import vf.myapidoc.database.access.api.node.auth.AccessNodeAuthTypeLinks
import vf.myapidoc.database.access.api.node.auth.scope.{AccessAdditionalNodeAuthScopeRequirements, AccessNodeAuthScopeLinks}
import vf.myapidoc.database.access.api.node.path.AccessApiNodePaths
import vf.myapidoc.database.access.auth.scope.AccessDocumentedScopes
import vf.myapidoc.database.store.ModelSchemaDb
import vf.myapidoc.model.combined.api.{DetailedApiNodePath, DetailedNodeAuthScopeLink}
import vf.myapidoc.model.stored.api.DocumentedApiNode

/**
 * An API node that represents a documented API node
 * @author Mikko Hilpinen
 * @since 01.12.2026, v0.2
 */
class ApiNodeNode(node: ApiNodeTarget) extends FindById[ApiContext]
{
	// IMPLEMENTED  ----------------------
	
	override def name: String = node.toString
	override def allowedMethods: Iterable[Method] = Single(Get)
	
	override protected def find(id: Value): Option[ApiNode[ApiContext]] = ???
	
	override def apply(method: Method, remainingPath: Seq[String])(implicit context: ApiContext): RequestResult =
		context.authorizeForDocAccessUsing { implicit c => node.api.resolve(validate = true).mapRight { _ -> () } } {
			(apiId, _, accessibleTokenTypeIds, connection, restricted) =>
				implicit val c: Connection = connection
				node.resolve().leftOrMap { completeNode(_, accessibleTokenTypeIds, restricted) }
		}
		
	
	// OTHER    ------------------------
	
	private def completeNode(node: DocumentedApiNode, accessibleTokenTypeIds: Set[Int], restricted: Boolean)
	                        (implicit connection: Connection): RequestResult =
	{
		// Pulls parent node information
		val parents = node.parentId match {
			case Some(parentId) => AccessDocumentedApiNode(parentId).bottomToTopIterator.toOptimizedSeq
			case None => Empty
		}
		val nodes = node +: parents
		
		// Looks up the authorization that affect this node, either direct or inherited
		val authOptions = nodes.iterator.map { node => AccessNodeAuthTypeLinks.detailed.active.ofNode(node.id).pull }
			.find { _.nonEmpty }.getOrElse(Empty)
		
		// Case: Authorized to view this node => Pulls and returns node information
		if (!restricted || authOptions.isEmpty ||
			authOptions.exists { auth => accessibleTokenTypeIds.contains(auth.authTypeId) })
		{
			// Looks up scope requirements, either direct or inherited
			val scopeOptions = nodes.iterator.map { node => AccessNodeAuthScopeLinks.active.ofNode(node.id).pull }
				.find { _.nonEmpty } match
			{
				case Some(scopeLinks) =>
					val additionalLinks = AccessAdditionalNodeAuthScopeRequirements
						.extendingLinks(scopeLinks.view.map { _.id })
						.pullAndGroupBy { _.scopeLinkId }
					val scopeById = AccessDocumentedScopes(
						scopeLinks.iterator.map { _.scopeId } ++
							additionalLinks.valuesIterator.flatten.map { _.scopeId })
						.toMapBy { _.id }
					
					scopeLinks.map { link =>
						DetailedNodeAuthScopeLink(link.id, link.data,
							scopes = (Iterator.single(link.scopeId) ++
								additionalLinks(link.id).iterator.map { _.scopeId })
								.flatMap(scopeById.get).toOptimizedSeq)
					}
				
				case None => Empty
			}
			
			// Pulls path information
			val pathsPerNode = {
				val paths = AccessApiNodePaths.active.ofNodes(nodes.view.map { _.id }).pull
				val params = ModelSchemaDb.pullDetailedModelsUsing { _(paths.iterator.flatMap { _.paramsModelSchemaId }) }
				paths.iterator
					.map { path =>
						DetailedApiNodePath(path.id, path.data, params = path.paramsModelSchemaId.flatMap(params.get))
					}
					.groupToSeqsBy { _.nodeId }
			}
			
			// Pulls method implementation information
			// TODO: Continue
			
			???
		}
		// Case: This node is not available using the current authorization => 401
		else
			Unauthorized -> "You're not authorized to view this node's documentation"
	}
}
