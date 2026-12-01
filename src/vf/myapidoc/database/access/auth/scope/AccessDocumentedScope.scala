package vf.myapidoc.database.access.auth.scope

import utopia.vault.nosql.targeting.columns.HasValues
import utopia.vault.nosql.targeting.one.{AccessOneDeprecatingRoot, AccessOneWrapper, TargetingOne}
import vf.myapidoc.model.stored.auth.DocumentedScope

object AccessDocumentedScope extends AccessOneDeprecatingRoot[AccessDocumentedScope[DocumentedScope]]
{
	// ATTRIBUTES	--------------------
	
	override val all = AccessDocumentedScopes.all.head
}

/**
  * Used for accessing individual scopes from the DB at a time
  * @author Mikko Hilpinen
  * @since 15.10.2026, v0.1
  */
case class AccessDocumentedScope[A](wrapped: TargetingOne[Option[A]])
	extends AccessOneWrapper[Option[A], AccessDocumentedScope[A]] with HasValues[AccessDocumentedScopeValue]
		with FilterDocumentedScopes[AccessDocumentedScope[A]]
{
	// ATTRIBUTES	--------------------
	
	override lazy val values = AccessDocumentedScopeValue(wrapped)
	
	
	// IMPLEMENTED	--------------------
	
	override def self = this
	
	override protected def wrap(newTarget: TargetingOne[Option[A]]) = AccessDocumentedScope(newTarget)
}

