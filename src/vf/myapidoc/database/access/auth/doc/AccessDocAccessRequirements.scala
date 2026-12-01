package vf.myapidoc.database.access.auth.doc

import utopia.vault.nosql.targeting.columns.{AccessManyColumns, HasValues}
import utopia.vault.nosql.targeting.many.{AccessManyRoot, AccessRowsWrapper, AccessWrapper, TargetingMany, TargetingManyLike, TargetingManyRows, TargetingTimeline, WrapOneToManyAccess, WrapRowAccess}
import utopia.vault.nosql.targeting.one.TargetingOne
import vf.myapidoc.database.MyApiDocTables
import vf.myapidoc.database.access.auth.token.FilterByDocumentedAuthTokenType
import vf.myapidoc.database.reader.auth.DocAccessRequirementDbReader
import vf.myapidoc.model.stored.auth.DocAccessRequirement

object AccessDocAccessRequirements 
	extends WrapRowAccess[AccessDocAccessRequirementRows] 
		with WrapOneToManyAccess[AccessCombinedDocAccessRequirements] 
		with AccessManyRoot[AccessDocAccessRequirementRows[DocAccessRequirement]]
{
	// ATTRIBUTES	--------------------
	
	override val root = apply(DocAccessRequirementDbReader)
	
	
	// IMPLEMENTED	--------------------
	
	override def apply[A](access: TargetingManyRows[A]) = AccessDocAccessRequirementRows(access)
	
	override def apply[A](access: TargetingMany[A]) = AccessCombinedDocAccessRequirements(access)
}

/**
  * Used for accessing multiple doc access requirements from the DB at a time
  * @author Mikko Hilpinen
  * @since 01.12.2026, v0.2
  */
abstract class AccessDocAccessRequirements[A, +Repr <: TargetingManyLike[_, Repr, _]](wrapped: AccessManyColumns)
	extends TargetingTimeline[A, Repr, AccessDocAccessRequirement[A]] 
		with HasValues[AccessDocAccessRequirementValues] with FilterDocAccessRequirements[Repr]
{
	// ATTRIBUTES	--------------------
	
	override lazy val values = AccessDocAccessRequirementValues(wrapped)
	
	lazy val joinTokenTypes = join(MyApiDocTables.documentedAuthTokenType)
	lazy val whereTokenTypes = FilterByDocumentedAuthTokenType(joinTokenTypes)
}

/**
  * Provides access to row-specific doc access requirement -like items
  * @param wrapped The wrapped access point
  * @author Mikko Hilpinen
  * @since 01.12.2026, v0.2
  */
case class AccessDocAccessRequirementRows[A](wrapped: TargetingManyRows[A]) 
	extends AccessDocAccessRequirements[A, AccessDocAccessRequirementRows[A]](wrapped) 
		with AccessRowsWrapper[A, AccessDocAccessRequirementRows[A], AccessDocAccessRequirement[A]]
{
	// IMPLEMENTED	--------------------
	
	override def self = this
	
	override protected def wrap(newTarget: TargetingManyRows[A]) = AccessDocAccessRequirementRows(newTarget)
	override protected def wrapUniqueTarget(target: TargetingOne[Option[A]]) = 
		AccessDocAccessRequirement(target)
}

/**
  * Used for accessing doc access requirement items that have been combined with one-to-many 
  * combinations
  * @param wrapped The wrapped access point
  * @author Mikko Hilpinen
  * @since 01.12.2026, v0.2
  */
case class AccessCombinedDocAccessRequirements[A](wrapped: TargetingMany[A]) 
	extends AccessDocAccessRequirements[A, AccessCombinedDocAccessRequirements[A]](wrapped) 
		with AccessWrapper[A, AccessCombinedDocAccessRequirements[A], AccessDocAccessRequirement[A]]
{
	// IMPLEMENTED	--------------------
	
	override def self = this
	
	override protected def wrap(newTarget: TargetingMany[A]) = AccessCombinedDocAccessRequirements(newTarget)
	override protected def wrapUniqueTarget(target: TargetingOne[Option[A]]) = 
		AccessDocAccessRequirement(target)
}

