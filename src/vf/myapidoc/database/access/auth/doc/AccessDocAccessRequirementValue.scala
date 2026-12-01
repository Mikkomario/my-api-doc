package vf.myapidoc.database.access.auth.doc

import utopia.flow.generic.casting.ValueConversions._
import utopia.vault.nosql.targeting.columns.AccessColumns.AccessColumn
import utopia.vault.nosql.targeting.columns.AccessValue
import vf.myapidoc.database.storable.auth.DocAccessRequirementDbModel

/**
  * Used for accessing individual doc access requirement values from the DB
  * @author Mikko Hilpinen
  * @since 01.12.2026, v0.2
  */
case class AccessDocAccessRequirementValue(access: AccessColumn) extends AccessValue
{
	// ATTRIBUTES	--------------------
	
	/**
	  * Interface for accessing doc access requirement database properties
	  */
	val model = DocAccessRequirementDbModel
	
	/**
	  * Access to doc access requirement id
	  */
	lazy val id = apply(model.index).optional { _.int }
	
	/**
	  * ID of the (documented) token type linked with restricted documentation
	  */
	lazy val restrictedTokenTypeId = apply(model.restrictedTokenTypeId).optional { v => v.int }
	
	/**
	  * ID of the authorization scope required to access the linked part of the documentation.
	  */
	lazy val requiredScopeId = apply(model.requiredScopeId).optional { v => v.int }
	
	/**
	  * Time when this doc access requirement was added to the database
	  */
	lazy val created = apply(model.created).optional { v => v.instant }
}

