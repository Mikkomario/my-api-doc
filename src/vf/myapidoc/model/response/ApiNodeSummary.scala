package vf.myapidoc.model.response

import utopia.access.model.enumeration.Method
import utopia.flow.generic.casting.ValueConversions._
import utopia.flow.generic.model.immutable.Model
import utopia.flow.generic.model.template.ModelConvertible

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
	// IMPLEMENTED  -------------------------
	
	override def toModel: Model = Model
		.from("id" -> id, "name" -> name, "description" -> description,
            "methods" -> methods.map { case (method, id, description) =>
                Model.from("method" -> method.identifier, "id" -> id, "description" -> description).withoutEmptyValues
            })
		.withoutEmptyValues
	
	
	// OTHER    ----------------------------
	
	/**
	 * @param methods An exclusive list of methods
	 * @return A copy of this summary only including implementations for the specified methods (where defined)
	 */
	def onlyMethods(methods: Set[Method]) =
		copy(methods = this.methods.filter { case (method, _, _) => methods.contains(method) })
	/**
	 * @param methodsToRemove Methods to exclude
	 * @return A copy of this summary not containing implementations for any of the listed methods
	 */
	def withoutMethods(methodsToRemove: Set[Method]) = {
		if (methodsToRemove.isEmpty)
			this
		else
			copy(methods = methods.filter { case (method, _, _) => !methodsToRemove.contains(method) })
	}
}