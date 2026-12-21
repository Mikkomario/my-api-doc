package vf.myapidoc.controller.api.node

import utopia.access.model.enumeration.Method
import utopia.access.model.enumeration.Method.Get
import utopia.access.model.enumeration.Status.{NotFound, Unauthorized}
import utopia.bunnymunch.jawn.JsonBunny
import utopia.flow.collection.CollectionExtensions._
import utopia.flow.collection.immutable.{Empty, Pair, Single}
import utopia.flow.generic.casting.ValueConversions._
import utopia.flow.generic.model.immutable.{Model, Value}
import utopia.flow.operator.Identity
import utopia.flow.parse.string.StringFrom
import utopia.flow.util.EitherExtensions._
import utopia.flow.util.NotEmpty
import utopia.nexus.controller.api.node.LeafNode
import utopia.nexus.model.response.{RequestResult, ResponseContent}
import utopia.vault.database.Connection
import vf.myapidoc.controller.api.ApiContext
import vf.myapidoc.controller.api.path.MethodImplementationTarget
import vf.myapidoc.database.access.api.body.AccessRequestBodySchemas
import vf.myapidoc.database.access.api.node.auth.AccessNodeAuthTypeLinks
import vf.myapidoc.database.access.api.node.auth.scope.AccessNodeAuthScopeLinks
import vf.myapidoc.database.access.api.node.impl.AccessApiNodeMethodImplementation
import vf.myapidoc.database.access.api.params.query.AccessQueryParametersSchemaLink
import vf.myapidoc.database.access.api.response.body.AccessResponseBodySchemas
import vf.myapidoc.database.access.api.response.status.AccessPossibleResponseStatuses
import vf.myapidoc.database.access.example.prop.AccessExamplePropertyValues
import vf.myapidoc.database.access.example.response.AccessExampleResponses
import vf.myapidoc.database.access.schema.prop.AccessPropertySchemas
import vf.myapidoc.database.store.{AuthDocDb, ModelSchemaDb}
import vf.myapidoc.model.combined.api.DetailedNodeAuthTypeLink
import vf.myapidoc.model.combined.schema.DetailedModelSchema
import vf.myapidoc.model.response.{ApiNodeMethodImplementationSummary, NamedItem, RequestResponseExample}
import vf.myapidoc.model.stored.api.ApiNodeMethodImplementation
import vf.myapidoc.model.stored.example.ExampleResponse

/**
 * An API node for targeting a specific API node method implementation
 * @param target Reference to the targeted method implementation
 * @author Mikko Hilpinen
 * @since 17.12.2026, v0.2
 */
class MethodImplementationNode(target: MethodImplementationTarget) extends LeafNode[ApiContext]
{
	import target.api
	
	// IMPLEMENTED  -----------------------
	
	override def name: String = target.toString
	override def allowedMethods: Iterable[Method] = Single(Get)
	
	override def apply(method: Method, remainingPath: Seq[String])(implicit context: ApiContext): RequestResult =
		context.authorizedForDocAccess { (_, accessibleTokenTypeIds, connection, restricted) =>
			implicit val c: Connection = connection
			// Resolves the targeted method implementation
			target.resolve().leftOrMap { implementationId =>
				AccessApiNodeMethodImplementation(implementationId).pull match {
					case Some(impl) =>
						// Looks up the authorization requirement that applies to this implementation
						val parentIds = impl.accessNode.bottomToTopIterator.drop(1).map { _.id }.caching
						val authLinks = NotEmpty(AccessNodeAuthTypeLinks.detailed.active
							.ofNode(impl.nodeId).applyingToMethod(method).pull) match
						{
							case Some(directLinks) => directLinks.bestMatch { _.method.contains(method) }
							case None =>
								parentIds.iterator
									.map { parentId =>
										AccessNodeAuthTypeLinks.detailed.active.ofNode(parentId).default.pull
									}
									.find { _.nonEmpty }.getOrElse(Empty)
						}
						
						// Case: Accessible => Compiles and returns other information concerning this implementation
						if (!restricted || authLinks.isEmpty ||
							authLinks.exists { link => accessibleTokenTypeIds.contains(link.authTypeId) })
							RequestResult(compileImplementation(impl, parentIds, authLinks))
						// Case: The documentation is not accessible using the current authorization => 401
						else
							RequestResult(
								ResponseContent(Model.from("requiredAuthTypes" -> authLinks.map { _.token.name }),
									"You don't have sufficient authorization to access this documentation"),
								Unauthorized)
					
					case None => NotFound -> s"Invalid method implementation ID $implementationId"
				}
			}
		}
		
	
	// OTHER    -----------------------------------
	
