package vf.myapidoc.controller.api.path

import utopia.flow.collection.immutable.caching.cache.Cache
import utopia.flow.generic.model.immutable.Value
import utopia.nexus.model.response.RequestResult
import utopia.vault.database.Connection
import utopia.vault.nosql.view.View
import vf.myapidoc.database.access.api.{AccessApi, AccessApis}

object ApiTarget
{
	// ATTRIBUTES   -----------------------
	
	/**
	 * Caches the formed ID-based targets
	 */
	private val idToTargetCache = Cache[Int, ApiTarget] { id => new _ApiTarget(Right(id)) }
	
	
	// OTHER    ---------------------------
	
	/**
	 * @param apiId An API ID
	 * @return An API target for that ID
	 */
	def id(apiId: Int) = idToTargetCache(apiId)
	
	/**
	 * @param target A path target that resolves into an API ID
	 * @return ApiTarget wrapping the specified value (or the specified value if already an instance of ApiTarget)
	 */
	def from(target: PathTarget[Int]) = target match {
		case a: ApiTarget => a
		case t => new ApiTargetWrapper(t)
	}
	
	/**
	 * @param pathValue Targeted path value
	 * @return An API target matching that value
	 */
	def apply(pathValue: Value) = pathValue.getIntOrString match {
		case Right(name) => new _ApiTarget(Left(name))
		case Left(id) => idToTargetCache(id)
	}
	
	
	// NESTED   --------------------------
	
	private class ApiTargetWrapper(wrapped: PathTarget[Int]) extends ApiTarget
	{
		override def resolve(validate: Boolean)(implicit connection: Connection): Either[RequestResult, Int] =
			wrapped.resolve(validate)
	}
	
	private class _ApiTarget(nameOrId: Either[String, Int]) extends ReferenceOrIdPathTarget(nameOrId) with ApiTarget
	{
		// IMPLEMENTED  --------------------------
		
		override protected def targetType: String = "API"
		
		override protected def refToString(ref: String): String = ref
		
		override protected def accessId(id: Int): View = AccessApi(id)
		
		override protected def resolveReferencedId(name: String)(implicit connection: Connection) =
			Right(AccessApis.idForName(name).connectedValue)
	}
}

/**
 * Used for targeting a specific API using path parameters
 * @author Mikko Hilpinen
 * @since 01.12.2026, v0.2
 */
trait ApiTarget extends PathTarget[Int]
