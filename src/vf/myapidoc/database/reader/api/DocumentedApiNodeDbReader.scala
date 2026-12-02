package vf.myapidoc.database.reader.api

import utopia.flow.generic.model.template.HasPropertiesLike.HasProperties
import vf.myapidoc.database.storable.api.DocumentedApiNodeDbModel
import vf.myapidoc.model.partial.api.DocumentedApiNodeData
import vf.myapidoc.model.stored.api.DocumentedApiNode

/**
  * Used for reading api node data from the DB
  * @author Mikko Hilpinen
  * @since 15.10.2026, v0.1
  */
object DocumentedApiNodeDbReader extends VersionedDocElementDbReaderLike[DocumentedApiNode]
{
	// ATTRIBUTES	--------------------
	
	/**
	  * Model that specifies how the data is read
	  */
	override val dbProps = DocumentedApiNodeDbModel
	
	
	// IMPLEMENTED	--------------------
	
	/**
	  * @param model            Model from which additional data may be read
	  * @param id               ID to assign to the read/parsed versioned doc element
	  * @param originalUpdateId original update id to assign to the new versioned doc element
	  * @param removingUpdateId removing update id to assign to the new versioned doc element
	  */
	override protected def apply(model: HasProperties, id: Int, originalUpdateId: Int, removingUpdateId: Option[Int]) =
		DocumentedApiNode(id, DocumentedApiNodeData(originalUpdateId = originalUpdateId,
			groupId = model(dbProps.groupId.name).getInt, name = model(dbProps.name.name).getString, 
			nameNoSpaces = model(dbProps.nameNoSpaces.name).getString, removingUpdateId = removingUpdateId,
			parentId = model(dbProps.parentId.name).int, description = model(dbProps.description.name).getString))
}

