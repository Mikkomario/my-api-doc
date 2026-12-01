package vf.myapidoc.database.store

import utopia.access.model.ContentType
import utopia.access.model.enumeration.ContentCategory.{Application, Text}
import utopia.access.model.enumeration.Method
import utopia.flow.collection.CollectionExtensions._
import utopia.flow.collection.immutable.{Empty, Pair, Single}
import utopia.flow.generic.casting.ValueConversions._
import utopia.flow.generic.model.immutable.{Constant, Model, Value}
import utopia.flow.generic.model.mutable.DataType.{ModelType, PairType, VectorType}
import utopia.flow.operator.equality.EqualsExtensions._
import utopia.flow.parse.file.FileExtensions._
import utopia.flow.time.Today
import utopia.scribe.core.controller.logging.Scribe
import utopia.vault.database.Connection
import vf.myapidoc.database.access.example.prop.AccessExamplePropertyValues
import vf.myapidoc.database.access.example.prop.undocumented.AccessUndocumentedProperties
import vf.myapidoc.database.access.example.response.AccessExampleResponses
import vf.myapidoc.database.storable.example.{ExamplePropertyValueDbModel, ExampleResponseDbModel, UndocumentedPropertyDbModel}
import vf.myapidoc.database.value.DocUpdateId
import vf.myapidoc.model.combined.api.DetailedPossibleResponse
import vf.myapidoc.model.combined.schema.{DetailedModelSchema, DetailedPropertySchema}
import vf.myapidoc.model.partial.example.{ExamplePropertyValueData, ExampleResponseData, UndocumentedPropertyData}
import vf.myapidoc.util.Common._

import java.nio.file.Path
import scala.util.Success

/**
 * Used for interacting with API response examples
 * @author Mikko Hilpinen
 * @since 30.10.2026, v0.1
 */
object ExamplesDb
{
	// ATTRIBUTES    -----------------
	
	private implicit val scribe: Scribe = newScribe("DB.Examples")
	
	private val maxValueLength = 1024
	
	
	// OTHER    ----------------------
	
