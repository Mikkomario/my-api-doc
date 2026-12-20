package vf.myapidoc.model.factory.api

import utopia.flow.util.Mutate
import utopia.vault.store.CanCopyData

import java.time.Instant

/**
  * Common trait for classes that implement ApiFactory by wrapping another such instance
  * @tparam Data Type of the wrapped data
  * @tparam Repr Type of the implementing class
  * @author Mikko Hilpinen
  * @since 16.10.2026, v0.1
  */
trait ApiFactoryWrapper[Data <: ApiFactory[Data], +Repr] extends ApiFactory[Repr] with CanCopyData[Data, Repr]
{
	// IMPLEMENTED	--------------------
	
	override def withCreated(created: Instant) = mapData { _.withCreated(created) }
	override def withIsDefault(isDefault: Boolean) = mapData { _.withIsDefault(isDefault) }
	override def withName(name: String) = mapData { _.withName(name) }
}

