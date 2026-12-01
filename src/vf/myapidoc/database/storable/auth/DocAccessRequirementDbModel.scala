package vf.myapidoc.database.storable.auth

import utopia.flow.generic.casting.ValueConversions._
import utopia.flow.generic.model.immutable.Value
import utopia.vault.model.immutable.{DbPropertyDeclaration, Storable}
import utopia.vault.model.template.HasIdProperty
import utopia.vault.nosql.storable.StorableFactory
import utopia.vault.store.{FromIdFactory, HasId}
import vf.myapidoc.database.MyApiDocTables
import vf.myapidoc.model.factory.auth.DocAccessRequirementFactory
import vf.myapidoc.model.partial.auth.DocAccessRequirementData
import vf.myapidoc.model.stored.auth.DocAccessRequirement

import java.time.Instant

/**
  * Used for constructing DocAccessRequirementDbModel instances and for inserting doc access 
  * requirements to the database
  * @author Mikko Hilpinen
  * @since 01.12.2026, v0.2
  */
object DocAccessRequirementDbModel 
	extends StorableFactory[DocAccessRequirementDbModel, DocAccessRequirement, DocAccessRequirementData] 
		with FromIdFactory[Int, DocAccessRequirementDbModel] with HasIdProperty 
		with DocAccessRequirementFactory[DocAccessRequirementDbModel]
{
	// ATTRIBUTES	--------------------
	
	override val id = DbPropertyDeclaration("id", index)
	/**
	  * Database property used for interacting with restricted token type ids
	  */
	lazy val restrictedTokenTypeId = property("restrictedTokenTypeId")
	/**
	  * Database property used for interacting with required scope ids
	  */
	lazy val requiredScopeId = property("requiredScopeId")
	/**
	  * Database property used for interacting with creation times
	  */
	lazy val created = property("created")
	
	
	// IMPLEMENTED	--------------------
	
	override def table = MyApiDocTables.docAccessRequirement
	
	override def apply(data: DocAccessRequirementData): DocAccessRequirementDbModel = 
		apply(None, Some(data.restrictedTokenTypeId), Some(data.requiredScopeId), Some(data.created))
	
	override def withCreated(created: Instant) = apply(created = Some(created))
	override def withId(id: Int) = apply(id = Some(id))
	override def withRequiredScopeId(requiredScopeId: Int) = apply(requiredScopeId = Some(requiredScopeId))
	override def withRestrictedTokenTypeId(restrictedTokenTypeId: Int) = 
		apply(restrictedTokenTypeId = Some(restrictedTokenTypeId))
	
	override protected def complete(id: Value, data: DocAccessRequirementData) = 
		DocAccessRequirement(id.getInt, data)
}

/**
  * Used for interacting with DocAccessRequirements in the database
  * @param id doc access requirement database id
  * @author Mikko Hilpinen
  * @since 01.12.2026, v0.2
  */
case class DocAccessRequirementDbModel(id: Option[Int] = None, restrictedTokenTypeId: Option[Int] = None,
                                       requiredScopeId: Option[Int] = None, created: Option[Instant] = None)
	extends Storable with HasId[Option[Int]] with FromIdFactory[Int, DocAccessRequirementDbModel] 
		with DocAccessRequirementFactory[DocAccessRequirementDbModel]
{
	// ATTRIBUTES	--------------------
	
	override lazy val valueProperties: Seq[(String, Value)] = Vector(DocAccessRequirementDbModel.id.name -> id,
		DocAccessRequirementDbModel.restrictedTokenTypeId.name -> restrictedTokenTypeId,
		DocAccessRequirementDbModel.requiredScopeId.name -> requiredScopeId,
		DocAccessRequirementDbModel.created.name -> created)
	
	
	// IMPLEMENTED	--------------------
	
	override def table = DocAccessRequirementDbModel.table
	
	override def withCreated(created: Instant) = copy(created = Some(created))
	override def withId(id: Int) = copy(id = Some(id))
	override def withRequiredScopeId(requiredScopeId: Int) = copy(requiredScopeId = Some(requiredScopeId))
	override def withRestrictedTokenTypeId(restrictedTokenTypeId: Int) = 
		copy(restrictedTokenTypeId = Some(restrictedTokenTypeId))
}