	/**
	 * Stores a response example to the DB, if needed
	 * @param nodeName Name of the node which this request concerns. Used in the generated file path, if needed.
	 * @param method Method that was used. Used in the generated file path, if needed.
	 * @param doc Matching response documentation (same node, same method, same status code)
	 * @param requestParameters (Documented) parameters used when constructing the request.
	 *                          Each entry contains:
	 *                          - Key: Property schema ID
	 *                          - Value: Value(s) assigned for that property
	 *
	 *                          No sensitive values should be included here!
	 * @param body Received response body as a value
	 * @param rawBody Received response body as a string. May be written into a local file.
	 * @param contentType Content type listed in the response headers, if applicable
	 * @param connection Implicit DB connection
	 * @param docId Implicit latest documentation version ID.
	 * @return Returns either:
	 *         - Success(Some((Stored example response, Stored example values))) if data was stored
	 *         - Success(None) if storing was skipped because there already existed enough examples.
	 *         - Failure if failed to write the response body into a local file
	 */
	def storeResponseExample(nodeName: => String, method: => Method, doc: DetailedPossibleResponse,
	                         requestParameters: Map[Int, Iterable[Value]], body: Value, rawBody: => String,
	                         contentType: => Option[ContentType])
	                        (implicit connection: Connection, docId: DocUpdateId) =
	{
		// Removes previous examples that no longer exist on the disk
		val examplesToDeleteIds = AccessExampleResponses.matchingStatus(doc.id).idsAndPaths
			.iterator.filterNot { _._2.exists }.map { _._1 }.toIntSet
		if (examplesToDeleteIds.nonEmpty) {
			scribe.in("delete.removed").info("Deleted examples that are no longer present on the disk",
				Model.from("node" -> nodeName, "count" -> examplesToDeleteIds.size))
			AccessExampleResponses(examplesToDeleteIds).delete()
		}
		
		// Matches the received properties with the expected model schema
		// Also looks for received properties that didn't match the documentation
		val (matchedValues, undocumentedValues) = reviewReceivedResponseBodyProperties(doc, body)
		
		// Finds properties that could benefit from the additional values
		val examplesToAddIter = prepareResponsePropertyExamplesToStore(matchedValues)
		
		// Checks which of the undocumented cases have already been recorded
		val (missingRecordsIter, newUnexpectedValuesIter) = prepareUndocumentedCasesToStore(undocumentedValues)
		
		// May check whether additional request examples are needed
		def requestExamplesAreNeeded = {
			if (requestParameters.isEmpty)
				false
			else {
				val existingRequestValues = AccessExamplePropertyValues.ofProperties(requestParameters.keys)
					.whereResponses.fromApiVersion(docId.connectedValue)
					.valuesPerProp
				requestParameters.exists { case (propId, values) =>
					existingRequestValues.get(propId).forall { existingValues =>
						existingValues.hasSize < 3 && values.exists { value => !existingValues.exists { _ ~== value } }
					}
				}
			}
		}
		
		// Checks whether it's appropriate to insert a new response example
		// Case: New examples are appropriate
		//       => Records the new response example and the selected property examples
		if (examplesToAddIter.hasNext || missingRecordsIter.hasNext || newUnexpectedValuesIter.hasNext ||
			AccessExampleResponses.matchingStatus(doc.id).size < 3 || requestExamplesAreNeeded)
			insertResponseExample(nodeName, method, doc, rawBody, body, contentType).map { storedExample =>
				// Stores the property examples from 3 inputs:
				//      1. Request parameters
				//      2. Collected response body examples
				//      3. Collected unexpected response values
				val storedPropExamples = ExamplePropertyValueDbModel.insert(
					(requestParameters.iterator
						.flatMap { case (propId, values) => values.iterator.map { value => (propId, value, true) } } ++
						examplesToAddIter.map { case (propId, value) => (propId, value, true) } ++
						newUnexpectedValuesIter.map { case (propId, value) => (propId, value, false) })
						.map { case (propId, value, expected) =>
							ExamplePropertyValueData(storedExample.id, propId, value, matchedDocumentation = expected)
						}
						.toOptimizedSeq)
				val storedUndocumentedProps = UndocumentedPropertyDbModel.insert(missingRecordsIter
					.map { case (modelId, propName, value) =>
						UndocumentedPropertyData(storedExample.id, modelId, propName, value)
					}
					.toOptimizedSeq)
				
				Some((storedExample, storedPropExamples, storedUndocumentedProps))
			}
		// Case: No further examples are needed => Skips the insert
		else
			Success(None)
	}
	
	/**
	 * Compares the received response body against the documented response body.
	 * Collects matching property values, as well as cases where additional properties were received.
	 * @param doc Response documentation
	 * @param body Received response body as a Value
	 * @return Returns two maps:
	 *         1. Matches between existing properties and received values:
	 *              - Keys are property schema IDs
	 *              - Values are received distinct values (up to 3 values per property)
	 *         1. Properties that were not documented, or where the received value differed from the documentation:
	 *              - Keys consist of two parts:
	 *                  1. ID of the associated (lowest level) model schema
	 *                  1. Either:
	 *                      - Right: ID of the matching property schema
	 *                      - Left: Name of the undocumented property
	 *                  1. Received values (up to 5 distinct values)
	 */
	private def reviewReceivedResponseBodyProperties(doc: DetailedPossibleResponse, body: Value): (Map[Int, Seq[Value]], Map[(Int, Either[String, Int]), Seq[Value]]) =
		doc.body
			.flatMap { bodySchema =>
				// Matches received properties against the response body (model) schema
				bodySchema.modelType.map { contentSchema =>
					// Also checks for cases where a received property has not been documented
					val (matchesIter, undocumentedIter) = {
						// Case: Response body is defined as an array in the documentation
						//       => Expects the received body to contain n JSON objects
						if (bodySchema.isArray) {
							val receivedModels = body.getVector.flatMap { _.model }
							val matchesIter = receivedModels.iterator.flatMap { matchPropertyValues(contentSchema, _) }
							val undocumentedIter = receivedModels.iterator
								.flatMap { findUndocumentedValues(contentSchema, _) }
							
							matchesIter -> undocumentedIter
						}
						// Case: Response body is defined as a single JSON object in the documentation
						//       => Compares the received body directly
						else
							body.model match {
								case Some(receivedBody) =>
									matchPropertyValues(contentSchema, receivedBody) ->
										findUndocumentedValues(contentSchema, receivedBody)
								case None => Iterator.empty -> Iterator.empty
							}
					}
					// Only includes up to 3 or 5 distinct values per matched property
					val matchedValues = matchesIter
						.groupMapMap { _._1.id } { _._2 } { _.iterator.distinct.take(3).toOptimizedSeq }
						.withDefaultValue(Empty)
					val undocumentedValues = undocumentedIter
						.groupMapMap { case (model, prop, received) =>
							val propKey = prop match {
								case Some(prop) => Right(prop.id)
								case None => Left(received.name)
							}
							model.id -> propKey
						} { _._3.value } { _.iterator.distinct.take(5).toOptimizedSeq }
					
					matchedValues -> undocumentedValues
				}
			}
			// If no documentation existed, yields empty placeholder values
			.getOrElse {
				Map[Int, Seq[Value]]().withDefaultValue(Empty) ->
					Map[(Int, Either[String, Int]), IndexedSeq[Value]]()
			}
	
