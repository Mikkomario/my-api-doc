package vf.myapidoc.controller.api

import utopia.access.model.enumeration.Status.{InternalServerError, Unauthorized}
import utopia.flow.collection.CollectionExtensions._
import utopia.flow.collection.immutable.Empty
import utopia.flow.generic.model.immutable.Model
import utopia.flow.generic.casting.ValueConversions._
import utopia.flow.util.result.TryExtensions._
import utopia.nexus.controller.api.context.PostContext
import utopia.nexus.model.request.Request.StreamedRequest
import utopia.nexus.model.request.StreamOrReader
import utopia.nexus.model.response.{RequestResult, ResponseContent}
import utopia.scribe.core.controller.logging.Scribe
import utopia.vault.database.Connection
import utopia.vigil.controller.api.context.AuthContext
import utopia.vigil.database.access.scope.AccessScopes
import utopia.vigil.model.cached.scope.ScopeTarget
import vf.myapidoc.controller.api.ApiContext.{accessibleTokenTypeIdsByScopeId, alwaysAccessibleTokenTypeIds, restrictsDocAccess, scribe}
import vf.myapidoc.database.access.auth.doc.AccessDocAccessRequirements
import vf.myapidoc.database.access.auth.token.AccessDocumentedAuthTokenTypes
import vf.myapidoc.util.Common
import vf.myapidoc.util.Common.{cPool, jsonParser, newScribe}

import scala.concurrent.ExecutionContext

object ApiContext
{
	// ATTRIBUTES   --------------------------
	
	private implicit val scribe: Scribe = newScribe("API.Context")
	
	// TODO: Make these API-specific
	// Determines which token types are accessible using which scopes
	private val (accessibleTokenTypeIdsByScopeId, alwaysAccessibleTokenTypeIds, restrictsDocAccess) = cPool
		.tryWith { implicit c =>
			// Looks up access requirements
			val requirements = AccessDocAccessRequirements.root.tokenTypeIdsByScopeIds
			val allTokenTypeIds = AccessDocumentedAuthTokenTypes.active.ids.toSet
			
			// Case: No access requirements apply => All scopes have access to all token types
			if (requirements.isEmpty)
				(Map[Int, Set[Int]]().withDefaultValue(allTokenTypeIds), allTokenTypeIds, false)
			// Case: Access requirements apply => Determines which scopes have access to which token types
			else {
				val restrictedTokenTypeIds = requirements.valuesIterator.flatten.toSet
				val unrestrictedTokenTypeIds = allTokenTypeIds -- restrictedTokenTypeIds
				
				// Determines direct token type access
				val directAccess = requirements.view
					.mapValues { _.iterator.filter(allTokenTypeIds.contains).toSet }
					.toMap
				
				// Creates a complete map that covers all scopes
				val accessible = AccessScopes.root.ids
					.stream { scopeIdsIter =>
						scopeIdsIter
							.map { scopeId =>
								// Includes:
								//      1. Directly accessible token types
								//      2. Accessible token types via granted scopes
								//      3. Unrestricted token types
								val directlyAccessible = directAccess.get(scopeId) match {
									case Some(restricted) => unrestrictedTokenTypeIds ++ restricted
									case None => unrestrictedTokenTypeIds
								}
								val accessible = ScopeTarget.id(scopeId).grantedScopeIdsIterator
									.foldLeftIterator(directlyAccessible) {
										(access, scopeId) =>
											directAccess.get(scopeId) match {
												case Some(more) => access ++ more
												case None => access
											}
									}
									.takeTo { access => allTokenTypeIds.exists(access.contains) }.last
								scopeId -> accessible
							}
							.toMap
					}
					.withDefaultValue(unrestrictedTokenTypeIds)
				
				(accessible, unrestrictedTokenTypeIds, true)
			}
		}
		// Case: DB access failure => Can't check restrictions
		.getOrMap { error =>
			scribe.in("init.accessRequirements")(error, "Unexpected error while pulling doc access requirements")
			(Map[Int, Set[Int]]().withDefaultValue(Set[Int]()), Set[Int](), false)
		}
}

/**
 * Contains information passed for API nodes for executing API requests
 * @param request The wrapped API request
 * @author Mikko Hilpinen
 * @since 01.12.2026, v0.2
 */
class ApiContext(request: StreamedRequest)
	extends PostContext(request)(scribe, jsonParser) with AuthContext[StreamOrReader]
{
	// IMPLEMENTED  --------------------------
	
	override implicit def exc: ExecutionContext = Common.exc
	
	
	// OTHER    ------------------------------
	
	// TODO: Accept API ID
	def authorizeForDocAccess(f: (Set[Int], Connection) => RequestResult) = {
		if (restrictsDocAccess && request.headers.containsBearerAuthorization)
			authorized { (token, connection) =>
				implicit val c: Connection = connection
				val accessibleTokenTypeIds = directlyAccessibleScopeIds(token).stream {
					_.flatMap(accessibleTokenTypeIdsByScopeId.get).reduceOption { _ ++ _ }
						.getOrElse(alwaysAccessibleTokenTypeIds)
				}
				if (accessibleTokenTypeIds.isEmpty)
					RequestResult(
						ResponseContent(
							Model.from("scopeOptions" -> accessibleTokenTypeIdsByScopeId.iterator
								.filter { _._2.nonEmpty }.map { case (scopeId, _) => ScopeTarget.id(scopeId).key }
								.toVector.sorted),
							description = "You're unauthorized to view API documentation"),
						Unauthorized)
				else
					f(accessibleTokenTypeIds, connection)
			}
		// TODO: Handle cases where no token type Ids are accessible by default
		else
			cPool.tryWith { connection => f(alwaysAccessibleTokenTypeIds, connection) }.getOrMap { error =>
				scribe.in("authorized.forDocAccess.default")(error, "Unexpected error while fulfilling a request",
					Model.from("path" -> request.pathString, "method" -> request.method.identifier))
				RequestResult(InternalServerError,
					"The API encountered an unexpected error and couldn't fulfill this request.\nSee API logs for further details.")
			}
	}
}
