package vf.myapidoc.controller.api

import utopia.nexus.controller.api.context.PostContext
import utopia.nexus.model.request.Request.StreamedRequest
import utopia.nexus.model.request.StreamOrReader
import utopia.scribe.core.controller.logging.Scribe
import utopia.vigil.controller.api.context.AuthContext
import vf.myapidoc.controller.api.ApiContext.scribe
import vf.myapidoc.util.Common
import vf.myapidoc.util.Common._

import scala.concurrent.ExecutionContext

object ApiContext
{
	// ATTRIBUTES   --------------------------
	
	private implicit val scribe: Scribe = newScribe("API.Context")
}

/**
 * Contains information passed for API nodes for executing API requests
 * @param request The wrapped API request
 * @author Mikko Hilpinen
 * @since 01.12.2026, v0.2
 */
class ApiContext(request: StreamedRequest)
	extends PostContext(request)(scribe, jsonParser) with AuthContext[StreamOrReader]
{
	// IMPLEMENTED  --------------------------
	
	override implicit def exc: ExecutionContext = Common.exc
}
