package vf.myapidoc.controller.api

import utopia.access.model.enumeration.Status.{InternalServerError, Unauthorized}
import utopia.flow.collection.CollectionExtensions._
import utopia.flow.collection.immutable.caching.cache.Cache
import utopia.flow.generic.casting.ValueConversions._
import utopia.flow.generic.model.immutable.Model
import utopia.flow.util.EitherExtensions._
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
import vf.myapidoc.controller.api.ApiContext.{scribe, tokenAccessByApiId}
import vf.myapidoc.controller.api.path.ApiTarget
import vf.myapidoc.database.access.auth.doc.AccessDocAccessRequirements
import vf.myapidoc.database.access.auth.token.AccessDocumentedAuthTokenTypes
import vf.myapidoc.util.Common
import vf.myapidoc.util.Common.{cPool, jsonParser, newScribe}

import scala.concurrent.ExecutionContext

object ApiContext
{
	// ATTRIBUTES   --------------------------
	
	private implicit val scribe: Scribe = newScribe("API.Context")
	
	/**
	 * A cache that contains auth token type documentation accessible with each auth scope.
	 * The keys are API IDs.
	 * The values consist of three values:
	 *      1. A map where keys are scope IDs and values are accessible token type (doc) IDs
	 *      1. Token type (doc) IDs accessible without authorization
	 *      1. All token type (doc) IDs
	 *      1. Whether parts of doc access are limited behind authorization
	 */
	private val tokenAccessByApiId = Cache { apiId: Int =>
		cPool
			.tryWith { implicit c =>
				// Looks up access requirements
				val requirements = AccessDocAccessRequirements.whereTokenTypes.forApi(apiId).tokenTypeIdsByScopeIds
				val allTokenTypeIds = AccessDocumentedAuthTokenTypes.active.forApi(apiId).ids.toSet
				
				// Case: No access requirements apply => All scopes have access to all token types
				if (requirements.isEmpty)
					(Map[Int, Set[Int]]().withDefaultValue(allTokenTypeIds), allTokenTypeIds, allTokenTypeIds, false)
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
					
					(accessible, unrestrictedTokenTypeIds, allTokenTypeIds, true)
				}
			}
			// Case: DB access failure => Can't check restrictions
			.getOrMap { error =>
				scribe.in("init.accessRequirements")(error, "Unexpected error while pulling doc access requirements")
				val empty = Set[Int]()
				(Map[Int, Set[Int]]().withDefaultValue(empty), empty, empty, false)
			}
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
	
	/**
	 * Authorizes the client to access API documentation
	 * @param f A function called if the request is properly authorized. Receives three parameters:
	 *          1. Targeted API ID
	 *          1. IDs of the documented token types the client may have access to
	 *          1. An open DB connection
	 *          1. Whether access to documentation may be restricted
	 *
	 *          Returns the result to send to the client
	 * @param api Implicit targeted API
	 * @return Result of 'f', or a failure result if the targeted API couldn't be resolved,
	 *         or if authorization was lacking.
	 */
	def authorizedForDocAccess(f: (Int, Set[Int], Connection, Boolean) => RequestResult)
	                          (implicit api: ApiTarget) =
		authorizedForDocAccessUsing { implicit c => api.resolve(validate = true).mapRight { _ -> () } } {
			(apiId, _, tokenTypeIds, connection, restricted) => f(apiId, tokenTypeIds, connection, restricted) }
	/**
	 * Authorizes the client to access API documentation
	 * @param resolveApiId A function for resolving the targeted API ID.
	 *                     Also yields an additional result that is forwarded to 'f'.
	 * @param f A function called if the request is properly authorized. Receives four parameters:
	 *          1. Targeted API ID
	 *          1. Additional result of 'resolveApiId'
	 *          1. IDs of the documented token types the client may have access to
	 *          1. An open DB connection
	 *
	 *          Returns the result to send to the client
	 *
	 * @tparam A Type of the additional result returned by 'resolveApiId'
	 * @return Result of 'f', or a failure result if the targeted API couldn't be resolved,
	 *         or if authorization was lacking.
	 */
	def authorizedForDocAccessUsing[A](resolveApiId: Connection => Either[RequestResult, (Int, A)])
	                                  (f: (Int, A, Set[Int], Connection, Boolean) => RequestResult) =
	{
		// Case: Authorization specified => Validates it
		if (request.headers.containsBearerAuthorization)
			authorized { (token, connection) =>
				// Case: Authorized => Checks which token types may be included in the documentation
				implicit val c: Connection = connection
				resolveApiId(connection).leftOrMap { case (apiId, result1) =>
					val (accessibleTokenTypeIdsByScopeId, alwaysAccessibleTokenTypeIds, allTokenTypeIds, restrictsAccess) =
						tokenAccessByApiId(apiId)
					val (accessibleTokenTypeIds, accessIsRestricted) = {
						if (restrictsAccess) {
							val accessibleTokenTypeIds = directlyAccessibleScopeIds(token).stream {
								_.flatMap(accessibleTokenTypeIdsByScopeId.get).reduceOption { _ ++ _ }
									.getOrElse(alwaysAccessibleTokenTypeIds)
							}
							accessibleTokenTypeIds -> (accessibleTokenTypeIds != allTokenTypeIds)
						}
						else
							alwaysAccessibleTokenTypeIds -> false
					}
					// Case: No access to any token types => 401
					if (accessibleTokenTypeIds.isEmpty)
						RequestResult(
							ResponseContent(
								Model.from("scopeOptions" -> accessibleTokenTypeIdsByScopeId.iterator
									.filter { _._2.nonEmpty }.map { case (scopeId, _) => ScopeTarget.id(scopeId).key }
									.toVector.sorted),
								description = "You're unauthorized to view API documentation"),
							Unauthorized)
					// Case: Access granted => Runs 'f'
					else
						f(apiId, result1, accessibleTokenTypeIds, connection, accessIsRestricted)
				}
			}
		// Case: No authorization specified => Checks which token types may be viewed without authorization
		else
			cPool
				.tryWith { implicit c =>
					resolveApiId(c).leftOrMap { case (apiId, result1) =>
						val (_, alwaysAccessibleTokenTypeIds, _, restrictsAccess) = tokenAccessByApiId(apiId)
						
						// Case: No publicly accessible token types => 401
						if (restrictsAccess && alwaysAccessibleTokenTypeIds.isEmpty)
							RequestResult(Unauthorized, "Please specify a bearer token Authorization header")
						// Case: Access granted => Runs 'f'
						else
							f(apiId, result1, alwaysAccessibleTokenTypeIds, c, restrictsAccess)
					}
				}
				// Case: Unexpected error => Logs and returns 500
				.getOrMap { error =>
					scribe.in("authorized.forDocAccess.default")(error, "Unexpected error while fulfilling a request",
						Model.from("path" -> request.pathString, "method" -> request.method.identifier))
					RequestResult(InternalServerError,
						"The API encountered an unexpected error and couldn't fulfill this request.\nSee API logs for further details.")
				}
	}
}
