package vf.myapidoc.model.stored.api

import utopia.vault.store.{FromIdFactory, StoredModelConvertible}
import vf.myapidoc.database.access.api.AccessApi
import vf.myapidoc.model.factory.api.ApiFactoryWrapper
import vf.myapidoc.model.partial.api.ApiData

/**
  * Represents a api that has already been stored in the database. 
  * Represents a documented API
  * @tparam Repr The implementing type
  * @author Mikko Hilpinen
  * @since 20.12.2026, v0.2
  */
trait ApiLike[+Repr] 
	extends StoredModelConvertible[ApiData] with FromIdFactory[Int, Repr] 
		with ApiFactoryWrapper[ApiData, Repr]
{
	// COMPUTED	--------------------
	
	/**
	  * An access point to this api in the database
	  */
	def access = AccessApi(id)
}

