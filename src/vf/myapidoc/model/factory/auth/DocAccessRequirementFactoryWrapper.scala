package vf.myapidoc.model.factory.auth

import utopia.vault.store.CanCopyData

import java.time.Instant

/**
  * Common trait for classes that implement DocAccessRequirementFactory by wrapping another such 
  * instance
  * @tparam Data Type of the wrapped data
  * @tparam Repr Type of the implementing class
  * @author Mikko Hilpinen
  * @since 01.12.2026, v0.2
  */
trait DocAccessRequirementFactoryWrapper[Data <: DocAccessRequirementFactory[Data], +Repr] 
	extends DocAccessRequirementFactory[Repr] with CanCopyData[Data, Repr]
{
	// IMPLEMENTED	--------------------
	
	override def withCreated(created: Instant) = mapData { _.withCreated(created) }
	
	override def withRequiredScopeId(requiredScopeId: Int) = 
		mapData { _.withRequiredScopeId(requiredScopeId) }
	
	override def withRestrictedTokenTypeId(restrictedTokenTypeId: Int) = 
		mapData { _.withRestrictedTokenTypeId(restrictedTokenTypeId) }
}

