package vf.myapidoc.database.reader.auth

import utopia.flow.generic.model.immutable.Model
import utopia.vault.model.template.HasTableAsTarget
import utopia.vault.nosql.read.DbRowReader
import utopia.vault.nosql.read.parse.ParseTableModel
import vf.myapidoc.database.storable.auth.DocAccessRequirementDbModel
import vf.myapidoc.model.partial.auth.DocAccessRequirementData
import vf.myapidoc.model.stored.auth.DocAccessRequirement

import scala.util.Success

/**
  * Used for reading doc access requirement data from the DB
  * @author Mikko Hilpinen
  * @since 01.12.2026, v0.2
  */
object DocAccessRequirementDbReader 
	extends DbRowReader[DocAccessRequirement] with ParseTableModel[DocAccessRequirement] with HasTableAsTarget
{
	// ATTRIBUTES	--------------------
	
	/**
	  * Model that specifies how the data is read
	  */
	val model = DocAccessRequirementDbModel
	
	
	// IMPLEMENTED	--------------------
	
	override def table = model.table
	
	override def fromValid(valid: Model) = 
		Success(DocAccessRequirement(valid(this.model.id.name).getInt, 
			DocAccessRequirementData(restrictedTokenTypeId = valid(this.model.restrictedTokenTypeId.name).getInt, 
			requiredScopeId = valid(this.model.requiredScopeId.name).getInt, 
			created = valid(this.model.created.name).getInstant)))
}

