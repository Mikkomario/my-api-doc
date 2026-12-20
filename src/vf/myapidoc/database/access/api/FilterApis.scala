package vf.myapidoc.database.access.api

import utopia.flow.generic.casting.ValueConversions._
import utopia.vault.nosql.view.TimelineView
import vf.myapidoc.database.storable.api.ApiDbModel

/**
  * Common trait for access points that may be filtered based on api properties
  * @author Mikko Hilpinen
  * @since 16.10.2026, v0.1
  */
trait FilterApis[+Repr] extends TimelineView[Repr]
{
	// COMPUTED	--------------------
	
	/**
	  * Model that defines api database properties
	  */
	def model = ApiDbModel
	
	/**
	 * @return A copy of this access only targeting the default API
	 */
	def default = withIsDefault(isDefault = true)
	
	
	// IMPLEMENTED	--------------------
	
	override def timestampColumn = model.created
	
	
	// OTHER	--------------------
	
	/**
	  * @param areDefaults Targeted are defaults
	  * @return Copy of this access point that only includes apis where is default is within the specified 
	  * value set
	  */
	def withAreDefaults(areDefaults: Iterable[Boolean]) = filter(model.isDefault.column.in(areDefaults))
	/**
	  * @param isDefault is default to target
	  * @return Copy of this access point that only includes apis with the specified is default
	  */
	def withIsDefault(isDefault: Boolean) = filter(model.isDefault.column <=> isDefault)
	
	/**
	  * @param name name to target
	  * @return Copy of this access point that only includes apis with the specified name
	  */
	def withName(name: String) = filter(model.name.column <=> name)
	/**
	  * @param string A string
	  * @return Access to APIs that have the specified string within their name
	  */
	def withNameContaining(string: String) = filter(model.name.column.contains(string))
	/**
	  * @param names Targeted names
	  * @return Copy of this access point that only includes apis where name is within the specified value set
	  */
	def withNames(names: Iterable[String]) = filter(model.name.column.in(names))
}

