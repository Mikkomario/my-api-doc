package vf.myapidoc.model.response

import utopia.flow.generic.model.template.ModelConvertible
import utopia.flow.generic.casting.ValueConversions._
import utopia.flow.generic.model.immutable.Model
import vf.myapidoc.model.combined.schema.DetailedPropertySchema

/**
 * Contains more detailed information about an API node.
 * Does not contain full method implementation details.
 * Intended to be yielded as responses for queries concerning an individual API node.
 * @param id ID of this API node
 * @param groupId ID of the API node group this node belongs to
 * @param name Name of this API node
 * @param paths Alternative absolute paths to this node
 * @param implementations Supported method implementations
 * @param description A description of this node
 * @author Mikko Hilpinen
 * @since 15.12.2026, v0.2
 */
case class ApiNodeDetails(id: Int, groupId: Int, name: String, paths: Seq[(String, Seq[DetailedPropertySchema])],
                          implementations: Seq[ApiNodeMethodImplementationSummary], description: String = "")
	extends ModelConvertible
{
	override def toModel: Model = Model.from("id" -> id, "groupId" -> groupId, "name" -> name,
		"description" -> description,
		"paths" -> paths.map { case (path, params) =>
			Model.from("absolute" -> path, "params" -> params.map { _.toClientModel })
		},
		"methods" -> implementations)
}