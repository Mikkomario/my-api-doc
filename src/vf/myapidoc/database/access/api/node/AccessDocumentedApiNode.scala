package vf.myapidoc.database.access.api.node

import utopia.flow.collection.mutable.iterator.OptionsIterator
import utopia.vault.database.Connection
import utopia.vault.nosql.targeting.columns.HasValues
import utopia.vault.nosql.targeting.one.{AccessOneDeprecatingRoot, AccessOneWrapper, TargetingOne}
import vf.myapidoc.model.stored.api.DocumentedApiNode

object AccessDocumentedApiNode
	extends AccessOneDeprecatingRoot[AccessDocumentedApiNode[DocumentedApiNode]]
{
	// ATTRIBUTES	--------------------
	
	override val all = AccessDocumentedApiNodes.all.head
	
	
	// EXTENSIONS   --------------------
	
	implicit class RichApiNodeAccess(val a: AccessDocumentedApiNode[DocumentedApiNode]) extends AnyVal
	{
		/**
		 * @param connection Implicit DB connection
		 * @return An iterator that yields this node and the parent nodes of this node,
		 *         starting from the direct parent and ending with the root level parent.
		 */
		def bottomToTopIterator(implicit connection: Connection) =
			OptionsIterator.iterate[DocumentedApiNode](a.pull) { _.data.parentId.flatMap { AccessDocumentedApiNode(_).pull } }
	}
}

/**
  * Used for accessing individual api nodes from the DB at a time
  * @author Mikko Hilpinen
  * @since 15.10.2026, v0.1
  */
case class AccessDocumentedApiNode[A](wrapped: TargetingOne[Option[A]])
	extends AccessOneWrapper[Option[A], AccessDocumentedApiNode[A]] with HasValues[AccessDocumentedApiNodeValue]
		with FilterDocumentedApiNodes[AccessDocumentedApiNode[A]]
{
	// ATTRIBUTES	--------------------
	
	override lazy val values = AccessDocumentedApiNodeValue(wrapped)
	
	
	// IMPLEMENTED	--------------------
	
	override def self = this
	
	override protected def wrap(newTarget: TargetingOne[Option[A]]) = AccessDocumentedApiNode(newTarget)
}