	private def compileImplementation(impl: ApiNodeMethodImplementation, parentIds: Iterable[Int],
	                                  authTypeLinks: Iterable[DetailedNodeAuthTypeLink])
	                                 (implicit connection: Connection, context: ApiContext) =
	{
		// Looks up the scope requirements that apply to this implementation
		val scopeLinks = NotEmpty(AccessNodeAuthScopeLinks.active
			.ofNode(impl.nodeId).applyingToMethod(impl.method).pull) match
		{
			case Some(directLinks) =>
				AuthDocDb.completeNodeScopeLinks(directLinks.bestMatch { _.method.contains(impl.method) })
			case None =>
				parentIds.iterator.map { parentId => AccessNodeAuthScopeLinks.active.ofNode(parentId).default.pull }
					.find { _.nonEmpty } match
				{
					case Some(links) => AuthDocDb.completeNodeScopeLinks(links)
					case None => Empty
				}
		}
		
		// Pulls request & response information
		val queryParamId = AccessQueryParametersSchemaLink.active.ofImplementation(impl.id).modelTypeId.pull
		val requestBodySchemas = AccessRequestBodySchemas.active.ofImplementation(impl.id).pull
		val statuses = AccessPossibleResponseStatuses.active.fromImplementation(impl.id).pull
		val bodySchemaPerStatus = AccessResponseBodySchemas.active.withStatuses(statuses.view.map { _.id })
			.toMapBy { _.statusId }
		
		// Pulls examples, if needed
		val (examplesPerStatus, exampleValues, pathParamProps) = {
			if (context.request.parameters("includeExamples", "include_examples", "examples").getBoolean) {
				val examplesPerStatus = AccessExampleResponses.matchingStatuses(statuses.view.map { _.id }).stream {
					_.groupMapMap { _.statusId }(Identity) { _.filterMaxBy { _.testedApiVersionId } }
						.withDefaultValue(Empty)
				}
				val propertyExamples = AccessExamplePropertyValues
					.inResponses(examplesPerStatus.valuesIterator.flatten.map { _.id }).pull
				val pathParamProps = AccessPropertySchemas.active
					.whereActiveUsePaths.ofNodes(parentIds.iterator ++ Single(impl.nodeId)).pull
				
				(examplesPerStatus, propertyExamples, pathParamProps)
			}
			else
				(Map[Int, Seq[ExampleResponse]](), Empty, Empty)
		}
		val examplesPerProp = exampleValues.groupMapToSeqs { _.propId } { _.value }
		
		// Pulls detailed model schemas
		val modelSchemaById = ModelSchemaDb.pullDetailedModelsUsing {
			_(Set.concat[Int](queryParamId, requestBodySchemas.view.flatMap { _.modelTypeId },
				bodySchemaPerStatus.view.values.flatMap { _.modelTypeId }))
		}
		val modelById = modelSchemaById.view
			// Converts the pulled model schemas to response models
			.mapValues { model =>
				if (examplesPerProp.isEmpty)
					model.toClientModel
				else
					model.toClientModelWithExamples(examplesPerProp)
			}
			.toMap
		
		// Compiles the examples
		val completeExamplesPerStatus = {
			if (examplesPerStatus.isEmpty)
				Map[Int, Seq[RequestResponseExample]]()
			else
				examplesPerStatus.iterator
					.flatMap { case (statusId, examples) =>
						statuses.find { _.id == statusId }.iterator.flatMap { status =>
							examples.iterator.flatMap { example =>
								StringFrom(example.path).toOption.iterator.map { bodyStr =>
									lazy val applicableExampleValues = exampleValues.iterator
										.filter { _.responseId == example.id }
										.groupMapMap { _.propId } { _.value } {
											_.oneOrMany.leftOrMap { values => values: Value }
										}
									
									val body = JsonBunny.valueOf(bodyStr)
									val pathParams = Model(pathParamProps.flatMap { prop =>
										applicableExampleValues.get(prop.id).map { prop.name -> _ }
									})
									val requestBody = requestBodySchemas.findMap { body =>
										body.modelTypeId.flatMap(modelSchemaById.get)
											.flatMap { makeExampleModel(_, applicableExampleValues) }
											.map { body -> _ }
									}
									
									statusId -> RequestResponseExample(pathParams, requestBody.map { _._2 },
										customRequestContentType = requestBody match {
											case Some((schema, _)) => schema.customContentType
											case None => ""
										},
										responseStatusCode = status.statusCode, responseBody = body,
										timestamp = example.created)
								}
							}
						}
					}
					.groupMapToSeqs { _._1 } { _._2 }
		}
		
		// Combines the collected information
		// Basic properties are added via ApiNodeMethodImplementationSummary
		ApiNodeMethodImplementationSummary(id = impl.id, method = impl.method,
			authOptions = authTypeLinks.iterator
				.map { link => NamedItem(link.authTypeId, link.token.name, link.description) }.toOptimizedSeq,
			scopeOptions = scopeLinks.iterator.map { link => link.scopes -> link.description }.toOptimizedSeq,
			description = impl.data.description)
			.toModel ++
			Model(Vector.concat[(String, Value)](
				// Query params
				queryParamId.flatMap(modelById.get).map { m => "queryParams" -> (m: Value) },
				// Request body
				requestBodySchemas
					.map { bodySchema =>
						bodySchema.toClientModelWithContent(bodySchema.modelTypeId.flatMap(modelById.get) match {
							case Some(content) => content: Value
							case None => Value.empty
						})
					}
					.emptyOneOrMany.emptyOrSingle
					.flatMap[(String, Value)] {
						case Left(onlySchema) =>
							Single[(String, Value)](
								"requestBody" -> (onlySchema + ("required" -> impl.requiresRequestBody)))
						case Right(schemaOptions) =>
							Pair[(String, Value)](
								"requestBodyOptions" -> schemaOptions,
								"requiresRequestBody" -> impl.requiresRequestBody
							)
					},
				// Responses
				statuses.iterator
					.map { status =>
						val base = status.toClientModelWithBody(
							bodySchemaPerStatus.get(status.id).map { body =>
								body.toClientModelWithContent(body.modelTypeId.flatMap(modelById.get))
							})
						completeExamplesPerStatus.get(status.id) match {
							case Some(examples) => base + ("examples" -> examples)
							case None => base
						}
					}
					.toOptimizedSeq.emptyOneOrMany
					.map[(String, Value)] {
						case Left(onlyResponse) => "response" -> onlyResponse
						case Right(responses) => "responses" -> responses
					}
			))
	}
	
	private def makeExampleModel(schema: DetailedModelSchema, exampleValues: Map[Int, Value]): Option[Model] =
		schema.properties.iterator
			.flatMap { prop =>
				// Looks for direct example value
				exampleValues
					.get(prop.id)
					// Case: No direct values => Looks for a nested model with at least one example value
					.orElse { prop.contentType.flatMap { makeExampleModel(_, exampleValues) }.map { m => m: Value } }
					.map { prop.name -> _ }
			}
			// Converts the values, if found, into a Model
			.notEmpty.map(Model.apply)
}