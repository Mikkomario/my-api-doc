package vf.myapidoc.database.access.auth.token

import utopia.vault.nosql.targeting.columns.HasValues
import utopia.vault.nosql.targeting.one.{AccessOneDeprecatingRoot, AccessOneWrapper, TargetingOne}
import vf.myapidoc.database.access.api.node.auth.FilterByNodeAuthTypeLink
import vf.myapidoc.database.storable.api.NodeAuthTypeLinkDbModel
import vf.myapidoc.model.stored.auth.DocumentedAuthTokenType

object AccessDocumentedAuthTokenType extends AccessOneDeprecatingRoot[AccessDocumentedAuthTokenType[DocumentedAuthTokenType]]
{
	// ATTRIBUTES	--------------------
	
	override val all = AccessDocumentedAuthTokenTypes.all.head
}

/**
  * Used for accessing individual auth token types from the DB at a time
  * @author Mikko Hilpinen
  * @since 15.10.2026, v0.1
  */
case class AccessDocumentedAuthTokenType[A](wrapped: TargetingOne[Option[A]])
	extends AccessOneWrapper[Option[A], AccessDocumentedAuthTokenType[A]] with HasValues[AccessDocumentedAuthTokenTypeValue]
		with FilterDocumentedAuthTokenTypes[AccessDocumentedAuthTokenType[A]]
{
	// ATTRIBUTES	--------------------
	
	override lazy val values = AccessDocumentedAuthTokenTypeValue(wrapped)
	
	lazy val joinActiveNodeLinks = join(NodeAuthTypeLinkDbModel.toActiveJoin)
	lazy val whereActiveNodeLinks = FilterByNodeAuthTypeLink(joinActiveNodeLinks)
	
	
	// IMPLEMENTED	--------------------
	
	override def self = this
	
	override protected def wrap(newTarget: TargetingOne[Option[A]]) = AccessDocumentedAuthTokenType(newTarget)
}

