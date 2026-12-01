package vf.myapidoc.controller.api.path

import utopia.flow.collection.CollectionExtensions._
import utopia.flow.generic.model.immutable.Value
import utopia.flow.util.EitherExtensions._
import utopia.flow.view.mutable.async.Volatile
import utopia.nexus.model.response.RequestResult
import utopia.vault.database.Connection
import utopia.vault.nosql.view.View
import vf.myapidoc.controller.api.path.NodeGroupTarget._
import vf.myapidoc.database.access.api.node.group.{AccessApiNodeGroup, AccessApiNodeGroups}
import vf.myapidoc.util.Common._

object NodeGroupTarget
{
	// ATTRIBUTES   --------------------
	
	/**
	 * Contains cached API node group -name-to-ID mappings per API ID.
	 */
	private val groupIdsByNameCache = Volatile(Map[Int, Map[String, Int]]())
	
	
	// OTHER    ------------------------
	
	/**
	 * @param pathValue Targeted request path value (ID or group name)
	 * @param apiTarget Targeted API
	 * @return A node group target
	 */
	def apply(pathValue: Value)(implicit apiTarget: ApiTarget) = new NodeGroupTarget(pathValue.getIntOrString.swap)
	
	private def idForNameUsing(idsByName: Map[String, Int], name: String) = {
		val standardizedName = standardizeRef(name)
		// Looks for a direct match first
		idsByName.get(standardizedName).orElse {
			// Case: No direct match found => Looks for a partial match, but requires uniqueness
			idsByName.findUnique { case (name, _) => name.contains(standardizedName) }.map { _._2 }
		}
	}
}

/**
 * Represents a method for targeting a specific API node group
 * @author Mikko Hilpinen
 * @since 01.12.2026, v0.2
 */
class NodeGroupTarget(nameOrId: Either[String, Int])(implicit val apiTarget: ApiTarget)
	extends NameOrIdPathTarget(nameOrId)
{
	// IMPLEMENTED  --------------------
	
	override protected def targetType: String = "API node group"
	
	// Requires the targeted group to be available in the current API doc version
	override protected def accessId(id: Int): View = AccessApiNodeGroup(id).active
	
	override protected def idForName(name: String)(implicit connection: Connection): Either[RequestResult, Option[Int]] = {
		// Resolves the targeted API
		apiTarget.resolve(validate = true).mapRight { apiId =>
			// Case: API resolved successfully => Resolves the targeted node group
			groupIdsByNameCache.mutate { groupIdsByName =>
				groupIdsByName.get(apiId) match {
					// Case: Name-to-ID mapping exists => Uses it to resolve the node group
					case Some(groupIdByName) => idForNameUsing(groupIdByName, name) -> groupIdsByName
					// Case: No name-to-ID mapping exists yet => Forms a new mapping and uses it
					case None =>
						val nameToId = AccessApiNodeGroups.active.inApi(apiId).standardizedNameToId
						val targetId = idForNameUsing(nameToId, name)
						
						(targetId, groupIdsByName + (apiId -> nameToId))
				}
			}
		}
	}
}
