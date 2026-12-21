package vf.myapidoc.database.store

import utopia.flow.collection.CollectionExtensions._
import utopia.flow.collection.immutable.{Empty, Pair}
import utopia.flow.operator.Identity
import utopia.flow.util.StringExtensions._
import utopia.vault.database.{Connection, Store}
import vf.myapidoc.database.access.api.node.auth.scope.AccessAdditionalNodeAuthScopeRequirements
import vf.myapidoc.database.access.auth.scope.AccessDocumentedScopes
import vf.myapidoc.database.access.auth.token.AccessDocumentedAuthTokenTypes
import vf.myapidoc.database.storable.auth.{DocumentedAuthTokenTypeDbModel, DocumentedScopeDbModel}
import vf.myapidoc.database.value.DocUpdateId
import vf.myapidoc.model.combined.api.DetailedNodeAuthScopeLink
import vf.myapidoc.model.enumeration.TokenUseType
import vf.myapidoc.model.enumeration.TokenUseType.{Basic, Bearer}
import vf.myapidoc.model.partial.auth.{DocumentedAuthTokenTypeData, DocumentedScopeData}
import vf.myapidoc.model.stored.api.NodeAuthScopeLink
import vf.myapidoc.model.stored.auth.DocumentedAuthTokenType
import vf.myapidoc.util.Common._

/**
 * Provides functions for interacting with authorization data
 * @author Mikko Hilpinen
 * @since 22.10.2026, v0.1
 */
object AuthDocDb
{
	// ATTRIBUTES   ------------------------
	
	/**
	 * Used for storing token types to the DB.
	 * Receives 4 input parameters:
	 *      1. Generic: API ID
	 *      1. Entry 1: Token type name as given in the input
	 *      1. Entry 2: Standardized token type name
	 *      1. Entry 3: Token use-type
	 */
	private val _storeTokenTypes: Store.GenericStoreFactory[(Pair[String], TokenUseType), DocumentedAuthTokenTypeData, DocumentedAuthTokenType, DocUpdateId] =
		Store(DocumentedAuthTokenTypeDbModel)
			.generic { (data: (Pair[String], TokenUseType), update: DocUpdateId) =>
				DocumentedAuthTokenTypeData(originalUpdateId = update.value, apiId = update.apiId, name = data._1.first,
					nameNoSpaces = data._1.second, useType = data._2)
			}
			// May deprecate previous values on use-case and name changes
			.replacing { case ((nameVersions, useCase), existing) =>
				existing.name != nameVersions.first || existing.useType != useCase
			} {
				(replacements, connection) =>
					implicit val c: Connection = connection
					val firstReplacing = replacements.head._1
					implicit val updateId: DocUpdateId =
						DocUpdateId(firstReplacing.apiId, firstReplacing.originalUpdateId)
					AccessDocumentedAuthTokenTypes(replacements.view.map { _._2.id }).deprecate()
			}
	/**
	 * Used for storing auth scopes to the DB.
	 * Receives 2 input parameters:
	 *      1. Generic: API ID
	 *      1. Item: Scope name
	 */
	private val _storeScopes = Store(DocumentedScopeDbModel).generic { (name: String, update: DocUpdateId) =>
		DocumentedScopeData(update.value, update.apiId, name)
	}
	
	
	// OTHER    ----------------------------
	
