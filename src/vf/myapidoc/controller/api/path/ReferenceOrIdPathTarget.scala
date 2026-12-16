package vf.myapidoc.controller.api.path

import utopia.access.model.enumeration.Status.NotFound
import utopia.flow.util.EitherExtensions._
import utopia.nexus.model.response.RequestResult
import utopia.vault.database.Connection
import utopia.vault.nosql.view.View

/**
 * Common parent class for resolving path parameters that are based on target ID or a name / identifier
 * @param nameOrId Targeted name (Left) or ID (Right)
 * @author Mikko Hilpinen
 * @since 01.12.2026, v0.2
 */
abstract class ReferenceOrIdPathTarget[R](nameOrId: Either[R, Int]) extends AbstractPathTarget[Int]
{
	// ABSTRACT ------------------------------
	
	/**
	 * @return A string representation of the targeted type. Used in not found -failure messages.
	 */
	protected def targetType: String
	
	/**
	 * @param id Targeted ID
	 * @return Access to the targeted DB entry matching that ID
	 */
	protected def accessId(id: Int): View
	/**
	 * @param ref Targeted reference
	 * @param connection Implicit DB connection
	 * @return Either:
	 *         - Right: Targeted ID matching that reference. None if no entry matched.
	 *         - Left: Request failure to send to the client
	 */
	protected def resolveReferencedId(ref: R)(implicit connection: Connection): Either[RequestResult, Option[Int]]
	
	/**
	 * @param ref A reference
	 * @return A string representing that reference / this target
	 */
	protected def refToString(ref: R): String
	
	
	// IMPLEMENTED  --------------------------
	
	override def toString: String = nameOrId match {
		case Left(ref) => refToString(ref)
		case Right(id) => id.toString
	}
	
	override protected def _resolve(validate: Boolean)(implicit connection: Connection): Either[RequestResult, Int] =
		nameOrId match {
			// Case: Targeting a reference => Finds the matching ID. Fails if not found.
			case Left(ref) =>
				resolveReferencedId(ref).divergeMapRight {
					_.toRight { RequestResult(NotFound, s"No $targetType matches \"${ refToString(ref) }\"") }
				}
			// Case: Targeting ID => Validates that the ID exists, if requested. Fails if not.
			case Right(id) =>
				if (validate && accessId(id).isEmpty)
					Left(RequestResult(NotFound, s"Invalid $targetType ID $id"))
				else
					Right(id)
		}
}
