package vf.myapidoc.model.response

import utopia.access.model.enumeration.Method
import utopia.flow.generic.model.immutable.Model
import utopia.flow.generic.model.template.ModelConvertible
import utopia.flow.generic.casting.ValueConversions._

/**
 * Summarizes information about an API node
 * @param id ID of this node
 * @param name Name of this node
 * @param description Description of this node
 * @param methods Methods supported by this node. Each entry contains:
 *                1. Supported method
 *                1. Implementation ID
 *                1. Implementation description
 * @author Mikko Hilpinen
 * @since 01.12.2026, v0.2
 */
case class ApiNodeSummary(id: Int, name: String, description: String, methods: Seq[(Method, Int, String)])
	extends ModelConvertible
{
	override def toModel: Model = Model
		.from("id" -> id, "name" -> name, "description" -> description,
            "methods" -> methods.map { case (method, id, description) =>
                Model.from("method" -> method.identifier, "id" -> id, "description" -> description).withoutEmptyValues
            })
		.withoutEmptyValues
}