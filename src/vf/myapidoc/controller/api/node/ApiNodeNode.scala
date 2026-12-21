package vf.myapidoc.controller.api.node

import utopia.access.model.enumeration.Method
import utopia.access.model.enumeration.Method.Get
import utopia.access.model.enumeration.Status.Unauthorized
import utopia.flow.collection.CollectionExtensions._
import utopia.flow.collection.immutable.tree.ValueTree
import utopia.flow.collection.immutable.{Empty, Single}
import utopia.flow.generic.model.immutable.Value
import utopia.flow.operator.equality.EqualsExtensions._
import utopia.flow.util.EitherExtensions._
import utopia.flow.util.StringExtensions._
import utopia.nexus.controller.api.node.{ApiNode, FindById}
import utopia.nexus.model.response.RequestResult
import utopia.vault.database.Connection
import vf.myapidoc.controller.api.ApiContext
import vf.myapidoc.controller.api.path.{ApiNodeTarget, MethodImplementationTarget}
import vf.myapidoc.database.access.api.node.AccessDocumentedApiNode
import vf.myapidoc.database.access.api.node.auth.AccessNodeAuthTypeLinks
import vf.myapidoc.database.access.api.node.auth.scope.AccessNodeAuthScopeLinks
import vf.myapidoc.database.access.api.node.impl.AccessApiNodeMethodImplementations
import vf.myapidoc.database.access.api.node.path.AccessApiNodePaths
import vf.myapidoc.database.store.{AuthDocDb, ModelSchemaDb}
import vf.myapidoc.model.combined.api.DetailedApiNodePath
import vf.myapidoc.model.combined.schema.DetailedPropertySchema
import vf.myapidoc.model.partial.api.HasNodeAuthLinkProps
import vf.myapidoc.model.response.{ApiNodeDetails, ApiNodeMethodImplementationSummary, NamedItem}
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
	
	// Provides access to method implementation documentation
	override protected def find(id: Value): Option[ApiNode[ApiContext]] = id.string.flatMap { methodName =>
		Method.values.find { _.name ~== methodName }.map { method =>
			new MethodImplementationNode(MethodImplementationTarget.ofMethod(method)(node))
		}
	}
	
	override def apply(method: Method, remainingPath: Seq[String])(implicit context: ApiContext): RequestResult =
		context.authorizedForDocAccessUsing { implicit c => node.api.resolve(validate = true).mapRight { _ -> () } } {
			(_, _, accessibleTokenTypeIds, connection, restricted) =>
				implicit val c: Connection = connection
				node.resolve().leftOrMap { completeNode(_, accessibleTokenTypeIds, restricted) }
		}
		
	
	// OTHER    ------------------------
	
	private def completeNode(node: DocumentedApiNode, accessibleTokenTypeIds: Set[Int], restricted: Boolean)
	                        (implicit connection: Connection): RequestResult =
	{
		def linkIsAccessible(link: HasNodeAuthLinkProps) = accessibleTokenTypeIds.contains(link.authId)
		def containsAccessible(links: IterableOnce[HasNodeAuthLinkProps]) =
			links.iterator.exists(linkIsAccessible)
		
		// Pulls parent node information
		val parents = node.parentId match {
			case Some(parentId) => AccessDocumentedApiNode(parentId).bottomToTopIterator.toOptimizedSeq
			case None => Empty
		}
		
		// Looks up the authorization that affect this node, either direct (Right) or inherited (Left)
		val (authOptions, inheritsAuth) = AccessNodeAuthTypeLinks.detailed.active.ofNode(node.id).pull.notEmpty match {
			case Some(direct) => direct -> false
			case None =>
				val options = parents.iterator
					.map { node => AccessNodeAuthTypeLinks.detailed.active.ofNode(node.id).default.pull }
					.find { _.nonEmpty }.getOrElse(Empty)
				options -> true
		}
		
		// Case: Authorized to view this node => Pulls and returns node information
		if (!restricted || authOptions.isEmpty || containsAccessible(authOptions)) {
			val nodes = node +: parents
			
			// Looks up scope requirements, either direct (Right) or inherited (Left)
			val scopeOptions = AccessNodeAuthScopeLinks.active.ofNode(node.id).pull.notEmpty match {
				case Some(directLinks) => AuthDocDb.completeNodeScopeLinks(directLinks)
				case None =>
					parents.iterator.map { node => AccessNodeAuthScopeLinks.active.ofNode(node.id).default.pull }
						.find { _.nonEmpty } match
					{
						case Some(indirectLinks) => AuthDocDb.completeNodeScopeLinks(indirectLinks)
						case None => Empty
					}
			}
			
			// Pulls path information
			val nodeIds = nodes.map { _.id }
			val pathsPerNode = {
				val paths = AccessApiNodePaths.active.ofNodes(nodeIds).pull
				val params = ModelSchemaDb
					.pullDetailedModelsUsing { _(paths.iterator.flatMap { _.paramsModelSchemaId }) }
				paths.iterator
					.map { path =>
						DetailedApiNodePath(path.id, path.data, params = path.paramsModelSchemaId.flatMap(params.get))
					}
					.groupToSeqsBy { _.nodeId }
			}
			val pathTrees = pathTreesFrom(childToParentNodeIds = nodeIds, nextIndex = nodeIds.size - 1,
				parent = "", parentParams = Empty, pathsPerNode = pathsPerNode)
				.toOptimizedSeq
			
			// Pulls method implementation information
			val accessImplementations = AccessApiNodeMethodImplementations.active.ofNode(node.id)
			val methodImplementations = {
				// Case: All methods are accessible => Pulls all information
				if (!restricted || inheritsAuth || authOptions.forall { _.isDefault })
					accessImplementations.pull
				// Case: Only certain methods may be accessible => Limits the pulled information
				else {
					val accessibleByDefault = authOptions.iterator.filter { _.isDefault }.nonEmptyIterator match {
						case Some(defaultLinksIter) => containsAccessible(defaultLinksIter)
						case None => true
					}
					
					if (accessibleByDefault)
						accessImplementations
							.excludingMethods(
								authOptions.iterator.filterNot(linkIsAccessible).flatMap { _.method }.toSet)
							.pull
					else
						accessImplementations
							.ofMethods(authOptions.iterator.filter(linkIsAccessible).flatMap { _.method }.toSet)
							.pull
				}
			}
			
			// Determines authorization for each method implementation
			val authOptionsPerMethod = groupAuthByMethod(authOptions) { _.token }
			val scopesPerMethod = groupAuthByMethod(scopeOptions) { _.scopes }
			
			// Combines the collected information
			RequestResult(ApiNodeDetails(id = node.id, groupId = node.groupId, name = node.name,
				paths = pathTrees.iterator.flatMap { _.leavesIterator }.map { _.value }.toOptimizedSeq,
				implementations = methodImplementations.map { impl =>
					val method = impl.method
					ApiNodeMethodImplementationSummary(impl.id, method,
						authOptions = authOptionsPerMethod(method).map { case (tokenType, description) =>
							NamedItem(tokenType.id, tokenType.name, description)
						},
						scopeOptions = scopesPerMethod(method), description = impl.description)
				},
				description = node.description))
		}
		// Case: This node is not available using the current authorization => 401
		else
			Unauthorized -> "You're not authorized to view this node's documentation"
	}
	
	// Recursively iterates node IDs from right to left
	private def pathTreesFrom(childToParentNodeIds: Seq[Int], nextIndex: Int, parent: String,
	                          parentParams: Seq[DetailedPropertySchema],
	                          pathsPerNode: Map[Int, Iterable[DetailedApiNodePath]]): Iterator[ValueTree[(String, Seq[DetailedPropertySchema])]] =
	{
		val isLeaf = nextIndex == 0
		// Maps each node path separately
		pathsPerNode.getOrElse(childToParentNodeIds(nextIndex), Empty).iterator.map { local =>
			// Appends parent data
			val path = s"$parent${ local.relative.startingWith("/") }"
			val params = local.params match {
				case Some(localParams) => parentParams ++ localParams.properties
				case None => parentParams
			}
			// Case: No child nodes => Finishes
			if (isLeaf)
				ValueTree(path -> params).withoutChildren
			// Case: Child nodes => Converts them to tree nodes, also
			else
				ValueTree(path -> params)
					.withChildren(pathTreesFrom(childToParentNodeIds, nextIndex - 1, path, params, pathsPerNode))
		}
	}
	
	private def groupAuthByMethod[L <: HasNodeAuthLinkProps, A](links: IterableOnce[L])(extractAuth: L => A) = {
		val (defaults, methodSpecific) = links.divideWith { link =>
			val auth = extractAuth(link)
			link.method match {
				case Some(method) => Right(method -> (auth, link.description))
				case None => Left(auth -> link.description)
			}
		}
		methodSpecific.groupMapToSeqs { _._1 } { _._2 }.withDefaultValue(defaults)
	}
}