	private def prepareResponsePropertyExamplesToStore(matchedValues: Map[Int, Seq[Value]])
	                                                  (implicit connection: Connection) =
	{
		// Case: No examples received
		if (matchedValues.isEmpty)
			Iterator.empty
		else {
			// Pulls existing examples and checks whether additional entries should be inserted
			val existingExamples = AccessExamplePropertyValues.documented.ofProperties(matchedValues.keys)
				.valuesPerProp
			matchedValues.iterator.flatMap { case (propId, newValues) =>
				val valuesToAddIter = existingExamples.get(propId) match {
					// Case: Existing examples found => Stores up to 3 distinct values, including the existing entries
					case Some(existingValues) =>
						if (existingValues.size < 3)
							newValues.iterator.filter { v => !existingValues.exists { _ ~== v } }
								.take(3 - existingValues.size)
						else
							Iterator.empty
							
					// Case: No examples exist for this property => Prepares to store all received values
					case None => newValues.iterator
				}
				valuesToAddIter.map { propId -> _ }
			}
		}
	}
	
	/**
	 * Determines, which of the encountered undocumented properties & unexpected property values should be recorded
	 * to the DB.
	 * @param undocumentedValues Received undocumented values, as returned by [[reviewReceivedResponseBodyProperties]]
	 * @param connection Implicit DB connection
	 * @param updateId Implicit doc update ID
	 * @return Returns two iterators:
	 *         1. An iterator that yields the undocumented properties to store. Each entry contains:
	 *              1. ID of the matching model schema
	 *              1. Name of this property (many entries may exist for a single property name)
	 *              1. Example value
	 *         1. An iterator that yields the unexpected property values. Each entry contains:
	 *              1. ID of the matching property schema (many entries may exist for a single property)
	 *              1. Received value
	 */
	private def prepareUndocumentedCasesToStore(undocumentedValues: Map[(Int, Either[String, Int]), Seq[Value]])
	                                           (implicit connection: Connection,
	                                            updateId: DocUpdateId): (Iterator[(Int, String, Value)], Iterator[(Int, Value)]) =
	{
		// Case: No undocumented entries
		if (undocumentedValues.isEmpty)
			Iterator.empty -> Iterator.empty
		else {
			// Divides the undocumented cases into undocumented properties and unexpected values
			val (missingProperties, unexpectedValues) = undocumentedValues
				.divideWith { case ((modelId, propSchema), values) =>
					propSchema match {
						case Left(propName) => Left((modelId, propName, values))
						case Right(propId) => Right(propId -> values)
					}
				}
			// Determines which missing properties should be stored
			val newMissingRecordsIter = {
				// Case: No undocumented properties
				if (missingProperties.isEmpty)
					Iterator.empty
				// Case: Undocumented properties were encountered
				//       => Pulls existing cases and checks whether new inserts are appropriate
				//          (limits up to 5 examples per property per API version)
				else {
					val existing = AccessUndocumentedProperties
						.inModels(missingProperties.iterator.map { _._1 })
						.whereResponses.fromCurrentApiVersion
						.valuesByProperty
					
					missingProperties.iterator.flatMap { case (modelId, name, values) =>
						existing.get(modelId -> name) match {
							// Case: Existing examples found => Checks whether additional examples are appropriate
							case Some(existingValues) =>
								val capacity = 5 - existingValues.size
								if (capacity <= 0)
									Iterator.empty
								else
									values.iterator.filterNot { v => existingValues.exists { _ ~== v } }
										.take(capacity).map { (modelId, name, _) }
							
							// Case: No examples exist in the DB => Returns all received values
							case None => values.iterator.map { (modelId, name, _) }
						}
					}
				}
			}
			// Determines which unexpected values should be stored
			val newUndocumentedValuesIter = {
				// Case: No unexpected values
				if (unexpectedValues.isEmpty)
					Iterator.empty
				// Case: Unexpected values were encountered
				//       => Pulls existing examples and checks whether new inserts are appropriate
				//          (again, limits to 5 examples per property per API version)
				else {
					// WET WET
					val existing = AccessExamplePropertyValues.undocumented
						.ofProperties(unexpectedValues.iterator.map { _._1 })
						.whereResponses.fromCurrentApiVersion
						.valuesPerProp
					
					unexpectedValues.iterator.flatMap { case (propId, values) =>
						existing.get(propId) match {
							case Some(existingValues) =>
								val capacity = 5 - existingValues.size
								if (capacity <= 0)
									Iterator.empty
								else
									values.iterator.filterNot { v => existingValues.exists { _ ~== v } }
										.take(capacity).map { propId -> _ }
							
							case None => values.iterator.map { propId -> _ }
						}
					}
				}
			}
			
			(newMissingRecordsIter, newUndocumentedValuesIter)
		}
	}
	
