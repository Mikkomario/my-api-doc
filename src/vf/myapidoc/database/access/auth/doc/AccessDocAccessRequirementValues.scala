package vf.myapidoc.database.access.auth.doc

import utopia.flow.generic.casting.ValueConversions._
import utopia.vault.database.Connection
import utopia.vault.nosql.targeting.columns.{AccessManyColumns, AccessValues}
import vf.myapidoc.database.storable.auth.DocAccessRequirementDbModel

/**
  * Used for accessing doc access requirement values from the DB
  * @author Mikko Hilpinen
  * @since 01.12.2026, v0.2
  */
case class AccessDocAccessRequirementValues(access: AccessManyColumns) extends AccessValues
{
	// ATTRIBUTES	--------------------
	
	/**
	  * Interface for accessing doc access requirement database properties
	  */
	val model = DocAccessRequirementDbModel
	
	/**
	  * Access to doc access requirement ids
	  */
	lazy val ids = apply(model.index) { _.getInt }
	/**
	  * ID of the (documented) token type linked with restricted documentation
	  */
	lazy val restrictedTokenTypeIds = apply(model.restrictedTokenTypeId) { v => v.getInt }
	/**
	  * ID of the authorization scope required to access the linked part of the documentation.
	  */
	lazy val requiredScopeIds = apply(model.requiredScopeId) { v => v.getInt }
	/**
	  * Time when this doc access requirement was added to the database
	  */
	lazy val creationTimes = apply(model.created) { v => v.getInstant }
	
	
	// COMPUTED -----------------------
	
	/**
	 * @param connection Implicit DB connection
	 * @return A map where keys are required scope IDs and values are restricted (documented) token type IDs
	 */
	def tokenTypeIdsByScopeIds(implicit connection: Connection) =
		access.toMultiMap(model.requiredScopeId, model.restrictedTokenTypeId, includeDefault = true) {
			_.getInt } { _.map { _.getInt } }
}

