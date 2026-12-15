package vf.myapidoc.model.response

import utopia.access.model.enumeration.Method
import utopia.flow.collection.CollectionExtensions._
import utopia.flow.collection.immutable.Empty
import utopia.flow.generic.model.immutable.Model
import utopia.flow.generic.model.template.ModelConvertible
import utopia.flow.generic.casting.ValueConversions._
import vf.myapidoc.model.stored.auth.DocumentedScope

/**
 * Contains general information about an API node's method implementation.
 * @param id ID of this method implementation
 * @param method Implemented method
 * @param authOptions Accepted (alternative) authorization (token) options
 * @param scopeOptions Accepted (alternative) authorization scope options.
 *                     Each entry contains one or multiple items; If multiple, all listed values are required.
 * @param description Description of this method implementation
 * @author Mikko Hilpinen
 * @since 15.12.2026, v0.2
 */
case class ApiNodeMethodImplementationSummary(id: Int, method: Method, authOptions: Seq[NamedItem] = Empty,
                                              scopeOptions: Seq[(Seq[DocumentedScope], String)] = Empty,
                                              description: String = "")
	extends ModelConvertible
{
	override def toModel: Model = Model.from("id" -> id, "method" -> method.name,
		"authorization" -> Model.from(
			"tokens" -> authOptions,
			"scopes" -> scopeOptions.map { case (scopes, description) => scopes.oneOrMany match {
				case Left(only) => NamedItem(only.id, only.name, description)
				case Right(multiple) =>
					Model.from(
						"type" -> "multiple",
						"required" -> multiple.map { scope => NamedItem(scope.id, scope.name) },
						"description" -> description)
			} }),
		"description" -> description)
}