	/**
	 * Matches read properties with property schemas
	 * @param schema Model schema from the documentation
	 * @param body Read model entry
	 * @return An iterator that yields all properties that could be matched with a non-empty value.
	 *         Each entry contains:
	 *              1. Matched property
	 *              1. Matching value
	 *
	 *         Multiple values may be included for a single property. May include nested properties.
	 */
	private def matchPropertyValues(schema: DetailedModelSchema, body: Model): Iterator[(DetailedPropertySchema, Value)] = {
		// Skips sensitive properties
		schema.properties.iterator.filter { _.isNotSensitive }.flatMap { prop =>
			// Reads the matching value
			val value = body(prop.name)
			// Case: Empty value => Skips this property
			if (value.isEmpty)
				Empty
			else
				prop.contentType match {
					// Case: This property is expected to contain one or more objects
					case Some(contentSchema) =>
						// Case: Object properties have not been specified => Skips this property
						if (contentSchema.properties.isEmpty)
							Empty
						// Case: Multiple values may be received at once
						//       => Handles each one separately by matching it with the nested model schema
						else if (prop.isArray.mayBeTrue)
							value.getVector.iterator.flatMap { _.model }
								.flatMap { matchPropertyValues(contentSchema, _) }
						// Case: Only a single value may be received
						//       => Attempts to match it with the nested model schema
						else
							value.model.iterator.flatMap { matchPropertyValues(contentSchema, _) }
					
					// Case: Basic value property => Links the read value to it
					case None =>
						val valuesIter = {
							// Case: May include multiple values => Links each one separately
							if (prop.isArray.mayBeTrue)
								value.getVector.iterator.filter { _.nonEmpty }.map { prop -> _ }
							// Case: Only a single value may be received => Links it
							else
								Iterator.single(prop -> value)
						}
						// Skips very long values
						valuesIter.filter { _._2.toJson.length <= maxValueLength }
				}
		}
	}
	
