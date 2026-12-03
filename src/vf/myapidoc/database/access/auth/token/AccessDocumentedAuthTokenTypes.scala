package vf.myapidoc.database.access.auth.token

import utopia.vault.nosql.targeting.columns.{AccessManyColumns, HasValues}
import utopia.vault.nosql.targeting.many._
import utopia.vault.nosql.targeting.many.{AccessManyDeprecatingRoot, AccessRowsWrapper, AccessWrapper, DeprecatingWrapRowAccess, TargetingMany, TargetingManyLike, TargetingManyRows, TargetingTimeline, WrapOneToManyAccess}
import utopia.vault.nosql.targeting.one.TargetingOne
import vf.myapidoc.database.access.api.node.auth.FilterByNodeAuthTypeLink
import vf.myapidoc.database.reader.auth.DocumentedAuthTokenTypeDbReader
import vf.myapidoc.database.storable.api.NodeAuthTypeLinkDbModel
import vf.myapidoc.database.storable.auth.DocumentedAuthTokenTypeDbModel
import vf.myapidoc.model.stored.auth.DocumentedAuthTokenType

object AccessDocumentedAuthTokenTypes
	extends DeprecatingWrapRowAccess[AccessDocumentedAuthTokenTypeRows](DocumentedAuthTokenTypeDbModel)
		with WrapOneToManyAccess[AccessCombinedDocumentedAuthTokenTypes]
		with AccessManyDeprecatingRoot[AccessDocumentedAuthTokenTypeRows[DocumentedAuthTokenType]]
{
	// ATTRIBUTES	--------------------
	
	override val all = apply(DocumentedAuthTokenTypeDbReader).all
	
	
	// IMPLEMENTED	--------------------
	
	override def apply[A](access: TargetingMany[A]) = AccessCombinedDocumentedAuthTokenTypes(access)
	override protected def wrap[A](access: TargetingManyRows[A]) = AccessDocumentedAuthTokenTypeRows(access)
}

/**
  * Used for accessing multiple auth token types from the DB at a time
  * @author Mikko Hilpinen
  * @since 15.10.2026, v0.1
  */
abstract class AccessDocumentedAuthTokenTypes[A, +Repr <: TargetingManyLike[_, Repr, _]](wrapped: AccessManyColumns)
	extends TargetingManyLike[A, Repr, AccessDocumentedAuthTokenType[A]] with HasValues[AccessDocumentedAuthTokenTypeValues]
		with FilterDocumentedAuthTokenTypes[Repr]
{
	// ATTRIBUTES	--------------------
	
	override lazy val values = AccessDocumentedAuthTokenTypeValues(wrapped)
	
	lazy val joinActiveNodeLinks = join(NodeAuthTypeLinkDbModel.toActiveJoin)
	lazy val whereActiveNodeLinks = FilterByNodeAuthTypeLink(joinActiveNodeLinks)
}

/**
  * Provides access to row-specific auth token type -like items
  * @param wrapped The wrapped access point
  * @author Mikko Hilpinen
  * @since 15.10.2026, v0.1
  */
case class AccessDocumentedAuthTokenTypeRows[A](wrapped: TargetingManyRows[A])
	extends AccessDocumentedAuthTokenTypes[A, AccessDocumentedAuthTokenTypeRows[A]](wrapped)
		with AccessRowsWrapper[A, AccessDocumentedAuthTokenTypeRows[A], AccessDocumentedAuthTokenType[A]]
{
	// IMPLEMENTED	--------------------
	
	override def self = this
	
	override protected def wrap(newTarget: TargetingManyRows[A]) = AccessDocumentedAuthTokenTypeRows(newTarget)
	override protected def wrapUniqueTarget(target: TargetingOne[Option[A]]) = AccessDocumentedAuthTokenType(target)
}

/**
  * Used for accessing auth token type items that have been combined with one-to-many combinations
  * @param wrapped The wrapped access point
  * @author Mikko Hilpinen
  * @since 15.10.2026, v0.1
  */
case class AccessCombinedDocumentedAuthTokenTypes[A](wrapped: TargetingMany[A])
	extends AccessDocumentedAuthTokenTypes[A, AccessCombinedDocumentedAuthTokenTypes[A]](wrapped)
		with AccessWrapper[A, AccessCombinedDocumentedAuthTokenTypes[A], AccessDocumentedAuthTokenType[A]]
{
	// IMPLEMENTED	--------------------
	
	override def self = this
	
	override protected def wrap(newTarget: TargetingMany[A]) = AccessCombinedDocumentedAuthTokenTypes(newTarget)
	override protected def wrapUniqueTarget(target: TargetingOne[Option[A]]) = AccessDocumentedAuthTokenType(target)
}

