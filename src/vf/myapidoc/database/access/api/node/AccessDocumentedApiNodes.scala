package vf.myapidoc.database.access.api.node

import utopia.flow.collection.CollectionExtensions._
import utopia.flow.collection.immutable.{Empty, OptimizedIndexedSeq, Single}
import utopia.vault.database.Connection
import utopia.vault.nosql.targeting.columns.{AccessManyColumns, HasValues}
import utopia.vault.nosql.targeting.many._
import utopia.vault.nosql.targeting.one.TargetingOne
import vf.myapidoc.database.access.api.node.auth.FilterByNodeAuthTypeLink
import vf.myapidoc.database.access.api.node.group.FilterByApiNodeGroup
import vf.myapidoc.database.reader.api.{DocumentedApiNodeDbReader, ApiNodeSummaryDbReader}
import vf.myapidoc.database.storable.api.{DocumentedApiNodeDbModel, ApiNodeGroupDbModel, NodeAuthTypeLinkDbModel}
import vf.myapidoc.model.stored.api.DocumentedApiNode

import scala.annotation.tailrec
import scala.collection.mutable

object AccessDocumentedApiNodes
	extends DeprecatingWrapRowAccess[AccessDocumentedApiNodeRows](DocumentedApiNodeDbModel)
		with WrapOneToManyAccess[AccessCombinedDocumentedApiNodes]
		with AccessManyDeprecatingRoot[AccessDocumentedApiNodeRows[DocumentedApiNode]]
{
	// ATTRIBUTES	--------------------
	
	override val all = apply(DocumentedApiNodeDbReader).all
	
	/**
	 * Access to API node summaries.
	 * Only targets the currently active doc version.
	 */
	lazy val currentSummaries = apply(ApiNodeSummaryDbReader).active
	
	
	// IMPLEMENTED	--------------------
	
	override def apply[A](access: TargetingMany[A]) = AccessCombinedDocumentedApiNodes(access)
	
	override protected def wrap[A](access: TargetingManyRows[A]) = AccessDocumentedApiNodeRows(access)
}

/**
  * Used for accessing multiple api nodes from the DB at a time
  * @author Mikko Hilpinen
  * @since 15.10.2026, v0.1
  */