	/**
	 * Finds all instances where a received value differs from the documentation
	 * @param schema Documented model schema
	 * @param body Received model
	 * @return An iterator that yields all cases where the received property didn't match the documentation.
	 *         Each entry contains 3 values:
	 *         1. Model schema this difference concerns
	 *         1. Property schema this difference concerns. None if this property was not documented.
	 *         1. Received property
	 */
	private def findUndocumentedValues(schema: DetailedModelSchema, body: Model): Iterator[(DetailedModelSchema, Option[DetailedPropertySchema], Constant)] =
		body.propertiesIterator.flatMap { prop =>
			// Finds the matching schema property
			schema.properties.find { _.name ~== prop.name } match {
				case Some(matchingSchema) =>
					// Case: Received value is not within the accepted values
					//       => Takes note of this property / value, but ignores too long values
					if ((matchingSchema.isRequired && prop.isEmpty) ||
						(prop.nonEmpty && !matchingSchema.data.dataType.accepts(prop.value)))
						Single((schema, Some(matchingSchema), prop)).filter { _._3.toJson.length <= maxValueLength }
					// Case: Received value is expected => Checks for nested model schemas
					else
						matchingSchema.contentType match {
							case Some(contentSchema) =>
								if (matchingSchema.isArray.isCertainlyTrue)
									prop.value.getVector.iterator.flatMap { _.model }
										.flatMap { findUndocumentedValues(contentSchema, _) }
								else
									prop.value.model match {
										case Some(model) => findUndocumentedValues(contentSchema, model)
										case None => Empty
									}
							case None => Empty
						}
				// Case: No matching property => Takes note of this property, but ignores too long values
				case None => Single((schema, None, prop)).filter { _._3.toJson.length <= maxValueLength }
			}
		}
	
	private def insertResponseExample(nodeName: String, method: Method, doc: DetailedPossibleResponse, rawBody: String,
	                                  parsedBody: Value, contentType: Option[ContentType])
	                                 (implicit connection: Connection, docId: DocUpdateId) =
	{
		// Determines the file type used
		val fileType = contentType match {
			case Some(cType) =>
				if (cType == Application.ndJson)
					"ndjson"
				else if (cType == Application.xml)
					"xml"
				else if (cType == Text.html)
					"html"
				else if (cType == Text.csv)
					"csv"
				else if (cType.category == Text)
					"txt"
				else
					"json"
			case None => "json"
		}
		val isJson = fileType == "json" || fileType == "ndjson"
		
		// Finds a unique path
		val basePath = s"responses/${ nodeName.toLowerCase.replace(" ", "-") }/$method-${ doc.statusCode }-$Today"
		val (relativePath, path) = Iterator.iterate(1) { _ + 1 }
			.map { i =>
				val relativePath = s"$basePath-$i.$fileType"
				val path = examplesDirectory/relativePath
				relativePath -> path
			}
			.find { _._2.notExists }.get
		
		// Omits sensitive information
		val sensitiveProps = doc.sensitivePropertyNamesIterator.toSet
		val contentToWrite = {
			if (sensitiveProps.isEmpty)
				rawBody
			else {
				val placeholder = if (isJson) "\"<omitted>\"" else if (fileType == "xml") "omitted" else "<omitted>"
				propertiesIteratorFrom(parsedBody).filter { prop => sensitiveProps.contains(prop.name) }
					.map { _.value }.filter { _.nonEmpty }
					.map { value => if (isJson) value.toJson else value.getString }
					.foldLeft(rawBody) { _.replace(_, placeholder) }
			}
		}
		
		// Writes the example file and stores the DB entry
		path.write(contentToWrite).map { _ =>
			ExampleResponseDbModel.insert(ExampleResponseData(docId.connectedValue, doc.id, relativePath))
		}
	}
	
	private def propertiesIteratorFrom(value: Value): Iterator[Constant] = {
		if (value.isEmpty)
			Iterator.empty
		else if (value.isOfType(ModelType))
			value.getModel.propertiesIterator.flatMap { prop =>
				Iterator.single(prop) ++ propertiesIteratorFrom(prop.value)
			}
		else if (value.isOfType(VectorType) || value.isOfType(PairType))
			value.getVector.iterator.flatMap(propertiesIteratorFrom)
		else
			Iterator.empty
	}
}
