package vf.myapidoc.controller.api.path

import utopia.access.model.enumeration.Status.NotFound
import utopia.flow.collection.CollectionExtensions._
import utopia.flow.operator.equality.EqualsExtensions._
import utopia.flow.util.EitherExtensions._
import utopia.nexus.model.response.RequestResult
import utopia.vault.database.Connection
import vf.myapidoc.controller.api.path.ApiNodeTarget.ApiFromNodeTarget
import vf.myapidoc.database.access.api.node.group.AccessApiNodeGroup
import vf.myapidoc.database.access.api.node.{AccessDocumentedApiNode, AccessDocumentedApiNodes}
import vf.myapidoc.model.stored.api.DocumentedApiNode
import vf.myapidoc.util.Common.standardizeRef

object ApiNodeTarget
{
	// OTHER    -------------------------------
	
	def id(nodeId: Int) = new ApiNodeTarget(Right(nodeId))
	def named(nodeName: String)(implicit api: ApiTarget) = new ApiNodeTarget(Left((api, nodeName)))
	
	
	// NESTED   -------------------------------
	
	private class ApiFromNodeTarget(node: AbstractPathTarget[DocumentedApiNode])
		extends AbstractPathTarget[Int] with ApiTarget
	{
		// Pulls the API ID from the node's own reference
		override protected def _resolve(validate: Boolean)(implicit connection: Connection): Either[RequestResult, Int] =
			node.resolve().divergeMapRight { node =>
				AccessApiNodeGroup(node.groupId).apiId.pull.toRight {
					RequestResult(NotFound, s"$node is not a valid API node")
				}
			}
	}
}

/**
 * Used for targeting a specific API node's documentation using a path parameter
 * @author Mikko Hilpinen
 * @since 01.12.2026, v0.2
 */
class ApiNodeTarget(nameOrId: Either[(ApiTarget, String), Int]) extends AbstractPathTarget[DocumentedApiNode]
{
	// ATTRIBUTES  ----------------------------
	
	/**
	 * A target to this node's API ID
	 */
	implicit val api = nameOrId match {
		case Left((api, _)) => api
		case Right(_) => new ApiFromNodeTarget(this)
	}
	
	
	// IMPLEMENTED  ---------------------------
	
	override def toString: String = nameOrId match {
		case Left((_, name)) => name
		case Right(id) => id.toString
	}
	
	override protected def _resolve(validate: Boolean)(implicit connection: Connection): Either[RequestResult, DocumentedApiNode] =
		nameOrId match {
			// Case: Target defined as a node ID => Pulls node data
			case Right(nodeId) =>
				AccessDocumentedApiNode(nodeId).pull.toRight { RequestResult(NotFound, s"Invalid API node ID $nodeId") }
				
			// Case: Target defined as a node name => Looks for matching nodes
			case Left((api, name)) =>
				api.resolve().divergeMapRight { apiId =>
					AccessDocumentedApiNodes.active.whereActiveGroups.inApi(apiId).withNameContaining(name).pull
						.oneOrMany match
					{
						// Case: Unique match => Returns the node
						case Left(only) => Right(only)
						// Case: Multiple matches => Checks for a full match, fails if still ambiguous
						case Right(options) =>
							options.find { _.name ~== name }
								.orElse {
									val standardizedName = standardizeRef(name)
									options.find { standardizedName ~== _.nameNoSpaces }
								}
								.toRight {
									RequestResult(NotFound, s"API node name \"$name\" matches multiple nodes: ${
										options.iterator.map { _.name }.mkString(", ") }")
								}
					}
				}
		}
}
