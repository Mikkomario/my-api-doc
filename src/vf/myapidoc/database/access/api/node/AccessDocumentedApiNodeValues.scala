package vf.myapidoc.database.access.api.node

import utopia.flow.collection.CollectionExtensions._
import utopia.flow.collection.immutable.Empty
import utopia.flow.collection.immutable.tree.ValueTree
import utopia.flow.generic.casting.ValueConversions._
import utopia.vault.database.Connection
import utopia.vault.nosql.targeting.columns.AccessManyColumns
import vf.myapidoc.database.access.api.update.AccessVersionedDocElementValues
import vf.myapidoc.database.storable.api.DocumentedApiNodeDbModel

/**
  * Used for accessing api node values from the DB
  * @author Mikko Hilpinen
  * @since 15.10.2026, v0.1
  */
case class AccessDocumentedApiNodeValues(access: AccessManyColumns) extends AccessVersionedDocElementValues
{
	// ATTRIBUTES	--------------------
	
	/**
	  * Interface for accessing api node database properties
	  */
	override val model = DocumentedApiNodeDbModel
	
	/**
	  * ID of the node group this node belongs to
	  */
	lazy val groupIds = apply(model.groupId) { v => v.getInt }
	/**
	  * Human-readable name of this node
	  */
	lazy val names = apply(model.name) { v => v.getString }
	/**
	  * A lowercase version of the node name, with no whitespace included. Used for indexing & search.
	  */
	lazy val namesNoSpaces = apply(model.nameNoSpaces) { v => v.getString }
	/**
	  * ID of the node that appears directly above/before this node on the path. 
	  * None if no parent node appears between this node and the API root.
	  */
	lazy val parentIds = apply(model.parentId).flatten { v => v.int }
	/**
	  * A description of this API node.
	  */
	lazy val descriptions = apply(model.description) { v => v.getString }
	
	
	// COMPUTED -------------------------
	
	/**
	 * @param connection Implicit DB connection
	 * @return A map of all accessible nodes containing node IDs grouped by node group IDs.
	 */
	def idsByGroupId(implicit connection: Connection) =
		access.toMultiMap(model.groupId, model.id, includeDefault = true) { _.getInt } { _.map { _.getInt } }
	
	/**
	 * @param connection Implicit DB connection
	 * @return All accessible node IDs as trees.
	 *         Returns all root level nodes, which then contain the lower level nodes.
	 *         In this context, a node is considered a root level node if it has no
	 *         parent (true root) or if its parent was not accessible.
	 */
	def toIdTrees(implicit connection: Connection) = {
		// Pulls all accessible node IDs and parent node IDs
		val parentIdMap = access.streamColumns(model.id, model.parentId) {
			_.map { row => row.head.getInt -> row(1).int }.toMap
		}
		// Groups node IDs by parent node IDs
		val childIdsMap = parentIdMap.iterator.flatMap { case (nodeId, parentId) => parentId.map { _ -> nodeId } }
			.groupMapToSeqs { _._1 } { _._2 }.withDefaultValue(Empty)
		
		// Forms a tree node for each root level node
		// NB: Considers a node a root node if it had no parent that was accessible in this pull
		parentIdMap.iterator.filter { _._2.forall { !parentIdMap.contains(_) } }
			.map { case (nodeId, _) => ValueTree(nodeId).iterate(childIdsMap.apply) }
			.toOptimizedSeq
	}
}

