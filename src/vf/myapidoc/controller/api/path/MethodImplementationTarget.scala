package vf.myapidoc.controller.api.path

import utopia.access.model.enumeration.Method
import utopia.access.model.enumeration.Status.NotFound
import utopia.flow.generic.casting.ValueConversions._
import utopia.flow.util.EitherExtensions._
import utopia.nexus.model.response.RequestResult
import utopia.vault.database.Connection
import utopia.vault.nosql.view.View
import vf.myapidoc.controller.api.path.MethodImplementationTarget.MethodImplementationApiTarget
import vf.myapidoc.database.access.api.node.group.AccessApiNodeGroup
import vf.myapidoc.database.access.api.node.impl.AccessApiNodeMethodImplementation

object MethodImplementationTarget
{
	// OTHER    ----------------------
	
	/**
	 * @param implementationId ID of the targeted API node method implementation
	 * @return A target for the specified method implementation ID
	 */
	def id(implementationId: Int) = new MethodImplementationTarget(Right(implementationId))
	/**
	 * @param method Targeted method
	 * @param node Targeted API node (implicit)
	 * @return A target for the node's specific method
	 */
	def ofMethod(method: Method)(implicit node: ApiNodeTarget) = new MethodImplementationTarget(Left((node, method)))
	
	
	// NESTED   ----------------------
	
	private class MethodImplementationApiTarget(implementationId: Int) extends AbstractPathTarget[Int] with ApiTarget
	{
		override protected def _resolve(validate: Boolean)(implicit connection: Connection): Either[RequestResult, Int] =
			AccessApiNodeGroup.all.whereNodeMethodImplementations.withId(implementationId).apiId.pull.toRight {
				RequestResult(NotFound, s"Invalid method implementation ID $implementationId")
			}
	}
}

/**
 * Used for targeting a specific API node method implementation on the path
 * @author Mikko Hilpinen
 * @since 18.12.2026, v0.2
 */
class MethodImplementationTarget(refOrId: Either[(ApiNodeTarget, Method), Int])
	extends ReferenceOrIdPathTarget(refOrId)
{
	// ATTRIBUTES	-------------
	
	/**
	 * Reference to the targeted API
	 */
	implicit val api: ApiTarget = refOrId match {
		case Left((node, _)) => node.api
		case Right(id) => new MethodImplementationApiTarget(id)
	}
	
	
	// IMPLEMENTED  -------------
	
	override protected def targetType: String = "method implementation"
	
	override protected def accessId(id: Int): View = AccessApiNodeMethodImplementation(id)
	
	override protected def resolveReferencedId(ref: (ApiNodeTarget, Method))
	                                          (implicit connection: Connection): Either[RequestResult, Option[Int]] =
		ref._1.resolve().mapRight { node =>
			AccessApiNodeMethodImplementation.active.ofNode(node.id).ofMethod(ref._2).id.pull
		}
	
	override protected def refToString(ref: (ApiNodeTarget, Method)): String = ref._2.name
}
