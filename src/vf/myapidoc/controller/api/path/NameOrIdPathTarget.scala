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
abstract class NameOrIdPathTarget(nameOrId: Either[String, Int]) extends PathTarget[Int]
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
	 * @param name Targeted name / identifier
	 * @param connection Implicit DB connection
	 * @return Either:
	 *         - Right: Targeted ID matching that name / identifier. None if no entry matched.
	 *         - Left: Request failure to send to the client
	 */
	protected def idForName(name: String)(implicit connection: Connection): Either[RequestResult, Option[Int]]
	
	
	// IMPLEMENTED  --------------------------
	
	override def toString: String = nameOrId.leftOrMap { _.toString }
	
	override protected def _resolve(validate: Boolean)(implicit connection: Connection): Either[RequestResult, Int] =
		nameOrId match {
			// Case: Targeting name => Finds the matching ID. Fails if not found.
			case Left(name) =>
				idForName(name).divergeMapRight {
					_.toRight { RequestResult(NotFound, s"No $targetType matches \"$name\"") }
				}
			// Case: Targeting ID => Validates that the ID exists, if requested. Fails if not.
			case Right(id) =>
				if (validate && accessId(id).isEmpty)
					Left(RequestResult(NotFound, s"Invalid $targetType ID $id"))
				else
					Right(id)
		}
}
