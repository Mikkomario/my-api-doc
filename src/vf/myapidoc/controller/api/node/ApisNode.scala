package vf.myapidoc.controller.api.node

import utopia.access.model.enumeration.Method
import utopia.access.model.enumeration.Method.Get
import utopia.access.model.enumeration.Status.InternalServerError
import utopia.flow.collection.immutable.Single
import utopia.flow.collection.immutable.caching.cache.Cache
import utopia.flow.generic.casting.ValueConversions._
import utopia.flow.generic.model.immutable.{Model, Value}
import utopia.flow.util.result.TryExtensions._
import utopia.nexus.controller.api.node.ApiNode
import utopia.nexus.model.api.PathFollowResult
import utopia.nexus.model.api.PathFollowResult.Follow
import utopia.nexus.model.response.RequestResult
import utopia.scribe.core.controller.logging.Scribe
import vf.myapidoc.controller.api.ApiContext
import vf.myapidoc.controller.api.path.ApiTarget
import vf.myapidoc.database.access.api.AccessApis
import vf.myapidoc.util.Common._

/**
 * Provides access to all APIs
 * @author Mikko Hilpinen
 * @since 15.12.2026, v0.2
 */
object ApisNode extends ApiNode[ApiContext]
{
	// ATTRIBUTES   ----------------------
	
	private implicit val scribe: Scribe = newScribe("API.Node.APIs")
	
	override val name: String = "apis"
	override val allowedMethods: Iterable[Method] = Single(Get)
	
	private val childCache = Cache.onlyLatest { target: String => new ApiDocNode()(ApiTarget(target: Value)) }
	
	
	// IMPLEMENTED  ----------------------
	
	override def follow(step: String)(implicit context: ApiContext): PathFollowResult[ApiContext] =
		Follow(childCache(step))
	
	override def apply(method: Method, remainingPath: Seq[String])(implicit context: ApiContext): RequestResult =
		cPool
			.tryWith { implicit c =>
				RequestResult(AccessApis.pull.map { api =>
					Model.from("id" -> api.id, "name" -> api.name, "default" -> api.isDefault)
				})
			}
			.getOrMap[RequestResult] { error =>
				scribe.in("GET")(error, "Unexpected failure while pulling API data")
				InternalServerError -> "Internal error while pulling API data"
			}
}
