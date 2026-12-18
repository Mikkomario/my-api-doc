package vf.myapidoc.controller.api.node

import utopia.access.model.enumeration.Method
import utopia.access.model.enumeration.Method.Get
import utopia.access.model.enumeration.Status.{NotFound, Unauthorized}
import utopia.flow.collection.CollectionExtensions._
import utopia.flow.collection.immutable.{Empty, Single}
import utopia.flow.generic.casting.ValueConversions._
import utopia.flow.generic.model.immutable.Model
import utopia.flow.util.EitherExtensions._
import utopia.flow.util.NotEmpty
import utopia.nexus.controller.api.node.LeafNode
import utopia.nexus.model.response.{RequestResult, ResponseContent}
import utopia.vault.database.Connection
import vf.myapidoc.controller.api.ApiContext
import vf.myapidoc.controller.api.path.ApiNodeTarget
import vf.myapidoc.database.access.api.node.auth.AccessNodeAuthTypeLinks
import vf.myapidoc.database.access.api.node.impl.AccessApiNodeMethodImplementation
import vf.myapidoc.database.access.auth.token.AccessDocumentedAuthTokenTypes

/**
 * An API node for targeting a specific API node method implementation
 * @param method Targeted method
 * @param node Targeted API node
 * @author Mikko Hilpinen
 * @since 17.12.2026, v0.2
 */
class MethodImplementationNode(method: Method)(implicit node: ApiNodeTarget) extends LeafNode[ApiContext]
{
	import node.api
	
	// IMPLEMENTED  -----------------------
	
	override def name: String = method.name
	override def allowedMethods: Iterable[Method] = Single(Get)
	
	override def apply(method: Method, remainingPath: Seq[String])(implicit context: ApiContext): RequestResult =
		context.authorizedForDocAccess { (apiId, accessibleTokenTypeIds, connection, restricted) =>
			implicit val c: Connection = connection
			node.resolve().leftOrMap { node =>
				AccessApiNodeMethodImplementation.active.ofNode(node.id).ofMethod(method).pull match {
					case Some(impl) =>
						// Looks up the authorization requirement that applies to this implementation
						val parents = node.bottomToTopIterator.caching
						val authTypes = NotEmpty(AccessNodeAuthTypeLinks.detailed.active
							.ofNode(node.id).applyingToMethod(method).pull) match
						{
							case Some(directLinks) =>
								directLinks.bestMatch { _.method.contains(method) }.map { _.token }
							case None =>
								parents.iterator
									.map { parent =>
										AccessDocumentedAuthTokenTypes.all
											.whereActiveNodeLinks.ofNode(parent.id).whereActiveNodeLinks.default.pull
									}
									.find { _.nonEmpty }.getOrElse(Empty)
						}
						
						// Case: Accessible => Compiles and returns other information concerning this implementation
						// TODO: Implement
						if (!restricted || authTypes.isEmpty ||
							authTypes.exists { token => accessibleTokenTypeIds.contains(token.id) })
							???
						// Case: The documentation is not accessible using the current authorization => 401
						else
							RequestResult(
								ResponseContent(Model.from("requiredAuthTypes" -> authTypes),
									"You don't have sufficient authorization to access this documentation"),
								Unauthorized)
						
					case None => NotFound -> s"${ node.name } doesn't provide documentation for $method"
				}
			}
		}
}