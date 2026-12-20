package vf.myapidoc.controller.api.node

import utopia.access.model.enumeration.Method
import utopia.access.model.enumeration.Method.Get
import utopia.flow.collection.immutable.Single
import utopia.flow.collection.immutable.caching.cache.Cache
import utopia.flow.generic.casting.ValueConversions._
import utopia.flow.generic.model.immutable.{Model, Value}
import utopia.nexus.controller.api.node.ApiNode
import utopia.nexus.model.api.PathFollowResult
import utopia.nexus.model.api.PathFollowResult.Follow
import utopia.nexus.model.response.RequestResult
import utopia.vault.database.Connection
import vf.myapidoc.controller.api.ApiContext
import vf.myapidoc.controller.api.path.ApiTarget
import vf.myapidoc.database.access.api.AccessApis

/**
 * Provides access to all APIs
 * @author Mikko Hilpinen
 * @since 15.12.2026, v0.2
 */
object ApisNode extends ApiNode[ApiContext]
{
	// ATTRIBUTES   ----------------------
	
	override val name: String = "apis"
	override val allowedMethods: Iterable[Method] = Single(Get)
	
	private val childCache = Cache.onlyLatest { target: String => new ApiDocNode()(ApiTarget(target: Value)) }
	
	
	// IMPLEMENTED  ----------------------
	
	override def follow(step: String)(implicit context: ApiContext): PathFollowResult[ApiContext] =
		Follow(childCache(step))
	
	override def apply(method: Method, remainingPath: Seq[String])(implicit context: ApiContext): RequestResult =
		context.authorized { (_, connection) =>
			implicit val c: Connection = connection
			RequestResult(AccessApis.pull.map { api => Model.from("id" -> api.id, "name" -> api.name) })
		}
}
