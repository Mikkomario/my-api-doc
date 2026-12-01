package vf.myapidoc.controller.api.path

import utopia.flow.collection.immutable.caching.cache.Cache
import utopia.flow.generic.model.immutable.Value
import utopia.vault.database.Connection
import utopia.vault.nosql.view.View
import vf.myapidoc.database.access.api.{AccessApi, AccessApis}

object ApiTarget
{
	// ATTRIBUTES   -----------------------
	
	/**
	 * Caches the formed ID-based targets
	 */
	private val idToTargetCache = Cache { id: Int => new ApiTarget(Right(id)) }
	
	
	// OTHER    ---------------------------
	
	/**
	 * @param pathValue Targeted path value
	 * @return An API target matching that value
	 */
	def apply(pathValue: Value) = pathValue.getIntOrString match {
		case Right(name) => new ApiTarget(Left(name))
		case Left(id) => idToTargetCache(id)
	}
}

/**
 * Used for targeting a specific API using path parameters
 * @author Mikko Hilpinen
 * @since 01.12.2026, v0.2
 */
class ApiTarget private(nameOrId: Either[String, Int]) extends NameOrIdPathTarget(nameOrId)
{
	// IMPLEMENTED  --------------------------
	
	override protected def targetType: String = "API"
	
	override protected def accessId(id: Int): View = AccessApi(id)
	
	override protected def idForName(name: String)(implicit connection: Connection) =
		Right(AccessApis.idForName(name).connectedValue)
}
