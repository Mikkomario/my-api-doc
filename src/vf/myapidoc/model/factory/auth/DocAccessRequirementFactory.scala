package vf.myapidoc.model.factory.auth

import java.time.Instant

/**
  * Common trait for doc access requirement-related factories that allow construction with 
  * individual properties
  * @tparam A Type of constructed instances
  * @author Mikko Hilpinen
  * @since 01.12.2026, v0.2
  */
trait DocAccessRequirementFactory[+A]
{
	// ABSTRACT	--------------------
	
	/**
	  * @param created New created to assign
	  * @return Copy of this item with the specified created
	  */
	def withCreated(created: Instant): A
	
	/**
	  * @param requiredScopeId New required scope id to assign
	  * @return Copy of this item with the specified required scope id
	  */
	def withRequiredScopeId(requiredScopeId: Int): A
	
	/**
	  * @param restrictedTokenTypeId New restricted token type id to assign
	  * @return Copy of this item with the specified restricted token type id
	  */
	def withRestrictedTokenTypeId(restrictedTokenTypeId: Int): A
}