	/**
	 * Pulls missing details for API node auth scope links
	 * @param links Links to complete
	 * @param connection Implicit DB connection
	 * @return The specified links, including additional scope requirements and the referenced scopes
	 */
	def completeNodeScopeLinks(links: Iterable[NodeAuthScopeLink])(implicit connection: Connection) = {
		if (links.isEmpty)
			Empty
		else {
			// Pulls additional scope requirements
			val additionalLinks = AccessAdditionalNodeAuthScopeRequirements.extendingLinks(links.view.map { _.id })
				.pullAndGroupBy { _.scopeLinkId }
			// Pulls the referenced scopes
			val scopeById = AccessDocumentedScopes
				.apply(links.iterator.map { _.scopeId } ++ additionalLinks.valuesIterator.flatten.map { _.scopeId })
				.toMapBy { _.id }
			
			// Attaches the collected information to the specified links
			links.map { link =>
				DetailedNodeAuthScopeLink(link.id, link.data,
					scopes = (Iterator.single(link.scopeId) ++ additionalLinks(link.id).iterator.map { _.scopeId })
						.flatMap(scopeById.get).toOptimizedSeq)
			}
		}
	}
	
	/**
	 * Stores token types to the DB
	 * @param tokenTypes Token type names to store
	 * @param exclusive Whether this list contains **all** token types supported by the current API version.
	 *                  If true, all token types not present on this set will be deprecated.
	 *                  Default = false.
	 * @param connection Implicit DB connection
	 * @param update Update that introduces these changes
	 * @return A map (view) where keys are token type names (auto-standardized)
	 *         and values are matching token type entries.
	 */
	def storeApiTokenTypes(tokenTypes: IterableOnce[String], exclusive: Boolean = false)
	                      (implicit connection: Connection, update: DocUpdateId) =
	{
		// Parses the use-cases from the input
		val items = tokenTypes.iterator
			.map { tokenTypeName =>
				val useCase = if (tokenTypeName.startsWithIgnoreCase("Basic")) Basic else Bearer
				Pair(tokenTypeName, standardizeRef(tokenTypeName)) -> (useCase: TokenUseType)
			}
			.toSet
		
		// Looks up existing token entries
		val existingTypes = AccessDocumentedAuthTokenTypes.active
			.forApi(update.apiId).withNameMatchingAnyOf(items.map { _._1.second })
			.pull
		
		// Stores the token types to the DB
		val storedTypes = _storeTokenTypes(update).keyMap(items, existingTypes) { _._1.second } { _.nameNoSpaces }
		
		// Optionally deprecates all existing token types that were not included
		if (exclusive) {
			val currentTokenTypeIds = storedTypes.valuesIterator.map { _.id }.toSet
			AccessDocumentedAuthTokenTypes(existingTypes.iterator.map { _.id }.toSet -- currentTokenTypeIds).deprecate()
		}
		
		// Yields a map that automatically standardizes the input
		storedTypes.mapInputView(standardizeRef)
	}
	
	/**
	 * Stores API scopes to the DB
	 * @param scopes Referenced scope names
	 * @param exclusive Whether this list contains **all** scopes supported by the current API version.
	 *                  If true, all scopes not present on this set will be deprecated.
	 *                  Default = false.
	 * @param connection Implicit DB connection
	 * @param update Update that introduces these changes
	 * @return A map (view) where keys are scope names (auto-standardized) and values are the matching scope entries.
	 */
	def storeApiScopes(scopes: IterableOnce[String], exclusive: Boolean = false)
	                  (implicit connection: Connection, update: DocUpdateId) =
	{
		// Standardizes the input
		val standardized = scopes.iterator.map(standardizeScope).toSet
		
		// Stores the scope entries
		val existingScopes = AccessDocumentedScopes.active.forApi(update.apiId).withNames(standardized).pull
		val stored = _storeScopes(update).keyMap(standardized, existingScopes)(Identity) { _.name }
		
		// Optionally deprecates all existing scopes that were not included
		if (exclusive) {
			val currentScopeIds = stored.valuesIterator.map { _.id }.toSet
			AccessDocumentedScopes(existingScopes.iterator.map { _.id }.toSet -- currentScopeIds).deprecate()
		}
		
		// Yields a map that automatically standardizes the input
		stored.mapInputView(standardizeScope)
	}
	
	private def standardizeScope(scope: String) = scope.filterNot { _ == '`' }.trim.toLowerCase
}
