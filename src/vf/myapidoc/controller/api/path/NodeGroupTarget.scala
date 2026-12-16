package vf.myapidoc.controller.api.path

import utopia.access.model.enumeration.Status.NotFound
import utopia.flow.collection.CollectionExtensions._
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
	
	def id(groupId: Int) = new NodeGroupTarget(Right(groupId))
	def named(groupName: String)(implicit api: ApiTarget) = new NodeGroupTarget(Left(api -> groupName))
	
	private def idForNameUsing(idsByName: Map[String, Int], name: String) = {
		val standardizedName = standardizeRef(name)
		// Looks for a direct match first
		idsByName.get(standardizedName).orElse {
			// Case: No direct match found => Looks for a partial match, but requires uniqueness
			idsByName.findUnique { case (name, _) => name.contains(standardizedName) }.map { _._2 }
		}
	}
	
	
	// NESTED   ------------------------
	
	private class ApiOfNodeGroupTarget(groupId: Int) extends AbstractPathTarget[Int] with ApiTarget
	{
		override protected def _resolve(validate: Boolean)(implicit connection: Connection): Either[RequestResult, Int] =
			AccessApiNodeGroup(groupId).apiId.pull.toRight {
				RequestResult(NotFound, s"Invalid API node group ID $groupId")
			}
	}
}

/**
 * Represents a method for targeting a specific API node group
 * @author Mikko Hilpinen
 * @since 01.12.2026, v0.2
 */
class NodeGroupTarget(refOrId: Either[(ApiTarget, String), Int])
	extends ReferenceOrIdPathTarget[(ApiTarget, String)](refOrId)
{
	// ATTRIBUTES   --------------------
	
	/**
	 * A reference to the targeted API
	 */
	implicit val api: ApiTarget = refOrId match {
		case Left((api, _)) => api
		case Right(groupId) => new ApiOfNodeGroupTarget(groupId)
	}
	
	
	// IMPLEMENTED  --------------------
	
	override protected def targetType: String = "API node group"
	
	override protected def refToString(ref: (ApiTarget, String)): String = ref._2
	
	// Requires the targeted group to be available in the current API doc version
	override protected def accessId(id: Int): View = AccessApiNodeGroup(id).active
	
	override protected def resolveReferencedId(ref: (ApiTarget, String))(implicit connection: Connection): Either[RequestResult, Option[Int]] = {
		// Resolves the targeted API
		ref._1.resolve(validate = true).mapRight { apiId =>
			// Case: API resolved successfully => Resolves the targeted node group
			groupIdsByNameCache.mutate { groupIdsByName =>
				val name = ref._2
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
