package vf.myapidoc.controller.api.path

import utopia.flow.view.mutable.async.Volatile
import utopia.nexus.model.response.RequestResult
import utopia.vault.database.Connection

import scala.annotation.unchecked.uncheckedVariance

/**
 * Common parent class for resolving path parameters
 * @author Mikko Hilpinen
 * @since 01.12.2026, v0.2
 */
abstract class AbstractPathTarget[+A] extends PathTarget[A]
{
	// ATTRIBUTES	--------------------------
	
	/**
	 * A pointer that contains the previously acquired result of [[resolve]].
	 * Contains None while no result has been acquired.
	 * Once defined, also contains whether the result was validated.
	 */
	private val resultCache: Volatile[Option[(Either[RequestResult, A @uncheckedVariance], Boolean)]] =
		Volatile.empty[(Either[RequestResult, A], Boolean)]
	
	
	// ABSTRACT ------------------------------
	
	/**
	 * Resolves this target
	 * @param validate Whether to make sure the targeted entry exists / is valid.
	 * @param connection Implicit DB connection
	 * @return Either:
	 *         - Right: Resolved target
	 *         - Left: A request failure, if this target couldn't be resolved
	 */
	protected def _resolve(validate: Boolean)(implicit connection: Connection): Either[RequestResult, A]
	
	
	// IMPLEMENTED    -------------------------
	
	/**
	 * Resolves this target
	 * @param validate Whether to make sure the targeted entry exists / is valid. Default = false.
	 * @param connection Implicit DB connection
	 * @return Either:
	 *         - Right: Resolved target
	 *         - Left: A request failure, if this target couldn't be resolved
	 */
	override def resolve(validate: Boolean = false)(implicit connection: Connection) =
		resultCache.mutate {
			// Case: Result was already acquired earlier => Makes sure it meets the validation requirements
			case earlier @ Some((earlierResult, validated)) =>
				// Case: Already validated or no validation required => Returns the earlier result
				if (!validate || validated || earlierResult.isLeft)
					earlierResult -> earlier
				// Case: Additional validation required => Resolves the target again
				else {
					val newResult = _resolve(validate = true)
					newResult -> Some(newResult -> true)
				}
			// Case: Not resolved yet => Resolves the target and caches the result
			case None =>
				val result = _resolve(validate)
				result -> Some(result -> validate)
		}
}
