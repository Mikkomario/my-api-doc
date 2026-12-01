package vf.myapidoc.database.access.auth.doc

import utopia.vault.nosql.targeting.columns.HasValues
import utopia.vault.nosql.targeting.one.{AccessOneRoot, AccessOneWrapper, TargetingOne}
import vf.myapidoc.model.stored.auth.DocAccessRequirement

object AccessDocAccessRequirement extends AccessOneRoot[AccessDocAccessRequirement[DocAccessRequirement]]
{
	// ATTRIBUTES	--------------------
	
	override val root = AccessDocAccessRequirements.root.head
}

/**
  * Used for accessing individual doc access requirements from the DB at a time
  * @author Mikko Hilpinen
  * @since 01.12.2026, v0.2
  */
case class AccessDocAccessRequirement[A](wrapped: TargetingOne[Option[A]]) 
	extends AccessOneWrapper[Option[A], AccessDocAccessRequirement[A]] 
		with HasValues[AccessDocAccessRequirementValue] 
		with FilterDocAccessRequirements[AccessDocAccessRequirement[A]]
{
	// ATTRIBUTES	--------------------
	
	override lazy val values = AccessDocAccessRequirementValue(wrapped)
	
	
	// IMPLEMENTED	--------------------
	
	override def self = this
	
	override protected def wrap(newTarget: TargetingOne[Option[A]]) = AccessDocAccessRequirement(newTarget)
}

