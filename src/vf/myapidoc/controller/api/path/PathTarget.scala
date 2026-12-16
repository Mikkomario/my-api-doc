package vf.myapidoc.controller.api.path

import utopia.nexus.model.response.RequestResult
import utopia.vault.database.Connection

/**
 * Common parent class for resolving path parameters
 * @tparam A Type of the resolved path parameter
 * @author Mikko Hilpinen
 * @since 01.12.2026, v0.2
 */
trait PathTarget[+A]
{
	// ABSTRACT ------------------------------
	
	/**
	 * Resolves this target
	 * @param validate Whether to make sure the targeted entry exists / is valid. Default = false.
	 * @param connection Implicit DB connection
	 * @return Either:
	 *         - Right: Resolved target
	 *         - Left: A request failure, if this target couldn't be resolved
	 */
	def resolve(validate: Boolean = false)(implicit connection: Connection): Either[RequestResult, A]
}
