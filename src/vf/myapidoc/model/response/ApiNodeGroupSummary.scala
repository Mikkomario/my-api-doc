package vf.myapidoc.model.response

import utopia.flow.generic.model.template.ModelConvertible
import utopia.flow.generic.casting.ValueConversions._
import utopia.flow.generic.model.immutable.Model

/**
 * Summarizes information about an API node group
 * @param id ID of this node group
 * @param name Name of this node group
 * @param description Description of this group
 * @param nodes Summaries of the nodes that belong to this group
 * @author Mikko Hilpinen
 * @since 01.12.2026, v0.2
 */
case class ApiNodeGroupSummary(id: Int, name: String, description: String, nodes: Seq[ApiNodeSummary])
	extends ModelConvertible
{
	override def toModel: Model = Model.from("id" -> id, "name" -> name, "description" -> description, "nodes" -> nodes)
		.withoutEmptyValues
}