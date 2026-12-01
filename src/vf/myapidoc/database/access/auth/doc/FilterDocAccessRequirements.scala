package vf.myapidoc.database.access.auth.doc

import utopia.flow.generic.casting.ValueConversions._
import utopia.vault.nosql.view.TimelineView
import utopia.vault.sql.Condition
import vf.myapidoc.database.storable.auth.DocAccessRequirementDbModel

/**
  * Common trait for access points that may be filtered based on doc access requirement properties
  * @author Mikko Hilpinen
  * @since 01.12.2026, v0.2
  */
trait FilterDocAccessRequirements[+Repr] extends TimelineView[Repr]
{
	// COMPUTED	--------------------
	
	/**
	  * Model that defines doc access requirement database properties
	  */
	def model = DocAccessRequirementDbModel
	
	
	// IMPLEMENTED	--------------------
	
	override def timestampColumn = model.created
	
	
	// OTHER	--------------------
	
	/**
	  * @param requiredScopeId required scope id to target
	  * @return Copy of this access point that only includes doc access requirements with the specified 
	  * required scope id
	  */
	def requiringScope(requiredScopeId: Int) = filter(model.requiredScopeId.column <=> requiredScopeId)
	
	/**
	  * @param requiredScopeIds Targeted required scope ids
	  * @return Copy of this access point that only includes doc access requirements where required scope id 
	  * is within the specified value set
	  */
	def requiringScopes(requiredScopeIds: IterableOnce[Int]) = 
		filter(Condition.indexIn(model.requiredScopeId, requiredScopeIds))
	
	/**
	  * @param restrictedTokenTypeId restricted token type id to target
	  * @return Copy of this access point that only includes doc access requirements with the specified 
	  * restricted token type id
	  */
	def toTokenType(restrictedTokenTypeId: Int) = 
		filter(model.restrictedTokenTypeId.column <=> restrictedTokenTypeId)
	
	/**
	  * @param restrictedTokenTypeIds Targeted restricted token type ids
	  * @return Copy of this access point that only includes doc access requirements where restricted token 
	  * type id is within the specified value set
	  */
	def toTokenTypes(restrictedTokenTypeIds: IterableOnce[Int]) = 
		filter(Condition.indexIn(model.restrictedTokenTypeId, restrictedTokenTypeIds))
}

