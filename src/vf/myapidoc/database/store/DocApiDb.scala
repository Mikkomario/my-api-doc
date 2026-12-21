package vf.myapidoc.database.store

import utopia.flow.operator.Identity
import utopia.vault.database.{Connection, Store}
import vf.myapidoc.database.access.auth.doc.AccessDocAccessRequirements
import vf.myapidoc.database.storable.auth.DocAccessRequirementDbModel
import vf.myapidoc.model.partial.auth.DocAccessRequirementData

/**
 * Provides functions for interacting with the documentation API
 * @author Mikko Hilpinen
 * @since 21.12.2026, v0.2
 */
object DocApiDb
{
	// ATTRIBUTES   ------------------------
	
	private val _storeAccessRestrictions = Store(DocAccessRequirementDbModel) { requirement: (Int, Int) =>
		DocAccessRequirementData(restrictedTokenTypeId = requirement._1, requiredScopeId = requirement._2)
	}
	
	
	// OTHER    ----------------------------
	
	/**
	 * Stores access restrictions. Avoids inserting duplicates.
	 * @param restrictions Restrictions to store. Each entry contains 2 values:
	 *                     1. ID of the restricted documented auth token type
	 *                     1. ID of the scope that should be given access to that token type
	 *                        (scopes not listed will be excluded)
	 * @param connection Implicit DB connection
	 * @return A map of stored entries where keys are the specified ID pairs and values are the matching DB records
	 */
	def storeAccessRestrictions(restrictions: Iterable[(Int, Int)])(implicit connection: Connection) =
		_storeAccessRestrictions.keyMap(restrictions,
			AccessDocAccessRequirements.toTokenTypes(restrictions.iterator.map { _._1 }).pull)(Identity) {
			e => e.restrictedTokenTypeId -> e.requiredScopeId }
}
