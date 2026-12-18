package vf.myapidoc.model.response

import utopia.flow.generic.model.immutable.{Model, Value}
import utopia.flow.generic.model.template.ModelConvertible
import utopia.flow.generic.casting.ValueConversions._
import utopia.flow.util.StringExtensions._

import java.time.Instant

/**
 * Used for delivering request response examples to the client
 * @param pathParams Sent path parameters
 * @param requestBody Sent request body, if applicable
 * @param customRequestContentType A custom content type of the request body. Empty if default or not applicable.
 * @param responseStatusCode Status code received in the response
 * @param responseBody Received response body as a Value
 * @param timestamp Timestamp of this example
 * @author Mikko Hilpinen
 * @since 18.12.2026, v0.2
 */
case class RequestResponseExample(pathParams: Model, requestBody: Option[Model], customRequestContentType: String,
                                  responseStatusCode: Int, responseBody: Value, timestamp: Instant)
	extends ModelConvertible
{
	override def toModel: Model = Model.from(
		"request" -> Model
			.from(
				"pathParams" -> pathParams,
				"body" -> requestBody,
				"contentType" -> {
					if (requestBody.isDefined) {
						val cType = customRequestContentType.nonEmptyOrElse("application/json")
						cType: Value
					}
					else
						Value.empty
				}
			)
			.withoutEmptyValues,
		"response" -> Model.from(
			"status" -> responseStatusCode,
			"body" -> responseBody
		),
		"timestamp" -> timestamp
	)
}