abstract class AccessDocumentedApiNodes[A, +Repr <: TargetingManyLike[_, Repr, _]](wrapped: AccessManyColumns)
	extends TargetingManyLike[A, Repr, AccessDocumentedApiNode[A]] with HasValues[AccessDocumentedApiNodeValues]
		with FilterDocumentedApiNodes[Repr]
{
	// ATTRIBUTES	--------------------
	
	override lazy val values = AccessDocumentedApiNodeValues(wrapped)
	
	lazy val joinActiveGroups = {
		val groupModel = ApiNodeGroupDbModel
		join(groupModel.table.onlyJoinIf(groupModel.activeCondition))
	}
	lazy val whereActiveGroups = FilterByApiNodeGroup(joinActiveGroups)
	
	lazy val joinActiveTokenTypeLinks = join(NodeAuthTypeLinkDbModel.toActiveJoin)
	lazy val whereActiveTokenTypeLinks = FilterByNodeAuthTypeLink(joinActiveTokenTypeLinks)
	
	
	// COMPUTED -----------------------
	
	/**
	 * @return Copy of this access limited to nodes that don't specify any direct auth types.
	 *         Note: Parent nodes may still define auth types.
	 */
	def notCurrentlySpecifyingAuthType = {
		val model = NodeAuthTypeLinkDbModel
		notLinkedTo(model.table, model.activeCondition)
	}
	
	/**
	 * @param connection Implicit DB connection
	 * @return Parent ID sequences of all accessible nodes.
	 *
	 *         Each entry represents a single node, whose ID appears at the beginning of that entry / sequence;
	 *         The following values match the parent node IDs, from bottom to the top.
	 *         The root node ID appears as the last element.
	 *
	 *         Each entry contains at least one ID.
	 */
	def childToParentIds(implicit connection: Connection) = {
		// Pulls the directly accessible node IDs and their parent IDs.
		val primaryParentIdMap = streamColumns(model.id, model.parentId) {
			_.map { row => row.head.getInt -> row(1).int }.toMap
		}
		// Case: No accessible nodes => Yields an empty sequence
		if (primaryParentIdMap.isEmpty)
			Empty
		else {
			// Divides the nodes into roots and continuing sequences
			val (builders, roots) = primaryParentIdMap.divideWith { case (nodeId, parentId) =>
				parentId match {
					// Case: Lower level node => Starts building a parent ID sequence
					case Some(parentId) =>
						val builder = OptimizedIndexedSeq.newBuilder[Int]
						builder += nodeId
						builder += parentId
						Left(parentId -> builder)
						
					// Case: Root node => No need to build a parent ID sequence
					case None => Right(Single(nodeId))
				}
			}
			// Case: Only root nodes targeted => Returns them
			if (builders.isEmpty)
				roots
			// Case: Needs to continue building the parent ID sequences
			//       => Completes the sequences and returns all sequences
			else {
				_childToParentIds(primaryParentIdMap, builders.groupMap { _._1 } { _._2 })
				roots ++ builders.iterator.map { _._2.result() }
			}
		}
	}
	
	
	// OTHER    ----------------------
	
	@tailrec
	private def _childToParentIds(parentIdMap: Map[Int, Option[Int]],
	                              parentIdBuilders: Map[Int, Iterable[mutable.Growable[Int]]])
	                             (implicit connection: Connection): Unit =
	{
		// Pulls missing parent ID links
		val missingParentIds = parentIdBuilders.keysIterator.filterNot(parentIdMap.contains).toIntSet
		val completedParentIdMap = {
			if (missingParentIds.isEmpty)
				parentIdMap
			else
				parentIdMap ++ AccessDocumentedApiNodes(missingParentIds).streamColumns(model.id, model.parentId) {
					_.map { row => row.head.getInt -> row(1).int }.toMap
				}
		}
		
		// Appends the next layer of node IDs
		val nextBuilders = parentIdBuilders.iterator
			.flatMap { case (parentId, builders) =>
				val grandParentId = completedParentIdMap.get(parentId).flatten
				grandParentId.foreach { parentId => builders.foreach { _ += parentId } }
				grandParentId match {
					case Some(parentId) => builders.iterator.map { parentId -> _ }
					case None => Empty
				}
			}
			.groupMapToSeqs { _._1 } { _._2 }
		
		// If there are more layers to build, continues recursively
		if (nextBuilders.nonEmpty)
			_childToParentIds(completedParentIdMap, nextBuilders)
	}
}

/**
  * Provides access to row-specific api node -like items
  * @param wrapped The wrapped access point
  * @author Mikko Hilpinen
  * @since 15.10.2026, v0.1
  */
case class AccessDocumentedApiNodeRows[A](wrapped: TargetingManyRows[A])
	extends AccessDocumentedApiNodes[A, AccessDocumentedApiNodeRows[A]](wrapped)
		with AccessRowsWrapper[A, AccessDocumentedApiNodeRows[A], AccessDocumentedApiNode[A]]
{
	// IMPLEMENTED	--------------------
	
	override def self = this
	
	override protected def wrap(newTarget: TargetingManyRows[A]) = AccessDocumentedApiNodeRows(newTarget)
	override protected def wrapUniqueTarget(target: TargetingOne[Option[A]]) = AccessDocumentedApiNode(target)
}

/**
  * Used for accessing api node items that have been combined with one-to-many combinations
  * @param wrapped The wrapped access point
  * @author Mikko Hilpinen
  * @since 15.10.2026, v0.1
  */
case class AccessCombinedDocumentedApiNodes[A](wrapped: TargetingMany[A])
	extends AccessDocumentedApiNodes[A, AccessCombinedDocumentedApiNodes[A]](wrapped)
		with AccessWrapper[A, AccessCombinedDocumentedApiNodes[A], AccessDocumentedApiNode[A]]
{
	// IMPLEMENTED	--------------------
	
	override def self = this
	
	override protected def wrap(newTarget: TargetingMany[A]) = AccessCombinedDocumentedApiNodes(newTarget)
	override protected def wrapUniqueTarget(target: TargetingOne[Option[A]]) = AccessDocumentedApiNode(target)
}

