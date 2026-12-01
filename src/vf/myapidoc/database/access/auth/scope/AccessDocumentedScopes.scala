package vf.myapidoc.database.access.auth.scope

import utopia.vault.nosql.targeting.columns.{AccessManyColumns, HasValues}
import utopia.vault.nosql.targeting.many._
import utopia.vault.nosql.targeting.many.{AccessManyDeprecatingRoot, AccessRowsWrapper, AccessWrapper, DeprecatingWrapRowAccess, TargetingMany, TargetingManyLike, TargetingManyRows, TargetingTimeline, WrapOneToManyAccess}
import utopia.vault.nosql.targeting.one.TargetingOne
import vf.myapidoc.database.reader.auth.DocumentedScopeDbReader
import vf.myapidoc.database.storable.auth.DocumentedScopeDbModel
import vf.myapidoc.model.stored.auth.DocumentedScope

object AccessDocumentedScopes
	extends DeprecatingWrapRowAccess[AccessDocumentedScopeRows](DocumentedScopeDbModel)
		with WrapOneToManyAccess[AccessCombinedDocumentedScopes] with AccessManyDeprecatingRoot[AccessDocumentedScopeRows[DocumentedScope]]
{
	// ATTRIBUTES	--------------------
	
	override val all = apply(DocumentedScopeDbReader).all
	
	
	// IMPLEMENTED	--------------------
	
	override def apply[A](access: TargetingMany[A]) = AccessCombinedDocumentedScopes(access)
	
	override protected def wrap[A](access: TargetingManyRows[A]) = AccessDocumentedScopeRows(access)
}

/**
  * Used for accessing multiple scopes from the DB at a time
  * @author Mikko Hilpinen
  * @since 15.10.2026, v0.1
  */
abstract class AccessDocumentedScopes[A, +Repr <: TargetingManyLike[_, Repr, _]](wrapped: AccessManyColumns)
	extends TargetingManyLike[A, Repr, AccessDocumentedScope[A]] with HasValues[AccessDocumentedScopeValues] with FilterDocumentedScopes[Repr]
{
	// ATTRIBUTES	--------------------
	
	override lazy val values = AccessDocumentedScopeValues(wrapped)
}

/**
  * Provides access to row-specific scope -like items
  * @param wrapped The wrapped access point
  * @author Mikko Hilpinen
  * @since 15.10.2026, v0.1
  */
case class AccessDocumentedScopeRows[A](wrapped: TargetingManyRows[A])
	extends AccessDocumentedScopes[A, AccessDocumentedScopeRows[A]](wrapped)
		with AccessRowsWrapper[A, AccessDocumentedScopeRows[A], AccessDocumentedScope[A]]
{
	// IMPLEMENTED	--------------------
	
	override def self = this
	
	override protected def wrap(newTarget: TargetingManyRows[A]) = AccessDocumentedScopeRows(newTarget)
	
	override protected def wrapUniqueTarget(target: TargetingOne[Option[A]]) = AccessDocumentedScope(target)
}

/**
  * Used for accessing scope items that have been combined with one-to-many combinations
  * @param wrapped The wrapped access point
  * @author Mikko Hilpinen
  * @since 15.10.2026, v0.1
  */
case class AccessCombinedDocumentedScopes[A](wrapped: TargetingMany[A])
	extends AccessDocumentedScopes[A, AccessCombinedDocumentedScopes[A]](wrapped)
		with AccessWrapper[A, AccessCombinedDocumentedScopes[A], AccessDocumentedScope[A]]
{
	// IMPLEMENTED	--------------------
	
	override def self = this
	
	override protected def wrap(newTarget: TargetingMany[A]) = AccessCombinedDocumentedScopes(newTarget)
	
	override protected def wrapUniqueTarget(target: TargetingOne[Option[A]]) = AccessDocumentedScope(target)
}

