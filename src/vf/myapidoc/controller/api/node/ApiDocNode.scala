package vf.myapidoc.controller.api.node

import utopia.access.model.enumeration.Method
import utopia.access.model.enumeration.Method.Get
import utopia.access.model.enumeration.Status.NotFound
import utopia.flow.collection.immutable.{Pair, Single}
import utopia.flow.generic.casting.ValueConversions._
import utopia.flow.generic.model.immutable.Model
import utopia.flow.operator.equality.EqualsExtensions._
import utopia.flow.util.EitherExtensions._
import utopia.flow.util.StringExtensions._
import utopia.nexus.controller.api.node.ApiNode
import utopia.nexus.model.api.PathFollowResult
import utopia.nexus.model.api.PathFollowResult.Follow
import utopia.nexus.model.response.RequestResult
import utopia.vault.database.Connection
import vf.myapidoc.controller.api.ApiContext
import vf.myapidoc.controller.api.path.{ApiNodeTarget, ApiTarget}
import vf.myapidoc.database.access.api.AccessApi

/**
 * An API node for accessing an individual APIs documentation
 * @author Mikko Hilpinen
 * @since 15.12.2026, v0.2
 */
class ApiDocNode(implicit api: ApiTarget) extends ApiNode[ApiContext]
{
	// ATTRIBUTES   ----------------------
	
	override val allowedMethods: Iterable[Method] = Single(Get)
	
	private val staticChildren = Pair(new NodeGroupsInApiNode(), new NodesInApiNode())
	
	
	// IMPLEMENTED  ----------------------
	
	override def name: String = api.toString
	
	override def follow(step: String)(implicit context: ApiContext): PathFollowResult[ApiContext] = {
		val node = staticChildren.find { _.name ~== step }.getOrElse {
			val nodeTarget = step.int match {
				case Some(nodeId) => ApiNodeTarget.id(nodeId)
				case None => ApiNodeTarget.named(step)
			}
			new ApiNodeNode(nodeTarget)
		}
		Follow(node)
	}
	
	// Returns API name & ID
	override def apply(method: Method, remainingPath: Seq[String])(implicit context: ApiContext): RequestResult =
		context.authorized { (_, connection) =>
			implicit val c: Connection = connection
			api.resolve().leftOrMap { apiId =>
				AccessApi(apiId).name.pull.ifNotEmpty match {
					case Some(apiName) => RequestResult(Model.from("id" -> apiId, "name" -> apiName))
					case None => NotFound -> s"$apiId is not a valid API ID"
				}
			}
		}
}
