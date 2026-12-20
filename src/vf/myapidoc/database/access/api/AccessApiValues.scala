package vf.myapidoc.database.access.api

import utopia.flow.generic.casting.ValueConversions._
import utopia.vault.database.Connection
import utopia.vault.nosql.targeting.columns.{AccessManyColumns, AccessValues}
import vf.myapidoc.database.storable.api.ApiDbModel
import vf.myapidoc.util.Common._

/**
  * Used for accessing api values from the DB
  * @author Mikko Hilpinen
  * @since 16.10.2026, v0.1
  */
case class AccessApiValues(access: AccessManyColumns) extends AccessValues
{
	// ATTRIBUTES	--------------------
	
	/**
	  * Interface for accessing api database properties
	  */
	val model = ApiDbModel
	
	/**
	  * Access to api ids
	  */
	lazy val ids = apply(model.index) { _.getInt }
	
	/**
	  * (Human readable) name of this API
	  */
	lazy val names = apply(model.name) { v => v.getString }
	
	/**
	  * Time when this api was added to the database
	  */
	lazy val creationTimes = apply(model.created) { v => v.getInstant }
	
	/**
	  * Whether this API is targeted by default when no API is explicitly specified
	  */
	lazy val areDefaults = apply(model.isDefault) { v => v.getBoolean }
	
	
	// COMPUTED	--------------------
	
	/**
	  * A map where keys are standardized API names and values are API IDs
	  * @param connection Implicit DB connection
	  */
	def standardizedNameToId(implicit connection: Connection) = 
		access.toMap(model.name, model.id) { v => standardizeRef(v.getString) } { _.getInt }
}

