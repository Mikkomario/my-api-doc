package vf.myapidoc.model.partial.auth

import utopia.flow.collection.immutable.Single
import utopia.flow.generic.casting.ValueConversions._
import utopia.flow.generic.factory.FromModelFactoryWithSchema
import utopia.flow.generic.model.immutable.{Model, ModelDeclaration, PropertyDeclaration}
import utopia.flow.generic.model.mutable.DataType.InstantType
import utopia.flow.generic.model.mutable.DataType.IntType
import utopia.flow.generic.model.template.ModelConvertible
import utopia.flow.time.Now
import vf.myapidoc.model.factory.auth.DocAccessRequirementFactory

import java.time.Instant

object DocAccessRequirementData extends FromModelFactoryWithSchema[DocAccessRequirementData]
{
	// ATTRIBUTES	--------------------
	
	override lazy val schema = ModelDeclaration(Vector(
		PropertyDeclaration("restrictedTokenTypeId", IntType, Single("restricted_token_type_id")), 
		PropertyDeclaration("requiredScopeId", IntType, Single("required_scope_id")), 
		PropertyDeclaration("created", InstantType, isOptional = true)))
	
	
	// IMPLEMENTED	--------------------
	
	override protected def fromValidatedModel(model: Model) = 
		DocAccessRequirementData(restrictedTokenTypeId = model("restrictedTokenTypeId").getInt, 
			requiredScopeId = model("requiredScopeId").getInt, created = model("created").getInstant)
}

/**
  * Specifies an authorization requirement for accessing some part of the API documentation.
  * @param restrictedTokenTypeId ID of the (documented) token type linked with restricted 
  *                              documentation
  * @param requiredScopeId       ID of the authorization scope required to access the linked part 
  *                              of the documentation.
  * @param created               Time when this doc access requirement was added to the database
  * @author Mikko Hilpinen
  * @since 01.12.2026, v0.2
  */
case class DocAccessRequirementData(restrictedTokenTypeId: Int, requiredScopeId: Int, created: Instant = Now) 
	extends DocAccessRequirementFactory[DocAccessRequirementData] with ModelConvertible
{
	// IMPLEMENTED	--------------------
	
	override def toModel = Model(Vector("restrictedTokenTypeId" -> restrictedTokenTypeId,
		"requiredScopeId" -> requiredScopeId, "created" -> created))
	
	override def withCreated(created: Instant) = copy(created = created)
	override def withRequiredScopeId(requiredScopeId: Int) = copy(requiredScopeId = requiredScopeId)
	override def withRestrictedTokenTypeId(restrictedTokenTypeId: Int) = 
		copy(restrictedTokenTypeId = restrictedTokenTypeId)
}

